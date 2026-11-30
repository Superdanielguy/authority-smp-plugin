package dev.authoritysmp.auth;

import dev.authoritysmp.core.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

/**
 * Absolute Zero: the Path of Frost's terminal technique, the end of all warmth (think of the Beast of the End).
 * Holding a Laderite Crystal with the terminal charged, right-click: an eternal winter spreads out from where you
 * stand, 32 chunks across in twenty seconds. Everyone it reaches sees it (the mod, packet 78): a wall of frost rolls
 * past, the land is covered in snow, grass and leaves go white, real snow falls harder and harder and the fog closes
 * in. Everyone caught in it grows colder and slower, freezing for real. At 35s the world hits absolute zero: a white
 * flash, and every enemy still inside is frozen solid in ice for a few seconds. At 45s the winter breaks and the land
 * thaws. A long cooldown follows. Nothing in the world is changed: the snow is only drawn by each player's mod.
 */
public final class AbsoluteZero implements Listener {
    public static final String SKILL = "heat.skill.absolutezero";
    static final int COST = 50, SKILL_COST = 100, LOCK_SECONDS = 240;
    static final int GROW = 400, PEAK = 700, DURATION = 900; // ticks: spreading, the freeze, the end
    static final double RADIUS = 512; // 32 chunks
    static final Color FROST = Color.fromRGB(0xBFE8FF), ICE = Color.fromRGB(0x8FD3FF), SNOW = Color.fromRGB(0xF4FBFF);
    static final Set<UUID> ACTIVE = new HashSet<>();
    /** when each caster's winter ends (ms), for the action bar */
    static final Map<UUID, Long> UNTIL = new HashMap<>();

    /** the action bar while holding a Laderite Crystal (or while the winter lasts); true if it showed something */
    public static boolean bar(Player p) {
        Long until = UNTIL.get(p.getUniqueId());
        if (until != null && until > System.currentTimeMillis()) {
            Txt.actionbar(p, "<##BFE8FF>&l❄ <##E0F7FF>&lᴀʙsᴏʟᴜᴛᴇ ᴢᴇʀᴏ <##BFE8FF>&l❄ &f" + (int) Math.ceil((until - System.currentTimeMillis()) / 1000.0) + "s");
            return true;
        }
        if (!SkyUlt.laderite(U.tool(p)) || !owns(p)) return false;
        Txt.actionbar(p, "<##BFE8FF>&k&lI <##E0F7FF>&lᴀʙsᴏʟᴜᴛᴇ ᴢᴇʀᴏ <##BFE8FF>&k&lI " + UltCharge.label(p));
        return true;
    }

    public static final String NAME = "<##BFE8FF>&l‹&f※<##BFE8FF>&l› <##7FC8FF>&lᴀ<##8FD0FF>&lʙ<##A0D8FF>&ls<##B0E0FF>&lᴏ<##C0E8FF>&lʟ<##D0F0FF>&lᴜ<##E0F7FF>&lᴛ<##F0FBFF>&lᴇ "
            + "<##FFFFFF>&lᴢ<##E0F7FF>&lᴇ<##C0E8FF>&lʀ<##A0D8FF>&lᴏ";

    public static List<String> lore() {
        return List.of("&8&oThis terminal technique is the end of all warmth.", "&8&oThe user becomes the beast of eternal winter,",
                "&8&oand the world freezes around them.", "",
                "&7- &fAbsolute Zero &6&lRMB", "&7 An eternal winter spreads out from where you",
                "&7 stand, &f32 chunks&7 across. The land is buried in snow,", "&7 snow falls harder and harder and the fog closes in.",
                "&7 Everyone caught in it grows colder, and time", "&7 itself slows down for them (not for you).",
                "&7 After &f" + PEAK / 20 + "s&7 the world hits absolute zero: time", "&7 stands still and every enemy inside is", "&7 frozen solid in ice.",
                "&7 The winter lasts &f" + DURATION / 20 + "s&7.",
                "&7Tool: &bLaderite Crystal", "&8Cooldown: &a⌛ " + LOCK_SECONDS / 60 + "m &7(on top of the charge)", "&8Cost: <##2BBBE0>🧪 " + COST, "",
                "&cWarning: Terminal techniques require Laderite Crystals!");
    }

    static boolean owns(Player p) {
        return D.isAuth(p, 2) && D.skill(p, "heat.path.frost") && D.skill(p, SKILL);
    }

    @EventHandler
    public void cast(PlayerInteractEvent e) {
        if (!Wrath.rightClick(e)) return;
        Player p = e.getPlayer();
        if (!SkyUlt.laderite(U.tool(p)) || !owns(p) || ACTIVE.contains(p.getUniqueId())) return;
        if (!UltCharge.ready(p)) {
            if (UltCharge.full(p)) Txt.actionbar(p, "&bAbsolute Zero &7is still on cooldown: &f" + Txt.n(Math.ceil(Vars.num(D.ultCdKey(p), 0) / 60.0)) + "m");
            return;
        }
        if (!D.elixirGe(p, COST)) return;
        D.takeElixir(p, COST);
        UltCharge.pop(p);
        Vars.set(D.ultCdKey(p), LOCK_SECONDS);
        e.setCancelled(true);
        new Winter(p).start();
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) { ACTIVE.remove(e.getPlayer().getUniqueId()); }

    /** one cast */
    static final class Winter {
        final Player caster;
        final Location center;
        final World world;
        final Set<UUID> reached = new HashSet<>(), frozenSolid = new HashSet<>();

        Winter(Player p) {
            caster = p;
            center = p.getLocation().clone();
            world = center.getWorld();
        }

        /**
         * how fast time runs for those caught in it at tick t: it slows the deeper the winter goes, stands almost
         * still at absolute zero while they're frozen, and comes back as the winter breaks
         */
        static float timeAt(int t) {
            if (t < PEAK) return (float) (1 - 0.8 * Math.pow(t / (double) PEAK, 1.3));
            if (t < PEAK + 80) return 0.05f;
            return (float) Math.min(1, 0.2 + 0.8 * (t - PEAK - 80) / (double) (DURATION - PEAK - 80));
        }

        /** how far the frost has spread at tick t (fast at first, easing out) */
        double radiusAt(int t) {
            double k = Math.min(1, t / (double) GROW);
            return 6 + (RADIUS - 6) * (1 - Math.pow(1 - k, 1.8));
        }

        void start() {
            UUID id = caster.getUniqueId();
            ACTIVE.add(id);
            UNTIL.put(id, System.currentTimeMillis() + DURATION * 50L);
            Txt.title(caster, "&f&l❄ " + NAME + " &f&l❄", "<##BFE8FF>The world forgets what warmth was.", 5, 50, 15);
            Fx.sound("entity.player.hurt_freeze", 4, 0.5, center);
            Fx.sound("block.beacon.activate", 4, 0.5, center);
            Fx.sound("entity.warden.sonic_charge", 3, 1.6, center);
            Fx.sound("block.amethyst_block.resonate", 4, 0.5, center);
            Fx.sound("item.trident.thunder", 2, 1.8, center);
            Fx.sound("entity.elder_guardian.curse", 2, 0.5, center);
            // the beast wakes
            Fx.sound("entity.ender_dragon.growl", 3, 0.6, center);
            Fx.sound("entity.ravager.roar", 2.5, 0.5, center);
            Fx.sound("entity.breeze.wind_burst", 3, 0.5, center);
            Fx.sound("block.glass.break", 2.5, 0.5, center);
            Fx.draw(160, Particle.SNOWFLAKE, center.clone().add(0, 1, 0), U.vec(1.5, 2, 1.5), 0.25, true);
            Fx.draw(60, Particle.END_ROD, center.clone().add(0, 1, 0), U.vec(1, 1.5, 1), 0.15, true);
            Fx.dust(80, SNOW, 2.2, center.clone().add(0, 1, 0), U.vec(2, 2, 2), 0, true);
            Sched.repeat(DURATION / 2, 2, i -> {
                int t = i * 2;
                if (!caster.isOnline()) return false;
                double r = radiusAt(t);
                double k = Math.min(1, t / (double) (GROW + 100));   // how deep the winter is
                // the caster: the heart of the winter, frost pouring off them
                Location cl = caster.getLocation().add(0, 1, 0);
                Fx.dust(5, FROST, 1.4, cl, U.vec(0.45, 0.8, 0.45), 0, false);
                Fx.draw(4, Particle.SNOWFLAKE, cl, U.vec(0.6, 0.9, 0.6), 0.04, false);
                if (i % 4 == 0) Fx.draw(2, Particle.END_ROD, cl, U.vec(0.5, 0.8, 0.5), 0.01, false);
                if (i % 20 == 0) Fx.sound("block.powder_snow.step", 2, 0.5, caster.getLocation());
                for (Player o : world.getPlayers()) {
                    double dist = horizontal(o.getLocation());
                    boolean inside = dist <= r;
                    // everyone near it sees the winter (the caster too)
                    if (dist <= r + 24) ambience(o, i, t, k, inside);
                    boolean first = inside && o != caster && reached.add(o.getUniqueId());
                    if (dist <= r + 64 && (i % 5 == 0 || first)) ModNet.winter(o, center, (float) r, (float) k, 30);
                    if (first) frontHits(o);
                    if (!inside || o == caster || !Life.valid(caster, o)) continue;
                    // time itself slows for them, down to a standstill at absolute zero (the caster keeps normal time)
                    if (i % 5 == 0) ModNet.slowTime(o, timeAt(t), 30);
                    // colder and colder
                    int cold = (int) (5 + 9 * k);
                    o.setFreezeTicks(Math.min(o.getMaxFreezeTicks() + 60, o.getFreezeTicks() + cold));
                    if (i % 10 == 0) {
                        U.potion(o, PotionEffectType.SLOWNESS, k > 0.75 ? 3 : k > 0.4 ? 2 : 1, 30);
                        U.potion(o, PotionEffectType.MINING_FATIGUE, 1, 30);
                        if (k > 0.5) U.potion(o, PotionEffectType.WEAKNESS, 1, 30);
                        Fx.dust(6, ICE, 1, o.getLocation().add(0, 1, 0), U.vec(0.3, 0.6, 0.3), 0, false);
                    }
                    if (i % 25 == 0) o.playSound(o.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, SoundCategory.HOSTILE, 0.6f, 0.7f);
                }
                if (t == PEAK) zero(r);
                return true;
            }, () -> {
                ACTIVE.remove(id);
                UNTIL.remove(id);
                // the winter breaks: everyone's mod thaws the land
                Fx.sound("block.beacon.deactivate", 3, 0.5, center);
                for (Player o : world.getPlayers()) if (horizontal(o.getLocation()) <= RADIUS + 64) ModNet.winter(o, center, (float) RADIUS, 0f, 0);
            });
        }

        double horizontal(Location l) {
            if (l.getWorld() != world) return Double.MAX_VALUE;
            double dx = l.getX() - center.getX(), dz = l.getZ() - center.getZ();
            return Math.sqrt(dx * dx + dz * dz);
        }

        static final Random RNG = new Random();

        static void play(Player o, String sound, float vol, float pitch, double spread) {
            Location at = o.getLocation().add((RNG.nextDouble() - 0.5) * spread, RNG.nextDouble() * spread * 0.3, (RNG.nextDouble() - 0.5) * spread);
            o.playSound(at, sound, SoundCategory.AMBIENT, vol, pitch);
        }

        /**
         * the sound of the winter, all the time it lasts, for everyone in it (every 2 ticks): wind howling and gusting,
         * snow crunching and hissing, ice creaking and ringing round you, a deep drone under it all and, as absolute zero
         * nears, the beast's heartbeat and a rising tone. While time stands still only the ice rings.
         */
        void ambience(Player o, int i, int t, double k, boolean inside) {
            float v = (float) (inside ? 0.35 + 0.65 * k : 0.25 * k);
            boolean still = t > PEAK && t < PEAK + 80;
            if (still) {
                if (i % 12 == 0) play(o, "block.amethyst_block.chime", 1.2f, 0.5f + RNG.nextFloat() * 0.1f, 8);
                if (i % 20 == 0) play(o, "block.glass.hit", 0.6f, 0.5f, 6);
                return;
            }
            // wind: a long low howl, and gusts
            if (i % 15 == 0) play(o, "item.elytra.flying", 0.25f * v, 0.5f + RNG.nextFloat() * 0.15f, 10);
            if (i % 9 == 0 && RNG.nextFloat() < 0.6) play(o, "weather.rain.above", 0.5f * v, 0.5f, 6);
            if (RNG.nextFloat() < 0.04 * v) play(o, "entity.breeze.wind_burst", 0.5f * v, 0.5f + RNG.nextFloat() * 0.2f, 14);
            if (RNG.nextFloat() < 0.03 * v) play(o, "entity.phantom.flap", 0.6f * v, 0.5f, 10);
            // snow: crunching, hissing as it falls
            if (RNG.nextFloat() < 0.25 * v) play(o, RNG.nextBoolean() ? "block.powder_snow.step" : "block.snow.step", 0.5f * v, 0.6f + RNG.nextFloat() * 0.3f, 8);
            if (RNG.nextFloat() < 0.08 * v) play(o, "block.powder_snow.fall", 0.6f * v, 0.5f + RNG.nextFloat() * 0.3f, 10);
            // ice: creaking, cracking and ringing round you
            if (RNG.nextFloat() < 0.07 * v) play(o, "block.glass.hit", 0.5f * v, 0.5f + RNG.nextFloat() * 0.3f, 12);
            if (RNG.nextFloat() < 0.05 * v) play(o, "block.amethyst_cluster.step", 0.8f * v, 0.6f + RNG.nextFloat() * 0.4f, 10);
            if (RNG.nextFloat() < 0.035 * v) play(o, "block.amethyst_block.chime", 0.9f * v, 0.5f + RNG.nextFloat() * 0.5f, 12);
            if (RNG.nextFloat() < 0.02 * v) play(o, "block.pointed_dripstone.land", 0.7f * v, 1.6f, 12);
            // the drone of the winter under everything
            if (i % 40 == 0) {
                play(o, "block.beacon.ambient", 0.8f * v, 0.5f, 2);
                play(o, "block.conduit.ambient", 0.7f * v, 0.5f, 2);
            }
            if (i % 60 == 0) play(o, "ambient.soul_sand_valley.mood", 0.6f * v, 0.5f, 4);
            // the beast, far off, now and then
            if (RNG.nextFloat() < 0.006 * k) play(o, "entity.ender_dragon.growl", 0.35f, 0.5f, 40);
            if (RNG.nextFloat() < 0.008 * k) play(o, "entity.polar_bear.warning", 0.5f, 0.5f, 30);
            // absolute zero coming: the heartbeat quickens, a tone rises
            if (t > PEAK - 160 && t < PEAK) {
                double c = (t - (PEAK - 160)) / 160.0;
                int every = Math.max(4, (int) (20 - 14 * c));
                if (i % every == 0) play(o, "entity.warden.heartbeat", 1.0f + (float) c, 0.5f, 1);
                if (i % 10 == 0) play(o, "block.beacon.power_select", 0.4f + 0.8f * (float) c, 0.5f + 1.4f * (float) c, 2);
                if (t == PEAK - 40) play(o, "entity.warden.sonic_charge", 1.5f, 0.6f, 1);
            }
        }

        /** the wall of frost rolls past someone */
        void frontHits(Player o) {
            o.playSound(o.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, SoundCategory.AMBIENT, 1.2f, 0.5f);
            o.playSound(o.getLocation(), Sound.BLOCK_POWDER_SNOW_PLACE, SoundCategory.AMBIENT, 1.5f, 0.5f);
            o.playSound(o.getLocation(), Sound.ITEM_ELYTRA_FLYING, SoundCategory.AMBIENT, 0.6f, 1.6f);
            o.playSound(o.getLocation(), "entity.breeze.wind_burst", SoundCategory.AMBIENT, 1.2f, 0.5f);
            o.playSound(o.getLocation(), "block.glass.break", SoundCategory.AMBIENT, 0.8f, 0.6f);
            o.playSound(o.getLocation(), "block.amethyst_block.resonate", SoundCategory.AMBIENT, 1.2f, 0.5f);
        }

        /** the peak: every enemy still inside is frozen solid */
        void zero(double r) {
            Fx.sound("block.glass.break", 4, 0.5, center);
            Txt.title(caster, "", "<##E0F7FF>&lᴀʙsᴏʟᴜᴛᴇ ᴢᴇʀᴏ", 0, 30, 10);
            for (Player o : world.getPlayers()) {
                if (horizontal(o.getLocation()) > r + 16) continue;
                ModNet.winterFlash(o);
                o.playSound(o.getLocation(), Sound.BLOCK_GLASS_BREAK, SoundCategory.AMBIENT, 1.4f, 0.5f);
                o.playSound(o.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, SoundCategory.AMBIENT, 1.4f, 0.4f);
                o.playSound(o.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_BREAK, SoundCategory.AMBIENT, 1.4f, 0.5f);
                o.playSound(o.getLocation(), "entity.lightning_bolt.thunder", SoundCategory.AMBIENT, 0.8f, 1.8f);
                o.playSound(o.getLocation(), "entity.generic.explode", SoundCategory.AMBIENT, 0.6f, 0.5f);
                o.playSound(o.getLocation(), "block.respawn_anchor.deplete", SoundCategory.AMBIENT, 1.2f, 0.5f);
                o.playSound(o.getLocation(), "item.totem.use", SoundCategory.AMBIENT, 0.5f, 1.8f);
                if (o == caster || !Life.valid(caster, o) || !frozenSolid.add(o.getUniqueId())) continue;
                encase(o);
            }
            // mobs too, round the caster (the whole winter would be far too many)
            for (LivingEntity le : U.nearLiving(center, 48)) {
                if (le instanceof Player || le == caster || !Life.valid(caster, le) || !frozenSolid.add(le.getUniqueId())) continue;
                encase(le);
            }
        }

        void encase(LivingEntity le) {
            Location at = le.getLocation();
            le.setFreezeTicks(le.getMaxFreezeTicks() + 200);
            U.absoluteDamage(le, caster, 3);
            U.potion(le, PotionEffectType.SLOWNESS, 10, 70, false, false);
            U.potion(le, PotionEffectType.JUMP_BOOST, 250, 70, false, false); // jump boost 250+ stops jumping
            U.potion(le, PotionEffectType.MINING_FATIGUE, 3, 70, false, false);
            world.playSound(at, Sound.BLOCK_GLASS_PLACE, SoundCategory.PLAYERS, 1.5f, 0.6f);
            world.spawnParticle(Particle.BLOCK, at.clone().add(0, 1, 0), 40, 0.4, 0.8, 0.4, 0, Material.ICE.createBlockData(), true);
            ItemDisplay d = Disp.item(at.clone().add(0, 1, 0), new ItemStack(Material.ICE), 1.4, 2.3, 1.4, null, null, null, 2);
            Sched.repeat(35, 2, i -> {
                if (!U.alive(le)) return false;
                Location now = le.getLocation();
                if (now.distanceSquared(at) > 0.04) {
                    Location back = at.clone();
                    back.setYaw(now.getYaw());
                    back.setPitch(now.getPitch());
                    le.teleport(back);
                }
                if (d != null && d.isValid()) {
                    Location to = at.clone().add(0, 1, 0);
                    to.setYaw(0);
                    to.setPitch(0);
                    d.teleport(to);
                }
                if (i % 5 == 0) world.spawnParticle(Particle.SNOWFLAKE, at.clone().add(0, 1, 0), 4, 0.4, 0.8, 0.4, 0.01, null, true);
                return true;
            }, () -> {
                Disp.kill(d);
                world.playSound(le.getLocation(), Sound.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.2f, 0.9f);
                world.spawnParticle(Particle.BLOCK, le.getLocation().add(0, 1, 0), 30, 0.4, 0.8, 0.4, 0, Material.ICE.createBlockData(), true);
            });
        }
    }
}
