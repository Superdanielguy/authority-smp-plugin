package dev.authoritysmp.auth;

import dev.authoritysmp.core.Displays;
import dev.authoritysmp.core.Fx;
import dev.authoritysmp.core.Sched;
import dev.authoritysmp.core.U;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Frost Ring's ice: a crown of ice spikes bursting out of the rim and shards in the middle (block displays),
 * shattering when the ring thaws. Only looks: freezing and damage are still done by Heat.frostRing.
 */
final class FrostSpikes {
    static final BlockData[] ICE = {Material.ICE.createBlockData(), Material.PACKED_ICE.createBlockData(), Material.BLUE_ICE.createBlockData()};

    final Displays.Group g = new Displays.Group();
    boolean over;

    static double cos(double d) { return Math.cos(Math.toRadians(d)); }
    static double sin(double d) { return Math.sin(Math.toRadians(d)); }

    /** top of the ground under (x, z), or null over a hole */
    static Location ground(Location c, double dx, double dz) {
        Location l = c.clone().add(dx, 2, dz);
        for (int i = 0; i < 14; i++) {
            if (l.getBlock().getType().isSolid() && !l.clone().add(0, 1, 0).getBlock().getType().isSolid()) {
                l.setY(l.getBlockY() + 1);
                return l;
            }
            l.add(0, -1, 0);
        }
        return null;
    }

    static BlockData ice() { return ICE[(int) Math.floor(U.rnd(0, 2.999))]; }

    /** one spike: a tall crystal leaning `tilt` degrees towards angle `dir`, plus a smaller one beside it */
    void spike(Location base, double dir, double tilt, float len, float thick, boolean side) {
        Vector3f d = new Vector3f((float) (cos(dir) * sin(tilt)), (float) cos(tilt), (float) (sin(dir) * sin(tilt)));
        Displays.rod(g, base.clone().add(0, -0.25, 0), d, len + 0.25f, thick, ice(), 4, 12, 45);
        if (side) {
            double sd = dir + U.rnd(-50, 50), st = tilt + U.rnd(15, 30);
            Vector3f d2 = new Vector3f((float) (cos(sd) * sin(st)), (float) cos(st), (float) (sin(sd) * sin(st)));
            Displays.rod(g, base.clone().add(cos(sd) * 0.15, -0.2, sin(sd) * 0.15), d2, len * 0.5f, thick * 0.7f, ice(), 4, 12, 45);
        }
    }

    static FrostSpikes spawn(Location c) {
        FrostSpikes f = new FrostSpikes();
        int n = 22;
        for (int i = 0; i < n; i++) {
            double a = i * 360.0 / n + U.rnd(-5, 5), r = U.rnd(6.6, 7.1);
            int delay = 6 + (i % 7);
            Sched.later(delay, () -> {
                if (f.over) return;
                Location b = ground(c, cos(a) * r, sin(a) * r);
                if (b == null) return;
                f.spike(b, a, U.rnd(14, 30), (float) U.rnd(1.3, 2.4), (float) U.rnd(0.36, 0.48), true);
                Fx.sound("block.amethyst_cluster.place", 0.5, 0.6 + U.rnd(0, 0.4), b);
                if (delay % 3 == 0) Fx.sound("block.glass.break", 0.3, 1.8, b);
            });
        }
        for (int i = 0; i < 12; i++) {
            double a = U.rnd(0, 360), r = U.rnd(1.6, 5.8);
            int delay = 3 + (int) (r * 1.2);
            Sched.later(delay, () -> {
                if (f.over) return;
                Location b = ground(c, cos(a) * r, sin(a) * r);
                if (b == null) return;
                f.spike(b, U.rnd(0, 360), U.rnd(8, 35), (float) U.rnd(0.45, 0.95), (float) U.rnd(0.22, 0.32), U.chance(40));
            });
        }
        return f;
    }

    /** the ice shatters outwards, piece by piece */
    void shatter() {
        over = true;
        List<Displays.Piece> ps = new ArrayList<>(g.pieces);
        g.pieces.clear();
        for (Displays.Piece p : ps) Sched.later((long) U.rnd(0, 6), () -> Displays.burst(p, 5, 0.7f));
        for (int i = 0; i < 6 && !ps.isEmpty(); i++) {
            Location at = ps.get((int) U.rnd(0, ps.size() - 0.001)).d.getLocation();
            Sched.later(i, () -> Fx.sound("block.glass.break", 0.6, 0.8 + U.rnd(0, 0.6), at));
        }
    }

    void removeNow() {
        over = true;
        g.removeNow();
    }
}
