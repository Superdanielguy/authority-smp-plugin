package dev.authoritysmp.world;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which biome is where: the nation (Gusteko north, Kararagi west, Lugunica in the middle and east, Vollachia south),
 * the named areas of the map (each with its own biome), and the land itself (mountains, forests, deserts, snow,
 * rivers, lakes, coasts), with noise mixing a few kinds together so no area is one flat biome.
 */
final class Biomes extends BiomeProvider {
    final Terrain t;
    final ConcurrentHashMap<String, Biome> cache = new ConcurrentHashMap<>();

    static final String[] ALL = {
            "minecraft:ocean", "minecraft:deep_ocean", "minecraft:cold_ocean", "minecraft:deep_cold_ocean", "minecraft:frozen_ocean",
            "minecraft:deep_frozen_ocean", "minecraft:lukewarm_ocean", "minecraft:deep_lukewarm_ocean", "minecraft:warm_ocean",
            "minecraft:beach", "minecraft:snowy_beach", "minecraft:stony_shore", "minecraft:river", "minecraft:frozen_river",
            "minecraft:plains", "minecraft:sunflower_plains", "minecraft:meadow", "minecraft:flower_forest", "minecraft:forest",
            "minecraft:birch_forest", "minecraft:dark_forest", "minecraft:old_growth_birch_forest", "minecraft:taiga",
            "minecraft:snowy_taiga", "minecraft:old_growth_pine_taiga", "minecraft:old_growth_spruce_taiga", "minecraft:snowy_plains",
            "minecraft:ice_spikes", "minecraft:grove", "minecraft:snowy_slopes", "minecraft:frozen_peaks", "minecraft:jagged_peaks",
            "minecraft:stony_peaks", "minecraft:windswept_hills", "minecraft:windswept_forest", "minecraft:windswept_gravelly_hills",
            "minecraft:windswept_savanna", "minecraft:savanna", "minecraft:savanna_plateau", "minecraft:desert", "minecraft:badlands",
            "minecraft:wooded_badlands", "minecraft:eroded_badlands", "minecraft:jungle", "minecraft:sparse_jungle", "minecraft:bamboo_jungle",
            "minecraft:swamp", "minecraft:mangrove_swamp", "minecraft:cherry_grove",
            "rezero:elior_forest", "rezero:augria_dunes", "rezero:empty_wasteland", "rezero:crimson_hills", "rezero:jimuna_volcano",
            "rezero:zarestia_bed", "rezero:blacksnake_blight", "rezero:lifaus_plains", "rezero:castour_fields", "rezero:elven_woods",
            "rezero:magolya_plateau", "rezero:gairahal_tropics", "rezero:aihiya_swamp", "rezero:shamrock_valley", "rezero:buddheim_jungle",
            "rezero:crau_crown", "rezero:caged_insect_forest", "rezero:brownlands", "rezero:kararagi_blossom", "rezero:eder_snowfield",
            "rezero:gusteko_highlands", "rezero:virga_peaks", "rezero:great_waterfall", "rezero:town"};

    Biomes(Terrain t) { this.t = t; }

    Biome biome(String key) {
        return cache.computeIfAbsent(key, k -> {
            Biome b = null;
            try {
                b = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME).get(NamespacedKey.fromString(k));
            } catch (Throwable ignored) {}
            if (b == null) b = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME).get(NamespacedKey.minecraft("plains"));
            return b;
        });
    }

    /** getBiome is asked for every 4x4x4 cell at every height: remember each column's answer per thread */
    static final class Memo { final long[] keys = new long[1024]; final String[] vals = new String[1024]; { java.util.Arrays.fill(keys, Long.MIN_VALUE); } }
    final ThreadLocal<Memo> memo = ThreadLocal.withInitial(Memo::new);

    String keyAt(int x, int z) {
        int qx = x >> 2, qz = z >> 2;
        long k = ((long) qx << 32) ^ (qz & 0xffffffffL);
        Memo m = memo.get();
        int slot = (int) ((qx * 73856093L ^ qz * 19349663L) & 1023);
        if (m.keys[slot] == k) return m.vals[slot];
        String v = key(t.col((qx << 2) + 2, (qz << 2) + 2), (qx << 2) + 2, (qz << 2) + 2);
        m.keys[slot] = k;
        m.vals[slot] = v;
        return v;
    }

    @Override
    public Biome getBiome(WorldInfo info, int x, int y, int z) {
        return biome(keyAt(x, z));
    }

    @Override
    public List<Biome> getBiomes(WorldInfo info) {
        Set<Biome> s = new LinkedHashSet<>();
        for (String k : ALL) s.add(biome(k));
        return new ArrayList<>(s);
    }

    /** patch picker: the land is split into irregular cells of about `size` blocks (warped Voronoi), each one option */
    String pick(double x, double z, double size, int salt, String... opts) {
        double wx = x + t.n8.fbm(x / (size * 1.3), z / (size * 1.3), 2) * size * 0.45;
        double wz = z + t.n9.fbm(x / (size * 1.3) + 9, z / (size * 1.3), 2) * size * 0.45;
        double gx = wx / size, gz = wz / size;
        int cx = (int) Math.floor(gx), cz = (int) Math.floor(gz);
        double best = 1e9;
        long bestH = 0;
        for (int dz = -1; dz <= 1; dz++)
            for (int dx = -1; dx <= 1; dx++) {
                long hsh = hash(cx + dx, cz + dz, salt);
                double px = cx + dx + ((hsh & 0xffff) / 65535.0), pz = cz + dz + (((hsh >> 16) & 0xffff) / 65535.0);
                double d = (px - gx) * (px - gx) + (pz - gz) * (pz - gz);
                if (d < best) { best = d; bestH = hsh; }
            }
        return opts[(int) Math.floorMod(bestH >> 32, (long) opts.length)];
    }

    static long hash(int x, int z, int salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29; h *= 0x94D049BB133111EBL; h ^= h >>> 32;
        return h;
    }

    String key(Terrain.Col c, double x, double z) {
        if (c.town) return "rezero:town";
        int nat = c.nation; // 1 gusteko, 2 kararagi, 3 lugunica, 4 vollachia
        boolean cold = nat == 1 || c.snow + t.n3.fbm(x / 500, z / 500, 2) * 0.3 > 0.5;
        // inside a named area, a few patches keep the nation's usual biomes so it isn't one flat colour
        boolean mix = c.area > 0 && pick(x, z, 260, 40, "a", "a", "a", "a", "b").equals("b");
        if (c.sea) {
            if (c.voidCol || -c.coast > Terrain.EDGE - 110) return "rezero:great_waterfall";
            boolean deep = c.h < 40;
            if (cold) return deep ? "minecraft:deep_frozen_ocean" : "minecraft:frozen_ocean";
            if (nat == 4) return deep ? "minecraft:deep_lukewarm_ocean" : "minecraft:warm_ocean";
            if (c.coast > -300 && t.map.sample(t.map.snow, x, z) > 0.2) return deep ? "minecraft:deep_cold_ocean" : "minecraft:cold_ocean";
            return deep ? "minecraft:deep_ocean" : "minecraft:ocean";
        }
        if (c.river || c.lake) return cold ? "minecraft:frozen_river" : (c.area == t.aAihiya ? "rezero:aihiya_swamp" : "minecraft:river");
        if (c.coast < 26 && c.h < Terrain.SEA + 4) {
            if (c.mtn > 0.3) return "minecraft:stony_shore";
            if (cold) return "minecraft:snowy_beach";
            return c.area == t.aBuddheim || c.area == t.aAihiya ? "minecraft:mangrove_swamp" : "minecraft:beach";
        }
        double h = c.h;
        // the volcano and the great peaks first
        if (Math.hypot(x - t.jimuna[0], z - t.jimuna[1]) < 300 + t.n2.fbm(x / 120, z / 120, 2) * 70) return "rezero:jimuna_volcano";
        if (h > 205) return cold || h > 235 ? (c.area == t.aVirga ? "rezero:virga_peaks" : "minecraft:frozen_peaks") : "minecraft:jagged_peaks";
        if (h > 165 && c.mtn > 0.25) return cold ? "minecraft:snowy_slopes" : (nat == 2 ? "minecraft:windswept_savanna" : "minecraft:stony_peaks");
        if (c.mtn > 0.45 && h > 100) {
            if (cold) return "minecraft:grove";
            if (nat == 2) return c.dry > 0.3 ? "minecraft:windswept_savanna" : "minecraft:windswept_hills";
            if (nat == 4) return pick(x, z, 500, 1, "minecraft:windswept_forest", "minecraft:windswept_hills", "minecraft:windswept_gravelly_hills");
            return pick(x, z, 500, 2, "minecraft:windswept_hills", "minecraft:windswept_forest", "minecraft:meadow");
        }
        // named areas
        int a = c.area;
        if (a > 0 && !(mix && a != t.aElior && a != t.aVirga && a != t.aAugria && a != t.aBlight)) {
            if (a == t.aElior) return "rezero:elior_forest";
            if (a == t.aAugria && c.dry > 0.25) return "rezero:augria_dunes";
            if (a == t.aWaste) return c.dry > 0.3 ? "rezero:empty_wasteland" : "minecraft:savanna";
            if (a == t.aCrumbly) return c.dry > 0.3 ? "minecraft:desert" : "minecraft:savanna";
            if (a == t.aCrimson) return "rezero:crimson_hills";
            if (a == t.aZarestia) return "rezero:zarestia_bed";
            if (a == t.aEder) return pick(x, z, 360, 3, "rezero:eder_snowfield", "rezero:eder_snowfield", "minecraft:ice_spikes");
            if (a == t.aVirga) return "rezero:virga_peaks";
            if (a == t.aBlight) return "rezero:blacksnake_blight";
            if (a == t.aLifaus) return c.forest > 0.5 ? "minecraft:flower_forest" : "rezero:lifaus_plains";
            if (a == t.aCastour) return c.forest > 0.5 ? "minecraft:forest" : "rezero:castour_fields";
            if (a == t.aHyelara) return "rezero:elven_woods";
            if (a == t.aMagolya) return "rezero:magolya_plateau";
            if (a == t.aGairahal) return "rezero:gairahal_tropics";
            if (a == t.aAihiya) return "rezero:aihiya_swamp";
            if (a == t.aShamrock) return "rezero:shamrock_valley";
            if (a == t.aBuddheim) return pick(x, z, 380, 4, "rezero:buddheim_jungle", "rezero:buddheim_jungle", "minecraft:bamboo_jungle");
            if (a == t.aFaradar) return pick(x, z, 420, 5, "minecraft:savanna", "minecraft:savanna", "minecraft:savanna_plateau");
            if (a == t.aCrau) return "rezero:crau_crown";
            if (a == t.aCaged) return "rezero:caged_insect_forest";
            if (a == t.aBrown) return "rezero:brownlands";
            if (a == t.aKemaldy) return pick(x, z, 300, 6, "minecraft:dark_forest", "minecraft:birch_forest");
            if (a == t.aHighlands) return "rezero:gusteko_highlands";
            if (a == t.aBanan) return pick(x, z, 400, 7, "minecraft:sunflower_plains", "minecraft:plains");
            if (a == t.aHeartlands) return pick(x, z, 400, 8, "minecraft:meadow", "minecraft:plains", "minecraft:flower_forest");
        }
        // by nation
        switch (nat) {
            case 1 -> {
                if (c.snow > 0.55) return c.forest > 0.4 ? "minecraft:snowy_taiga" : pick(x, z, 700, 9, "minecraft:snowy_plains", "rezero:eder_snowfield", "minecraft:snowy_plains");
                if (c.forest > 0.4) return pick(x, z, 500, 10, "minecraft:old_growth_pine_taiga", "minecraft:taiga", "rezero:gusteko_highlands");
                return pick(x, z, 600, 11, "minecraft:taiga", "rezero:brownlands", "minecraft:snowy_plains");
            }
            case 2 -> {
                if (c.red > 0.35) return "minecraft:wooded_badlands";
                if (c.dry > 0.45) return "minecraft:desert";
                if (c.forest > 0.45) return pick(x, z, 380, 12, "rezero:kararagi_blossom", "minecraft:bamboo_jungle", "rezero:kararagi_blossom", "minecraft:forest");
                return pick(x, z, 650, 13, "minecraft:savanna", "minecraft:plains", "minecraft:sunflower_plains", "minecraft:savanna");
            }
            case 4 -> {
                if (c.forest > 0.45) return pick(x, z, 450, 14, "minecraft:jungle", "minecraft:sparse_jungle", "minecraft:dark_forest", "minecraft:jungle");
                if (c.dry > 0.4) return "minecraft:savanna";
                return pick(x, z, 650, 15, "minecraft:plains", "minecraft:savanna", "minecraft:sparse_jungle", "minecraft:plains");
            }
            default -> {
                if (c.snow > 0.5) return "minecraft:snowy_taiga";
                if (c.dry > 0.5) return "rezero:augria_dunes";
                if (c.forest > 0.45) return pick(x, z, 450, 16, "minecraft:forest", "minecraft:birch_forest", "minecraft:dark_forest", "minecraft:forest", "minecraft:old_growth_birch_forest");
                return pick(x, z, 650, 17, "minecraft:plains", "minecraft:meadow", "minecraft:plains", "minecraft:flower_forest", "minecraft:sunflower_plains");
            }
        }
    }
}
