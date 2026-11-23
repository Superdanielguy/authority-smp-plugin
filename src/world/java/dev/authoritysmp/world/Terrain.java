package dev.authoritysmp.world;

/**
 * The shape of the land: everything about one column (x, z) worked out from the map plus noise. The map gives the
 * big picture (where the coast, mountains, forests, deserts, snow, lakes and rivers are); noise gives the detail
 * (ridged peaks, rolling hills, dunes, terraced red mesas, wobbly shores).
 */
final class Terrain {
    static final int SEA = 62;          // water surface (vanilla's sea level 63 = water up to y 62)
    static final double EDGE = 430;     // how far the sea reaches past the coast before the Great Waterfall

    /** what kind of ground a column has on top */
    enum Ground { GRASS, SAND, RED, SNOW, COARSE, PODZOL, MUD, ASH, BLIGHT, STONE, GRAVEL, MOSS }

    /** named areas this generator cares about (indices into the map's area list) */
    final int aElior, aAugria, aWaste, aCrumbly, aCrimson, aJimuna, aZarestia, aEder, aVirga, aKanai, aBlight,
            aRedonas, aLifaus, aCastour, aFourtour, aHyelara, aMagolya, aGairahal, aAihiya, aShamrock, aBuddheim,
            aFaradar, aCrau, aCaged, aRiverlands, aWestern, aGladiator, aGariu, aBanan, aHeartlands, aBrown, aKemaldy,
            aHighlands, aIslands;

    final RzMap map;
    final Noise n1, n2, n3, n4, n5, n6, n7, n8, n9;
    final double[] jimuna, pardochia, kanai, flugel, pleiades;

    Terrain(RzMap map, long seed) {
        this.map = map;
        n1 = new Noise(seed); n2 = new Noise(seed + 11); n3 = new Noise(seed + 23); n4 = new Noise(seed + 37);
        n5 = new Noise(seed + 41); n6 = new Noise(seed + 53); n7 = new Noise(seed + 67); n8 = new Noise(seed + 79);
        n9 = new Noise(seed + 97);
        aElior = id("elior_forest"); aAugria = id("augria_dunes"); aWaste = id("empty_wasteland"); aCrumbly = id("crumbly_desert");
        aCrimson = id("crimson_hills"); aJimuna = id("jimuna_volcano"); aZarestia = id("zarestia_bed"); aEder = id("eder_snowfield");
        aVirga = id("virga_peaks"); aKanai = id("mount_kanai"); aBlight = id("blacksnake_blight"); aRedonas = id("redonas_plateau");
        aLifaus = id("lifaus_plains"); aCastour = id("castour_fields"); aFourtour = id("fourtour_plains"); aHyelara = id("hyelara_plateau");
        aMagolya = id("magolya_plateau"); aGairahal = id("gairahal_tropics"); aAihiya = id("aihiya_swamp"); aShamrock = id("shamrock_valley");
        aBuddheim = id("buddheim_jungle"); aFaradar = id("faradar_savanna"); aCrau = id("crau_crown"); aCaged = id("caged_insects");
        aRiverlands = id("southern_riverlands"); aWestern = id("western_plains"); aGladiator = id("gladiator_island"); aGariu = id("gariu_plateau");
        aBanan = id("banan_grasslands"); aHeartlands = id("heartlands"); aBrown = id("brownlands"); aKemaldy = id("kemaldy_forest");
        aHighlands = id("gustekan_highlands"); aIslands = id("scattered_islands");
        jimuna = map.points.getOrDefault("jimuna", new double[]{1e9, 1e9});
        pardochia = map.points.getOrDefault("pardochia", new double[]{1e9, 1e9});
        kanai = map.points.getOrDefault("kanai", new double[]{1e9, 1e9});
        flugel = map.points.getOrDefault("flugel", new double[]{1e9, 1e9});
        pleiades = map.points.getOrDefault("pleiades", new double[]{1e9, 1e9});
    }

    int id(String name) {
        for (int i = 0; i < map.areas.length; i++) if (map.areas[i].equals(name)) return i + 1;
        return -1;
    }

    static double clamp(double v, double a, double b) { return v < a ? a : v > b ? b : v; }

    static double smooth(double a, double b, double v) {
        double t = clamp((v - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    static double lerp(double a, double b, double t) { return a + (b - a) * t; }

    /** one column */
    static final class Col {
        double h;            // ground height (top solid block = floor(h))
        double coast;        // blocks from the coast (+ land, - sea)
        boolean voidCol;     // past the Great Waterfall: nothing at all
        boolean sea, lake, river;
        double mtn, forest, snow, dry, red, plat;
        int nation, area;
        double lavaTop = -999; // the volcano's crater
    }


    /** one column, with the ground shaped for the built places */
    Col col(double x, double z) {
        return base(x, z);
    }

    /** the height of the land before any town is built on it */
    double raw(double x, double z) { return base(x, z).h; }

    Col base(double x, double z) {
        Col c = new Col();
        double wob = n8.fbm(x / 260, z / 260, 3);
        c.coast = map.coast(x, z) + wob * 22 + n9.at(x / 45, z / 45) * 4;
        // borders between nations and named areas wander (no straight lines or perfect ovals)
        double wx = n1.fbm(x / 900 + 40, z / 900, 3), wz = n2.fbm(x / 900, z / 900 - 40, 3);
        c.nation = map.nationAt(x + wx * 260, z + wz * 260);
        c.area = map.areaAt(x + wx * 330 + n3.at(x / 160, z / 160) * 60, z + wz * 330 + n4.at(x / 160, z / 160) * 60);
        if (c.coast < 0) {
            // the sea: deepening away from the coast, then the Great Waterfall's edge
            double edge = EDGE + n7.fbm(x / 400, z / 400, 3) * 70;
            if (-c.coast > edge) { c.voidCol = true; c.sea = true; c.h = -999; return c; }
            double depth = 3 + Math.min(-c.coast * 0.085, 34) + n2.fbm(x / 120, z / 120, 3) * 3;
            // a little shelf of rock right at the edge, so the water pours over a lip
            double lip = smooth(edge - 40, edge - 4, -c.coast);
            depth = lerp(depth, 6, lip);
            c.h = SEA - depth;
            c.sea = true;
            return c;
        }
        c.mtn = map.sample(map.mtn, x, z);
        c.forest = map.sample(map.forest, x, z);
        c.snow = map.sample(map.snow, x, z);
        c.dry = map.sample(map.dry, x, z);
        c.red = map.sample(map.red, x, z);
        c.plat = map.sample(map.plat, x, z);
        double inland = c.coast;

        // base: rising gently away from the coast, a bit higher in the snowy north
        double h = 64.5 + smooth(0, 140, inland) * 4 + clamp(inland / 1600, 0, 1) * 9 + c.snow * 8;
        // rolling hills everywhere, rougher in forests
        double hillAmp = 6 + 5 * c.forest + 6 * c.snow;
        h += n1.fbm(x / 420, z / 420, 4) * hillAmp + n2.fbm(x / 85, z / 85, 3) * 2.2;
        if (c.area == aLifaus || c.area == aCastour || c.area == aFourtour || c.area == aBanan || c.area == aCrau || c.area == aWestern)
            h = lerp(h, 66 + n2.fbm(x / 300, z / 300, 3) * 4 + n3.fbm(x / 140, z / 140, 2) * 2.5, 0.4); // wide plains, gently rolling
        // rocky tors and crags on open hills in some regions (sharp little outcrops, Terralith-style)
        double torRegion = n4.at(x / 1100 + 5, z / 1100);
        if (torRegion > 0.2 && c.dry < 0.6) {
            double tor = n6.ridge(x / 46, z / 46, 2);
            if (tor > 0.78) h += Math.pow((tor - 0.78) / 0.22, 1.6) * 13 * smooth(0.2, 0.5, torRegion);
        }
        // terraced highlands: the land steps up in shelves
        if (c.area == aHighlands || c.area == aMagolya || c.area == aGariu) {
            double step = 7, base = h;
            double st = Math.floor(base / step) * step + smooth(0.75, 1, (base % step) / step) * step;
            h = lerp(base, st, 0.75);
        }
        // sand dunes in the deserts
        if (c.dry > 0.25 && c.red < 0.4) {
            double warp = n3.at(x / 400, z / 400) * 90;
            double ridge = Math.abs(n4.at((x + warp) / 75, (z * 0.6) / 140));
            double dune = Math.pow(1 - ridge, 2.2);
            double big = (c.area == aAugria) ? 1.6 : 1;
            h += dune * 10 * big * smooth(0.25, 0.7, c.dry);
        }
        // red mesas: stepped, flat-topped hills
        if (c.red > 0.3) {
            double r = smooth(0.3, 0.75, c.red);
            double mesa = (14 + 30 * n5.ridge(x / 260, z / 260, 3)) * r;
            double stepped = Math.floor(mesa / 7) * 7 + smooth(0.6, 1, (mesa % 7) / 7) * 7;
            h += stepped;
        }
        // mountains: foothills spreading out from the drawn ranges, then ridged peaks and valleys inside them
        double foot = (map.sample(map.mtn, x + 170, z) + map.sample(map.mtn, x - 170, z) + map.sample(map.mtn, x, z + 170)
                + map.sample(map.mtn, x, z - 170) + c.mtn) / 5;
        h += smooth(0.02, 0.6, foot) * (10 + 8 * n1.fbm(x / 240, z / 240, 3));
        double m = clamp((c.mtn - 0.08) / 0.8, 0, 1);
        m = m * m * (3 - 2 * m);
        if (m > 0) {
            // warp the ridges so ranges twist instead of lining up
            double qx = x + 160 * n6.fbm(x / 800, z / 800, 2), qz = z + 160 * n7.fbm(x / 800, z / 800, 2);
            double rg = n5.ridge(qx / 560, qz / 560, 6);
            double detail = n2.ridge(qx / 140, qz / 140, 3);
            double peaks = m * (8 + Math.pow(rg, 1.35) * (150 + 40 * c.snow) * (0.4 + 0.6 * m) + detail * 14 * m);
            h += peaks;
        }
        // the great peaks
        h += bump(x, z, pardochia, 420) * 95 + bump(x, z, kanai, 300) * 60;
        // the volcano: a cone with a crater and a lava lake
        double vr = Math.hypot(x - jimuna[0], z - jimuna[1]);
        if (vr < 520) {
            double cone = 215 - vr * 0.42 + n3.fbm(x / 60, z / 60, 3) * 5;
            if (vr < 46) {
                double floor = 186 + n4.at(x / 20, z / 20) * 2;
                cone = lerp(floor, cone, smooth(30, 46, vr));
                c.lavaTop = 188;
            }
            h = Math.max(h, lerp(h, cone, smooth(520, 300, vr)));
        }
        // plateaus: raised with cliffs
        if (c.plat > 0) h += 26 * c.plat + (c.plat > 0.9 ? n2.fbm(x / 60, z / 60, 2) * 2 : 0);
        // lakes: sunk below the water, shores pulled down to them
        double ls = map.sample(map.lsdf, x, z) + n6.fbm(x / 70, z / 70, 2) * 8;
        if (ls > 0) {
            c.lake = true;
            h = Math.min(h, SEA - Math.min(2 + ls * 0.28, 15));
        } else if (ls > -60 && h > SEA + 1.5) {
            h = lerp(SEA + 1.5, h, smooth(0, 60, -ls) * 0.85 + 0.15 * smooth(-60, 0, -ls));
        }
        // rivers: channels winding through everything (they carve canyons in the mountains)
        double rd = map.sample(map.rd, x, z) + n6.fbm(x / 110, z / 110, 2) * 12;
        double width = 4.5 + 3.5 * (n7.at(x / 600, z / 600) + 1);
        if (rd < width) {
            c.river = true;
            h = Math.min(h, SEA - 1.5 - 4 * (1 - rd / width));
        } else if (rd < width + 55 && h > SEA + 1.5) {
            double t = smooth(width, width + 55, rd);
            h = SEA + 1.5 + (h - SEA - 1.5) * t * t;
        }
        // Flügel's Tree stands in a wide meadow
        double fr = Math.hypot(x - flugel[0], z - flugel[1]);
        if (fr < 230) h = lerp(70 + n2.fbm(x / 60, z / 60, 2) * 1.5, h, smooth(110, 230, fr));
        // beaches: flatten towards the sea
        if (inland < 34) h = lerp(SEA + 0.6 + n2.at(x / 30, z / 30), h, smooth(0, 34, inland));
        c.h = h;
        return c;
    }

    static double bump(double x, double z, double[] p, double r) {
        double d = Math.hypot(x - p[0], z - p[1]) / r;
        return d >= 1.6 ? 0 : Math.exp(-d * d * 2.2);
    }

    /** the ground on top of a dry-land column */
    Ground ground(Col c, double x, double z, String biome) {
        double vr = Math.hypot(x - jimuna[0], z - jimuna[1]);
        if (vr < 240 + n2.fbm(x / 120, z / 120, 2) * 60) return Ground.ASH;
        switch (biome) {
            case "minecraft:desert", "rezero:augria_dunes", "minecraft:beach", "rezero:gairahal_tropics_beach" -> { return Ground.SAND; }
            case "rezero:crimson_hills", "minecraft:badlands", "minecraft:wooded_badlands", "minecraft:eroded_badlands" -> { return Ground.RED; }
            case "rezero:empty_wasteland", "rezero:zarestia_bed" -> { return Ground.COARSE; }
            case "rezero:elior_forest", "minecraft:old_growth_spruce_taiga", "minecraft:old_growth_pine_taiga" -> { return Ground.PODZOL; }
            case "rezero:aihiya_swamp", "minecraft:mangrove_swamp", "minecraft:swamp" -> { return Ground.MUD; }
            case "rezero:blacksnake_blight" -> { return Ground.BLIGHT; }
            case "minecraft:stony_shore", "minecraft:stony_peaks", "minecraft:windswept_gravelly_hills" -> { return Ground.STONE; }
            case "minecraft:snowy_beach" -> { return Ground.GRAVEL; }
            case "rezero:shamrock_valley", "rezero:caged_insect_forest", "minecraft:dark_forest" -> { return Ground.MOSS; }
            default -> { return Ground.GRASS; }
        }
    }
}
