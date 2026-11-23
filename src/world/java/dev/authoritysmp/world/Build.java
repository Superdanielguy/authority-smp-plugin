package dev.authoritysmp.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything built into the world (cities, towers, the great tree) as a list of parts, each a box with a rule for what
 * goes in every block of it. Parts are filed by chunk, so a chunk only looks at the few that reach into it, and they
 * are applied in the order they were added (later parts win; "air" carves). A block starting with "~" is soft: it only
 * goes into air, water or plants (leaves, vines, decorations). Pure Java, so the same blueprint can be previewed
 * without a server.
 */
final class Build {
    interface Fn { String at(int x, int y, int z); }

    static final class Part {
        final int x0, y0, z0, x1, y1, z1;
        final Fn f;
        Part(int x0, int y0, int z0, int x1, int y1, int z1, Fn f) {
            this.x0 = Math.min(x0, x1); this.y0 = Math.min(y0, y1); this.z0 = Math.min(z0, z1);
            this.x1 = Math.max(x0, x1); this.y1 = Math.max(y0, y1); this.z1 = Math.max(z0, z1);
            this.f = f;
        }
    }

    /** a rule for the top block of the ground (roads, plazas, gardens) */
    interface SFn { String at(int x, int z); }

    record Surf(int x0, int z0, int x1, int z1, SFn f) {}

    final Map<Long, List<Part>> chunks = new HashMap<>();
    final Map<Long, List<Surf>> surfs = new HashMap<>();

    List<Surf> surfIn(int cx, int cz) { return surfs.getOrDefault(key(cx, cz), List.of()); }

    void surface(int x0, int z0, int x1, int z1, SFn f) {
        Surf s = new Surf(Math.min(x0, x1), Math.min(z0, z1), Math.max(x0, x1), Math.max(z0, z1), f);
        for (int cx = s.x0() >> 4; cx <= s.x1() >> 4; cx++)
            for (int cz = s.z0() >> 4; cz <= s.z1() >> 4; cz++) surfs.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(s);
    }
    final List<Part> all = new ArrayList<>();

    static long key(int cx, int cz) { return ((long) cx << 32) ^ (cz & 0xffffffffL); }

    List<Part> in(int cx, int cz) { return chunks.getOrDefault(key(cx, cz), List.of()); }

    /** a part covering x0..x1, y0..y1, z0..z1 (inclusive) */
    void add(int x0, int y0, int z0, int x1, int y1, int z1, Fn f) {
        Part p = new Part(x0, y0, z0, x1, y1, z1, f);
        all.add(p);
        for (int cx = p.x0 >> 4; cx <= p.x1 >> 4; cx++)
            for (int cz = p.z0 >> 4; cz <= p.z1 >> 4; cz++) chunks.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(p);
    }

    // ------------------------------------------------------------------ simple shapes

    void box(int x0, int y0, int z0, int x1, int y1, int z1, String b) { add(x0, y0, z0, x1, y1, z1, (x, y, z) -> b); }

    /** walls of a box (no floor or ceiling) */
    void walls(int x0, int y0, int z0, int x1, int y1, int z1, Fn f) {
        int ax = Math.min(x0, x1), bx = Math.max(x0, x1), az = Math.min(z0, z1), bz = Math.max(z0, z1);
        add(ax, y0, az, bx, y1, bz, (x, y, z) -> (x == ax || x == bx || z == az || z == bz) ? f.at(x, y, z) : null);
    }

    void cyl(double cx, double cz, int y0, int y1, double r, String b) { cyl(cx, cz, y0, y1, r, (x, y, z) -> b); }

    void cyl(double cx, double cz, int y0, int y1, double r, Fn f) {
        add((int) Math.floor(cx - r), y0, (int) Math.floor(cz - r), (int) Math.ceil(cx + r), y1, (int) Math.ceil(cz + r), (x, y, z) -> {
            double d = Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
            return d <= r ? f.at(x, y, z) : null;
        });
    }

    /** a ring wall between radius r0 and r1 */
    void ring(double cx, double cz, int y0, int y1, double r0, double r1, Fn f) {
        add((int) Math.floor(cx - r1), y0, (int) Math.floor(cz - r1), (int) Math.ceil(cx + r1), y1, (int) Math.ceil(cz + r1), (x, y, z) -> {
            double d = Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
            return d >= r0 && d <= r1 ? f.at(x, y, z) : null;
        });
    }

    /** a cone (r at the bottom down to 0 at the top) */
    void cone(double cx, double cz, int y0, int h, double r, String b) {
        add((int) Math.floor(cx - r), y0, (int) Math.floor(cz - r), (int) Math.ceil(cx + r), y0 + h, (int) Math.ceil(cz + r), (x, y, z) -> {
            double rr = r * (1 - (y - y0 + 0.5) / (h + 1.0));
            return Math.hypot(x + 0.5 - cx, z + 0.5 - cz) <= rr ? b : null;
        });
    }

    /** a dome (half ellipsoid) */
    void dome(double cx, double cz, int y0, double r, double h, String b) {
        add((int) Math.floor(cx - r), y0, (int) Math.floor(cz - r), (int) Math.ceil(cx + r), y0 + (int) Math.ceil(h), (int) Math.ceil(cz + r), (x, y, z) -> {
            double dx = (x + 0.5 - cx) / r, dz = (z + 0.5 - cz) / r, dy = (y - y0 + 0.5) / h;
            return dx * dx + dz * dz + dy * dy <= 1 ? b : null;
        });
    }

    void sphere(double cx, double cy, double cz, double r, Fn f) {
        add((int) Math.floor(cx - r), (int) Math.floor(cy - r), (int) Math.floor(cz - r), (int) Math.ceil(cx + r), (int) Math.ceil(cy + r), (int) Math.ceil(cz + r), (x, y, z) -> {
            double dx = x + 0.5 - cx, dy = y + 0.5 - cy, dz = z + 0.5 - cz;
            return dx * dx + dy * dy + dz * dz <= r * r ? f.at(x, y, z) : null;
        });
    }

    /** a tube along a polyline of points {x, y, z, r}, the radius blending between points */
    void tube(double[][] pts, Fn f) {
        double minX = 1e9, minY = 1e9, minZ = 1e9, maxX = -1e9, maxY = -1e9, maxZ = -1e9;
        for (double[] p : pts) {
            minX = Math.min(minX, p[0] - p[3]); maxX = Math.max(maxX, p[0] + p[3]);
            minY = Math.min(minY, p[1] - p[3]); maxY = Math.max(maxY, p[1] + p[3]);
            minZ = Math.min(minZ, p[2] - p[3]); maxZ = Math.max(maxZ, p[2] + p[3]);
        }
        add((int) Math.floor(minX), (int) Math.floor(minY), (int) Math.floor(minZ), (int) Math.ceil(maxX), (int) Math.ceil(maxY), (int) Math.ceil(maxZ), (x, y, z) -> {
            double px = x + 0.5, py = y + 0.5, pz = z + 0.5;
            for (int i = 0; i + 1 < pts.length; i++) {
                double[] a = pts[i], b = pts[i + 1];
                double ex = b[0] - a[0], ey = b[1] - a[1], ez = b[2] - a[2];
                double l2 = ex * ex + ey * ey + ez * ez;
                double t = l2 == 0 ? 0 : ((px - a[0]) * ex + (py - a[1]) * ey + (pz - a[2]) * ez) / l2;
                t = t < 0 ? 0 : t > 1 ? 1 : t;
                double qx = a[0] + ex * t - px, qy = a[1] + ey * t - py, qz = a[2] + ez * t - pz;
                double r = a[3] + (b[3] - a[3]) * t;
                if (qx * qx + qy * qy + qz * qz <= r * r) return f.at(x, y, z);
            }
            return null;
        });
    }

    /** points along a quadratic Bezier from a to b bending through c, radius r0 -> r1 */
    static double[][] curve(double[] a, double[] c, double[] b, double r0, double r1, int n) {
        double[][] out = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n, u = 1 - t;
            out[i] = new double[]{u * u * a[0] + 2 * u * t * c[0] + t * t * b[0], u * u * a[1] + 2 * u * t * c[1] + t * t * b[1],
                    u * u * a[2] + 2 * u * t * c[2] + t * t * b[2], r0 + (r1 - r0) * t};
        }
        return out;
    }

    // ------------------------------------------------------------------ small helpers

    static int hash(int x, int y, int z) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        return (h ^ (h >>> 15)) & 0x7fffffff;
    }

    /** one of the blocks, picked per position (texture variety) */
    static String mix(int x, int y, int z, String... bs) { return bs[hash(x, y, z) % bs.length]; }

    static String stair(String mat, String facing, boolean top) { return "minecraft:" + mat + "_stairs[facing=" + facing + ",half=" + (top ? "top" : "bottom") + "]"; }

    static String slab(String mat, boolean top) { return "minecraft:" + mat + "_slab[type=" + (top ? "top" : "bottom") + "]"; }

    static String mc(String b) { return b.contains(":") ? b : "minecraft:" + b; }
}
