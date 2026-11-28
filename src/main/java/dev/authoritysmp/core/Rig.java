package dev.authoritysmp.core;

import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A body made of display entities riding a (usually invisible) mob: the mob does the walking and fighting, the
 * parts are what everyone sees. Each part has a rest pose in the body's own space (x right, y up, z forward, from
 * the mob's feet; NB +x is the body's LEFT, so a right hand sits at negative x); every couple of ticks the pose is turned by the body's yaw and sent, and the client glides between
 * poses. Animate a part by setting its offset / rotation / scale before {@link #push()}.
 */
public final class Rig {

    public static final class Part {
        public final Display d;
        /** rest pose */
        public final Vector3f restOff, restScale;
        public final Quaternionf restRot;
        /** this tick's pose (reset to rest by {@link Rig#rest()}) */
        public final Vector3f off = new Vector3f(), scale = new Vector3f();
        public final Quaternionf rot = new Quaternionf();
        /** true: turns with the body's yaw; false: keeps its own rotation (orbiting things, the sky) */
        public boolean followYaw = true;
        public boolean hidden;

        Part(Display d, Vector3f off, Quaternionf rot, Vector3f scale) {
            this.d = d;
            this.restOff = new Vector3f(off);
            this.restRot = new Quaternionf(rot);
            this.restScale = new Vector3f(scale);
            this.off.set(off);
            this.rot.set(rot);
            this.scale.set(scale);
        }
    }

    public final Entity host;
    public final List<Part> parts = new ArrayList<>();
    /** the body's yaw in radians (smoothed towards the host's) */
    public float yaw;
    boolean yawSet;
    /** how long the client glides between poses */
    public int glide = 3;

    public Rig(Entity host) { this.host = host; }

    public Part item(ItemStack item, Vector3f off, Vector3f scale) { return item(item, off, new Quaternionf(), scale); }

    public Part item(ItemStack item, Vector3f off, Quaternionf rot, Vector3f scale) {
        Location at = host.getLocation();
        ItemDisplay d = at.getWorld().spawn(at, ItemDisplay.class, x -> {
            x.setItemStack(item);
            x.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            setup(x);
        });
        return add(d, off, rot, scale);
    }

    /** a part drawn by one of the mod's own models (assets/authoritysmp/items/<id>.json) */
    public Part model(String id, Vector3f off, Vector3f scale) {
        ItemStack it = new ItemStack(org.bukkit.Material.PAPER);
        var meta = it.getItemMeta();
        meta.setItemModel(new org.bukkit.NamespacedKey("authoritysmp", id));
        it.setItemMeta(meta);
        Location at = host.getLocation();
        ItemDisplay d = at.getWorld().spawn(at, ItemDisplay.class, x -> {
            x.setItemStack(it);
            x.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            setup(x);
        });
        return add(d, off, new Quaternionf(), scale);
    }

    /**
     * poses a part that turns round a joint: `pivot` is the joint (body space), `rot` its turn, and `local` runs from
     * the joint to the part's own origin before turning (an item model's middle, a block display's corner)
     */
    public static void hinge(Part p, Vector3f pivot, Quaternionf rot, Vector3f local) {
        p.rot.set(rot);
        p.off.set(new Vector3f(local).rotate(rot).add(pivot));
    }

    public Part block(BlockData data, Vector3f off, Quaternionf rot, Vector3f scale) {
        Location at = host.getLocation();
        BlockDisplay d = at.getWorld().spawn(at, BlockDisplay.class, x -> {
            x.setBlock(data);
            setup(x);
        });
        return add(d, off, rot, scale);
    }

    void setup(Display x) {
        x.setPersistent(false);
        x.setViewRange(1.6f);
        x.setShadowRadius(0);
        x.setInterpolationDuration(glide);
        x.setTeleportDuration(2);
        x.addScoreboardTag("authority_rig");
    }

    Part add(Display d, Vector3f off, Quaternionf rot, Vector3f scale) {
        host.addPassenger(d);
        Part p = new Part(d, off, rot, scale);
        parts.add(p);
        return p;
    }

    /** glowing at full light, whatever the light round it */
    public Rig bright(Part p) {
        p.d.setBrightness(new Display.Brightness(15, 15));
        return this;
    }

    /** an outline glow in this colour */
    public Rig glow(Part p, int rgb) {
        p.d.setGlowing(true);
        p.d.setGlowColorOverride(org.bukkit.Color.fromRGB(rgb & 0xFFFFFF));
        return this;
    }

    /** every part back to its rest pose (call at the start of an animation step) */
    public void rest() {
        for (Part p : parts) {
            p.off.set(p.restOff);
            p.rot.set(p.restRot);
            p.scale.set(p.restScale);
        }
    }

    /** how far above the host's feet its passengers sit (the server places riders the same way the client does) */
    float seat() {
        for (Part p : parts) {
            if (p.d.isValid() && host.equals(p.d.getVehicle())) return (float) (p.d.getLocation().getY() - host.getLocation().getY());
        }
        return (float) host.getHeight();
    }

    /** sends this tick's pose */
    public void push() {
        if (!host.isValid()) return;
        float want = (float) Math.toRadians(-host.getLocation().getYaw());
        if (host instanceof org.bukkit.entity.LivingEntity le) {
            try { want = (float) Math.toRadians(-le.getBodyYaw()); } catch (Throwable ignored) {}
        }
        if (!yawSet) { yaw = want; yawSet = true; }
        else {
            float d = want - yaw;
            while (d > Math.PI) d -= (float) (Math.PI * 2);
            while (d < -Math.PI) d += (float) (Math.PI * 2);
            yaw += d * 0.45f;
        }
        float seat = seat();
        Quaternionf turn = new Quaternionf().rotateY(yaw);
        for (Part p : parts) {
            if (!p.d.isValid()) continue;
            if (!host.equals(p.d.getVehicle())) host.addPassenger(p.d);
            Vector3f t = new Vector3f(p.off);
            Quaternionf r = new Quaternionf(p.rot);
            if (p.followYaw) {
                // the body's own space: +z forward. Minecraft's yaw 0 faces +z, so turning by -yaw keeps it facing
                turn.transform(t);
                r = new Quaternionf(turn).mul(p.rot);
            }
            t.sub(0, seat, 0);
            Vector3f s = p.hidden ? new Vector3f(0, 0, 0) : new Vector3f(p.scale);
            p.d.setInterpolationDelay(0);
            p.d.setInterpolationDuration(glide);
            p.d.setTransformation(new Transformation(t, r, s, new Quaternionf()));
        }
    }

    public void remove() {
        for (Part p : parts) if (p.d.isValid()) p.d.remove();
        parts.clear();
    }

    /** item displays draw their item centred on the point; this helper makes a quaternion from yaw / pitch / roll in degrees */
    public static Quaternionf ypr(double yawDeg, double pitchDeg, double rollDeg) {
        return new Quaternionf().rotateY((float) Math.toRadians(yawDeg)).rotateX((float) Math.toRadians(pitchDeg)).rotateZ((float) Math.toRadians(rollDeg));
    }

    public static Vector3f v(double x, double y, double z) { return new Vector3f((float) x, (float) y, (float) z); }
}
