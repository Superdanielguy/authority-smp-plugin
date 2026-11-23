package dev.authoritysmp.world;

import java.util.Random;

import static dev.authoritysmp.world.Sites.*;

/**
 * Priestella, the Water Gate City: a round city out on its lake, cut by canals (a ring canal, four great canals out to
 * the water gates, and a grid of small ones crossed by arched bridges). Bright plastered houses with tiled roofs crowd
 * the walkways; City Hall stands in the middle under its dome and clock tower, the four control towers that work the
 * great water gates rise by each gate, and one quarter was built in the style of the Japanese who came here long ago.
 * A sea wall rings the city; two causeways reach the shore.
 */
final class Priestella {
    final Kit k;
    final Build b;
    final Random r = new Random(5_1500);
    final int cx = (int) PRI_X, cz = (int) PRI_Z;
    static final int Y = Terrain.SEA + 2; // street level (top block)
    final boolean[] used = new boolean[460 * 460];

    static final String[] WALLS = {"minecraft:white_terracotta", "minecraft:yellow_terracotta", "minecraft:orange_terracotta", "minecraft:pink_terracotta",
            "minecraft:light_blue_terracotta", "minecraft:terracotta", "minecraft:smooth_sandstone", "minecraft:calcite"};

    Priestella(Kit k) { this.k = k; this.b = k.b; }

    boolean canal(int x, int z) { return priCanal(x, z) || Math.hypot(x - cx, z - cz) > PRI_R - 2; }

    boolean free(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int i = (x - cx + 230), j = (z - cz + 230);
            if (i < 0 || j < 0 || i >= 460 || j >= 460 || used[i * 460 + j]) return false;
        }
        return true;
    }

    void mark(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int i = (x - cx + 230), j = (z - cz + 230);
            if (i >= 0 && j >= 0 && i < 460 && j < 460) used[i * 460 + j] = true;
        }
    }

    void build() {
        streets();
        seaWall();
        cityHall();
        for (int a = 0; a < 4; a++) controlTower(a);
        causeways();
        japaneseQuarter();
        houses();
        bridges();
    }

    void streets() {
        int R = (int) PRI_R;
        b.surface(cx - R, cz - R, cx + R, cz + R, (x, z) -> {
            if (Math.hypot(x - cx, z - cz) > PRI_R - 2 || priCanal(x, z)) return null;
            boolean edge = priCanal(x + 1, z) || priCanal(x - 1, z) || priCanal(x, z + 1) || priCanal(x, z - 1);
            if (edge) return "minecraft:smooth_stone";
            return Build.mix(x, 4, z, "minecraft:stone_bricks", "minecraft:polished_andesite", "minecraft:smooth_stone", "minecraft:stone_bricks", "minecraft:mossy_stone_bricks");
        });
        // canal sides: stone quays down into the water
        b.add(cx - R, Terrain.SEA - 5, cz - R, cx + R, Y, cz + R, (x, y, z) -> {
            if (!priCanal(x, z) || Math.hypot(x - cx, z - cz) > PRI_R - 3) return null;
            boolean side = !priCanal(x + 1, z) || !priCanal(x - 1, z) || !priCanal(x, z + 1) || !priCanal(x, z - 1);
            if (!side) return null;
            return y >= Terrain.SEA ? null : "minecraft:stone_bricks";
        });
        b.add(cx - R, Y - 6, cz - R, cx + R, Y, cz + R, (x, y, z) -> {
            if (priCanal(x, z) || Math.hypot(x - cx, z - cz) > PRI_R - 2) return null;
            boolean edge = priCanal(x + 1, z) || priCanal(x - 1, z) || priCanal(x, z + 1) || priCanal(x, z - 1);
            return edge && y < Y ? "minecraft:stone_bricks" : null;
        });
        // lamps along the quays
        for (int x = cx - R; x <= cx + R; x += 9) for (int z = cz - R; z <= cz + R; z += 9) {
            int xx = x + Build.hash(x, 1, z) % 3, zz = z + Build.hash(x, 2, z) % 3;
            if (Math.hypot(xx - cx, zz - cz) > PRI_R - 6 || priCanal(xx, zz)) continue;
            boolean edge = priCanal(xx + 1, zz) || priCanal(xx - 1, zz) || priCanal(xx, zz + 1) || priCanal(xx, zz - 1);
            if (edge && free(xx, zz, xx, zz)) { k.lampAt(xx, Y + 1, zz); mark(xx, zz, xx, zz); }
        }
    }

    /** the sea wall round the city, with a water gate where each great canal meets the lake */
    void seaWall() {
        b.ring(cx + 0.5, cz + 0.5, Terrain.SEA - 12, Y + 6, PRI_R - 2, PRI_R + 3, (x, y, z) -> {
            double dx = x - cx, dz = z - cz;
            boolean gate = Math.abs(dx) < 6 || Math.abs(dz) < 6;
            boolean way = Math.abs(dx - dz) < 5 && dx * dz > 0 || Math.abs(dx + dz) < 5 && dx * dz < 0;
            if (gate && y > Terrain.SEA - 6 && y < Y + 5) return y <= Terrain.SEA ? "minecraft:water" : "minecraft:air";
            if (way && y > Y && y < Y + 5) return "minecraft:air";
            if (y == Y + 6) return Build.hash(x, 0, z) % 2 == 0 ? "minecraft:smooth_stone" : null;
            if (y == Y + 5) return "minecraft:smooth_stone";
            return Build.mix(x, y, z, "minecraft:stone_bricks", "minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks");
        });
        // the great water gates: pylons and a raised sluice of iron and chain over each great canal
        for (int a = 0; a < 4; a++) {
            int ux = a == 0 ? 1 : a == 2 ? -1 : 0, uz = a == 1 ? 1 : a == 3 ? -1 : 0;
            int gx = cx + ux * (int) PRI_R, gz = cz + uz * (int) PRI_R;
            int px = uz != 0 ? 1 : 0, pz = ux != 0 ? 1 : 0;
            for (int s : new int[]{-1, 1}) {
                int tx = gx + px * s * 8, tz = gz + pz * s * 8;
                b.box(tx - 2, Terrain.SEA - 10, tz - 2, tx + 2, Y + 22, tz + 2, "minecraft:stone_bricks");
                b.box(tx - 2, Y + 23, tz - 2, tx + 2, Y + 23, tz + 2, "minecraft:polished_andesite");
                b.cone(tx + 0.5, tz + 0.5, Y + 24, 6, 3.4, "minecraft:oxidized_cut_copper");
            }
            b.add(gx - px * 6, Y + 14, gz - pz * 6, gx + px * 6, Y + 18, gz + pz * 6, (x, y, z) -> y == Y + 18 ? "minecraft:polished_andesite" : y == Y + 14 ? "minecraft:iron_bars" : "minecraft:iron_block");
            for (int s : new int[]{-4, 0, 4}) b.box(gx + px * s, Y + 8, gz + pz * s, gx + px * s, Y + 13, gz + pz * s, "minecraft:iron_chain[axis=y]");
        }
    }

    /** City Hall: a big hall with a copper dome and a clock tower */
    void cityHall() {
        int x0 = cx - 16, x1 = cx + 16, z0 = cz - 11, z1 = cz + 11;
        mark(x0 - 3, z0 - 3, x1 + 3, z1 + 3);
        Kit.Style s = new Kit.Style("minecraft:calcite", "minecraft:smooth_quartz", "brick", "minecraft:bricks", "minecraft:polished_diorite",
                "minecraft:glass_pane", "dark_oak", "minecraft:stone_bricks");
        int y = k.house(x0, z0, x1, z1, 3, s, true, "south", 3);
        b.dome(cx + 0.5, cz + 0.5, y + 12, 8, 9, "minecraft:oxidized_copper");
        b.box(cx, y + 21, cz, cx, y + 24, cz, "minecraft:lightning_rod");
        // the clock tower
        k.tower(x1 + 3.5, cz + 0.5, 4, Y + 1, 34, "minecraft:calcite", "minecraft:smooth_quartz", "minecraft:oxidized_cut_copper", 9);
        for (int[] f : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int fx = x1 + 3 + f[0] * 4, fz = cz + f[1] * 4;
            b.box(fx, Y + 28, fz, fx, Y + 30, fz, "minecraft:gold_block");
            b.box(fx, Y + 29, fz, fx, Y + 29, fz, "minecraft:glowstone");
        }
        b.box(x1 + 3, Y + 32, cz, x1 + 3, Y + 32, cz, "minecraft:bell[attachment=ceiling,facing=north]");
        // the square in front with a fountain
        k.fountain(cx, cz + 18, Y + 1, 4, "minecraft:polished_diorite");
        mark(cx - 6, cz + 12, cx + 6, cz + 24);
    }

    /** the control tower that works one great water gate */
    void controlTower(int a) {
        int ux = a == 0 ? 1 : a == 2 ? -1 : 0, uz = a == 1 ? 1 : a == 3 ? -1 : 0;
        int px = uz != 0 ? 1 : 0, pz = ux != 0 ? 1 : 0;
        int tx = cx + ux * 160 + px * 14, tz = cz + uz * 160 + pz * 14;
        mark(tx - 8, tz - 8, tx + 8, tz + 8);
        k.tower(tx + 0.5, tz + 0.5, 6, Y + 1, 58, "minecraft:calcite", "minecraft:smooth_quartz", null, 0);
        k.tower(tx + 0.5, tz + 0.5, 4.5, Y + 60, 10, "minecraft:white_terracotta", "minecraft:smooth_quartz", "minecraft:oxidized_cut_copper", 12);
        b.box(tx, Y + 83, tz, tx, Y + 85, tz, "minecraft:lightning_rod");
        // the control room: a glass band near the top, lit
        b.ring(tx + 0.5, tz + 0.5, Y + 50, Y + 54, 5, 6, (x, y, z) -> y == Y + 50 || y == Y + 54 ? "minecraft:smooth_quartz" : "minecraft:light_blue_stained_glass");
        b.cyl(tx + 0.5, tz + 0.5, Y + 49, Y + 49, 4.8, "minecraft:sea_lantern");
        b.box(tx, Y + 1, tz, tx, Y + 2, tz, "minecraft:air");
    }

    /** two long arched causeways out over the lake to the shore */
    void causeways() {
        for (int[] d : new int[][]{{1, 1}, {-1, -1}}) {
            double ux = d[0] / Math.sqrt(2), uz = d[1] / Math.sqrt(2);
            // out until the shore
            double reach = PRI_LAKE + 20;
            while (reach < PRI_LAKE + 400 && k.t.col(cx + ux * reach, cz + uz * reach).h < Terrain.SEA + 1) reach += 4;
            double ax = cx + ux * (PRI_R - 8), az = cz + uz * (PRI_R - 8), bx = cx + ux * (reach + 6), bz = cz + uz * (reach + 6);
            double len = Math.hypot(bx - ax, bz - az);
            int minX = (int) Math.min(ax, bx) - 6, maxX = (int) Math.max(ax, bx) + 6, minZ = (int) Math.min(az, bz) - 6, maxZ = (int) Math.max(az, bz) + 6;
            b.add(minX, Terrain.SEA - 14, minZ, maxX, Y + 2, maxZ, (x, y, z) -> {
                double qx = x + 0.5 - ax, qz = z + 0.5 - az;
                double along = qx * ux + qz * uz, side = Math.abs(-qx * uz + qz * ux);
                if (along < 0 || along > len || side > 4) return null;
                if (y == Y + 1) return side > 3.2 ? (Math.floorMod((int) along, 4) == 0 ? "minecraft:stone_brick_wall" : null) : null;
                if (y == Y + 2) return side > 3.2 && Math.floorMod((int) along, 16) == 0 ? "minecraft:lantern[hanging=false]" : null;
                if (y == Y) return side > 3.2 ? "minecraft:smooth_stone" : Build.mix(x, y, z, "minecraft:stone_bricks", "minecraft:polished_andesite");
                if (y >= Y - 1) return "minecraft:stone_bricks";
                // piers every 14 blocks with round arches between
                double m = Math.floorMod((int) along, 14);
                double arch = Math.abs(m - 7) / 5.0;
                boolean pier = m < 3 || m > 11;
                if (pier) return "minecraft:stone_bricks";
                return y >= Y - 1 - (int) Math.round(3 * (1 - Math.sqrt(Math.max(0, 1 - arch * arch)))) ? "minecraft:stone_bricks" : null;
            });
        }
    }

    /** the quarter built long ago by people from Japan: cherry wood, dark roofs, a torii and blossoms */
    void japaneseQuarter() {
        int qx = cx - 120, qz = cz + 80;
        Kit.Style s = new Kit.Style("minecraft:white_concrete", "minecraft:stripped_cherry_log", "deepslate_tile", "minecraft:deepslate_tiles",
                "minecraft:bamboo_planks", "minecraft:air", "cherry", "minecraft:stone_bricks");
        for (int i = 0; i < 7; i++) {
            int hx = qx - 24 + r.nextInt(48), hz = qz - 20 + r.nextInt(40);
            int w = 7 + r.nextInt(3), d = 6 + r.nextInt(3);
            if (!placeable(hx, hz, hx + w - 1, hz + d - 1)) continue;
            mark(hx - 1, hz - 1, hx + w, hz + d);
            k.house(hx, hz, hx + w - 1, hz + d - 1, 1 + r.nextInt(2), s, r.nextBoolean(), frontOf(hx, hz, hx + w - 1, hz + d - 1), r.nextLong());
        }
        // a torii gate and cherry trees
        int tx = qx, tz = qz + 24;
        if (placeable(tx - 4, tz, tx + 4, tz)) {
            mark(tx - 4, tz - 1, tx + 4, tz + 1);
            for (int s2 : new int[]{-3, 3}) b.box(tx + s2, Y + 1, tz, tx + s2, Y + 6, tz, "minecraft:red_concrete");
            b.box(tx - 5, Y + 7, tz, tx + 5, Y + 7, tz, "minecraft:black_concrete");
            b.box(tx - 4, Y + 5, tz, tx + 4, Y + 5, tz, "minecraft:red_concrete");
        }
        for (int i = 0; i < 10; i++) {
            int x = qx - 26 + r.nextInt(52), z = qz - 22 + r.nextInt(44);
            if (placeable(x - 2, z - 2, x + 2, z + 2)) {
                mark(x - 1, z - 1, x + 1, z + 1);
                k.tree(x, z, "cherry_log", "cherry_leaves", 4);
            }
        }
    }

    boolean placeable(int x0, int z0, int x1, int z1) {
        if (!free(x0 - 1, z0 - 1, x1 + 1, z1 + 1)) return false;
        for (int x = x0 - 2; x <= x1 + 2; x++) for (int z = z0 - 2; z <= z1 + 2; z++) if (canal(x, z)) return false;
        return true;
    }

    String frontOf(int x0, int z0, int x1, int z1) {
        int mxx = (x0 + x1) / 2, mzz = (z0 + z1) / 2;
        for (int s = 3; s < 10; s++) {
            if (canal(mxx, z1 + s)) return "south";
            if (canal(mxx, z0 - s)) return "north";
            if (canal(x1 + s, mzz)) return "east";
            if (canal(x0 - s, mzz)) return "west";
        }
        return "south";
    }

    /** the houses: packed along the canals wherever there is room, two to four storeys, bright plaster */
    void houses() {
        int R = (int) PRI_R - 8;
        for (int x = cx - R; x < cx + R; x += 3) for (int z = cz - R; z < cz + R; z += 3) {
            int w = 6 + r.nextInt(5), d = 6 + r.nextInt(4);
            int x0 = x + r.nextInt(2), z0 = z + r.nextInt(2);
            if (Math.hypot(x0 + w / 2.0 - cx, z0 + d / 2.0 - cz) > R - 4) continue;
            if (!placeable(x0, z0, x0 + w - 1, z0 + d - 1)) continue;
            mark(x0 - 1, z0 - 1, x0 + w, z0 + d);
            String wall = WALLS[r.nextInt(WALLS.length)];
            String roof = r.nextInt(4) == 0 ? "granite" : "brick";
            Kit.Style s = new Kit.Style(wall, r.nextBoolean() ? "minecraft:smooth_quartz" : "minecraft:stripped_spruce_log", roof,
                    roof.equals("brick") ? "minecraft:bricks" : "minecraft:polished_granite", "minecraft:spruce_planks", "minecraft:glass_pane",
                    r.nextBoolean() ? "spruce" : "dark_oak", "minecraft:stone_bricks");
            k.house(x0, z0, x0 + w - 1, z0 + d - 1, 2 + r.nextInt(3), s, w >= d, frontOf(x0, z0, x0 + w - 1, z0 + d - 1), r.nextLong());
            // flower boxes under some windows
            if (r.nextInt(3) == 0) b.box(x0 + 2, Y + 4, z0 + d, x0 + w - 3, Y + 4, z0 + d, "~minecraft:flowering_azalea_leaves[persistent=true]");
        }
    }

    /** arched bridges over the canals wherever a walkway meets one */
    void bridges() {
        int R = (int) PRI_R - 6;
        for (int x = cx - R; x <= cx + R; x++) for (int z = cz - R; z <= cz + R; z++) {
            if (!priCanal(x, z) || priCanal(x - 1, z) == priCanal(x, z) && priCanal(x, z - 1) == priCanal(x, z)) continue;
            // a canal edge: look across it
            for (int[] dir : new int[][]{{1, 0}, {0, 1}}) {
                if (priCanal(x - dir[0], z - dir[1])) continue;
                int w = 0;
                while (w < 14 && priCanal(x + dir[0] * w, z + dir[1] * w)) w++;
                if (w < 3 || w >= 14) continue;
                int along = dir[0] == 1 ? z : x;
                if (Math.floorMod(along * 7 + (dir[0] == 1 ? x : z), 37) != 0) continue;
                int sx = x - dir[0], sz = z - dir[1];
                int len = w + 1, ww = w;
                int px = dir[1], pz = dir[0];
                b.add(Math.min(sx, sx + dir[0] * len) - px, Y - 1, Math.min(sz, sz + dir[1] * len) - pz,
                        Math.max(sx, sx + dir[0] * len) + px, Y + 4, Math.max(sz, sz + dir[1] * len) + pz, (xx, y, zz) -> {
                            int t = (xx - sx) * dir[0] + (zz - sz) * dir[1];
                            int s2 = (xx - sx) * px + (zz - sz) * pz;
                            if (t < 0 || t > len) return null;
                            double mid = Math.abs(t - len / 2.0) / (len / 2.0);
                            int rise = (int) Math.round(2.4 * (1 - mid * mid));
                            if (y == Y + 1 + rise) return Math.abs(s2) == 1 && ww > 0 ? "minecraft:stone_brick_wall" : null;
                            if (y == Y + rise) return Math.abs(s2) == 1 ? "minecraft:stone_bricks" : "minecraft:polished_andesite";
                            if (y < Y + rise && y >= Y - 1 && (t == 0 || t == len)) return "minecraft:stone_bricks";
                            return null;
                        });
            }
        }
    }
}
