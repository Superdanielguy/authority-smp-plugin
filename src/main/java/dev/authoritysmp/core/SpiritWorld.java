package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The realms beyond the world, each its own dimension reached through rifts, each dropping you somewhere random:
 * <ul>
 * <li>the Spirit World: endless white light (white sky, white fog close round you, an invisible floor). Orbs in your
 * authority's colour lead you to a shrine that rises for you (and fades when you leave); its altar is the Shrine Altar
 * with the same tiers, for skill points.</li>
 * <li>the Astral Realm: a sea of grey fog under a sky of stars and nebulae (the mod draws the sky). Nothing there yet.</li>
 * </ul>
 * In either, a rift home opens near you now and then; step through to return to your spawn point. The floor can be
 * built on, never broken.
 *
 * /rift spirit [seconds] | /rift astral [seconds]: open a rift in front of you (it stays until closed, or for that long);
 * /rift close: close the nearest rift; /rift closeall.
 */
public final class SpiritWorld implements Listener {
    public static final String WORLD = "authority_spirit";
    static final int GROUND = 63;
    static final int NO_AUTH_RGB = 0xBFE8FF;

    /** where a rift leads (entry rifts), or HOME for the rifts that open inside a realm */
    enum Realm {
        HOME(0xFFE6AE, 1), SPIRIT(0xD8E8FF, 0), ASTRAL(0x9B7BFF, 2);
        final int rgb, look; // colour and the mod's style: 0 spirit light, 1 way home, 2 astral
        Realm(int rgb, int look) { this.rgb = rgb; this.look = look; }
    }

    static World spirit, astral;
    static final List<Rift> RIFTS = new ArrayList<>();
    static final Map<UUID, Long> NEXT_EXIT = new HashMap<>(), COOLDOWN = new HashMap<>();
    static int nextId = 1;
    static long tick;

    static final class Rift {
        final int id;
        final Location at;     // the middle of the rift
        final Realm to;
        long until;            // ms since epoch, or -1 for forever
        boolean closing;
        Rift(int id, Location at, Realm to, long until) { this.id = id; this.at = at; this.to = to; this.until = until; }
    }

    static boolean inRealm(Location l) { World w = l.getWorld(); return w != null && (w == spirit || w == astral); }

    static boolean inSpirit(Location l) { return spirit != null && l.getWorld() == spirit; }

    // ------------------------------------------------------------------ setup

    public static void enable(AuthorityPlugin pl) {
        Bukkit.getPluginManager().registerEvents(new SpiritWorld(), pl);
        writeDatapack(pl);
        Sched.later(1, () -> {
            spirit = find("spirit");
            astral = find("astral");
            for (World w : new World[]{spirit, astral}) {
                if (w == null) continue;
                rule(w, "doMobSpawning", "spawn_mobs", false);
                rule(w, "doFireTick", "fire_spread", false);
                rule(w, "doWeatherCycle", "advance_weather", false);
            }
            if (spirit != null) rule(spirit, "reducedDebugInfo", "reduced_debug_info", true);
            if (spirit == null || astral == null) pl.getLogger().warning("Realms: a dimension isn't loaded yet (restart once more after its datapack was written).");
            else pl.getLogger().info("Realms ready: " + spirit.getName() + ", " + astral.getName());
            loadRifts();
        });
        Bukkit.getScheduler().runTaskTimer(pl, SpiritWorld::tick, 40, 1);
        registerCommand();
    }

    static World find(String name) {
        World w = Bukkit.getWorld(new NamespacedKey("authority", name));
        if (w == null) for (World x : Bukkit.getWorlds()) if (x.getName().endsWith("authority_" + name)) w = x;
        return w;
    }

    /** called while the plugin loads, before any world does: an older Spirit World ground is cleared once */
    public static void preload(AuthorityPlugin pl) {
        File done = new File(pl.getDataFolder(), "spirit-barrier.done");
        if (done.exists()) return;
        String level = "world";
        try {
            for (String l : Files.readAllLines(new File(Bukkit.getWorldContainer(), "server.properties").toPath()))
                if (l.startsWith("level-name=")) level = l.substring("level-name=".length()).trim();
        } catch (Exception ignored) {}
        for (File dim : new File[]{new File(Bukkit.getWorldContainer(), level + "/dimensions/authority/spirit"), new File(Bukkit.getWorldContainer(), WORLD),
                new File(Bukkit.getWorldContainer(), level + "/dimensions/minecraft/" + WORLD)}) {
            if (!dim.exists()) continue;
            try (java.util.stream.Stream<java.nio.file.Path> w = Files.walk(dim.toPath())) {
                for (java.nio.file.Path q : w.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(q);
            } catch (Exception e) {
                pl.getLogger().warning("couldn't clear the old Spirit World: " + e);
            }
        }
        try { done.getParentFile().mkdirs(); Files.writeString(done.toPath(), "barrier"); } catch (Exception ignored) {}
    }

    /** sets a game rule by its name (old or new spelling) without depending on the constant names */
    @SuppressWarnings({"unchecked", "removal"})
    static void rule(World w, String oldName, String newName, boolean v) {
        for (GameRule<?> r : GameRule.values()) {
            String n = r.getName().replace("_", "").toLowerCase();
            if (n.equals(oldName.toLowerCase()) || n.equals(newName.replace("_", "").toLowerCase())) {
                if (r.getType() == Boolean.class) w.setGameRule((GameRule<Boolean>) r, v);
            }
        }
    }

    /** the realms live in a small datapack in the main world: a biome, a dimension type (no day or night, no sky box,
     *  coloured fog close round you) and the dimension (a single invisible floor) for each */
    static void writeDatapack(AuthorityPlugin pl) {
        try {
            File pack = new File(Bukkit.getWorldContainer(), Bukkit.getWorlds().get(0).getName() + "/datapacks/authority_spirit");
            boolean fresh = false;
            fresh |= realm(pack, "spirit", "#ffffff", 4, 30, 1.0, "#ffffff");
            fresh |= realm(pack, "astral", "#7c7e88", 6, 46, 0.55, "#b8b4d8");
            write(new File(pack, "pack.mcmeta"), "{\"pack\":{\"description\":\"AuthoritySMP realms\",\"min_format\":[94,0],\"max_format\":[999,0]}}");
            if (fresh) pl.getLogger().warning("Realms: a new dimension is in the datapack; restart the server once more to open it.");
        } catch (Exception e) {
            pl.getLogger().warning("couldn't write the realms datapack: " + e);
        }
    }

    static boolean realm(File pack, String name, String fog, double fogStart, double fogEnd, double light, String lightColor) throws Exception {
        String atts = "    \"minecraft:visual/sky_color\": \"" + fog + "\",\n    \"minecraft:visual/fog_color\": \"" + fog + "\",\n"
                + "    \"minecraft:visual/water_fog_color\": \"" + fog + "\",\n    \"minecraft:visual/fog_start_distance\": " + fogStart + ",\n"
                + "    \"minecraft:visual/fog_end_distance\": " + fogEnd + ",\n    \"minecraft:visual/sky_light_color\": \"" + lightColor + "\",\n"
                + "    \"minecraft:visual/sky_light_factor\": 1.0,\n    \"minecraft:visual/ambient_light_color\": \"" + lightColor + "\",\n"
                + "    \"minecraft:visual/cloud_color\": \"#00ffffff\"";
        String biome = "{\n  \"has_precipitation\": false,\n  \"temperature\": 0.8,\n  \"downfall\": 0.0,\n  \"attributes\": {\n" + atts + "\n  },\n"
                + "  \"effects\": {\"water_color\": \"" + fog + "\", \"grass_color\": \"" + fog + "\", \"foliage_color\": \"" + fog + "\"},\n"
                + "  \"spawners\": {},\n  \"spawn_costs\": {},\n  \"carvers\": [],\n  \"features\": []\n}\n";
        String type = "{\n  \"ambient_light\": " + light + ",\n  \"attributes\": {\n" + atts + ",\n"
                + "    \"minecraft:gameplay/bed_rule\": {\"can_set_spawn\": \"never\", \"can_sleep\": \"never\", \"explodes\": false},\n"
                + "    \"minecraft:gameplay/respawn_anchor_works\": false\n  },\n"
                + "  \"coordinate_scale\": 1.0,\n  \"has_ceiling\": false,\n  \"has_ender_dragon_fight\": false,\n  \"has_fixed_time\": true,\n"
                + "  \"has_skylight\": true,\n  \"height\": 256,\n  \"infiniburn\": \"#minecraft:infiniburn_overworld\",\n  \"logical_height\": 256,\n"
                + "  \"min_y\": 0,\n  \"monster_spawn_block_light_limit\": 0,\n  \"monster_spawn_light_level\": 0,\n  \"skybox\": \"none\",\n  \"timelines\": []\n}\n";
        String dim = "{\n  \"type\": \"authority:" + name + "\",\n  \"generator\": {\n    \"type\": \"minecraft:flat\",\n    \"settings\": {\n"
                + "      \"biome\": \"authority:" + name + "\",\n      \"features\": false,\n      \"lakes\": false,\n      \"structure_overrides\": [],\n"
                + "      \"layers\": [{\"block\": \"minecraft:air\", \"height\": " + GROUND + "}, {\"block\": \"minecraft:barrier\", \"height\": 1}]\n"
                + "    }\n  }\n}\n";
        boolean fresh = !new File(pack, "data/authority/dimension/" + name + ".json").exists();
        write(new File(pack, "data/authority/worldgen/biome/" + name + ".json"), biome);
        write(new File(pack, "data/authority/dimension_type/" + name + ".json"), type);
        write(new File(pack, "data/authority/dimension/" + name + ".json"), dim);
        return fresh;
    }

    static void write(File f, String text) throws Exception {
        f.getParentFile().mkdirs();
        if (f.exists() && Files.readString(f.toPath()).equals(text)) return;
        Files.writeString(f.toPath(), text);
    }

    // ------------------------------------------------------------------ shrines: one rises for each visitor to the Spirit World, and fades when they leave

    static final class Shrine {
        final Location center;
        final List<Block> placed = new ArrayList<>();
        boolean ready;
        Shrine(Location center) { this.center = center; }
    }

    static final Map<UUID, Shrine> SHRINES = new HashMap<>();

    /** the middle of this player's Spirit World shrine (null if none stands) */
    public static Location shrineCenter(Player p) {
        Shrine sh = SHRINES.get(p.getUniqueId());
        return sh == null || !sh.ready ? null : sh.center.clone();
    }
    static final java.util.Set<Block> SHRINE_BLOCKS = new java.util.HashSet<>();

    static void raiseShrine(Player p) {
        if (spirit == null || SHRINES.containsKey(p.getUniqueId())) return;
        Shrine sh = new Shrine(p.getLocation());
        SHRINES.put(p.getUniqueId(), sh);
        tryShrine(p, sh, 0);
    }

    /** picks a spot 220-420 blocks off; if anything has been built there (or another shrine stands there) it looks again */
    static void tryShrine(Player p, Shrine sh, int attempt) {
        if (SHRINES.get(p.getUniqueId()) != sh || !p.isOnline() || !inSpirit(p.getLocation())) return;
        if (attempt >= 16) { SHRINES.remove(p.getUniqueId()); return; }   // all built over: the orbs try again in a bit
        double a = Math.random() * Math.PI * 2, d = 220 + Math.random() * 200;
        int cx = (int) Math.floor(p.getLocation().getX() + Math.cos(a) * d), cz = (int) Math.floor(p.getLocation().getZ() + Math.sin(a) * d);
        java.util.concurrent.CompletableFuture<?>[] loads = new java.util.concurrent.CompletableFuture<?>[9];
        int i = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) loads[i++] = spirit.getChunkAtAsync((cx >> 4) + dx, (cz >> 4) + dz);
        java.util.concurrent.CompletableFuture.allOf(loads).thenRun(() -> Sched.later(1, () -> {
            if (SHRINES.get(p.getUniqueId()) != sh) return;
            if (!clear(cx, cz)) { tryShrine(p, sh, attempt + 1); return; }
            sh.center.setX(cx + 0.5); sh.center.setY(GROUND + 1); sh.center.setZ(cz + 0.5); sh.center.setWorld(spirit);
            sh.ready = true;
            for (int x = -13; x <= 13; x++) for (int z = -13; z <= 13; z++) {
                double dd = Math.hypot(x, z);
                for (int y = GROUND + 1; y <= GROUND + 12; y++) {
                    String b = shrine(x, y - GROUND - 1, z, dd);
                    if (b == null) continue;
                    Block bl = spirit.getBlockAt(cx + x, y, cz + z);
                    bl.setBlockData(Bukkit.createBlockData(b), false);
                    sh.placed.add(bl);
                    SHRINE_BLOCKS.add(bl);
                }
            }
            shrineAt(p, sh.center);
        }));
    }

    /** nothing at all above the floor where the shrine would stand (with a block of space round it) */
    static boolean clear(int cx, int cz) {
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) {
            if (Math.hypot(x, z) > 13.6) continue;
            for (int y = GROUND + 1; y <= GROUND + 13; y++)
                if (!spirit.getBlockAt(cx + x, y, cz + z).getType().isAir()) return false;
        }
        return true;
    }

    /** 39: where your shrine stands (or that it's gone), for the mod */
    static void shrineAt(Player p, Location c) {
        if (p == null || !p.isOnline() || !ModNet.hasMod(p)) return;
        p.sendPluginMessage(AuthorityPlugin.get(), ModNet.CHANNEL, ModNet.bytes(39, o -> {
            o.writeBoolean(c != null);
            o.writeInt(c == null ? 0 : c.getBlockX()); o.writeInt(c == null ? 0 : c.getBlockY()); o.writeInt(c == null ? 0 : c.getBlockZ());
        }));
    }

    static void lowerShrine(UUID u) {
        Shrine sh = SHRINES.remove(u);
        if (sh == null) return;
        shrineAt(Bukkit.getPlayer(u), null);
        for (Block b : sh.placed) {
            SHRINE_BLOCKS.remove(b);
            b.setType(Material.AIR, false);
        }
        if (sh.ready) sh.center.getWorld().playSound(sh.center, Sound.BLOCK_BEACON_DEACTIVATE, 2f, 0.5f);
    }

    /** the shrine's shape, from its floor (y 0) up: a round white terrace, eight glowing pillars, a beacon altar */
    static String shrine(int dx, int y, int dz, double d) {
        if (d > 12.5) return null;
        if (y == 0) return d > 11 ? "minecraft:chiseled_quartz_block" : (Math.floorMod(dx + dz, 2) == 0 ? "minecraft:quartz_bricks" : "minecraft:smooth_quartz");
        if (y == 1 && d > 11.2) return Math.floorMod(dx * 3 + dz, 4) == 0 ? "minecraft:end_rod" : null;
        if (y == 1 && Math.abs(dx) <= 1 && Math.abs(dz) <= 1) return "minecraft:iron_block";
        if (y == 1 && Math.abs(dx) <= 2 && Math.abs(dz) <= 2)
            return "minecraft:quartz_stairs[facing=" + (Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? "west" : "east") : (dz > 0 ? "north" : "south")) + "]";
        if (y == 2 && dx == 0 && dz == 0) return "minecraft:beacon";
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            if (Math.hypot(dx - Math.cos(a) * 8.5, dz - Math.sin(a) * 8.5) < 1.1) {
                if (y >= 1 && y <= 9) return y == 9 ? "minecraft:pearlescent_froglight" : "minecraft:quartz_pillar";
                if (y == 10) return "minecraft:end_rod";
            }
        }
        return null;
    }

    /** the altar: the Shrine Altar (same tiers and worth), this shrine's own */
    @EventHandler
    public void altar(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null || e.getClickedBlock().getType() != Material.BEACON) return;
        if (!inSpirit(e.getClickedBlock().getLocation()) || !SHRINE_BLOCKS.contains(e.getClickedBlock())) return;
        e.setCancelled(true);
        if (e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        dev.authoritysmp.auth.Shrine.openSpiritAltar(e.getPlayer());
    }

    /** an offering was accepted: a burst in your colour (the mod) */
    public static void offered(Player p) {
        if (ModNet.hasMod(p)) p.sendPluginMessage(AuthorityPlugin.get(), ModNet.CHANNEL, ModNet.bytes(38, o -> { o.writeByte(2); o.writeInt(authRgb(p)); }));
        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1f, 0.8f);
    }

    // ------------------------------------------------------------------ the Rite of the Veil: a way into the Spirit World that anyone can make
    //
    //   works both ways: out here it opens into the Spirit World, in the Spirit World it opens back home (×16).
    //   a Chiseled Quartz Block as the altar, a soul torch two blocks out on each side (north, east, south, west),
    //   then right-click the altar with an Elixir Fragment. The torches burn out one by one as their flames are drawn in,
    //   and a rift tears open above the altar for 30 seconds.

    static final java.util.Set<Block> RITES = new java.util.HashSet<>();
    static final int[][] SIDES = {{0, -2}, {2, 0}, {0, 2}, {-2, 0}};

    @EventHandler
    public void rite(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        Block altar = e.getClickedBlock();
        if (altar == null || altar.getType() != Material.CHISELED_QUARTZ_BLOCK) return;
        Player p = e.getPlayer();
        org.bukkit.inventory.ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand.getType() != Material.ECHO_SHARD || !hand.isSimilar(dev.authoritysmp.Core.ELIXIR_FRAG)) return;
        e.setCancelled(true);
        if (astral != null && altar.getWorld() == astral) { Txt.send(p, "&7The veil doesn't answer here."); return; }
        Realm to = inSpirit(altar.getLocation()) ? Realm.HOME : Realm.SPIRIT;
        if (RITES.contains(altar)) return;
        for (Rift r : RIFTS) if (r.at.getWorld() == altar.getWorld() && r.at.distanceSquared(altar.getLocation()) < 16) {
            Txt.send(p, "&7The veil is already open here."); return;
        }
        List<Block> candles = candles(altar);
        if (candles == null) {
            Txt.send(p, "&7The altar needs a &bsoul torch &7two blocks out on each side: north, east, south and west.");
            p.playSound(altar.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_HIT, 1f, 0.6f);
            return;
        }
        if (spirit == null) { Txt.send(p, "&cThat realm isn't open yet (the server needs one more restart)."); return; }
        if (p.getGameMode() != org.bukkit.GameMode.CREATIVE) hand.setAmount(hand.getAmount() - 1);
        RITES.add(altar);
        World w = altar.getWorld();
        Location c = altar.getLocation().add(0.5, 1.2, 0.5);
        w.playSound(c, Sound.BLOCK_SCULK_SHRIEKER_SHRIEK, 1.2f, 0.6f);
        w.playSound(c, Sound.BLOCK_BEACON_ACTIVATE, 1f, 0.5f);
        boolean[] ok = {true};
        Sched.repeat(80, 2, i -> {
            if (altar.getType() != Material.CHISELED_QUARTZ_BLOCK) { ok[0] = false; return false; }
            double t = i / 80.0;
            // the candles' flames are drawn in to the altar, one after another
            int lit = 0;
            for (int k = 0; k < 4; k++) {
                Block cb = candles.get(k);
                if (!soulTorch(cb.getType())) continue;
                lit++;
                if (i >= 16 + k * 14) {
                    cb.setType(Material.AIR);   // the torch is spent: its flame goes into the altar
                    Location f = cb.getLocation().add(0.5, 0.6, 0.5);
                    w.playSound(f, Sound.BLOCK_FIRE_EXTINGUISH, 0.8f, 0.7f);
                    w.playSound(f, Sound.BLOCK_SCULK_CATALYST_BLOOM, 1f, 0.8f + k * 0.15f);
                    for (int j = 0; j <= 12; j++) {
                        Location q = f.clone().add(c.clone().subtract(f).toVector().multiply(j / 12.0));
                        w.spawnParticle(Particle.SOUL_FIRE_FLAME, q, 2, 0.03, 0.03, 0.03, 0.01);
                    }
                } else {
                    w.spawnParticle(Particle.SOUL, cb.getLocation().add(0.5, 0.7, 0.5), 1, 0.1, 0.1, 0.1, 0.01);
                }
            }
            if (lit == 0 && i < 16 + 3 * 14) { ok[0] = false; return false; }   // someone took the torches early
            // a slow spiral of souls rising off the altar, tighter and faster as it builds
            double rad = 2.2 * (1 - t) + 0.3;
            for (int k = 0; k < 3; k++) {
                double a = i * (0.25 + t * 0.4) + k * Math.PI * 2 / 3;
                w.spawnParticle(Particle.SCULK_SOUL, c.clone().add(Math.cos(a) * rad, t * 2.2, Math.sin(a) * rad), 1, 0, 0, 0, 0);
            }
            w.spawnParticle(Particle.REVERSE_PORTAL, c.clone().add(0, 1.3, 0), 4 + (int) (t * 12), 0.3, 0.3, 0.3, 0.05);
            if (i % 10 == 0) w.playSound(c, Sound.BLOCK_SCULK_SENSOR_CLICKING, 0.8f, 0.5f + (float) t);
            if (i % 20 == 0) w.playSound(c, Sound.ENTITY_WARDEN_HEARTBEAT, 1f, 0.8f + (float) t * 0.4f);
            return true;
        }, () -> {
            RITES.remove(altar);
            if (!ok[0]) {
                w.playSound(c, Sound.BLOCK_BEACON_DEACTIVATE, 1f, 0.5f);
                w.spawnParticle(Particle.SMOKE, c, 30, 0.4, 0.3, 0.4, 0.02);
                return;
            }
            Location at = altar.getLocation().add(0.5, 2.5, 0.5);
            w.spawnParticle(Particle.END_ROD, at, 60, 0.2, 0.2, 0.2, 0.25);
            w.spawnParticle(Particle.SCULK_SOUL, at, 40, 0.6, 0.6, 0.6, 0.05);
            w.playSound(at, Sound.BLOCK_SCULK_SHRIEKER_SHRIEK, 1.5f, 1.2f);
            w.playSound(at, Sound.ENTITY_ALLAY_ITEM_THROWN, 1.5f, 0.5f);
            open(at, to, 30);
        });
    }

    static boolean soulTorch(Material m) { return m == Material.SOUL_TORCH || m == Material.SOUL_WALL_TORCH; }

    /** the four soul torches round the altar (on the same level, or one up or down), or null if any side is missing */
    static List<Block> candles(Block altar) {
        List<Block> out = new ArrayList<>();
        for (int[] d : SIDES) {
            Block found = null;
            for (int dy = -1; dy <= 1 && found == null; dy++) {
                Block b = altar.getRelative(d[0], dy, d[1]);
                if (soulTorch(b.getType())) found = b;
            }
            if (found == null) return null;
            out.add(found);
        }
        return out;
    }

    // ------------------------------------------------------------------ the floor can't be broken

    static boolean generated(Block b) { return b.getY() <= GROUND || SHRINE_BLOCKS.contains(b); }

    @EventHandler(ignoreCancelled = true)
    public void breakGround(BlockBreakEvent e) { if (inRealm(e.getBlock().getLocation()) && generated(e.getBlock())) e.setCancelled(true); }

    @EventHandler(ignoreCancelled = true)
    public void explode(EntityExplodeEvent e) { if (inRealm(e.getLocation())) e.blockList().removeIf(SpiritWorld::generated); }

    @EventHandler(ignoreCancelled = true)
    public void explode(BlockExplodeEvent e) { if (inRealm(e.getBlock().getLocation())) e.blockList().removeIf(SpiritWorld::generated); }

    // ------------------------------------------------------------------ rifts

    static int authRgb(Player p) {
        int id = SkillTree.myAuth(p);
        for (SkillTree.Auth a : SkillTree.AUTHS) if (a.id() == id) return a.rgb();
        return NO_AUTH_RGB;
    }

    static Rift open(Location at, Realm to, long seconds) {
        Rift r = new Rift(nextId++, at.clone(), to, seconds > 0 ? System.currentTimeMillis() + seconds * 1000 : -1);
        RIFTS.add(r);
        at.getWorld().playSound(at, Sound.BLOCK_END_PORTAL_SPAWN, 0.6f, to == Realm.HOME ? 1.6f : 0.7f);
        at.getWorld().playSound(at, Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 1f, 0.5f);
        ModNet.send(at, ModNet.bytes(36, o -> writeRift(o, r, 2)));
        if (to != Realm.HOME) saveRifts();
        return r;
    }

    /** 36: a rift for the mod to draw: id, where, colour, style, state (0 keep alive, 1 close, 2 just opened) */
    static void writeRift(java.io.DataOutputStream o, Rift r, int state) throws java.io.IOException {
        o.writeInt(r.id);
        o.writeDouble(r.at.getX()); o.writeDouble(r.at.getY()); o.writeDouble(r.at.getZ());
        o.writeInt(r.to.rgb);
        o.writeByte(r.to.look);
        o.writeByte(state);
    }

    static void close(Rift r) {
        if (r.closing) return;
        r.closing = true;
        ModNet.send(r.at, ModNet.bytes(36, o -> writeRift(o, r, 1)));
        r.at.getWorld().playSound(r.at, Sound.BLOCK_BEACON_DEACTIVATE, 1f, 0.6f);
    }

    static void tick() {
        tick++;
        long now = System.currentTimeMillis();
        boolean save = false;
        for (Iterator<Rift> it = RIFTS.iterator(); it.hasNext(); ) {
            Rift r = it.next();
            if (r.at.getWorld() == null || r.closing) { it.remove(); continue; }
            if (r.until > 0 && now > r.until) {
                close(r);
                it.remove();
                if (r.to != Realm.HOME) save = true;
                continue;
            }
            if (!r.at.isChunkLoaded()) continue;
            if (tick % 20 == 0) ModNet.send(r.at, ModNet.bytes(36, o -> writeRift(o, r, 0)));
            if (tick % 80 == 0) r.at.getWorld().playSound(r.at, Sound.BLOCK_PORTAL_AMBIENT, 0.35f, r.to == Realm.HOME ? 1.5f : 0.6f);
            for (Player p : r.at.getWorld().getPlayers()) {
                Location l = p.getLocation();
                double dx = l.getX() - r.at.getX(), dz = l.getZ() - r.at.getZ(), dy = l.getY() + 0.9 - r.at.getY();
                if (dx * dx + dz * dz > 1.7 || Math.abs(dy) > 2.0) continue;
                if (COOLDOWN.getOrDefault(p.getUniqueId(), 0L) > now) continue;
                COOLDOWN.put(p.getUniqueId(), now + 4000);
                if (r.to == Realm.HOME) { if (inSpirit(p.getLocation())) exitSpirit(p); else goHome(p); }
                else enter(p, r.to);
            }
        }
        if (save) saveRifts();
        for (World w : new World[]{spirit, astral}) {
            if (w == null) continue;
            for (Player p : w.getPlayers()) {
                // now and then a way home opens somewhere near
                long next = NEXT_EXIT.computeIfAbsent(p.getUniqueId(), u -> now + exitWait(w == spirit));
                if (now > next) {
                    NEXT_EXIT.put(p.getUniqueId(), now + exitWait(w == spirit));
                    double a = Math.random() * Math.PI * 2, d = 16 + Math.random() * 16;
                    int x = (int) Math.floor(p.getLocation().getX() + Math.cos(a) * d), z = (int) Math.floor(p.getLocation().getZ() + Math.sin(a) * d);
                    open(new Location(w, x + 0.5, GROUND + 3.0, z + 0.5), Realm.HOME, 45);
                    p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 0.6f);
                }
                if (w == spirit && tick % 20 == 0) orbs(p);
            }
        }
    }

    /** the guiding lights: orbs in your authority's colour drifting ahead of you towards your shrine */
    static void orbs(Player p) {
        Location l = p.getLocation();
        Shrine sh = SHRINES.get(p.getUniqueId());
        if (sh == null) { if (tick % 200 == 0) raiseShrine(p); return; }
        if (!sh.ready) return;
        double dx = sh.center.getX() - l.getX(), dz = sh.center.getZ() - l.getZ(), dist = Math.hypot(dx, dz);
        int rgb = authRgb(p);
        if (dist < 16) return;
        double ux = dx / dist, uz = dz / dist;
        int k = (int) (tick / 20 % 3);
        double ahead = Math.min(7 + k * 7 + Math.random() * 2, dist - 4);
        double side = Math.sin(tick * 0.05 + k) * 1.6;
        double ox = l.getX() + ux * ahead - uz * side, oz = l.getZ() + uz * ahead + ux * side;
        double oy = GROUND + 2.6 + Math.sin(tick * 0.08 + k) * 0.4;
        if (ModNet.hasMod(p)) {
            p.sendPluginMessage(AuthorityPlugin.get(), ModNet.CHANNEL, ModNet.bytes(37, o -> {
                o.writeDouble(ox); o.writeDouble(oy); o.writeDouble(oz);
                o.writeInt(rgb);
                o.writeFloat((float) (ux * 0.09)); o.writeFloat(0f); o.writeFloat((float) (uz * 0.09));
                o.writeInt(34);
            }));
        } else {
            p.spawnParticle(Particle.DUST, ox, oy, oz, 6, 0.15, 0.15, 0.15, new Particle.DustOptions(org.bukkit.Color.fromRGB(rgb), 1.6f));
        }
    }

    /** how long until a way home opens by itself: in the Spirit World it's rare (30-60 minutes; the Rite of the Veil is
     *  the real way out), in the Astral Realm a minute or two as before */
    static long exitWait(boolean spiritWorld) {
        return spiritWorld ? 30 * 60_000L + (long) (Math.random() * 30 * 60_000L) : 60_000 + (long) (Math.random() * 90_000);
    }

    /** the Spirit World is 1:16: one block in there is a 16×16 patch out here (the Nether counts ×8 first) */
    static final int SCALE = 16;

    static void enter(Player p, Realm to) {
        World w = to == Realm.ASTRAL ? astral : spirit;
        if (w == null) { Txt.send(p, "&cThat realm isn't open yet (the server needs one more restart)."); return; }
        int x, z;
        if (to == Realm.SPIRIT) {
            Location from = p.getLocation();
            double k = from.getWorld().getEnvironment() == World.Environment.NETHER ? 8.0 / SCALE : 1.0 / SCALE;
            x = (int) Math.floor(from.getX() * k);
            z = (int) Math.floor(from.getZ() * k);
        } else {
            Random r = new Random();
            x = (r.nextBoolean() ? 1 : -1) * (2000 + r.nextInt(30000));
            z = (r.nextBoolean() ? 1 : -1) * (2000 + r.nextInt(30000));
        }
        w.getChunkAtAsync(x >> 4, z >> 4).thenAccept(ch -> {
            Location dest = new Location(w, x + 0.5, GROUND + 1, z + 0.5, p.getLocation().getYaw(), 0);
            p.teleportAsync(dest).thenAccept(ok -> {
                if (!ok) return;
                NEXT_EXIT.put(p.getUniqueId(), System.currentTimeMillis() + exitWait(to == Realm.SPIRIT));
                p.playSound(dest, Sound.BLOCK_BEACON_ACTIVATE, 1f, 0.6f);
                p.playSound(dest, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.5f);
                if (to == Realm.SPIRIT)
                    Sched.later(40, () -> { if (p.isOnline() && inSpirit(p.getLocation())) raiseShrine(p); });
                realmState(p);
            });
        });
    }

    /** leaving the Spirit World through a rift: back to the overworld at ×16, on solid ground somewhere in that patch */
    static void exitSpirit(Player p) {
        World main = Bukkit.getWorlds().get(0);
        Location at = p.getLocation();
        int cx = (int) Math.floor(at.getX()), cz = (int) Math.floor(at.getZ());
        main.getChunkAtAsync(cx, cz).thenAccept(ch -> {
            Location to = safeIn(main, cx * SCALE, cz * SCALE, at.getYaw());
            if (to == null) to = safeNear(main, cx, cz, at.getYaw());
            if (to == null) { goHome(p); return; }
            Location dest = to;
            p.teleportAsync(dest).thenAccept(ok -> {
                if (!ok) return;
                p.playSound(dest, Sound.BLOCK_BEACON_DEACTIVATE, 1f, 1.2f);
                realmState(p);
            });
        });
    }

    /** a safe spot in the 16×16 patch starting at (x0, z0), searched from the middle out; null if it's all sea or lava */
    static Location safeIn(World w, int x0, int z0, float yaw) {
        for (int ring = 0; ring <= 8; ring++)
            for (int dx = -ring; dx <= ring; dx++)
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    int x = x0 + 8 + dx, z = z0 + 8 + dz;
                    if (x < x0 || z < z0 || x >= x0 + SCALE || z >= z0 + SCALE) continue;
                    Location l = safeColumn(w, x, z, yaw);
                    if (l != null) return l;
                }
        return null;
    }

    /** the patch was water or lava: try the patches round it (those chunks load on the spot) */
    static Location safeNear(World w, int cx, int cz, float yaw) {
        for (int ring = 1; ring <= 4; ring++)
            for (int dx = -ring; dx <= ring; dx++)
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    Location l = safeIn(w, (cx + dx) * SCALE, (cz + dz) * SCALE, yaw);
                    if (l != null) return l;
                }
        return null;
    }

    static Location safeColumn(World w, int x, int z, float yaw) {
        org.bukkit.block.Block top = w.getHighestBlockAt(x, z, org.bukkit.HeightMap.MOTION_BLOCKING_NO_LEAVES);
        Material m = top.getType();
        if (!m.isSolid() || top.isLiquid() || m == Material.MAGMA_BLOCK || m == Material.CACTUS || m == Material.CAMPFIRE
                || m == Material.SOUL_CAMPFIRE || m == Material.POWDER_SNOW || m.name().contains("FIRE")) return null;
        org.bukkit.block.Block a = top.getRelative(0, 1, 0), b = top.getRelative(0, 2, 0);
        if (!a.isPassable() || !b.isPassable() || a.isLiquid() || b.isLiquid()) return null;
        if (!w.getWorldBorder().isInside(top.getLocation())) return null;
        return new Location(w, x + 0.5, top.getY() + 1, z + 0.5, yaw, 0);
    }

    /** true for the Spirit World and the Astral Realm */
    public static boolean realm(Location l) { return inRealm(l); }

    /** where this player comes back to from a realm (their respawn point, or the world's spawn) */
    public static Location homeOf(Player p) { return home(p); }

    static Location home(Player p) {
        Location home = p.getRespawnLocation();
        if (home == null || inRealm(home)) home = Bukkit.getWorlds().get(0).getSpawnLocation();
        return home;
    }

    static void goHome(Player p) {
        Location to = home(p);
        p.teleportAsync(to).thenAccept(ok -> {
            if (!ok) return;
            p.playSound(to, Sound.BLOCK_BEACON_DEACTIVATE, 1f, 1.2f);
            realmState(p);
        });
    }

    /** 38: which realm you're in, for the mod (0 none, 1 Spirit World, 3 Astral Realm; 2 = an offering accepted) */
    static void realmState(Player p) {
        if (!ModNet.hasMod(p)) return;
        World w = p.getWorld();
        int s = w == spirit && spirit != null ? 1 : w == astral && astral != null ? 3 : 0;
        p.sendPluginMessage(AuthorityPlugin.get(), ModNet.CHANNEL, ModNet.bytes(38, o -> { o.writeByte(s); o.writeInt(authRgb(p)); }));
    }

    @EventHandler
    public void changed(PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        if (e.getFrom() == spirit) lowerShrine(p.getUniqueId());
        Sched.later(5, () -> { if (p.isOnline()) realmState(p); });
    }

    @EventHandler
    public void join(org.bukkit.event.player.PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Sched.later(40, () -> { if (p.isOnline() && inRealm(p.getLocation())) realmState(p); });
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        lowerShrine(e.getPlayer().getUniqueId());
        NEXT_EXIT.remove(e.getPlayer().getUniqueId());
        COOLDOWN.remove(e.getPlayer().getUniqueId());
    }

    /** shrines never outlast the server, and nobody is left inside a realm */
    public static void disable() {
        for (UUID u : new ArrayList<>(SHRINES.keySet())) lowerShrine(u);
        for (World w : new World[]{spirit, astral}) if (w != null) for (Player p : w.getPlayers()) p.teleport(home(p));
    }

    // ------------------------------------------------------------------ saved rifts and the command

    static File riftFile() { return new File(AuthorityPlugin.get().getDataFolder(), "rifts.yml"); }

    static void loadRifts() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(riftFile());
        for (String k : y.getKeys(false)) {
            World w = Bukkit.getWorld(y.getString(k + ".world", ""));
            if (w == null) continue;
            long until = y.getLong(k + ".until", -1);
            if (until > 0 && until < System.currentTimeMillis()) continue;
            Realm to;
            try { to = Realm.valueOf(y.getString(k + ".to", "SPIRIT")); } catch (IllegalArgumentException e) { to = Realm.SPIRIT; }
            RIFTS.add(new Rift(nextId++, new Location(w, y.getDouble(k + ".x"), y.getDouble(k + ".y"), y.getDouble(k + ".z")), to, until));
        }
    }

    static void saveRifts() {
        YamlConfiguration y = new YamlConfiguration();
        int i = 0;
        for (Rift r : RIFTS) {
            if (r.to == Realm.HOME || r.closing) continue;
            String k = "r" + i++;
            y.set(k + ".world", r.at.getWorld().getName());
            y.set(k + ".x", r.at.getX()); y.set(k + ".y", r.at.getY()); y.set(k + ".z", r.at.getZ());
            y.set(k + ".to", r.to.name());
            y.set(k + ".until", r.until);
        }
        try { y.save(riftFile()); } catch (Exception ignored) {}
    }

    static void registerCommand() {
        Cmd.register("rift", List.of("rifts"), true, (s, a) -> {
            if (!(s instanceof Player p)) { Txt.send(s, "&cPlayers only."); return; }
            String sub = a.length == 0 ? "" : a[0].toLowerCase();
            switch (sub) {
                case "spirit", "astral" -> {
                    long secs = a.length > 1 ? parse(a[1]) : -1;
                    Vector f = p.getLocation().getDirection().setY(0);
                    if (f.lengthSquared() < 1e-4) f = new Vector(0, 0, 1);
                    Location at = p.getLocation().add(f.normalize().multiply(3.5)).add(0, 2.0, 0);
                    Realm to = sub.equals("astral") ? Realm.ASTRAL : Realm.SPIRIT;
                    open(at, to, secs);
                    Txt.send(p, (to == Realm.ASTRAL ? "&dA rift to the Astral Realm" : "&fA rift to the Spirit World") + " &7opened"
                            + (secs > 0 ? " for &f" + secs + "s" : "") + "&7.");
                }
                case "close" -> {
                    Rift best = null;
                    double bd = 144;
                    for (Rift r : RIFTS) if (r.at.getWorld() == p.getWorld()) {
                        double d = r.at.distanceSquared(p.getLocation());
                        if (d < bd) { bd = d; best = r; }
                    }
                    if (best == null) { Txt.send(p, "&cNo rift within 12 blocks."); return; }
                    close(best);
                    saveRifts();
                    Txt.send(p, "&7Rift closed.");
                }
                case "closeall" -> {
                    for (Rift r : RIFTS) close(r);
                    saveRifts();
                    Txt.send(p, "&7All rifts closed.");
                }
                default -> Txt.send(p, "&7/rift &fspirit&7 or &fastral &8[seconds]&7: open a rift in front of you  &8|  &7/rift &fclose&7, &fcloseall");
            }
        }, (s, a) -> a.length <= 1 ? List.of("spirit", "astral", "close", "closeall") : List.of());
    }

    static long parse(String s) {
        try { return Long.parseLong(s.replaceAll("[^0-9]", "")); } catch (NumberFormatException e) { return -1; }
    }
}
