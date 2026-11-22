package dev.authoritysmp.world;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.ChunkGenerator.ChunkData;

/**
 * Landmarks from the map, built straight into the terrain: Flügel's Tree (a colossal tree on the Lifaus Plains, with
 * buttress roots, great branches and a glowing crown) and the Pleiades Watchtower (a tall sandstone tower in the
 * Augria Sand Dunes). Each is worked out column by column from its centre, so it comes out the same whichever chunk
 * is made first.
 */
final class Landmarks {
    static final BlockData WOOD = Material.DARK_OAK_WOOD.createBlockData(), LOG = Material.OAK_WOOD.createBlockData(),
            MOSS = Material.MOSS_BLOCK.createBlockData(), LEAVES = Bukkit.createBlockData("minecraft:oak_leaves[persistent=true]"),
            AZALEA = Bukkit.createBlockData("minecraft:flowering_azalea_leaves[persistent=true]"), GLOW = Material.SHROOMLIGHT.createBlockData(),
            SAND = Material.SANDSTONE.createBlockData(), SMOOTH = Material.SMOOTH_SANDSTONE.createBlockData(),
            CUT = Material.CUT_SANDSTONE.createBlockData(), CHISELED = Material.CHISELED_SANDSTONE.createBlockData(),
            AIR = Material.AIR.createBlockData(), LANTERN = Bukkit.createBlockData("minecraft:lantern[hanging=false]");

    final Terrain t;
    final double[] tree, tower;
    final int treeG, towerG;
    static final int TRUNK_H = 80;
    final double[][] roots = new double[7][], branches = new double[6][], blobs = new double[8][];

    Landmarks(Terrain t) {
        this.t = t;
        tree = t.map.points.get("flugel");
        tower = t.map.points.get("pleiades");
        treeG = tree == null ? 0 : (int) Math.floor(t.col(tree[0], tree[1]).h);
        towerG = tower == null ? 0 : (int) Math.floor(t.col(tower[0], tower[1]).h);
        java.util.Random r = new java.util.Random(7771);
        for (int k = 0; k < roots.length; k++) roots[k] = new double[]{k * Math.PI * 2 / roots.length + r.nextDouble() * 0.5, 24 + r.nextDouble() * 10};
        for (int k = 0; k < branches.length; k++) {
            double a = k * Math.PI * 2 / branches.length + r.nextDouble() * 0.6, len = 26 + r.nextDouble() * 10, hb = 48 + r.nextDouble() * 22;
            branches[k] = new double[]{a, len, hb, 12 + r.nextDouble() * 8};
            blobs[k] = new double[]{Math.cos(a) * len, hb + branches[k][3] + 3, Math.sin(a) * len, 12 + r.nextDouble() * 4};
        }
        blobs[6] = new double[]{0, TRUNK_H + 6, 0, 19};
        blobs[7] = new double[]{4, TRUNK_H - 10, -3, 15};
    }

    void column(ChunkData d, int x, int z, int wx, int wz, int top) {
        if (tree != null) tree(d, x, z, wx - tree[0], wz - tree[1]);
        if (tower != null) tower(d, x, z, wx - tower[0], wz - tower[1], top);
    }

    static void put(ChunkData d, int x, int y, int z, BlockData b, boolean onlyAir) {
        if (y < d.getMinHeight() || y >= d.getMaxHeight()) return;
        if (onlyAir) {
            Material m = d.getType(x, y, z);
            if (!m.isAir() && m != Material.WATER && m != Material.SHORT_GRASS && m != Material.TALL_GRASS) return;
        }
        d.setBlock(x, y, z, b);
    }

    void tree(ChunkData d, int x, int z, double dx, double dz) {
        double dist = Math.hypot(dx, dz);
        if (dist > 62) return;
        int g = treeG;
        double ang = Math.atan2(dz, dx);
        // the trunk: flared at the foot, tapering up, with ridged bark
        for (int y = g - 6; y <= g + TRUNK_H; y++) {
            double up = y - g;
            double r = (9 + 8 * Math.exp(-Math.max(0, up) / 7)) * (1 - 0.42 * Math.max(0, up) / TRUNK_H);
            r += 1.3 * t.n5.at(ang * 2.2, y / 9.0) + 0.6 * Math.sin(ang * 9 + y * 0.05);
            if (dist < r) put(d, x, y, z, dist > r - 1.5 && t.n9.at(ang * 4, y / 6.0) > 0.55 ? MOSS : WOOD, false);
        }
        // buttress roots spreading out and diving into the ground
        for (double[] rt : roots) {
            double ca = Math.cos(rt[0]), sa = Math.sin(rt[0]);
            double along = dx * ca + dz * sa, perp = Math.abs(-dx * sa + dz * ca);
            if (along < 6 || along > rt[1]) continue;
            double f = along / rt[1];
            double rr = 5.5 * (1 - f) + 1.2;
            if (perp > rr) continue;
            double cy = g + 4 - f * 9, half = Math.sqrt(rr * rr - perp * perp);
            for (int y = (int) Math.floor(cy - half); y <= cy + half; y++) put(d, x, y, z, WOOD, false);
        }
        // great branches, rising outwards
        for (double[] b : branches) {
            double ca = Math.cos(b[0]), sa = Math.sin(b[0]);
            double along = dx * ca + dz * sa, perp = Math.abs(-dx * sa + dz * ca);
            if (along < 2 || along > b[1]) continue;
            double f = along / b[1];
            double rr = 3.6 * (1 - 0.6 * f) + 0.8;
            if (perp > rr) continue;
            double cy = g + b[2] + b[3] * Math.pow(f, 1.3), half = Math.sqrt(rr * rr - perp * perp);
            for (int y = (int) Math.floor(cy - half); y <= cy + half; y++) put(d, x, y, z, LOG, false);
        }
        // the crown: clouds of leaves round the branch ends and the top, with lights glowing inside
        for (double[] bl : blobs) {
            double hd = Math.hypot(dx - bl[0], dz - bl[2]);
            double rad = bl[3] * (1 + 0.18 * t.n3.at((dx + bl[0]) / 9, (dz + bl[2]) / 9));
            if (hd > rad) continue;
            double half = Math.sqrt(rad * rad - hd * hd) * 0.62;
            double cy = g + bl[1];
            for (int y = (int) Math.floor(cy - half * 0.8); y <= cy + half; y++) {
                double hole = t.n4.at((dx * 0.9 + y) / 7, (dz * 0.9 - y) / 7);
                if (hole > 0.62) continue;
                long hs = ((long) (dx * 73 + 991) * 31 + (long) (dz * 37 + 13)) * 17 + y;
                int k = (int) Math.floorMod(hs * 2654435761L, 100);
                put(d, x, y, z, k < 2 ? GLOW : k < 16 ? AZALEA : LEAVES, true);
            }
        }
    }

    void tower(ChunkData d, int x, int z, double dx, double dz, int top) {
        double dist = Math.hypot(dx, dz);
        if (dist > 14) return;
        int g = towerG;
        int h = 112;
        double ang = Math.atan2(dz, dx);
        // a wide stepped foundation
        if (dist < 13) for (int y = g - 8; y <= g + 2 + (dist < 11 ? 2 : 0); y++) put(d, x, y, z, y == g + 2 ? CUT : SAND, false);
        if (dist >= 9.5) return;
        boolean wall = dist >= 7.2;
        for (int y = g + 3; y <= g + h; y++) {
            int up = y - g;
            if (wall) {
                // windows on four sides every 16 blocks, a doorway at the foot facing south
                double side = Math.abs(Math.sin(ang * 2));
                boolean window = up % 16 >= 8 && up % 16 <= 11 && side < 0.18 && up > 10;
                boolean door = up >= 3 && up <= 7 && dz > 0 && Math.abs(dx) < 1.6;
                if (window || door) { put(d, x, y, z, AIR, false); continue; }
                BlockData b = up % 12 == 0 ? CHISELED : up % 12 == 6 ? CUT : (t.n9.at(ang * 3, y / 4.0) > 0.4 ? SAND : SMOOTH);
                put(d, x, y, z, b, false);
            } else {
                // floors every 22 blocks with a hole in the middle; air inside otherwise
                boolean floor = up % 22 == 0 && dist > 1.8;
                put(d, x, y, z, floor ? SMOOTH : AIR, false);
                if (floor && dist > 5 && dist < 6 && Math.floorMod((int) (ang * 10), 7) == 0) put(d, x, y + 1, z, LANTERN, false);
            }
        }
        // the top: a platform with battlements
        put(d, x, g + h + 1, z, SMOOTH, false);
        if (dist >= 7.6) {
            boolean merlon = Math.floorMod((int) Math.floor((ang + Math.PI) / (Math.PI * 2) * 28), 2) == 0;
            put(d, x, g + h + 2, z, CUT, false);
            if (merlon) put(d, x, g + h + 3, z, CUT, false);
        }
    }
}
