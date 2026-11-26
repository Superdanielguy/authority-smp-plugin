package dev.authoritysmp.core;

import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/** The shared particle shapes and helpers from authorityMain.sk. */
public final class Shapes {
    private Shapes() {}

    private static final Color DARK = Color.fromRGB(50, 50, 50);

    /** coloredRing(p, t, r, s, et=1, compact=1) */
    public static void coloredRing(Location p, Color t, double r, int s, int et, double compact) {
        ring(p, s, et, compact, false, (loc) -> {
            Fx.dust(1, t, r, loc, null, 0, true);
            Fx.dust(1, DARK, r, loc, null, 0, true);
        });
    }

    public static void coloredRing(Location p, Color t, double r, int s) { coloredRing(p, t, r, s, 1, 1); }

    /** particleRing(p, t, s, et=1, compact=1) */
    public static void particleRing(Location p, Particle t, int s, int et, double compact) {
        ring(p, s, et, compact, false, (loc) -> Fx.draw(1, t, loc, null, 0, data(t), true));
    }

    public static void particleRing(Location p, Particle t, int s) { particleRing(p, t, s, 1, 1); }

    /** coloredRingSlow(p, t, r, s, et=1, compact=1) - same as coloredRing with half the radius steps */
    public static void coloredRingSlow(Location p, Color t, double r, int s, int et, double compact) {
        ring(p, s, et, compact, true, (loc) -> {
            Fx.dust(1, t, r, loc, null, 0, true);
            Fx.dust(1, DARK, r, loc, null, 0, true);
        });
    }

    public static void coloredRingSlow(Location p, Color t, double r, int s) { coloredRingSlow(p, t, r, s, 1, 1); }

    private static void ring(Location p0, int s, int et, double compact, boolean slow, java.util.function.Consumer<Location> draw) {
        Location p = p0.clone();
        Vector[] a = new Vector[s + 1], b = new Vector[s + 1];
        Sched.repeat(s, 2, i -> {
            a[i] = Vec.sph(slow ? (i / 2.0) - 0.25 : i - 0.5, 0, 0);
            b[i] = Vec.sph(slow ? i / 2.0 : i, 0, 0);
            int n = (int) (i * (30 * compact));
            for (int k = 0; k < n; k++) {
                Vec.addYaw(a[i], 12 / (i * compact));
                draw.accept(Vec.add(p, a[i]));
                Vec.addYaw(b[i], 12 / (i * compact));
                draw.accept(Vec.add(p, b[i]));
            }
            return true;
        }, () -> {
            if (s < 1) return;
            Sched.repeat(et, 2, j -> {
                int n = (int) (s * (15 * compact));
                for (int k = 0; k < n; k++) {
                    Vec.addYaw(b[s], 24 / (s * compact));
                    draw.accept(Vec.add(p, b[s]));
                }
                return true;
            });
        });
    }

    /** inwardsCircle(p, color, radius, speed, yaw) */
    public static void inwardsCircle(Location p, Color color, double radius, int speed, int yaw) {
        circle(p, color, speed, i -> Vec.sph(radius - (i * 0.01), i + yaw, 0));
    }

    /** outwardsCircle(p, color, speed, yaw) */
    public static void outwardsCircle(Location p, Color color, int speed, int yaw) {
        circle(p, color, speed, i -> Vec.sph(i * 0.01, i + yaw, 0));
    }

    private static void circle(Location p0, Color color, int speed, java.util.function.IntFunction<Vector> v) {
        Location p = p0.clone();
        new Object() {
            int i = 1, n = 0;
            void step() {
                while (i <= 360) {
                    Fx.dust(1, color, 1.25, Vec.add(p, v.apply(i)), null, 0, false);
                    i++;
                    n++;
                    if (n > speed) {
                        n = 0;
                        Sched.later(1, this::step);
                        return;
                    }
                }
            }
        }.step();
    }

    /** bezierCurve(p1, p2, control, steps=10) */
    public static List<Location> bezier(Location p1, Location p2, Location c, double steps) {
        List<Location> out = new ArrayList<>();
        int n = (int) steps;
        for (int i = 1; i <= n; i++) {
            double t = i / steps;
            double x = Math.pow(1 - t, 2) * p1.getX() + 2 * (1 - t) * t * c.getX() + t * t * p2.getX();
            double y = Math.pow(1 - t, 2) * p1.getY() + 2 * (1 - t) * t * c.getY() + t * t * p2.getY();
            double z = Math.pow(1 - t, 2) * p1.getZ() + 2 * (1 - t) * t * c.getZ() + t * t * p2.getZ();
            out.add(new Location(p1.getWorld(), x, y, z));
        }
        return out;
    }

    /** firework(loc, color): a burst that pops right away, without the blast sound */
    public static void firework(Location loc, Color color) {
        if (loc == null || loc.getWorld() == null) return;
        Firework fw = loc.getWorld().spawn(loc, Firework.class, f -> {
            FireworkMeta m = f.getFireworkMeta();
            m.addEffect(FireworkEffect.builder().with(FireworkEffect.Type.BURST).withColor(color).build());
            m.setPower(1);
            f.setFireworkMeta(m);
        });
        fw.detonate();
        for (Entity e : U.near(loc, 10)) {
            if (e instanceof Player pl) pl.stopSound("entity.firework_rocket.blast");
        }
    }

    /** effectBossbar(p, time, title, color=white): a bar that empties over time*2 ticks */
    public static void effectBossbar(Entity p, double time, String title, net.kyori.adventure.bossbar.BossBar.Color color) {
        if (!(p instanceof Player pl)) return;
        net.kyori.adventure.bossbar.BossBar bar = net.kyori.adventure.bossbar.BossBar.bossBar(Txt.c(title), 1f, color,
                net.kyori.adventure.bossbar.BossBar.Overlay.PROGRESS);
        pl.showBossBar(bar);
        int n = (int) time;
        Sched.later(2, () -> Sched.repeat(n, 2, i -> {
            if (!U.alive(pl)) return false;
            bar.progress((float) U.clamp((time - i) / time, 0, 1));
            return true;
        }, () -> {
            pl.hideBossBar(bar);
        }));
    }

    public static void effectBossbar(Entity p, double time, String title) {
        effectBossbar(p, time, title, net.kyori.adventure.bossbar.BossBar.Color.WHITE);
    }

    /** particle data some particles need (Skript added it automatically where noted) */
    public static Object data(Particle t) {
        if (t == Particle.EFFECT || t == Particle.INSTANT_EFFECT) return new Particle.Spell(Color.WHITE, 1f);
        if (t == Particle.ENTITY_EFFECT) return Color.WHITE;
        if (t == Particle.DUST) return Fx.dust(Color.WHITE, 1);
        return null;
    }

    /** skySwirl(loc, p, particle, offset, add1=0.4, add2=0.22) :: the end location */
    public static Location skySwirl(Location loc0, Player p, Particle particle, Vector offset, double add1, double add2) {
        Location loc = loc0.clone();
        double forward = 1, radius = 0.3, rand = U.rnd(1, 60);
        Object data = data(particle);
        for (int k = 0; k < 15; k++) {
            loc = Vec.infront(loc, forward);
            Location m = loc;
            double step = 45;
            rand += 5;
            for (int j = 1; j <= 8; j++) {
                double angle = j * step * rand;
                Vector v = Vec.sph(radius, loc.getYaw() - 90, angle);
                Fx.draw(1, particle, Vec.add(m, v), offset, 0, data, true);
            }
            forward += add1;
            radius += add2;
        }
        return loc;
    }

    public static Location skySwirl(Location loc, Player p, Particle particle) {
        return skySwirl(loc, p, particle, new Vector(0, 0, 0), 0.4, 0.22);
    }

    /** coloredSwirl(loc, p, color, color1, add1=0.4, add2=0.22) */
    public static Location coloredSwirl(Location loc0, Player p, Color c, Color c1, double add1, double add2) {
        Location loc = loc0.clone();
        double forward = 1, radius = 0.3, rand = U.rnd(1, 60);
        for (int k = 0; k < 15; k++) {
            loc = Vec.infront(loc, forward);
            Location m = loc;
            rand += 5;
            for (int j = 1; j <= 8; j++) {
                double angle = j * 45 * rand;
                Vector v = Vec.sph(radius, loc.getYaw() - 90, angle);
                Fx.draw(0, Particle.DUST_COLOR_TRANSITION, Vec.add(m, v), new Vector(0.1, 0.1, 0.1), 0.01, Fx.dustT(c, c1, 1), true);
            }
            forward += add1;
            radius += add2;
        }
        return loc;
    }

    public static Location coloredSwirl(Location loc, Player p, Color c, Color c1) { return coloredSwirl(loc, p, c, c1, 0.4, 0.22); }

    /** lightningTo(loc, loc1, count=4) */
    public static void lightningTo(Location loc0, Location loc1, int count) {
        if (loc0 == null || loc1 == null || loc0.getWorld() != loc1.getWorld()) return;
        int steps = (int) (loc0.distance(loc1) * 4);
        Vector vector = Vec.between(loc0, loc1);
        Location[] ee = {loc0.clone()};
        Location[] drawAt = {null};
        Color lb = Fx.color("light blue");
        Sched.repeat(count, 1, i -> {
            for (int j = 1; j <= steps; j++) {
                Vec.setLength(vector, j / 60.0);
                ee[0] = Vec.add(ee[0], vector);
                Fx.draw(2, Particle.BUBBLE, ee[0], new Vector(0.05, 0.05, 0.05), 0, false);
                Fx.dust(1, lb, 1, ee[0], new Vector(0.04, 0.04, 0.04), 0, false);
                if (drawAt[0] != null) Fx.draw(2, Particle.BUBBLE, drawAt[0], new Vector(0.05, 0.05, 0.05), 0, false);
                if (U.chance(50)) {
                    Vector off = new Vector(U.rnd(-0.2, 0.2), U.rnd(-0.2, 0.2), U.rnd(-0.2, 0.2));
                    ee[0] = Vec.add(ee[0], off);
                    Location extra = Vec.add(ee[0], off);
                    off = new Vector(U.rnd(-0.2, 0.2), U.rnd(-0.2, 0.2), U.rnd(-0.2, 0.2));
                    drawAt[0] = Vec.add(extra, off);
                }
            }
            return true;
        });
    }

    /** returnTime(s) */
    public static String returnTime(int s) {
        int m = 0, h = 0, d = 0;
        while (s >= 60) { s -= 60; m++; }
        while (m >= 60) { m -= 60; h++; }
        while (h >= 60) { h -= 24; d++; }
        if (d >= 1) return d + "d " + h + "h " + m + "m " + s + "s";
        if (h >= 1) return h + "h " + m + "m " + s + "s";
        if (m >= 1) return m + "m " + s + "s";
        if (s > 0) return s + "s";
        if (s == 0) return "";
        return "&c" + (-s);
    }

    /** returnElixir(s, i): the cooldown when there is one, the elixir cost when ready */
    /** a cooldown for the action bar: tenths of a second under a minute (8.7s), the elixir cost when it's ready */
    /** the same for a cooldown given in seconds (item cooldowns) */
    public static String cdSeconds(double sec, int cost) {
        if (sec <= 0) return returnElixir(0, cost);
        if (sec < 60) return String.format(java.util.Locale.ROOT, "%.1fs", Math.max(0.1, Math.ceil(sec * 10 - 1e-6) / 10.0));
        return returnElixir((int) Math.ceil(sec), cost);
    }

    public static String cd(String key, int cost) {
        Double v = Vars.num(key);
        if (v == null) return returnElixir(null, cost);
        if (v > 0) {
            double sec = dev.authoritysmp.Core.cdSeconds(key, v);
            if (sec < 60) return String.format(java.util.Locale.ROOT, "%.1fs", Math.max(0.1, Math.ceil(sec * 10 - 1e-6) / 10.0));
            return returnElixir((int) Math.ceil(sec), cost);
        }
        return returnElixir((int) Math.round(v), cost);
    }

    public static String returnElixir(Integer s0, int cost) {
        if (s0 == null) return "<##2BBBE0>🧪 " + cost;
        int s = s0, m = 0, h = 0, d = 0;
        while (s >= 60) { s -= 60; m++; }
        while (m >= 60) { m -= 60; h++; }
        while (h >= 60) { h -= 24; d++; }
        if (d >= 1) return d + "d " + h + "h " + m + "m " + s + "s";
        if (h >= 1) return h + "h " + m + "m " + s + "s";
        if (m >= 1) return m + "m " + s + "s";
        if (s > 0) return s + "s";
        if (s == 0) return "<##2BBBE0>🧪 " + cost;
        return "<##2BBBE0>🧪 " + cost + " &7| &e" + (-s);
    }
}
