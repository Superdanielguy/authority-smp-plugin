package dev.authoritysmp.gen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Unstable Generation's biome overrides (the mod's MixinMultiNoiseBiomeSource): the overworld's biome source is wrapped,
 * vanilla picks the biome, then the far zones swap in their own (plains Farlands, badlands, warped forest band, the
 * Chunklands' per-chunk biomes, cherry, the Great Sea's ocean and desert beach, the snowy bands...).
 *
 * The world saves the vanilla source underneath (codec), and the plugin wraps it again on every start.
 */
public final class UgBiomes extends BiomeSource {
    final MultiNoiseBiomeSource vanilla;
    private final Map<String, Holder<Biome>> byName = new HashMap<>();
    private final List<Holder<Biome>> chunklands = new ArrayList<>();
    private Long seed;

    static final String[] CHUNKLANDS = {"plains", "forest", "birch_forest", "dark_forest", "taiga", "snowy_taiga", "snowy_plains", "savanna",
            "desert", "badlands", "jungle", "swamp", "cherry_grove", "meadow", "windswept_hills", "grove", "flower_forest", "mushroom_fields",
            "old_growth_pine_taiga", "wooded_badlands"};

    /** the nether's source (the mod's isNether): the Underworld below y -50 */
    final boolean nether;
    private Holder<Biome> underworld;
    private boolean underworldLooked;

    public UgBiomes(MultiNoiseBiomeSource vanilla) {
        this.vanilla = vanilla;
        this.nether = vanilla.possibleBiomes().stream().anyMatch(h -> h.is(net.minecraft.world.level.biome.Biomes.NETHER_WASTES));
    }

    private Holder<Biome> underworld() {
        if (!underworldLooked) {
            underworldLooked = true;
            Registry<Biome> reg = MinecraftServer.getServer().registryAccess().lookupOrThrow(Registries.BIOME);
            underworld = reg.get(Identifier.fromNamespaceAndPath("unstablegeneration", "underworld")).map(r -> (Holder<Biome>) r).orElse(null);
        }
        return underworld;
    }

    /** saved as the vanilla multi-noise source with this type on it; registered under unstablegeneration:wrapped_biomes */
    public static final MapCodec<UgBiomes> CODEC = MultiNoiseBiomeSource.CODEC.xmap(UgBiomes::new, u -> (MultiNoiseBiomeSource) u.vanilla);

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return vanilla.possibleBiomes().stream();
    }

    private Holder<Biome> b(String path) {
        Holder<Biome> h = byName.get(path);
        if (h == null && !byName.containsKey(path)) {
            Registry<Biome> reg = MinecraftServer.getServer().registryAccess().lookupOrThrow(Registries.BIOME);
            h = reg.get(Identifier.fromNamespaceAndPath("minecraft", path)).map(r -> (Holder<Biome>) r).orElse(null);
            byName.put(path, h);
        }
        return h;
    }

    private List<Holder<Biome>> chunklands() {
        if (chunklands.isEmpty()) for (String n : CHUNKLANDS) { Holder<Biome> h = b(n); if (h != null) chunklands.add(h); }
        return chunklands;
    }

    private long seed() {
        if (seed == null) {
            try {
                var level = MinecraftServer.getServer().overworld();
                if (level == null) return 0L;
                seed = level.getSeed();
            } catch (Throwable t) { return 0L; }
        }
        return seed;
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Holder<Biome> v = vanilla.getNoiseBiome(x, y, z, sampler);
        Holder<Biome> o = override(x, y, z);
        return o != null ? o : v;
    }

    private static long mix(long h) {
        h ^= h >>> 17;
        h *= -4658895280553007687L;
        h ^= h >>> 31;
        h *= -7723592293110705685L;
        h ^= h >>> 33;
        return h;
    }

    private Holder<Biome> override(int x, int y, int z) {
        int realX = x << 2, realZ = z << 2;
        if (nether && (y << 2) <= -50) return underworld();
        if (realZ <= -17550000) return b("snowy_plains");
        if (realZ >= 12550000 && realZ < 12600000) return b("plains");
        if (realZ >= 12600000 && realZ < 12620000) return b("badlands");
        if (realZ >= 12620000 && realZ < 12670000) return b("warped_forest");
        if (realX >= 12650000 && realX < 12802100) {
            if (realX >= 12801940) return b("deep_lukewarm_ocean");
            List<Holder<Biome>> pool = chunklands();
            if (pool.isEmpty()) return null;
            int cx = realX >= 12800000 ? 799999 : Math.floorDiv(realX, 16);
            int cz = Math.floorDiv(realZ, 16);
            long h = mix(cx * 2654435761L ^ cz * 2246822519L);
            return pool.get((int) (Math.abs(h) % pool.size()));
        }
        if (realX >= 12600000 && realX < 12650000) return b("cherry_grove");
        if (realX >= 12575000 && realX < 12580000) return b("snowy_plains");
        if (realX >= 12580000 && realX < 12600000) {
            boolean inValley = Math.abs(realZ) < 64;
            if (!inValley && (y << 2) >= 250) {
                long hz = mix(Math.floorDiv(realZ, 16) * 2654435761L);
                return switch ((int) (Math.abs(hz) % 5L)) {
                    case 0 -> b("birch_forest");
                    case 1 -> b("cherry_grove");
                    case 2 -> b("dark_forest");
                    case 3 -> b("plains");
                    default -> b("snowy_plains");
                };
            }
            return b("plains");
        }
        if (realX >= 12570000 && realX < 12573000) {
            long h = Math.floorDiv(realX, 48) * 3121L ^ Math.floorDiv(realZ, 48) * 1111L ^ seed();
            Holder<Biome> p = b(switch ((int) (Math.abs(h) % 8L)) {
                case 0 -> "birch_forest";
                case 1 -> "forest";
                case 2 -> "taiga";
                case 3 -> "cherry_grove";
                case 4 -> "dark_forest";
                case 5 -> "meadow";
                case 6 -> "grove";
                default -> "plains";
            });
            return p != null ? p : b("plains");
        }
        if (realX >= 12550821 && realX < 12600000) return b("plains");
        if (realX < 12802100 && realZ < 17550821) {
            if (realX >= -605000 && realX <= -595000) return b("snowy_plains");
            if (realZ >= -200000 && realZ <= -100000) return b("snowy_plains");
            boolean inOcean = realX < -250821.0 && realX > -1000000.0 && realZ > -350000.0 && realZ < 350000.0;
            if (inOcean) return b("deep_lukewarm_ocean");
            boolean inZ = realZ >= -350821.0 && realZ <= 350821.0;
            boolean inX = realX >= -1000821.0 && realX <= -250000.0;
            boolean xBeach = inX && inZ && (realX >= -250821.0 || realX <= -1000000.0);
            boolean zBeach = inX && inZ && (realZ <= -350000.0 || realZ >= 350000.0);
            if (xBeach || zBeach) return b("desert");
            return null;
        }
        return b("plains");
    }
}
