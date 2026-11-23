package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * The Re:Zero world's air, drawn round the player by the mod: drifting sand over the Augria Dunes (and the Sand Time
 * gusts), snow glittering in the frozen Elior Forest, ash and embers round Jimuna, the Blacksnake blight's dark spores,
 * fireflies in the valleys and grasslands at night, cherry petals in Kararagi, glowing motes round Flügel's Tree, and
 * mist rising off the Great Waterfall at the edge of the world. Only in the Re:Zero world (its biomes are "rezero:").
 */
public final class Atmosphere {
    static final Random R = new Random();
    static int tick;
    static String biome = "";

    private Atmosphere() {}

    static double r(double a, double b) { return a + R.nextDouble() * (b - a); }

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused()) return;
        tick++;
        Vec3 p = mc.player.position();
        if (tick % 10 == 0) {
            try { biome = level.getBiome(BlockPos.containing(p)).getRegisteredName(); } catch (RuntimeException e) { biome = ""; }
        }
        if (!biome.startsWith("rezero:")) return;
        // night (or deep shade): the sky light reaching the player is low
        boolean night = level.getMaxLocalRawBrightness(BlockPos.containing(p).above(2)) < 7;
        boolean rain = level.isRaining();
        switch (biome) {
            case "rezero:augria_dunes" -> {
                // fine sand blowing west to east; every so often a Sand Time gust
                boolean gust = (level.getGameTime() / 400) % 6 == 0;
                int n = gust ? 26 : 5;
                BlockParticleOption sand = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
                for (int i = 0; i < n; i++) at(level, sand, p, 18, 1, 10, gust ? 0.8 : 0.15, 0, 0.05);
                if (gust && tick % 2 == 0) for (int i = 0; i < 4; i++) at(level, ParticleTypes.WHITE_ASH, p, 10, 0, 6, 0.6, 0, 0);
            }
            case "rezero:elior_forest", "rezero:eder_snowfield" -> {
                for (int i = 0; i < 6; i++) at(level, ParticleTypes.SNOWFLAKE, p, 16, 2, 14, r(-0.02, 0.02), -0.04, r(-0.02, 0.02));
                if (tick % 3 == 0) at(level, ParticleTypes.END_ROD, p, 10, 0, 6, 0, -0.005, 0);
            }
            case "rezero:jimuna_volcano", "rezero:crimson_hills" -> {
                for (int i = 0; i < 5; i++) at(level, ParticleTypes.ASH, p, 16, 0, 12, 0, 0, 0);
                if (tick % 4 == 0) at(level, ParticleTypes.LAVA, p, 14, -2, 2, 0, 0, 0);
                if (tick % 2 == 0) at(level, ParticleTypes.WHITE_ASH, p, 12, 0, 10, 0.02, -0.02, 0);
            }
            case "rezero:blacksnake_blight" -> {
                for (int i = 0; i < 4; i++) at(level, ParticleTypes.SQUID_INK, p, 12, 0, 6, 0, 0.01, 0);
                if (tick % 5 == 0) at(level, ParticleTypes.SCULK_SOUL, p, 10, -1, 3, 0, 0.02, 0);
            }
            case "rezero:kararagi_blossom", "rezero:shamrock_valley" -> {
                for (int i = 0; i < 3; i++) at(level, ParticleTypes.CHERRY_LEAVES, p, 14, 3, 12, 0, 0, 0);
                if (night) fireflies(level, p, 4);
            }
            case "rezero:caged_insect_forest", "rezero:buddheim_jungle", "rezero:aihiya_swamp" -> {
                fireflies(level, p, night ? 6 : 1);
                if (tick % 2 == 0) at(level, ParticleTypes.SPORE_BLOSSOM_AIR, p, 14, 0, 10, 0, 0, 0);
            }
            case "rezero:lifaus_plains", "rezero:castour_fields", "rezero:elven_woods" -> {
                if (night) fireflies(level, p, 3);
                // Flügel's Tree: motes of light drifting down from the crown
                if (tick % 2 == 0) at(level, ParticleTypes.END_ROD, p, 20, 8, 24, 0, -0.01, 0);
                if (tick % 3 == 0) at(level, ParticleTypes.CHERRY_LEAVES, p, 16, 4, 14, 0, 0, 0);
            }
            case "rezero:great_waterfall" -> {
                // spray and mist rising from the edge of the world
                for (int i = 0; i < 10; i++) at(level, ParticleTypes.CLOUD, p, 22, -6, 10, r(-0.02, 0.02), r(0.02, 0.08), r(-0.02, 0.02));
                for (int i = 0; i < 6; i++) at(level, ParticleTypes.SPLASH, p, 10, -3, 3, 0, 0.1, 0);
                if (tick % 2 == 0) at(level, ParticleTypes.FALLING_WATER, p, 12, 4, 10, 0, 0, 0);
            }
            case "rezero:zarestia_bed", "rezero:empty_wasteland", "rezero:brownlands" -> {
                BlockParticleOption dust = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.COARSE_DIRT.defaultBlockState());
                for (int i = 0; i < 3; i++) at(level, dust, p, 16, 1, 8, 0.1, 0, 0);
            }
            case "rezero:town" -> {
                if (night && tick % 4 == 0) at(level, ParticleTypes.END_ROD, p, 14, 2, 8, 0, 0.005, 0);
            }
            default -> {
                if (night && !rain) fireflies(level, p, 2);
            }
        }
    }

    static void fireflies(ClientLevel level, Vec3 p, int n) {
        for (int i = 0; i < n; i++) at(level, ParticleTypes.FIREFLY, p, 12, 0, 4, 0, 0, 0);
    }

    /** a particle at a random spot round the player (within r across, dy0..dy1 up), in open air only */
    static void at(ClientLevel level, ParticleOptions o, Vec3 p, double r, double dy0, double dy1, double vx, double vy, double vz) {
        double x = p.x + r(-r, r), y = p.y + r(dy0, dy1), z = p.z + r(-r, r);
        if (!level.getBlockState(BlockPos.containing(x, y, z)).isAir()) return;
        level.addParticle(o, x, y, z, vx, vy, vz);
    }
}
