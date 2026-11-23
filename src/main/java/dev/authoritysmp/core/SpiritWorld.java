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
 * of you towards a shrine that rises out in the fog for you (and fades when you leave), where you can offer items for
 * skill points. The ground is one invisible layer of barriers in an all-white void: build on it, never break it. Now and then a rift home opens somewhere near you: step through it to return to your spawn point.
 *
 * /rift spawn [seconds]: opens an entry rift in front of you (forever, or for that long); /rift remove, clear, list;
 * /rift exit: an exit rift (only does anything in the Spirit World); /rift enter: go through right away.
 */
public final class SpiritWorld implements Listener {
    public static final String WORLD = "authority_spirit";
    static final int ENTRY_RGB = 0xCFE4FF, EXIT_RGB = 0xFFE6AE, NO_AUTH_RGB = 0xBFE8FF;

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
        final List<org.bukkit.entity.ItemDisplay> layers = new ArrayList<>();
        int age, closing = -1;
        Rift(int id, Location at, boolean exit, long until) { this.id = id; this.at = at; this.exit = exit; this.until = until; }
    }

    // ------------------------------------------------------------------ the rift's look: layered glowing images (drawn by the mod), always facing you

    /** halo, two vortex layers turning against each other, two rings spinning, a white-hot heart: {model, size, spin deg/tick, animated, depth} */
    static final Object[][] LAYERS = {
            {"halo", 7.5, 0.4, false, 0.00},
            {"vortex", 3.6, 0.0, true, 0.02},
            {"vortex", 2.3, -2.2, true, 0.04},
            {"ring", 4.0, 1.6, false, 0.06},
            {"ring", 4.6, -0.9, false, 0.08},
            {"halo", 1.7, 3.0, false, 0.10}};
    static final int FRAMES = 32;

    static ItemStack look(boolean exit, String model) {
        ItemStack it = new ItemStack(Material.PAPER);
        org.bukkit.inventory.meta.ItemMeta m = it.getItemMeta();
        m.setItemModel(new NamespacedKey("authoritysmp", "rift/" + (exit ? "exit_" : "entry_") + model));
        it.setItemMeta(m);
        return it;
    }

    static org.bukkit.util.Transformation shape(double size, double angleDeg, double depth) {
        float sz = (float) size;
        return new org.bukkit.util.Transformation(new org.joml.Vector3f(0, 0, (float) depth),
                new org.joml.Quaternionf().rotateZ((float) Math.toRadians(angleDeg)), new org.joml.Vector3f(sz, sz, sz), new org.joml.Quaternionf());
    }

    static void spawnLook(Rift r) {
        for (Object[] L : LAYERS) {
            String model = (String) L[0];
            org.bukkit.entity.ItemDisplay d = r.at.getWorld().spawn(r.at, org.bukkit.entity.ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setItemStack(look(r.exit, model.equals("vortex") ? "vortex_00" : model));
                e.setItemDisplayTransform(org.bukkit.entity.ItemDisplay.ItemDisplayTransform.NONE);
                e.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
                e.setBrightness(new org.bukkit.entity.Display.Brightness(15, 15));
                e.setViewRange(1.5f);
                e.setShadowRadius(0);
                e.setTransformation(shape(0.01, 0, (Double) L[4]));
            });
            r.layers.add(d);
        }
    }

    static void removeLook(Rift r) {
        for (org.bukkit.entity.ItemDisplay d : r.layers) if (d.isValid()) d.remove();
        r.layers.clear();
    }

    /** every tick while players are near: the vortex animates, rings spin, the halo breathes; opening and closing scale smoothly */
    static void animate(Rift r) {
        boolean near = false;
        for (Player p : r.at.getWorld().getPlayers()) if (p.getLocation().distanceSquared(r.at) < 72 * 72) { near = true; break; }
        if (!near) { if (!r.layers.isEmpty()) removeLook(r); return; }
        if (r.layers.isEmpty() || !r.layers.get(0).isValid()) { removeLook(r); spawnLook(r); r.age = Math.min(r.age, 0); }
        r.age++;
        double open = r.closing >= 0 ? Math.max(0, 1 - r.closing / 12.0) : Math.min(1, r.age / 14.0);
        open = 1 - Math.pow(1 - open, 3);
        int frame = Math.floorMod(r.age, FRAMES);
        for (int i = 0; i < LAYERS.length && i < r.layers.size(); i++) {
            Object[] L = LAYERS[i];
            org.bukkit.entity.ItemDisplay d = r.layers.get(i);
            if ((Boolean) L[3]) {
                int f = i == 2 ? Math.floorMod(frame + 11, FRAMES) : frame;
                d.setItemStack(look(r.exit, String.format("vortex_%02d", f)));
            }
            if (r.age % 4 == 0 || r.closing >= 0 || r.age < 16) {
                double breathe = model(L).equals("halo") ? 1 + 0.08 * Math.sin(r.age * 0.12 + i) : 1;
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(4);
                d.setTransformation(shape((Double) L[1] * open * breathe, (Double) L[2] * (r.age + 4), (Double) L[4]));
            }
        }
    }

    static String model(Object[] L) { return (String) L[0]; }

    // ------------------------------------------------------------------ setup

    public static void enable(AuthorityPlugin pl) {
        Bukkit.getPluginManager().registerEvents(new SpiritWorld(), pl);
        writeDatapack(pl);
        Sched.later(1, () -> {
            wipeOld(pl);
            world = Bukkit.getWorld(new NamespacedKey("authority", "spirit"));
            if (world == null) for (World w : Bukkit.getWorlds()) if (w.getName().endsWith("authority_spirit") || w.getName().endsWith("spirit")) world = w;
            if (world == null) { pl.getLogger().warning("Spirit World: not loaded yet (restart once more after its datapack was written)."); return; }
            pl.getLogger().info("Spirit World ready: " + world.getName());
            rule("doMobSpawning", "spawn_mobs", false);
            rule("doFireTick", "fire_spread", false);
            rule("doWeatherCycle", "advance_weather", false);
            loadRifts(pl);
        });
        Bukkit.getScheduler().runTaskTimer(pl, SpiritWorld::tick, 40, 1);
        registerCommand();
    }

    /** called while the plugin loads, before any world does: the earlier solid-ground Spirit World is cleared once so
     *  the barrier plane generates fresh */
    public static void preload(AuthorityPlugin pl) {
        File done = new File(pl.getDataFolder(), "spirit-barrier.done");
        if (done.exists()) return;
        String level = "world";
        try {
            for (String l : Files.readAllLines(new File(Bukkit.getWorldContainer(), "server.properties").toPath()))
                if (l.startsWith("level-name=")) level = l.substring("level-name=".length()).trim();
        } catch (Exception ignored) {}
        File dim = new File(Bukkit.getWorldContainer(), level + "/dimensions/authority/spirit");
        if (dim.exists()) {
            try (java.util.stream.Stream<java.nio.file.Path> w = Files.walk(dim.toPath())) {
                for (java.nio.file.Path q : w.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(q);
            } catch (Exception e) {
                pl.getLogger().warning("couldn't clear the old Spirit World: " + e);
            }
        }
        try { done.getParentFile().mkdirs(); Files.writeString(done.toPath(), "barrier"); } catch (Exception ignored) {}
    }

    /** the first Spirit World (rolling dunes, fixed shrines) is cleared once so the flat plane generates fresh */
    static void wipeOld(AuthorityPlugin pl) {
        File done = new File(pl.getDataFolder(), "spirit-dimension.done");
        if (done.exists()) return;
        File main = new File(Bukkit.getWorldContainer(), Bukkit.getWorlds().get(0).getName());
        for (File f : new File[]{new File(Bukkit.getWorldContainer(), WORLD), new File(main, "dimensions/minecraft/" + WORLD)}) {
            if (!f.exists()) continue;
            try (java.util.stream.Stream<java.nio.file.Path> w = Files.walk(f.toPath())) {
                for (java.nio.file.Path q : w.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(q);
            } catch (Exception e) {
                pl.getLogger().warning("couldn't clear the old Spirit World: " + e);
            }
        }
        try { done.getParentFile().mkdirs(); Files.writeString(done.toPath(), "flat"); } catch (Exception ignored) {}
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

    /** the Spirit World lives in a small datapack in the main world: its biome, its own dimension type (no day or
     *  night, no sky box, full light, white fog close round you) and the dimension itself (a flat plane) */
    static void writeDatapack(AuthorityPlugin pl) {
        try {
            File pack = new File(Bukkit.getWorldContainer(), Bukkit.getWorlds().get(0).getName() + "/datapacks/authority_spirit");
            String atts = """
                        "minecraft:visual/sky_color": "#ffffff",
                        "minecraft:visual/fog_color": "#ffffff",
                        "minecraft:visual/water_fog_color": "#ffffff",
                        "minecraft:visual/fog_start_distance": 4.0,
                        "minecraft:visual/fog_end_distance": 30.0,
                        "minecraft:visual/sky_light_color": "#ffffff",
                        "minecraft:visual/sky_light_factor": 1.0,
                        "minecraft:visual/ambient_light_color": "#ffffff",
                        "minecraft:visual/cloud_color": "#00ffffff"
                    """;
            String biome = "{\n  \"has_precipitation\": false,\n  \"temperature\": 0.8,\n  \"downfall\": 0.0,\n  \"attributes\": {\n" + atts
                    + "  },\n  \"effects\": {\"water_color\": \"#ffffff\", \"grass_color\": \"#ffffff\", \"foliage_color\": \"#ffffff\"},\n"
                    + "  \"spawners\": {},\n  \"spawn_costs\": {},\n  \"carvers\": [],\n  \"features\": []\n}\n";
            String type = "{\n  \"ambient_light\": 1.0,\n  \"attributes\": {\n" + atts + ",\n"
                    + "    \"minecraft:gameplay/bed_rule\": {\"can_set_spawn\": \"never\", \"can_sleep\": \"never\", \"explodes\": false},\n"
                    + "    \"minecraft:gameplay/respawn_anchor_works\": false\n  },\n"
                    + "  \"coordinate_scale\": 1.0,\n  \"has_ceiling\": false,\n  \"has_ender_dragon_fight\": false,\n  \"has_fixed_time\": true,\n"
                    + "  \"has_skylight\": true,\n  \"height\": 256,\n  \"infiniburn\": \"#minecraft:infiniburn_overworld\",\n  \"logical_height\": 256,\n"
                    + "  \"min_y\": 0,\n  \"monster_spawn_block_light_limit\": 0,\n  \"monster_spawn_light_level\": 0,\n  \"skybox\": \"none\",\n  \"timelines\": []\n}\n";
            String dim = "{\n  \"type\": \"authority:spirit\",\n  \"generator\": {\n    \"type\": \"minecraft:flat\",\n    \"settings\": {\n"
                    + "      \"biome\": \"authority:spirit\",\n      \"features\": false,\n      \"lakes\": false,\n      \"structure_overrides\": [],\n"
                    + "      \"layers\": [{\"block\": \"minecraft:air\", \"height\": " + GROUND + "}, {\"block\": \"minecraft:barrier\", \"height\": 1}]\n"
                    + "    }\n  }\n}\n";
            boolean fresh = !new File(pack, "data/authority/dimension/spirit.json").exists();
            write(new File(pack, "data/authority/worldgen/biome/spirit.json"), biome);
            write(new File(pack, "data/authority/dimension_type/spirit.json"), type);
            write(new File(pack, "data/authority/dimension/spirit.json"), dim);
            write(new File(pack, "pack.mcmeta"), "{\"pack\":{\"description\":\"AuthoritySMP Spirit World\",\"min_format\":[94,0],\"max_format\":[999,0]}}");
            if (fresh) pl.getLogger().warning("Spirit World: its dimension is in a new datapack; restart the server once more to open it.");
        } catch (Exception e) {
            pl.getLogger().warning("couldn't write the Spirit World datapack: " + e);
        }
    }

    static void write(File f, String text) throws Exception {
        f.getParentFile().mkdirs();
        if (f.exists() && Files.readString(f.toPath()).equals(text)) return;
        Files.writeString(f.toPath(), text);
    }

    // ------------------------------------------------------------------ the ground: one flat, endless, white plane

    static final int GROUND = 63;

    // ------------------------------------------------------------------ shrines: one appears for each visitor, and fades when they leave

    static final class Shrine {
        final UUID owner;
        final Location center;
        final List<Block> placed = new ArrayList<>();
        Shrine(UUID owner, Location center) { this.owner = owner; this.center = center; }
    }

    static final Map<UUID, Shrine> SHRINES = new HashMap<>();
    static final java.util.Set<Block> SHRINE_BLOCKS = new java.util.HashSet<>();

    /** a shrine somewhere out in the fog, a few hundred blocks from where you arrived */
    static void raiseShrine(Player p) {
        if (world == null || SHRINES.containsKey(p.getUniqueId())) return;
        double a = Math.random() * Math.PI * 2, d = 220 + Math.random() * 200;
        int cx = (int) Math.floor(p.getLocation().getX() + Math.cos(a) * d), cz = (int) Math.floor(p.getLocation().getZ() + Math.sin(a) * d);
        Shrine sh = new Shrine(p.getUniqueId(), new Location(world, cx + 0.5, GROUND + 1, cz + 0.5));
        SHRINES.put(p.getUniqueId(), sh);
        java.util.concurrent.CompletableFuture<?>[] loads = new java.util.concurrent.CompletableFuture<?>[9];
        int i = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) loads[i++] = world.getChunkAtAsync((cx >> 4) + dx, (cz >> 4) + dz);
        java.util.concurrent.CompletableFuture.allOf(loads).thenRun(() -> Sched.later(1, () -> {
            if (SHRINES.get(p.getUniqueId()) != sh) return;
            for (int x = -13; x <= 13; x++) for (int z = -13; z <= 13; z++) {
                double dd = Math.hypot(x, z);
                for (int y = GROUND + 1; y <= GROUND + 12; y++) {
                    String b = shrine(x, y - GROUND - 1, z, dd);
                    if (b == null) continue;
                    Block bl = world.getBlockAt(cx + x, y, cz + z);
                    bl.setBlockData(Bukkit.createBlockData(b), false);
                    sh.placed.add(bl);
                    SHRINE_BLOCKS.add(bl);
                }
            }
            shrineAt(p, sh.center);
        }));
    }

    /** shrines and exit rifts never outlast the server */
    public static void disable() {
        for (Rift r : RIFTS) removeLook(r);
        for (UUID u : new ArrayList<>(SHRINES.keySet())) lowerShrine(u);
        if (world != null) for (Player p : world.getPlayers()) goHomeNow(p);
    }

    static void goHomeNow(Player p) {
        Location home = p.getRespawnLocation();
        if (home == null || home.getWorld() == world) home = Bukkit.getWorlds().get(0).getSpawnLocation();
        p.teleport(home);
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
        sh.center.getWorld().playSound(sh.center, Sound.BLOCK_BEACON_DEACTIVATE, 2f, 0.5f);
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

    static boolean generated(Block b) {
        return b.getY() <= GROUND || SHRINE_BLOCKS.contains(b);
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
            if (r.at.getWorld() == null) { it.remove(); continue; }
            if (r.closing < 0 && r.until > 0 && now > r.until) {
                close(r);
                r.closing = 0;
                if (!r.exit) saveNeeded = true;
            }
            if (r.closing >= 0) {
                if (r.at.isChunkLoaded()) animate(r);
                if (++r.closing > 12) { removeLook(r); it.remove(); }
                continue;
            }
            if (!r.at.isChunkLoaded()) { if (!r.layers.isEmpty()) removeLook(r); continue; }
            animate(r);
            if (tick % 20 == 0) ModNet.send(r.at, ModNet.bytes(36, o -> writeRift(o, r, 0)));
            if (tick % 6 == 0) {
                if (tick % 80 == 0) r.at.getWorld().playSound(r.at, Sound.BLOCK_PORTAL_AMBIENT, 0.35f, r.exit ? 1.5f : 0.6f);
            }
            for (Player p : r.at.getWorld().getPlayers()) {
                if (r.closing >= 0) break;
                Location l = p.getLocation();
                double dx = l.getX() - r.at.getX(), dz = l.getZ() - r.at.getZ(), dy = l.getY() + 0.9 - r.at.getY();
                if (dx * dx + dz * dz > 1.7 || Math.abs(dy) > 2.0) continue;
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
                open(new Location(world, x + 0.5, GROUND + 2.6, z + 0.5), true, 45);
                p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 0.6f);
            }
            if (tick % 20 == 0) orbs(p);
        }
    }

    /** the guiding lights: a few orbs in your authority's colour drifting ahead of you towards the nearest shrine */
    static void orbs(Player p) {
        Location l = p.getLocation();
        Shrine sh = SHRINES.get(p.getUniqueId());
        if (sh == null) { raiseShrine(p); return; }
        double dx = sh.center.getX() - l.getX(), dz = sh.center.getZ() - l.getZ(), dist = Math.hypot(dx, dz);
        int rgb = authRgb(p);
        if (dist < 16) return;
        double ux = dx / dist, uz = dz / dist;
        int k = (int) (tick / 10 % 3);
        double ahead = 7 + k * 7 + Math.random() * 2;
        if (ahead > dist - 4) ahead = dist - 4;
        double side = Math.sin(tick * 0.05 + k) * 1.6;
        double ox = l.getX() + ux * ahead - uz * side, oz = l.getZ() + uz * ahead + ux * side;
        double oy = GROUND + 2.6 + Math.sin(tick * 0.08 + k) * 0.4;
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
            Location to = new Location(world, x + 0.5, GROUND + 1, z + 0.5, p.getLocation().getYaw(), 0);
            p.teleportAsync(to).thenAccept(ok -> {
                if (!ok) return;
                NEXT_EXIT.put(p.getUniqueId(), System.currentTimeMillis() + 60_000 + (long) (Math.random() * 90_000));
                p.playSound(to, Sound.BLOCK_BEACON_ACTIVATE, 1f, 0.6f);
                p.playSound(to, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.5f);
                p.showTitle(net.kyori.adventure.title.Title.title(Txt.c("&f&lThe Spirit World"), Txt.c("&7Follow the lights")));
                Sched.later(40, () -> { if (p.isOnline() && inSpirit(p.getLocation())) raiseShrine(p); });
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
        if (e.getFrom() == world) lowerShrine(p.getUniqueId());
        Sched.later(5, () -> { if (p.isOnline()) spiritState(p, inSpirit(p.getLocation())); });
    }

    @EventHandler
    public void join(org.bukkit.event.player.PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Sched.later(40, () -> { if (p.isOnline() && inSpirit(p.getLocation())) spiritState(p, true); });
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        lowerShrine(e.getPlayer().getUniqueId());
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
            if (r.exit || r.closing >= 0) continue;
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
                    best.closing = 0;
                    best.until = 0;
                    saveRifts();
                    Txt.send(p, "&7Rift closed.");
                }
                case "clear" -> {
                    for (Rift r : RIFTS) { close(r); r.closing = 0; r.until = 0; }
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
