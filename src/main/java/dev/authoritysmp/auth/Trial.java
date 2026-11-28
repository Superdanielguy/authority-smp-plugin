package dev.authoritysmp.auth;

import dev.authoritysmp.AuthorityPlugin;
import dev.authoritysmp.core.*;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.*;

/**
 * Shrine Trials: after a sacrifice the shrine holds back its reward and makes you prove you deserve it.
 *
 * A wall of light rises round the shrine. You, and anyone you trust who stands inside, are sealed in until it ends;
 * anyone else inside is an intruder: they get nothing, and can fight you as well as the spirits. The world takes on
 * the shrine's colour for everyone sealed in. Then come the phases, a mix of:
 * waves of spirits (Lantern Wisps, Hollows, Votive Knights), your own Echo, the Rival (a spirit wielding the authority
 * that opposes yours), the Gleaners (thieves carrying part of your reward off to tears in the world), a Corrupted
 * Offering (what you gave, turned on you: only when the shrine's mood was foul) and, for the biggest offerings, the
 * Keeper of the Shrine.
 *
 * Clear it all and the reward is yours, with a bonus for clearing it faster than the shrine expected (its "par").
 * Die, leave, or run out of time and it's lost.
 */
public final class Trial {

    static final int S_SHRINE = 0, S_SPIRIT = 1, S_CORRUPT = 2;
    static final int G_AWAKEN = 0, G_INTRO = 1, G_FIGHT = 2, G_BREAK = 3, G_WON = 4, G_FAILED = 5;
    static final double RADIUS = 15;

    static final List<Trial> ACTIVE = new ArrayList<>();

    record Phase(String id, String title, String sub, int par) {}

    final UUID owner;
    final String ownerName;
    /** where the fight is: the shrine at first, the arena once everyone has been carried there */
    Location center;
    double radius = RADIUS;
    /** the shrine the trial began at, the arena it's fought in (null: fought where the shrine stands) */
    final Location origin;
    Location arena;
    TrialRealm.Theme theme;
    double arenaRadius;
    boolean arenaReady, moved;
    /** where each one sealed in stood, to be put back there */
    final Map<UUID, Location> back = new HashMap<>();
    /** the meadow round a Spirit World shrine (null elsewhere) */
    TrialBloom bloom;

    /** the sky the mod draws over the meadow: 0 none, 1 clear blue, 3 rot, 4 eclipse */
    int sky() {
        if (bloom == null) return 0;
        return theme == TrialRealm.ROT ? 3 : theme == TrialRealm.ECLIPSE ? 4 : 1;
    }
    final int reward;
    final boolean spirit;
    final double mood;
    final List<ItemStack> offered;
    final int style, palette;
    final List<Phase> phases = new ArrayList<>();
    final LinkedHashSet<UUID> party = new LinkedHashSet<>();
    final Set<UUID> intruders = new HashSet<>(), seen = new HashSet<>(), warned = new HashSet<>();
    final List<TrialMobs.TM> mobs = new ArrayList<>();
    final List<Location> tears = new ArrayList<>();
    final List<Runnable> pending = new ArrayList<>();
    double hpScale = 1, dmgScale = 1, lost;
    boolean enraged;
    int stage = G_AWAKEN, stageAge, age, phase = -1, elapsed, par, limit, spawning, bonus, gotReward;
    String alert = "";
    int alertId;
    /** the offering spiralling into the shrine while it wakes */
    final List<ItemDisplay> spiral = new ArrayList<>();

    Trial(Player p, int reward, Location shrine, double mood, List<ItemStack> offered, boolean spirit) {
        this.owner = p.getUniqueId();
        this.ownerName = p.getName();
        this.center = shrine.clone();
        this.origin = shrine.clone();
        this.reward = reward;
        this.spirit = spirit;
        this.mood = mood;
        this.offered = offered;
        this.style = spirit ? S_SPIRIT : mood <= -300 ? S_CORRUPT : S_SHRINE;
        this.palette = style == S_SPIRIT ? 0xCFEFFF : style == S_CORRUPT ? 0xA45CFF : 0xFFD98A;
        party.add(owner);
        // in the Spirit World the shrine's surroundings become the arena itself: a wider ring, bigger for bigger rewards
        if (spirit) radius = Math.min(50, 25 + 3 * reward);
        // whoever is inside when it starts is sealed in: those you trust fight with you, anyone else is an intruder
        for (Player o : center.getWorld().getPlayers()) {
            if (o == p || !inside(o.getLocation()) || !playing(o) || of(o) != null) continue;
            if (D.trusted(p, o)) party.add(o.getUniqueId());
            else {
                intruders.add(o.getUniqueId());
                Txt.send(o, "&c&lIntruder. &7You're sealed inside &f" + p.getName() + "&7's trial: the shrine gives you nothing here, and you can be fought.");
                Txt.send(p, "&c" + o.getName() + " is sealed in your trial with you!");
            }
        }
        plan();
        boolean keeper = phases.stream().anyMatch(ph -> ph.id.equals("keeper"));
        theme = keeper ? TrialRealm.ECLIPSE : style == S_CORRUPT ? TrialRealm.ROT : TrialRealm.DAWN;
        arenaRadius = Math.min(50, 25 + 3 * reward);
    }

    /** the colour the world dissolves into on the way there and back */
    int veilRgb() {
        return theme == TrialRealm.ROT ? 0x2A0A3A : theme == TrialRealm.ECLIPSE ? 0xFF9A50 : theme == TrialRealm.SPIRIT ? 0xF0F8FF : 0xFFF2D2;
    }

    List<Player> sealedPlayers() {
        List<Player> out = new ArrayList<>();
        for (UUID u : party) { Player p = Bukkit.getPlayer(u); if (p != null && p.isOnline() && !p.isDead()) out.add(p); }
        for (UUID u : intruders) { Player p = Bukkit.getPlayer(u); if (p != null && p.isOnline() && !p.isDead()) out.add(p); }
        return out;
    }

    /** everyone sealed in is carried to the arena (keeping where they stood round the shrine, spread out) */
    void transport() {
        moved = true;
        Location from = origin.clone().add(0.5, 0, 0.5);
        TrialMobs.fx(TrialMobs.F_PILLAR, from, palette, 3f, 0, 0);
        Fx.sound("block.end_portal.spawn", 1.5, 1.4, from);
        List<Player> who = sealedPlayers();
        center = arena.clone().subtract(0.5, 0, 0.5);
        radius = arenaRadius;
        double spread = Math.min(2.2, (arenaRadius * 0.45) / RADIUS);
        for (Player p : who) {
            Location l = p.getLocation();
            back.put(p.getUniqueId(), l.clone());
            Vars.set("trial.return::" + D.u(p), l.clone());
            TrialMobs.fx(TrialMobs.F_POP, l.clone().add(0, 1, 0), palette, 1.2f, 0, 0);
            Vector off = l.toVector().subtract(from.toVector()).setY(0).multiply(spread);
            if (off.length() < 6) off = off.lengthSquared() < 1e-3 ? new Vector(0, 0, 6) : off.normalize().multiply(6);
            Location to = arena.clone().add(off.getX(), 0, off.getZ());
            to.setY(TrialRealm.SURFACE + 1);
            to.setYaw(l.getYaw()); to.setPitch(l.getPitch());
            p.teleport(to);
            p.setFallDistance(0);
            ModNet.veil(p, 2, veilRgb(), 40);
        }
        Location c = arena.clone();
        TrialMobs.fx(TrialMobs.F_AWAKEN, c, palette, (float) radius, 0, 0);
        Fx.sound("block.beacon.activate", 3, 0.6, c);
        Fx.sound("block.trial_spawner.ominous_activate", 3, 0.8, c);
    }

    /** and carried back, to where each of them stood */
    void returnHome() {
        if (!moved) return;
        for (UUID u : new ArrayList<>(back.keySet())) {
            Player p = Bukkit.getPlayer(u);
            if (p == null || !p.isOnline() || p.isDead() || !TrialRealm.isArena(p.getWorld())) continue;
            Location l = back.get(u);
            p.teleport(l == null ? origin.clone().add(0.5, 1, 0.5) : l);
            p.setFallDistance(0);
            Vars.delete("trial.return::" + D.u(p));
            ModNet.veil(p, 2, veilRgb(), 40);
        }
    }

    void veilOut(int ticks) {
        if (!moved) return;
        for (Player p : sealedPlayers()) if (TrialRealm.isArena(p.getWorld())) ModNet.veil(p, 1, veilRgb(), ticks);
    }

    // ------------------------------------------------------------------ starting one

    /** after a sacrifice: true if a trial began (the reward waits for it), false to give the reward now */
    static boolean begin(Player p, int reward, Location shrine, double mood, List<ItemStack> offered, boolean spirit) {
        if (shrine == null || shrine.getWorld() == null || !p.isOnline()) return false;
        if (Vars.isTrue("shrine.trials.off")) return false;
        if (of(p) != null) return false;
        for (Trial t : ACTIVE) if (t.center.getWorld() == shrine.getWorld() && TrialMobs.flat(t.center, shrine) < RADIUS * 2.5) return false;
        Trial t = new Trial(p, reward, shrine, mood, offered, spirit);
        ACTIVE.add(t);
        // a Spirit World shrine's white floor will bloom into a meadow under a sky of its own
        if (spirit) t.bloom = new TrialBloom(shrine, (int) t.radius, t.theme == TrialRealm.ROT, t.theme == TrialRealm.ECLIPSE);
        t.awaken();
        return true;
    }

    static Trial of(Player p) {
        for (Trial t : ACTIVE) if (t.party.contains(p.getUniqueId())) return t;
        return null;
    }

    void plan() {
        int sp = reward;
        int n = party.size();
        hpScale = (1 + 0.35 * (n - 1)) * (1 + Math.min(0.5, sp * 0.03));
        dmgScale = 1 + Math.min(0.4, sp * 0.025);
        List<String> special = new ArrayList<>(List.of("echo", "rival", "glean"));
        Collections.shuffle(special);
        phases.add(phase("wave1"));
        if (sp <= 2) phases.add(phase(special.get(0)));
        else {
            phases.add(phase(special.get(0)));
            phases.add(phase("wave2"));
            phases.add(phase(special.get(1)));
            if (sp >= 9) phases.add(phase(special.get(2)));
            if (sp >= 6) phases.add(phase("keeper"));
        }
        if (style == S_CORRUPT) phases.add(Math.max(1, phases.size() - (phases.get(phases.size() - 1).id.equals("keeper") ? 1 : 0)), phase("offering"));
        for (Phase ph : phases) par += ph.par + 60;
        limit = (int) (par * 1.8) + 1200;
    }

    Phase phase(String id) {
        return switch (id) {
            case "wave1" -> new Phase(id, "ᴛʜᴇ ғɪʀsᴛ ᴡᴀᴠᴇ", "The shrine's spirits come to test you", 600);
            case "wave2" -> new Phase(id, "ᴛʜᴇ sᴇᴄᴏɴᴅ ᴡᴀᴠᴇ", "The vowed knights join them", 700);
            case "echo" -> new Phase(id, "ʏᴏᴜʀ ᴏᴡɴ ᴇᴄʜᴏ", "The shrine remembers you. Beat yourself", 800);
            case "rival" -> new Phase(id, "ᴛʜᴇ ʀɪᴠᴀʟ", "A spirit of the authority that opposes yours", 1000);
            case "glean" -> new Phase(id, "ᴛʜᴇ ɢʟᴇᴀɴᴇʀs", "Thieves of light are carrying off your reward", 700);
            case "offering" -> new Phase(id, "ᴀ ᴄᴏʀʀᴜᴘᴛᴇᴅ ᴏғғᴇʀɪɴɢ", "The shrine's mood was foul. What you gave turns on you", 800);
            default -> new Phase(id, "ᴋᴇᴇᴘᴇʀ ᴏғ ᴛʜᴇ sʜʀɪɴᴇ", "It decides if you are worthy", 2200);
        };
    }

    // ------------------------------------------------------------------ who's in

    boolean inside(Location l) {
        return l.getWorld() == center.getWorld() && TrialMobs.flat(l, center) <= radius && Math.abs(l.getY() - center.getY()) < 14;
    }

    static boolean playing(Player p) {
        return p.isOnline() && !p.isDead() && (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE);
    }

    Player ownerPlayer() { return Bukkit.getPlayer(owner); }

    /** everyone the spirits fight: the party and any intruders */
    List<Player> targets() {
        List<Player> out = new ArrayList<>();
        for (UUID u : party) { Player p = Bukkit.getPlayer(u); if (p != null && playing(p) && inside(p.getLocation())) out.add(p); }
        for (UUID u : intruders) { Player p = Bukkit.getPlayer(u); if (p != null && playing(p) && inside(p.getLocation())) out.add(p); }
        return out;
    }

    /** new creatures join the list after this tick's loop (some are summoned by others mid-loop) */
    final List<TrialMobs.TM> joining = new ArrayList<>();

    void spawn(TrialMobs.TM m) { if (m != null) joining.add(m); }

    void banner(String text) { alert = text; alertId++; }

    void escaped(TrialMobs.Gleaner g) {
        lost += g.carry;
        banner("ᴀ ɢʟᴇᴀɴᴇʀ ᴇsᴄᴀᴘᴇᴅ");
        for (UUID u : party) { Player p = Bukkit.getPlayer(u); if (p != null) Txt.send(p, "&6A Gleaner slipped away with part of your reward."); }
    }

    // ------------------------------------------------------------------ the shrine wakes

    void awaken() {
        Location c = center.clone().add(0.5, 0, 0.5);
        TrialMobs.fx(TrialMobs.F_AWAKEN, c, palette, (float) radius, 0, 0);
        Fx.sound("block.trial_spawner.ominous_activate", 3, 0.7, c);
        Fx.sound("block.beacon.activate", 3, 0.5, c);
        Fx.sound("block.respawn_anchor.set_spawn", 2, 0.6, c);
        // what was given rises off the altar and spirals into the shrine
        List<ItemStack> show = new ArrayList<>();
        for (ItemStack i : offered) if (show.size() < 14) { ItemStack one = i.clone(); one.setAmount(1); show.add(one); }
        for (int i = 0; i < show.size(); i++) {
            ItemStack it = show.get(i);
            double a = i * Math.PI * 2 / show.size();
            Location at = c.clone().add(Math.cos(a) * 3, 1.2, Math.sin(a) * 3);
            ItemDisplay d = at.getWorld().spawn(at, ItemDisplay.class, x -> {
                x.setItemStack(it);
                x.setPersistent(false);
                x.setTeleportDuration(2);
                x.setBrightness(new Display.Brightness(15, 15));
                x.setGlowing(true);
                x.setGlowColorOverride(org.bukkit.Color.fromRGB(palette));
            });
            spiral.add(d);
        }
        for (UUID u : party) {
            Player p = Bukkit.getPlayer(u);
            if (p == null) continue;
            Txt.send(p, "<##A1FFFF>...but it will not give freely. &e" + (u.equals(owner) ? "Prove yourself." : "You stand with " + ownerName + "."));
        }
    }

    void spiralTick() {
        Location c = center.clone().add(0.5, 0, 0.5);
        double k = Math.min(1, stageAge / 55.0);
        for (int i = 0; i < spiral.size(); i++) {
            ItemDisplay d = spiral.get(i);
            if (!d.isValid()) continue;
            double a = i * Math.PI * 2 / spiral.size() + stageAge * 0.12 * (1 + k * 2);
            double r = 3 * (1 - k * k);
            Location at = c.clone().add(Math.cos(a) * r, 1.2 + k * 2.8 + Math.sin(stageAge * 0.2 + i) * 0.15, Math.sin(a) * r);
            d.teleport(at);
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(2);
            float s = (float) (0.7 * (1 - k * 0.6));
            d.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(), new Quaternionf().rotateY(stageAge * 0.3f + i),
                    new org.joml.Vector3f(s, s, s), new Quaternionf()));
        }
        if (stageAge == 56) {
            for (ItemDisplay d : spiral) d.remove();
            spiral.clear();
            Location top = c.clone().add(0, 4, 0);
            TrialMobs.fx(TrialMobs.F_POP, top, palette, 3f, 0, 0);
            TrialMobs.fx(TrialMobs.F_PILLAR, c, palette, 2.5f, 0, 0);
            TrialMobs.fx(TrialMobs.F_WAVE, c.clone().add(0, 0.1, 0), palette, (float) radius, 18, 0);
            Fx.sound("block.bell.resonate", 3, 0.6, c);
            Fx.sound("entity.warden.sonic_boom", 1, 1.6, c);
            banner("ᴛʜᴇ ᴛʀɪᴀʟ ʙᴇɢɪɴs");
        }
    }

    // ------------------------------------------------------------------ every tick

    static void tickAll() {
        for (Trial t : new ArrayList<>(ACTIVE)) {
            try { t.tick(); } catch (Throwable e) {
                AuthorityPlugin.get().getLogger().log(java.util.logging.Level.WARNING, "shrine trial failed", e);
                t.fail("Something went wrong with the trial.");
            }
        }
    }

    void tick() {
        age++;
        stageAge++;
        if (stage != G_AWAKEN && stage < G_WON) elapsed++;
        for (Runnable r : new ArrayList<>(pending)) r.run();
        pending.clear();
        if (stage < G_WON) {
            Player o = ownerPlayer();
            if (o == null || !o.isOnline()) { fail(ownerName + " left the trial."); return; }
            if (o.isDead()) { fail(ownerName + " fell."); return; }
            if (elapsed > limit) { fail("The light ran out."); return; }
            if (age % 10 == 0) people();
            walls();
        }
        mobs.addAll(joining);
        joining.clear();
        for (Iterator<TrialMobs.TM> it = mobs.iterator(); it.hasNext(); ) {
            TrialMobs.TM m = it.next();
            if (!m.alive() && !(m instanceof TrialMobs.Keeper k && k.dieFor > 0)) { it.remove(); continue; }
            m.tick();
        }
        switch (stage) {
            case G_AWAKEN -> {
                spiralTick();
                if (bloom != null && stageAge == 20) {
                    bloom.bloom(50);
                    Location c = center.clone().add(0.5, 0, 0.5);
                    TrialMobs.fx(TrialMobs.F_BLOOM, c, theme == TrialRealm.ROT ? 0x8A4AB0 : theme == TrialRealm.ECLIPSE ? 0xFF9A50 : 0x8FD86A, (float) radius, 50, 0);
                    Fx.sound("block.azalea_leaves.place", 3, 0.6, c);
                    Fx.sound("block.amethyst_block.resonate", 3, 0.5, c);
                    Fx.sound("entity.player.levelup", 1.5, 0.5, c);
                }
                if (arena == null) { if (stageAge >= 110) nextPhase(); }
                else if (!moved) {
                    // the world comes apart round them, then they're somewhere else
                    if (stageAge == 34) for (Player p : sealedPlayers()) ModNet.veil(p, 1, veilRgb(), 30);
                    if (stageAge > 64 && !arenaReady && stageAge % 20 == 0) for (Player p : sealedPlayers()) ModNet.veil(p, 1, veilRgb(), 1);
                    if (stageAge >= 64 && arenaReady) { transport(); stageAge = 64; }
                    else if (stageAge > 260) { arena = null; stageAge = 100; }   // the arena never got ready: fight here
                } else if (stageAge >= 64 + 50) nextPhase();
            }
            case G_INTRO -> intro();
            case G_FIGHT -> {
                if (spawning <= 0 && mobs.isEmpty() && joining.isEmpty()) {
                    if (phase >= phases.size() - 1) win();
                    else {
                        stage = G_BREAK;
                        stageAge = 0;
                        banner("ᴛʜᴇ sʜʀɪɴᴇ ʙʀᴇᴀᴛʜᴇs");
                        Fx.sound("block.beacon.ambient", 3, 1.4, center);
                        for (Player p : targets()) if (party.contains(p.getUniqueId())) U.potion(p, PotionEffectType.REGENERATION, 2, 60);
                    }
                }
            }
            case G_BREAK -> { if (stageAge >= 60) nextPhase(); }
            case G_WON -> {
                if (stageAge == 50) payOut();
                if (!moved) { if (stageAge >= 70) end(); }
                else {
                    if (stageAge == 70) veilOut(26);
                    if (stageAge >= 96) { returnHome(); end(); }
                }
            }
            case G_FAILED -> {
                if (!moved) { if (stageAge >= 50) end(); }
                else {
                    if (stageAge == 24) veilOut(26);
                    if (stageAge >= 50) { returnHome(); end(); }
                }
            }
            default -> {}
        }
        if (age % 5 == 0) hud();
    }

    /** the dead and the gone are out (nobody new comes in: the wall is sealed both ways) */
    void people() {
        party.removeIf(u -> { if (u.equals(owner)) return false; Player p = Bukkit.getPlayer(u); return p == null || p.isDead(); });
        intruders.removeIf(u -> { Player p = Bukkit.getPlayer(u); return p == null || p.isDead(); });
    }

    boolean sealedIn(UUID u) { return party.contains(u) || intruders.contains(u); }

    /** the wall of light: nobody inside can leave, nobody outside can get in */
    void walls() {
        for (Player p : center.getWorld().getPlayers()) {
            if (!playing(p) || sealedIn(p.getUniqueId())) continue;
            Location l = p.getLocation();
            if (Math.abs(l.getY() - center.getY()) > 14) continue;
            double d = TrialMobs.flat(l, center);
            if (d > radius + 0.6) continue;
            Vector out = l.toVector().subtract(center.toVector()).setY(0);
            out = out.lengthSquared() < 1e-4 ? new Vector(1, 0, 0) : out.normalize();
            if (d < radius - 1.5) {
                // got in somehow (flew over, a teleport we didn't catch): put back outside
                Location back = center.clone().add(0.5, 0, 0.5).add(out.clone().multiply(radius + 2));
                back.setY(center.getWorld().getHighestBlockYAt(back) + 1);
                back.setYaw(l.getYaw()); back.setPitch(l.getPitch());
                p.teleport(back);
                continue;
            }
            p.setVelocity(out.clone().multiply(0.6).setY(Math.max(0.2, p.getVelocity().getY())));
            if (age % 6 == 0) {
                TrialMobs.fx(TrialMobs.F_WALL, l.clone().add(0, 1, 0).add(out.clone().multiply(-0.4)), palette, 1, 0, 0);
                p.playSound(l, org.bukkit.Sound.BLOCK_AMETHYST_BLOCK_HIT, 1f, 0.6f);
            }
            if (warned.add(p.getUniqueId())) Txt.send(p, "&7The light won't let you in. &f" + ownerName + "&7's trial is sealed.");
        }
        List<UUID> sealed = new ArrayList<>(party);
        sealed.addAll(intruders);
        for (UUID u : sealed) {
            Player p = Bukkit.getPlayer(u);
            if (p == null || !playing(p) || p.getWorld() != center.getWorld()) continue;
            Location l = p.getLocation();
            double d = TrialMobs.flat(l, center);
            if (d < radius - 0.6) continue;
            Vector in = center.toVector().subtract(l.toVector()).setY(0).normalize();
            if (d > radius + 3) {
                // well past it (a teleport we didn't catch): back inside
                Location back = center.clone().add(0.5, 0, 0.5).subtract(in.clone().multiply(radius - 2));
                back.setY(center.getWorld().getHighestBlockYAt(back) + 1);
                back.setYaw(l.getYaw()); back.setPitch(l.getPitch());
                p.teleport(back);
                continue;
            }
            p.setVelocity(in.clone().multiply(0.55).setY(Math.max(0.2, p.getVelocity().getY())));
            if (age % 6 == 0) {
                TrialMobs.fx(TrialMobs.F_WALL, l.clone().add(0, 1, 0).subtract(in.clone().multiply(0.4)), palette, 1, 0, 0);
                p.playSound(l, org.bukkit.Sound.BLOCK_AMETHYST_BLOCK_HIT, 1f, 0.6f);
            }
            if (warned.add(u)) Txt.send(p, "&7The light holds you in. &fThere is no leaving until the trial ends.");
        }
    }

    // ------------------------------------------------------------------ phases

    void nextPhase() {
        phase++;
        stage = G_INTRO;
        stageAge = 0;
        Phase ph = phases.get(phase);
        banner(ph.title);
        Fx.sound("block.trial_spawner.about_to_spawn_item", 3, 0.6, center);
        Fx.sound("block.vault.activate", 3, 0.5, center);
        // tears open in the world where they'll come through
        tears.clear();
        int n = ph.id.equals("keeper") ? 1 : 4;
        double off = Math.random() * Math.PI * 2;
        for (int i = 0; i < n; i++) {
            double a = off + i * Math.PI * 2 / n;
            double r = ph.id.equals("keeper") ? 0 : radius * 0.62;
            Location at = center.clone().add(0.5 + Math.cos(a) * r, 0, 0.5 + Math.sin(a) * r);
            at.setY(ground(at));
            tears.add(at);
            TrialMobs.fx(TrialMobs.F_TEAR, at.clone().add(0, ph.id.equals("keeper") ? 3 : 1.6, 0), palette, ph.id.equals("keeper") ? 3f : 1.4f, 70, 0);
        }
    }

    double ground(Location at) {
        int top = at.getWorld().getHighestBlockYAt(at);
        double y = top + 1;
        if (Math.abs(y - center.getY()) > 8) y = center.getY() + 1;
        return y;
    }

    void intro() {
        Phase ph = phases.get(phase);
        if (stageAge != 40) return;
        stage = G_FIGHT;
        stageAge = 0;
        List<Runnable> spawns = new ArrayList<>();
        int n = party.size();
        Player o = ownerPlayer();
        switch (ph.id) {
            case "wave1" -> {
                for (int i = 0; i < 3 + n; i++) spawns.add(() -> spawnAt("wisp"));
                for (int i = 0; i < 1 + n; i++) spawns.add(() -> spawnAt("hollow"));
            }
            case "wave2" -> {
                for (int i = 0; i < 1 + n; i++) spawns.add(() -> spawnAt("hollow"));
                int k = 1 + (reward >= 4 ? 1 : 0) + (n > 2 ? 1 : 0);
                for (int i = 0; i < k; i++) spawns.add(() -> spawnAt("knight"));
                for (int i = 0; i < 2; i++) spawns.add(() -> spawnAt("wisp"));
            }
            case "echo" -> {
                List<Player> who = new ArrayList<>();
                if (o != null) who.add(o);
                for (UUID u : party) { Player p = Bukkit.getPlayer(u); if (p != null && p != o && who.size() < 3) who.add(p); }
                for (Player p : who) spawns.add(() -> {
                    Location at = tearAt();
                    TrialMobs.fx(TrialMobs.F_EMERGE, at.clone().add(0, 1, 0), 0xDDE6FF, 1.6f, 0, 0);
                    if (p.isOnline()) spawn(new TrialMobs.Echo(this, at, p));
                });
                for (int i = 0; i < 2; i++) spawns.add(() -> spawnAt("wisp"));
            }
            case "rival" -> {
                Integer a = o == null ? null : D.auth(o);
                int kind = TrialMobs.rivalOf(a == null ? 0 : a);
                spawns.add(() -> {
                    Location at = tearAt();
                    TrialMobs.fx(TrialMobs.F_EMERGE, at.clone().add(0, 1.5, 0), TrialMobs.RIVAL_RGB[kind], 2.4f, 0, 0);
                    spawn(new TrialMobs.Rival(this, at, kind));
                    banner(TrialMobs.RIVAL_NAME[kind]);
                });
                for (int i = 0; i < n - 1; i++) spawns.add(() -> spawnAt("hollow"));
            }
            case "glean" -> {
                // they carry half the reward between them; each one that gets away takes its share
                for (int i = 0; i < 4; i++) {
                    final int k = i;
                    spawns.add(() -> {
                        Location from = center.clone().add(0.5 + U.rnd(-2, 2), 0, 0.5 + U.rnd(-2, 2));
                        from.setY(ground(from));
                        Location esc = tears.get(k % tears.size());
                        TrialMobs.fx(TrialMobs.F_EMERGE, from.clone().add(0, 0.8, 0), 0xFFD25A, 1.2f, 0, 0);
                        spawn(new TrialMobs.Gleaner(this, from, esc, 0.125));
                    });
                }
                for (int i = 0; i < 2; i++) spawns.add(() -> spawnAt("hollow"));
            }
            case "offering" -> {
                int k = reward >= 6 ? 2 : 1;
                for (int i = 0; i < k; i++) spawns.add(() -> {
                    Location at = tearAt();
                    TrialMobs.fx(TrialMobs.F_EMERGE, at.clone().add(0, 1.5, 0), 0x8A3CFF, 2.4f, 0, 0);
                    spawn(new TrialMobs.Offering(this, at, offered));
                });
                for (int i = 0; i < 2; i++) spawns.add(() -> spawnAt("wisp"));
            }
            default -> spawns.add(() -> {
                Location at = center.clone().add(0.5, 0, 0.5);
                at.setY(ground(at));
                TrialMobs.fx(TrialMobs.F_PILLAR, at, palette, 4f, 0, 0);
                TrialMobs.fx(TrialMobs.F_EMERGE, at.clone().add(0, 3, 0), palette, 4f, 0, 0);
                Fx.sound("entity.wither.spawn", 0.8, 1.3, at);
                Fx.sound("block.trial_spawner.ominous_activate", 3, 0.5, at);
                spawn(new TrialMobs.Keeper(this, at));
            });
        }
        spawning = spawns.size();
        for (int i = 0; i < spawns.size(); i++) {
            Runnable r = spawns.get(i);
            Sched.later(1 + i * 6L, () -> {
                spawning--;
                if (!ACTIVE.contains(this) || stage != G_FIGHT) return;
                r.run();
            });
        }
    }

    int nextTear;

    Location tearAt() {
        Location t = tears.get(nextTear++ % tears.size()).clone();
        return t.add(U.rnd(-0.8, 0.8), 0, U.rnd(-0.8, 0.8));
    }

    void spawnAt(String what) {
        Location at = tearAt();
        TrialMobs.fx(TrialMobs.F_EMERGE, at.clone().add(0, 1.2, 0), palette, 1.3f, 0, 0);
        Fx.sound("block.trial_spawner.spawn_mob", 1.5, 0.8, at);
        spawn(TrialMobs.make(what, this, at));
    }

    // ------------------------------------------------------------------ the end

    void win() {
        stage = G_WON;
        stageAge = 0;
        Location c = center.clone().add(0.5, 0, 0.5);
        TrialMobs.fx(TrialMobs.F_VICTORY, c, palette, (float) radius, 0, 0);
        Fx.sound("ui.toast.challenge_complete", 2, 1, c);
        Fx.sound("block.beacon.power_select", 3, 1.2, c);
        Fx.sound("block.trial_spawner.eject_item", 3, 0.8, c);
        gotReward = (int) Math.max(0, Math.round(reward * (1 - lost)));
        if (elapsed <= par) bonus = Math.max(1, (int) Math.round(reward * 0.25));
        banner(bonus > 0 ? "ᴛʀɪᴀʟ ᴄʟᴇᴀʀᴇᴅ: sᴡɪғᴛ" : "ᴛʀɪᴀʟ ᴄʟᴇᴀʀᴇᴅ");
    }

    void payOut() {
        String time = clock(elapsed), parT = clock(par);
        for (UUID u : party) {
            Player p = Bukkit.getPlayer(u);
            if (p == null || !p.isOnline()) continue;
            boolean mine = u.equals(owner);
            int base = mine ? gotReward : Math.max(1, (int) Math.round(gotReward / 3.0));
            int extra = bonus > 0 ? (mine ? bonus : 1) : 0;
            Txt.send(p, "<##A1FFFF>Trial cleared in &e" + time + " &7(par " + parT + ")"
                    + (extra > 0 ? "&6&l  SWIFT! &e+" + extra + "⌀ bonus" : ""));
            if (mine && lost > 0) Txt.send(p, "&7The Gleaners got away with &c" + (reward - gotReward) + "⌀&7 of it.");
            int total = base + extra;
            if (total > 0) Shrine.awardSkillPoints(p, total);
        }
    }

    void fail(String why) {
        if (stage >= G_WON) return;
        stage = G_FAILED;
        stageAge = 0;
        Location c = center.clone().add(0.5, 0, 0.5);
        TrialMobs.fx(TrialMobs.F_FAIL, c, palette, (float) radius, 0, 0);
        Fx.sound("block.beacon.deactivate", 3, 0.5, c);
        Fx.sound("block.trial_spawner.close_shutter", 3, 0.5, c);
        mobs.addAll(joining);
        joining.clear();
        for (TrialMobs.TM m : mobs) {
            if (m.alive()) TrialMobs.fx(TrialMobs.F_POP, m.brain.getLocation().add(0, 1, 0), m.rgb, 1.2f, 0, 0);
            m.remove();
        }
        mobs.clear();
        banner("ᴛʜᴇ ᴛʀɪᴀʟ ɪs ʟᴏsᴛ");
        for (UUID u : party) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) Txt.send(p, "&c" + why + " &7The trial is lost, and the shrine keeps the offering.");
        }
    }

    void end() {
        if (bloom != null && !bloom.restoring) {
            bloom.restore(30);
            TrialMobs.fx(TrialMobs.F_UNBLOOM, center.clone().add(0.5, 0, 0.5), 0xFFFFFF, (float) radius, 30, 0);
            Fx.sound("block.beacon.deactivate", 3, 0.8, center);
        }
        mobs.addAll(joining);
        joining.clear();
        for (TrialMobs.TM m : mobs) m.remove();
        mobs.clear();
        for (ItemDisplay d : spiral) d.remove();
        spiral.clear();
        stage = Math.max(stage, G_WON);
        // one last state: the HUD plays its ending and the world's colour fades back
        for (UUID u : seen) { Player p = Bukkit.getPlayer(u); if (p != null) ModNet.trialState(p, state(p, 3)); }
        ACTIVE.remove(this);
    }

    static String clock(int ticks) {
        int s = ticks / 20;
        return (s / 60) + ":" + String.format("%02d", s % 60);
    }

    // ------------------------------------------------------------------ the HUD (70)

    void hud() {
        Set<UUID> now = new HashSet<>();
        for (Player p : center.getWorld().getPlayers()) {
            UUID u = p.getUniqueId();
            int role;
            if (party.contains(u)) role = 0;
            else if (intruders.contains(u)) role = 1;
            else if (p.getLocation().distance(center) < radius + 40) role = 2;
            else continue;
            now.add(u);
            ModNet.trialState(p, state(p, role));
            // someone new in range: show them the creatures' bodies too
            if (!seen.contains(u)) for (TrialMobs.TM m : mobs) m.auraTo(p);
        }
        // anyone who walked out of range: tell them it's over for them
        for (UUID u : seen) if (!now.contains(u)) { Player p = Bukkit.getPlayer(u); if (p != null) ModNet.trialState(p, state(p, 3)); }
        seen.clear();
        seen.addAll(now);
    }

    byte[] state(Player to, int role) {
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream o = new DataOutputStream(b);
            o.writeByte(role);
            o.writeDouble(center.getX() + 0.5); o.writeDouble(center.getY()); o.writeDouble(center.getZ() + 0.5);
            o.writeFloat((float) radius);
            o.writeByte(enraged ? 3 : style);
            o.writeInt(palette);
            o.writeByte(stage);
            o.writeByte(Math.max(0, phase + 1));
            o.writeByte(phases.size());
            Phase ph = phase >= 0 && phase < phases.size() ? phases.get(phase) : null;
            o.writeUTF(ph == null ? "ᴛʜᴇ sʜʀɪɴᴇ ᴀᴡᴀᴋᴇɴs" : ph.title);
            o.writeUTF(ph == null ? "Prove you deserve what you asked for" : ph.sub);
            o.writeInt(elapsed); o.writeInt(par); o.writeInt(limit);
            int left = 0;
            TrialMobs.TM boss = null;
            for (TrialMobs.TM m : mobs) if (m.alive()) { left++; if (m.boss() && boss == null) boss = m; }
            o.writeShort(left + Math.max(0, spawning));
            if (boss != null) {
                double max = boss.brain.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
                o.writeFloat((float) Math.max(0, boss.brain.getHealth() / max));
                o.writeUTF(boss.name);
                o.writeInt(boss.rgb);
            } else { o.writeFloat(-1); o.writeUTF(""); o.writeInt(0); }
            o.writeInt(reward);
            o.writeInt(stage == G_WON ? gotReward : 0);
            o.writeInt(bonus);
            o.writeInt(alertId);
            o.writeUTF(alert);
            o.writeUTF(ownerName);
            o.writeFloat((float) lost);
            o.writeByte(sky());
            return b.toByteArray();
        } catch (java.io.IOException e) { return new byte[0]; }
    }

    // ------------------------------------------------------------------ events

    public static void enable() {
        TrialRealm.removeDatapack(AuthorityPlugin.get());
        Sched.later(60, TrialBloom::recover);
        Sched.timer(1, 1, Trial::tickAll);
    }

    /** the server is stopping: nobody loses their reward to a restart */
    public static void shutdown() {
        for (Trial t : new ArrayList<>(ACTIVE)) {
            for (TrialMobs.TM m : t.mobs) m.remove();
            for (TrialMobs.TM m : t.joining) m.remove();
            for (ItemDisplay d : t.spiral) d.remove();
            t.returnHome();
            if (t.bloom != null) t.bloom.restoreNow();
            Player o = t.ownerPlayer();
            if (t.stage < G_WON && o != null) Vars.add("points::" + D.u(o), t.reward);
            else if (t.stage == G_WON && t.stageAge < 50 && o != null) Vars.add("points::" + D.u(o), t.gotReward + t.bonus);
        }
        ACTIVE.clear();
        for (World w : Bukkit.getWorlds()) for (Entity e : w.getEntities()) if (e.getScoreboardTags().contains("authority_trial") || e.getScoreboardTags().contains("authority_rig")) e.remove();
    }

    static Trial trialOf(TrialMobs.TM m) { return m == null ? null : m.trial; }

    /** the trial's event handlers */
    public static final class Events implements Listener {
        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void damaged(EntityDamageEvent e) {
            TrialMobs.TM m = TrialMobs.of(e.getEntity());
            if (m == null) return;
            Entity a = dev.authoritysmp.Core.attacker(e);
            // spirits don't hurt each other
            if (a != null && TrialMobs.of(a) != null) { e.setCancelled(true); return; }
            // an Echo's body passes the hit on to its mind
            if (m instanceof TrialMobs.Echo ec && e.getEntity() == ec.body) {
                e.setCancelled(true);
                if (a instanceof LivingEntity la && ec.brain.getNoDamageTicks() <= 10) {
                    ec.brain.damage(e.getDamage(), la);
                    try { ec.body.playHurtAnimation(0); } catch (Throwable ignored) {}
                }
                return;
            }
            if (e.getCause() == EntityDamageEvent.DamageCause.SUFFOCATION || e.getCause() == EntityDamageEvent.DamageCause.FALL
                    || e.getCause() == EntityDamageEvent.DamageCause.DROWNING) { e.setCancelled(true); return; }
            if (m.dying) { e.setCancelled(true); return; }
            if (m instanceof TrialMobs.Keeper k && e.getFinalDamage() >= k.brain.getHealth()) {
                e.setCancelled(true);
                k.brain.setHealth(1);
                k.collapse();
                return;
            }
            m.hurt(e.getFinalDamage(), a);
        }

        @EventHandler
        public void died(EntityDeathEvent e) {
            TrialMobs.TM m = TrialMobs.of(e.getEntity());
            if (m == null || e.getEntity() != m.brain) return;
            e.getDrops().clear();
            e.setDroppedExp(0);
            m.die();
        }

        @EventHandler(ignoreCancelled = true)
        public void burn(EntityCombustEvent e) { if (TrialMobs.of(e.getEntity()) != null) e.setCancelled(true); }

        @EventHandler(ignoreCancelled = true)
        public void transform(EntityTransformEvent e) { if (TrialMobs.of(e.getEntity()) != null) e.setCancelled(true); }

        @EventHandler
        public void playerDied(PlayerDeathEvent e) {
            Player p = e.getEntity();
            // dying in an arena: what you drop is left at the shrine you came from, not lost out there
            if (TrialRealm.isArena(p.getWorld())) {
                Object ret = Vars.get("trial.return::" + D.u(p));
                Location home = ret instanceof Location l ? l : null;
                for (Trial t : ACTIVE) if (t.back.containsKey(p.getUniqueId())) home = t.back.get(p.getUniqueId());
                // from a Spirit World shrine: the realm's floor is no place to leave them, so they wait where you respawn
                if (home != null && SpiritWorld.realm(home)) home = SpiritWorld.homeOf(p);
                if (home != null && home.getWorld() != null) {
                    List<ItemStack> drops = new ArrayList<>(e.getDrops());
                    e.getDrops().clear();
                    Location at = home;
                    for (ItemStack it : drops) at.getWorld().dropItemNaturally(at, it);
                    int xp = e.getDroppedExp();
                    e.setDroppedExp(0);
                    if (xp > 0) at.getWorld().spawn(at, ExperienceOrb.class, o -> o.setExperience(xp));
                }
                Vars.delete("trial.return::" + D.u(p));
            }
            for (Trial t : new ArrayList<>(ACTIVE)) {
                if (t.stage >= G_WON) continue;
                if (p.getUniqueId().equals(t.owner)) t.fail(p.getName() + " fell.");
                else if (t.party.remove(p.getUniqueId())) {
                    for (UUID u : t.party) { Player q = Bukkit.getPlayer(u); if (q != null) Txt.send(q, "&c" + p.getName() + " fell in the trial."); }
                }
            }
        }

        /** back on after a trial ended without them (a crash, a restart): home to where they stood */
        @EventHandler
        public void joined(org.bukkit.event.player.PlayerJoinEvent e) {
            Player p = e.getPlayer();
            Sched.later(5, () -> {
                if (!p.isOnline() || !TrialRealm.isArena(p.getWorld())) return;
                for (Trial t : ACTIVE) if (t.sealedIn(p.getUniqueId())) return;
                Object ret = Vars.get("trial.return::" + D.u(p));
                Location home = ret instanceof Location l && l.getWorld() != null ? l : Bukkit.getWorlds().get(0).getSpawnLocation();
                p.teleport(home);
                Vars.delete("trial.return::" + D.u(p));
            });
        }

        /** the arenas can't be dug up or built on (except by ops in creative) */
        static boolean guarded(Location l) {
            if (TrialRealm.isArena(l.getWorld())) return true;
            for (TrialBloom b : TrialBloom.LIVE) if (!b.restoring && b.inside(l)) return true;
            return false;
        }

        @EventHandler(ignoreCancelled = true)
        public void dig(org.bukkit.event.block.BlockBreakEvent e) {
            if (guarded(e.getBlock().getLocation()) && e.getPlayer().getGameMode() != GameMode.CREATIVE) e.setCancelled(true);
        }

        @EventHandler(ignoreCancelled = true)
        public void build(org.bukkit.event.block.BlockPlaceEvent e) {
            if (guarded(e.getBlock().getLocation()) && e.getPlayer().getGameMode() != GameMode.CREATIVE) e.setCancelled(true);
        }

        @EventHandler(ignoreCancelled = true)
        public void pour(org.bukkit.event.player.PlayerBucketEmptyEvent e) {
            if (guarded(e.getBlock().getLocation()) && e.getPlayer().getGameMode() != GameMode.CREATIVE) e.setCancelled(true);
        }

        @EventHandler
        public void quit(PlayerQuitEvent e) {
            for (Trial t : new ArrayList<>(ACTIVE)) {
                if (e.getPlayer().getUniqueId().equals(t.owner)) t.fail(e.getPlayer().getName() + " left the trial.");
                else t.party.remove(e.getPlayer().getUniqueId());
            }
        }

        /** no teleporting out through the wall, or in (pearls, chorus fruit, /home and the like; ops still can) */
        @EventHandler(ignoreCancelled = true)
        public void teleport(PlayerTeleportEvent e) {
            Player p = e.getPlayer();
            if (p.isOp() || e.getTo() == null) return;
            for (Trial t : ACTIVE) {
                if (t.stage >= G_WON) continue;
                boolean sealed = t.sealedIn(p.getUniqueId());
                boolean toIn = t.inside(e.getTo()), fromIn = t.inside(e.getFrom());
                if ((sealed && !toIn) || (!sealed && toIn && !fromIn)) {
                    e.setCancelled(true);
                    Txt.send(p, "&7The light won't let you through.");
                    return;
                }
            }
        }
    }
}
