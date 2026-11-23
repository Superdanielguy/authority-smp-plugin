package dev.authoritysmp.world;

import java.util.Random;

/**
 * The two wonders the Sage left: Flügel's Tree, towering hundreds of feet over the Lifaus Plains beside the highway to
 * the capital, and the Pleiades Watchtower (the Great Library) in the Augria Sand Dunes, a white tower flanked by two
 * vast curved blades, its floors named for the seven sisters. Past it, the shrine of the Evil Sealing Stone where the
 * Witch of Envy sleeps.
 */
final class Wonders {
    final Kit k;
    final Build b;
    final Terrain t;

    Wonders(Kit k) { this.k = k; this.b = k.b; this.t = k.t; }

    void build() {
        double[] tree = t.map.points.get("flugel"), tower = t.map.points.get("pleiades");
        if (tree != null) flugel(tree[0], tree[1]);
        if (tower != null) pleiades(tower[0], tower[1]);
        shrine(Sites.SHR_X, Sites.SHR_Z);
    }

    // ------------------------------------------------------------------ Flügel's Tree

    static final int TRUNK = 150;
    static final String BARK = "minecraft:dark_oak_wood", BARK2 = "minecraft:spruce_wood", BARK3 = "minecraft:mangrove_wood";

    void flugel(double px, double pz) {
        int g = k.ground(px, pz);
        Random r = new Random(400);
        // the trunk: a huge flared foot, ridged bark, moss in the cracks, a hollow room at the bottom
        b.add((int) px - 36, g - 10, (int) pz - 36, (int) px + 36, g + TRUNK + 6, (int) pz + 36, (x, y, z) -> {
            double dx = x + 0.5 - px, dz = z + 0.5 - pz, d = Math.hypot(dx, dz), up = y - g;
            double ang = Math.atan2(dz, dx);
            double rad = (13 + 19 * Math.exp(-Math.max(0, up) / 11)) * (1 - 0.42 * Math.max(0, up) / TRUNK);
            rad += 1.7 * Math.sin(ang * 11 + up * 0.035) + 1.2 * t.n5.at(ang * 2.4, y / 10.0);
            if (d > rad) return null;
            if (up >= 0 && up < 14 && d < rad - 6 && d < 10) return up == 13 ? "minecraft:shroomlight" : "minecraft:air";
            if (up >= 0 && up < 9 && dz > 0 && Math.abs(dx) < 2.5 && d > rad - 8) return "minecraft:air"; // the doorway
            if (d > rad - 1.4) {
                double m = t.n9.at(ang * 4, y / 7.0);
                if (m > 0.5) return "minecraft:moss_block";
                if (m < -0.62) return BARK3;
            }
            return Build.mix(x, y / 3, z, BARK, BARK, BARK2);
        });
        // lanterns in the hollow
        for (int a = 0; a < 6; a++) {
            double an = a * Math.PI / 3;
            b.box((int) (px + Math.cos(an) * 7), g, (int) (pz + Math.sin(an) * 7), (int) (px + Math.cos(an) * 7), g, (int) (pz + Math.sin(an) * 7), "minecraft:lantern[hanging=false]");
        }
        // buttress roots, arching out and diving into the ground
        for (int i = 0; i < 11; i++) {
            double a = i * Math.PI * 2 / 11 + r.nextDouble() * 0.3, len = 42 + r.nextDouble() * 18;
            double[] s = {px + Math.cos(a) * 16, g + 12, pz + Math.sin(a) * 16};
            double[] c = {px + Math.cos(a) * (len * 0.6), g + 8 + r.nextDouble() * 4, pz + Math.sin(a) * (len * 0.6)};
            double[] e = {px + Math.cos(a + 0.1) * len, g - 7, pz + Math.sin(a + 0.1) * len};
            b.tube(Build.curve(s, c, e, 7.5, 1.8, 14), (x, y, z) -> Build.mix(x, y / 2, z, BARK, BARK, "minecraft:rooted_dirt", BARK2));
        }
        // great branches: up and out from the top of the trunk, each splitting in two
        double[][] ends = new double[40][];
        int ne = 0;
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI * 2 / 10 + r.nextDouble() * 0.4;
            double hb = g + 92 + r.nextDouble() * 44, len = 44 + r.nextDouble() * 26, rise = 18 + r.nextDouble() * 18;
            double[] s = {px + Math.cos(a) * 6, hb, pz + Math.sin(a) * 6};
            double[] c = {px + Math.cos(a) * len * 0.5, hb + rise * 0.25, pz + Math.sin(a) * len * 0.5};
            double[] e = {px + Math.cos(a) * len, hb + rise, pz + Math.sin(a) * len};
            b.tube(Build.curve(s, c, e, 6.5, 2.2, 12), (x, y, z) -> Build.mix(x, y, z, BARK, BARK2));
            ends[ne++] = e;
            for (int j = -1; j <= 1; j += 2) {
                double a2 = a + j * (0.45 + r.nextDouble() * 0.3), l2 = 18 + r.nextDouble() * 14;
                double[] m = {px + Math.cos(a) * len * 0.65, hb + rise * 0.45, pz + Math.sin(a) * len * 0.65};
                double[] e2 = {m[0] + Math.cos(a2) * l2, m[1] + 10 + r.nextDouble() * 10, m[2] + Math.sin(a2) * l2};
                b.tube(Build.curve(m, new double[]{(m[0] + e2[0]) / 2, m[1] + 3, (m[2] + e2[2]) / 2}, e2, 3, 1.2, 8), (x, y, z) -> BARK);
                ends[ne++] = e2;
            }
        }
        ends[ne++] = new double[]{px, g + TRUNK + 14, pz};
        ends[ne++] = new double[]{px + 12, g + TRUNK - 6, pz - 8};
        ends[ne++] = new double[]{px - 10, g + TRUNK - 2, pz + 12};
        // the crown: wide clouds of leaves with glowing lights inside and glow-berry vines hanging below
        for (int i = 0; i < ne; i++) {
            double[] e = ends[i];
            double rad = i >= ne - 3 ? 30 : 15 + r.nextDouble() * 7;
            leafCloud(e[0], e[1] + 2, e[2], rad);
        }
        // fallen petals and moss round the foot
        b.surface((int) px - 70, (int) pz - 70, (int) px + 70, (int) pz + 70, (x, z) -> {
            double d = Math.hypot(x - px, z - pz);
            if (d > 70 || d < 20) return null;
            int h = Build.hash(x, 3, z) % 100;
            return h < 30 * (1 - d / 70) ? "minecraft:moss_block" : h < 40 ? "minecraft:rooted_dirt" : null;
        });
        b.add((int) px - 70, g, (int) pz - 70, (int) px + 70, g + 3, (int) pz + 70, (x, y, z) -> {
            double d = Math.hypot(x - px, z - pz);
            if (d > 70 || d < 22 || y != k.ground(x, z) + 1) return null;
            int h = Build.hash(x, 4, z) % 100;
            return h < 14 ? "~minecraft:pink_petals[flower_amount=" + (1 + h % 4) + ",facing=north]" : h < 17 ? "~minecraft:azalea" : null;
        });
    }

    /** a flattened cloud of leaves (soft), lit from inside, with glow berries hanging from its underside */
    void leafCloud(double cx, double cy, double cz, double rad) {
        double flat = 0.55;
        int top = (int) Math.ceil(cy + rad * flat), bot = (int) Math.floor(cy - rad * flat);
        b.add((int) Math.floor(cx - rad), bot - 9, (int) Math.floor(cz - rad), (int) Math.ceil(cx + rad), top, (int) Math.ceil(cz + rad), (x, y, z) -> {
            double dx = x + 0.5 - cx, dz = z + 0.5 - cz, hd = Math.hypot(dx, dz);
            double rr = rad * (1 + 0.16 * t.n3.at((x) / 11.0, (z) / 11.0));
            if (hd > rr) return null;
            double half = Math.sqrt(rr * rr - hd * hd) * flat;
            double bottom = cy - half * 0.75;
            if (y >= bottom && y <= cy + half) {
                if (t.n4.at((x + y) / 7.0, (z - y) / 7.0) > 0.6) return null;
                int h = Build.hash(x, y, z) % 100;
                return h < 2 ? "minecraft:shroomlight" : h < 18 ? "~minecraft:flowering_azalea_leaves[persistent=true]" : h < 30 ? "~minecraft:azalea_leaves[persistent=true]" : "~minecraft:oak_leaves[persistent=true]";
            }
            if (y < bottom && hd < rr * 0.85) {
                int h = Build.hash(x, 77, z);
                if (h % 6 != 0) return null;
                int len = 2 + (h >> 4) % 7;
                int b0 = (int) Math.floor(bottom);
                if (y < b0 - len) return null;
                return y == b0 - len ? "~minecraft:cave_vines[age=25,berries=true]" : "~minecraft:cave_vines_plant[berries=" + ((h >> 8) % 2 == 0) + "]";
            }
            return null;
        });
    }

    // ------------------------------------------------------------------ the Pleiades Watchtower

    static final String W1 = "minecraft:smooth_quartz", W2 = "minecraft:quartz_bricks", W3 = "minecraft:calcite", SEAM = "minecraft:smooth_stone",
            GLASS = "minecraft:light_blue_stained_glass";
    static final int TOWER = 205, WING = 222;

    /** the radius of the central tower at a height above its foot */
    static double towerR(double up) {
        if (up < 0) return 30;
        if (up < 126) return 8.5 + 17 * Math.pow(1 - up / 126, 1.7) + ((int) up % 5 == 0 ? 0.9 : 0);
        if (up < 168) return 8.5 - (up - 126) * 0.035;
        return Math.max(0, 7 * (1 - (up - 168) / (TOWER - 168.0)));
    }

    void pleiades(double px, double pz) {
        int g = k.ground(px, pz) + 1;
        // the round stepped plinth, arched all round (Celaeno, the ground floor)
        b.add((int) px - 38, g - 12, (int) pz - 38, (int) px + 38, g + 9, (int) pz + 38, (x, y, z) -> {
            double d = Math.hypot(x + 0.5 - px, z + 0.5 - pz), up = y - g;
            double ang = Math.atan2(z + 0.5 - pz, x + 0.5 - px);
            if (d > 37) return null;
            if (up < 0) return d < 37 ? (up == -1 ? "minecraft:cut_sandstone" : "minecraft:sandstone") : null;
            if (up == 0) return d < 36 ? (d > 33 ? "minecraft:smooth_sandstone" : W2) : null;
            if (d > 31) return null;
            if (d > 29) {
                // the arcade: an arch every so often, pillars between
                double seg = (ang + Math.PI) / (Math.PI * 2) * 36;
                double m = seg - Math.floor(seg);
                boolean pillar = m < 0.28 || m > 0.72;
                if (up >= 8) return up == 8 ? W1 : W2;
                if (pillar) return up == 7 ? W1 : W3;
                double arch = Math.abs(m - 0.5) / 0.22;
                return up > 5 + (int) Math.round((1 - Math.sqrt(Math.max(0, 1 - arch * arch))) * 2) ? W1 : null;
            }
            if (up == 9 && d > 26) return SEAM;
            return null;
        });
        // the central tower
        b.add((int) px - 28, g, (int) pz - 28, (int) px + 28, g + TOWER + 2, (int) pz + 28, (x, y, z) -> {
            double dx = x + 0.5 - px, dz = z + 0.5 - pz, d = Math.hypot(dx, dz), up = y - g;
            double rad = towerR(up);
            if (d > rad) return null;
            double ang = Math.atan2(dz, dx);
            boolean shell = d > rad - 1.6 || up > 168;
            if (!shell) {
                // floors: Celaeno, Maia, Taygeta (the library), Electra, Alcyone, then Merope at the top
                if (up % 30 == 0 && d > 2.2) return W2;
                if (up >= 60 && up < 68 && d > rad - 3.4) return (up == 63 || up == 66) ? "minecraft:sea_lantern" : "minecraft:bookshelf";
                if (d < 1.5) return null;
                return "minecraft:air";
            }
            int yy = (int) up;
            if (yy % 15 == 7 && Math.abs(Math.sin(ang * 4)) < 0.16 && up > 10 && up < 165) return GLASS;
            if (yy % 5 == 0 && up < 126) return SEAM;
            if (up >= 126 && yy % 8 == 0) return SEAM;
            return Build.mix(x, y, z, W1, W1, W2, W3);
        });
        // a ladder up the middle (each floor has a hole round it)
        b.add((int) Math.floor(px), g + 1, (int) Math.floor(pz) - 1, (int) Math.floor(px), g + 166, (int) Math.floor(pz) - 1, (x, y, z) -> "minecraft:ladder[facing=north]");
        b.box((int) Math.floor(px), g + 1, (int) Math.floor(pz), (int) Math.floor(px), g + 166, (int) Math.floor(pz), W2);
        // doorway on the south side
        b.add((int) px - 2, g + 1, (int) pz + 18, (int) px + 2, g + 7, (int) pz + 32, (x, y, z) -> {
            double dx = x + 0.5 - px;
            return Math.abs(dx) < 2.2 && y - g <= 5 + (Math.abs(dx) < 1 ? 1 : 0) ? "minecraft:air" : null;
        });
        // Merope: the open gallery near the top, where Shaula keeps watch
        b.ring(px, pz, g + 150, g + 150, 7.5, 13, (x, y, z) -> W1);
        b.ring(px, pz, g + 151, g + 151, 12, 13, (x, y, z) -> Build.hash(x, 0, z) % 2 == 0 ? W2 : "minecraft:quartz_slab[type=bottom]");
        b.ring(px, pz, g + 149, g + 149, 7.5, 12.5, (x, y, z) -> "minecraft:sea_lantern");
        // four slender spires round the upper tower, joined by buttresses, with pendants hanging beneath
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            double sx = px + Math.cos(a) * 15, sz = pz + Math.sin(a) * 15;
            b.add((int) sx - 4, g + 112, (int) sz - 4, (int) sx + 4, g + 188, (int) sz + 4, (x, y, z) -> {
                double d = Math.hypot(x + 0.5 - sx, z + 0.5 - sz), up = y - g;
                double rad = up < 124 ? 1.2 + (up - 112) / 12.0 * 1.8 : up < 168 ? 3.0 + ((int) up % 6 == 0 ? 0.8 : 0) : 3.0 * (1 - (up - 168) / 20.0);
                if (d > rad) return null;
                if ((int) up % 6 == 0) return SEAM;
                return Build.mix(x, y, z, W1, W2);
            });
            b.box((int) sx, g + 189, (int) sz, (int) sx, g + 190, (int) sz, "minecraft:end_rod[facing=up]");
            b.tube(new double[][]{{sx, g + 140, sz, 1.4}, {px + Math.cos(a) * 7, g + 146, pz + Math.sin(a) * 7, 1.8}}, (x, y, z) -> W2);
            b.tube(new double[][]{{sx, g + 112, sz, 1.6}, {sx, g + 98, sz, 0.3}}, (x, y, z) -> W3);
            for (int j = 0; j < 2; j++) {
                double pa = a + (j == 0 ? 0.35 : -0.35);
                double qx = px + Math.cos(pa) * 12, qz = pz + Math.sin(pa) * 12;
                b.tube(new double[][]{{qx, g + 132, qz, 1.1}, {qx, g + 118, qz, 0.25}}, (x, y, z) -> W3);
            }
        }
        b.box((int) Math.floor(px), g + TOWER + 1, (int) Math.floor(pz), (int) Math.floor(px), g + TOWER + 3, (int) Math.floor(pz), "minecraft:end_rod[facing=up]");
        // the two great blades either side, sweeping up and inwards over the tower
        for (int s : new int[]{-1, 1}) {
            b.add((int) px - 62, g - 6, (int) pz - 9, (int) px + 62, g + WING, (int) pz + 9, (x, y, z) -> {
                double u = (x + 0.5 - px) * s, up = y - g;
                if (up < -6 || up > WING) return null;
                double tt = Math.max(0, up) / WING;
                double xo = 47 + 11 * Math.sin(Math.PI * tt * 0.8) - 44 * tt * tt * tt;
                double w = 10.5 * (1 - tt) + 2.2;
                double xi = xo - w;
                if (u < xi || u > xo) return null;
                double half = 6.5 * (1 - 0.65 * tt) + 0.6;
                double zz = Math.abs(z + 0.5 - pz);
                if (zz > half) return null;
                if (up < 0) return "minecraft:sandstone";
                if (u > xo - 1.3) return W1;
                int yy = (int) up;
                if (yy % 11 == 0) return SEAM;
                if (zz > half - 1.1 && Math.floorMod((int) Math.floor(u * 1.0), 6) == 0) return SEAM;
                return Build.mix(x, y, z, W1, W2, W1, W3);
            });
        }
        // a sand-swept court round the foot, with lamps
        for (int a = 0; a < 12; a++) {
            double an = a * Math.PI / 6 + 0.13;
            k.lampAt((int) Math.round(px + Math.cos(an) * 44), k.ground(px + Math.cos(an) * 44, pz + Math.sin(an) * 44) + 1, (int) Math.round(pz + Math.sin(an) * 44));
        }
    }

    // ------------------------------------------------------------------ the shrine of the Evil Sealing Stone

    void shrine(double px, double pz) {
        int g = k.ground(px, pz) + 1;
        int cx = (int) px, cz = (int) pz;
        b.add(cx - 18, g - 4, cz - 18, cx + 18, g - 1, cz + 18, (x, y, z) -> Math.hypot(x - cx, z - cz) <= 17.5 ? (y == g - 1 ? Build.mix(x, y, z, "minecraft:polished_blackstone_bricks", "minecraft:cracked_polished_blackstone_bricks", "minecraft:polished_blackstone") : "minecraft:blackstone") : null);
        // eight pillars with chains running to the stone
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int x = (int) Math.round(cx + Math.cos(a) * 14), z = (int) Math.round(cz + Math.sin(a) * 14);
            b.box(x - 1, g, z - 1, x + 1, g + 9, z + 1, "minecraft:polished_blackstone_bricks");
            b.box(x - 1, g + 10, z - 1, x + 1, g + 10, z + 1, "minecraft:chiseled_polished_blackstone");
            b.box(x, g + 11, z, x, g + 11, z, "minecraft:soul_lantern[hanging=false]");
            double ex = cx + Math.cos(a) * 3, ez = cz + Math.sin(a) * 3;
            int steps = 22;
            for (int sIdx = 0; sIdx <= steps; sIdx++) {
                double tt = sIdx / (double) steps;
                int qx = (int) Math.round(x + (ex - x) * tt), qz = (int) Math.round(z + (ez - z) * tt);
                int qy = (int) Math.round(g + 8 - 3 * Math.sin(Math.PI * tt));
                b.box(qx, qy, qz, qx, qy, qz, "minecraft:iron_chain[axis=" + (Math.abs(Math.cos(a)) > 0.7 ? "x" : Math.abs(Math.sin(a)) > 0.7 ? "z" : "y") + "]");
            }
        }
        // the Sealing Stone itself: a black monolith seamed with violet
        b.add(cx - 3, g, cz - 3, cx + 3, g + 12, cz + 3, (x, y, z) -> {
            double d = Math.hypot(x - cx, z - cz), up = y - g;
            double rad = 3.2 - up * 0.12;
            if (d > rad) return null;
            return Build.hash(x, y, z) % 7 == 0 ? "minecraft:crying_obsidian" : "minecraft:obsidian";
        });
        b.ring(cx + 0.5, cz + 0.5, g - 1, g - 1, 5, 6.5, (x, y, z) -> "minecraft:soul_soil");
        b.ring(cx + 0.5, cz + 0.5, g, g, 5, 6.5, (x, y, z) -> Build.hash(x, 1, z) % 3 == 0 ? "minecraft:soul_fire" : null);
    }
}
