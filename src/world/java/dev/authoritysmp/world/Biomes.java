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
            "rezero:gusteko_highlands", "rezero:virga_peaks", "rezero:great_waterfall",
            "rezero:moonlight_grove", "rezero:autumn_woods", "rezero:lavender_fields", "rezero:highland_meadow", "rezero:rocky_shrubland",
            "rezero:alpine_grove", "rezero:siberian_taiga", "rezero:birch_taiga", "rezero:white_cliffs", "rezero:tropical_shore", "rezero:salt_flats",
            "rezero:arid_highlands", "rezero:gravel_desert", "rezero:ashen_savanna", "rezero:hot_springs", "rezero:lush_valley", "rezero:fen",
            "rezero:sakura_valley", "rezero:sand_sea", "rezero:stony_spires",
            "minecraft:mushroom_fields", "minecraft:pale_garden", "minecraft:windswept_savanna",
            "minecraft:lush_caves", "minecraft:dripstone_caves", "minecraft:deep_dark", "minecraft:sulfur_caves"};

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
    static final class Memo { final long[] keys = new long[1024]; final String[] vals = new String[1024]; final int[] tops = new int[1024]; { java.util.Arrays.fill(keys, Long.MIN_VALUE); } }
    final ThreadLocal<Memo> memo = ThreadLocal.withInitial(Memo::new);

    String keyAt(int x, int z) { return slot(x, z).vals[last.get()[0]]; }

    final ThreadLocal<int[]> last = ThreadLocal.withInitial(() -> new int[1]);

    Memo slot(int x, int z) {
        int qx = x >> 2, qz = z >> 2;
        long k = ((long) qx << 32) ^ (qz & 0xffffffffL);
        Memo m = memo.get();
        int slot = (int) ((qx * 73856093L ^ qz * 19349663L) & 1023);
        last.get()[0] = slot;
        if (m.keys[slot] == k) return m;
        Terrain.Col c = t.col((qx << 2) + 2, (qz << 2) + 2);
        m.vals[slot] = key(c, (qx << 2) + 2, (qz << 2) + 2);
        m.tops[slot] = c.voidCol ? -999 : (int) Math.floor(c.h);
        m.keys[slot] = k;
        return m;
    }

    @Override
    public Biome getBiome(WorldInfo info, int x, int y, int z) {
        Memo m = slot(x, z);
        int s = last.get()[0];
        String surface = m.vals[s];
        int top = m.tops[s];
        if (top > -999 && y < top - 14 && y < 50) {
            String cave = cave(x, y, z, surface);
            if (cave != null) return biome(cave);
        }
        return biome(surface);
    }

    /** underground biomes, like vanilla's: lush caves under green land, dripstone caves under dry land and mountains,
     *  sulfur caves under the volcanic west, and the deep dark far down in some regions (ancient cities come with it) */
    String cave(int x, int y, int z, String surface) {
        double big = t.n4.at(x / 700.0, z / 700.0), mid = t.n5.at(x / 260.0 + 3, z / 260.0 - 7), v = t.n6.at(x / 180.0, y / 40.0 + z / 180.0);
        if (y < -12 && big > 0.42) return "minecraft:deep_dark";
        if (Math.hypot(x - t.jimuna[0], z - t.jimuna[1]) < 900 && mid > 0.05) return "minecraft:sulfur_caves";
        boolean green = surface.contains("jungle") || surface.contains("forest") || surface.contains("lush") || surface.contains("swamp")
                || surface.contains("grove") || surface.contains("woods") || surface.contains("tropics") || surface.contains("valley") || surface.contains("fen");
        boolean dry = surface.contains("desert") || surface.contains("dunes") || surface.contains("badlands") || surface.contains("peaks")
                || surface.contains("savanna") || surface.contains("wasteland") || surface.contains("sand") || surface.contains("highlands") || surface.contains("hills");
        if (green && mid + v * 0.3 > 0.25) return "minecraft:lush_caves";
        if (dry && mid + v * 0.3 > 0.2) return "minecraft:dripstone_caves";
        if (mid > 0.6) return "minecraft:lush_caves";
        if (mid < -0.6) return "minecraft:dripstone_caves";
        return null;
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
            if (c.area == t.aBuddheim || c.area == t.aAihiya) return "minecraft:mangrove_swamp";
            if (nat == 4 || c.area == t.aGairahal) return "rezero:tropical_shore";
            return pick(x, z, 420, 30, "minecraft:beach", "minecraft:beach", "rezero:white_cliffs");
        }
        double h = c.h;
        // the volcano and the great peaks first
        if (Math.hypot(x - t.jimuna[0], z - t.jimuna[1]) < 300 + t.n2.fbm(x / 120, z / 120, 2) * 70) return "rezero:jimuna_volcano";
        if (h > 205) return cold || h > 235 ? (c.area == t.aVirga ? "rezero:virga_peaks" : "minecraft:frozen_peaks") : "minecraft:jagged_peaks";
        if (h > 165 && c.mtn > 0.25) return cold ? "minecraft:snowy_slopes" : (nat == 2 ? "minecraft:windswept_savanna" : pick(x, z, 380, 31, "minecraft:stony_peaks", "rezero:stony_spires"));
        if (c.mtn > 0.45 && h > 100) {
            if (cold) return pick(x, z, 420, 32, "minecraft:grove", "rezero:alpine_grove");
            if (nat == 2) return c.dry > 0.3 ? pick(x, z, 400, 33, "minecraft:windswept_savanna", "rezero:arid_highlands") : pick(x, z, 400, 34, "minecraft:windswept_hills", "rezero:rocky_shrubland");
            if (nat == 4) return pick(x, z, 500, 1, "minecraft:windswept_forest", "minecraft:windswept_hills", "minecraft:windswept_gravelly_hills", "rezero:stony_spires");
            return pick(x, z, 500, 2, "minecraft:windswept_hills", "minecraft:windswept_forest", "minecraft:meadow", "rezero:highland_meadow", "rezero:hot_springs");
        }
        // foothills: highland meadows and shrubland rather than flat grass
        if (c.mtn > 0.22 && h > 88 && !cold && c.dry < 0.4 && c.area <= 0)
            return pick(x, z, 360, 35, "rezero:highland_meadow", "rezero:rocky_shrubland", "rezero:highland_meadow", nat == 1 ? "rezero:birch_taiga" : "minecraft:meadow");
        // named areas
        int a = c.area;
        if (a > 0 && !(mix && a != t.aElior && a != t.aVirga && a != t.aAugria && a != t.aBlight)) {
            if (a == t.aElior) return "rezero:elior_forest";
            if (a == t.aAugria && c.dry > 0.25) return c.dry > 0.65 ? "rezero:sand_sea" : "rezero:augria_dunes";
            if (a == t.aWaste) return c.dry > 0.3 ? pick(x, z, 380, 36, "rezero:empty_wasteland", "rezero:empty_wasteland", "rezero:gravel_desert") : "rezero:ashen_savanna";
            if (a == t.aCrumbly) return c.dry > 0.3 ? pick(x, z, 380, 37, "minecraft:desert", "rezero:salt_flats", "minecraft:desert") : "minecraft:savanna";
            if (a == t.aCrimson) return "rezero:crimson_hills";
            if (a == t.aZarestia) return "rezero:zarestia_bed";
            if (a == t.aEder) return pick(x, z, 360, 3, "rezero:eder_snowfield", "rezero:eder_snowfield", "minecraft:ice_spikes");
            if (a == t.aVirga) return "rezero:virga_peaks";
            if (a == t.aBlight) return pick(x, z, 300, 38, "rezero:blacksnake_blight", "rezero:blacksnake_blight", "minecraft:pale_garden");
            if (a == t.aLifaus) return c.forest > 0.5 ? "minecraft:flower_forest" : "rezero:lifaus_plains";
            if (a == t.aCastour) return c.forest > 0.5 ? "minecraft:forest" : "rezero:castour_fields";
            if (a == t.aHyelara) return "rezero:elven_woods";
            if (a == t.aMagolya) return "rezero:magolya_plateau";
            if (a == t.aGairahal) return "rezero:gairahal_tropics";
            if (a == t.aAihiya) return pick(x, z, 340, 39, "rezero:aihiya_swamp", "rezero:aihiya_swamp", "rezero:fen");
            if (a == t.aShamrock) return "rezero:shamrock_valley";
            if (a == t.aBuddheim) return pick(x, z, 380, 4, "rezero:buddheim_jungle", "rezero:buddheim_jungle", "minecraft:bamboo_jungle");
            if (a == t.aFaradar) return pick(x, z, 420, 5, "minecraft:savanna", "minecraft:savanna", "minecraft:savanna_plateau");
            if (a == t.aCrau) return "rezero:crau_crown";
            if (a == t.aCaged) return "rezero:caged_insect_forest";
            if (a == t.aBrown) return "rezero:brownlands";
            if (a == t.aKemaldy) return pick(x, z, 300, 6, "minecraft:dark_forest", "minecraft:birch_forest", "rezero:moonlight_grove", "minecraft:pale_garden");
            if (a == t.aIslands) return pick(x, z, 260, 40, "minecraft:mushroom_fields", "minecraft:mushroom_fields", "rezero:tropical_shore");
            if (a == t.aHighlands) return "rezero:gusteko_highlands";
            if (a == t.aBanan) return pick(x, z, 400, 7, "minecraft:sunflower_plains", "minecraft:plains");
            if (a == t.aHeartlands) return pick(x, z, 400, 8, "minecraft:meadow", "minecraft:plains", "minecraft:flower_forest", "rezero:lavender_fields");
        }
        // by nation
        switch (nat) {
            case 1 -> {
                if (c.snow > 0.55) return c.forest > 0.4 ? pick(x, z, 480, 9, "minecraft:snowy_taiga", "rezero:siberian_taiga") : pick(x, z, 600, 41, "minecraft:snowy_plains", "rezero:eder_snowfield", "minecraft:snowy_plains", "minecraft:ice_spikes");
                if (c.forest > 0.4) return pick(x, z, 460, 10, "minecraft:old_growth_pine_taiga", "minecraft:taiga", "rezero:gusteko_highlands", "rezero:birch_taiga", "rezero:autumn_woods", "minecraft:old_growth_spruce_taiga");
                return pick(x, z, 520, 11, "minecraft:taiga", "rezero:brownlands", "minecraft:snowy_plains", "rezero:hot_springs", "rezero:birch_taiga");
            }
            case 2 -> {
                if (c.red > 0.35) return pick(x, z, 380, 42, "minecraft:wooded_badlands", "minecraft:badlands", "minecraft:eroded_badlands", "minecraft:wooded_badlands");
                if (c.dry > 0.45) return pick(x, z, 420, 43, "minecraft:desert", "rezero:gravel_desert", "rezero:salt_flats", "minecraft:desert");
                if (c.forest > 0.45) return pick(x, z, 380, 12, "rezero:kararagi_blossom", "minecraft:bamboo_jungle", "rezero:sakura_valley", "minecraft:forest", "minecraft:cherry_grove");
                return pick(x, z, 560, 13, "minecraft:savanna", "minecraft:plains", "minecraft:sunflower_plains", "rezero:arid_highlands", "rezero:rocky_shrubland", "minecraft:savanna");
            }
            case 4 -> {
                if (c.forest > 0.45) return pick(x, z, 420, 14, "minecraft:jungle", "minecraft:sparse_jungle", "minecraft:dark_forest", "rezero:lush_valley", "minecraft:jungle");
                if (c.dry > 0.4) return pick(x, z, 420, 44, "minecraft:savanna", "rezero:ashen_savanna", "minecraft:savanna_plateau");
                return pick(x, z, 560, 15, "minecraft:plains", "minecraft:savanna", "minecraft:sparse_jungle", "rezero:lush_valley", "rezero:fen", "minecraft:swamp", "minecraft:plains");
            }
            default -> {
                if (c.snow > 0.5) return pick(x, z, 460, 45, "minecraft:snowy_taiga", "rezero:siberian_taiga");
                if (c.dry > 0.5) return "rezero:augria_dunes";
                if (c.forest > 0.45) return pick(x, z, 420, 16, "minecraft:forest", "minecraft:birch_forest", "minecraft:dark_forest", "minecraft:forest",
                        "minecraft:old_growth_birch_forest", "rezero:autumn_woods", "rezero:moonlight_grove");
                return pick(x, z, 560, 17, "minecraft:plains", "minecraft:meadow", "minecraft:plains", "minecraft:flower_forest", "minecraft:sunflower_plains",
                        "rezero:lavender_fields", "rezero:highland_meadow");
            }
        }
    }
}
