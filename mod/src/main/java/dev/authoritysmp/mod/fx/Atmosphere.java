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
 * The Six-Faced World's air, drawn round the player by the mod: sand blowing over the Begaritt dunes, dust in the Strife
 * Zone, snow in the Northern Territories and the Holy Land of the Sword, ash round the Red Dragon peaks and the Dragon
 * God's Hole, grey motes over the Demon Continent, petals in Milis, fireflies in the Great Forest and the grasslands at
 * night, steam off the hot springs. Only out in the open (never indoors), and only once you've been in its biomes.
 */
public final class Atmosphere {
    static final Random R = new Random();
    static int tick;
    static String biome = "";


    private Atmosphere() {}

    static double r(double a, double b) { return a + R.nextDouble() * (b - a); }

    static ClientLevel seen;
    static boolean RZ;

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused()) return;
        if (level != seen) { seen = level; RZ = false; }
        tick++;
        Vec3 p = mc.player.position();
        if (tick % 10 == 0) {
            try { biome = level.getBiome(BlockPos.containing(p)).getRegisteredName(); } catch (RuntimeException e) { biome = ""; }
            if (biome.startsWith("mushoku:")) RZ = true;
        }
        if (!RZ) return;
        // underground (no sky anywhere near): no weather particles at all
        if (!level.canSeeSky(BlockPos.containing(p).above(1)) && !level.canSeeSky(BlockPos.containing(p).above(12))) return;
        boolean night = level.getMaxLocalRawBrightness(BlockPos.containing(p).above(2)) < 7;
        boolean rain = level.isRaining();
        String b = biome.substring(biome.indexOf(':') + 1);
        if (b.equals("begaritt_dunes") || b.equals("sand_sea")) {
            // fine sand blowing across the dunes; every so often a Sand Time gust
            boolean gust = (level.getGameTime() / 400) % 6 == 0;
            BlockParticleOption sand = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
            for (int i = 0; i < (gust ? 26 : 5); i++) at(level, sand, p, 18, 1, 10, gust ? 0.8 : 0.15, 0, 0.05);
            if (gust && tick % 2 == 0) for (int i = 0; i < 4; i++) at(level, ParticleTypes.WHITE_ASH, p, 10, 0, 6, 0.6, 0, 0);
        } else if (b.equals("desert") || b.equals("gravel_desert") || b.equals("strife_barrens") || b.equals("fittoa_scar") || b.equals("arid_highlands")) {
            BlockParticleOption dust = new BlockParticleOption(ParticleTypes.FALLING_DUST, (b.equals("desert") ? Blocks.SAND : Blocks.COARSE_DIRT).defaultBlockState());
            for (int i = 0; i < 3; i++) at(level, dust, p, 16, 1, 8, 0.12, 0, 0);
        } else if (b.equals("salt_flats")) {
            if (tick % 2 == 0) at(level, ParticleTypes.END_ROD, p, 14, 0, 2, 0, 0.003, 0);
        } else if (b.equals("northern_tundra") || b.equals("sword_sanctum") || b.contains("snowy") || b.equals("siberian_taiga") || b.equals("alpine_grove")
                || b.equals("grove") || b.equals("ice_spikes") || b.contains("frozen") || b.equals("jagged_peaks")) {
            for (int i = 0; i < 5; i++) at(level, ParticleTypes.SNOWFLAKE, p, 16, 2, 14, r(-0.02, 0.02), -0.04, r(-0.02, 0.02));
            if (b.equals("sword_sanctum") && tick % 3 == 0) at(level, ParticleTypes.END_ROD, p, 10, 0, 6, 0, -0.005, 0);
        } else if (b.equals("red_dragon_peaks") || b.equals("dragons_abyss") || b.equals("ashen_savanna")) {
            for (int i = 0; i < (b.equals("ashen_savanna") ? 2 : 5); i++) at(level, ParticleTypes.ASH, p, 16, 0, 12, 0, 0, 0);
            if (b.equals("red_dragon_peaks") && tick % 4 == 0) at(level, ParticleTypes.LAVA, p, 14, -2, 2, 0, 0, 0);
            if (tick % 2 == 0) at(level, ParticleTypes.WHITE_ASH, p, 12, 0, 10, 0.02, -0.02, 0);
        } else if (b.equals("demon_wastes") || b.equals("demon_highlands") || b.equals("pale_garden")) {
            for (int i = 0; i < 3; i++) at(level, ParticleTypes.WHITE_ASH, p, 12, 0, 6, 0, -0.01, 0);
            if (b.equals("demon_highlands") && tick % 5 == 0) at(level, ParticleTypes.SCULK_SOUL, p, 10, -1, 3, 0, 0.02, 0);
        } else if (b.equals("holy_milis_fields") || b.equals("sakura_valley") || b.equals("cherry_grove")) {
            for (int i = 0; i < 3; i++) at(level, ParticleTypes.CHERRY_LEAVES, p, 14, 3, 12, 0, 0, 0);
            if (night) fireflies(level, p, 3);
        } else if (b.equals("autumn_woods")) {
            BlockParticleOption leaf = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.ACACIA_PLANKS.defaultBlockState());
            for (int i = 0; i < 3; i++) at(level, leaf, p, 14, 3, 12, 0.02, 0, 0);
            if (night) fireflies(level, p, 2);
        } else if (b.equals("lavender_fields")) {
            BlockParticleOption petal = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.PURPUR_BLOCK.defaultBlockState());
            if (tick % 2 == 0) at(level, petal, p, 14, 2, 8, 0.03, 0, 0);
            if (night) fireflies(level, p, 4);
        } else if (b.equals("hot_springs")) {
            // steam rising off the warm pools
            for (int i = 0; i < 6; i++) {
                double x = p.x + r(-14, 14), z = p.z + r(-14, 14);
                BlockPos top = BlockPos.containing(x, p.y + r(-4, 3), z);
                if (level.getBlockState(top).is(Blocks.WATER) && level.getBlockState(top.above()).isAir() && level.canSeeSky(top.above()))
                    level.addParticle(ParticleTypes.CLOUD, x, top.getY() + 1.1, z, 0, r(0.02, 0.06), 0);
            }
        } else if (b.equals("moonlight_grove") || b.equals("heaven_highlands")) {
            if (tick % 2 == 0) at(level, ParticleTypes.END_ROD, p, 14, 0, 8, 0, 0.004, 0);
            fireflies(level, p, night ? 5 : 1);
        } else if (b.equals("great_forest") || b.equals("beastfolk_woods") || b.equals("begaritt_oasis") || b.equals("fen") || b.equals("lush_valley")
                || b.contains("jungle") || b.contains("swamp") || b.equals("orge_isles")) {
            fireflies(level, p, night ? 6 : 1);
            if (tick % 2 == 0) at(level, ParticleTypes.SPORE_BLOSSOM_AIR, p, 14, 0, 10, 0, 0, 0);
        } else if (b.equals("asuran_countryside")) {
            if (night) fireflies(level, p, 3);
            // pollen drifting over the fields
            if (tick % 3 == 0) at(level, ParticleTypes.SPORE_BLOSSOM_AIR, p, 16, 0, 8, 0, 0, 0);
        } else if (b.equals("great_forest") && rain) {
            for (int i = 0; i < 4; i++) at(level, ParticleTypes.FALLING_WATER, p, 12, 6, 14, 0, 0, 0);
        } else if (b.equals("mushroom_fields")) {
            if (tick % 2 == 0) at(level, ParticleTypes.MYCELIUM, p, 12, 0, 3, 0, 0, 0);
        } else if (!rain && night && (b.contains("plains") || b.contains("meadow") || b.contains("forest") || b.contains("woods") || b.contains("taiga") || b.contains("river"))) {
            fireflies(level, p, 2);
        }
    }

    static void fireflies(ClientLevel level, Vec3 p, int n) {
        for (int i = 0; i < n; i++) at(level, ParticleTypes.FIREFLY, p, 12, 0, 4, 0, 0, 0);
    }

    /** a particle at a random spot round the player (within r across, dy0..dy1 up), in open air only */
    static void at(ClientLevel level, ParticleOptions o, Vec3 p, double r, double dy0, double dy1, double vx, double vy, double vz) {
        double x = p.x + r(-r, r), y = p.y + r(dy0, dy1), z = p.z + r(-r, r);
        BlockPos at = BlockPos.containing(x, y, z);
        // only out in the open, like rain and snow: nothing drifts inside houses, caves or under roofs
        if (!level.getBlockState(at).isAir() || !level.canSeeSky(at)) return;
        level.addParticle(o, x, y, z, vx, vy, vz);
    }
}
