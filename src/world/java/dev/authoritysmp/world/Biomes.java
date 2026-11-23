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
 * Which biome is where in the Six-Faced World: the continent (Central, Begaritt, Demon, Milis, Heaven, the isles), its
 * named regions (the snowy north, Asura, Fittoa, the Strife Zone, the dragon ranges, the Great Forest...), and the
 * land itself (mountains, forests, deserts, snow, rivers, lakes, coasts), with noise mixing kinds within a region.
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
            "minecraft:swamp", "minecraft:mangrove_swamp", "minecraft:cherry_grove", "minecraft:mushroom_fields", "minecraft:pale_garden",
            "minecraft:lush_caves", "minecraft:dripstone_caves", "minecraft:deep_dark", "minecraft:sulfur_caves",
            "mushoku:moonlight_grove", "mushoku:autumn_woods", "mushoku:lavender_fields", "mushoku:highland_meadow", "mushoku:rocky_shrubland",
            "mushoku:alpine_grove", "mushoku:siberian_taiga", "mushoku:birch_taiga", "mushoku:white_cliffs", "mushoku:tropical_shore", "mushoku:salt_flats",
            "mushoku:arid_highlands", "mushoku:gravel_desert", "mushoku:ashen_savanna", "mushoku:hot_springs", "mushoku:lush_valley", "mushoku:fen",
            "mushoku:sakura_valley", "mushoku:sand_sea", "mushoku:stony_spires",
            "mushoku:asuran_countryside", "mushoku:fittoa_scar", "mushoku:strife_barrens", "mushoku:northern_tundra", "mushoku:sword_sanctum",
            "mushoku:red_dragon_peaks", "mushoku:dragons_abyss", "mushoku:begaritt_dunes", "mushoku:begaritt_oasis", "mushoku:demon_wastes",
            "mushoku:demon_highlands", "mushoku:heaven_highlands", "mushoku:great_forest", "mushoku:beastfolk_woods", "mushoku:holy_milis_fields",
            "mushoku:orge_isles"};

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
        if ((surface.contains("demon") || surface.contains("abyss") || surface.contains("red_dragon")) && mid > 0.05) return "minecraft:sulfur_caves";
        boolean green = surface.contains("jungle") || surface.contains("forest") || surface.contains("lush") || surface.contains("swamp")
                || surface.contains("grove") || surface.contains("woods") || surface.contains("isles") || surface.contains("valley") || surface.contains("fen");
        boolean dry = surface.contains("desert") || surface.contains("dunes") || surface.contains("badlands") || surface.contains("peaks")
                || surface.contains("savanna") || surface.contains("wastes") || surface.contains("sand") || surface.contains("highlands") || surface.contains("hills");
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
        int nat = c.nation; // 1 central continent, 2 Begaritt, 3 Demon Continent, 4 Milis, 5 Heaven Continent, 6 islands
        int a = c.area;
        boolean cold = a == t.aNorth || a == t.aSword || c.snow + t.n3.fbm(x / 500, z / 500, 2) * 0.25 > 0.5;
        double h = c.h;
        if (c.pit || Math.hypot(x - t.hole[0], z - t.hole[1]) < 150) return "mushoku:dragons_abyss";
        if (c.sea) {
            boolean deep = c.h < 40;
            if (cold || c.snow > 0.2 && c.coast > -200) return deep ? "minecraft:deep_frozen_ocean" : "minecraft:frozen_ocean";
            if (nat == 2 || a == t.aMilisIsles || a == t.aOrge) return deep ? "minecraft:deep_lukewarm_ocean" : "minecraft:warm_ocean";
            if (c.coast > -250 && (a == t.aDemon || a == t.aDemonHigh)) return deep ? "minecraft:deep_cold_ocean" : "minecraft:cold_ocean";
            return deep ? "minecraft:deep_ocean" : "minecraft:ocean";
        }
        if (c.river || c.lake) {
            if (cold) return "minecraft:frozen_river";
            if (a == t.aGreatForest && c.river) return "minecraft:mangrove_swamp";
            return "minecraft:river";
        }
        if (c.coast < 26 && c.h < Terrain.SEA + 4 && nat != 5) {
            if (c.mtn > 0.3) return "minecraft:stony_shore";
            if (cold) return "minecraft:snowy_beach";
            if (nat == 6 || nat == 2 || a == t.aDragonKing) return "mushoku:tropical_shore";
            if (nat == 3) return "minecraft:stony_shore";
            return pick(x, z, 420, 30, "minecraft:beach", "minecraft:beach", "mushoku:white_cliffs");
        }
        // the Heaven Continent, high on its cliffs
        if (nat == 5 || a == t.aHeaven) return h > 168 ? pick(x, z, 300, 31, "mushoku:heaven_highlands", "mushoku:heaven_highlands", "mushoku:alpine_grove", "minecraft:snowy_slopes")
                : "mushoku:white_cliffs";
        // high peaks everywhere
        if (h > 205) return cold || h > 235 ? "minecraft:frozen_peaks" : (a == t.aRedDragon ? "mushoku:red_dragon_peaks" : "minecraft:jagged_peaks");
        if (h > 165 && c.mtn > 0.25) {
            if (cold) return "minecraft:snowy_slopes";
            if (a == t.aRedDragon) return "mushoku:red_dragon_peaks";
            if (nat == 3) return "mushoku:demon_highlands";
            return pick(x, z, 380, 32, "minecraft:stony_peaks", "mushoku:stony_spires");
        }
        if (c.mtn > 0.45 && h > 100) {
            if (cold) return pick(x, z, 420, 33, "minecraft:grove", "mushoku:alpine_grove");
            if (a == t.aRedDragon) return pick(x, z, 360, 34, "mushoku:red_dragon_peaks", "minecraft:windswept_hills", "mushoku:stony_spires");
            if (nat == 2) return pick(x, z, 400, 35, "mushoku:arid_highlands", "minecraft:windswept_savanna", "mushoku:begaritt_oasis");
            if (nat == 3) return pick(x, z, 400, 36, "mushoku:demon_highlands", "minecraft:eroded_badlands", "mushoku:ashen_savanna");
            if (nat == 4) return pick(x, z, 380, 37, "minecraft:windswept_forest", "mushoku:stony_spires", "minecraft:windswept_hills");
            return pick(x, z, 500, 38, "minecraft:windswept_hills", "minecraft:windswept_forest", "mushoku:highland_meadow", "mushoku:rocky_shrubland", "mushoku:hot_springs");
        }
        if (c.mtn > 0.22 && h > 88 && !cold && nat == 1)
            return pick(x, z, 360, 39, "mushoku:highland_meadow", "mushoku:rocky_shrubland", "minecraft:meadow", "mushoku:birch_taiga");
        // the named regions
        if (a == t.aSword) return pick(x, z, 300, 40, "mushoku:sword_sanctum", "mushoku:sword_sanctum", "minecraft:snowy_taiga");
        if (a == t.aNorth) {
            if (c.forest > 0.4 || c.mtn > 0.3) return pick(x, z, 420, 41, "minecraft:snowy_taiga", "mushoku:siberian_taiga", "minecraft:grove");
            return pick(x, z, 520, 42, "mushoku:northern_tundra", "minecraft:snowy_plains", "mushoku:siberian_taiga", "minecraft:snowy_taiga", "minecraft:ice_spikes", "mushoku:northern_tundra");
        }
        if (a == t.aFittoa) return Math.hypot(x - t.fittoa[0], z - t.fittoa[1]) < 200 ? "mushoku:fittoa_scar" : pick(x, z, 200, 43, "mushoku:fittoa_scar", "minecraft:plains");
        if (a == t.aStrife) return pick(x, z, 340, 44, "mushoku:strife_barrens", "mushoku:strife_barrens", "mushoku:ashen_savanna", "minecraft:savanna", "mushoku:rocky_shrubland");
        if (a == t.aRedDragon) return pick(x, z, 360, 45, "minecraft:windswept_forest", "mushoku:rocky_shrubland", "minecraft:taiga", "mushoku:autumn_woods");
        if (a == t.aDense) return pick(x, z, 320, 46, "minecraft:dark_forest", "minecraft:old_growth_birch_forest", "mushoku:moonlight_grove", "minecraft:dark_forest", "minecraft:old_growth_spruce_taiga");
        if (a == t.aDragonKingRange) return pick(x, z, 360, 47, "minecraft:windswept_forest", "mushoku:lush_valley", "minecraft:jungle", "mushoku:stony_spires");
        if (a == t.aDragonKing) return pick(x, z, 300, 48, "minecraft:sparse_jungle", "mushoku:lush_valley", "minecraft:jungle", "minecraft:bamboo_jungle");
        if (a == t.aSouth) return pick(x, z, 420, 49, "minecraft:plains", "minecraft:forest", "mushoku:lush_valley", "minecraft:sunflower_plains", "minecraft:birch_forest", "mushoku:fen");
        if (a == t.aAsura) {
            if (c.forest > 0.45) return pick(x, z, 400, 50, "minecraft:forest", "minecraft:birch_forest", "mushoku:autumn_woods", "minecraft:old_growth_birch_forest");
            return pick(x, z, 480, 51, "mushoku:asuran_countryside", "minecraft:plains", "minecraft:sunflower_plains", "minecraft:flower_forest",
                    "mushoku:lavender_fields", "minecraft:meadow", "minecraft:forest", "mushoku:asuran_countryside", "minecraft:birch_forest");
        }
        if (a == t.aCrater) return pick(x, z, 260, 52, "mushoku:begaritt_oasis", "mushoku:arid_highlands", "minecraft:savanna_plateau");
        if (a == t.aRapan) return pick(x, z, 260, 53, "mushoku:sand_sea", "mushoku:begaritt_dunes");
        if (nat == 2 || a == t.aBegaritt)
            return pick(x, z, 460, 54, "mushoku:begaritt_dunes", "mushoku:begaritt_dunes", "mushoku:sand_sea", "minecraft:desert", "mushoku:salt_flats", "mushoku:gravel_desert",
                    c.dry < 0.5 ? "minecraft:badlands" : "mushoku:begaritt_dunes");
        if (a == t.aDemonHigh || a == t.aRikaris) return pick(x, z, 380, 55, "mushoku:demon_highlands", "minecraft:eroded_badlands", "mushoku:demon_wastes", "minecraft:wooded_badlands");
        if (nat == 3 || a == t.aDemon)
            return pick(x, z, 460, 56, "mushoku:demon_wastes", "mushoku:demon_wastes", "minecraft:badlands", "mushoku:ashen_savanna", "minecraft:wooded_badlands", "mushoku:gravel_desert", "minecraft:pale_garden");
        if (a == t.aGreatForest) return pick(x, z, 380, 57, "mushoku:great_forest", "mushoku:great_forest", "mushoku:beastfolk_woods", "minecraft:jungle", "minecraft:bamboo_jungle", "mushoku:great_forest");
        if (a == t.aBlueDragon) return pick(x, z, 340, 58, "mushoku:stony_spires", "minecraft:windswept_forest", "minecraft:windswept_gravelly_hills");
        if (a == t.aZanto) return pick(x, z, 260, 59, "minecraft:forest", "mushoku:lush_valley");
        if (nat == 4 || a == t.aMilis) {
            if (c.forest > 0.45) return pick(x, z, 380, 60, "minecraft:forest", "minecraft:flower_forest", "mushoku:lush_valley", "minecraft:birch_forest");
            return pick(x, z, 460, 61, "mushoku:holy_milis_fields", "minecraft:plains", "minecraft:flower_forest", "mushoku:holy_milis_fields", "minecraft:meadow",
                    "mushoku:lavender_fields", "minecraft:sunflower_plains", "mushoku:fen");
        }
        if (nat == 6 || a == t.aOrge || a == t.aMilisIsles) return pick(x, z, 220, 62, "mushoku:orge_isles", "mushoku:tropical_shore", "minecraft:mushroom_fields", "minecraft:sparse_jungle");
        return pick(x, z, 500, 63, "minecraft:plains", "minecraft:forest", "minecraft:meadow");
    }
}
