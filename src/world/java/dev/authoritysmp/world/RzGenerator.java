package dev.authoritysmp.world;

import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

/**
 * The Re:Zero world. This builds the ground itself (stone, then the top layers for each biome, water, the volcano's
 * lava, the waterfall at the edge of the world); vanilla then adds its caves, ores, trees, flowers, villages and the
 * rest on top, the same as any world. Outside the continent the sea runs out to the Great Waterfall: the water pours
 * over the edge straight down into the void.
 */
final class RzGenerator extends ChunkGenerator {
    final RzMap map;
    volatile Terrain terrain;
    volatile Biomes biomes;
    volatile Landmarks landmarks;

    RzGenerator(RzMap map) { this.map = map; }

    Terrain terrain(WorldInfo info) {
        Terrain t = terrain;
        if (t == null) synchronized (this) {
            if (terrain == null) {
                Terrain nt = new Terrain(map, info.getSeed());
                biomes = new Biomes(nt);
                landmarks = new Landmarks(nt);
                terrain = nt;
            }
            t = terrain;
        }
        return t;
    }

    @Override public boolean shouldGenerateNoise() { return false; }
    @Override public boolean shouldGenerateSurface() { return false; }
    @Override public boolean shouldGenerateCaves() { return true; }
    @Override public boolean shouldGenerateDecorations() { return true; }
    @Override public boolean shouldGenerateMobs() { return true; }
    @Override public boolean shouldGenerateStructures() { return true; }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo info) {
        terrain(info);
        return biomes;
    }

    static final BlockData STONE = Material.STONE.createBlockData(), DEEPSLATE = Material.DEEPSLATE.createBlockData(),
            BEDROCK = Material.BEDROCK.createBlockData(), WATER = Material.WATER.createBlockData(),
            FALLING = Bukkit.createBlockData("minecraft:water[level=8]"), LAVA = Material.LAVA.createBlockData();

    @Override
    public void generateNoise(WorldInfo info, Random random, int cx, int cz, ChunkData data) {
        Terrain t = terrain(info);
        int minY = data.getMinHeight(), maxY = data.getMaxHeight();
        int bx = cx << 4, bz = cz << 4;
        // columns for this chunk and one around it (for slopes and the waterfall's edge)
        Terrain.Col[] cols = new Terrain.Col[18 * 18];
        for (int dz = -1; dz <= 16; dz++)
            for (int dx = -1; dx <= 16; dx++) cols[(dz + 1) * 18 + dx + 1] = t.col(bx + dx, bz + dz);
        Random r = new Random(info.getSeed() ^ (cx * 341873128712L + cz * 132897987541L));
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                Terrain.Col c = cols[(z + 1) * 18 + x + 1];
                int wx = bx + x, wz = bz + z;
                if (c.voidCol) {
                    // the Great Waterfall: where the sea pours over the edge, a curtain of falling water
                    boolean pour = false;
                    for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        Terrain.Col n = cols[(z + 1 + o[1]) * 18 + x + 1 + o[0]];
                        if (!n.voidCol && n.h < Terrain.SEA) pour = true;
                    }
                    if (pour) data.setRegion(x, minY + 1, z, x + 1, Terrain.SEA + 1, z + 1, FALLING);
                    continue;
                }
                int top = (int) Math.floor(c.h);
                top = Math.max(minY + 2, Math.min(maxY - 2, top));
                // bedrock floor, deepslate, stone
                int deepTop = Math.min(top + 1, r.nextInt(6));
                if (deepTop > minY + 1) data.setRegion(x, minY + 1, z, x + 1, deepTop, z + 1, DEEPSLATE);
                if (top >= deepTop) data.setRegion(x, Math.max(deepTop, minY + 1), z, x + 1, top + 1, z + 1, STONE);
                data.setBlock(x, minY, z, BEDROCK);
                for (int y = minY + 1; y < minY + 5; y++) if (r.nextInt(5) >= y - minY) data.setBlock(x, y, z, BEDROCK);
                // slope: the steepest drop to a neighbour
                double slope = 0;
                for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    Terrain.Col n = cols[(z + 1 + o[1]) * 18 + x + 1 + o[0]];
                    if (!n.voidCol) slope = Math.max(slope, Math.abs(n.h - c.h));
                }
                String biome = biomes.keyAt(wx, wz);
                Surface.paint(t, c, wx, wz, top, slope, biome, data, r);
                // water and lava
                if (top < Terrain.SEA) data.setRegion(x, top + 1, z, x + 1, Terrain.SEA + 1, z + 1, WATER);
                if (c.lavaTop > top) data.setRegion(x, top + 1, z, x + 1, (int) c.lavaTop + 1, z + 1, LAVA);
                landmarks.column(data, x, z, wx, wz, top);
            }
        }
    }

    /** used for placing villages and other structures on the real ground */
    @Override
    public int getBaseHeight(WorldInfo info, Random random, int x, int z, HeightMap heightMap) {
        Terrain.Col c = terrain(info).col(x, z);
        if (c.voidCol) return info.getMinHeight();
        int top = (int) Math.floor(c.h) + 1;
        if (heightMap == HeightMap.OCEAN_FLOOR || heightMap == HeightMap.OCEAN_FLOOR_WG) return top;
        return Math.max(top, Terrain.SEA + 1);
    }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        Terrain.Col c = terrain(world).col(map.spawnX, map.spawnZ);
        return new Location(world, map.spawnX + 0.5, Math.max(Terrain.SEA + 1, Math.floor(c.h) + 1), map.spawnZ + 0.5);
    }
}
