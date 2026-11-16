package dev.authoritysmp.core;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

/** Helpers used by the generated menu classes. */
public final class Wm {
    private Wm() {}

    /** hopper inventory named title (the title is also the menu id) */
    public static Inventory hopper(String title) {
        return Gui.createType(title, InventoryType.HOPPER, title);
    }

    /** "potion of harming named ... with lore ..." with the potion effects hidden */
    public static ItemStack potion(String type, String name, String... lore) {
        ItemStack i = Items.named(Material.POTION, name, lore);
        if (i.getItemMeta() instanceof PotionMeta pm) {
            PotionType t = switch (type.toLowerCase()) {
                case "harming" -> PotionType.HARMING;
                case "healing" -> PotionType.HEALING;
                case "slow falling" -> PotionType.SLOW_FALLING;
                case "weakness" -> PotionType.WEAKNESS;
                case "swiftness", "speed" -> PotionType.SWIFTNESS;
                case "strength" -> PotionType.STRENGTH;
                case "regeneration" -> PotionType.REGENERATION;
                case "fire resistance" -> PotionType.FIRE_RESISTANCE;
                case "poison" -> PotionType.POISON;
                case "luck" -> PotionType.LUCK;
                case "night vision" -> PotionType.NIGHT_VISION;
                case "leaping" -> PotionType.LEAPING;
                default -> PotionType.WATER;
            };
            pm.setBasePotionType(t);
            pm.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
            i.setItemMeta(pm);
        }
        return i;
    }

    /** name of event-slot is "x" (compares the visible text) */
    public static boolean nameIs(ItemStack i, String name) {
        if (i == null || !i.hasItemMeta() || !i.getItemMeta().hasDisplayName()) return false;
        return Txt.plain(i.getItemMeta().displayName()).equals(Txt.plain(Txt.c(name)));
    }

    /** set lore of slot n of gui to lines */
    public static void lore(Inventory gui, int slot, String... lines) {
        ItemStack i = gui.getItem(slot);
        if (i == null || i.getType().isAir()) return;
        ItemMeta m = i.getItemMeta();
        if (m == null) return;
        m.lore(Txt.lines(lines));
        i.setItemMeta(m);
        gui.setItem(slot, i);
    }
}
