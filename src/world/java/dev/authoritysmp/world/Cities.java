package dev.authoritysmp.world;

import java.util.Random;

import static dev.authoritysmp.world.Sites.*;

/**
 * The other nations' great places: Lupugana, the Vollachian Empire's capital, around the Crystal Palace (built from
 * magic crystal, "the most beautiful castle in the world") with its reservoir and dam to the north; a Kararagi trade
 * city of bazaars and domes; Ginunhive, the gladiators' island with its colosseum in Lake Violane; and Mirula, the
 * last town before the Augria Sand Dunes.
 */
final class Cities {
    final Kit k;
    final Build b;
    final Random r = new Random(8_0808);

    Cities(Kit k) { this.k = k; this.b = k.b; }

    void build() {
        lupugana();
        kararagi();
        ginunhive();
        mirula();
    }

    // ------------------------------------------------------------------ Lupugana

    static final Kit.Style VOLL = new Kit.Style("minecraft:white_terracotta", "minecraft:stripped_crimson_stem", "red_nether_brick", "minecraft:red_nether_bricks",
            "minecraft:crimson_planks", "minecraft:glass_pane", "crimson", "minecraft:deepslate_bricks");
    static final Kit.Style VOLL2 = new Kit.Style("minecraft:packed_mud", "minecraft:stripped_dark_oak_log", "deepslate_tile", "minecraft:deepslate_tiles",
            "minecraft:dark_oak_planks", "minecraft:glass_pane", "dark_oak", "minecraft:deepslate_bricks");

    void lupugana() {
        int cx = (int) LUP_X, cz = (int) LUP_Z, R = (int) LUP_R;
        b.surface(cx - R, cz - R, cx + R, cz + R, (x, z) -> {
            double dx = x - cx, dz = z - cz, d = Math.hypot(dx, dz);
            if (d > R) return null;
            if (Math.abs(dx) < 6 || Math.abs(dz) < 6 || Math.abs(d - 140) < 3 || Math.abs(d - 95) < 3)
                return Build.mix(x, 1, z, "minecraft:deepslate_bricks", "minecraft:polished_deepslate", "minecraft:deepslate_tiles");
            if (d < 70) return Build.mix(x, 2, z, "minecraft:polished_blackstone_bricks", "minecraft:polished_deepslate");
            return Build.mix(x, 3, z, "minecraft:grass_block", "minecraft:packed_mud", "minecraft:grass_block");
        });
        // the walls
        b.ring(cx + 0.5, cz + 0.5, 66, 72 + 20, R - 5, R, (x, y, z) -> {
            double dx = x - cx, dz = z - cz;
            if ((Math.abs(dx) < 5 || Math.abs(dz) < 5) && y > 72 && y < 82) return "minecraft:air";
            if (y == 92) return Build.hash(x, 0, z) % 2 == 0 ? "minecraft:deepslate_bricks" : null;
            if (y == 91) return "minecraft:polished_blackstone";
            return Build.mix(x, y, z, "minecraft:deepslate_bricks", "minecraft:deepslate_bricks", "minecraft:cracked_deepslate_bricks");
        });
        for (int a = 0; a < 360; a += 20) {
            double rad = Math.toRadians(a);
            k.tower(cx + Math.cos(rad) * (R - 3), cz + Math.sin(rad) * (R - 3), 6, 73, 26, "minecraft:deepslate_bricks", "minecraft:polished_blackstone", "minecraft:red_nether_bricks", 11);
        }
        // the city: rings of houses
        for (double rr : new double[]{105, 120, 152, 168, 186, 202}) {
            double ang = r.nextDouble() * 0.05;
            while (ang < Math.PI * 2) {
                int w = 7 + r.nextInt(4), d = 6 + r.nextInt(3);
                double px = cx + Math.cos(ang) * rr, pz = cz + Math.sin(ang) * rr;
                boolean tx = Math.abs(Math.sin(ang)) > 0.7071;
                int hw = tx ? w : d, hd = tx ? d : w;
                if (Math.abs(px - cx) > 6 + Math.max(w, d) && Math.abs(pz - cz) > 6 + Math.max(w, d)) {
                    double ox = Math.cos(ang), oz = Math.sin(ang);
                    boolean out = rr == 105 || rr == 152 || rr == 186;
                    if (!out) { ox = -ox; oz = -oz; }
                    String front = Math.abs(ox) > Math.abs(oz) ? (ox > 0 ? "east" : "west") : (oz > 0 ? "south" : "north");
                    int x0 = (int) Math.round(px - hw / 2.0), z0 = (int) Math.round(pz - hd / 2.0);
                    k.house(x0, z0, x0 + hw - 1, z0 + hd - 1, 2 + r.nextInt(2), r.nextBoolean() ? VOLL : VOLL2, tx, front, r.nextLong());
                }
                ang += (Math.max(w, d) + 2) / rr;
            }
        }
        for (double a = 0; a < Math.PI * 2; a += 15 / 140.0) {
            int x = (int) Math.round(cx + Math.cos(a) * 137), z = (int) Math.round(cz + Math.sin(a) * 137);
            if (Math.abs(x - cx) > 8 && Math.abs(z - cz) > 8) k.lamp(x, z);
        }
        crystalPalace(cx, cz);
        // the dam holding the reservoir north of the city
        b.add((int) RES_X - 175, 50, (int) RES_Z, (int) RES_X + 175, 78, (int) RES_Z + 100, (x, y, z) -> {
            double rd = Math.hypot((x - RES_X) / 170, (z - RES_Z) / 85);
            if (z < RES_Z + 20 || rd < 0.985 || rd > 1.06) return null;
            if (y == 78) return Build.hash(x, 0, z) % 2 == 0 ? "minecraft:stone_bricks" : null;
            if (y == 77) return "minecraft:polished_andesite";
            return Build.mix(x, y, z, "minecraft:stone_bricks", "minecraft:stone_bricks", "minecraft:mossy_stone_bricks");
        });
    }

    /** the Crystal Palace: a white hall crowned by a cluster of crystal spires that glow violet from within */
    void crystalPalace(int cx, int cz) {
        int y = 77;
        b.box(cx - 30, y - 1, cz - 22, cx + 30, y - 1, cz + 22, "minecraft:polished_blackstone_bricks");
        Kit.Style hall = new Kit.Style("minecraft:calcite", "minecraft:smooth_quartz", "quartz", "minecraft:quartz_block",
                "minecraft:polished_diorite", "minecraft:purple_stained_glass_pane", "warped", "minecraft:polished_blackstone_bricks");
        k.house(cx - 26, cz - 18, cx + 26, cz + 18, 3, hall, true, "south", 77);
        // crystal spires: hexagonal-ish prisms with pointed tips, the tallest in the middle
        double[][] spires = {{0, 0, 9, 96}, {-14, -6, 5, 62}, {14, -6, 5, 64}, {-14, 8, 5, 58}, {14, 8, 5, 60}, {0, -14, 4.5, 54}, {0, 14, 4.5, 50},
                {-24, 0, 4, 44}, {24, 0, 4, 46}, {-7, -9, 3.5, 74}, {7, 9, 3.5, 72}, {7, -9, 3, 68}, {-7, 9, 3, 66}};
        for (double[] s : spires) {
            double sx = cx + s[0] + 0.5, sz = cz + s[1] + 0.5, rr = s[2];
            int h = (int) s[3];
            b.add((int) Math.floor(sx - rr - 1), y, (int) Math.floor(sz - rr - 1), (int) Math.ceil(sx + rr + 1), y + h, (int) Math.ceil(sz + rr + 1), (x, yy, z) -> {
                double dx = x + 0.5 - sx, dz = z + 0.5 - sz, up = yy - y;
                double ang = Math.atan2(dz, dx);
                double hex = Math.cos(Math.PI / 6) / Math.cos(((ang % (Math.PI / 3)) + Math.PI / 3) % (Math.PI / 3) - Math.PI / 6);
                double tip = h * 0.78;
                double rad = rr * hex * (up < tip ? 1 : 1 - (up - tip) / (h - tip));
                double d = Math.hypot(dx, dz);
                if (d > rad) return null;
                if (d < rad - 1.6 && up < tip - 2) return up % 12 == 6 ? "minecraft:sea_lantern" : "minecraft:air";
                int hsh = Build.hash(x, yy, z) % 10;
                if (up % 9 == 0 && up < tip) return "minecraft:quartz_block";
                return hsh < 4 ? "minecraft:purple_stained_glass" : hsh < 6 ? "minecraft:magenta_stained_glass" : hsh < 8 ? "minecraft:amethyst_block" : "minecraft:white_stained_glass";
            });
        }
        // the palace precinct: an inner wall of white stone with crystal-topped towers and four gates
        b.ring(cx + 0.5, cz + 0.5, 76, 84, 64, 67, (x, yy, z) -> {
            if ((Math.abs(x - cx) < 4 || Math.abs(z - cz) < 4) && yy < 82) return "minecraft:air";
            if (yy == 84) return Build.hash(x, 0, z) % 2 == 0 ? "minecraft:quartz_bricks" : null;
            return yy == 83 ? "minecraft:smooth_quartz" : Build.mix(x, yy, z, "minecraft:calcite", "minecraft:quartz_bricks");
        });
        for (int a = 22; a < 360; a += 45) {
            double rad = Math.toRadians(a);
            double tx = cx + Math.cos(rad) * 65.5, tz = cz + Math.sin(rad) * 65.5;
            k.tower(tx, tz, 4, 77, 14, "minecraft:calcite", "minecraft:smooth_quartz", null, 0);
            b.add((int) tx - 3, 93, (int) tz - 3, (int) tx + 3, 106, (int) tz + 3, (x, yy, z) -> {
                double d = Math.hypot(x + 0.5 - tx, z + 0.5 - tz), rr = 2.6 * (1 - (yy - 93) / 14.0);
                return d <= rr ? (Build.hash(x, yy, z) % 3 == 0 ? "minecraft:amethyst_block" : "minecraft:purple_stained_glass") : null;
            });
        }
        // amethyst gardens and glowing crystals round the palace
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI * 2 / 24;
            int x = (int) Math.round(cx + Math.cos(a) * 52), z = (int) Math.round(cz + Math.sin(a) * 52);
            int g = k.ground(x, z) + 1;
            b.box(x, g, z, x, g + 1, z, "minecraft:amethyst_block");
            b.box(x, g + 2, z, x, g + 2, z, "minecraft:amethyst_cluster[facing=up]");
        }
    }

    // ------------------------------------------------------------------ a Kararagi trade city

    static final Kit.Style KAR = new Kit.Style("minecraft:smooth_sandstone", "minecraft:cut_sandstone", "mud_brick", "minecraft:mud_bricks",
            "minecraft:acacia_planks", "minecraft:glass_pane", "acacia", "minecraft:sandstone");
    static final Kit.Style KAR2 = new Kit.Style("minecraft:orange_terracotta", "minecraft:smooth_sandstone", "acacia", "minecraft:acacia_planks",
            "minecraft:acacia_planks", "minecraft:glass_pane", "acacia", "minecraft:sandstone");

    void kararagi() {
        int cx = (int) KAR_X, cz = (int) KAR_Z, R = 165;
        b.surface(cx - R, cz - R, cx + R, cz + R, (x, z) -> {
            if (Math.hypot(x - cx, z - cz) > R) return null;
            int mx = Math.floorMod(x - cx, 24), mz = Math.floorMod(z - cz, 24);
            if (mx < 4 || mz < 4) return Build.mix(x, 1, z, "minecraft:smooth_sandstone", "minecraft:sandstone", "minecraft:cut_sandstone", "minecraft:packed_mud");
            return Build.mix(x, 2, z, "minecraft:grass_block", "minecraft:coarse_dirt", "minecraft:grass_block");
        });
        b.ring(cx + 0.5, cz + 0.5, 68, 80, R - 3, R, (x, y, z) -> {
            int mx = Math.floorMod(x - cx, 24), mz = Math.floorMod(z - cz, 24);
            if ((mx < 4 || mz < 4) && (Math.abs(x - cx) < 4 || Math.abs(z - cz) < 4) && y > 70 && y < 77) return "minecraft:air";
            if (y == 80) return Build.hash(x, 0, z) % 2 == 0 ? "minecraft:cut_sandstone" : null;
            return y == 79 ? "minecraft:chiseled_sandstone" : "minecraft:sandstone";
        });
        String[] colors = {"red", "orange", "yellow", "cyan", "purple", "lime", "blue"};
        for (int gx = -R; gx < R; gx += 24) for (int gz = -R; gz < R; gz += 24) {
            int x0 = cx + gx + 4, z0 = cz + gz + 4; // a block of 20 x 20 inside the streets
            if (Math.hypot(x0 + 10 - cx, z0 + 10 - cz) > R - 18) continue;
            if (Math.abs(gx + 12) < 24 && Math.abs(gz + 12) < 24) continue; // the central square
            if (Math.floorMod(gx * 3 + gz, 7) == 0) {
                // a bazaar block: rows of stalls
                for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) k.stall(x0 + 1 + i * 6, z0 + 1 + j * 6, 71, true, colors[r.nextInt(colors.length)]);
                continue;
            }
            for (int[] q : new int[][]{{0, 0}, {10, 0}, {0, 10}, {10, 10}}) {
                int w = 7 + r.nextInt(3), d = 7 + r.nextInt(3);
                int hx = x0 + q[0], hz = z0 + q[1];
                String front = q[1] == 0 ? "north" : "south";
                k.house(hx, hz, hx + w - 1, hz + d - 1, 1 + r.nextInt(3), r.nextBoolean() ? KAR : KAR2, r.nextBoolean(), front, r.nextLong());
            }
        }
        // the trade hall in the central square, under a great dome
        int y = k.house(cx - 12, cz - 12, cx + 12, cz + 12, 2, KAR, true, "south", 66);
        b.dome(cx + 0.5, cz + 0.5, y + 8, 11, 11, "minecraft:orange_terracotta");
        b.dome(cx + 0.5, cz + 0.5, y + 19, 2, 4, "minecraft:gold_block");
        for (int[] c : new int[][]{{-15, -15}, {15, -15}, {-15, 15}, {15, 15}}) {
            k.tower(cx + c[0] + 0.5, cz + c[1] + 0.5, 2.5, 71, 26, "minecraft:smooth_sandstone", "minecraft:cut_sandstone", null, 0);
            b.dome(cx + c[0] + 0.5, cz + c[1] + 0.5, 98, 3, 4, "minecraft:orange_terracotta");
        }
        for (int i = 0; i < 30; i++) {
            int x = cx - R + 10 + r.nextInt(2 * R - 20), z = cz - R + 10 + r.nextInt(2 * R - 20);
            if (Math.hypot(x - cx, z - cz) < R - 12 && (Math.floorMod(x - cx, 24) == 2 || Math.floorMod(z - cz, 24) == 2)) k.lamp(x, z);
        }
    }

    // ------------------------------------------------------------------ Ginunhive

    void ginunhive() {
        int cx = (int) GIN_X, cz = (int) GIN_Z, y = 68;
        double ax = 46, az = 36;
        b.add(cx - 48, 60, cz - 38, cx + 48, y + 26, cz + 38, (x, yy, z) -> {
            double e = Math.hypot((x + 0.5 - cx) / ax, (z + 0.5 - cz) / az);
            if (e > 1) return null;
            int up = yy - y;
            double depth = (1 - e) * ax; // blocks in from the outer wall
            if (up < 0) return "minecraft:stone_bricks";
            if (depth < 3) {
                // the outer wall: three tiers of arches
                int tier = up / 8, ly = up % 8;
                double ang = Math.atan2((z + 0.5 - cz) / az, (x + 0.5 - cx) / ax);
                double seg = (ang + Math.PI) / (Math.PI * 2) * 64, m = seg - Math.floor(seg);
                if (up > 24) return up == 25 && Build.hash(x, 0, z) % 2 == 0 ? "minecraft:mossy_stone_bricks" : null;
                if (depth > 1 && ly >= 1 && ly <= 5 && m > 0.25 && m < 0.75 && tier < 3) return "minecraft:air";
                return ly == 7 ? "minecraft:polished_andesite" : Build.mix(x, yy, z, "minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks", "minecraft:andesite");
            }
            // the stands step down towards the arena
            double seatTop = 24 - (depth - 3) * 0.9;
            if (depth < 24) {
                if (up <= seatTop) return up >= seatTop - 1 ? Build.mix(x, yy, z, "minecraft:stone_brick_slab[type=bottom]", "minecraft:smooth_stone") : "minecraft:stone_bricks";
                return "minecraft:air";
            }
            // the arena floor and its pit wall
            if (depth < 25.5) return up < 4 ? "minecraft:polished_blackstone_bricks" : up == 4 ? "minecraft:iron_bars" : "minecraft:air";
            if (up == 0) return Build.mix(x, yy, z, "minecraft:sand", "minecraft:sand", "minecraft:coarse_dirt", "minecraft:red_sand");
            return "minecraft:air";
        });
        for (int s : new int[]{-1, 1}) {
            b.box(cx + s * 46, y, cz - 3, cx + s * 47, y + 6, cz + 3, "minecraft:air");
            b.box(cx + s * 46, y + 7, cz - 4, cx + s * 47, y + 7, cz + 4, "minecraft:polished_blackstone_bricks");
        }
        // torches round the rim
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI * 2 / 32;
            b.box((int) Math.round(cx + Math.cos(a) * (ax - 1)), y + 25, (int) Math.round(cz + Math.sin(a) * (az - 1)),
                    (int) Math.round(cx + Math.cos(a) * (ax - 1)), y + 25, (int) Math.round(cz + Math.sin(a) * (az - 1)), "minecraft:soul_lantern[hanging=false]");
        }
        // the gladiators' barracks and a dock
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 0.15 + i * 0.32;
            int hx = (int) Math.round(cx + Math.cos(a) * 75), hz = (int) Math.round(cz + Math.sin(a) * 75);
            k.house(hx - 4, hz - 3, hx + 4, hz + 3, 1, Kit.SLUM2, true, "north", r.nextLong());
        }
        b.box(cx - 2, Terrain.SEA, cz - (int) GIN_ISLE - 26, cx + 2, Terrain.SEA, cz - (int) GIN_ISLE + 6, "minecraft:spruce_planks");
        for (int z = cz - (int) GIN_ISLE - 26; z < cz - (int) GIN_ISLE + 6; z += 5) for (int s : new int[]{-2, 2})
            b.box(cx + s, Terrain.SEA - 6, z, cx + s, Terrain.SEA + 1, z, "minecraft:spruce_log");
    }

    // ------------------------------------------------------------------ Mirula

    static final Kit.Style SAND = new Kit.Style("minecraft:smooth_sandstone", "minecraft:cut_sandstone", "sandstone", "minecraft:cut_sandstone",
            "minecraft:sandstone", "minecraft:air", "jungle", "minecraft:sandstone");

    void mirula() {
        int cx = (int) MIR_X, cz = (int) MIR_Z, y = 74;
        // the oasis pool with palms
        b.add(cx - 14, y - 4, cz - 10, cx + 14, y - 1, cz + 10, (x, yy, z) -> Math.hypot((x - cx) / 13.0, (z - cz) / 9.0) <= 1 ? (yy == y - 4 ? "minecraft:sand" : "minecraft:water") : null);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.3;
            int px = (int) Math.round(cx + Math.cos(a) * 17), pz = (int) Math.round(cz + Math.sin(a) * 13);
            int g = k.ground(px, pz) + 1, h = 6 + i % 3;
            b.box(px, g, pz, px, g + h, pz, "minecraft:jungle_log");
            b.add(px - 3, g + h, pz - 3, px + 3, g + h + 1, pz + 3, (x, yy, z) -> {
                int dx = Math.abs(x - px), dz = Math.abs(z - pz);
                if (yy == g + h + 1) return dx + dz <= 1 ? "~minecraft:jungle_leaves[persistent=true]" : null;
                return (dx == 0 || dz == 0 || dx == dz) && dx + dz > 0 ? "~minecraft:jungle_leaves[persistent=true]" : null;
            });
        }
        b.surface(cx - 90, cz - 90, cx + 90, cz + 90, (x, z) -> {
            double d = Math.hypot(x - cx, z - cz);
            if (d > 90) return null;
            if (Math.abs(x - cx) < 3 || Math.abs(z - cz) < 3) return Build.mix(x, 1, z, "minecraft:smooth_sandstone", "minecraft:sandstone");
            return Build.mix(x, 2, z, "minecraft:sand", "minecraft:sand", "minecraft:sandstone");
        });
        for (int i = 0; i < 22; i++) {
            double a = i * Math.PI * 2 / 22 + r.nextDouble() * 0.1, rr = 34 + r.nextDouble() * 44;
            int hx = (int) Math.round(cx + Math.cos(a) * rr), hz = (int) Math.round(cz + Math.sin(a) * rr);
            if (Math.abs(hx - cx) < 8 || Math.abs(hz - cz) < 8) continue;
            int w = 6 + r.nextInt(4), d = 6 + r.nextInt(3);
            String front = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? (Math.cos(a) > 0 ? "west" : "east") : (Math.sin(a) > 0 ? "north" : "south");
            k.house(hx - w / 2, hz - d / 2, hx - w / 2 + w - 1, hz - d / 2 + d - 1, 1 + r.nextInt(2), SAND, r.nextBoolean(), front, r.nextLong());
        }
        for (int i = 0; i < 5; i++) k.stall(cx + 22 + i * 6, cz + 20, y, true, i % 2 == 0 ? "orange" : "red");
        b.ring(cx + 0.5, cz + 0.5, y - 1, y + 4, 92, 94, (x, yy, z) -> (Math.abs(x - cx) < 4 || Math.abs(z - cz) < 4) && yy >= y ? null : "minecraft:sandstone");
    }
}
