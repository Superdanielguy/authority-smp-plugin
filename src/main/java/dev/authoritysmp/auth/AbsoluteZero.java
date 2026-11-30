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
 * stand. Over ten seconds the frost creeps outward to 32 blocks, turning the land white as it goes (the ground to snow,
 * trees to snow, water to ice), snow falls harder and harder and the fog closes in (the mod: packet 78). Everyone
 * caught in it grows colder and slower, freezing for real. Twenty-four seconds in the world hits absolute zero: a
 * white flash, and every enemy still inside is frozen solid in ice for a few seconds. Then the winter breaks and the
 * land thaws back the way it was. A long cooldown follows.
 *
 * The white land is drawn for the players (block changes sent to them, the real blocks never change), except water,
 * which really freezes so it can be walked on, and goes back to water after.
 */
public final class AbsoluteZero implements Listener {
    public static final String SKILL = "heat.skill.absolutezero";
    static final int COST = 50, SKILL_COST = 100, LOCK_SECONDS = 240;
    static final int GROW = 200, PEAK = 480, DURATION = 600; // ticks: spreading, the freeze, the end
    static final double RADIUS = 32;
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
                "&7 stand, up to &f" + (int) RADIUS + "&7 blocks. The land turns white, snow",
                "&7 falls harder and harder and the fog closes in.", "&7 Everyone caught in it grows colder and slower.",
                "&7 After &f" + PEAK / 20 + "s&7 the world hits absolute zero: every", "&7 enemy still inside is frozen solid in ice.",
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
        /** blocks drawn white for the players, and what they're drawn as (the real block is sent back after) */
        final Map<Block, BlockData> drawn = new LinkedHashMap<>();
        /** water really frozen */
        final List<Block> frozen = new ArrayList<>();
        /** columns not reached yet, nearest first */
        final List<int[]> todo = new ArrayList<>();
        int next;

        Winter(Player p) {
            caster = p;
            center = p.getLocation().clone();
            world = center.getWorld();
            int r = (int) Math.ceil(RADIUS);
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= RADIUS) todo.add(new int[]{center.getBlockX() + x, center.getBlockZ() + z, (int) Math.round(d * 100)});
            }
            todo.sort(Comparator.comparingInt(a -> a[2]));
        }

        double radiusAt(int t) {
            double k = Math.min(1, t / (double) GROW);
            return RADIUS * (1 - Math.pow(1 - k, 2.2)) + 1.5;
        }

        void start() {
            UUID id = caster.getUniqueId();
            ACTIVE.add(id);
            UNTIL.put(id, System.currentTimeMillis() + DURATION * 50L);
            Txt.title(caster, "&f&l❄ " + NAME + " &f&l❄", "<##BFE8FF>The world forgets what warmth was.", 5, 50, 15);
            Fx.sound("entity.player.hurt_freeze", 3, 0.5, center);
            Fx.sound("block.beacon.activate", 3, 0.5, center);
            Fx.sound("entity.warden.sonic_charge", 2, 1.6, center);
            Fx.sound("block.amethyst_block.resonate", 3, 0.5, center);
            Fx.sound("item.trident.thunder", 1.5, 1.8, center);
            Fx.draw(120, Particle.SNOWFLAKE, center.clone().add(0, 1, 0), U.vec(1.2, 1.5, 1.2), 0.15, true);
            Fx.draw(40, Particle.END_ROD, center.clone().add(0, 1, 0), U.vec(0.8, 1.2, 0.8), 0.1, true);
            Set<UUID> frozenSolid = new HashSet<>();
            Sched.repeat(DURATION / 2, 2, i -> {
                int t = i * 2;
                if (!caster.isOnline()) return false;
                double r = radiusAt(t);
                double k = Math.min(1, t / (double) (GROW + 80));   // how deep the winter is
                spread(r);
                if (t % 60 == 0) redraw();
                // the frost front: a ring of glittering cold at its edge while it spreads
                if (t <= GROW + 10 && i % 2 == 0) ring(r, (int) (r * 4) + 12);
                // snow over the whole winter, thicker as it goes (the mod adds its own heavy snowfall up close)
                if (i % 2 == 0) for (int n = 0; n < 6 + (int) (k * 24); n++) {
                    double a = Math.random() * Math.PI * 2, d = Math.sqrt(Math.random()) * r;
                    Location at = center.clone().add(Math.cos(a) * d, 6 + Math.random() * 8, Math.sin(a) * d);
                    world.spawnParticle(Particle.SNOWFLAKE, at, 1, 0.5, 0.5, 0.5, 0.02, null, true);
                }
                if (i % 20 == 0) {
                    Fx.sound("weather.rain.above", 1.5, 0.5, center);
                    Fx.sound("block.powder_snow.step", 2, 0.5, center);
                }
                if (i % 50 == 0) Fx.sound("entity.warden.heartbeat", 1.5, 0.4, center);
                // the caster: frost pouring off them, the heart of the winter
                if (i % 2 == 0) {
                    Location cl = caster.getLocation().add(0, 1, 0);
                    Fx.dust(4, FROST, 1.3, cl, U.vec(0.4, 0.7, 0.4), 0, false);
                    Fx.draw(3, Particle.SNOWFLAKE, cl, U.vec(0.5, 0.8, 0.5), 0.03, false);
                }
                for (Player o : world.getPlayers()) {
                    double dist = o.getLocation().distance(center);
                    boolean inside = dist <= r;
                    // everyone near sees the winter (the caster too): snow, fog, frost at the edges of their sight
                    if (dist <= r + 24 && i % 3 == 0) {
                        float depth = (float) (k * (inside ? 1 : Math.max(0, 1 - (dist - r) / 24)));
                        ModNet.winter(o, depth, 20);
                    }
                    if (!inside || o == caster || !Life.valid(caster, o)) continue;
                    // colder and colder
                    int cold = (int) (6 + 10 * k);
                    o.setFreezeTicks(Math.min(o.getMaxFreezeTicks() + 60, o.getFreezeTicks() + cold));
                    if (i % 10 == 0) {
                        U.potion(o, PotionEffectType.SLOWNESS, k > 0.75 ? 3 : k > 0.4 ? 2 : 1, 30);
                        U.potion(o, PotionEffectType.MINING_FATIGUE, 1, 30);
                        if (k > 0.5) U.potion(o, PotionEffectType.WEAKNESS, 1, 30);
                        Fx.dust(6, ICE, 1, o.getLocation().add(0, 1, 0), U.vec(0.3, 0.6, 0.3), 0, false);
                    }
                    if (i % 25 == 0) o.playSound(o.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, SoundCategory.HOSTILE, 0.6f, 0.7f);
                }
                // absolute zero
                if (t == PEAK) zero(frozenSolid);
                return true;
            }, () -> {
                ACTIVE.remove(id);
                UNTIL.remove(id);
                thaw();
            });
        }

        void ring(double r, int n) {
            for (int j = 0; j < n; j++) {
                double a = Math.random() * Math.PI * 2;
                Location at = center.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                at.setY(world.getHighestBlockYAt(at) + 1.2);
                world.spawnParticle(Particle.DUST, at, 1, 0.2, 0.3, 0.2, 0, new Particle.DustOptions(j % 3 == 0 ? SNOW : FROST, 1.6f), true);
                if (j % 4 == 0) world.spawnParticle(Particle.SNOWFLAKE, at, 1, 0.2, 0.4, 0.2, 0.03, null, true);
            }
        }

        /** the land within r turns white */
        void spread(double r) {
            Map<Location, BlockData> send = new HashMap<>();
            while (next < todo.size() && todo.get(next)[2] <= r * 100) {
                int[] c = todo.get(next++);
                int top = world.getHighestBlockYAt(c[0], c[1]);
                Block b = world.getBlockAt(c[0], top, c[1]);
                Material m = b.getType();
                if (m == Material.WATER) {
                    if (b.getBlockData() instanceof org.bukkit.block.data.Levelled lv && lv.getLevel() == 0) {
                        b.setType(Material.ICE, false);
                        frozen.add(b);
                    }
                    continue;
                }
                BlockData white = whiteFor(b);
                if (white == null) continue;
                drawn.put(b, white);
                send.put(b.getLocation(), white);
                // a plant on top of it is buried under the snow
                for (int up = 1; up <= 2; up++) {
                    Block a = b.getRelative(0, up, 0);
                    if (a.getType().isAir() || a.getType().isSolid() || a.isLiquid()) break;
                    BlockData air = Material.AIR.createBlockData();
                    drawn.put(a, air);
                    send.put(a.getLocation(), air);
                }
            }
            if (send.isEmpty()) return;
            for (Player o : world.getPlayers()) if (o.getLocation().distanceSquared(center) < (RADIUS + 96) * (RADIUS + 96)) sendAll(o, send);
        }

        /** players who came in late see it too */
        void redraw() {
            Map<Location, BlockData> all = new HashMap<>();
            for (Map.Entry<Block, BlockData> en : drawn.entrySet()) all.put(en.getKey().getLocation(), en.getValue());
            for (Player o : world.getPlayers()) if (o.getLocation().distanceSquared(center) < (RADIUS + 96) * (RADIUS + 96)) sendAll(o, all);
        }

        static void sendAll(Player o, Map<Location, BlockData> blocks) {
            List<BlockState> states = new ArrayList<>(blocks.size());
            for (Map.Entry<Location, BlockData> en : blocks.entrySet()) {
                BlockState s = en.getKey().getBlock().getState();
                s.setBlockData(en.getValue());
                states.add(s);
            }
            try { o.sendBlockChanges(states); } catch (Throwable ignored) {}
        }

        /** what a surface block looks like frozen (null: left alone) */
        static BlockData whiteFor(Block b) {
            Material m = b.getType();
            if (!m.isSolid() || !m.isOccluding()) {
                if (Tag.LEAVES.isTagged(m)) return Material.SNOW_BLOCK.createBlockData();
                return null;
            }
            if (b.getState() instanceof org.bukkit.block.TileState) return null;
            String n = m.name();
            if (n.contains("ORE") || n.endsWith("_LOG") || n.endsWith("_WOOD") || m == Material.BEDROCK) return null;
            if (n.contains("ICE")) return null;
            if (n.contains("STONE") || n.contains("DEEPSLATE") || n.contains("TERRACOTTA") || n.contains("BRICK") || m == Material.ANDESITE
                    || m == Material.GRANITE || m == Material.DIORITE || m == Material.TUFF || m == Material.CALCITE)
                return Math.random() < 0.35 ? Material.CALCITE.createBlockData() : Material.SNOW_BLOCK.createBlockData();
            return Material.SNOW_BLOCK.createBlockData();
        }

        /** the peak: every enemy still inside is frozen solid */
        void zero(Set<UUID> done) {
            Fx.sound("block.glass.break", 3, 0.5, center);
            Fx.sound("entity.player.hurt_freeze", 3, 0.4, center);
            Fx.sound("block.amethyst_block.break", 3, 0.5, center);
            Fx.sound("entity.elder_guardian.curse", 2, 1.8, center);
            Txt.title(caster, "", "<##E0F7FF>&lᴀʙsᴏʟᴜᴛᴇ ᴢᴇʀᴏ", 0, 30, 10);
            for (Player o : world.getPlayers()) {
                if (o.getLocation().distance(center) > RADIUS + 8) continue;
                ModNet.winter(o, 1.0f, 40);
                ModNet.winterFlash(o);
            }
            for (LivingEntity le : U.nearLiving(center, RADIUS)) {
                if (le == caster || !Life.valid(caster, le) || !done.add(le.getUniqueId())) continue;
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

        /** the winter breaks: the land thaws back, from the edge in */
        void thaw() {
            Fx.sound("block.beacon.deactivate", 2, 0.5, center);
            Fx.sound("weather.rain", 1.5, 1.4, center);
            for (Block b : frozen) if (b.getType() == Material.ICE) b.setType(Material.WATER);
            List<Map.Entry<Block, BlockData>> list = new ArrayList<>(drawn.entrySet());
            list.sort(Comparator.comparingDouble((Map.Entry<Block, BlockData> en) -> -en.getKey().getLocation().distanceSquared(center)));
            int steps = 20, per = Math.max(1, (list.size() + steps - 1) / steps);
            Sched.repeat(steps, 2, i -> {
                int from = (i - 1) * per, to = Math.min(list.size(), i * per);
                if (from >= to) return true;
                Map<Location, BlockData> back = new HashMap<>();
                for (Map.Entry<Block, BlockData> en : list.subList(from, to)) back.put(en.getKey().getLocation(), en.getKey().getBlockData());
                for (Player o : world.getPlayers()) if (o.getLocation().distanceSquared(center) < (RADIUS + 96) * (RADIUS + 96)) sendAll(o, back);
                return true;
            }, () -> {
                // one last full resend of the real blocks, so nothing stays white for anyone
                Map<Location, BlockData> back = new HashMap<>();
                for (Block b : drawn.keySet()) back.put(b.getLocation(), b.getBlockData());
                for (Player o : world.getPlayers()) if (o.getLocation().distanceSquared(center) < (RADIUS + 160) * (RADIUS + 160)) sendAll(o, back);
            });
        }
    }
}
