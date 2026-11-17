package dev.authoritysmp.auth;

import dev.authoritysmp.core.Displays;
import dev.authoritysmp.core.Sched;
import dev.authoritysmp.core.U;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.LivingEntity;
import org.joml.Vector3f;

/**
 * Briar Prison drawn with real 3D vines (block displays) instead of dust, used when the Authority mod draws the glow.
 * Only looks: the ring, catching, stun and damage are still done by LifeBriar.
 */
final class BriarVines {
    private BriarVines() {}

    static final BlockData ROOTS = Material.MANGROVE_ROOTS.createBlockData(), MOSS = Material.MOSS_BLOCK.createBlockData(),
            POPPY = Material.POPPY.createBlockData(), THORN = Material.POINTED_DRIPSTONE.createBlockData();

    static BlockData berryBush() {
        BlockData d = Material.SWEET_BERRY_BUSH.createBlockData();
        if (d instanceof Ageable a) a.setAge(a.getMaximumAge());
        return d;
    }

    static BlockData roseTop() {
        BlockData d = Material.ROSE_BUSH.createBlockData();
        if (d instanceof Bisected b) b.setHalf(Bisected.Half.TOP);
        return d;
    }

    static double cos(double d) { return Math.cos(Math.toRadians(d)); }
    static double sin(double d) { return Math.sin(Math.toRadians(d)); }

    /** the ground point of the ring at angle a */
    static Location base(LifeBriar.Prison pr, double a) {
        Location c = pr.c;
        return c.clone().add(cos(a) * LifeBriar.RADIUS, pr.ringY(a) - c.getY(), sin(a) * LifeBriar.RADIUS);
    }

    static Location move(Location l, double a, double in, double up, double side) {
        // in = towards the middle of the ring, side = along the ring (counter-clockwise)
        return l.clone().add(-cos(a) * in - sin(a) * side, up, -sin(a) * in + cos(a) * side);
    }

    /** a vine segment: a moss core with mangrove roots twisted round it */
    static void vine(Displays.Group g, Location a, Location b, float thick, int grow) {
        Displays.rod(g, a, b, thick * 0.55f, MOSS, grow, -1);
        Displays.rod(g, a, b, thick, ROOTS, grow, -1);
    }

    static void thorn(Displays.Group g, Location at, double a, double out, double side, int grow) {
        Vector3f d = new Vector3f((float) (cos(a) * out - sin(a) * side), 0.25f, (float) (sin(a) * out + cos(a) * side));
        Displays.rod(g, at, d, 0.38f, 0.3f, THORN, grow, -1, 45);
    }

    /** called every tick of the prison: grows each sector's cane, spans, thorns and flowers when their time comes */
    static void tick(LifeBriar.Prison pr, Displays.Group g, int k) {
        for (int m = 0; m < 16; m++) {
            int t0 = 4 + (int) U.mod(m * 5, 16);
            int s = k - t0;
            if (s < 0 || s > 21) continue;
            double ac = 6 + m * 22.5, an = ac + 22.5, mid = ac + 11.25;
            Location b0 = base(pr, ac);
            Location p1 = move(b0, ac, 0.16, 1.25, 0), p2 = move(p1, ac, 0.26, 0.9, 0);
            double sd = m % 2 == 1 ? -1 : 1;
            Location p3 = move(p2, ac, 0.1, 0.12, 0.32 * sd);
            switch (s) {
                case 0 -> {
                    Displays.grow(g, b0.clone().add(0, -0.05, 0), berryBush(), new Vector3f(1.1f, 0.8f, 1.1f), Displays.rot(m * 33, 0, 0), false, 8, -1);
                    vine(g, b0.clone().add(0, -0.1, 0), p1, 0.34f, 14);
                }
                case 3 -> {
                    Location b1 = base(pr, an);
                    // two canes crossing between this cane and the next one, and a root along the ground
                    vine(g, move(b0, ac, 0.05, 0.2, 0), move(b1, an, 0.2, 1.75, 0), 0.26f, 18);
                    vine(g, move(b0, ac, 0.2, 1.75, 0), move(b1, an, 0.05, 0.2, 0), 0.26f, 18);
                    Displays.rod(g, b0.clone().add(0, 0.06, 0), b1.clone().add(0, 0.06, 0), 0.3f, ROOTS, 18, -1);
                }
                case 6 -> {
                    vine(g, p1, p2, 0.26f, 10);
                    Displays.rod(g, p2, p3, 0.18f, ROOTS, 8, -1);
                }
                case 9 -> {
                    thorn(g, move(b0, ac, 0.1, 0.55, 0), ac, 0.35, 0.12 * sd, 6);
                    thorn(g, move(b0, ac, 0.2, 1.05, 0), ac, -0.3, -0.15 * sd, 6);
                    thorn(g, move(p1, ac, 0.05, 0.4, 0), ac, 0.32, 0.1 * sd, 6);
                }
                case 21 -> {
                    Location mp = base(pr, mid);
                    mp = move(mp, mid, 0.12, 0.85, 0);
                    float rs = m % 2 == 1 ? 0.55f : 0.85f;
                    Displays.grow(g, mp, roseTop(), new Vector3f(rs, rs, rs), Displays.rot(m * 47, 0, 0), true, 10, -1);
                    if (m % 2 == 1)
                        Displays.grow(g, p3, POPPY, new Vector3f(0.6f, 0.6f, 0.6f), Displays.rot(m * 21, 0, 0), true, 8, -1);
                }
                default -> {}
            }
        }
    }

    /** vines that coil up round a caught target, with roses on them; returns the pieces so the hold can remove them */
    static Displays.Group wrap(LivingEntity t, Location ground, double spin, boolean[] over) {
        Displays.Group g = new Displays.Group();
        double full = (t.getEyeLocation().getY() - ground.getY()) + 0.3;
        int n = 8;
        Location[] pts = new Location[n + 1];
        for (int i = 0; i <= n; i++) {
            double ang = spin + i * 75, h = full * i / n, r = 0.5 - 0.06 * i / n;
            pts[i] = ground.clone().add(cos(ang) * r, h - 0.05, sin(ang) * r);
        }
        Displays.grow(g, ground.clone().add(0, -0.05, 0), berryBush(), new Vector3f(1.2f, 0.7f, 1.2f), Displays.rot(spin, 0, 0), false, 6, -1);
        for (int i = 0; i < n; i++) {
            final int j = i;
            Sched.later(j + 1, () -> {
                if (over[0] || !t.isValid()) return;
                vine(g, pts[j], pts[j + 1], 0.24f, 3);
                if (j % 3 == 1) thorn(g, pts[j + 1], spin + (j + 1) * 75, 0.3, 0, 3);
            });
        }
        Sched.later(n + 3, () -> {
            if (over[0] || !t.isValid()) return;
            Displays.grow(g, pts[n].clone().add(0, 0.1, 0), roseTop(), new Vector3f(0.7f, 0.7f, 0.7f), Displays.rot(spin, 0, 0), true, 6, -1);
            Displays.grow(g, pts[3], POPPY, new Vector3f(0.5f, 0.5f, 0.5f), Displays.rot(spin + 40, 0, 0), true, 6, -1);
            Displays.grow(g, pts[6], roseTop(), new Vector3f(0.5f, 0.5f, 0.5f), Displays.rot(spin + 80, 0, 0), true, 6, -1);
        });
        return g;
    }
}
