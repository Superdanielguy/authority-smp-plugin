package dev.authoritysmp.world;

import java.util.Random;

import static dev.authoritysmp.world.Sites.*;

/**
 * The Mathers lands: Roswaal L. Mathers' mansion (a grand U-shaped manor with a formal garden and fountain behind its
 * gates), Arlam Village below it (cottages, a pond with a little bridge, the magic stones that keep the Wolgarm out),
 * and the Sanctuary of Kremaldy hidden in the forest (huts inside a short fence and an old stone gate, the
 * cathedral, Echidna's tomb, and her strange white laboratory).
 */
final class Mathers {
    final Kit k;
    final Build b;
    final Random r = new Random(4_0400);

    Mathers(Kit k) { this.k = k; this.b = k.b; }

    void build() {
        mansion();
        arlam();
        sanctuary();
    }

    static final Kit.Style MANOR = new Kit.Style("minecraft:calcite", "minecraft:stripped_dark_oak_log", "deepslate_tile", "minecraft:deepslate_tiles",
            "minecraft:dark_oak_planks", "minecraft:glass_pane", "dark_oak", "minecraft:polished_andesite");

    void mansion() {
        int cx = (int) ROS_X, cz = (int) ROS_Z, y = ROS_Y + 1;
        // the main block, then the two wings reaching forward (south), towers at their ends
        k.house(cx - 26, cz - 10, cx + 26, cz + 8, 3, MANOR, true, "south", 1);
        k.house(cx - 34, cz - 6, cx - 22, cz + 34, 2, MANOR, false, "east", 2);
        k.house(cx + 22, cz - 6, cx + 34, cz + 34, 2, MANOR, false, "west", 3);
        for (int s : new int[]{-1, 1}) {
            k.tower(cx + s * 28 + 0.5, cz + 37.5, 5, y, 16, "minecraft:calcite", "minecraft:polished_andesite", "minecraft:deepslate_tiles", 12);
            k.tower(cx + s * 26 + 0.5, cz - 10.5, 4, y, 18, "minecraft:calcite", "minecraft:polished_andesite", "minecraft:deepslate_tiles", 11);
        }
        // the entrance: a pediment and pillars over the front door
        for (int s = -5; s <= 5; s += 2) b.box(cx + s, y, cz + 10, cx + s, y + 6, cz + 10, "minecraft:quartz_pillar[axis=y]");
        b.box(cx - 6, y + 7, cz + 9, cx + 6, y + 7, cz + 11, "minecraft:smooth_quartz");
        b.add(cx - 6, y + 8, cz + 9, cx + 6, y + 12, cz + 11, (x, yy, z) -> Math.abs(x - cx) <= 6 - (yy - y - 8) * 1.4 ? "minecraft:smooth_quartz" : null);
        b.box(cx - 2, y, cz + 8, cx + 2, y + 4, cz + 8, "minecraft:air");
        // the garden in the courtyard: gravel walks, parterres of hedge and flowers, a fountain
        b.surface(cx - 21, cz + 9, cx + 21, cz + 70, (x, z) -> {
            if (Math.abs(x - cx) <= 2 || (z - cz) % 14 == 0 && z < cz + 40) return "minecraft:gravel";
            return Build.mix(x, 1, z, "minecraft:grass_block", "minecraft:grass_block", "minecraft:moss_block");
        });
        b.add(cx - 21, y, cz + 12, cx + 21, y, cz + 40, (x, yy, z) -> {
            int dx = Math.abs(x - cx), dz = (z - cz) % 14;
            if (dx <= 3 || dz == 0) return null;
            if (dx == 4 || dx == 21 || dz == 1 || dz == 13) return "~minecraft:oak_leaves[persistent=true]";
            return Build.hash(x, 2, z) % 3 == 0 ? "~" + Build.mix(x, 5, z, "minecraft:red_tulip", "minecraft:white_tulip", "minecraft:pink_tulip", "minecraft:cornflower", "minecraft:oxeye_daisy") : null;
        });
        k.fountain(cx, cz + 28, y, 5, "minecraft:polished_diorite");
        // the estate wall and gates
        int R = 92;
        b.ring(cx + 0.5, cz + 10.5, y - 1, y + 3, R - 1, R, (x, yy, z) -> {
            if (Math.abs(x - cx) < 4 && z > cz) return null;
            if (yy == y + 3) return (x + z) % 2 == 0 ? "minecraft:stone_brick_wall" : null;
            return yy == y + 2 ? "minecraft:iron_bars" : "minecraft:stone_bricks";
        });
        for (int s : new int[]{-4, 4}) {
            b.box(cx + s, y - 1, cz + 10 + R, cx + s, y + 5, cz + 10 + R, "minecraft:stone_bricks");
            b.box(cx + s, y + 6, cz + 10 + R, cx + s, y + 6, cz + 10 + R, "minecraft:lantern[hanging=false]");
        }
        b.surface(cx - 2, cz + 70, cx + 2, cz + 10 + R + 30, (x, z) -> "minecraft:gravel");
        for (int z = cz + 46; z < cz + 100; z += 10) { k.lamp(cx - 4, z); k.lamp(cx + 4, z); }
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI * 2 / 16;
            int tx = (int) Math.round(cx + Math.cos(a) * 80), tz = (int) Math.round(cz + 10 + Math.sin(a) * 80);
            if (Math.abs(tx - cx) > 8 || tz < cz) k.tree(tx, tz, r.nextBoolean() ? "oak_log" : "birch_log", r.nextBoolean() ? "oak_leaves" : "birch_leaves", 5);
        }
        // the road down to Arlam
        road(cx, cz + 10 + R + 30, (int) ARL_X, (int) ARL_Z);
    }

    void road(int ax, int az, int bx, int bz) {
        double len = Math.hypot(bx - ax, bz - az);
        b.surface(Math.min(ax, bx) - 3, Math.min(az, bz) - 3, Math.max(ax, bx) + 3, Math.max(az, bz) + 3, (x, z) -> {
            double ux = (bx - ax) / len, uz = (bz - az) / len, qx = x - ax, qz = z - az;
            double along = qx * ux + qz * uz, side = Math.abs(-qx * uz + qz * ux);
            if (along < 0 || along > len || side > 1.8 + Math.sin(along / 9) * 0.6) return null;
            return Build.mix(x, 9, z, "minecraft:dirt_path", "minecraft:dirt_path", "minecraft:coarse_dirt");
        });
    }

    void arlam() {
        int cx = (int) ARL_X, cz = (int) ARL_Z, y = ARL_Y + 1;
        // the pond and its bridge
        b.add(cx - 22, y - 4, cz - 40, cx + 22, y - 1, cz - 22, (x, yy, z) -> {
            double d = Math.hypot((x - cx) / 21.0, (z - cz + 31) / 8.5);
            if (d > 1) return null;
            return yy == y - 4 && d > 0.7 ? "minecraft:mud" : "minecraft:water";
        });
        b.add(cx - 2, y - 1, cz - 42, cx + 2, y + 1, cz - 20, (x, yy, z) -> {
            int t2 = z - (cz - 42);
            int rise = t2 > 6 && t2 < 16 ? 1 : 0;
            if (yy == y - 1 + rise) return Math.abs(x - cx) <= 1 ? "minecraft:spruce_planks" : "minecraft:spruce_fence";
            return null;
        });
        b.surface(cx - 2, cz - 60, cx + 2, cz + 40, (x, z) -> Build.mix(x, 3, z, "minecraft:dirt_path", "minecraft:dirt_path", "minecraft:coarse_dirt"));
        // cottages round the green
        for (int i = 0; i < 14; i++) {
            double a = i * Math.PI * 2 / 14 + r.nextDouble() * 0.2;
            double rr = 36 + r.nextDouble() * 22;
            int hx = (int) Math.round(cx + Math.cos(a) * rr), hz = (int) Math.round(cz + 8 + Math.sin(a) * rr);
            if (Math.abs(hx - cx) < 8 || hz < cz - 18 && Math.abs(hx - cx) < 26) continue;
            int w = 6 + r.nextInt(3), d = 5 + r.nextInt(3);
            String front = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? (Math.cos(a) > 0 ? "west" : "east") : (Math.sin(a) > 0 ? "north" : "south");
            k.house(hx - w / 2, hz - d / 2, hx - w / 2 + w - 1, hz - d / 2 + d - 1, 1, r.nextBoolean() ? Kit.COMMONER2 : Kit.SLUM2, r.nextBoolean(), front, r.nextLong());
            if (r.nextInt(2) == 0) {
                int fx = hx + (w / 2 + 3) * (Math.cos(a) > 0 ? 1 : -1);
                b.add(fx - 2, k.ground(fx, hz) + 1, hz - 2, fx + 2, k.ground(fx, hz) + 1, hz + 2, (x, yy, z) -> Build.mix(x, yy, z, "~minecraft:wheat[age=7]", "~minecraft:carrots[age=7]", "~minecraft:potatoes[age=7]"));
            }
        }
        k.fountain(cx, cz + 8, y, 3, "minecraft:cobblestone");
        // the magic stones round the village that keep the Wolgarm away
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI * 2 / 10;
            int x = (int) Math.round(cx + Math.cos(a) * 74), z = (int) Math.round(cz + 8 + Math.sin(a) * 74);
            int g = k.ground(x, z) + 1;
            b.box(x, g, z, x, g + 1, z, "minecraft:mossy_cobblestone");
            b.box(x, g + 2, z, x, g + 2, z, "minecraft:amethyst_block");
            b.box(x, g + 3, z, x, g + 3, z, "minecraft:amethyst_cluster[facing=up]");
        }
    }

    void sanctuary() {
        double sy = k.t.sites.sanY;
        int cx = (int) SAN_X, cz = (int) SAN_Z, y = (int) Math.floor(sy) + 1;
        // the short fence round the village and the old stone gate
        b.ring(cx + 0.5, cz + 0.5, y, y, 66, 67, (x, yy, z) -> Math.abs(x - cx) < 3 && z > cz ? null : "minecraft:spruce_fence");
        for (int s : new int[]{-3, 3}) b.box(cx + s, y - 1, cz + 67, cx + s, y + 5, cz + 67, "minecraft:mossy_stone_bricks");
        b.box(cx - 4, y + 6, cz + 67, cx + 4, y + 6, cz + 67, "minecraft:mossy_stone_bricks");
        b.box(cx - 3, y + 7, cz + 67, cx + 3, y + 7, cz + 67, "minecraft:mossy_stone_brick_slab[type=bottom]");
        b.surface(cx - 2, cz - 60, cx + 2, cz + 90, (x, z) -> Build.mix(x, 4, z, "minecraft:dirt_path", "minecraft:coarse_dirt", "minecraft:dirt_path"));
        // the villagers' huts
        for (int i = 0; i < 13; i++) {
            double a = i * Math.PI * 2 / 13 + 0.2;
            double rr = 30 + r.nextDouble() * 22;
            int hx = (int) Math.round(cx + Math.cos(a) * rr), hz = (int) Math.round(cz + Math.sin(a) * rr);
            if (Math.abs(hx - cx) < 8) continue;
            if (Math.hypot(hx - (cx - 38), hz - (cz - 22)) < 20) continue;
            int w = 5 + r.nextInt(3), d = 5 + r.nextInt(2);
            String front = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? (Math.cos(a) > 0 ? "west" : "east") : (Math.sin(a) > 0 ? "north" : "south");
            k.house(hx - w / 2, hz - d / 2, hx - w / 2 + w - 1, hz - d / 2 + d - 1, 1, r.nextBoolean() ? Kit.SLUM : Kit.SLUM2, r.nextBoolean(), front, r.nextLong());
        }
        // the cathedral where Arlam's people stayed
        int ax = cx - 38, az = cz - 22;
        Kit.Style church = new Kit.Style("minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "spruce", "minecraft:spruce_planks",
                "minecraft:spruce_planks", "minecraft:glass_pane", "spruce", "minecraft:mossy_cobblestone");
        k.house(ax - 7, az - 13, ax + 7, az + 13, 2, church, false, "south", 9);
        k.tower(ax + 0.5, az + 16.5, 3.5, k.ground(ax, az + 16) + 1, 22, "minecraft:stone_bricks", "minecraft:mossy_stone_bricks", "minecraft:spruce_planks", 9);
        b.box(ax, k.ground(ax, az + 16) + 20, az + 16, ax, k.ground(ax, az + 16) + 20, az + 16, "minecraft:bell[attachment=ceiling,facing=north]");
        // Echidna's tomb: an overgrown mausoleum at the north edge of the village
        int tx = cx + 6, tz = cz - 46, ty = k.ground(tx, tz) + 1;
        b.box(tx - 8, ty - 1, tz - 7, tx + 8, ty - 1, tz + 7, "minecraft:mossy_stone_bricks");
        b.add(tx - 7, ty, tz - 6, tx + 7, ty + 9, tz + 6, (x, yy, z) -> {
            int dx = Math.abs(x - tx), dz = Math.abs(z - tz);
            int h = yy - ty;
            if (h >= 7 && dx + dz > 13 - (h - 7) * 3) return null;
            if (dx <= 5 && dz <= 4 && h < 7) return "minecraft:air";
            if (Math.abs(x - tx) <= 1 && z > tz && h < 4) return "minecraft:air";
            return Build.mix(x, yy, z, "minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks", "minecraft:stone_bricks", "minecraft:mossy_cobblestone");
        });
        b.add(tx - 8, ty, tz - 7, tx + 8, ty + 8, tz + 7, (x, yy, z) -> Build.hash(x, yy, z) % 9 == 0 ? "~minecraft:moss_block" : null);
        b.box(tx, ty, tz - 3, tx, ty, tz - 3, "minecraft:lodestone");
        b.box(tx, ty + 1, tz - 3, tx, ty + 1, tz - 3, "minecraft:soul_lantern[hanging=false]");
        // her laboratory: a strange white building deeper in the forest
        int lx = cx + 72, lz = cz - 60;
        Kit.Style lab = new Kit.Style("minecraft:white_concrete", "minecraft:smooth_quartz", "quartz", "minecraft:smooth_quartz",
                "minecraft:white_concrete", "minecraft:white_stained_glass_pane", "birch", "minecraft:smooth_quartz");
        int ly = k.house(lx - 6, lz - 6, lx + 6, lz + 6, 2, lab, true, "west", 13);
        b.dome(lx + 0.5, lz + 0.5, ly + 12, 5, 5, "minecraft:white_stained_glass");
        // glowing mushrooms and moss: the Sanctuary's eerie forest floor
        b.add(cx - 70, y, cz - 70, cx + 70, y + 1, cz + 70, (x, yy, z) -> {
            double d = Math.hypot(x - cx, z - cz);
            if (d < 60 || d > 70 || yy != k.ground(x, z) + 1) return null;
            int h = Build.hash(x, 8, z) % 40;
            return h == 0 ? "~minecraft:brown_mushroom" : h == 1 ? "~minecraft:red_mushroom" : null;
        });
    }
}
