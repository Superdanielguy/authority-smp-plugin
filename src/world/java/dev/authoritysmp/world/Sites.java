package dev.authoritysmp.world;

/**
 * Where the built places are and how the land is shaped for them: flat ground for towns, the Royal Capital's five
 * stepped layers rising to the castle, Priestella's lake and canals, the lake round Ginunhive's island, the reservoir
 * north of Lupugana. Positions are block coordinates on the Re:Zero map (the same as /rzwarp).
 */
final class Sites {
    // the Royal Capital of Lugunica: five layers (slums/commoners, commerce, nobles, castle grounds, the castle)
    static final double CAP_X = 1876, CAP_Z = -923, CAP_R = 232;
    static final int CAP_BASE = 80;
    static final double[] CAP_RINGS = {232, 178, 128, 84, 46};   // outer edge of each layer
    static final int[] CAP_STEP = {0, 6, 12, 19, 27};           // height of each layer above the base

    // Priestella, the Water Gate City, on its lake
    static final double PRI_X = -710, PRI_Z = -1465, PRI_R = 200, PRI_LAKE = 330;

    // Roswaal's mansion and Arlam Village below it; the Sanctuary in the Kremaldy forest
    static final double ROS_X = 3450, ROS_Z = -1700, ARL_X = 3270, ARL_Z = -1590;
    static final double SAN_X = 3640, SAN_Z = -1905;
    static final int ROS_Y = 79, ARL_Y = 74, SAN_Y = 0; // 0 = worked out from the land

    // Flügel's Tree, the Pleiades Watchtower, the sealing shrine past it, Mirula on the dunes' edge
    static final double SHR_X = 7860, SHR_Z = -470, MIR_X = 6420, MIR_Z = -800;

    // Lupugana (Vollachia) and its reservoir, a Kararagi trade city, Ginunhive on Lake Violane
    static final double LUP_X = 600, LUP_Z = 2400, LUP_R = 225, RES_X = 600, RES_Z = 2075;
    static final double KAR_X = -5581, KAR_Z = -435, GIN_X = -5560, GIN_Z = 2581, GIN_LAKE = 290, GIN_ISLE = 110;

    final Terrain t;
    final double sanY;

    Sites(Terrain t) {
        this.t = t;
        double s = 0;
        int n = 0;
        for (int dz = -60; dz <= 60; dz += 30) for (int dx = -60; dx <= 60; dx += 30) { s += t.raw(SAN_X + dx, SAN_Z + dz); n++; }
        sanY = Terrain.clamp(s / n, 80, 135);
    }

    /** the Royal Capital layer a point is on (0..4), or -1 outside */
    static int capLayer(double x, double z) {
        double d = Math.hypot(x - CAP_X, z - CAP_Z);
        if (d > CAP_RINGS[0]) return -1;
        int k = 0;
        for (int i = 0; i < CAP_RINGS.length; i++) if (d <= CAP_RINGS[i]) k = i;
        return k;
    }

    /** the four streets from the gates to the castle climb as ramps instead of steps */
    static double capHeight(double x, double z) {
        double dx = x - CAP_X, dz = z - CAP_Z, d = Math.hypot(dx, dz);
        boolean avenue = Math.abs(dx) < 6 || Math.abs(dz) < 6;
        if (!avenue) return CAP_BASE + CAP_STEP[Math.max(0, capLayer(x, z))];
        // ramp: climbs over the last 14 blocks before each layer's edge
        double h = CAP_BASE;
        for (int i = 1; i < CAP_RINGS.length; i++) {
            double edge = CAP_RINGS[i];
            double up = CAP_STEP[i] - CAP_STEP[i - 1];
            h += up * Terrain.clamp((edge + 14 - d) / 14.0, 0, 1);
        }
        return h;
    }

    /** Priestella's canals: a ring, the four great canals to the water gates, and a grid of small ones */
    static boolean priCanal(double x, double z) {
        double u = x - PRI_X, v = z - PRI_Z, d = Math.hypot(u, v);
        if (d > PRI_R - 3 || d < 26) return false;
        if (Math.abs(d - 118) < 5) return true;
        if ((Math.abs(u) < 5 || Math.abs(v) < 5) && d > 34) return true;
        if (d > 40 && d < PRI_R - 14) {
            double gu = Math.abs(Math.floorMod((int) Math.floor(u) + 24, 56) - 28), gv = Math.abs(Math.floorMod((int) Math.floor(v) + 24, 56) - 28);
            if (gu > 25.5 || gv > 25.5) return true;
        }
        return false;
    }

    /** shapes the ground of one column; returns the new height (and marks towns / lakes on the column) */
    double shape(Terrain.Col c, double x, double z, double h) {
        // Royal Capital: the five layers, blended into the hills round it
        double cd = Math.hypot(x - CAP_X, z - CAP_Z);
        if (cd < CAP_R + 150) {
            if (cd <= CAP_R + 4) { c.town = true; return capHeight(x, z); }
            double out = CAP_BASE - 1 + t.n2.fbm(x / 70, z / 70, 2) * 2;
            return Terrain.lerp(out, h, Terrain.smooth(CAP_R + 4, CAP_R + 150, cd));
        }
        // Priestella: a round city on its lake, cut by canals
        double pd = Math.hypot(x - PRI_X, z - PRI_Z);
        if (pd < PRI_LAKE + 120) {
            if (pd <= PRI_R) {
                c.town = true;
                if (priCanal(x, z)) { c.lake = true; return Terrain.SEA - 3; }
                return Terrain.SEA + 2;
            }
            double lakeBed = Terrain.SEA - 7 - 4 * Terrain.smooth(PRI_R, PRI_R + 60, pd) * (1 - Terrain.smooth(PRI_LAKE - 60, PRI_LAKE, pd));
            if (pd <= PRI_LAKE) { c.lake = true; return lakeBed + t.n3.fbm(x / 40, z / 40, 2) * 1.5; }
            return Terrain.lerp(Terrain.SEA - 2, h, Terrain.smooth(PRI_LAKE, PRI_LAKE + 120, pd));
        }
        // Ginunhive: the gladiators' island in murky Lake Violane
        double gd = Math.hypot(x - GIN_X, z - GIN_Z);
        if (gd < GIN_LAKE + 110) {
            if (gd <= GIN_ISLE) { c.town = gd < GIN_ISLE - 8; return Terrain.lerp(67, Terrain.SEA + 0.5, Terrain.smooth(GIN_ISLE - 22, GIN_ISLE, gd)); }
            if (gd <= GIN_LAKE) { c.lake = true; return Terrain.SEA - 9 + 5 * Terrain.smooth(GIN_LAKE - 40, GIN_LAKE, gd) + t.n3.fbm(x / 30, z / 30, 2) * 2; }
            return Terrain.lerp(Terrain.SEA - 2, h, Terrain.smooth(GIN_LAKE, GIN_LAKE + 110, gd));
        }
        // Lupugana and the reservoir north of it
        double rd = Math.hypot((x - RES_X) / 170, (z - RES_Z) / 85);
        if (rd < 1) { c.lake = true; return Terrain.SEA - 6 - 5 * (1 - rd); }
        double ld = Math.hypot(x - LUP_X, z - LUP_Z);
        if (ld < LUP_R + 130 || rd < 1.6) {
            double flat = 72;
            if (ld <= LUP_R + 4) { c.town = true; return flat + (ld < 70 ? 4 : 0); }
            double hh = Terrain.lerp(flat - 1 + t.n2.fbm(x / 60, z / 60, 2), h, Terrain.smooth(LUP_R + 4, LUP_R + 130, ld));
            if (rd < 1.6) hh = Terrain.lerp(Terrain.SEA + 1, hh, Terrain.smooth(1, 1.6, rd));
            return hh;
        }
        // smaller places: flat ground for each
        h = pad(c, x, z, h, ROS_X, ROS_Z, 105, 90, ROS_Y, true);
        h = pad(c, x, z, h, ARL_X, ARL_Z, 95, 80, ARL_Y, true);
        h = pad(c, x, z, h, SAN_X, SAN_Z, 80, 110, sanY, true);
        h = pad(c, x, z, h, SHR_X, SHR_Z, 40, 50, 72, true);
        h = pad(c, x, z, h, MIR_X, MIR_Z, 95, 70, 73, true);
        h = pad(c, x, z, h, KAR_X, KAR_Z, 170, 120, 70, true);
        return h;
    }

    double pad(Terrain.Col c, double x, double z, double h, double px, double pz, double r, double blend, double y, boolean town) {
        double d = Math.hypot(x - px, z - pz);
        if (d >= r + blend) return h;
        if (d <= r) { if (town) c.town = true; return y + t.n2.fbm(x / 50, z / 50, 2) * 0.6; }
        return Terrain.lerp(y, h, Terrain.smooth(r, r + blend, d));
    }
}
