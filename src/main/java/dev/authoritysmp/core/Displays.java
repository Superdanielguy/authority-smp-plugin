package dev.authoritysmp.core;

import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Real 3D shapes made of block displays (vines, roses, ice spikes). They have no hitbox and are seen by everyone,
 * mod or not. Shapes grow out of the ground smoothly (the client animates the change), and sink back or shatter at the end.
 */
public final class Displays {
    private Displays() {}

    /** one block display piece and the size it grows to */
    public static final class Piece {
        public final BlockDisplay d;
        final Vector3f scale;
        final Quaternionf rot;
        final boolean centred;

        Piece(BlockDisplay d, Vector3f scale, Quaternionf rot, boolean centred) {
            this.d = d;
            this.scale = scale;
            this.rot = rot;
            this.centred = centred;
        }
    }

    /** a group of pieces that belong to one ability, removed together */
    public static final class Group {
        public final List<Piece> pieces = new ArrayList<>();

        /** shrink every piece down into the ground over `ticks`, then remove it */
        public void sink(int ticks) {
            for (Piece p : pieces) Displays.sink(p, ticks);
            pieces.clear();
        }

        public void removeNow() {
            for (Piece p : pieces) if (p.d.isValid()) p.d.remove();
            pieces.clear();
        }
    }

    /** the transformation that puts a block of `scale`, turned by `rot`, with its bottom middle (or middle) on the entity */
    static Transformation transform(Vector3f scale, Quaternionf rot, boolean centred) {
        Vector3f pivot = new Vector3f(scale.x / 2f, centred ? scale.y / 2f : 0f, scale.z / 2f);
        Vector3f t = rot.transform(new Vector3f(pivot)).negate();
        return new Transformation(t, new Quaternionf(rot), new Vector3f(scale), new Quaternionf());
    }

    /**
     * spawns a block display at `at` that grows from nothing to `scale` over `growTicks`
     * (rot turns the block; centred = rotate around its middle instead of its bottom).
     */
    public static Piece grow(Group g, Location at, BlockData block, Vector3f scale, Quaternionf rot, boolean centred, int growTicks, int brightness) {
        Location l = at.clone();
        l.setYaw(0);
        l.setPitch(0);
        Vector3f tiny = new Vector3f(scale).mul(0.02f);
        BlockDisplay d = l.getWorld().spawn(l, BlockDisplay.class, e -> {
            e.setBlock(block);
            e.setTransformation(transform(tiny, rot, centred));
            e.setPersistent(false);
            e.setViewRange(2f);
            if (brightness >= 0) e.setBrightness(new Display.Brightness(brightness, brightness));
        });
        Piece p = new Piece(d, new Vector3f(scale), new Quaternionf(rot), centred);
        if (g != null) g.pieces.add(p);
        // the client only animates a change it sees after the entity exists, so wait two ticks
        Sched.later(2, () -> {
            if (!d.isValid()) return;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(Math.max(1, growTicks));
            d.setTransformation(transform(p.scale, p.rot, p.centred));
        });
        return p;
    }

    /** shrinks a piece flat into the ground over `ticks` and removes it */
    public static void sink(Piece p, int ticks) {
        BlockDisplay d = p.d;
        if (!d.isValid()) return;
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(Math.max(1, ticks));
        d.setTransformation(transform(new Vector3f(p.scale.x * 0.6f, 0.01f, p.scale.z * 0.6f), p.rot, false));
        Sched.later(ticks + 1, () -> { if (d.isValid()) d.remove(); });
    }

    /** blows a piece outwards (shards) over `ticks` and removes it */
    public static void burst(Piece p, int ticks, float push) {
        BlockDisplay d = p.d;
        if (!d.isValid()) return;
        Transformation t = transform(new Vector3f(p.scale).mul(0.05f), p.rot, p.centred);
        Vector3f out = p.rot.transform(new Vector3f(0, p.scale.y * push, 0));
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(Math.max(1, ticks));
        d.setTransformation(new Transformation(t.getTranslation().add(out), t.getLeftRotation(), t.getScale(), t.getRightRotation()));
        Sched.later(ticks + 1, () -> { if (d.isValid()) d.remove(); });
    }

    /** a rod of `thick` x `len` that grows out of `from` along `dir` (spin = turn round its own length, degrees) */
    public static Piece rod(Group g, Location from, Vector3f dir, float len, float thick, BlockData block, int growTicks, int brightness, double spin) {
        if (len < 0.02f || dir.lengthSquared() < 1e-6f) return null;
        Quaternionf q = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f(dir).normalize()).rotateY((float) Math.toRadians(spin));
        return grow(g, from, block, new Vector3f(thick, len, thick), q, false, growTicks, brightness);
    }

    /** a rod from a to b */
    public static Piece rod(Group g, Location a, Location b, float thick, BlockData block, int growTicks, int brightness) {
        Vector3f d = new Vector3f((float) (b.getX() - a.getX()), (float) (b.getY() - a.getY()), (float) (b.getZ() - a.getZ()));
        return rod(g, a, d, d.length(), thick, block, growTicks, brightness, 0);
    }

    /** rotation: turn round the vertical axis by yaw (degrees), then tip forward by pitch and roll sideways by roll */
    public static Quaternionf rot(double yaw, double pitch, double roll) {
        return new Quaternionf().rotationY((float) Math.toRadians(yaw)).rotateX((float) Math.toRadians(pitch)).rotateZ((float) Math.toRadians(roll));
    }
}
