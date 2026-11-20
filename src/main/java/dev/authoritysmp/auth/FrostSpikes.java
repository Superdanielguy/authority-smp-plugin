package dev.authoritysmp.auth;

import dev.authoritysmp.core.Displays;
import dev.authoritysmp.core.Fx;
import dev.authoritysmp.core.ModNet;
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

    static Vector3f dirOf(double dir, double tilt) {
        return new Vector3f((float) (cos(dir) * sin(tilt)), (float) cos(tilt), (float) (sin(dir) * sin(tilt)));
    }

    /**
     * one crystal: nested rods, each further along, thinner and turned 45 degrees from the last, so it tapers to a
     * faceted point; thick at the ground like the ice is bursting up out of it
     */
    void crystal(Location base, Vector3f d, float len, float thick, int grow) {
        Location b0 = base.clone().add(-d.x * 0.35, -0.35, -d.z * 0.35);
        float full = len + 0.35f;
        int n = len > 1.6f ? 4 : 3;
        for (int i = 0; i < n; i++) {
            float f = (float) i / n;
            Location at = b0.clone().add(d.x * full * f * 0.9, d.y * full * f * 0.9, d.z * full * f * 0.9);
            float l = full * (1 - f * 0.9f);
            float th = thick * (1 - f * 0.8f);
            BlockData bd = i == n - 1 ? (U.chance(50) ? ICE[0] : ICE[2]) : (i == 0 ? ICE[1] : ice());
            Displays.rod(g, at, d, l, th, bd, grow + i, 13, 45 * i + U.rnd(-8, 8));
        }
    }

    /** a big spike leaning out of the ring, with a smaller one or two splitting off its foot */
    void spike(Location base, double dir, double tilt, float len, float thick, int sides, int delay) {
        Vector3f d = dirOf(dir, tilt);
        crystal(base, d, len, thick, 3);
        // the mod bursts it out of the ground, makes it glint and shatters it at the thaw (tick 200 of the ring)
        if (ModNet.visuals()) ModNet.frostSpike(base, d, len, thick, Math.max(1, 200 - delay));
        for (int k = 0; k < sides; k++) {
            double sd = dir + (k == 0 ? -1 : 1) * U.rnd(20, 45), st = tilt + U.rnd(-10, 15);
            Location sb = base.clone().add(cos(sd) * 0.35, 0, sin(sd) * 0.35);
            crystal(sb, dirOf(sd, st), len * (float) U.rnd(0.4, 0.6), thick * 0.62f, 3);
        }
    }

    static FrostSpikes spawn(Location c) {
        FrostSpikes f = new FrostSpikes();
        // a wave out from the middle: small shards first, then the inner crown, then the big outer crown
        for (int i = 0; i < 10; i++) {
            double a = U.rnd(0, 360), r = U.rnd(1.8, 4.6);
            int delay = 2 + (int) (r * 0.9);
            f.later(c, a, r, delay, b -> f.spike(b, a + U.rnd(-30, 30), U.rnd(25, 50), (float) U.rnd(0.6, 1.1), (float) U.rnd(0.22, 0.32), 0, delay));
        }
        int inner = 16;
        for (int i = 0; i < inner; i++) {
            double a = i * 360.0 / inner + U.rnd(-6, 6), r = U.rnd(5.1, 5.7);
            int delay = 6 + (i % 3);
            f.later(c, a, r, delay, b -> f.spike(b, a, U.rnd(22, 38), (float) U.rnd(1.5, 2.4), (float) U.rnd(0.4, 0.55), U.chance(50) ? 1 : 0, delay));
        }
        int outer = 24;
        for (int i = 0; i < outer; i++) {
            double a = i * 360.0 / outer + 7 + U.rnd(-5, 5), r = U.rnd(6.4, 7.1);
            int delay = 9 + (i % 3);
            f.later(c, a, r, delay, b -> {
                f.spike(b, a, U.rnd(38, 58), (float) U.rnd(2.6, 3.8), (float) U.rnd(0.6, 0.82), 1 + (U.chance(40) ? 1 : 0), delay);
                Fx.sound("block.amethyst_cluster.place", 0.5, 0.5 + U.rnd(0, 0.4), b);
                if (U.chance(35)) Fx.sound("block.glass.break", 0.35, 1.5 + U.rnd(0, 0.4), b);
            });
        }
        return f;
    }

    interface At { void run(Location b); }

    void later(Location c, double a, double r, int delay, At run) {
        Sched.later(delay, () -> {
            if (over) return;
            Location b = ground(c, cos(a) * r, sin(a) * r);
            if (b != null) run.run(b);
        });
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
