package dev.authoritysmp.core;

import org.bukkit.Location;
import org.bukkit.util.Vector;

/**
 * Vector helpers with Skript's (2.10+) rotation rules: yaw 0 = south (+z), pitch 90 = straight down, -90 = straight up.
 * These match Minecraft's own yaw / pitch, so "spherical vector radius r, yaw y, pitch p" is r times the
 * direction a player looking at (y, p) faces.
 */
public final class Vec {
    private Vec() {}

    public static Vector of(double x, double y, double z) { return new Vector(x, y, z); }

    /** spherical vector with radius r, yaw y, pitch p */
    public static Vector sph(double r, double yaw, double pitch) {
        double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
        double xz = Math.cos(rp);
        return new Vector(-xz * Math.sin(ry) * r, -Math.sin(rp) * r, xz * Math.cos(ry) * r);
    }

    /** cylindrical vector with radius r, yaw y, height h */
    public static Vector cyl(double r, double yaw, double h) {
        double ry = Math.toRadians(yaw);
        return new Vector(-Math.sin(ry) * r, h, Math.cos(ry) * r);
    }

    public static double yaw(Vector v) {
        if (v.getX() == 0 && v.getZ() == 0) return 0;
        double y = Math.toDegrees(Math.atan2(-v.getX(), v.getZ()));
        return y;
    }

    public static double pitch(Vector v) {
        double len = v.length();
        if (len == 0) return 0;
        return Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, -v.getY() / len))));
    }

    /** set yaw of v to y (keeps length and pitch) - changes v in place and returns it */
    public static Vector setYaw(Vector v, double yaw) {
        Vector n = sph(v.length(), yaw, pitch(v));
        v.setX(n.getX()).setY(n.getY()).setZ(n.getZ());
        return v;
    }

    /** set pitch of v to p (keeps length and yaw) */
    public static Vector setPitch(Vector v, double pitch) {
        Vector n = sph(v.length(), yaw(v), pitch);
        v.setX(n.getX()).setY(n.getY()).setZ(n.getZ());
        return v;
    }

    public static Vector addYaw(Vector v, double d) { return setYaw(v, yaw(v) + d); }
    public static Vector addPitch(Vector v, double d) { return setPitch(v, pitch(v) + d); }

    /** set vector length of v to l */
    public static Vector setLength(Vector v, double l) {
        double len = v.length();
        if (len == 0) return v;
        return v.multiply(l / len);
    }

    /** vector from a to b */
    public static Vector between(Location a, Location b) {
        return b.toVector().subtract(a.toVector());
    }

    /** loc ~ v (a new location) */
    public static Location add(Location l, Vector v) {
        return l.clone().add(v);
    }

    /** "location n blocks above l" */
    public static Location above(Location l, double n) { return l.clone().add(0, n, 0); }

    /** "location n blocks in front of l" (uses l's own yaw and pitch, like Skript) */
    public static Location infront(Location l, double n) {
        return l.clone().add(l.getDirection().multiply(n));
    }

    /** "location n blocks behind l" */
    public static Location behind(Location l, double n) { return infront(l, -n); }

    /** horizontal direction only (Skript's "n blocks left/right of" use the yaw only) */
    public static Location left(Location l, double n) {
        return l.clone().add(sph(n, l.getYaw() - 90, 0));
    }

    public static Location right(Location l, double n) {
        return l.clone().add(sph(n, l.getYaw() + 90, 0));
    }

    public static Vector copy(Vector v) { return v.clone(); }
}
