package dev.authoritysmp.auth;

import dev.authoritysmp.core.Displays;
import dev.authoritysmp.core.Sched;
import dev.authoritysmp.core.U;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Bisected;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Briar Prison's wall as real 3D shapes (block displays, seen by everyone with or without the mod): sixteen thick
 * twisting briar canes burst up out of the ground around the ring, each two strands wound round each other, studded
 * with thorns and leaves, and curling over at the top. Woven bramble lashes cross between neighbouring canes into a
 * lattice, with thorns along them, and roses open on the canes once the wall has sealed. When the prison ends the
 * whole thing withers back into the ground. Only looks: catching, holding and thorn damage are still LifeBriar's.
 */
final class BriarWall {
    static final BlockData MOSS = Material.MOSS_BLOCK.createBlockData();
    static final BlockData ROOTS = Material.MANGROVE_ROOTS.createBlockData();
    static final BlockData BARK = Material.DARK_OAK_WOOD.createBlockData();
    static final BlockData STEM = Material.MUDDY_MANGROVE_ROOTS.createBlockData();
    static final BlockData THORN = Material.DRIPSTONE_BLOCK.createBlockData();
    static final BlockData THORN2 = Material.STRIPPED_DARK_OAK_WOOD.createBlockData();
    static final BlockData LEAF = Material.AZALEA_LEAVES.createBlockData();
    static final BlockData LEAF2 = Material.FLOWERING_AZALEA_LEAVES.createBlockData();
    static final BlockData BUD = Material.RED_WOOL.createBlockData();
    static final BlockData BUD2 = Material.CRIMSON_HYPHAE.createBlockData();
    static final BlockData ROSE;
    static final BlockData POPPY = Material.POPPY.createBlockData();

    static {
        BlockData r = Material.ROSE_BUSH.createBlockData();
        if (r instanceof Bisected b) b.setHalf(Bisected.Half.TOP);
        ROSE = r;
    }

    final Displays.Group g = new Displays.Group();
    final LifeBriar.Prison pr;
    final double rad;
    /** the top of each cane (where the roses go) */
    final Location[] tops = new Location[16];
    boolean over;

    BriarWall(LifeBriar.Prison pr, double rad) {
        this.pr = pr;
        this.rad = rad;
    }

    static double cos(double d) { return Math.cos(Math.toRadians(d)); }

    static double sin(double d) { return Math.sin(Math.toRadians(d)); }

    /** a point on the ring at angle a (degrees), h above the ground there, pulled in by `in` and along by `side` */
    Location ring(double a, double h, double in, double side) {
        double r = rad - in;
        double x = cos(a) * r - sin(a) * side, z = sin(a) * r + cos(a) * side;
        Location c = pr.c;
        return new Location(c.getWorld(), c.getX() + x, pr.ringY(a) + h, c.getZ() + z);
    }

    static Vector3f dir(Location a, Location b) {
        return new Vector3f((float) (b.getX() - a.getX()), (float) (b.getY() - a.getY()), (float) (b.getZ() - a.getZ()));
    }

    /** outward from the middle at angle a, tipped up by `up` */
    Vector3f outward(double a, double up) {
        return new Vector3f((float) cos(a), (float) up, (float) sin(a)).normalize();
    }

    void later(int ticks, Runnable r) {
        if (ticks <= 0) { if (!over) r.run(); return; }
        Sched.later(ticks, () -> { if (!over) r.run(); });
    }

    /** a thorn: a small sharp spike stuck through the stem at p, pointing along d */
    void thorn(Location p, Vector3f d, float len, int delay) {
        later(delay, () -> Displays.spike(g, p, d, len, len * 0.42f, U.chance(60) ? THORN : THORN2, 4, -1, U.rnd(0, 120)));
    }

    /** a leaf: a thin tilted slab of azalea leaves */
    void leaf(Location p, double a, int delay) {
        later(delay, () -> {
            Quaternionf q = Displays.rot(-a + U.rnd(-40, 40), U.rnd(-35, 35), U.rnd(20, 60));
            float s = (float) U.rnd(0.22, 0.32);
            Displays.grow(g, p, U.chance(25) ? LEAF2 : LEAF, new Vector3f(s, 0.05f, s * 0.7f), q, true, 5, -1);
        });
    }

    /**
     * one cane: two strands wound round each other climbing out of the ground, leaning in a little as they rise and
     * hooking over at the top, with thorns and leaves along them. Climbs a segment every tick or two.
     */
    void cane(int m, double a, int t0) {
        int seg = 6;
        double top = 2.35 + U.rnd(-0.15, 0.2), twist = U.rnd(0, 360), hook = (m % 2 == 0 ? 1 : -1) * U.rnd(0.25, 0.4);
        for (int s = 0; s < 2; s++) {
            Location prev = null;
            for (int j = 0; j <= seg; j++) {
                double f = (double) j / seg, h = top * f;
                double ph = twist + s * 180 + f * 420;
                double w = 0.13 * (1 - 0.35 * f);
                double in = 0.35 * f * f + w * Math.cos(Math.toRadians(ph));
                double side = w * Math.sin(Math.toRadians(ph)) + (f > 0.7 ? hook * (f - 0.7) / 0.3 : 0);
                double hh = f > 0.85 ? h - (f - 0.85) * 1.6 : h; // the hook droops
                Location p = ring(a, j == 0 ? -0.25 : hh, j == 0 ? 0 : in + (f > 0.85 ? (f - 0.85) * 1.4 : 0), side);
                if (prev != null) {
                    Location from = prev;
                    int delay = t0 + (j - 1) * 2 + s;
                    float thick = (float) ((s == 0 ? 0.2 : 0.16) * (1 - 0.45 * f));
                    BlockData b = s == 0 ? (j % 3 == 0 ? BARK : MOSS) : (j % 2 == 0 ? ROOTS : STEM);
                    later(delay, () -> Displays.rod(g, from, dir(from, p), (float) from.distance(p) + 0.04f, thick, b, 3, -1, U.rnd(0, 90)));
                    // thorns sticking out of the stem, alternating out of the ring and into it
                    if (s == 0 && j >= 1 && j <= seg - 1) {
                        boolean outside = j % 2 == 1;
                        Vector3f d = outward(a, U.rnd(0.2, 0.6));
                        if (!outside) d.negate().add(0, 0.5f, 0).normalize();
                        d.add((float) (-sin(a) * U.rnd(-0.6, 0.6)), 0, (float) (cos(a) * U.rnd(-0.6, 0.6))).normalize();
                        thorn(p, d, (float) U.rnd(0.16, 0.24), delay + 2);
                    }
                    if (s == 1 && (j == 2 || j == 4)) leaf(ring(a, hh, in, side + (j == 2 ? 0.18 : -0.18)), a, delay + 3);
                }
                prev = p;
            }
        }
        // the tip of the hook, where a rose can open
        tops[m] = ring(a, top - 0.25, 0.6, hook * 0.9);
    }

    /** two bramble lashes crossing between cane m and the next, woven into an X, with thorns along them */
    void lattice(int m, double a0, double a1, int delay) {
        double[][] lines = {{0.25, 1.75}, {1.85, 0.35}};
        for (int k = 0; k < 2; k++) {
            double h0 = lines[k][0] + U.rnd(-0.1, 0.1), h1 = lines[k][1] + U.rnd(-0.1, 0.1);
            // a slight sag, made of two pieces meeting a little inside the ring
            double am = (a0 + a1) / 2;
            Location p0 = ring(a0, h0, 0.12, 0), p1 = ring(a1, h1, 0.12, 0), pm = ring(am, (h0 + h1) / 2 - 0.08, 0.28 + (k == 0 ? 0.06 : -0.02), 0);
            BlockData b = k == 0 ? ROOTS : MOSS;
            float t = k == 0 ? 0.12f : 0.1f;
            int d = delay + k * 3;
            later(d, () -> Displays.rod(g, p0, dir(p0, pm), (float) p0.distance(pm) + 0.03f, t, b, 5, -1, U.rnd(0, 90)));
            later(d + 4, () -> Displays.rod(g, pm, dir(pm, p1), (float) pm.distance(p1) + 0.03f, t, b, 5, -1, U.rnd(0, 90)));
            Vector3f out = outward(am, 0.3);
            thorn(pm.clone().add(out.x * 0.05, 0, out.z * 0.05), out, 0.17f, d + 7);
            if (U.chance(45)) {
                Location q = ring(a0 + (a1 - a0) * 0.25, h0 + (h1 - h0) * 0.25, 0.18, 0);
                Vector3f in = outward(a0, 0.4).negate().add(0, 0.8f, 0).normalize();
                thorn(q, in, 0.15f, d + 6);
            }
            if (U.chance(40)) leaf(ring(a0 + (a1 - a0) * 0.7, h0 + (h1 - h0) * 0.7, 0.2, 0), am, d + 8);
        }
    }

    /** a rose opening at the top of cane m: a red bud that swells, then the rose bush flower */
    void bloom(int m, int delay) {
        Location t = tops[m];
        if (t == null) return;
        boolean big = m % 2 == 1;
        later(delay, () -> {
            float s = big ? 0.22f : 0.16f;
            Displays.grow(g, t, U.chance(50) ? BUD : BUD2, new Vector3f(s, s * 1.2f, s), Displays.rot(U.rnd(0, 90), U.rnd(-15, 15), U.rnd(-15, 15)), true, 6, -1);
        });
        later(delay + 6, () -> {
            float s = big ? 0.9f : 0.6f;
            Location base = t.clone().add(0, -s * 0.42, 0);
            Displays.grow(g, base, big ? ROSE : POPPY, new Vector3f(s, s, s), Displays.rot(U.rnd(0, 90), 0, 0), false, 8, -1);
        });
    }

    /** build it on the same timing as the ring (sector m starts at tick 4 + (5m mod 16)) */
    static BriarWall build(LifeBriar.Prison pr, double rad) {
        BriarWall w = new BriarWall(pr, rad);
        int[] t0 = new int[16];
        double[] ang = new double[16];
        for (int m = 0; m < 16; m++) {
            t0[m] = 4 + Math.floorMod(m * 5, 16);
            ang[m] = 6 + m * 22.5;
            w.cane(m, ang[m], t0[m]);
        }
        for (int m = 0; m < 16; m++) {
            int n = (m + 1) % 16;
            w.lattice(m, ang[m], ang[m] + 22.5, Math.max(t0[m], t0[n]) + 9);
        }
        for (int m = 0; m < 16; m++) w.bloom(m, t0[m] + 24);
        return w;
    }

    /** the prison ends: everything shrivels back into the ground */
    void wither(int ticks) {
        over = true;
        List<Displays.Piece> ps = new ArrayList<>(g.pieces);
        g.pieces.clear();
        for (Displays.Piece p : ps) {
            // a little ragged, not all at once
            int d = (int) U.rnd(0, 6);
            Sched.later(d, () -> Displays.sink(p, Math.max(4, ticks - d)));
        }
    }

    void remove() {
        over = true;
        g.removeNow();
    }
}
