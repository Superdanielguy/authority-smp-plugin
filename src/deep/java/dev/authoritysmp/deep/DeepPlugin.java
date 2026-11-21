package dev.authoritysmp.deep;

import org.bukkit.Material;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Random;

/**
 * The overworld's generator for the deep caves (set in bukkit.yml by AuthoritySMP). Vanilla builds every chunk exactly
 * as usual (with the AuthoritySMP datapack, the world reaches down to y -256); the one thing changed is that vanilla
 * fills every open space below y -54 with lava (hard-coded since 1.18), so the deep layer's caves would all be
 * lava. Right after vanilla's noise, that lava becomes air again, before lighting and features run. The very bottom
 * keeps its sea of lava.
 */
public final class DeepPlugin extends JavaPlugin {
    static final int LAVA_SEA = -232, TOP = -56;

    @Override
    public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) { return new Gen(); }

    static final class Gen extends ChunkGenerator {
        @Override public boolean shouldGenerateNoise() { return true; }
        @Override public boolean shouldGenerateSurface() { return true; }
        @Override public boolean shouldGenerateCaves() { return true; }
        @Override public boolean shouldGenerateDecorations() { return true; }
        @Override public boolean shouldGenerateMobs() { return true; }
        @Override public boolean shouldGenerateStructures() { return true; }

        /** vanilla's cave carvers reach the new bottom too (and run after the noise): their lava goes the same way */
        @Override
        public void generateCaves(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) { unlava(data); }

        @Override
        public void generateNoise(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) { unlava(data); }

        static void unlava(ChunkData data) {
            int from = Math.max(data.getMinHeight(), LAVA_SEA);
            if (from >= TOP) return;
            for (int y = from; y < TOP; y++)
                for (int x = 0; x < 16; x++)
                    for (int z = 0; z < 16; z++)
                        if (data.getType(x, y, z) == Material.LAVA) data.setBlock(x, y, z, Material.CAVE_AIR);
        }
    }
}
