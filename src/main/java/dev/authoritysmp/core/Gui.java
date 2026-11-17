package dev.authoritysmp.core;

import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * Menus. Each menu remembers an id (the Skript scripts told menus apart by their title; the id is the same idea but
 * cannot be confused with another plugin's window or with the player's own inventory).
 */
public final class Gui implements InventoryHolder {
    public final String id;
    public final java.util.Map<String, Object> data = new java.util.HashMap<>();
    private Inventory inv;

    private Gui(String id) { this.id = id; }

    @Override
    public Inventory getInventory() { return inv; }

    /** chest inventory with rows rows named title */
    public static Inventory create(String id, int rows, String title) {
        Gui g = new Gui(id);
        g.inv = Bukkit.createInventory(g, rows * 9, Txt.c(title));
        return g.inv;
    }

    /** an inventory of another type (hopper, dispenser...) */
    public static Inventory createType(String id, org.bukkit.event.inventory.InventoryType type, String title) {
        Gui g = new Gui(id);
        g.inv = Bukkit.createInventory(g, type, Txt.c(title));
        return g.inv;
    }

    public static String id(Inventory inv) {
        return inv != null && inv.getHolder(false) instanceof Gui g ? g.id : null;
    }

    public static Gui of(Inventory inv) {
        return inv != null && inv.getHolder(false) instanceof Gui g ? g : null;
    }

    public static boolean is(Inventory inv, String id) { return id.equals(id(inv)); }

    /** opens a menu (or hands it to the skill tree screen of the mod, which draws it instead) */
    public static void open(org.bukkit.entity.Player p, Inventory inv) {
        if (SkillTree.intercept(p, inv)) return;
        p.openInventory(inv);
    }

    /** closes the open menu (nothing to close while the skill tree screen is used instead) */
    public static void close(org.bukkit.entity.Player p) {
        if (SkillTree.keepOpen(p)) return;
        p.closeInventory();
    }

    /** set slot n of inv to item (ignores slots outside the inventory, like Skript) */
    public static void set(Inventory inv, int slot, ItemStack item) {
        if (inv != null && slot >= 0 && slot < inv.getSize()) inv.setItem(slot, item);
    }

    /** set slots a..b (inclusive) of inv to item */
    public static void fill(Inventory inv, int from, int to, ItemStack item) {
        for (int i = from; i <= to; i++) set(inv, i, item == null ? null : item.clone());
    }
}
