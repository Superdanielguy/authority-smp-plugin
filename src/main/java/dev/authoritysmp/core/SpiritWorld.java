package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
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
 * The Spirit World: a separate dimension where everything is white and glowing (ground, sky, fog), reached through
 * rifts. Each rift drops you somewhere random; there are no coordinates. Orbs in your authority's colour drift ahead
 * of you towards the nearest shrine, where you can offer items for skill points. The generated ground can be built on
 * but never broken. Now and then a rift home opens somewhere near you: step through it to return to your spawn point.
 *
 * /rift spawn [seconds]: opens an entry rift in front of you (forever, or for that long); /rift remove, clear, list;
 * /rift exit: an exit rift (only does anything in the Spirit World); /rift enter: go through right away.
 */
public final class SpiritWorld implements Listener {
    public static final String WORLD = "authority_spirit";
    static final int SHRINE_GRID = 640, SHRINE_Y = 66;
    static final int ENTRY_RGB = 0xB46CFF, EXIT_RGB = 0xFFD98A, NO_AUTH_RGB = 0xBFE8FF;

    static World world;
    static final List<Rift> RIFTS = new ArrayList<>();
    static final Map<UUID, Long> NEXT_EXIT = new HashMap<>(), COOLDOWN = new HashMap<>();
    static int nextId = 1;
    static long tick;

    /** a tear in the world: entry rifts lead in, exit rifts lead home */
    static final class Rift {
        final int id;
        final Location at;     // the middle of the rift (about head height)
        final boolean exit;
        long until;            // ms since epoch, or -1 for forever
        Rift(int id, Location at, boolean exit, long until) { this.id = id; this.at = at; this.exit = exit; this.until = until; }
    }

    // ------------------------------------------------------------------ setup

    public static void enable(AuthorityPlugin pl) {
        Bukkit.getPluginManager().registerEvents(new SpiritWorld(), pl);
        writeDatapack(pl);
        Sched.later(1, () -> {
            try {
                world = new WorldCreator(WORLD).environment(World.Environment.NORMAL).generator(new Gen()).biomeProvider(new OneBiome())
                        .generateStructures(false).createWorld();
            } catch (RuntimeException e) {
                pl.getLogger().warning("couldn't create the Spirit World: " + e);
            }
            if (world == null) return;
            rule("doDaylightCycle", "advance_time", false);
            rule("doWeatherCycle", "advance_weather", false);
            rule("doMobSpawning", "spawn_mobs", false);
            rule("doFireTick", "fire_spread", false);
            rule("reducedDebugInfo", "reduced_debug_info", true);
            rule("doInsomnia", "spawn_phantoms", false);
            rule("doPatrolSpawning", "spawn_patrols", false);
            rule("doTraderSpawning", "spawn_wandering_traders", false);
            try { world.setTime(6000); } catch (Throwable ignored) {}
            world.setStorm(false);
            world.setThundering(false);
            loadRifts(pl);
        });
        Bukkit.getScheduler().runTaskTimer(pl, SpiritWorld::tick, 40, 2);
        registerCommand();
    }

    /** sets a game rule by its name (old or new spelling) without depending on the constant names */
    @SuppressWarnings("unchecked")
    static void rule(String oldName, String newName, boolean v) {
        for (GameRule<?> r : GameRule.values()) {
            String n = r.getName().replace("_", "").toLowerCase();
            if (n.equals(oldName.toLowerCase()) || n.equals(newName.replace("_", "").toLowerCase())) {
                if (r.getType() == Boolean.class) world.setGameRule((GameRule<Boolean>) r, v);
            }
        }
    }

    /** the Spirit World's biome (white sky, fog and water) lives in a small datapack in the main world */
    static void writeDatapack(AuthorityPlugin pl) {
        try {
            File pack = new File(Bukkit.getWorldContainer(), Bukkit.getWorlds().get(0).getName() + "/datapacks/authority_spirit");
            File biome = new File(pack, "data/authority/worldgen/biome/spirit.json");
            biome.getParentFile().mkdirs();
            String json = """
                    {
                      "has_precipitation": false,
                      "temperature": 0.8,
                      "downfall": 0.0,
                      "attributes": {
                        "minecraft:visual/sky_color": "#ffffff",
                        "minecraft:visual/fog_color": "#ffffff",
                        "minecraft:visual/water_fog_color": "#f4f8ff"
                      },
                      "effects": {
                        "water_color": "#f4f8ff",
                        "grass_color": "#ffffff",
                        "foliage_color": "#ffffff"
                      },
                      "spawners": {},
                      "spawn_costs": {},
                      "carvers": [],
                      "features": []
                    }
                    """;
            boolean fresh = !biome.exists();
            Files.writeString(biome.toPath(), json);
            Files.writeString(new File(pack, "pack.mcmeta").toPath(),
                    "{\"pack\":{\"description\":\"AuthoritySMP Spirit World\",\"min_format\":[94,0],\"max_format\":[999,0]}}");
            if (fresh) pl.getLogger().warning("Spirit World: its white sky is in a new datapack; restart the server once more to load it.");
        } catch (Exception e) {
            pl.getLogger().warning("couldn't write the Spirit World datapack: " + e);
        }
    }

    static final class OneBiome extends BiomeProvider {
        Biome b;

        Biome biome() {
            if (b == null) {
                try { b = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME).get(NamespacedKey.fromString("authority:spirit")); } catch (Throwable ignored) {}
                if (b == null) b = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME).get(NamespacedKey.minecraft("the_void"));
            }
            return b;
        }

        @Override public Biome getBiome(WorldInfo info, int x, int y, int z) { return biome(); }

        @Override public List<Biome> getBiomes(WorldInfo info) { return List.of(biome()); }
    }

    // ------------------------------------------------------------------ the ground: soft white dunes, glowing stones, pale monoliths and shrines

    static long hash(long x, long z, long salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29; h *= 0x94D049BB133111EBL; h ^= h >>> 32;
        return h;
    }

    static double rand(long x, long z, long salt) { return (hash(x, z, salt) >>> 11) / (double) (1L << 53); }

    /** smooth value noise */
    static double noise(double x, double z, long salt) {
        long ix = (long) Math.floor(x), iz = (long) Math.floor(z);
        double fx = x - ix, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = rand(ix, iz, salt), b = rand(ix + 1, iz, salt), c = rand(ix, iz + 1, salt), d = rand(ix + 1, iz + 1, salt);
        return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fz;
    }

    /** the top of the ground */
    static int height(int x, int z) {
        double h = 64 + (noise(x / 90.0, z / 90.0, 1) - 0.5) * 7 + (noise(x / 26.0, z / 26.0, 2) - 0.5) * 2.2;
        int[] s = nearestShrine(x, z);
        double d = Math.hypot(x - s[0], z - s[1]);
        if (d < 30) h = h + (SHRINE_Y - 1 - h) * Math.min(1, (30 - d) / 14);
        return (int) Math.floor(h);
    }

    /** the shrine in a grid cell */
    static int[] shrineIn(int cx, int cz) {
        return new int[]{cx * SHRINE_GRID + 140 + (int) (rand(cx, cz, 7) * (SHRINE_GRID - 280)), cz * SHRINE_GRID + 140 + (int) (rand(cx, cz, 8) * (SHRINE_GRID - 280))};
    }

    static int[] nearestShrine(double x, double z) {
        int cx = Math.floorDiv((int) Math.floor(x), SHRINE_GRID), cz = Math.floorDiv((int) Math.floor(z), SHRINE_GRID);
        int[] best = null;
        double bd = 1e18;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            int[] s = shrineIn(cx + dx, cz + dz);
            double d = (s[0] - x) * (s[0] - x) + (s[1] - z) * (s[1] - z);
            if (d < bd) { bd = d; best = s; }
        }
        return best;
    }

    /** a monolith in a 48-block cell (some cells have one): {x, z, height} or null */
    static int[] monolith(int x, int z) {
        int cx = Math.floorDiv(x, 48), cz = Math.floorDiv(z, 48);
        if (rand(cx, cz, 11) > 0.2) return null;
        return new int[]{cx * 48 + 8 + (int) (rand(cx, cz, 12) * 32), cz * 48 + 8 + (int) (rand(cx, cz, 13) * 32), 7 + (int) (rand(cx, cz, 14) * 18)};
    }

    static final String[] TOP = {"minecraft:smooth_quartz", "minecraft:white_concrete", "minecraft:smooth_quartz", "minecraft:calcite",
            "minecraft:snow_block", "minecraft:white_concrete", "minecraft:quartz_block", "minecraft:smooth_quartz"};

    /** what the generator puts at x, y, z (null for air); the same answer every time, so it's also how we know a block is "ground" */
    static String gen(int x, int y, int z) {
        int[] s = nearestShrine(x, z);
        double sd = Math.hypot(x + 0.5 - s[0] - 0.5, z + 0.5 - s[1] - 0.5);
        if (sd < 14) {
            String b = shrine(x, y, z, x - s[0], z - s[1], sd);
            if (b != null) return b.isEmpty() ? null : b;
        }
        int h = height(x, z);
        if (y <= h) {
            if (y < h - 3) return "minecraft:white_concrete";
            if (y < h) return "minecraft:quartz_block";
            long k = hash(x, z, 3);
            if (Math.floorMod(k, 173) == 0) return "minecraft:pearlescent_froglight";
            if (Math.floorMod(k, 311) == 1) return "minecraft:sea_lantern";
            int i = (int) Math.floor(noise(x / 7.0, z / 7.0, 4) * 4 + rand(x, z, 5) * 4);
            return TOP[Math.floorMod(i, TOP.length)];
        }
        int[] m = monolith(x, z);
        if (m != null) {
            double md = Math.hypot(x - m[0], z - m[1]);
            int base = height(m[0], m[1]);
            if (md < 1.6 && y > h && y <= base + m[2]) return y == base + m[2] ? "minecraft:pearlescent_froglight" : (y % 5 == 0 ? "minecraft:chiseled_quartz_block" : "minecraft:quartz_pillar");
            if (md < 0.8 && y == base + m[2] + 1) return "minecraft:end_rod";
        }
        return null;
    }

    /** a shrine: a round white terrace, eight glowing pillars and the offering altar (a beacon) in the middle. "" = air */
    static String shrine(int x, int y, int z, int dx, int dz, double d) {
        int g = SHRINE_Y;
        if (y < g - 4 || y > g + 14) return null;
        if (d < 12.5 && y <= g) return y == g ? (d > 11 ? "minecraft:chiseled_quartz_block" : (Math.floorMod(dx + dz, 2) == 0 ? "minecraft:quartz_bricks" : "minecraft:smooth_quartz")) : "minecraft:quartz_block";
        if (d < 12.5 && y == g + 1 && d > 11.2) return Math.floorMod(dx * 3 + dz, 4) == 0 ? "minecraft:end_rod" : "";
        // the altar: a beacon on a stepped pedestal (its iron hidden inside the steps)
        if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && y == g + 1) return "minecraft:iron_block";
        if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2 && y == g + 1) return "minecraft:quartz_stairs[facing=" + (Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? "west" : "east") : (dz > 0 ? "north" : "south")) + "]";
        if (dx == 0 && dz == 0 && y == g + 2) return "minecraft:beacon";
        // eight pillars
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            double px = Math.cos(a) * 8.5, pz = Math.sin(a) * 8.5;
            if (Math.hypot(dx - px, dz - pz) < 1.1) {
                if (y > g && y <= g + 9) return y == g + 9 ? "minecraft:pearlescent_froglight" : "minecraft:quartz_pillar";
                if (y == g + 10) return "minecraft:end_rod";
            }
        }
        if (d < 12.5 && y > g) return "";
        return null;
    }

    static final class Gen extends ChunkGenerator {
        final Map<String, BlockData> cache = new java.util.concurrent.ConcurrentHashMap<>();

        BlockData b(String s) { return cache.computeIfAbsent(s, Bukkit::createBlockData); }

        @Override
        public void generateNoise(WorldInfo info, Random random, int cx, int cz, ChunkData d) {
            int bx = cx << 4, bz = cz << 4;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int wx = bx + x, wz = bz + z;
                int h = height(wx, wz);
                d.setRegion(x, 40, z, x + 1, h - 3, z + 1, b("minecraft:white_concrete"));
                d.setBlock(x, 39, z, b("minecraft:barrier"));
                for (int y = h - 3; y <= Math.max(h, SHRINE_Y) + 26; y++) {
                    String s = gen(wx, y, wz);
                    if (s != null) d.setBlock(x, y, z, b(s));
                }
            }
        }

        @Override public boolean shouldGenerateNoise() { return false; }
        @Override public boolean shouldGenerateSurface() { return false; }
        @Override public boolean shouldGenerateCaves() { return false; }
        @Override public boolean shouldGenerateDecorations() { return false; }
        @Override public boolean shouldGenerateMobs() { return false; }
        @Override public boolean shouldGenerateStructures() { return false; }

        @Override
        public Location getFixedSpawnLocation(World w, Random random) { return new Location(w, 0.5, height(0, 0) + 1, 0.5); }
    }

    static boolean generated(Block b) {
        if (b.getY() <= 39) return true;
        return gen(b.getX(), b.getY(), b.getZ()) != null;
    }

    static boolean inSpirit(Location l) { return world != null && l.getWorld() == world; }

    // ------------------------------------------------------------------ the ground can't be broken

    @EventHandler(ignoreCancelled = true)
    public void breakGround(BlockBreakEvent e) {
        if (inSpirit(e.getBlock().getLocation()) && generated(e.getBlock())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void explode(EntityExplodeEvent e) { if (inSpirit(e.getLocation())) e.blockList().removeIf(SpiritWorld::generated); }

    @EventHandler(ignoreCancelled = true)
    public void explode(BlockExplodeEvent e) { if (inSpirit(e.getBlock().getLocation())) e.blockList().removeIf(SpiritWorld::generated); }

    // ------------------------------------------------------------------ rifts

    static int authRgb(Player p) {
        int id = SkillTree.myAuth(p);
        for (SkillTree.Auth a : SkillTree.AUTHS) if (a.id() == id) return a.rgb();
        return NO_AUTH_RGB;
    }

    static Rift open(Location at, boolean exit, long seconds) {
        Rift r = new Rift(nextId++, at.clone(), exit, seconds > 0 ? System.currentTimeMillis() + seconds * 1000 : -1);
        RIFTS.add(r);
        at.getWorld().playSound(at, Sound.BLOCK_END_PORTAL_SPAWN, 0.6f, exit ? 1.6f : 0.7f);
        at.getWorld().playSound(at, Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 1f, 0.5f);
        ModNet.send(at, ModNet.bytes(36, o -> { writeRift(o, r, 2); }));
        if (!exit) saveRifts();
        return r;
    }

    static void writeRift(java.io.DataOutputStream o, Rift r, int state) throws java.io.IOException {
        o.writeInt(r.id);
        o.writeDouble(r.at.getX()); o.writeDouble(r.at.getY()); o.writeDouble(r.at.getZ());
        o.writeInt(r.exit ? EXIT_RGB : ENTRY_RGB);
        o.writeByte(r.exit ? 1 : 0);
        o.writeByte(state); // 0 keep alive, 1 collapse, 2 just opened
    }

    static void close(Rift r) {
        ModNet.send(r.at, ModNet.bytes(36, o -> writeRift(o, r, 1)));
        r.at.getWorld().playSound(r.at, Sound.BLOCK_BEACON_DEACTIVATE, 1f, 0.6f);
    }

    static void tick() {
        tick++;
        long now = System.currentTimeMillis();
        boolean saveNeeded = false;
        for (Iterator<Rift> it = RIFTS.iterator(); it.hasNext(); ) {
            Rift r = it.next();
            if (r.at.getWorld() == null || r.until > 0 && now > r.until) {
                if (r.at.getWorld() != null) close(r);
                it.remove();
                if (!r.exit) saveNeeded = true;
                continue;
            }
            if (!r.at.isChunkLoaded()) continue;
            if (tick % 10 == 0) ModNet.send(r.at, ModNet.bytes(36, o -> writeRift(o, r, 0)));
            if (tick % 3 == 0) {
                r.at.getWorld().spawnParticle(Particle.REVERSE_PORTAL, r.at, 6, 0.4, 0.9, 0.4, 0.02);
                if (tick % 40 == 0) r.at.getWorld().playSound(r.at, Sound.BLOCK_PORTAL_AMBIENT, 0.35f, r.exit ? 1.5f : 0.6f);
            }
            for (Player p : r.at.getWorld().getPlayers()) {
                Location l = p.getLocation();
                double dx = l.getX() - r.at.getX(), dz = l.getZ() - r.at.getZ(), dy = l.getY() + 0.9 - r.at.getY();
                if (dx * dx + dz * dz > 1.0 || Math.abs(dy) > 1.9) continue;
                if (COOLDOWN.getOrDefault(p.getUniqueId(), 0L) > now) continue;
                COOLDOWN.put(p.getUniqueId(), now + 4000);
                if (r.exit) goHome(p);
                else enter(p);
            }
        }
        if (saveNeeded) saveRifts();
        if (world == null) return;
        for (Player p : world.getPlayers()) {
            // now and then a way home opens somewhere near
            long next = NEXT_EXIT.computeIfAbsent(p.getUniqueId(), u -> now + 60_000 + (long) (Math.random() * 90_000));
            if (now > next) {
                NEXT_EXIT.put(p.getUniqueId(), now + 70_000 + (long) (Math.random() * 100_000));
                double a = Math.random() * Math.PI * 2, d = 16 + Math.random() * 16;
                int x = (int) Math.floor(p.getLocation().getX() + Math.cos(a) * d), z = (int) Math.floor(p.getLocation().getZ() + Math.sin(a) * d);
                open(new Location(world, x + 0.5, world.getHighestBlockYAt(x, z) + 2.1, z + 0.5), true, 45);
                p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 0.6f);
            }
            if (tick % 10 == 0) orbs(p);
        }
    }

    /** the guiding lights: a few orbs in your authority's colour drifting ahead of you towards the nearest shrine */
    static void orbs(Player p) {
        Location l = p.getLocation();
        int[] s = nearestShrine(l.getX(), l.getZ());
        double dx = s[0] + 0.5 - l.getX(), dz = s[1] + 0.5 - l.getZ(), dist = Math.hypot(dx, dz);
        int rgb = authRgb(p);
        if (dist < 16) return;
        double ux = dx / dist, uz = dz / dist;
        int k = (int) (tick / 10 % 3);
        double ahead = 7 + k * 7 + Math.random() * 2;
        if (ahead > dist - 4) ahead = dist - 4;
        double side = Math.sin(tick * 0.05 + k) * 1.6;
        double ox = l.getX() + ux * ahead - uz * side, oz = l.getZ() + uz * ahead + ux * side;
        double oy = world.getHighestBlockYAt((int) Math.floor(ox), (int) Math.floor(oz)) + 2.2 + Math.sin(tick * 0.08 + k) * 0.4;
        if (ModNet.hasMod(p)) {
            byte[] data = ModNet.bytes(37, o -> {
                o.writeDouble(ox); o.writeDouble(oy); o.writeDouble(oz);
                o.writeInt(rgb);
                o.writeFloat((float) (ux * 0.09)); o.writeFloat(0f); o.writeFloat((float) (uz * 0.09));
                o.writeInt(34);
            });
            p.sendPluginMessage(AuthorityPlugin.get(), ModNet.CHANNEL, data);
        } else {
            p.spawnParticle(Particle.DUST, ox, oy, oz, 6, 0.15, 0.15, 0.15, new Particle.DustOptions(org.bukkit.Color.fromRGB(rgb), 1.6f));
        }
    }

    static void enter(Player p) {
        if (world == null) { Txt.send(p, "&cThe Spirit World isn't ready yet."); return; }
        Random r = new Random();
        int x = (r.nextBoolean() ? 1 : -1) * (2000 + r.nextInt(30000)), z = (r.nextBoolean() ? 1 : -1) * (2000 + r.nextInt(30000));
        world.getChunkAtAsync(x >> 4, z >> 4).thenAccept(ch -> {
            Location to = new Location(world, x + 0.5, world.getHighestBlockYAt(x, z) + 1, z + 0.5, p.getLocation().getYaw(), 0);
            p.teleportAsync(to).thenAccept(ok -> {
                if (!ok) return;
                NEXT_EXIT.put(p.getUniqueId(), System.currentTimeMillis() + 60_000 + (long) (Math.random() * 90_000));
                p.playSound(to, Sound.BLOCK_BEACON_ACTIVATE, 1f, 0.6f);
                p.playSound(to, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.5f);
                p.showTitle(net.kyori.adventure.title.Title.title(Txt.c("&f&lThe Spirit World"), Txt.c("&7Follow the lights")));
                spiritState(p, true);
            });
        });
    }

    static void goHome(Player p) {
        Location home = p.getRespawnLocation();
        if (home == null || home.getWorld() == world) home = Bukkit.getWorlds().get(0).getSpawnLocation();
        Location to = home;
        p.teleportAsync(to).thenAccept(ok -> {
            if (!ok) return;
            p.playSound(to, Sound.BLOCK_BEACON_DEACTIVATE, 1f, 1.2f);
            spiritState(p, false);
        });
    }

    /** tells the mod when you're in the Spirit World (its glow and motes) */
    static void spiritState(Player p, boolean in) {
        if (!ModNet.hasMod(p)) return;
        p.sendPluginMessage(AuthorityPlugin.get(), ModNet.CHANNEL, ModNet.bytes(38, o -> { o.writeByte(in ? 1 : 0); o.writeInt(authRgb(p)); }));
    }

    @EventHandler
    public void changed(PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        Sched.later(5, () -> { if (p.isOnline()) spiritState(p, inSpirit(p.getLocation())); });
    }

    @EventHandler
    public void join(org.bukkit.event.player.PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Sched.later(40, () -> { if (p.isOnline() && inSpirit(p.getLocation())) spiritState(p, true); });
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        NEXT_EXIT.remove(e.getPlayer().getUniqueId());
        COOLDOWN.remove(e.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------ saved entry rifts

    static File riftFile() { return new File(AuthorityPlugin.get().getDataFolder(), "rifts.yml"); }

    static void loadRifts(AuthorityPlugin pl) {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(riftFile());
        for (String k : y.getKeys(false)) {
            World w = Bukkit.getWorld(y.getString(k + ".world", ""));
            if (w == null) continue;
            long until = y.getLong(k + ".until", -1);
            if (until > 0 && until < System.currentTimeMillis()) continue;
            RIFTS.add(new Rift(nextId++, new Location(w, y.getDouble(k + ".x"), y.getDouble(k + ".y"), y.getDouble(k + ".z")), false, until));
        }
    }

    static void saveRifts() {
        YamlConfiguration y = new YamlConfiguration();
        int i = 0;
        for (Rift r : RIFTS) {
            if (r.exit) continue;
            String k = "r" + i++;
            y.set(k + ".world", r.at.getWorld().getName());
            y.set(k + ".x", r.at.getX()); y.set(k + ".y", r.at.getY()); y.set(k + ".z", r.at.getZ());
            y.set(k + ".until", r.until);
        }
        try { y.save(riftFile()); } catch (Exception ignored) {}
    }

    static void registerCommand() {
        Cmd.register("rift", List.of("rifts"), true, (s, a) -> {
            if (!(s instanceof Player p)) { Txt.send(s, "&cPlayers only."); return; }
            String sub = a.length == 0 ? "spawn" : a[0].toLowerCase();
            switch (sub) {
                case "spawn", "exit" -> {
                    long secs = a.length > 1 ? parse(a[1]) : (sub.equals("exit") ? 45 : -1);
                    Vector f = p.getLocation().getDirection().setY(0);
                    if (f.lengthSquared() < 1e-4) f = new Vector(0, 0, 1);
                    f.normalize().multiply(3);
                    Location at = p.getLocation().add(f);
                    at.setY(at.getWorld().getHighestBlockYAt(at) + 2.1);
                    if (at.getY() < p.getLocation().getY()) at.setY(p.getLocation().getY() + 1.1);
                    open(at, sub.equals("exit"), secs);
                    Txt.send(p, "&d" + (sub.equals("exit") ? "An exit rift" : "A rift to the Spirit World") + " &7opened" + (secs > 0 ? " for &f" + secs + "s" : "") + "&7.");
                }
                case "remove" -> {
                    Rift best = null;
                    double bd = 100;
                    for (Rift r : RIFTS) if (r.at.getWorld() == p.getWorld()) {
                        double d = r.at.distanceSquared(p.getLocation());
                        if (d < bd) { bd = d; best = r; }
                    }
                    if (best == null) { Txt.send(p, "&cNo rift within 10 blocks."); return; }
                    close(best);
                    RIFTS.remove(best);
                    saveRifts();
                    Txt.send(p, "&7Rift closed.");
                }
                case "clear" -> {
                    for (Rift r : RIFTS) close(r);
                    RIFTS.clear();
                    saveRifts();
                    Txt.send(p, "&7All rifts closed.");
                }
                case "list" -> {
                    Txt.send(p, "&d" + RIFTS.size() + " rift(s):");
                    for (Rift r : RIFTS) Txt.send(p, "&7- " + (r.exit ? "exit" : "entry") + " in &f" + r.at.getWorld().getName()
                            + (r.at.getWorld() == world ? "" : " &7at &f" + r.at.getBlockX() + ", " + r.at.getBlockY() + ", " + r.at.getBlockZ())
                            + (r.until > 0 ? " &7(" + Math.max(0, (r.until - System.currentTimeMillis()) / 1000) + "s left)" : ""));
                }
                case "enter" -> enter(p);
                case "home" -> goHome(p);
                default -> Txt.send(p, "&7/rift spawn [seconds] &8| &7exit [seconds] &8| &7remove &8| &7clear &8| &7list &8| &7enter &8| &7home");
            }
        }, (s, a) -> a.length <= 1 ? List.of("spawn", "exit", "remove", "clear", "list", "enter", "home") : List.of());
    }

    static long parse(String s) {
        try { return Long.parseLong(s.replaceAll("[^0-9]", "")); } catch (NumberFormatException e) { return -1; }
    }

    // ------------------------------------------------------------------ the shrine: offerings for skill points

    static final class Altar implements InventoryHolder {
        Inventory inv;
        @Override public Inventory getInventory() { return inv; }
    }

    static final int OFFER = 31;

    @EventHandler
    public void altar(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null || e.getClickedBlock().getType() != Material.BEACON) return;
        if (!inSpirit(e.getClickedBlock().getLocation())) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        Altar h = new Altar();
        h.inv = Bukkit.createInventory(h, 36, Txt.c("&8Shrine of Offering"));
        ItemStack pane = Items.named(Material.WHITE_STAINED_GLASS_PANE, " ");
        for (int i = 27; i < 36; i++) h.inv.setItem(i, pane);
        h.inv.setItem(OFFER, Items.named(Material.NETHER_STAR, "&f&lOffer", "&7Place what you would give up above.",
                "&7The spirits weigh its worth and grant", "&e⌀ Skill Points &7in return.", "", "&fClick to offer"));
        p.openInventory(h.inv);
        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_AMBIENT, 1f, 1.4f);
    }

    @EventHandler
    public void altarClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Altar h) || !(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == h.inv && e.getSlot() >= 27) {
            e.setCancelled(true);
            if (e.getSlot() == OFFER) offer(p, h);
        }
    }

    @EventHandler
    public void altarDrag(InventoryDragEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Altar)) return;
        for (int s : e.getRawSlots()) if (s >= 27 && s < 36) { e.setCancelled(true); return; }
    }

    @EventHandler
    public void altarClose(InventoryCloseEvent e) {
        if (!(e.getInventory().getHolder() instanceof Altar h) || !(e.getPlayer() instanceof Player p)) return;
        for (int i = 0; i < 27; i++) {
            ItemStack it = h.inv.getItem(i);
            if (it == null || it.getType().isAir()) continue;
            h.inv.setItem(i, null);
            for (ItemStack left : p.getInventory().addItem(it).values()) p.getWorld().dropItemNaturally(p.getLocation(), left);
        }
    }

    static void offer(Player p, Altar h) {
        double worth = 0;
        for (int i = 0; i < 27; i++) {
            ItemStack it = h.inv.getItem(i);
            if (it == null || it.getType().isAir()) continue;
            worth += worth(it);
        }
        if (worth <= 0) {
            Txt.send(p, "&7The spirits find nothing of worth in that.");
            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.6f, 1.6f);
            return;
        }
        for (int i = 0; i < 27; i++) h.inv.setItem(i, null);
        double rate = AuthorityPlugin.get().getConfig().getDouble("spirit-world.worth-per-point", 8);
        int pts = (int) Math.floor(worth / Math.max(0.1, rate));
        Vars.add("spirit.worth::" + D.u(p), worth); // kept for the trials to come
        if (pts > 0) Vars.add("points::" + D.u(p), pts);
        Txt.send(p, pts > 0 ? "&fThe spirits accept your offering. &7(+&e" + pts + "⌀&7, you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀&7)"
                : "&7The spirits accept it, but it isn't enough for a skill point yet.");
        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1f, 0.8f);
        p.playSound(p.getLocation(), Sound.ITEM_TOTEM_USE, 0.5f, 1.6f);
        p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1, 0), 40, 0.6, 1, 0.6, 0.08);
        if (ModNet.hasMod(p)) p.sendPluginMessage(AuthorityPlugin.get(), ModNet.CHANNEL, ModNet.bytes(38, o -> { o.writeByte(2); o.writeInt(authRgb(p)); }));
        p.closeInventory();
    }

    /** what an item is worth to the spirits (per stack), rarer things far more */
    static double worth(ItemStack it) {
        String n = it.getType().name();
        double each = switch (n) {
            case "DRAGON_EGG" -> 600;
            case "NETHER_STAR" -> 120;
            case "BEACON" -> 150;
            case "ELYTRA" -> 160;
            case "NETHERITE_BLOCK" -> 360;
            case "NETHERITE_INGOT" -> 40;
            case "NETHERITE_SCRAP" -> 10;
            case "ANCIENT_DEBRIS" -> 10;
            case "TOTEM_OF_UNDYING" -> 30;
            case "HEART_OF_THE_SEA" -> 35;
            case "HEAVY_CORE" -> 60;
            case "MACE" -> 80;
            case "TRIDENT" -> 45;
            case "ENCHANTED_GOLDEN_APPLE" -> 80;
            case "DIAMOND_BLOCK" -> 54;
            case "DIAMOND" -> 6;
            case "EMERALD_BLOCK" -> 27;
            case "EMERALD" -> 3;
            case "GOLD_BLOCK" -> 9;
            case "GOLD_INGOT" -> 1;
            case "GOLDEN_APPLE" -> 9;
            case "IRON_BLOCK" -> 2.7;
            case "IRON_INGOT" -> 0.3;
            case "LAPIS_BLOCK" -> 2.7;
            case "AMETHYST_SHARD" -> 0.4;
            case "ECHO_SHARD" -> 5;
            case "SHULKER_SHELL" -> 8;
            case "DRAGON_BREATH" -> 4;
            case "EXPERIENCE_BOTTLE" -> 1;
            case "ENDER_PEARL" -> 0.5;
            case "BLAZE_ROD" -> 0.8;
            case "GHAST_TEAR" -> 2;
            case "WITHER_SKELETON_SKULL" -> 15;
            case "TRIAL_KEY" -> 3;
            case "OMINOUS_TRIAL_KEY" -> 10;
            case "ENCHANTED_BOOK" -> 4;
            default -> {
                if (n.startsWith("NETHERITE_")) yield 45;
                if (n.startsWith("DIAMOND_")) yield 12;
                if (n.endsWith("_SMITHING_TEMPLATE")) yield n.startsWith("NETHERITE") ? 20 : 12;
                if (n.startsWith("MUSIC_DISC")) yield 6;
                yield 0;
            }
        };
        double ench = 0;
        for (Map.Entry<Enchantment, Integer> en : it.getEnchantments().entrySet()) ench += en.getValue() * 3;
        if (it.getItemMeta() instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta m)
            for (Map.Entry<Enchantment, Integer> en : m.getStoredEnchants().entrySet()) ench += en.getValue() * 3;
        return each * it.getAmount() + ench;
    }
}
