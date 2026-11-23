package dev.authoritysmp.world;

/**
 * The shape of the land: everything about one column (x, z) worked out from the map plus noise. The map gives the
 * big picture (where the coast, mountains, forests, deserts, snow, lakes and rivers are); noise gives the detail
 * (ridged peaks, rolling hills, dunes, terraced mesas, wobbly shores). This is the Six-Faced World of Mushoku Tensei.
 */
final class Terrain {
    static final int SEA = 62;          // water surface (vanilla's sea level 63 = water up to y 62)
    static final double EDGE = 1e9;     // the Six-Faced World has no edge waterfall: open sea all round (a world border closes it)

    /** what kind of ground a column has on top */
    enum Ground { GRASS, SAND, RED, SNOW, COARSE, PODZOL, MUD, ASH, BLIGHT, STONE, GRAVEL, MOSS }

    /** named areas of the Six-Faced World this generator cares about (indices into the map's area list) */
    final int aNorth, aSword, aAsura, aFittoa, aStrife, aRedDragon, aHole, aDense, aSouth, aDragonKingRange, aDragonKing,
            aBegaritt, aCrater, aRapan, aDemon, aDemonHigh, aRikaris, aHeaven, aOrge, aMilis, aGreatForest, aBlueDragon, aZanto, aMilisIsles;

    final RzMap map;
    final Noise n1, n2, n3, n4, n5, n6, n7, n8, n9;
    final double[] hole, fittoa;

    Terrain(RzMap map, long seed) {
        this.map = map;
        n1 = new Noise(seed); n2 = new Noise(seed + 11); n3 = new Noise(seed + 23); n4 = new Noise(seed + 37);
        n5 = new Noise(seed + 41); n6 = new Noise(seed + 53); n7 = new Noise(seed + 67); n8 = new Noise(seed + 79);
        n9 = new Noise(seed + 97);
        aNorth = id("northern_territories"); aSword = id("holy_land_of_the_sword"); aAsura = id("asura_kingdom"); aFittoa = id("fittoa_region");
        aStrife = id("strife_zone"); aRedDragon = id("red_dragon_range"); aHole = id("dragon_gods_hole"); aDense = id("dense_forest");
        aSouth = id("southern_kingdoms"); aDragonKingRange = id("dragon_king_range"); aDragonKing = id("dragon_king_kingdom");
        aBegaritt = id("begaritt_desert"); aCrater = id("begaritt_crater"); aRapan = id("labyrinth_rapan"); aDemon = id("demon_wastes");
        aDemonHigh = id("demon_highlands"); aRikaris = id("rikaris"); aHeaven = id("heaven_continent"); aOrge = id("orge_isles");
        aMilis = id("holy_milis"); aGreatForest = id("great_forest"); aBlueDragon = id("blue_dragon_range"); aZanto = id("zanto");
        aMilisIsles = id("milis_isles");
        hole = map.points.getOrDefault("dragon_gods_hole", new double[]{1e9, 1e9});
        fittoa = map.points.getOrDefault("fittoa", new double[]{1e9, 1e9});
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
        double lavaTop = -999; // a lava lake's surface
        boolean pit;           // the Dragon God's Hole: open air all the way down, no water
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
        if (c.area == aAsura || c.area == aMilis || c.area == aSouth || c.area == aDragonKing)
            h = lerp(h, 66 + n2.fbm(x / 300, z / 300, 3) * 4 + n3.fbm(x / 140, z / 140, 2) * 2.5, 0.4); // wide plains, gently rolling
        // rocky tors and crags on open hills in some regions (sharp little outcrops, Terralith-style)
        double torRegion = n4.at(x / 1100 + 5, z / 1100);
        if (torRegion > 0.2 && c.dry < 0.6) {
            double tor = n6.ridge(x / 46, z / 46, 2);
            if (tor > 0.78) h += Math.pow((tor - 0.78) / 0.22, 1.6) * 13 * smooth(0.2, 0.5, torRegion);
        }
        // terraced highlands: the land steps up in shelves
        if (c.area == aDemonHigh || c.area == aRikaris || c.area == aSword) {
            double step = 7, base = h;
            double st = Math.floor(base / step) * step + smooth(0.75, 1, (base % step) / step) * step;
            h = lerp(base, st, 0.75);
        }
        // sand dunes in the deserts
        if (c.dry > 0.25 && c.red < 0.4) {
            double warp = n3.at(x / 400, z / 400) * 90;
            double ridge = Math.abs(n4.at((x + warp) / 75, (z * 0.6) / 140));
            double dune = Math.pow(1 - ridge, 2.2);
            double big = (c.area == aBegaritt || c.area == aRapan) ? 1.7 : 1;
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
        // the Fittoa Region: the land the Displacement Incident scoured flat, a shallow barren scar
        double fd = Math.hypot(x - fittoa[0], z - fittoa[1]);
        if (fd < 320) h = lerp(64.5 + n3.fbm(x / 50, z / 50, 2) * 1.5, h, smooth(170, 320, fd));
        // plateaus: raised with cliffs
        // the Heaven Continent: a vast plateau standing high over the sea on sheer cliffs
        if (c.plat > 0) {
            double top = smooth(0.15, 0.75, c.plat);
            h = lerp(h, 175 + n1.fbm(x / 220, z / 220, 3) * 14 + n2.ridge(x / 90, z / 90, 2) * 10, top);
        }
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
        // the Dragon God's Hole: a sheer pit plunging deep into the earth, ringed by a raised rim
        double hd = Math.hypot(x - hole[0], z - hole[1]) + n4.fbm(x / 40, z / 40, 2) * 10;
        if (hd < 260) {
            double rim = smooth(260, 90, hd) * 38;
            h = Math.max(h, h + rim);
            if (hd < 80) { h = lerp(-44 + n5.fbm(x / 20, z / 20, 2) * 4, h, smooth(62, 80, hd)); c.pit = true; }
        }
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
        if (Math.hypot(x - hole[0], z - hole[1]) < 90) return Ground.STONE;
        switch (biome) {
            case "minecraft:desert", "mushoku:begaritt_dunes", "minecraft:beach" -> { return Ground.SAND; }
            case "mushoku:demon_wastes", "mushoku:demon_highlands", "minecraft:badlands", "minecraft:wooded_badlands", "minecraft:eroded_badlands" -> { return Ground.RED; }
            case "mushoku:strife_barrens", "mushoku:fittoa_scar" -> { return Ground.COARSE; }
            case "mushoku:great_forest", "minecraft:old_growth_spruce_taiga", "minecraft:old_growth_pine_taiga" -> { return Ground.PODZOL; }
            case "minecraft:mangrove_swamp", "minecraft:swamp" -> { return Ground.MUD; }
            case "mushoku:dragons_abyss" -> { return Ground.STONE; }
            case "minecraft:stony_shore", "minecraft:stony_peaks", "minecraft:windswept_gravelly_hills" -> { return Ground.STONE; }
            case "minecraft:snowy_beach" -> { return Ground.GRAVEL; }
            case "mushoku:beastfolk_woods", "minecraft:dark_forest" -> { return Ground.MOSS; }
            default -> { return Ground.GRASS; }
        }
    }
}
