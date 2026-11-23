package dev.authoritysmp.world;

import java.util.Random;

/**
 * Building pieces shared by the towns: houses (timber-framed, stone, mansions) with gable roofs, round towers, wall
 * runs with walkways and battlements, lamps, fountains, market stalls, small trees. Everything is placed on the shaped
 * ground (foundations reach down to it) and added to a {@link Build}.
 */
final class Kit {
    /** how a building looks: walls, the frame/trim, roof stairs and ridge, floor, windows, door wood, foundation */
    record Style(String wall, String frame, String roof, String ridge, String floor, String window, String door, String found) {}

    static final Style COMMONER = new Style("minecraft:white_terracotta", "minecraft:stripped_spruce_log", "brick", "minecraft:bricks",
            "minecraft:spruce_planks", "minecraft:glass_pane", "spruce", "minecraft:cobblestone");
    static final Style COMMONER2 = new Style("minecraft:smooth_sandstone", "minecraft:stripped_dark_oak_log", "spruce", "minecraft:spruce_planks",
            "minecraft:oak_planks", "minecraft:glass_pane", "oak", "minecraft:stone_bricks");
    static final Style SLUM = new Style("minecraft:spruce_planks", "minecraft:spruce_log", "spruce", "minecraft:spruce_planks",
            "minecraft:dirt_path", "minecraft:air", "spruce", "minecraft:cobblestone");
    static final Style SLUM2 = new Style("minecraft:mud_bricks", "minecraft:stripped_oak_log", "oak", "minecraft:oak_planks",
            "minecraft:coarse_dirt", "minecraft:air", "oak", "minecraft:mossy_cobblestone");
    static final Style MERCHANT = new Style("minecraft:stone_bricks", "minecraft:polished_andesite", "dark_oak", "minecraft:dark_oak_planks",
            "minecraft:polished_andesite", "minecraft:glass_pane", "dark_oak", "minecraft:stone_bricks");
    static final Style MERCHANT2 = new Style("minecraft:calcite", "minecraft:stripped_birch_log", "brick", "minecraft:bricks",
            "minecraft:birch_planks", "minecraft:glass_pane", "birch", "minecraft:stone_bricks");
    static final Style NOBLE = new Style("minecraft:quartz_bricks", "minecraft:smooth_quartz", "deepslate_tile", "minecraft:deepslate_tiles",
            "minecraft:polished_diorite", "minecraft:glass_pane", "dark_oak", "minecraft:polished_andesite");
    static final Style NOBLE2 = new Style("minecraft:calcite", "minecraft:polished_diorite", "dark_prismarine", "minecraft:dark_prismarine",
            "minecraft:cherry_planks", "minecraft:glass_pane", "cherry", "minecraft:polished_andesite");

    final Terrain t;
    final Build b;

    Kit(Terrain t, Build b) { this.t = t; this.b = b; }

    int ground(double x, double z) { return (int) Math.floor(t.col(x, z).h); }

    int minGround(int x0, int z0, int x1, int z1) {
        int m = 1 << 20;
        for (int x = x0; x <= x1; x += Math.max(1, (x1 - x0) / 4)) for (int z = z0; z <= z1; z += Math.max(1, (z1 - z0) / 4)) m = Math.min(m, ground(x, z));
        return m;
    }

    int maxGround(int x0, int z0, int x1, int z1) {
        int m = -(1 << 20);
        for (int x = x0; x <= x1; x += Math.max(1, (x1 - x0) / 4)) for (int z = z0; z <= z1; z += Math.max(1, (z1 - z0) / 4)) m = Math.max(m, ground(x, z));
        return m;
    }

    /** a foundation from the ground up to y (inclusive), so nothing floats on a slope */
    void foundation(int x0, int z0, int x1, int z1, int y, String mat) {
        int lo = minGround(x0, z0, x1, z1) - 2;
        if (lo <= y) b.box(x0, lo, z0, x1, y, z1, mat);
    }

    /**
     * a house: walls x0..x1, z0..z1, floors storeys of 4 blocks, a gable roof (ridge along x if alongX), the door on
     * the side facing `front` ("north", "south", "east", "west"). Returns the floor y.
     */
    int house(int x0, int z0, int x1, int z1, int floors, Style s, boolean alongX, String front, long seed) {
        Random r = new Random(seed);
        int y = maxGround(x0, z0, x1, z1) + 1;
        foundation(x0, z0, x1, z1, y - 1, s.found());
        int top = y + floors * 4 - 1;
        // floors and the inside air
        b.box(x0 + 1, y, z0 + 1, x1 - 1, top, z1 - 1, "minecraft:air");
        for (int f = 0; f < floors; f++) b.box(x0, y - 1 + f * 4, z0, x1, y - 1 + f * 4, z1, f == 0 ? s.found() : s.floor());
        b.box(x0 + 1, y - 1, z0 + 1, x1 - 1, y - 1, z1 - 1, s.floor());
        // walls: frame at the corners and along each storey, windows in between
        b.walls(x0, y, z0, x1, top, z1, (x, yy, z) -> {
            boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
            int ly = (yy - y) % 4;
            if (corner || ly == 3) return s.frame();
            int along = (x == x0 || x == x1) ? z - z0 : x - x0;
            int len = (x == x0 || x == x1) ? z1 - z0 : x1 - x0;
            if ((ly == 1 || ly == 2) && along > 1 && along < len - 1 && along % 3 == 2 && !s.window().equals("minecraft:air"))
                return s.window().endsWith("_pane") ? s.window() + ((x == x0 || x == x1) ? "[north=true,south=true]" : "[east=true,west=true]") : s.window();
            if (ly == 1 && along > 1 && along < len - 1 && along % 3 == 2) return "minecraft:air";
            return s.wall();
        });
        // the door, with a lantern beside it
        int dx, dz;
        String facing = front;
        switch (front) {
            case "north" -> { dx = (x0 + x1) / 2; dz = z0; }
            case "south" -> { dx = (x0 + x1) / 2; dz = z1; }
            case "west" -> { dx = x0; dz = (z0 + z1) / 2; }
            default -> { dx = x1; dz = (z0 + z1) / 2; facing = "east"; }
        }
        String f = facing;
        b.box(dx, y, dz, dx, y, dz, "minecraft:" + s.door() + "_door[half=lower,facing=" + f + "]");
        b.box(dx, y + 1, dz, dx, y + 1, dz, "minecraft:" + s.door() + "_door[half=upper,facing=" + f + "]");
        int ox = f.equals("east") ? 1 : f.equals("west") ? -1 : 0, oz = f.equals("south") ? 1 : f.equals("north") ? -1 : 0;
        b.box(dx + ox, y - 1, dz + oz, dx + ox, y - 1, dz + oz, s.found());
        if (r.nextInt(3) > 0) b.box(dx + (oz != 0 ? 1 : 0) + ox, y + 2, dz + (ox != 0 ? 1 : 0) + oz, dx + (oz != 0 ? 1 : 0) + ox, y + 2, dz + (ox != 0 ? 1 : 0) + oz,
                "minecraft:lantern[hanging=false]");
        // a lamp inside
        b.box((x0 + x1) / 2, top - 1, (z0 + z1) / 2, (x0 + x1) / 2, top - 1, (z0 + z1) / 2, "minecraft:lantern[hanging=true]");
        b.box((x0 + x1) / 2, top, (z0 + z1) / 2, (x0 + x1) / 2, top, (z0 + z1) / 2, s.floor());
        roof(x0, z0, x1, z1, top + 1, s, alongX);
        if (r.nextInt(3) == 0) {
            int cx = alongX ? x0 + 1 + r.nextInt(Math.max(1, x1 - x0 - 2)) : x1 - 1, cz = alongX ? z0 + 1 : z0 + 1 + r.nextInt(Math.max(1, z1 - z0 - 2));
            int half = (alongX ? z1 - z0 : x1 - x0) / 2 + 2;
            b.box(cx, top, cz, cx, top + half + 1, cz, "minecraft:bricks");
            b.box(cx, top + half + 2, cz, cx, top + half + 2, cz, "minecraft:campfire[lit=true,signal_fire=false]");
        }
        return y;
    }

    /** a gable roof over the walls x0..x1, z0..z1 starting at y, overhanging one block, stairs facing up the slopes */
    void roof(int x0, int z0, int x1, int z1, int y, Style s, boolean alongX) {
        int a0 = alongX ? z0 - 1 : x0 - 1, a1 = alongX ? z1 + 1 : x1 + 1;   // across the slope
        int l0 = alongX ? x0 - 1 : z0 - 1, l1 = alongX ? x1 + 1 : z1 + 1;   // along the ridge
        int span = a1 - a0, h = (span + 1) / 2;
        String lowF = alongX ? "south" : "east", highF = alongX ? "north" : "west";
        Build.Fn f = (x, yy, z) -> {
            int a = alongX ? z : x, l = alongX ? x : z;
            int lvl = yy - y;
            int fromLow = a - a0, fromHigh = a1 - a;
            int need = Math.min(fromLow, fromHigh);
            boolean gableEnd = l == l0 + 1 || l == l1 - 1;
            if (lvl == need) {
                if (fromLow == fromHigh) return s.ridge();
                return Build.stair(s.roof(), fromLow < fromHigh ? lowF : highF, false);
            }
            if (lvl == need - 1 && lvl >= 0 && (l == l0 || l == l1)) return null;
            if (lvl < need && lvl >= 0) {
                if (l == l0 || l == l1) return null;
                if (gableEnd) return s.wall();
                if (lvl == need - 1) return Build.stair(s.roof(), fromLow < fromHigh ? highF : lowF, true);
                return "minecraft:air";
            }
            return null;
        };
        if (alongX) b.add(l0, y, a0, l1, y + h, a1, f);
        else b.add(a0, y, l0, a1, y + h, l1, f);
    }

    /** a round tower: wall ring, floors, arrow slits, and either a cone roof or battlements */
    void tower(double cx, double cz, double r, int y0, int h, String wall, String trim, String roofMat, int roofH) {
        int lo = minGround((int) (cx - r), (int) (cz - r), (int) (cx + r), (int) (cz + r)) - 2;
        if (lo < y0 && y0 - lo < 16) b.cyl(cx, cz, lo, y0 - 1, r + 0.6, trim); // standing on raised ground: no footing down to the land
        b.cyl(cx, cz, y0, y0 + h, r, (x, y, z) -> {
            double d = Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
            if (d < r - 1.2) return (y - y0) % 8 == 0 ? "minecraft:spruce_planks" : "minecraft:air";
            int ly = (y - y0) % 8;
            double ang = Math.atan2(z + 0.5 - cz, x + 0.5 - cx);
            if ((ly == 4 || ly == 5) && Math.abs(Math.sin(ang * 2)) < 0.2) return "minecraft:air";
            if ((y - y0) % 16 == 15) return trim;
            return wall;
        });
        // a corbelled top ring
        b.ring(cx, cz, y0 + h - 1, y0 + h, r - 0.5, r + 1.1, (x, y, z) -> trim);
        if (roofMat != null) b.cone(cx, cz, y0 + h + 1, roofH, r + 1.6, roofMat);
        else b.ring(cx, cz, y0 + h + 1, y0 + h + 1, r, r + 1.1, (x, y, z) -> Build.hash(x, 0, z) % 2 == 0 ? trim : null);
    }

    /** a straight wall between two points: solid, a walkway on top, battlements on the outer face */
    void wallLine(double ax, double az, double bx, double bz, int y0, int h, double thick, String mat, String trim) {
        double len = Math.hypot(bx - ax, bz - az);
        double ux = (bx - ax) / len, uz = (bz - az) / len;
        int minX = (int) Math.floor(Math.min(ax, bx) - thick - 2), maxX = (int) Math.ceil(Math.max(ax, bx) + thick + 2);
        int minZ = (int) Math.floor(Math.min(az, bz) - thick - 2), maxZ = (int) Math.ceil(Math.max(az, bz) + thick + 2);
        int lo = minGround(minX, minZ, maxX, maxZ) - 3;
        b.add(minX, lo, minZ, maxX, y0 + h + 1, maxZ, (x, y, z) -> {
            double px = x + 0.5 - ax, pz = z + 0.5 - az;
            double along = px * ux + pz * uz, side = -px * uz + pz * ux;
            if (along < -0.5 || along > len + 0.5 || Math.abs(side) > thick / 2) return null;
            if (y < y0 + h) return (y - y0) % 7 == 6 ? trim : Build.mix(x, y, z, mat, mat, mat, trim);
            if (y == y0 + h) return trim;
            // merlons on both faces
            if (Math.abs(side) > thick / 2 - 1.1) return Math.floorMod((int) Math.floor(along), 3) == 0 ? null : mat;
            return null;
        });
    }

    void lamp(int x, int z) {
        int y = ground(x, z) + 1;
        b.box(x, y, z, x, y + 2, z, "minecraft:dark_oak_fence");
        b.box(x, y + 3, z, x, y + 3, z, "minecraft:lantern[hanging=false]");
    }

    void lampAt(int x, int y, int z) {
        b.box(x, y, z, x, y + 2, z, "minecraft:dark_oak_fence");
        b.box(x, y + 3, z, x, y + 3, z, "minecraft:lantern[hanging=false]");
    }

    /** a round fountain with a basin, a pillar and water pouring from the top */
    void fountain(int cx, int cz, int y, int r, String stone) {
        b.cyl(cx + 0.5, cz + 0.5, y - 1, y - 1, r + 0.5, stone);
        b.ring(cx + 0.5, cz + 0.5, y, y, r - 0.6, r + 0.5, (x, yy, z) -> stone);
        b.cyl(cx + 0.5, cz + 0.5, y, y, r - 0.6, "minecraft:water");
        b.box(cx, y, cz, cx, y + 3, cz, stone);
        b.box(cx - 1, y + 3, cz - 1, cx + 1, y + 3, cz + 1, stone);
        b.box(cx, y + 4, cz, cx, y + 4, cz, "minecraft:water");
        b.box(cx, y + 2, cz, cx, y + 2, cz, "minecraft:sea_lantern");
    }

    /** a market stall: posts, a counter, a striped wool awning */
    void stall(int x, int z, int y, boolean alongX, String color) {
        int w = alongX ? 4 : 2, d = alongX ? 2 : 4;
        for (int[] c : new int[][]{{0, 0}, {w, 0}, {0, d}, {w, d}}) b.box(x + c[0], y, z + c[1], x + c[0], y + 2, z + c[1], "minecraft:spruce_fence");
        b.add(x, y + 3, z, x + w, y + 3, z + d, (xx, yy, zz) -> ((alongX ? xx : zz) % 2 == 0) ? "minecraft:" + color + "_wool" : "minecraft:white_wool");
        b.add(x + 1, y, z + 1, x + w - 1, y, z + d - 1, (xx, yy, zz) -> Build.mix(xx, yy, zz, "minecraft:barrel[facing=up]", "minecraft:composter", "minecraft:hay_block", "minecraft:melon", "minecraft:pumpkin"));
    }

    /** a small round tree (towns have no wild trees, so they get planted ones) */
    void tree(int x, int z, String log, String leaves, int h) {
        int y = ground(x, z) + 1;
        b.box(x, y - 1, z, x, y - 1, z, "minecraft:grass_block");
        b.box(x, y, z, x, y + h - 1, z, "minecraft:" + log);
        b.sphere(x + 0.5, y + h, z + 0.5, 2.6, (xx, yy, zz) -> (xx == x && zz == z && yy < y + h) ? null : "~minecraft:" + leaves + "[persistent=true]");
    }

    /** a road or plaza surface laid on the ground between two corners */
    void pave(int x0, int z0, int x1, int z1, String... mats) {
        b.surface(x0, z0, x1, z1, (x, z) -> Build.mix(x, 0, z, mats));
    }
}
