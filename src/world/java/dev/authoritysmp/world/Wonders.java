package dev.authoritysmp.world;

import java.util.Random;

/** Flügel's Tree, towering hundreds of feet over the Lifaus Plains: the one wonder built into the world. */
final class Wonders {
    final Kit k;
    final Build b;
    final Terrain t;

    Wonders(Kit k) { this.k = k; this.b = k.b; this.t = k.t; }

    void build() {
        double[] tree = t.map.points.get("flugel");
        if (tree != null) flugel(tree[0], tree[1]);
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
}
