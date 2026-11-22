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
            PALE_MOSS = b(Material.PALE_MOSS_BLOCK), DRIPSTONE = b(Material.DRIPSTONE_BLOCK), MYCELIUM = b(Material.MYCELIUM);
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
        boolean cold = biome.contains("snow") || biome.contains("frozen") || biome.contains("grove") || biome.contains("eder")
                || biome.contains("virga") || biome.contains("ice") || biome.contains("gusteko");
        // rock faces and peaks
        if (g != Terrain.Ground.ASH && (steep || peak)) {
            BlockData rock = fine > 0.55 ? ANDESITE : fine < -0.6 ? TUFF : STONE;
            if (g == Terrain.Ground.RED) rock = BANDS[Math.floorMod(top + (int) (n * 3), BANDS.length)];
            else if (g == Terrain.Ground.SAND) rock = SANDSTONE;
            if ((peak || cold && top > 150) && slope < 6) rock = n > 0.3 ? PACKED_ICE : SNOW;
            else if (peak && slope < 9) rock = fine > 0 ? SNOW : CALCITE;
            d.setBlock(x, top, z, rock);
            return;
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
                d.setBlock(x, top, z, topB);
                layer(d, x, top, z, 3 + (fine > 0 ? 1 : 0), DIRT);
            }
        }
        // the snowy north: snow on the ground (vanilla's freezing adds the thin snow on top and ice on water)
        if (cold && g != Terrain.Ground.ASH && top > 120 && slope < 2.5 && n > 0.0) d.setBlock(x, top, z, SNOW);
    }
}
