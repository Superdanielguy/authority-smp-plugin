package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

/**
 * The places a shrine trial is fought in: flat plains under their own sky, one dimension per theme, written as a
 * datapack next to the Spirit World's (they open after one restart). A trial gets an arena of its own in one of them,
 * far from any other: the grass is laid fresh and flowered, the old trial's leftovers cleared, and an altar raised in
 * the middle where the shrine stands.
 */
public final class TrialRealm {
    private TrialRealm() {}

    /** the ground's top block sits at this height; you stand at SURFACE + 1 */
    public static final int SURFACE = 60;

    public record Theme(String id, String sky, String fog, double fogStart, double fogEnd, String light, String grass, String clouds, double ambient) {}

    public static final Theme DAWN = new Theme("trial_dawn", "#78A8FF", "#BFD9FF", 70, 260, "#FFFFFF", "#7ABF4E", "#E6FFFFFF", 0.15);
    public static final Theme SPIRIT = new Theme("trial_spirit", "#E4F2FF", "#F0F7FF", 24, 150, "#FFFFFF", "#CDEBD6", "#00FFFFFF", 0.5);
    public static final Theme ROT = new Theme("trial_rot", "#2A1238", "#3B1A50", 10, 95, "#C9A8FF", "#5E4A70", "#00FFFFFF", 0.25);
    public static final Theme ECLIPSE = new Theme("trial_eclipse", "#22120D", "#B4541E", 18, 130, "#FFC890", "#8A9A4A", "#00FFFFFF", 0.2);
    public static final Theme[] THEMES = {DAWN, SPIRIT, ROT, ECLIPSE};

    public static World world(Theme t) { return SpiritWorld.find(t.id); }

    // ------------------------------------------------------------------ the datapack

    /** the arenas aren't used any more: their datapack goes (it stops loading at the next restart) */
    public static void removeDatapack(AuthorityPlugin pl) {
        File pack = new File(Bukkit.getWorldContainer(), Bukkit.getWorlds().get(0).getName() + "/datapacks/authority_trials");
        if (!pack.exists()) return;
        try (java.util.stream.Stream<java.nio.file.Path> w = java.nio.file.Files.walk(pack.toPath())) {
            for (java.nio.file.Path q : w.sorted(java.util.Comparator.reverseOrder()).toList()) java.nio.file.Files.deleteIfExists(q);
            pl.getLogger().info("Trials: removed the old arenas' datapack.");
        } catch (Exception e) {
            pl.getLogger().warning("couldn't remove the old trial arenas' datapack: " + e);
        }
    }

    public static void writeDatapack(AuthorityPlugin pl) {
        try {
            File pack = new File(Bukkit.getWorldContainer(), Bukkit.getWorlds().get(0).getName() + "/datapacks/authority_trials");
            boolean fresh = false;
            for (Theme t : THEMES) fresh |= write(pack, t);
            SpiritWorld.write(new File(pack, "pack.mcmeta"), "{\"pack\":{\"description\":\"AuthoritySMP trial arenas\",\"min_format\":[94,0],\"max_format\":[999,0]}}");
            if (fresh) pl.getLogger().warning("Trials: the arenas' dimensions are in the datapack; restart the server once more to open them.");
        } catch (Exception e) {
            pl.getLogger().warning("couldn't write the trial arenas' datapack: " + e);
        }
    }

    static boolean write(File pack, Theme t) throws Exception {
        String atts = "    \"minecraft:visual/sky_color\": \"" + t.sky + "\",\n    \"minecraft:visual/fog_color\": \"" + t.fog + "\",\n"
                + "    \"minecraft:visual/water_fog_color\": \"" + t.fog + "\",\n    \"minecraft:visual/fog_start_distance\": " + t.fogStart + ",\n"
                + "    \"minecraft:visual/fog_end_distance\": " + t.fogEnd + ",\n    \"minecraft:visual/sky_light_color\": \"" + t.light + "\",\n"
                + "    \"minecraft:visual/sky_light_factor\": 1.0,\n    \"minecraft:visual/ambient_light_color\": \"" + t.light + "\",\n"
                + "    \"minecraft:visual/cloud_color\": \"" + t.clouds + "\"";
        String biome = "{\n  \"has_precipitation\": false,\n  \"temperature\": 0.8,\n  \"downfall\": 0.4,\n  \"attributes\": {\n" + atts + "\n  },\n"
                + "  \"effects\": {\"water_color\": \"#3F76E4\", \"grass_color\": \"" + t.grass + "\", \"foliage_color\": \"" + t.grass + "\"},\n"
                + "  \"spawners\": {},\n  \"spawn_costs\": {},\n  \"carvers\": [],\n  \"features\": []\n}\n";
        String type = "{\n  \"ambient_light\": " + t.ambient + ",\n  \"attributes\": {\n" + atts + ",\n"
                + "    \"minecraft:gameplay/bed_rule\": {\"can_set_spawn\": \"never\", \"can_sleep\": \"never\", \"explodes\": false},\n"
                + "    \"minecraft:gameplay/respawn_anchor_works\": false\n  },\n"
                + "  \"coordinate_scale\": 1.0,\n  \"has_ceiling\": false,\n  \"has_ender_dragon_fight\": false,\n  \"has_fixed_time\": true,\n"
                + "  \"has_skylight\": true,\n  \"height\": 256,\n  \"infiniburn\": \"#minecraft:infiniburn_overworld\",\n  \"logical_height\": 256,\n"
                + "  \"min_y\": 0,\n  \"monster_spawn_block_light_limit\": 0,\n  \"monster_spawn_light_level\": 0,\n  \"skybox\": \"overworld\",\n  \"timelines\": []\n}\n";
        String dim = "{\n  \"type\": \"authority:" + t.id + "\",\n  \"generator\": {\n    \"type\": \"minecraft:flat\",\n    \"settings\": {\n"
                + "      \"biome\": \"authority:" + t.id + "\",\n      \"features\": false,\n      \"lakes\": false,\n      \"structure_overrides\": [],\n"
                + "      \"layers\": [{\"block\": \"minecraft:bedrock\", \"height\": 1}, {\"block\": \"minecraft:stone\", \"height\": " + (SURFACE - 4) + "},"
                + " {\"block\": \"minecraft:dirt\", \"height\": 3}, {\"block\": \"minecraft:grass_block\", \"height\": 1}]\n"
                + "    }\n  }\n}\n";
        boolean fresh = !new File(pack, "data/authority/dimension/" + t.id + ".json").exists();
        SpiritWorld.write(new File(pack, "data/authority/worldgen/biome/" + t.id + ".json"), biome);
        SpiritWorld.write(new File(pack, "data/authority/dimension_type/" + t.id + ".json"), type);
        SpiritWorld.write(new File(pack, "data/authority/dimension/" + t.id + ".json"), dim);
        return fresh;
    }

    /** once the worlds are up: no mobs, fire, weather or time of their own */
    public static void setup() {
        Sched.later(2, () -> {
            for (Theme t : THEMES) {
                World w = world(t);
                if (w == null) continue;
                SpiritWorld.rule(w, "doMobSpawning", "spawn_mobs", false);
                SpiritWorld.rule(w, "doFireTick", "fire_spread", false);
                SpiritWorld.rule(w, "doWeatherCycle", "advance_weather", false);
                SpiritWorld.rule(w, "doDaylightCycle", "advance_time", false);
                SpiritWorld.rule(w, "mobGriefing", "mob_griefing", false);
            }
        });
    }

    public static boolean isArena(World w) {
        if (w == null) return false;
        for (Theme t : THEMES) if (world(t) == w) return true;
        return false;
    }

    // ------------------------------------------------------------------ an arena

    /** a fresh arena's middle (the ground there), its chunks loading; null if that realm isn't open yet */
    public static Location allocate(Theme t) {
        World w = world(t);
        if (w == null) return null;
        int slot = (int) Vars.add("trial.arena.slot", 1);
        int x = (slot % 40) * 3000 - 60000, z = (slot / 40 % 40) * 3000 - 60000;
        return new Location(w, x + 0.5, SURFACE + 1, z + 0.5);
    }

    /**
     * Lays the arena (radius r) over a few ticks: clears what's above the grass, re-grasses it, scatters grass and
     * flowers and raises the altar. `done` runs when it's ready.
     */
    public static void prepare(Location c, int r, Theme theme, Material shrineBlock, Runnable done) {
        World w = c.getWorld();
        int cx = c.getBlockX(), cz = c.getBlockZ(), rr = r + 6;
        List<CompletableFuture<?>> loads = new ArrayList<>();
        for (int x = (cx - rr) >> 4; x <= (cx + rr) >> 4; x++)
            for (int z = (cz - rr) >> 4; z <= (cz + rr) >> 4; z++) loads.add(w.getChunkAtAsync(x, z));
        CompletableFuture.allOf(loads.toArray(new CompletableFuture[0])).thenRun(() -> Sched.later(1, () -> {
            List<int[]> cols = new ArrayList<>();
            for (int x = -rr; x <= rr; x++) for (int z = -rr; z <= rr; z++) if (x * x + z * z <= rr * rr) cols.add(new int[]{cx + x, cz + z});
            Random rnd = new Random();
            Material[] flowers = theme == ROT ? new Material[]{Material.WITHER_ROSE, Material.DEAD_BUSH, Material.ALLIUM}
                    : theme == SPIRIT ? new Material[]{Material.LILY_OF_THE_VALLEY, Material.AZURE_BLUET, Material.OXEYE_DAISY, Material.WHITE_TULIP}
                    : theme == ECLIPSE ? new Material[]{Material.POPPY, Material.ORANGE_TULIP, Material.RED_TULIP, Material.TORCHFLOWER}
                    : new Material[]{Material.DANDELION, Material.POPPY, Material.CORNFLOWER, Material.OXEYE_DAISY, Material.AZURE_BLUET, Material.ALLIUM};
            BlockData grass = Material.GRASS_BLOCK.createBlockData();
            int[] i = {0};
            Sched.loopWhile(1, () -> {
                int n = 0;
                while (i[0] < cols.size() && n++ < 700) {
                    int[] col = cols.get(i[0]++);
                    for (int y = SURFACE + 1; y <= SURFACE + 24; y++) {
                        Block b = w.getBlockAt(col[0], y, col[1]);
                        if (!b.getType().isAir()) b.setType(Material.AIR, false);
                    }
                    for (int y = SURFACE - 3; y < SURFACE; y++) w.getBlockAt(col[0], y, col[1]).setType(Material.DIRT, false);
                    w.getBlockAt(col[0], SURFACE, col[1]).setBlockData(grass, false);
                    double d = Math.hypot(col[0] - cx, col[1] - cz);
                    if (d < 4.5) continue;
                    double roll = rnd.nextDouble();
                    Block top = w.getBlockAt(col[0], SURFACE + 1, col[1]);
                    if (roll < 0.22) top.setType(Material.SHORT_GRASS, false);
                    else if (roll < 0.255) {
                        top.setBlockData(Bukkit.createBlockData("minecraft:tall_grass[half=lower]"), false);
                        top.getRelative(0, 1, 0).setBlockData(Bukkit.createBlockData("minecraft:tall_grass[half=upper]"), false);
                    } else if (roll < 0.285) top.setType(flowers[rnd.nextInt(flowers.length)], false);
                }
                if (i[0] < cols.size()) return true;
                altar(w, cx, cz, theme, shrineBlock);
                done.run();
                return false;
            });
        }));
    }

    /** the altar in the middle: a round dais of quartz, the shrine's block on it, a lantern on a post at each corner */
    static void altar(World w, int cx, int cz, Theme theme, Material shrineBlock) {
        Material floor = theme == ROT ? Material.POLISHED_BLACKSTONE_BRICKS : Material.CHISELED_QUARTZ_BLOCK;
        Material ring = theme == ROT ? Material.CRYING_OBSIDIAN : theme == ECLIPSE ? Material.GILDED_BLACKSTONE : Material.QUARTZ_BRICKS;
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            double d = Math.hypot(x, z);
            if (d > 3.4) continue;
            w.getBlockAt(cx + x, SURFACE, cz + z).setType(d > 2.4 ? ring : floor, false);
        }
        w.getBlockAt(cx, SURFACE + 1, cz).setType(shrineBlock == null || !shrineBlock.isSolid() ? Material.BEACON : shrineBlock, false);
        Material post = theme == ROT ? Material.POLISHED_BLACKSTONE_WALL : Material.QUARTZ_PILLAR;
        Material lamp = theme == ROT || theme == SPIRIT ? Material.SOUL_LANTERN : Material.LANTERN;
        for (int[] o : new int[][]{{3, 3}, {-3, 3}, {3, -3}, {-3, -3}}) {
            w.getBlockAt(cx + o[0], SURFACE + 1, cz + o[1]).setType(post, false);
            w.getBlockAt(cx + o[0], SURFACE + 2, cz + o[1]).setType(lamp, false);
        }
    }
}
