package dev.authoritysmp.world;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/** renders the generator's terrain and biomes to images without a server (CI preview) */
public final class Preview {
    public static void main(String[] args) throws Exception {
        RzMap map = new RzMap();
        Terrain t = new Terrain(map, 12345);
        Biomes b = new Biomes(t);
        File out = new File(args.length > 0 ? args[0] : "preview");
        out.mkdirs();
        double halfW = 9800, halfH = 6000;
        render(t, b, out, "overview.png", -halfW, -halfH, halfW, halfH, 1300);
        // close-ups: block-scale detail of a few places (center x, z in display-map pixels -> blocks)
        String[][] spots = {{"lugunica_capital", "1563", "580"}, {"priestella", "1182", "500"}, {"jimuna_volcano", "598", "255"},
                {"virga_pardochia", "1640", "70"}, {"augria", "2330", "610"}, {"aihiya_buddheim", "1950", "950"},
                {"crimson_wasteland", "600", "360"}, {"south_edge_waterfall", "1300", "1180"}, {"magolya", "880", "645"}};
        for (String[] s : spots) {
            double gx = (Double.parseDouble(s[1]) * 1.4966 - map_cx0(map)) / 2, gz = (Double.parseDouble(s[2]) * 1.4966 - map_cy0(map)) / 2;
            double bx = (gx - map.ox) * map.cell, bz = (gz - map.oz) * map.cell;
            render(t, b, out, s[0] + ".png", bx - 900, bz - 600, bx + 900, bz + 600, 900);
        }
    }

    // the crop corner of the map grid in source-image pixels (from the build: x0-150, y0-150)
    static double map_cx0(RzMap m) { return 161 - 150; }

    static double map_cy0(RzMap m) { return Math.max(0, 8 - 150); }

    static void render(Terrain t, Biomes b, File dir, String name, double x0, double z0, double x1, double z1, int width) throws Exception {
        int height = (int) Math.round(width * (z1 - z0) / (x1 - x0));
        double step = (x1 - x0) / width;
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        double[] hs = new double[width * height];
        String[] keys = new String[width * height];
        Terrain.Col[] cs = new Terrain.Col[width * height];
        for (int j = 0; j < height; j++)
            for (int i = 0; i < width; i++) {
                double x = x0 + i * step, z = z0 + j * step;
                Terrain.Col c = t.col(x, z);
                cs[j * width + i] = c;
                hs[j * width + i] = c.voidCol ? -999 : c.h;
                keys[j * width + i] = c.voidCol ? "void" : b.key(c, x, z);
            }
        Map<String, Integer> count = new TreeMap<>();
        for (int j = 0; j < height; j++)
            for (int i = 0; i < width; i++) {
                int k = j * width + i;
                Terrain.Col c = cs[k];
                count.merge(keys[k], 1, Integer::sum);
                if (c.voidCol) { img.setRGB(i, j, 0x05050a); continue; }
                double h = hs[k];
                int rgb = colour(keys[k], h, c);
                // hill shading from the north-west
                double hn = hs[Math.max(0, j - 1) * width + Math.max(0, i - 1)];
                if (hn < -500) hn = h;
                double shade = 1 + Math.max(-0.45, Math.min(0.45, (h - hn) / step * 0.35));
                if (h < Terrain.SEA) shade = 1;
                int r = clamp((int) (((rgb >> 16) & 255) * shade)), g = clamp((int) (((rgb >> 8) & 255) * shade)), bl = clamp((int) ((rgb & 255) * shade));
                img.setRGB(i, j, (r << 16) | (g << 8) | bl);
            }
        ImageIO.write(img, "png", new File(dir, name));
        StringBuilder sb = new StringBuilder(name + ":");
        count.forEach((k, v) -> sb.append(' ').append(k.replace("minecraft:", "")).append('=').append(v));
        System.out.println(sb);
    }

    static int clamp(int v) { return v < 0 ? 0 : v > 255 ? 255 : v; }

    static final Map<String, Integer> C = new HashMap<>();
    static {
        String[][] p = {{"ocean", "2a5bb0"}, {"deep_ocean", "1d4590"}, {"deep_cold_ocean", "1d3a80"}, {"deep_frozen_ocean", "5070a0"}, {"deep_lukewarm_ocean", "1d5aa0"}, {"lukewarm_ocean", "2a78c0"}, {"warm_ocean", "2a8ad0"}, {"frozen_ocean", "7090c0"}, {"cold_ocean", "2a5090"},
                {"river", "3070e0"}, {"frozen_river", "90b0e0"}, {"beach", "e8d8a0"}, {"snowy_beach", "e0e8f0"}, {"stony_shore", "8a8a8a"},
                {"plains", "8ec060"}, {"sunflower_plains", "a0cc58"}, {"meadow", "84cc70"}, {"flower_forest", "6aa850"}, {"forest", "4a8a3a"},
                {"birch_forest", "5aa048"}, {"dark_forest", "2e5a26"}, {"old_growth_birch_forest", "4e9a50"}, {"taiga", "4a7458"},
                {"snowy_taiga", "c8d8e0"}, {"old_growth_pine_taiga", "3e6448"}, {"old_growth_spruce_taiga", "3a5e44"}, {"snowy_plains", "eef2f8"},
                {"ice_spikes", "c0e0ff"}, {"grove", "d8e4ea"}, {"snowy_slopes", "f0f4f8"}, {"frozen_peaks", "ffffff"}, {"jagged_peaks", "dcdcdc"},
                {"stony_peaks", "8e8e8e"}, {"windswept_hills", "7a8a70"}, {"windswept_forest", "5a7258"}, {"windswept_gravelly_hills", "8a8a80"},
                {"windswept_savanna", "a0985a"}, {"savanna", "b4b05a"}, {"savanna_plateau", "a8a058"}, {"desert", "e4d08a"}, {"badlands", "c8643a"},
                {"wooded_badlands", "b0663e"}, {"eroded_badlands", "d0703e"}, {"jungle", "2e9a26"}, {"sparse_jungle", "4aa83a"}, {"bamboo_jungle", "5ab83a"},
                {"swamp", "4a6a3e"}, {"mangrove_swamp", "3e6a4a"}, {"cherry_grove", "f0a8c8"},
                {"rezero:elior_forest", "5a7a8a"}, {"rezero:augria_dunes", "f0d890"}, {"rezero:empty_wasteland", "c0aa78"}, {"rezero:crimson_hills", "b04a30"},
                {"rezero:jimuna_volcano", "4a3a38"}, {"rezero:zarestia_bed", "8a5a4a"}, {"rezero:blacksnake_blight", "5a5064"}, {"rezero:lifaus_plains", "9ad858"},
                {"rezero:castour_fields", "c0d860"}, {"rezero:elven_woods", "58c8a0"}, {"rezero:magolya_plateau", "4a9a4a"}, {"rezero:gairahal_tropics", "3ad86a"},
                {"rezero:aihiya_swamp", "6a5a7a"}, {"rezero:shamrock_valley", "2a4030"}, {"rezero:buddheim_jungle", "1ec01e"}, {"rezero:crau_crown", "a8d860"},
                {"rezero:caged_insect_forest", "3a5a20"}, {"rezero:brownlands", "8a7a50"}, {"rezero:kararagi_blossom", "f8b0d0"}, {"rezero:eder_snowfield", "f8fbff"},
                {"rezero:gusteko_highlands", "b8c8d0"}, {"rezero:virga_peaks", "ffffff"}, {"rezero:great_waterfall", "5aa0f0"}};
        for (String[] e : p) C.put(e[0].contains(":") ? e[0] : "minecraft:" + e[0], Integer.parseInt(e[1], 16));
    }

    static int colour(String key, double h, Terrain.Col c) {
        int base = C.getOrDefault(key, 0xff00ff);
        if (h < Terrain.SEA && !key.contains("ocean") && !key.contains("river") && !key.contains("waterfall")) base = 0x3878d8;
        if (c.lavaTop > h) base = 0xff6010;
        // higher ground a little lighter
        double k = 0.85 + Math.min(0.35, Math.max(0, (h - 64) / 400));
        int r = clamp((int) (((base >> 16) & 255) * k)), g = clamp((int) (((base >> 8) & 255) * k)), b = clamp((int) ((base & 255) * k));
        return (r << 16) | (g << 8) | b;
    }
}
