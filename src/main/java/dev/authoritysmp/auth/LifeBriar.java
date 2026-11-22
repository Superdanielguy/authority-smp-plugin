package dev.authoritysmp.auth;

import dev.authoritysmp.Core;
import dev.authoritysmp.core.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

/** Briar Prison (Path of Verdancy) from life.sk. */
public final class LifeBriar implements Listener {

    // options
    static final double RADIUS = 5, SOUND = 1, RING_TIME = 8, RECATCH = 1, THICK = 0.7, THORN_DMG = 1;
    static final int POISON = 2, COOLDOWN = 60, COST = 40;

    static double cos(double d) { return Math.cos(Math.toRadians(d)); }

    static double sin(double d) { return Math.sin(Math.toRadians(d)); }

    static Location at(Location c, double x, double y, double z) { return c.clone().add(x, y, z); }

    static void dust(int n, int r, int g, int b, double sz, Location l, double off) {
        Fx.dust(n, Fx.rgb(r, g, b), sz, l, off > 0 ? U.vec(off, off, off) : null, 0, true);
    }

    static void dust(int n, Color c, double sz, Location l, double off) {
        Fx.dust(n, c, sz, l, off > 0 ? U.vec(off, off, off) : null, 0, true);
    }

    static boolean solid(Location l) { return l.getBlock().getType().isSolid(); }

    static boolean validTarget(Player p, Entity en) {
        if (en == p || !U.alive(en)) return false;
        if (en instanceof Player pl && (pl.getGameMode() == GameMode.SPECTATOR || pl.getGameMode() == GameMode.CREATIVE)) return false;
        if (en instanceof ArmorStand) return false;
        return !D.trusted(p, en);
    }

    // ================================================================== state

    static long ticksSince(Object o) { return o instanceof Long t0 ? (System.currentTimeMillis() - t0) / 50 : Long.MAX_VALUE; }

    public static boolean held(Entity e) {
        if (e == null) return false;
        Object at = Vars.get("-briar.at::" + D.u(e));
        if (at == null) return false;
        double len = Vars.num("-briar.len::" + D.u(e), RING_TIME);
        return ticksSince(at) < len * 20;
    }

    static boolean immune(Entity e) {
        Object rel = Vars.get("-briar.rel::" + D.u(e));
        if (rel == null) return false;
        if (ticksSince(rel) < RECATCH * 20) return true;
        Vars.delete("-briar.rel::" + D.u(e));
        return false;
    }

    // ================================================================== shapes

    static Location ground(Location l) {
        Location g = l.clone();
        for (int i = 0; i < 8; i++) {
            if (solid(at(g, 0, -0.5, 0))) return g;
            g = at(g, 0, -1, 0);
        }
        return g;
    }

    static void ring(Location c, double yy, double rad, int n, double rot, int cr, int cg, int cb, double sz) {
        Color col = Fx.rgb(cr, cg, cb);
        for (int i = 1; i <= n; i++) {
            double a = rot + i * 360.0 / n;
            Fx.dust(1, col, sz, at(c, cos(a) * rad, yy, sin(a) * rad), null, 0, true);
        }
    }

    static void groundRing(Location c, double rad) {
        long n = Math.round(rad * 5);
        for (int i = 1; i <= n; i++) {
            double a = i * 360.0 / n;
            Location q = at(c, cos(a) * rad, 0.15, sin(a) * rad);
            dust(1, 50, 160, 50, 1.2, q, 0);
            if (U.chance(25)) dust(1, 110, 60, 30, 0.9, q, 0);
        }
    }

    static void wave(Player p) {
        Location c = p.getLocation();
        Fx.dust(20, Fx.rgb(40, 170, 60), 1.6, c, U.vec(1.2, 0.2, 1.2), 0, true);
        Sched.repeat(6, 1, i -> {
            int lv = i;
            groundRing(c, RADIUS * lv / 6.0);
            double pt = 0.6 + lv * 0.12;
            Fx.sound("block.moss.break", SOUND, pt, c);
            Fx.sound("block.vine.step", 0.8 * SOUND, pt, c);
            return true;
        });
    }

    static void bud(Location c, double spin, boolean dying, double sc) {
        if (dying) {
            dust(2, 105, 75, 45, 0.9, c, 0.03);
            return;
        }
        ring(c, 0, 0.05 * sc, 3, spin, 190, 15, 40, 0.9);
        ring(c, 0.06 * sc, 0.12 * sc, 5, spin + 20, 225, 25, 55, 0.9);
        ring(c, 0.12 * sc, 0.09 * sc, 4, spin + 50, 250, 60, 90, 0.9);
        dust(1, 255, 150, 170, 0.8, at(c, 0, 0.1 * sc, 0), 0);
        dust(1, 60, 180, 60, 0.9, at(c, 0.1 * sc, -0.06 * sc, 0), 0);
        dust(1, 60, 180, 60, 0.9, at(c, -0.1 * sc, -0.06 * sc, 0), 0);
    }

    static void wrapVine(Location b, double rel, double spin, boolean dying) {
        long n = Math.round(rel / 0.07);
        n = Math.max(4, Math.min(36, n));
        double step = rel / n;
        for (int i = 1; i <= n; i++) {
            double hh = i * step, fr = hh / rel;
            double r = 0.4 + 0.03 * sin(hh * 320), a = spin + hh * 260;
            int cr = (int) Math.round(30 + 80 * fr), cg = (int) Math.round(125 + 95 * fr), cb = (int) Math.round(35 + 25 * fr);
            Location q1 = at(b, cos(a) * r, hh, sin(a) * r), q2 = at(b, cos(a + 120) * r, hh, sin(a + 120) * r), q3 = at(b, cos(a + 240) * r, hh, sin(a + 240) * r);
            if (dying) {
                dust(1, 125, 100, 48, 1.1, q1, 0);
                dust(1, 105, 80, 42, 1.1, q2, 0);
                dust(1, 90, 65, 38, 1.1, q3, 0);
            } else {
                dust(1, cr, cg, cb, 1.1, q1, 0);
                dust(1, cr - 15, cg - 25, cb, 1.1, q2, 0);
                dust(1, cr - 25, cg - 40, cb - 5, 1.1, q3, 0);
            }
            if (i % 7 == 0) dust(1, 100, 60, 28, 0.7, at(b, cos(a + 60) * (r + 0.12), hh, sin(a + 60) * (r + 0.12)), 0);
            if (i % 9 == 4 && !dying) dust(1, 110, 225, 85, 0.9, at(b, cos(a + 180) * (r + 0.16), hh, sin(a + 180) * (r + 0.16)), 0);
        }
    }

    /** holds a caught entity exactly on the wall */
    static void pin(LivingEntity t, double ax, double az, boolean force) {
        Location l = t.getLocation();
        double dx = ax - l.getX(), dz = az - l.getZ();
        double d = Math.sqrt(dx * dx + dz * dz);
        boolean go = !(!force && d <= 0.3);
        Location to = null;
        if (go) {
            to = at(l, dx, 0, dz);
            if (solid(to) || solid(at(to, 0, 1, 0))) go = false;
        }
        if (go) {
            t.teleport(to);
            if (force) t.setVelocity(new org.bukkit.util.Vector(0, 0, 0));
            else t.setVelocity(new org.bukkit.util.Vector(0, t.getVelocity().getY(), 0));
        } else if (force) t.setVelocity(new org.bukkit.util.Vector(0, 0, 0));
    }

    static Double base(LivingEntity e, Attribute a) {
        AttributeInstance i = e.getAttribute(a);
        return i == null ? null : i.getBaseValue();
    }

    static void setBase(LivingEntity e, Attribute a, double v) {
        AttributeInstance i = e.getAttribute(a);
        if (i != null) i.setBaseValue(v);
    }

    /** one target's whole ordeal: wrapped in vines for secs seconds */
    static void hold(Player p, LivingEntity t, double secs, double ax, double az, boolean pinIt) {
        String id = D.u(t);
        Vars.set("-briar.at::" + id, System.currentTimeMillis());
        Vars.set("-briar.len::" + id, secs);
        double sv = SOUND;
        int holdTicks = (int) Math.round(secs * 20), dstart = holdTicks - 15, rise = 10;
        double spin = U.rnd(0, 360);
        Location[] gr = {ground(t.getLocation())};
        int durTicks = (int) Math.round(secs * 20);
        U.potion(t, PotionEffectType.POISON, POISON, durTicks);
        U.potion(t, PotionEffectType.SLOWNESS, 10, durTicks);
        Double kb0 = base(t, Attribute.KNOCKBACK_RESISTANCE), js0 = base(t, Attribute.JUMP_STRENGTH);
        setBase(t, Attribute.KNOCKBACK_RESISTANCE, 1);
        setBase(t, Attribute.JUMP_STRENGTH, 0);
        if (pinIt) {
            pin(t, ax, az, true);
            gr[0] = ground(t.getLocation());
        }
        Location g0 = gr[0];
        Fx.sound("entity.evoker_fangs.attack", 0.56 * sv, 0.8, g0);
        Fx.sound("entity.player.attack.sweep", 0.7 * sv, 0.6, g0);
        Fx.sound("block.chain.place", 0.8 * sv, 0.6, g0);
        Fx.sound("entity.evoker_fangs.attack", 0.9 * sv, 1.2, g0);
        if (ModNet.visuals()) ModNet.caught(t, holdTicks);
        Fx.sound("block.roots.place", 0.8 * sv, 0.7, g0);
        Fx.sound("block.cave_vines.break", 0.72 * sv, 0.6, g0);
        Fx.sound("block.sweet_berry_bush.break", 0.64 * sv, 0.9, g0);
        Fx.dust(16, Fx.rgb(55, 150, 40), 1.5, g0, U.vec(0.7, 0.15, 0.7), 0, true);
        Fx.dust(10, Fx.rgb(95, 60, 30), 1.3, g0, U.vec(0.6, 0.1, 0.6), 0, true);
        Fx.draw(8, Particle.CRIT, g0, U.vec(0.4, 0.3, 0.4), 0.2, false);
        Sched.repeat(Math.max(holdTicks, 0), 1, i -> {
            if (!U.alive(t)) return false;
            int k = i + 1;
            if (pinIt) pin(t, ax, az, false);
            Location l = t.getLocation(), eye = t.getEyeLocation(), top = at(eye, 0, 0.3, 0);
            boolean dying = k > dstart;
            if (k <= 4) groundRing(gr[0], k * 0.5);
            boolean draw = k % 4 == 0 || (k <= rise && k % 2 == 0) || k == 1;
            if (draw) {
                gr[0] = ground(l);
                double gy = gr[0].getY();
                double full = (eye.getY() - gy) + 0.3;
                double rel = Math.min(full, k * 0.3);
                wrapVine(gr[0], rel, spin, dying);
                if (rel > 0.55) { double ang = spin + 130; bud(at(gr[0], cos(ang) * 0.44, 0.5, sin(ang) * 0.44), spin, dying, 1.2); }
                if (rel > 1.05) { double ang = spin + 20; bud(at(gr[0], cos(ang) * 0.44, 1, sin(ang) * 0.44), spin + 40, dying, 1.2); }
                if (rel > 1.5) { double ang = spin + 270; bud(at(gr[0], cos(ang) * 0.44, 1.5, sin(ang) * 0.44), spin + 80, dying, 1.2); }
                if (k >= 8) { double ang = spin + full * 260; bud(at(gr[0], cos(ang) * 0.44, full, sin(ang) * 0.44), spin + 20, dying, 1.7); }
                if (!dying && U.chance(40))
                    Fx.draw(1, Particle.CHERRY_LEAVES, at(eye, U.rnd(-0.45, 0.45), U.rnd(-0.3, 0.5), U.rnd(-0.45, 0.45)), null, 0, false);
            }
            if (k <= rise && k % 3 == 1) {
                double pt = 0.6 + k * 0.05;
                Fx.sound("block.vine.step", 0.56 * sv, pt, l);
                Fx.sound("block.cave_vines.break", 0.4 * sv, pt, l);
            }
            if (k == rise) {
                Fx.sound("block.amethyst_block.chime", 0.8 * sv, 1.5, top);
                Fx.sound("block.sweet_berry_bush.pick_berries", 0.64 * sv, 1.3, top);
                Fx.sound("entity.evoker.cast_spell", 0.32 * sv, 1.8, top);
                Fx.dust(6, Fx.rgb(220, 20, 50), 1, top, U.vec(0.25, 0.15, 0.25), 0, true);
            }
            if (k > rise) {
                if (k % 20 == 0) {
                    Fx.sound("block.vine.step", 0.48 * sv, 0.7 + U.rnd(0, 0.4), l);
                    Fx.sound("block.moss.break", 0.48 * sv, 0.7, l);
                }
                if (k % 40 == 0) Fx.sound("block.amethyst_block.chime", 0.24 * sv, 1.2 + U.rnd(0, 0.5), top);
            }
            if (k == dstart) {
                Fx.sound("block.azalea_leaves.break", 0.64 * sv, 0.6, l);
                Fx.sound("block.moss.break", 0.64 * sv, 0.5, l);
            }
            return true;
        }, () -> {
            U.removePotion(t, PotionEffectType.SLOWNESS);
            if (kb0 != null) setBase(t, Attribute.KNOCKBACK_RESISTANCE, kb0);
            if (js0 != null) setBase(t, Attribute.JUMP_STRENGTH, js0);
            Vars.delete("-briar.at::" + id);
            Vars.delete("-briar.len::" + id);
            Vars.set("-briar.rel::" + id, System.currentTimeMillis());
            Location end = t.getEyeLocation(), endtop = at(end, 0, 0.75, 0);
            Fx.dust(14, Fx.rgb(110, 85, 40), 1.3, end, U.vec(0.5, 0.9, 0.5), 0, true);
            Fx.dust(10, Fx.rgb(220, 20, 50), 1.3, endtop, U.vec(0.5, 0.35, 0.5), 0, true);
            Fx.draw(4, Particle.CHERRY_LEAVES, endtop, U.vec(0.4, 0.3, 0.4), 0, false);
            Fx.sound("block.roots.break", 0.8 * sv, 0.7, end);
            Fx.sound("block.vine.break", 0.8 * sv, 0.6, end);
            Fx.sound("block.cave_vines.break", 0.8 * sv, 0.5, end);
            Fx.sound("block.amethyst_cluster.break", 0.64 * sv, 1.2, endtop);
            Fx.sound("block.beacon.deactivate", 0.32 * sv, 1.8, end);
        });
    }

    // ================================================================== the prison ring

    /** one prison: ground samples, fake ground, bookkeeping */
    static final class Prison {
        final Player p;
        final Location c;
        final double[] gy = new double[49];
        final Ground ground;
        Prison(Player p, Location c) { this.p = p; this.c = c; this.ground = new Ground(p, c); }

        /** ground height at any angle of the ring (blends between the 48 samples) */
        double ringY(double a) {
            double f = a / 7.5;
            double i0d = Math.floor(f), fr = f - i0d;
            int i1 = (int) U.mod(i0d + 1, 48) + 1, i0 = (int) U.mod(i0d, 48) + 1;
            return gy[i0] + (gy[i1] - gy[i0]) * fr;
        }
    }

    static double ringGround(Location q) {
        double y0 = q.getY();
        for (int i = 1; i <= 10; i++) if (solid(at(q, 0, -i, 0))) return y0 - i + 1;
        return y0 - 2;
    }

    static final int GROW = 52;

    static void miniRose(Location c, double spin, boolean dying, double sc) {
        if (dying) {
            double s = sc * 0.7;
            Location w = at(c, 0, -0.12, 0);
            ring(w, 0, 0.3 * s, 6, spin, 120, 80, 48, 1.1);
            ring(w, 0.07 * s, 0.2 * s, 5, spin + 25, 92, 58, 42, 1.1);
        } else {
            ring(c, -0.11, 0.1 * sc, 3, spin + 60, 45, 150, 45, 1);
            if (sc > 0.8) ring(c, -0.02, 0.36 * sc, 6, spin + 10, 150, 0, 28, 1.1);
            ring(c, 0.05 * sc, 0.28 * sc, 7, spin, 190, 5, 36, 1.2);
            ring(c, 0.12 * sc, 0.19 * sc, 6, spin + 25, 220, 18, 52, 1.25);
            ring(c, 0.18 * sc, 0.1 * sc, 4, spin + 50, 242, 50, 78, 1.2);
            dust(1, 255, 150, 168, 1, at(c, 0, 0.22 * sc, 0), 0);
        }
    }

    static void cane(Prison pr, double a, boolean dying, double sd, boolean bud, double hg, double cl, double sz) {
        Location c = pr.c;
        double rad = RADIUS, cy = c.getY();
        double hb = (pr.ringY(a) - cy) + 0.12;
        double ca = cos(a), sa = sin(a), reach = hg * 2.1;
        Color s1 = Fx.rgb(48, 165, 55), s2 = Fx.rgb(18, 100, 36), th = Fx.rgb(112, 66, 30), tip = Fx.rgb(232, 212, 165), lf = Fx.rgb(100, 220, 78);
        if (dying) {
            s1 = Fx.rgb(128, 102, 48);
            s2 = Fx.rgb(88, 64, 38);
            th = Fx.rgb(95, 60, 35);
            tip = Fx.rgb(150, 120, 80);
        }
        for (int i = 0; i < 11; i++) {
            double h = i * 0.2;
            if (h > reach) continue;
            double ro = rad - 0.3 * (h / 2.1) * (h / 2.1);
            double t = h * 300, ox = 0.1 * cos(t), ot = 0.1 * sin(t);
            Location q1 = at(c, ca * (ro + ox) - sa * ot, hb + h, sa * (ro + ox) + ca * ot);
            Location q2 = at(c, ca * (ro - ox) + sa * ot, hb + h, sa * (ro - ox) - ca * ot);
            dust(1, s1, 1.4 * sz, q1, 0.03);
            dust(1, s2, 1.4 * sz, q2, 0.03);
            if (i % 3 == 1) {
                int sdd = i % 2 == 0 ? -1 : 1;
                dust(1, th, 0.85, at(c, ca * (ro + sdd * 0.26), hb + h + 0.04, sa * (ro + sdd * 0.26)), 0);
                dust(1, tip, 0.5, at(c, ca * (ro + sdd * 0.4), hb + h + 0.05, sa * (ro + sdd * 0.4)), 0);
            }
            if (!dying && i % 4 == 2) {
                dust(1, lf, 1, at(c, ca * ro + sa * 0.2, hb + h + 0.1, sa * ro - ca * 0.2), 0);
                dust(1, lf, 1, at(c, ca * ro - sa * 0.2, hb + h + 0.1, sa * ro + ca * 0.2), 0);
            }
        }
        double lt = 0.3 * (reach / 2.1) * (reach / 2.1);
        if (hg < 1 && !dying) {
            Location tp = at(c, ca * (rad - lt), hb + reach + 0.06, sa * (rad - lt));
            dust(1, 190, 255, 130, 1.5, tp, 0);
            dust(2, 235, 255, 175, 0.8, tp, 0.1);
        }
        if (cl > 0) {
            double ht = hb + reach;
            Location qe = null;
            for (int j = 0; j < 6; j++) {
                if (!(j <= 5 * cl)) continue;
                double ph = j * 55, sh = 1 - ph / 500;
                double tt = sd * 0.28 * (1 - cos(ph) * sh), cv = ht + 0.28 * sin(ph) * sh;
                Location q = at(c, ca * (rad - lt) - sa * tt, cv, sa * (rad - lt) + ca * tt);
                dust(1, j % 2 == 0 ? s1 : s2, 1.2 * sz, q, 0.03);
                if (cl < 1 && j + 1 > 5 * cl) dust(1, 190, 255, 130, 1, q, 0);
                if (j == 5) qe = q;
            }
            if (bud && cl >= 1 && !dying && qe != null) miniRose(qe, a * 3, false, 0.42);
        }
    }

    static void span(Prison pr, double a0, boolean fwd, double wl, double hs, boolean dying, double sz) {
        Location c = pr.c;
        double rad = RADIUS, cy = c.getY();
        int n = (int) Math.floor(wl * 5);
        if (!fwd) n = (int) Math.floor(wl * 4.999);
        Color vA1 = Fx.rgb(46, 162, 54), vA2 = Fx.rgb(30, 128, 44), vB1 = Fx.rgb(26, 112, 40), vB2 = Fx.rgb(38, 140, 48);
        Color vM1 = Fx.rgb(64, 128, 44), vM2 = Fx.rgb(84, 104, 42), vG1 = Fx.rgb(96, 62, 34), vG2 = Fx.rgb(58, 100, 40);
        Color cTh = Fx.rgb(112, 66, 30), cTip = Fx.rgb(232, 212, 165), cLf = Fx.rgb(108, 228, 84), cLd = Fx.rgb(40, 150, 52), cLead = Fx.rgb(190, 255, 130);
        if (dying) {
            vA1 = Fx.rgb(128, 102, 48); vA2 = Fx.rgb(100, 76, 42); vB1 = Fx.rgb(88, 64, 38); vB2 = Fx.rgb(112, 88, 44);
            vM1 = Fx.rgb(106, 82, 44); vM2 = Fx.rgb(80, 60, 38); vG1 = Fx.rgb(84, 58, 34); vG2 = Fx.rgb(70, 52, 32);
            cTh = Fx.rgb(95, 60, 35); cTip = Fx.rgb(160, 130, 90);
        }
        for (int j = 1; j <= n; j++) {
            int i = fwd ? j : 10 - j;
            double u = i / 10.0, a = a0 + 22.5 * u;
            double gy = pr.ringY(a) - cy, ca = cos(a), sa = sin(a);
            double wv = 0.13 * cos(180 * u);
            double na = 0.22 + 1.68 * u, nb = 1.9 - 1.68 * u, nm = 1.06 + 0.1 * sin(720 * u), ng = 0.14 + 0.05 * sin(540 * u);
            double ra = (rad + wv) - 0.3 * (na / 2.1) * (na / 2.1);
            double rb = (rad - wv) - 0.3 * (nb / 2.1) * (nb / 2.1);
            double rm = (rad + 0.09 * sin(720 * u)) - 0.3 * (nm / 2.1) * (nm / 2.1);
            double rg = rad + 0.06 * sin(540 * u);
            double ya = gy + na * hs, yb = gy + nb * hs, ym = gy + nm * hs, yg = gy + ng;
            Location qa = at(c, ca * ra, ya, sa * ra), qb = at(c, ca * rb, yb, sa * rb), qm = at(c, ca * rm, ym, sa * rm), qg = at(c, ca * rg, yg, sa * rg);
            if (i % 2 == 0) {
                dust(1, vA1, 1.6 * sz, qa, 0.05);
                dust(1, vB2, 1.6 * sz, qb, 0.05);
                dust(1, vM1, 1.5 * sz, qm, 0.05);
                dust(1, vG1, 1.4 * sz, qg, 0.05);
            } else {
                dust(1, vA2, 1.6 * sz, qa, 0.05);
                dust(1, vB1, 1.6 * sz, qb, 0.05);
                dust(1, vM2, 1.5 * sz, qm, 0.05);
                dust(1, vG2, 1.4 * sz, qg, 0.05);
            }
            if (i % 5 == 2) {
                dust(1, cTh, 0.85, at(c, ca * (ra + 0.24), ya + 0.03, sa * (ra + 0.24)), 0);
                dust(1, cTip, 0.5, at(c, ca * (ra + 0.38), ya + 0.05, sa * (ra + 0.38)), 0);
            }
            if (i % 5 == 4) {
                dust(1, cTh, 0.85, at(c, ca * (rb - 0.24), yb + 0.03, sa * (rb - 0.24)), 0);
                dust(1, cTip, 0.5, at(c, ca * (rb - 0.38), yb + 0.05, sa * (rb - 0.38)), 0);
            }
            if (i % 4 == 1) dust(1, cTh, 0.8, at(c, ca * (rm + 0.2), ym + 0.12, sa * (rm + 0.2)), 0);
            if (!dying) {
                if (i == 3 || i == 8) {
                    dust(1, cLf, 1.1, at(c, ca * ra - sa * 0.2, ya + 0.1, sa * ra + ca * 0.2), 0);
                    dust(1, cLd, 1.1, at(c, ca * ra + sa * 0.2, ya + 0.1, sa * ra - ca * 0.2), 0);
                }
                if (i == 2 || i == 7) {
                    dust(1, cLf, 1.1, at(c, ca * rb + sa * 0.2, yb + 0.1, sa * rb - ca * 0.2), 0);
                    dust(1, cLd, 1.1, at(c, ca * rb - sa * 0.2, yb + 0.1, sa * rb + ca * 0.2), 0);
                    dust(1, cLf, 1.1, at(c, ca * rg, yg + 0.13, sa * rg), 0);
                }
            }
            if (j == n && wl < 1 && !dying) {
                dust(1, cLead, 1.2, qa, 0);
                dust(1, cLead, 1.2, qb, 0);
                dust(1, cLead, 1, qm, 0);
            }
        }
    }

    static double clamp01(double x) { return Math.min(Math.max(x, 0), 1); }

    static void sector(Prison pr, int m, int k, boolean dying) {
        Location c = pr.c;
        double rad = RADIUS, cy = c.getY();
        double ac = 6 + m * 22.5;
        double t0 = 4 + U.mod(m * 5, 16), s = k - t0;
        double g = clamp01(s / 14), hg = 1 - (1 - g) * (1 - g) * (1 - g);
        double cl = clamp01((s - 10) / 10), wl = clamp01((s - 3) / 18), bl = clamp01((s - 21) / 10);
        double sz = 0.8 + 0.2 * clamp01((s - 12) / 20);
        double sd = 1;
        boolean bud = false;
        if (m % 2 == 1) { sd = -1; bud = true; }
        cane(pr, ac, dying, sd, bud, hg, cl, sz);
        if (wl > 0) {
            span(pr, ac, true, wl, hg, dying, sz);
            span(pr, ac - 22.5, false, wl, hg, dying, sz);
        }
        boolean dr = !(s < 32 && U.mod(k + m, 8) != 0);
        if (bl > 0 && dr) {
            double ar = ac + 11.25;
            double gy = pr.ringY(ar) - cy;
            double rr = rad - 0.3 * (1.06 / 2.1) * (1.06 / 2.1);
            Location top = at(c, cos(ar) * rr, gy + 1.06, sin(ar) * rr);
            double rs = m % 2 == 1 ? 0.25 + 0.6 * bl : 0.3 + 1.05 * bl;
            miniRose(top, m * 40, dying, rs);
            if (bl >= 1) {
                if (dying) { if (U.chance(40)) Fx.draw(1, Particle.CHERRY_LEAVES, top, U.vec(0.3, 0.4, 0.3), 0, false); }
                else if (U.chance(14)) Fx.draw(1, Particle.CHERRY_LEAVES, top, U.vec(0.25, 0.1, 0.25), 0, false);
            }
        }
    }

    /** a few motes drifting off a finished cane: pollen, a petal, a glint of sap */
    static void sectorMotes(Prison pr, int m) {
        Location c = pr.c;
        double a = 6 + m * 22.5 + U.rnd(-8, 8), h = U.rnd(0.4, 2.2);
        double gy = pr.ringY(a) - c.getY(), rr = RADIUS - 0.3 * (h / 2.2) * (h / 2.2);
        Location q = at(c, cos(a) * rr, gy + h, sin(a) * rr);
        if (U.chance(50)) dust(1, 255, 236, 150, 0.6, q, 0.15);
        else dust(1, 220, 25, 55, 0.7, q, 0.1);
    }

    static void tremor(Prison pr, int m, double s) {
        Location c = pr.c;
        double ac = 6 + m * 22.5;
        double gy = pr.ringY(ac) - c.getY();
        Location b = at(c, cos(ac) * RADIUS, gy + 0.1, sin(ac) * RADIUS);
        Fx.dust(3, Fx.rgb(98, 64, 34), 1.2, b, U.vec(0.28, 0.04, 0.28), 0, true);
        if (s == -3) {
            for (int j = 0; j < 3; j++) {
                double cr = j * 120 + m * 37;
                for (int d = 1; d <= 3; d++) dust(1, 50, 34, 22, 0.9, at(b, cos(cr) * 0.24 * d, -0.05, sin(cr) * 0.24 * d), 0);
            }
            Fx.sound("block.gravel.break", 0.35 * SOUND, 0.5 + U.rnd(0, 0.3), b);
        }
    }

    static void sprout(Prison pr, int m) {
        Location c = pr.c;
        double sv = SOUND, ac = 6 + m * 22.5, gy = pr.ringY(ac);
        Location b = at(c, cos(ac) * RADIUS, (gy - c.getY()) + 0.1, sin(ac) * RADIUS);
        Fx.dust(8, Fx.rgb(98, 64, 34), 1.4, b, U.vec(0.3, 0.12, 0.3), 0, true);
        Fx.dust(5, Fx.rgb(60, 165, 45), 1.4, b, U.vec(0.25, 0.2, 0.25), 0, true);
        Fx.draw(3, Particle.CRIT, b, U.vec(0.2, 0.2, 0.2), 0.15, false);
        for (int j = 0; j < 8; j++) {
            double ra = j * 45;
            dust(1, 120, 85, 45, 1.1, at(b, cos(ra) * 0.5, 0.05, sin(ra) * 0.5), 0);
        }
        double pt = 0.6 + U.rnd(0, 0.4);
        Fx.sound("block.roots.place", 0.7 * sv, pt, b);
        Fx.sound("entity.evoker_fangs.attack", 0.45 * sv, 0.9 + U.rnd(0, 0.3), b);
        Fx.sound("block.hanging_roots.place", 0.6 * sv, pt, b);
        if (m % 2 == 0) Fx.sound("block.cave_vines.break", 0.5 * sv, pt, b);
        if (m % 4 == 1) Fx.sound("block.grass.break", 0.6 * sv, 0.6 + pt, b);
    }

    static void burst(Prison pr, int m) {
        Location c = pr.c;
        double ar = 6 + m * 22.5 + 11.25;
        double gy = pr.ringY(ar) - c.getY();
        double rr = RADIUS - 0.3 * (1.06 / 2.1) * (1.06 / 2.1);
        Location q = at(c, cos(ar) * rr, gy + 1.06, sin(ar) * rr);
        Fx.dust(8, Fx.rgb(255, 150, 170), 0.9, q, U.vec(0.22, 0.22, 0.22), 0, true);
        Fx.draw(3, Particle.CHERRY_LEAVES, q, U.vec(0.3, 0.2, 0.3), 0, false);
        Fx.sound("block.azalea_leaves.break", 0.3 * SOUND, 1.2 + U.rnd(0, 0.5), q);
    }

    static void seal(Prison pr) {
        Location c = pr.c;
        for (int m = 0; m < 16; m++) {
            double ac = 6 + m * 22.5;
            double gy = pr.ringY(ac) - c.getY();
            double rr = RADIUS - 0.3;
            Location q = at(c, cos(ac) * rr, gy + 2.2, sin(ac) * rr);
            Fx.dust(3, Fx.rgb(255, 238, 175), 0.9, q, U.vec(0.1, 0.1, 0.1), 0, true);
            if (m % 2 == 0) Fx.draw(1, Particle.CHERRY_LEAVES, q, null, 0, false);
        }
    }

    static void ringTick(Prison pr, int k, boolean dying) {
        for (int m = 0; m < 16; m++) {
            int t0 = 4 + (int) U.mod(m * 5, 16);
            if (k < t0 - 4) continue;
            if (k < t0) {
                tremor(pr, m, k - t0);
                continue;
            }
            if (k == t0) sprout(pr, m);
            if (k == t0 + 31) burst(pr, m);
            boolean draw;
            if (k < t0 + 32) draw = U.mod(k + m, 4) == 0;
            else if (dying) draw = U.mod(k, 5) == U.mod(m, 5);
            else draw = U.mod(k, 12) == U.mod(m, 12);
            // the canes, lattice and roses are real 3D shapes now (BriarWall); only a few motes of colour on top
            if (draw && k >= t0 + 32 && !dying && U.chance(20)) sectorMotes(pr, m);
        }
    }

    static void ringCatch(Prison pr, int left, int k) {
        Player p = pr.p;
        Location c = pr.c;
        double rad = RADIUS, cx = c.getX(), cz = c.getZ();
        for (LivingEntity en : U.nearLiving(c, RADIUS + 6)) {
            if (!validTarget(p, en) || held(en) || immune(en)) continue;
            double dx = en.getLocation().getX() - cx, dz = en.getLocation().getZ() - cz;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (!(Math.abs(d - rad) < THICK)) continue;
            double cs = Math.min(Math.max(dx / d, -1), 1);
            double a = Math.toDegrees(Math.acos(cs));
            if (dz < 0) a = 360 - a;
            double mi = U.mod(Math.round((a - 6) / 22.5), 16);
            if (!(k >= 12 + U.mod(mi * 5, 16))) continue;
            double gy = pr.ringY(a), ey = en.getLocation().getY();
            if (!(ey >= gy - 1.5) || !(ey <= gy + 2.5)) continue;
            double secs = left / 20.0;
            double ax = cx + cos(a) * rad, az = cz + sin(a) * rad;
            hold(p, en, secs, ax, az, true);
            if (en instanceof Player pl) Txt.actionbar(pl, "<##D6264F>The briars have caught you!");
        }
    }

    // ================================================================== the ground (fake blocks)

    static final class Ground {
        final Player p;
        final Location c;
        final Map<String, Location> tc = new LinkedHashMap<>();
        final Map<String, Integer> tf = new HashMap<>(), tg = new HashMap<>();
        final Map<String, Double> tr = new HashMap<>(), tj = new HashMap<>();
        final Set<String> tb = new HashSet<>(), tx = new HashSet<>(), tz = new HashSet<>();
        final Map<UUID, Player> tv = new LinkedHashMap<>();

        Ground(Player p, Location c) { this.p = p; this.c = c.clone(); }

        static BlockData floorData(int code) {
            return switch (code) {
                case 1 -> Material.PODZOL.createBlockData();
                case 2 -> Material.MOSS_BLOCK.createBlockData();
                case 3 -> Material.ROOTED_DIRT.createBlockData();
                case 5 -> Material.COARSE_DIRT.createBlockData();
                case 6 -> Material.MUDDY_MANGROVE_ROOTS.createBlockData();
                default -> Material.MANGROVE_ROOTS.createBlockData();
            };
        }

        static BlockData decorData(int code) {
            return switch (code) {
                case 1 -> Material.SWEET_BERRY_BUSH.createBlockData();
                case 2 -> Material.DEAD_BUSH.createBlockData();
                case 3 -> Material.FERN.createBlockData();
                case 4 -> Material.WITHER_ROSE.createBlockData();
                case 5 -> Material.POPPY.createBlockData();
                default -> Material.MOSS_CARPET.createBlockData();
            };
        }

        static int rollFloor(double e) {
            double x = U.rnd(0, 1);
            if (e > 0.75) {
                if (x < 0.4) return 4;
                if (x < 0.55) return 6;
            }
            if (x < 0.3) return 1;
            if (x < 0.55) return 2;
            if (x < 0.7) return 3;
            if (x < 0.82) return 4;
            if (x < 0.92) return 5;
            return 6;
        }

        static int rollDecor(double e) {
            double x = U.rnd(0, 1), y = U.rnd(0, 1), dens = 0.3 + 0.5 * e;
            if (x > dens) return 0;
            if (e > 0.7 && y < 0.6) return 1;
            if (y < 0.4) return 1;
            if (y < 0.55) return 2;
            if (y < 0.75) return 3;
            if (y < 0.83) return 4;
            if (y < 0.92) return 6;
            return 3;
        }

        List<Player> viewers() {
            List<Player> vs = new ArrayList<>();
            for (Player pl : Bukkit.getOnlinePlayers())
                if (pl.getWorld() == c.getWorld() && pl.getLocation().distance(c) < 64) vs.add(pl);
            return vs;
        }

        static void see(Collection<Player> v, Location l, BlockData d) {
            for (Player pl : v) if (pl.isOnline() && pl.getWorld() == l.getWorld()) pl.sendBlockChange(l, d);
        }

        static void real(Collection<Player> v, Location l) { see(v, l, l.getBlock().getBlockData()); }

        static void putDecor(List<Player> fr, List<Player> fo, Location fl, int dc) {
            if (dc <= 0) return;
            Location up = at(fl, 0, 1, 0);
            see(fr, up, decorData(dc == 1 ? 5 : dc));
            see(fo, up, decorData(dc));
        }

        void resend(Player pl, boolean fr) {
            List<Player> one = List.of(pl);
            for (var en : tc.entrySet()) {
                String k = en.getKey();
                see(one, en.getValue(), floorData(tf.get(k)));
                if (tb.contains(k)) {
                    int dc = tg.get(k);
                    if (dc > 0) {
                        if (fr && dc == 1) dc = 5;
                        see(one, at(en.getValue(), 0, 1, 0), decorData(dc));
                    }
                }
            }
        }

        void add(String key, double dx, double dz, double e, double d, List<Player> v) {
            Location l = at(c, dx, 2, dz);
            boolean found = false;
            for (int i = 0; i < 14; i++) {
                if (solid(l) && !solid(at(l, 0, 1, 0))) { found = true; break; }
                l = at(l, 0, -1, 0);
            }
            if (!found) return;
            int dc = 0;
            if (at(l, 0, 1, 0).getBlock().getType().isAir()) dc = rollDecor(e);
            int fc = rollFloor(e);
            tc.put(key, l);
            tf.put(key, fc);
            tg.put(key, dc);
            tr.put(key, d);
            tj.put(key, U.rnd(-0.6, 0.6));
            see(v, l, floorData(fc));
        }

        static String key(double wx, double wz) { return (long) Math.floor(wx) + "_" + (long) Math.floor(wz); }

        void row(double dx, double rr, List<Player> v) {
            int n = (int) Math.ceil(rr) + 2, rows = 2 * n + 1;
            double cx = c.getX(), cz = c.getZ();
            double wx = Math.floor(cx) + dx, ex = (wx + 0.5) - cx;
            for (int i = 1; i <= rows; i++) {
                int dz = i - 1 - n;
                double wz = Math.floor(cz) + dz, ez = (wz + 0.5) - cz;
                double d = Math.sqrt(ex * ex + ez * ez);
                String key = key(wx, wz);
                if (!tc.containsKey(key) && d < rr) add(key, dx, dz, d / (RADIUS + 0.5), d, v);
            }
        }

        void bloom(double br, List<Player> fr, List<Player> fo) {
            for (var en : tc.entrySet()) {
                String k = en.getKey();
                if (tb.contains(k) || tr.get(k) > br) continue;
                tb.add(k);
                int dc = tg.get(k);
                if (dc > 0) {
                    putDecor(fr, fo, en.getValue(), dc);
                    if (dc == 1) Fx.dust(2, Fx.rgb(60, 165, 45), 1, at(en.getValue(), 0, 1.2, 0), U.vec(0.3, 0.1, 0.3), 0, true);
                }
            }
        }

        void sync(double rr, double br) {
            List<Player> vs = viewers(), fr = new ArrayList<>(), fo = new ArrayList<>();
            for (Player pl : vs) {
                boolean f = pl == p || D.trusted(p, pl);
                (f ? fr : fo).add(pl);
                if (!tv.containsKey(pl.getUniqueId())) {
                    tv.put(pl.getUniqueId(), pl);
                    resend(pl, f);
                }
            }
            int n = (int) Math.ceil(rr) + 2, rows = 2 * n + 1;
            for (int i = 1; i <= rows; i++) row(i - 1 - n, rr, vs);
            bloom(br, fr, fo);
        }

        void thorns() {
            for (LivingEntity en : U.nearLiving(c, RADIUS + 1)) {
                if (!validTarget(p, en)) continue;
                Location el = en.getLocation();
                String key = key(el.getX(), el.getZ());
                if (!tb.contains(key) || !Objects.equals(tg.get(key), 1)) continue;
                double fy = tc.get(key).getY();
                if (!(Math.abs(el.getY() - (fy + 1)) < 1.3)) continue;
                U.damage(en, THORN_DMG, DamageType.SWEET_BERRY_BUSH);
                Fx.sound("entity.player.hurt_sweet_berry_bush", 0.8 * SOUND, 1, en);
                Fx.dust(3, Fx.rgb(200, 30, 50), 0.9, at(el, 0, 0.4, 0), U.vec(0.2, 0.2, 0.2), 0, true);
            }
        }

        List<Player> seen() {
            List<Player> vs = new ArrayList<>();
            for (Player pl : tv.values()) if (pl.isOnline()) vs.add(pl);
            return vs;
        }

        void fade(double gr) {
            List<Player> vs = seen();
            int n = 18;
            Sched.repeat(n + 3, 2, i0 -> {
                int i = i0;
                double pf = ((gr + 1.2) * (1 - ((double) i / n))) - 0.7;
                double ff = ((gr + 1.2) * (1 - ((i - 3.0) / n))) - 0.7;
                for (var en : tc.entrySet()) {
                    String k = en.getKey();
                    double t = tr.get(k) + tj.get(k);
                    if (t >= pf && tx.add(k) && tg.get(k) > 0) real(vs, at(en.getValue(), 0, 1, 0));
                    if (t >= ff && tz.add(k)) real(vs, en.getValue());
                }
                return true;
            }, this::clear);
        }

        void clear() {
            List<Player> vs = seen();
            for (var en : tc.entrySet()) {
                real(vs, en.getValue());
                if (tg.get(en.getKey()) > 0) real(vs, at(en.getValue(), 0, 1, 0));
            }
            tc.clear(); tf.clear(); tg.clear(); tr.clear(); tj.clear(); tb.clear(); tx.clear(); tz.clear(); tv.clear();
        }
    }

    // ================================================================== cast

    static void prison(Player p) {
        Location c = p.getLocation();
        Prison pr = new Prison(p, c);
        double rad = RADIUS, gro = rad + 0.5, sv = SOUND;
        for (int i = 1; i <= 48; i++) {
            double a = (i - 1) * 7.5;
            pr.gy[i] = ringGround(at(c, cos(a) * rad, 2, sin(a) * rad));
        }
        int gr = GROW;
        int life = (int) Math.round(RING_TIME * 20) + gr;
        boolean[] fading = {false};
        if (ModNet.visuals()) ModNet.briar(c, rad, life, gr);
        BriarWall wall = BriarWall.build(pr, rad);
        Sched.repeat(life, 1, i -> {
            int k = i;
            if (!p.isOnline() || !U.alive(p)) return false;
            boolean dying = k > life - 20;
            ringTick(pr, k, dying);
            int gt = 10;
            if (k <= gt + 4) {
                double fw = gro * Math.min(1, (k + 1.0) / gt);
                double bw = gro * Math.min(1, Math.max(0, k - 3.0) / gt);
                pr.ground.sync(fw, bw);
            } else if (!dying && k % 20 == 0) pr.ground.sync(gro, gro);
            if (k == life - 20) {
                fading[0] = true;
                pr.ground.fade(gro);
                wall.wither(18);
            }
            if (k % 10 == 5 && k > 8 && !dying) pr.ground.thorns();
            if (!dying) ringCatch(pr, life - k, k);
            if (k >= 6 && k <= gr && k % 4 == 2) {
                double sa = U.rnd(0, 360);
                Location sp = at(c, cos(sa) * rad, 0.8, sin(sa) * rad);
                double pt = 0.6 + k * 0.02;
                Fx.sound("block.vine.step", 0.6 * sv, pt, sp);
                Fx.sound("block.moss.break", 0.4 * sv, pt, sp);
            }
            if (k == gr) {
                seal(pr);
                Fx.sound("block.respawn_anchor.charge", 0.6 * sv, 1.4, c);
                Fx.sound("entity.illusioner.cast_spell", 0.6 * sv, 1.2, c);
                Fx.sound("block.amethyst_block.chime", 0.6 * sv, 1.5, c);
                Fx.sound("block.azalea_leaves.break", 0.5 * sv, 1.2, c);
            }
            if (k % 40 == 0) {
                double sa = U.rnd(0, 360);
                Location sp = at(c, cos(sa) * rad, 1, sin(sa) * rad);
                Fx.sound("block.vine.step", 0.5 * sv, 0.7 + U.rnd(0, 0.4), sp);
                Fx.sound("block.moss.break", 0.4 * sv, 0.7, sp);
            }
            if (k == life - 20) {
                Fx.sound("block.azalea_leaves.break", 0.8 * sv, 0.6, c);
                Fx.sound("block.moss.break", 0.8 * sv, 0.5, c);
            }
            return true;
        }, () -> {
            if (!fading[0]) { pr.ground.fade(gro); wall.wither(10); }
            Location cu = at(c, 0, 1.2, 0);
            ring(c, 0.3, rad, 36, 0, 110, 85, 40, 1.4);
            ring(c, 1.1, rad, 36, 5, 110, 85, 40, 1.3);
            ring(c, 1.9, rad, 30, 10, 220, 20, 50, 1.2);
            Fx.draw(24, Particle.CHERRY_LEAVES, cu, U.vec(3, 1, 3), 0, false);
            Fx.sound("block.roots.break", sv, 0.7, c);
            Fx.sound("entity.warden.dig", 0.7 * sv, 1.6, c);
            Fx.sound("block.cave_vines.break", 0.8 * sv, 0.5, c);
            Fx.sound("block.amethyst_cluster.break", 0.6 * sv, 1.2, cu);
            Fx.sound("block.beacon.deactivate", 0.32 * sv, 1.8, c);
        });
    }

    static void cast(Player p) {
        if (!D.isAuth(p, 4) || !D.skill(p, "life.skill.briarprison")) return;
        if (!D.elixirGe(p, COST) || !Vars.le(D.cdKey(p, 4, 7), 0)) return;
        if (held(p)) return;
        Vars.set(D.cdKey(p, 4, 7), COOLDOWN);
        D.takeElixir(p, COST);
        double sv = SOUND;
        Fx.sound("entity.evoker.prepare_summon", sv, 0.8, p);
        Fx.sound("block.roots.place", 1.4 * sv, 0.6, p);
        Fx.sound("block.beacon.activate", 0.5 * sv, 1.6, p);
        // the ground splits open
        Fx.sound("entity.warden.dig", 0.9 * sv, 1.3, p);
        Fx.sound("block.rooted_dirt.break", 1.2 * sv, 0.5, p);
        Fx.sound("entity.evoker_fangs.attack", 0.8 * sv, 0.6, p);
        Fx.sound("block.hanging_roots.place", 1.2 * sv, 0.5, p);
        wave(p);
        prison(p);
    }

    // ================================================================== events

    @EventHandler
    public void join(PlayerJoinEvent e) { setBase(e.getPlayer(), Attribute.KNOCKBACK_RESISTANCE, 0); }

    @EventHandler
    public void stunned(EntityDamageByEntityEvent e) {
        Entity a = Core.attacker(e);
        if (a == null || !Vars.has("-briar.at::" + D.u(a))) return;
        if (held(a)) e.setCancelled(true);
    }
}
