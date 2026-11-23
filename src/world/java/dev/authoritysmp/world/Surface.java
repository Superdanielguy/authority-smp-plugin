package dev.authoritysmp.world;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.ChunkGenerator.ChunkData;

import java.util.Random;

/** the top layers of each column: grass and dirt, sand and sandstone, red terracotta bands, snow, ash, mud... */
final class Surface {
    private Surface() {}

    static BlockData b(Material m) { return m.createBlockData(); }

    static final BlockData GRASS = b(Material.GRASS_BLOCK), DIRT = b(Material.DIRT), SAND = b(Material.SAND),
            SANDSTONE = b(Material.SANDSTONE), RED_SAND = b(Material.RED_SAND), GRAVEL = b(Material.GRAVEL),
            CLAY = b(Material.CLAY), STONE = b(Material.STONE), ANDESITE = b(Material.ANDESITE), TUFF = b(Material.TUFF),
            SNOW = b(Material.SNOW_BLOCK), POWDER = b(Material.POWDER_SNOW), PACKED_ICE = b(Material.PACKED_ICE),
            COARSE = b(Material.COARSE_DIRT), PODZOL = b(Material.PODZOL), ROOTED = b(Material.ROOTED_DIRT),
            MUD = b(Material.MUD), MOSS = b(Material.MOSS_BLOCK), BASALT = b(Material.BASALT), SMOOTH_BASALT = b(Material.SMOOTH_BASALT),
            BLACKSTONE = b(Material.BLACKSTONE), MAGMA = b(Material.MAGMA_BLOCK), CALCITE = b(Material.CALCITE),
            PALE_MOSS = b(Material.PALE_MOSS_BLOCK), DRIPSTONE = b(Material.DRIPSTONE_BLOCK), MYCELIUM = b(Material.MYCELIUM),
            DIORITE = b(Material.DIORITE), GRANITE = b(Material.GRANITE), DEEPSLATE = b(Material.DEEPSLATE), COBBLE = b(Material.MOSSY_COBBLESTONE),
            SMOOTH_SAND = b(Material.SMOOTH_SANDSTONE), WHITE_POWDER = b(Material.WHITE_CONCRETE_POWDER), PACKED_MUD = b(Material.PACKED_MUD),
            DIRT_PATH = b(Material.DIRT_PATH), SUSPICIOUS = b(Material.SAND);
    /** rock layers for cliffs (Terralith-style strata), by kind of land */
    static final BlockData[] STRATA = {STONE, STONE, ANDESITE, STONE, TUFF, STONE, ANDESITE, DIORITE, STONE, GRANITE};
    static final BlockData[] STRATA_COLD = {STONE, CALCITE, STONE, DEEPSLATE, STONE, ANDESITE, STONE, TUFF, CALCITE, STONE};
    static final BlockData[] STRATA_DRY = {SANDSTONE, SMOOTH_SAND, SANDSTONE, b(Material.TERRACOTTA), SANDSTONE, b(Material.WHITE_TERRACOTTA), SMOOTH_SAND, b(Material.ORANGE_TERRACOTTA)};
    static final BlockData[] STRATA_WHITE = {CALCITE, DIORITE, CALCITE, b(Material.WHITE_TERRACOTTA), CALCITE, STONE};
    static final BlockData[] DEMON_BANDS = {b(Material.BROWN_TERRACOTTA), b(Material.TERRACOTTA), b(Material.BROWN_TERRACOTTA), b(Material.GRAY_TERRACOTTA),
            b(Material.TERRACOTTA), b(Material.LIGHT_GRAY_TERRACOTTA), b(Material.BROWN_TERRACOTTA), b(Material.ORANGE_TERRACOTTA)};
    static final BlockData[] STRATA_LUSH = {STONE, COBBLE, STONE, ANDESITE, b(Material.MOSS_BLOCK), STONE, TUFF};
    static final BlockData[] BANDS = {b(Material.TERRACOTTA), b(Material.ORANGE_TERRACOTTA), b(Material.TERRACOTTA),
            b(Material.YELLOW_TERRACOTTA), b(Material.RED_TERRACOTTA), b(Material.BROWN_TERRACOTTA), b(Material.TERRACOTTA),
            b(Material.WHITE_TERRACOTTA), b(Material.LIGHT_GRAY_TERRACOTTA), b(Material.ORANGE_TERRACOTTA), b(Material.RED_TERRACOTTA)};

    static void layer(ChunkData d, int x, int top, int z, int depth, BlockData under) {
        for (int y = top - 1; y > top - 1 - depth; y--) d.setBlock(x, y, z, under);
    }

    static void paint(Terrain t, Terrain.Col c, int wx, int wz, int top, double slope, String biome, ChunkData d, Random r) {
        int x = wx & 15, z = wz & 15;
        double n = t.n3.at(wx / 18.0, wz / 18.0), fine = t.n9.at(wx / 5.0, wz / 5.0);
        // under water: sand, gravel, clay, mud
        if (top < Terrain.SEA) {
            BlockData bed;
            if (biome.contains("swamp") || biome.contains("mangrove")) bed = MUD;
            else if (c.sea && top < Terrain.SEA - 14) bed = n > 0.2 ? GRAVEL : SAND;
            else if (biome.contains("frozen")) bed = GRAVEL;
            else bed = n > 0.55 ? CLAY : n < -0.5 ? GRAVEL : SAND;
            d.setBlock(x, top, z, bed);
            layer(d, x, top, z, 3, bed == MUD ? MUD : bed == CLAY ? CLAY : SAND);
            return;
        }
        Terrain.Ground g = t.ground(c, wx, wz, biome);
        boolean steep = slope > 3.2 + fine * 0.8;
        boolean peak = top > 196 + fine * 6;
        boolean cold = biome.contains("snow") || biome.contains("frozen") || biome.contains("grove") || biome.contains("tundra")
                || biome.contains("sword_sanctum") || biome.contains("ice") || biome.contains("siberian") || biome.contains("alpine");
        // rock faces and peaks
        if (g != Terrain.Ground.ASH && (steep || peak)) {
            BlockData[] strata = biome.contains("white_cliffs") || biome.contains("salt") ? STRATA_WHITE : cold ? STRATA_COLD
                    : biome.contains("demon") ? DEMON_BANDS
                    : biome.contains("desert") || biome.contains("dunes") || biome.contains("sand_sea") || biome.contains("savanna") || biome.contains("arid") || biome.contains("oasis") ? STRATA_DRY
                    : biome.contains("jungle") || biome.contains("lush") || biome.contains("swamp") || biome.contains("fen") ? STRATA_LUSH : STRATA;
            BlockData rock = strata[Math.floorMod((int) Math.floor(top / 3.0 + n * 2.5), strata.length)];
            for (int y = top - 1; y > top - 7; y--) d.setBlock(x, y, z, strata[Math.floorMod((int) Math.floor(y / 3.0 + n * 2.5), strata.length)]);
            if (g == Terrain.Ground.RED) rock = BANDS[Math.floorMod(top + (int) (n * 3), BANDS.length)];
            else if (g == Terrain.Ground.SAND) rock = SANDSTONE;
            if ((peak || cold && top > 150) && slope < 6) rock = n > 0.3 ? PACKED_ICE : SNOW;
            else if (peak && slope < 9) rock = fine > 0 ? SNOW : CALCITE;
            d.setBlock(x, top, z, rock);
            return;
        }
        // the newer biomes' own ground
        switch (biome) {
            case "mushoku:demon_wastes", "mushoku:demon_highlands" -> {
                // the Demon Continent: hard brown earth, grit and dark rock, banded brown below
                d.setBlock(x, top, z, n > 0.35 ? COARSE : n < -0.4 ? PACKED_MUD : fine > 0.5 ? GRAVEL : fine < -0.55 ? TUFF : b(Material.BROWN_TERRACOTTA));
                for (int y = top - 1; y > top - 30 && y > 50; y--) d.setBlock(x, y, z, DEMON_BANDS[Math.floorMod(y + (int) (n * 3), DEMON_BANDS.length)]);
                return;
            }
            case "mushoku:fittoa_scar", "mushoku:strife_barrens" -> {
                d.setBlock(x, top, z, n > 0.2 ? COARSE : n < -0.45 ? GRAVEL : fine > 0.5 ? b(Material.DIRT_PATH) : (biome.contains("fittoa") ? COARSE : GRASS));
                layer(d, x, top, z, 3, DIRT);
                return;
            }
            case "mushoku:salt_flats" -> {
                double crack = Math.abs(t.n5.at(wx / 9.0, wz / 9.0));
                d.setBlock(x, top, z, crack < 0.05 ? SMOOTH_SAND : fine > 0.3 ? WHITE_POWDER : n < -0.5 ? SAND : CALCITE);
                layer(d, x, top, z, 3, CALCITE);
                return;
            }
            case "mushoku:gravel_desert" -> {
                d.setBlock(x, top, z, n > 0.25 ? GRAVEL : n < -0.3 ? SAND : fine > 0.4 ? ANDESITE : COARSE);
                layer(d, x, top, z, 3, GRAVEL);
                return;
            }
            case "mushoku:ashen_savanna" -> {
                d.setBlock(x, top, z, n > 0.35 ? COARSE : n < -0.45 ? TUFF : fine > 0.55 ? GRAVEL : GRASS);
                layer(d, x, top, z, 3, DIRT);
                return;
            }
            case "mushoku:hot_springs" -> {
                d.setBlock(x, top, z, n > 0.45 ? CALCITE : n < -0.5 ? TUFF : fine > 0.5 ? MOSS : GRASS);
                layer(d, x, top, z, 3, n > 0.3 ? CALCITE : DIRT);
                return;
            }
            case "mushoku:stony_spires", "minecraft:stony_peaks" -> {
                d.setBlock(x, top, z, n > 0.3 ? GRAVEL : fine > 0.2 ? ANDESITE : n < -0.4 ? COARSE : STONE);
                return;
            }
            case "mushoku:fen" -> {
                d.setBlock(x, top, z, n > 0.25 ? MUD : fine > 0.45 ? MOSS : GRASS);
                layer(d, x, top, z, 3, MUD);
                return;
            }
            case "mushoku:tropical_shore", "mushoku:sand_sea" -> {
                d.setBlock(x, top, z, SAND);
                layer(d, x, top, z, 4, SAND);
                layer(d, x, top - 4, z, 4, SANDSTONE);
                return;
            }
            case "mushoku:white_cliffs" -> {
                d.setBlock(x, top, z, slope > 1.5 ? CALCITE : GRASS);
                layer(d, x, top, z, 4, CALCITE);
                return;
            }
            case "mushoku:autumn_woods", "mushoku:birch_taiga", "minecraft:old_growth_spruce_taiga", "minecraft:old_growth_pine_taiga", "minecraft:taiga" -> {
                d.setBlock(x, top, z, n > 0.3 ? PODZOL : n < -0.45 ? COARSE : fine > 0.55 ? MOSS : GRASS);
                layer(d, x, top, z, 3, DIRT);
                if (cold && top > 120 && slope < 2.5 && n > 0.0) d.setBlock(x, top, z, SNOW);
                return;
            }
            case "mushoku:moonlight_grove", "mushoku:lush_valley", "minecraft:dark_forest", "minecraft:old_growth_birch_forest", "mushoku:lavender_fields", "mushoku:highland_meadow" -> {
                d.setBlock(x, top, z, n > 0.5 ? MOSS : n < -0.55 ? ROOTED : GRASS);
                layer(d, x, top, z, 3, DIRT);
                return;
            }
            case "mushoku:rocky_shrubland", "mushoku:arid_highlands" -> {
                d.setBlock(x, top, z, n > 0.4 ? COARSE : fine > 0.55 ? (n > 0 ? GRAVEL : ANDESITE) : n < -0.5 ? PACKED_MUD : GRASS);
                layer(d, x, top, z, 3, DIRT);
                return;
            }
            default -> {}
        }
        switch (g) {
            case SAND -> {
                d.setBlock(x, top, z, SAND);
                layer(d, x, top, z, 3, SAND);
                layer(d, x, top - 3, z, 5, SANDSTONE);
            }
            case RED -> {
                // flat tops red sand, the sides banded terracotta
                if (slope < 1.6) { d.setBlock(x, top, z, n > 0.4 ? COARSE : RED_SAND); layer(d, x, top, z, 2, RED_SAND); }
                else d.setBlock(x, top, z, BANDS[Math.floorMod(top, BANDS.length)]);
                for (int y = top - 3; y > top - 40 && y > 50; y--) d.setBlock(x, y, z, BANDS[Math.floorMod(y, BANDS.length)]);
            }
            case COARSE -> {
                d.setBlock(x, top, z, n > 0.25 ? COARSE : n < -0.45 ? ROOTED : GRASS);
                layer(d, x, top, z, 3, DIRT);
            }
            case PODZOL -> {
                d.setBlock(x, top, z, n > 0.2 ? PODZOL : n < -0.55 ? MOSS : GRASS);
                layer(d, x, top, z, 4, DIRT);
            }
            case MUD -> {
                d.setBlock(x, top, z, n > 0.3 ? MUD : GRASS);
                layer(d, x, top, z, 4, MUD);
            }
            case MOSS -> {
                d.setBlock(x, top, z, n > 0.45 ? MOSS : n < -0.5 ? PODZOL : GRASS);
                layer(d, x, top, z, 3, DIRT);
            }
            case BLIGHT -> {
                d.setBlock(x, top, z, n > 0.3 ? PALE_MOSS : n < -0.3 ? COARSE : (fine > 0.5 ? MYCELIUM : GRASS));
                layer(d, x, top, z, 3, DIRT);
            }
            case ASH -> {
                BlockData a = fine > 0.6 ? MAGMA : n > 0.35 ? BASALT : n < -0.35 ? BLACKSTONE : (fine < -0.4 ? SMOOTH_BASALT : TUFF);
                d.setBlock(x, top, z, a);
                layer(d, x, top, z, 5, n > 0 ? BLACKSTONE : BASALT);
            }
            case STONE -> {
                d.setBlock(x, top, z, n > 0.3 ? GRAVEL : fine > 0 ? ANDESITE : STONE);
            }
            case GRAVEL -> {
                d.setBlock(x, top, z, GRAVEL);
                layer(d, x, top, z, 2, GRAVEL);
            }
            default -> {
                // dry patches of coarse dirt in drier grassland, a gravel path here and there
                BlockData topB = GRASS;
                if (c.dry > 0.35 && n > 0.45) topB = COARSE;
                else if (c.forest > 0.4 && n > 0.55) topB = PODZOL;
                else if (n < -0.62 && fine > 0.2) topB = MOSS;
                else if (fine > 0.78 && slope > 1.2) topB = COARSE;
                d.setBlock(x, top, z, topB);
                layer(d, x, top, z, 3 + (fine > 0 ? 1 : 0), DIRT);
            }
        }
        // the snowy north: snow on the ground (vanilla's freezing adds the thin snow on top and ice on water)
        if (cold && g != Terrain.Ground.ASH && top > 120 && slope < 2.5 && n > 0.0) d.setBlock(x, top, z, SNOW);
    }
}
