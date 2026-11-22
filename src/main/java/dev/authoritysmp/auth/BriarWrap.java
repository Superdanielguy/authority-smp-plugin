package dev.authoritysmp.auth;

import dev.authoritysmp.core.Displays;
import dev.authoritysmp.core.Sched;
import dev.authoritysmp.core.U;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.joml.Vector3f;

/**
 * Someone caught by Briar Prison, wrapped in real 3D briars (block displays, like the wall): three thorned strands
 * spiral up round them from the ground to over their head, leaves along them, rose buds opening on the way up and a
 * full rose on top. It withers back into the ground when they're let go. Only looks: the holding is LifeBriar.hold's.
 */
final class BriarWrap {
    final Displays.Group g = new Displays.Group();
    boolean over;

    static double cos(double d) { return Math.cos(Math.toRadians(d)); }

    static double sin(double d) { return Math.sin(Math.toRadians(d)); }

    void later(int ticks, Runnable r) {
        if (ticks <= 0) { if (!over) r.run(); return; }
        Sched.later(ticks, () -> { if (!over) r.run(); });
    }

    static Location at(Location b, double a, double r, double h) {
        return b.clone().add(cos(a) * r, h, sin(a) * r);
    }

    /** wrap t (standing on `ground`) in briars that climb over `rise` ticks */
    static BriarWrap wrap(LivingEntity t, Location ground, int rise) {
        BriarWrap w = new BriarWrap();
        Location b = ground.clone();
        b.setX(t.getLocation().getX());
        b.setZ(t.getLocation().getZ());
        double height = t.getHeight() + 0.25;
        double rad = Math.max(0.38, t.getWidth() / 2 + 0.14);
        double spin = U.rnd(0, 360);
        int seg = 9;
        for (int s = 0; s < 3; s++) {
            Location prev = null;
            for (int j = 0; j <= seg; j++) {
                double f = (double) j / seg, h = height * f;
                // the strands pull in a little over the head, like a cage closing
                double r = rad * (f > 0.85 ? 1 - (f - 0.85) * 2.2 : 1) + 0.03 * Math.sin(f * 17 + s);
                double a = spin + s * 120 + h * 250;
                Location p = at(b, a, r, j == 0 ? -0.15 : h);
                if (prev != null) {
                    Location from = prev;
                    int delay = (int) Math.round((j - 1) * (double) rise / seg) + s;
                    float thick = (float) ((s == 0 ? 0.11 : 0.09) * (1 - 0.35 * f));
                    var block = s == 0 ? (j % 3 == 0 ? BriarWall.BARK : BriarWall.MOSS) : s == 1 ? BriarWall.ROOTS : (j % 2 == 0 ? BriarWall.MOSS : BriarWall.STEM);
                    Vector3f d = new Vector3f((float) (p.getX() - from.getX()), (float) (p.getY() - from.getY()), (float) (p.getZ() - from.getZ()));
                    w.later(delay, () -> Displays.rod(w.g, from, d, d.length() + 0.03f, thick, block, 2, -1, U.rnd(0, 90)));
                    // thorns pointing outwards off the strands
                    if (j % 3 == 1 && j < seg) {
                        Vector3f out = new Vector3f((float) cos(a), (float) U.rnd(0.1, 0.5), (float) sin(a)).normalize();
                        w.later(delay + 2, () -> Displays.spike(w.g, p, out, (float) U.rnd(0.11, 0.16), 0.06f, U.chance(60) ? BriarWall.THORN : BriarWall.THORN2, 3, -1, U.rnd(0, 120)));
                    }
                    if (s == 2 && (j == 3 || j == 6)) {
                        Location lp = at(b, a + 25, r + 0.08, h);
                        w.later(delay + 2, () -> Displays.grow(w.g, lp, U.chance(30) ? BriarWall.LEAF2 : BriarWall.LEAF,
                                new Vector3f(0.2f, 0.04f, 0.14f), Displays.rot(-a + U.rnd(-30, 30), U.rnd(-30, 30), U.rnd(20, 50)), true, 4, -1));
                    }
                }
                prev = p;
            }
        }
        // rose buds opening on the way up, a full rose crowning the cage
        double[] hs = {0.45, 0.95, 1.45};
        for (int k = 0; k < hs.length; k++) {
            if (hs[k] > height - 0.2) continue;
            double a = spin + 130 + k * 110 + hs[k] * 250;
            Location q = at(b, a, rad + 0.05, hs[k]);
            int delay = (int) Math.round(rise * hs[k] / height) + 3;
            w.later(delay, () -> Displays.grow(w.g, q, U.chance(50) ? BriarWall.BUD : BriarWall.BUD2, new Vector3f(0.13f, 0.15f, 0.13f),
                    Displays.rot(U.rnd(0, 90), U.rnd(-20, 20), U.rnd(-20, 20)), true, 5, -1));
            Location fl = q.clone().add(0, -0.18, 0);
            w.later(delay + 6, () -> Displays.grow(w.g, fl, BriarWall.POPPY, new Vector3f(0.42f, 0.42f, 0.42f), Displays.rot(U.rnd(0, 90), 0, 0), false, 6, -1));
        }
        Location top = b.clone().add(0, height - 0.1, 0);
        w.later(rise + 2, () -> Displays.grow(w.g, top, BriarWall.ROSE, new Vector3f(0.7f, 0.7f, 0.7f), Displays.rot(U.rnd(0, 90), 0, 0), false, 8, -1));
        return w;
    }

    /** let go: everything shrivels back down */
    void wither(int ticks) {
        if (over) return;
        over = true;
        for (Displays.Piece p : g.pieces) {
            int d = (int) U.rnd(0, 4);
            Sched.later(d, () -> Displays.sink(p, Math.max(3, ticks - d)));
        }
        g.pieces.clear();
    }
}
