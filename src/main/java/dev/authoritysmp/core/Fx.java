package dev.authoritysmp.core;

import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Particles (SkBee's "draw") and sounds (Skript's "play sound"). */
public final class Fx {
    private Fx() {}

    // ---------------------------------------------------------------- particles

    /** draw count of particle at loc with offset off with extra extra [with force] */
    public static void draw(int count, Particle particle, Location loc, Vector off, double extra, Object data, boolean force) {
        if (loc == null || loc.getWorld() == null || particle == null) return;
        double ox = off == null ? 0 : off.getX(), oy = off == null ? 0 : off.getY(), oz = off == null ? 0 : off.getZ();
        try {
            loc.getWorld().spawnParticle(particle, loc, count, ox, oy, oz, extra, data, force);
        } catch (IllegalArgumentException ignored) {
            // wrong data type for this particle: Skript would just not draw it
        }
    }

    public static void draw(int count, Particle particle, Location loc, Vector off, double extra, boolean force) {
        draw(count, particle, loc, off, extra, null, force);
    }

    public static void draw(int count, Particle particle, Location loc) { draw(count, particle, loc, null, 0, null, false); }

    /** dustOption(color, size) */
    public static Particle.DustOptions dust(Color c, double size) { return new Particle.DustOptions(c, (float) size); }

    /** dustTransition(from, to, size) */
    public static Particle.DustTransition dustT(Color from, Color to, double size) {
        return new Particle.DustTransition(from, to, (float) size);
    }

    /** draw count of dust using dustOption(color, size) ... */
    public static void dust(int count, Color c, double size, Location loc, Vector off, double extra, boolean force) {
        draw(count, Particle.DUST, loc, off, extra, dust(c, size), force);
    }

    public static Color rgb(int r, int g, int b) { return Color.fromRGB(clamp(r), clamp(g), clamp(b)); }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    /** Skript's named colours. */
    public static Color color(String name) {
        return switch (name.toLowerCase().replace("_", " ")) {
            case "white" -> Color.fromRGB(0xF9FFFE);
            case "black" -> Color.fromRGB(0x1D1D21);
            case "red" -> Color.fromRGB(0xB02E26);
            case "orange" -> Color.fromRGB(0xF9801D);
            case "yellow" -> Color.fromRGB(0xFED83D);
            case "lime", "light green" -> Color.fromRGB(0x80C71F);
            case "green" -> Color.fromRGB(0x5E7C16);
            case "cyan" -> Color.fromRGB(0x169C9C);
            case "light blue" -> Color.fromRGB(0x3AB3DA);
            case "blue" -> Color.fromRGB(0x3C44AA);
            case "purple" -> Color.fromRGB(0x8932B8);
            case "magenta" -> Color.fromRGB(0xC74EBD);
            case "pink" -> Color.fromRGB(0xF38BAA);
            case "brown" -> Color.fromRGB(0x835432);
            case "gray", "grey", "dark gray", "dark grey" -> Color.fromRGB(0x474F52);
            case "light gray", "light grey", "silver" -> Color.fromRGB(0x9D9D97);
            default -> Color.WHITE;
        };
    }

    // ---------------------------------------------------------------- sounds

    /** play sound "key" with volume v with pitch p at loc (heard by everyone nearby) */
    public static void sound(String key, double volume, double pitch, Location loc) {
        if (loc == null || loc.getWorld() == null) return;
        loc.getWorld().playSound(loc, key, SoundCategory.MASTER, (float) volume, (float) pitch);
    }

    public static void sound(String key, Location loc) { sound(key, 1, 1, loc); }

    /** play sound "key" ... at entity */
    public static void sound(String key, double volume, double pitch, Entity at) {
        if (at != null) sound(key, volume, pitch, at.getLocation());
    }

    public static void sound(String key, Entity at) { sound(key, 1, 1, at); }

    /** play sound "key" ... to player (only that player hears it) */
    public static void soundTo(String key, double volume, double pitch, Entity to) {
        if (to instanceof Player p) p.playSound(p.getLocation(), key, SoundCategory.MASTER, (float) volume, (float) pitch);
    }

    public static void soundTo(String key, Entity to) { soundTo(key, 1, 1, to); }

    /** play sound to everyone online */
    public static void soundAll(String key, double volume, double pitch) {
        for (Player p : Bukkit.getOnlinePlayers()) soundTo(key, volume, pitch, p);
    }
}
