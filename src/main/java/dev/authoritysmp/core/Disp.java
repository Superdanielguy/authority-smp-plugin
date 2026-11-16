package dev.authoritysmp.core;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/** Display entities the way the scripts spawn them. */
public final class Disp {
    private Disp() {}

    /** spawn item display at loc with item, scale, billboard, yaw, pitch (null = leave as spawned) */
    public static ItemDisplay item(Location loc, ItemStack item, double sx, double sy, double sz,
                                   Display.Billboard billboard, Float yaw, Float pitch, int teleportTicks) {
        if (loc == null || loc.getWorld() == null) return null;
        return loc.getWorld().spawn(loc, ItemDisplay.class, d -> {
            d.setItemStack(item);
            scale(d, sx, sy, sz);
            if (billboard != null) d.setBillboard(billboard);
            if (yaw != null || pitch != null) {
                d.setRotation(yaw != null ? yaw : loc.getYaw(), pitch != null ? pitch : loc.getPitch());
            }
            if (teleportTicks > 0) d.setTeleportDuration(teleportTicks);
        });
    }

    /** red dye with custom model data n (the pack's effect sprites) */
    public static ItemStack dye(int cmd) { return Items.model(new ItemStack(Material.RED_DYE), cmd); }

    public static void scale(Display d, double x, double y, double z) {
        Transformation t = d.getTransformation();
        d.setTransformation(new Transformation(t.getTranslation(), t.getLeftRotation(),
                new Vector3f((float) x, (float) y, (float) z), t.getRightRotation()));
    }

    public static Display.Billboard billboard(String s) {
        return switch (s.toLowerCase()) {
            case "horizontal" -> Display.Billboard.HORIZONTAL;
            case "vertical" -> Display.Billboard.VERTICAL;
            case "fixed" -> Display.Billboard.FIXED;
            default -> Display.Billboard.CENTER;
        };
    }

    /** teleport a display (keeps its own rotation, like Skript's teleport of a display to a location without facing) */
    public static void move(org.bukkit.entity.Entity d, Location to) {
        if (d == null || !d.isValid() || to == null) return;
        Location l = to.clone();
        l.setYaw(d.getLocation().getYaw());
        l.setPitch(d.getLocation().getPitch());
        d.teleport(l);
    }

    public static void kill(org.bukkit.entity.Entity d) { if (d != null) d.remove(); }
}
