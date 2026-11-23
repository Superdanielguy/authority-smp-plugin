package dev.authoritysmp.world;

import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

/**
 * The small things that make land look lived-in (in the spirit of Terralith): mossy boulders and fallen logs in the
 * woods, leaf litter and wildflower drifts, shrubs on the grassland, dry grass, rock piles and termite mounds on the
 * savanna, sandstone rocks, bones and cactus flowers in the deserts, hoodoos in the badlands, puddles with lily pads in
 * the wetlands, steaming pools in the hot springs, ice boulders in the snow, pale moss and dead trunks in the blight,
 * driftwood on the beaches. Placed after vanilla's own trees and flowers, only on open ground inside each chunk.
 */
final class Details extends BlockPopulator {
    final RzGenerator gen;

    Details(RzGenerator gen) { this.gen = gen; }

    LimitedRegion reg;

    static boolean open(Material m) {
        return m.isAir() || m == Material.SHORT_GRASS || m == Material.TALL_GRASS || m == Material.FERN || m == Material.SNOW
                || m == Material.SHORT_DRY_GRASS || m == Material.DEAD_BUSH;
    }

    static boolean soil(Material m) {
        return m == Material.GRASS_BLOCK || m == Material.DIRT || m == Material.PODZOL || m == Material.COARSE_DIRT || m == Material.MOSS_BLOCK
                || m == Material.SAND || m == Material.RED_SAND || m == Material.MUD || m == Material.ROOTED_DIRT || m == Material.SNOW_BLOCK
                || m == Material.GRAVEL || m == Material.PALE_MOSS_BLOCK || m == Material.CALCITE || m == Material.STONE || m == Material.ANDESITE
                || m == Material.PACKED_MUD || m == Material.TERRACOTTA || m == Material.TUFF || m == Material.MYCELIUM;
    }

    void set(int x, int y, int z, String b) {
        if (!reg.isInRegion(x, y, z)) return;
        reg.setBlockData(x, y, z, RzGenerator.block(b));
    }

    void soft(int x, int y, int z, String b) {
        if (!reg.isInRegion(x, y, z) || !open(reg.getType(x, y, z))) return;
        reg.setBlockData(x, y, z, RzGenerator.block(b));
    }

    /** the first open block above the ground at x, z (or -999 if the column is water, a tree or not loaded) */
    int ground(int x, int z) {
        Terrain.Col c = gen.terrain.col(x, z);
        if (c.voidCol) return -999;
        int y = (int) Math.floor(c.h) + 1;
        if (y <= Terrain.SEA) return -999;
        if (!reg.isInRegion(x, y, z)) return -999;
        if (!soil(reg.getType(x, y - 1, z)) || !open(reg.getType(x, y, z))) return -999;
        return y;
    }

    @Override
    public void populate(WorldInfo info, Random r, int cx, int cz, LimitedRegion region) {
        reg = region;
        if (gen.biomes == null) return;
        int bx = cx << 4, bz = cz << 4;
        String biome = gen.biomes.keyAt(bx + 8, bz + 8);
        try {
            decorate(biome, r, bx, bz);
        } catch (RuntimeException ignored) {
            // a detail never breaks a chunk
        }
    }

    int rx(Random r, int b, int pad) { return b + pad + r.nextInt(16 - 2 * pad); }

    void decorate(String biome, Random r, int bx, int bz) {
        boolean forest = biome.contains("forest") || biome.contains("woods") || biome.contains("grove") || biome.contains("taiga") || biome.contains("kemaldy")
                || biome.equals("rezero:elior_forest") || biome.contains("lush_valley") || biome.contains("caged_insect") || biome.contains("shamrock");
        boolean grass = biome.contains("plains") || biome.contains("meadow") || biome.contains("fields") || biome.contains("lifaus") || biome.contains("castour")
                || biome.contains("crau") || biome.contains("heartlands") || biome.contains("lavender");
        boolean savanna = biome.contains("savanna") || biome.contains("shrubland") || biome.contains("arid") || biome.contains("zarestia") || biome.contains("brownlands");
        boolean desert = biome.contains("desert") || biome.contains("dunes") || biome.contains("sand_sea") || biome.contains("wasteland") || biome.contains("salt_flats");
        boolean badlands = biome.contains("badlands") || biome.contains("crimson_hills");
        boolean wet = biome.contains("swamp") || biome.contains("fen") || biome.contains("aihiya");
        boolean snowy = biome.contains("snow") || biome.contains("eder") || biome.contains("siberian") || biome.contains("alpine") || biome.contains("ice_spikes")
                || biome.contains("gusteko") || biome.contains("frozen");
        boolean jungle = biome.contains("jungle") || biome.contains("tropics") || biome.contains("bamboo");
        boolean rocky = biome.contains("windswept") || biome.contains("peaks") || biome.contains("spires") || biome.contains("highland") || biome.contains("magolya");

        if (forest) {
            if (r.nextInt(3) == 0) fallenLog(r, bx, bz, biome);
            if (r.nextInt(4) == 0) boulder(r, rx(r, bx, 3), rx(r, bz, 3), 1.4 + r.nextDouble() * 1.4, true);
            litter(r, bx, bz, 10 + r.nextInt(14), biome.contains("autumn") ? "minecraft:leaf_litter" : r.nextBoolean() ? "minecraft:leaf_litter" : "minecraft:moss_carpet");
            if (biome.contains("moonlight") || biome.contains("lush")) scatter(r, bx, bz, 6, "minecraft:lily_of_the_valley", "minecraft:fern", "minecraft:firefly_bush");
            if (biome.contains("taiga")) scatter(r, bx, bz, 4, "minecraft:sweet_berry_bush[age=3]", "minecraft:fern", "minecraft:large_fern[half=lower]");
        }
        if (grass) {
            if (r.nextInt(3) == 0) shrub(r, rx(r, bx, 2), rx(r, bz, 2), "minecraft:oak_log", "minecraft:oak_leaves[persistent=true]");
            if (r.nextInt(9) == 0) boulder(r, rx(r, bx, 3), rx(r, bz, 3), 1.2 + r.nextDouble(), false);
            if (biome.contains("lavender")) scatter(r, bx, bz, 26, "minecraft:allium", "minecraft:lilac[half=lower]", "minecraft:wildflowers[flower_amount=4,facing=north]");
            else drift(r, bx, bz);
            scatter(r, bx, bz, 5, "minecraft:bush", "minecraft:short_grass", "minecraft:short_grass");
        }
        if (savanna) {
            if (r.nextInt(3) == 0) shrub(r, rx(r, bx, 2), rx(r, bz, 2), "minecraft:acacia_log", "minecraft:acacia_leaves[persistent=true]");
            if (r.nextInt(6) == 0) mound(r, rx(r, bx, 2), rx(r, bz, 2));
            if (r.nextInt(5) == 0) boulder(r, rx(r, bx, 3), rx(r, bz, 3), 1 + r.nextDouble() * 1.2, false);
            scatter(r, bx, bz, 10, "minecraft:short_dry_grass", "minecraft:tall_dry_grass", "minecraft:short_dry_grass");
        }
        if (desert) {
            if (r.nextInt(4) == 0) sandRock(r, rx(r, bx, 3), rx(r, bz, 3));
            if (r.nextInt(14) == 0) bones(r, rx(r, bx, 3), rx(r, bz, 3));
            scatter(r, bx, bz, 3, "minecraft:dead_bush", "minecraft:short_dry_grass", "minecraft:dead_bush");
            if (r.nextInt(5) == 0) cactusFlower(r, bx, bz);
        }
        if (badlands && r.nextInt(3) == 0) hoodoo(r, rx(r, bx, 3), rx(r, bz, 3));
        if (wet) {
            if (r.nextInt(2) == 0) puddle(r, rx(r, bx, 4), rx(r, bz, 4), false);
            scatter(r, bx, bz, 6, "minecraft:firefly_bush", "minecraft:fern", "minecraft:blue_orchid");
        }
        if (biome.equals("rezero:hot_springs") && r.nextInt(3) == 0) puddle(r, rx(r, bx, 4), rx(r, bz, 4), true);
        if (snowy && r.nextInt(5) == 0) boulderOf(r, rx(r, bx, 3), rx(r, bz, 3), 1.2 + r.nextDouble() * 1.3, "minecraft:packed_ice", "minecraft:snow_block", "minecraft:packed_ice");
        if (jungle) {
            if (r.nextInt(3) == 0) boulder(r, rx(r, bx, 3), rx(r, bz, 3), 1.5 + r.nextDouble(), true);
            scatter(r, bx, bz, 6, "minecraft:large_fern[half=lower]", "minecraft:fern", "minecraft:firefly_bush");
        }
        if (rocky && r.nextInt(3) == 0) boulder(r, rx(r, bx, 3), rx(r, bz, 3), 1.2 + r.nextDouble() * 1.8, false);
        if (biome.contains("blight") || biome.contains("pale_garden")) {
            litter(r, bx, bz, 12, "minecraft:pale_moss_carpet");
            if (r.nextInt(4) == 0) deadTrunk(r, rx(r, bx, 2), rx(r, bz, 2));
            scatter(r, bx, bz, 3, "minecraft:closed_eyeblossom", "minecraft:closed_eyeblossom");
        }
        if ((biome.contains("beach") || biome.contains("shore")) && r.nextInt(6) == 0) driftwood(r, bx, bz);
        if (biome.contains("sakura") || biome.contains("kararagi_blossom") || biome.contains("cherry")) litter(r, bx, bz, 14, "minecraft:pink_petals");
        if (biome.contains("mushroom")) scatter(r, bx, bz, 6, "minecraft:brown_mushroom", "minecraft:red_mushroom");
    }

    // ------------------------------------------------------------------ pieces

    void boulder(Random r, int x, int z, double rad, boolean mossy) {
        if (mossy) boulderOf(r, x, z, rad, "minecraft:mossy_cobblestone", "minecraft:cobblestone", "minecraft:stone", "minecraft:moss_block");
        else boulderOf(r, x, z, rad, "minecraft:stone", "minecraft:andesite", "minecraft:cobblestone", "minecraft:tuff");
    }

    void boulderOf(Random r, int x, int z, double rad, String... mats) {
        int g = ground(x, z);
        if (g < 0) return;
        int R = (int) Math.ceil(rad);
        double sq = 0.6 + r.nextDouble() * 0.4;
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) for (int dy = -1; dy <= R; dy++) {
            double d = Math.sqrt(dx * dx + dz * dz + (dy / sq) * (dy / sq));
            if (d > rad + r.nextDouble() * 0.3) continue;
            set(x + dx, g - 1 + dy, z + dz, mats[r.nextInt(mats.length)]);
        }
        if (mats[0].contains("moss")) for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++)
            if (r.nextInt(3) == 0) {
                int top = g - 1 + (int) Math.floor(Math.sqrt(Math.max(0, rad * rad - dx * dx - dz * dz)) * sq) + 1;
                soft(x + dx, top, z + dz, "minecraft:moss_carpet");
            }
    }

    void fallenLog(Random r, int bx, int bz, String biome) {
        String log = biome.contains("birch") || biome.contains("moonlight") ? "birch" : biome.contains("taiga") || biome.contains("spruce") || biome.contains("siberian") ? "spruce"
                : biome.contains("dark") || biome.contains("kemaldy") ? "dark_oak" : biome.contains("jungle") || biome.contains("lush") ? "jungle" : "oak";
        boolean alongX = r.nextBoolean();
        int len = 4 + r.nextInt(4);
        int x = bx + 2 + r.nextInt(alongX ? 12 - len : 12), z = bz + 2 + r.nextInt(alongX ? 12 : 12 - len);
        int g = ground(x, z);
        if (g < 0) return;
        for (int i = 0; i < len; i++) {
            int px = x + (alongX ? i : 0), pz = z + (alongX ? 0 : i);
            int gg = ground(px, pz);
            if (gg < 0 || Math.abs(gg - g) > 1) return;
        }
        for (int i = 0; i < len; i++) {
            int px = x + (alongX ? i : 0), pz = z + (alongX ? 0 : i);
            set(px, g, pz, "minecraft:" + log + "_log[axis=" + (alongX ? "x" : "z") + "]");
            if (r.nextInt(3) == 0) soft(px, g + 1, pz, r.nextBoolean() ? "minecraft:moss_carpet" : r.nextBoolean() ? "minecraft:brown_mushroom" : "minecraft:red_mushroom");
        }
    }

    void litter(Random r, int bx, int bz, int n, String block) {
        for (int i = 0; i < n; i++) {
            int x = bx + r.nextInt(16), z = bz + r.nextInt(16);
            int g = ground(x, z);
            if (g < 0) continue;
            String b = block;
            if (block.endsWith("leaf_litter")) b = block + "[segment_amount=" + (1 + r.nextInt(4)) + ",facing=" + face(r) + "]";
            if (block.endsWith("pink_petals")) b = block + "[flower_amount=" + (1 + r.nextInt(4)) + ",facing=" + face(r) + "]";
            soft(x, g, z, b);
        }
    }

    static String face(Random r) { return new String[]{"north", "south", "east", "west"}[r.nextInt(4)]; }

    void scatter(Random r, int bx, int bz, int n, String... blocks) {
        for (int i = 0; i < n; i++) {
            int x = bx + r.nextInt(16), z = bz + r.nextInt(16);
            int g = ground(x, z);
            if (g < 0) continue;
            String b = blocks[r.nextInt(blocks.length)];
            Material below = reg.getType(x, g - 1, z);
            boolean sandy = below == Material.SAND || below == Material.RED_SAND;
            if (b.contains("dead_bush") || b.contains("dry_grass")) { if (!sandy && below != Material.GRASS_BLOCK && below != Material.COARSE_DIRT && below != Material.TERRACOTTA) continue; }
            else if (sandy || below == Material.STONE || below == Material.ANDESITE || below == Material.CALCITE || below == Material.GRAVEL) continue;
            soft(x, g, z, b);
            if (b.contains("[half=lower]")) soft(x, g + 1, z, b.replace("half=lower", "half=upper"));
        }
    }

    /** a drift of mixed wildflowers in one corner of the chunk */
    void drift(Random r, int bx, int bz) {
        if (r.nextInt(3) != 0) return;
        int cx = bx + 4 + r.nextInt(8), cz = bz + 4 + r.nextInt(8);
        String[] f = {"minecraft:wildflowers[flower_amount=3,facing=north]", "minecraft:dandelion", "minecraft:poppy", "minecraft:cornflower",
                "minecraft:oxeye_daisy", "minecraft:azure_bluet", "minecraft:wildflowers[flower_amount=4,facing=east]"};
        for (int i = 0; i < 14; i++) {
            int x = cx + r.nextInt(7) - 3, z = cz + r.nextInt(7) - 3;
            int g = ground(x, z);
            if (g < 0 || reg.getType(x, g - 1, z) != Material.GRASS_BLOCK) continue;
            soft(x, g, z, f[r.nextInt(f.length)]);
        }
    }

    void shrub(Random r, int x, int z, String log, String leaves) {
        int g = ground(x, z);
        if (g < 0 || reg.getType(x, g - 1, z) != Material.GRASS_BLOCK && reg.getType(x, g - 1, z) != Material.COARSE_DIRT) return;
        set(x, g, z, log);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = 0; dy <= 1; dy++) {
            if (dx == 0 && dz == 0 && dy == 0) continue;
            if (Math.abs(dx) + Math.abs(dz) + dy > 2 || r.nextInt(5) == 0) continue;
            soft(x + dx, g + dy, z + dz, leaves);
        }
    }

    /** termite mounds: a lumpy spire of packed mud */
    void mound(Random r, int x, int z) {
        int g = ground(x, z);
        if (g < 0) return;
        int h = 2 + r.nextInt(3);
        for (int y = 0; y < h; y++) {
            set(x, g + y, z, y == h - 1 ? "minecraft:mud_bricks" : "minecraft:packed_mud");
            if (y == 0) for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (r.nextBoolean()) soft(x + o[0], g, z + o[1], "minecraft:packed_mud");
        }
    }

    void sandRock(Random r, int x, int z) {
        boulderOf(r, x, z, 1.2 + r.nextDouble() * 1.6, "minecraft:sandstone", "minecraft:smooth_sandstone", "minecraft:sandstone", "minecraft:cut_sandstone");
    }

    /** half-buried bones of something big */
    void bones(Random r, int x, int z) {
        int g = ground(x, z);
        if (g < 0) return;
        boolean ax = r.nextBoolean();
        int len = 5 + r.nextInt(4);
        for (int i = 0; i < len; i++) {
            int px = x + (ax ? i - len / 2 : 0), pz = z + (ax ? 0 : i - len / 2);
            set(px, g - 1, pz, "minecraft:bone_block[axis=" + (ax ? "x" : "z") + "]");
            if (i % 2 == 1) {
                set(px + (ax ? 0 : 1), g, pz + (ax ? 1 : 0), "minecraft:bone_block[axis=y]");
                set(px - (ax ? 0 : 1), g, pz - (ax ? 1 : 0), "minecraft:bone_block[axis=y]");
            }
        }
    }

    void cactusFlower(Random r, int bx, int bz) {
        int x = rx(r, bx, 2), z = rx(r, bz, 2);
        int g = ground(x, z);
        if (g < 0 || reg.getType(x, g - 1, z) != Material.SAND) return;
        for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (!open(reg.getType(x + o[0], g, z + o[1]))) return;
        int h = 1 + r.nextInt(3);
        for (int y = 0; y < h; y++) set(x, g + y, z, "minecraft:cactus");
        soft(x, g + h, z, "minecraft:cactus_flower");
    }

    /** a badlands hoodoo: a striped pillar with a wider cap */
    void hoodoo(Random r, int x, int z) {
        int g = ground(x, z);
        if (g < 0) return;
        int h = 4 + r.nextInt(6);
        String[] band = {"minecraft:terracotta", "minecraft:orange_terracotta", "minecraft:red_terracotta", "minecraft:yellow_terracotta", "minecraft:brown_terracotta", "minecraft:white_terracotta"};
        for (int y = -1; y < h; y++) {
            String b = band[Math.floorMod(g + y, band.length)];
            set(x, g + y, z, b);
            if (y < 2) for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) set(x + o[0], g + y, z + o[1], b);
        }
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) set(x + dx, g + h, z + dz, "minecraft:red_sandstone");
    }

    /** a shallow pool: lily pads in the wetlands, a steaming calcite-rimmed spring in the hot springs */
    void puddle(Random r, int x, int z, boolean hot) {
        int g = ground(x, z);
        if (g < 0) return;
        int R = 2 + r.nextInt(2);
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) if (ground(x + dx, z + dz) != g) return;
        for (int dx = -R - 1; dx <= R + 1; dx++) for (int dz = -R - 1; dz <= R + 1; dz++) {
            double d = Math.hypot(dx, dz);
            if (d <= R) {
                set(x + dx, g - 1, z + dz, "minecraft:water");
                set(x + dx, g - 2, z + dz, hot ? (r.nextInt(4) == 0 ? "minecraft:magma_block" : "minecraft:calcite") : "minecraft:mud");
                if (d > R - 1.2 && d <= R) set(x + dx, g - 3, z + dz, hot ? "minecraft:calcite" : "minecraft:mud");
                if (hot && d <= R - 1) set(x + dx, g - 2, z + dz, "minecraft:water");
                if (hot && d <= R - 1) set(x + dx, g - 3, z + dz, r.nextInt(3) == 0 ? "minecraft:magma_block" : "minecraft:calcite");
                if (!hot && r.nextInt(5) == 0) soft(x + dx, g, z + dz, "minecraft:lily_pad");
            } else if (d <= R + 1 && hot) set(x + dx, g - 1, z + dz, r.nextBoolean() ? "minecraft:calcite" : "minecraft:tuff");
        }
    }

    void deadTrunk(Random r, int x, int z) {
        int g = ground(x, z);
        if (g < 0) return;
        int h = 3 + r.nextInt(4);
        for (int y = 0; y < h; y++) set(x, g + y, z, "minecraft:stripped_pale_oak_log");
        if (r.nextBoolean()) set(x + 1, g + h - 1, z, "minecraft:stripped_pale_oak_log[axis=x]");
        soft(x, g + h, z, "minecraft:pale_moss_carpet");
    }

    void driftwood(Random r, int bx, int bz) {
        boolean ax = r.nextBoolean();
        int x = rx(r, bx, 3), z = rx(r, bz, 3), g = ground(x, z);
        if (g < 0) return;
        for (int i = 0; i < 3 + r.nextInt(3); i++) {
            int px = x + (ax ? i : 0), pz = z + (ax ? 0 : i);
            if (ground(px, pz) != g) return;
            set(px, g, pz, "minecraft:stripped_oak_log[axis=" + (ax ? "x" : "z") + "]");
        }
    }
}
