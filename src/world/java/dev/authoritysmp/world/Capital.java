package dev.authoritysmp.world;

import java.util.Random;

import static dev.authoritysmp.world.Sites.*;

/**
 * The Royal Capital of Lugunica: a great round city behind high walls, built in five layers. From the gates, the
 * main streets climb past the slums and commoners' houses, the commercial district and its fountain market, the
 * nobles' mansions and gardens, then the castle grounds (knights' garrison, the Prison Tower, the Royal Magic
 * Research Institute, the kingdom cemetery) to Lugunica Castle on top.
 */
final class Capital {
    final Kit k;
    final Build b;
    final Random r = new Random(17_2026);
    final int cx = (int) CAP_X, cz = (int) CAP_Z;

    static final String WHITE = "minecraft:calcite", QUARTZ = "minecraft:quartz_bricks", SMOOTH = "minecraft:smooth_quartz",
            ROOF = "minecraft:blue_terracotta", ROOF2 = "minecraft:light_blue_terracotta", STONE = "minecraft:stone_bricks",
            TRIM = "minecraft:polished_andesite", GOLD = "minecraft:gold_block";

    Capital(Kit k) { this.k = k; this.b = k.b; }

    int y(int layer) { return CAP_BASE + CAP_STEP[layer]; }

    boolean nearAvenue(double x, double z, double pad) { return Math.abs(x - cx) < 6 + pad || Math.abs(z - cz) < 6 + pad; }

    void build() {
        streets();
        layerWalls();
        outerWall();
        houses(0, new double[][]{{186, 1}, {201, -1}, {212, 1}}, 0);
        houses(1, new double[][]{{136, 1}, {151, -1}, {163, 1}}, 1);
        nobles();
        market();
        castleGrounds();
        castle();
    }

    // ------------------------------------------------------------------ streets and surfaces

    void streets() {
        int R = (int) CAP_R;
        b.surface(cx - R, cz - R, cx + R, cz + R, (x, z) -> {
            double dx = x - cx, dz = z - cz, d = Math.hypot(dx, dz);
            if (d > CAP_R) return null;
            int layer = capLayer(x, z);
            if (Math.abs(dx) < 6 || Math.abs(dz) < 6) return Build.mix(x, 1, z, "minecraft:stone_bricks", "minecraft:polished_andesite", "minecraft:stone_bricks", "minecraft:cracked_stone_bricks");
            for (double s : new double[]{193.5, 219.5, 143.5, 106, 65}) if (Math.abs(d - s) < 2.6)
                return layer == 0 && slum(x, z) ? Build.mix(x, 2, z, "minecraft:dirt_path", "minecraft:coarse_dirt", "minecraft:gravel")
                        : Build.mix(x, 2, z, "minecraft:cobblestone", "minecraft:stone", "minecraft:andesite", "minecraft:gravel");
            if (layer == 0 && slum(x, z)) return Build.mix(x, 3, z, "minecraft:coarse_dirt", "minecraft:dirt_path", "minecraft:grass_block", "minecraft:packed_mud");
            if (layer >= 3) return Build.mix(x, 3, z, "minecraft:grass_block", "minecraft:grass_block", "minecraft:moss_block");
            return "minecraft:grass_block";
        });
        // lamps along the main streets
        for (int s = 50; s < CAP_R - 6; s += 14) for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int x = cx + dir[0] * s, z = cz + dir[1] * s;
            k.lamp(x + dir[1] * 7, z + dir[0] * 7);
            k.lamp(x - dir[1] * 7, z - dir[0] * 7);
        }
    }

    boolean slum(double x, double z) {
        double a = Math.toDegrees(Math.atan2(z - cz, x - cx));
        return a > 110 || a < -150; // the south-west and west of the lowest layer
    }

    /** the stone faces between the layers, with a parapet on top (open where the streets climb) */
    void layerWalls() {
        for (int i = 1; i < CAP_RINGS.length; i++) {
            double edge = CAP_RINGS[i];
            int lo = y(i - 1) - 2, hi = y(i);
            int li = i;
            b.ring(cx + 0.5, cz + 0.5, lo, hi + 1, edge - 1.6, edge + 0.4, (x, y, z) -> {
                if (nearAvenue(x, z, 0.5)) return null;
                if (y == hi + 1) return Build.hash(x, 7, z) % 3 == 0 ? null : (li >= 3 ? QUARTZ : STONE);
                if (y == hi) return li >= 3 ? SMOOTH : TRIM;
                return Build.mix(x, y, z, li >= 3 ? QUARTZ : STONE, li >= 3 ? WHITE : "minecraft:mossy_stone_bricks", li >= 3 ? QUARTZ : STONE);
            });
            // a gate arch where each street climbs into the next layer
            for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int gx = cx + (int) Math.round(dir[0] * (edge - 2)), gz = cz + (int) Math.round(dir[1] * (edge - 2));
                int px = dir[1] != 0 ? 1 : 0, pz = dir[0] != 0 ? 1 : 0;
                for (int sgn : new int[]{-1, 1}) {
                    int tx = gx + px * sgn * 7, tz = gz + pz * sgn * 7;
                    b.box(tx - 1, y(i - 1) - 1, tz - 1, tx + 1, hi + 9, tz + 1, i >= 3 ? QUARTZ : STONE);
                    b.box(tx - 1, hi + 10, tz - 1, tx + 1, hi + 10, tz + 1, SMOOTH);
                    b.box(tx, hi + 11, tz, tx, hi + 11, tz, "minecraft:lantern[hanging=false]");
                }
                // the lintel across the street
                b.add(gx - px * 7, hi + 8, gz - pz * 7, gx + px * 7, hi + 9, gz + pz * 7, (x, y, z) -> y == hi + 9 ? SMOOTH : (Math.abs((x - gx) * px + (z - gz) * pz) < 5 && y == hi + 8 ? null : QUARTZ));
            }
        }
    }

    /** the high outer wall with round towers and the four great gates */
    void outerWall() {
        int base = CAP_BASE, top = base + 22;
        b.ring(cx + 0.5, cz + 0.5, base - 6, top + 2, CAP_R - 6, CAP_R, (x, y, z) -> {
            double dx = x - cx, dz = z - cz, d = Math.hypot(dx, dz);
            boolean gate = (Math.abs(dx) < 5 || Math.abs(dz) < 5) && y <= base + 11 && y > base;
            if (gate) {
                double off = Math.min(Math.abs(dx), Math.abs(dz));
                if (y <= base + 8 || off * off + (y - base - 8) * (y - base - 8) * 4 < 25) return "minecraft:air";
            }
            if (y == top + 1 || y == top + 2) {
                if (d > CAP_R - 1.2 || d < CAP_R - 4.8) {
                    double ang = Math.atan2(dz, dx) * CAP_R;
                    return Math.floorMod((int) Math.floor(ang / 2), 2) == 0 ? STONE : null;
                }
                return null;
            }
            if (y == top) return TRIM;
            if ((y - base) % 9 == 0) return TRIM;
            return Build.mix(x, y, z, STONE, STONE, STONE, "minecraft:cracked_stone_bricks", "minecraft:mossy_stone_bricks");
        });
        for (int a = 0; a < 360; a += 15) {
            if (a % 90 == 0) continue;
            double rad = Math.toRadians(a);
            k.tower(cx + Math.cos(rad) * (CAP_R - 3), cz + Math.sin(rad) * (CAP_R - 3), 6, base, 30, STONE, TRIM, ROOF, 14);
        }
        // gatehouses: twin towers either side of each gate
        for (int a = 0; a < 360; a += 90) {
            double rad = Math.toRadians(a), px = -Math.sin(rad), pz = Math.cos(rad);
            for (int s : new int[]{-1, 1}) {
                double tx = cx + Math.cos(rad) * (CAP_R - 2) + px * s * 10, tz = cz + Math.sin(rad) * (CAP_R - 2) + pz * s * 10;
                k.tower(tx, tz, 6.5, base, 36, QUARTZ, SMOOTH, ROOF, 18);
                b.box((int) tx, base + 36 + 19, (int) tz, (int) tx, base + 36 + 20, (int) tz, GOLD);
            }
        }
    }

    // ------------------------------------------------------------------ houses

    /** rows of houses round a layer: {radius, facing (+1 outwards, -1 inwards)} */
    void houses(int layer, double[][] rows, int district) {
        for (double[] row : rows) {
            double rr = row[0];
            double ang = r.nextDouble() * 0.04;
            while (ang < Math.PI * 2) {
                boolean poor = layer == 0 && slum(cx + Math.cos(ang) * rr, cz + Math.sin(ang) * rr);
                int w = poor ? 5 + r.nextInt(3) : district == 1 ? 8 + r.nextInt(4) : 7 + r.nextInt(3);
                int d = poor ? 5 + r.nextInt(2) : district == 1 ? 7 + r.nextInt(3) : 6 + r.nextInt(3);
                double px = cx + Math.cos(ang) * rr, pz = cz + Math.sin(ang) * rr;
                double step = (Math.max(w, d) + 2 + r.nextInt(2)) / rr;
                boolean tangentX = Math.abs(Math.sin(ang)) > 0.7071;
                int hw = tangentX ? w : d, hd = tangentX ? d : w;
                int x0 = (int) Math.round(px - hw / 2.0), z0 = (int) Math.round(pz - hd / 2.0);
                if (!nearAvenue(px, pz, Math.max(w, d) / 2.0 + 2) && !inMarket(px, pz, 6)) {
                    double ox = Math.cos(ang) * row[1], oz = Math.sin(ang) * row[1];
                    String front = Math.abs(ox) > Math.abs(oz) ? (ox > 0 ? "east" : "west") : (oz > 0 ? "south" : "north");
                    Kit.Style s;
                    int floors;
                    if (poor) { s = r.nextBoolean() ? Kit.SLUM : Kit.SLUM2; floors = 1; }
                    else if (district == 1) { s = r.nextBoolean() ? Kit.MERCHANT : Kit.MERCHANT2; floors = 2 + r.nextInt(2); }
                    else { s = r.nextBoolean() ? Kit.COMMONER : Kit.COMMONER2; floors = 1 + r.nextInt(2); }
                    k.house(x0, z0, x0 + hw - 1, z0 + hd - 1, floors, s, tangentX, front, r.nextLong());
                    if (poor && r.nextInt(3) == 0) {
                        // lean-to and junk round the slum shacks
                        int sx = x0 + hw, sz = z0;
                        int g = k.ground(sx, sz) + 1;
                        b.box(sx, g, sz, sx + 1, g, sz + 1, Build.mix(sx, g, sz, "minecraft:barrel[facing=up]", "minecraft:hay_block", "minecraft:composter"));
                    }
                }
                ang += step;
            }
        }
        // lamps along the ring streets
        double[] streets = layer == 0 ? new double[]{193.5, 219.5} : new double[]{143.5};
        for (double s : streets) for (double a = 0; a < Math.PI * 2; a += 18 / s) {
            int x = (int) Math.round(cx + Math.cos(a) * (s + 3)), z = (int) Math.round(cz + Math.sin(a) * (s + 3));
            if (!nearAvenue(x, z, 2) && !(layer == 0 && slum(x, z) && Build.hash(x, 1, z) % 2 == 0)) k.lamp(x, z);
        }
    }

    // ------------------------------------------------------------------ the commercial district's fountain market

    final int mx = (int) CAP_X + 26, mz = (int) CAP_Z + 152;

    boolean inMarket(double x, double z, double pad) { return Math.hypot(x - mx, z - mz) < 18 + pad; }

    void market() {
        int y = y(1) + 1;
        b.surface(mx - 18, mz - 18, mx + 18, mz + 18, (x, z) -> {
            double d = Math.hypot(x - mx, z - mz);
            if (d > 18) return null;
            return ((int) Math.floor(d) % 4 == 0) ? "minecraft:polished_andesite" : Build.mix(x, 5, z, "minecraft:smooth_stone", "minecraft:stone_bricks");
        });
        k.fountain(mx, mz, y, 5, "minecraft:polished_diorite");
        String[] colors = {"red", "yellow", "blue", "lime", "orange", "purple", "cyan", "magenta"};
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.2;
            int sx = (int) Math.round(mx + Math.cos(a) * 12) - 2, sz = (int) Math.round(mz + Math.sin(a) * 12) - 1;
            k.stall(sx, sz, y, Math.abs(Math.sin(a)) > 0.7, colors[i]);
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            k.lampAt((int) Math.round(mx + Math.cos(a) * 16), y, (int) Math.round(mz + Math.sin(a) * 16));
        }
    }

    // ------------------------------------------------------------------ the nobles' district

    void nobles() {
        int y = y(2);
        for (int i = 0; i < 18; i++) {
            double a = i * Math.PI * 2 / 18 + 0.17;
            if (Math.abs(Math.sin(a)) < 0.14 || Math.abs(Math.cos(a)) < 0.14) continue;
            double rr = 113;
            int w = 13 + r.nextInt(4), d = 11 + r.nextInt(3);
            double px = cx + Math.cos(a) * rr, pz = cz + Math.sin(a) * rr;
            boolean tx = Math.abs(Math.sin(a)) > 0.7071;
            int hw = tx ? w : d, hd = tx ? d : w;
            int x0 = (int) Math.round(px - hw / 2.0), z0 = (int) Math.round(pz - hd / 2.0);
            String front = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? (Math.cos(a) > 0 ? "west" : "east") : (Math.sin(a) > 0 ? "north" : "south");
            // a hedged garden round each mansion
            int gx0 = x0 - 4, gz0 = z0 - 4, gx1 = x0 + hw + 3, gz1 = z0 + hd + 3;
            b.add(gx0, y + 1, gz0, gx1, y + 2, gz1, (x, yy, z) -> (x == gx0 || x == gx1 || z == gz0 || z == gz1)
                    ? (yy == y + 1 ? "~minecraft:oak_leaves[persistent=true]" : (Build.hash(x, 9, z) % 5 == 0 ? "~minecraft:oak_leaves[persistent=true]" : null)) : null);
            b.surface(gx0 + 1, gz0 + 1, gx1 - 1, gz1 - 1, (x, z) -> Build.mix(x, 6, z, "minecraft:grass_block", "minecraft:grass_block", "minecraft:moss_block"));
            b.add(gx0 + 1, y + 1, gz0 + 1, gx1 - 1, y + 1, gz1 - 1, (x, yy, z) -> Build.hash(x, 11, z) % 9 == 0
                    ? "~" + Build.mix(x, 12, z, "minecraft:rose_bush[half=lower]", "minecraft:peony[half=lower]", "minecraft:lily_of_the_valley", "minecraft:allium", "minecraft:azure_bluet") : null);
            k.house(x0, z0, x0 + hw - 1, z0 + hd - 1, 3, r.nextBoolean() ? Kit.NOBLE : Kit.NOBLE2, tx, front, r.nextLong());
            k.tree(gx0 + 2, gz0 + 2, "birch_log", "birch_leaves", 4);
            k.tree(gx1 - 2, gz1 - 2, "oak_log", "oak_leaves", 4);
        }
        for (double a = 0; a < Math.PI * 2; a += 16 / 106.0) {
            int x = (int) Math.round(cx + Math.cos(a) * 103), z = (int) Math.round(cz + Math.sin(a) * 103);
            if (!nearAvenue(x, z, 2)) k.lamp(x, z);
        }
    }

    // ------------------------------------------------------------------ the castle layer's grounds

    void castleGrounds() {
        int y = y(3) + 1;
        // the knights' garrison: a long stone hall with a training yard
        k.house(cx + 52, cz - 30, cx + 78, cz - 19, 2, new Kit.Style(STONE, TRIM, "deepslate_tile", "minecraft:deepslate_tiles",
                "minecraft:spruce_planks", "minecraft:glass_pane", "dark_oak", STONE), true, "south", 11);
        b.surface(cx + 54, cz - 16, cx + 76, cz - 8, (x, z) -> Build.mix(x, 1, z, "minecraft:coarse_dirt", "minecraft:gravel", "minecraft:dirt_path"));
        for (int i = 0; i < 5; i++) b.box(cx + 56 + i * 4, y, cz - 12, cx + 56 + i * 4, y + 1, cz - 12, "minecraft:hay_block");
        // the Prison Tower: tall, dark, few windows
        k.tower(cx - 62, cz - 40, 7, y - 1, 52, "minecraft:deepslate_bricks", "minecraft:polished_deepslate", "minecraft:deepslate_tiles", 16);
        b.box(cx - 62, y + 52 + 17, cz - 40, cx - 62, y + 52 + 18, cz - 40, "minecraft:iron_block");
        // the Royal Magic Research Institute: a domed hall with a glowing crystal
        k.house(cx - 78, cz + 14, cx - 54, cz + 34, 2, new Kit.Style(WHITE, SMOOTH, "dark_prismarine", "minecraft:dark_prismarine",
                "minecraft:purpur_block", "minecraft:purple_stained_glass_pane", "warped", QUARTZ), false, "east", 12);
        b.dome(cx - 66 + 0.5, cz + 24 + 0.5, y + 8, 7, 8, "minecraft:purple_stained_glass");
        b.box(cx - 66, y + 8, cz + 24, cx - 66, y + 12, cz + 24, "minecraft:amethyst_block");
        b.box(cx - 66, y + 13, cz + 24, cx - 66, y + 13, cz + 24, "minecraft:beacon");
        // the kingdom cemetery: rows of grave stones inside a low wall
        int gx0 = cx + 48, gz0 = cz + 26, gx1 = cx + 76, gz1 = cz + 50;
        b.add(gx0, y, gz0, gx1, y, gz1, (x, yy, z) -> (x == gx0 || x == gx1 || z == gz0 || z == gz1) ? (x == gx0 && Math.abs(z - (gz0 + gz1) / 2) < 2 ? null : "minecraft:mossy_cobblestone_wall") : null);
        for (int x = gx0 + 3; x < gx1 - 2; x += 4) for (int z = gz0 + 3; z < gz1 - 2; z += 4) {
            b.box(x, y, z, x, y, z, Build.mix(x, 3, z, "minecraft:mossy_stone_brick_wall", "minecraft:stone_brick_wall", "minecraft:andesite_wall"));
            b.box(x, y - 1, z + 1, x, y - 1, z + 1, "minecraft:coarse_dirt");
        }
        k.tree(gx1 - 3, gz0 + 3, "dark_oak_log", "dark_oak_leaves", 5);
        // trees round the castle layer
        for (int i = 0; i < 14; i++) {
            double a = i * Math.PI * 2 / 14 + 0.11;
            int tx = (int) Math.round(cx + Math.cos(a) * 76), tz = (int) Math.round(cz + Math.sin(a) * 76);
            if (!nearAvenue(tx, tz, 3)) k.tree(tx, tz, "oak_log", "oak_leaves", 5);
        }
    }

    // ------------------------------------------------------------------ Lugunica Castle

    void castle() {
        int y = y(4) + 1;
        // the curtain wall round the top with small towers
        b.ring(cx + 0.5, cz + 0.5, y - 1, y + 9, 41, 44, (x, yy, z) -> {
            double dx = x - cx, dz = z - cz;
            if (Math.abs(dx) < 4 && dz > 0 && yy < y + 6) return "minecraft:air";
            if (yy == y + 9) return Build.hash(x, 0, z) % 2 == 0 ? QUARTZ : null;
            if (yy == y + 8) return SMOOTH;
            return Build.mix(x, yy, z, QUARTZ, WHITE, QUARTZ);
        });
        for (int a = 45; a < 360; a += 90) {
            double rad = Math.toRadians(a);
            k.tower(cx + Math.cos(rad) * 42.5, cz + Math.sin(rad) * 42.5, 4.5, y - 1, 16, WHITE, SMOOTH, ROOF, 10);
        }
        b.surface(cx - 40, cz - 40, cx + 40, cz + 40, (x, z) -> {
            double d = Math.hypot(x - cx, z - cz);
            if (d > 40) return null;
            if (Math.abs(x - cx) < 4 && z > cz) return "minecraft:polished_diorite";
            return Build.mix(x, 2, z, "minecraft:grass_block", "minecraft:grass_block", "minecraft:moss_block");
        });
        // the keep
        int x0 = cx - 17, x1 = cx + 17, z0 = cz - 15, z1 = cz + 15, kh = 34;
        k.foundation(x0, z0, x1, z1, y - 1, QUARTZ);
        b.box(x0, y - 1, z0, x1, y - 1, z1, "minecraft:polished_diorite");
        b.box(x0 + 1, y, z0 + 1, x1 - 1, y + kh, z1 - 1, "minecraft:air");
        b.walls(x0, y, z0, x1, y + kh, z1, (x, yy, z) -> {
            int ly = (yy - y) % 9;
            boolean edge = (x == x0 || x == x1) && (z == z0 || z == z1);
            if (edge || ly == 8) return SMOOTH;
            int along = (x == x0 || x == x1) ? z - z0 : x - x0;
            if (ly >= 2 && ly <= 6 && along % 4 == 2) return ly == 6 ? "minecraft:quartz_bricks" : (x == x0 || x == x1) ? "minecraft:light_blue_stained_glass_pane[north=true,south=true]" : "minecraft:light_blue_stained_glass_pane[east=true,west=true]";
            if (along % 4 == 0) return "minecraft:quartz_pillar";
            return WHITE;
        });
        for (int f = 9; f < kh; f += 9) b.box(x0 + 1, y + f - 1, z0 + 1, x1 - 1, y + f - 1, z1 - 1, "minecraft:polished_diorite");
        // the great doors and a red carpet to them
        b.box(cx - 2, y, z1, cx + 2, y + 6, z1, "minecraft:air");
        b.add(cx - 3, y + 7, z1, cx + 3, y + 8, z1, (x, yy, z) -> GOLD);
        b.box(cx - 1, y - 1, z1 - 20, cx + 1, y - 1, z1, "minecraft:red_wool");
        b.box(cx - 1, y - 1, z1 + 1, cx + 1, y - 1, cz + 40, "minecraft:red_terracotta");
        // a throne at the far end
        b.box(cx - 2, y, z0 + 1, cx + 2, y, z0 + 3, "minecraft:gold_block");
        b.box(cx, y + 1, z0 + 2, cx, y + 1, z0 + 2, "minecraft:quartz_stairs[facing=north]");
        b.box(cx, y + 2, z0 + 1, cx, y + 4, z0 + 1, GOLD);
        // battlements and the roof terrace
        b.box(x0, y + kh + 1, z0, x1, y + kh + 1, z1, SMOOTH);
        b.walls(x0, y + kh + 2, z0, x1, y + kh + 2, z1, (x, yy, z) -> (x + z) % 2 == 0 ? QUARTZ : null);
        // the four corner towers
        for (int[] c : new int[][]{{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}}) {
            k.tower(c[0] + 0.5, c[1] + 0.5, 5.5, y - 1, kh + 16, WHITE, SMOOTH, ROOF, 18);
            b.box(c[0], y + kh + 16 + 19, c[1], c[0], y + kh + 16 + 21, c[1], GOLD);
        }
        // mid-wall turrets on the front
        for (int s : new int[]{-9, 9}) {
            k.tower(cx + s + 0.5, z1 + 0.5, 3.5, y + 12, kh - 4, WHITE, SMOOTH, ROOF2, 10);
        }
        // the great central tower, rising high over the whole capital
        k.tower(cx + 0.5, cz + 0.5, 8.5, y + kh + 1, 46, WHITE, SMOOTH, null, 0);
        k.tower(cx + 0.5, cz + 0.5, 6, y + kh + 47, 16, QUARTZ, SMOOTH, ROOF, 26);
        b.box(cx, y + kh + 47 + 16 + 27, cz, cx, y + kh + 47 + 16 + 31, cz, GOLD);
        b.box(cx, y + kh + 47 + 16 + 32, cz, cx, y + kh + 47 + 16 + 32, cz, "minecraft:lightning_rod");
        // flags round the central tower
        for (int a = 0; a < 360; a += 90) {
            double rad = Math.toRadians(a);
            int fx = (int) Math.round(cx + Math.cos(rad) * 10), fz = (int) Math.round(cz + Math.sin(rad) * 10);
            int fy = y + kh + 47;
            int ox = (int) Math.round(Math.cos(rad)), oz = (int) Math.round(Math.sin(rad));
            b.box(fx, fy, fz, fx, fy + 7, fz, "minecraft:iron_bars");
            b.box(fx + ox, fy + 4, fz + oz, fx + ox * 3, fy + 6, fz + oz * 3, "minecraft:red_wool");
        }
    }
}
