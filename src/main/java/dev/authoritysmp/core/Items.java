package dev.authoritysmp.core;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

/** Item building the way the scripts do it ("x named y with lore z with custom model data n"). */
public final class Items {
    private Items() {}

    public static ItemStack of(Material m) { return new ItemStack(m); }

    /** item named name with lore lines */
    public static ItemStack named(Material m, String name, String... lore) {
        ItemStack i = new ItemStack(m);
        ItemMeta meta = i.getItemMeta();
        if (meta == null) return i;
        if (name != null) meta.displayName(Txt.c(name));
        if (lore.length > 0) meta.lore(Txt.lines(lore));
        i.setItemMeta(meta);
        return i;
    }

    public static ItemStack named(Material m, String name, int cmd, String... lore) {
        ItemStack i = named(m, name, lore);
        return model(i, cmd);
    }

    public static ItemStack model(ItemStack i, int cmd) {
        ItemMeta meta = i.getItemMeta();
        if (meta == null) return i;
        meta.setCustomModelData(cmd);
        i.setItemMeta(meta);
        return i;
    }

    public static int model(ItemStack i) {
        if (i == null || !i.hasItemMeta()) return -1;
        ItemMeta m = i.getItemMeta();
        return m.hasCustomModelData() ? m.getCustomModelData() : -1;
    }

    /** the scripts' {"minecraft:enchantments":{x:1},"minecraft:tooltip_display":{hidden_components:["minecraft:enchantments"]}}: glint, enchant hidden */
    public static ItemStack glint(ItemStack i, Enchantment e, int level) {
        ItemMeta meta = i.getItemMeta();
        if (meta == null) return i;
        meta.addEnchant(e, level, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        i.setItemMeta(meta);
        return i;
    }

    public static ItemStack glint(ItemStack i) { return glint(i, Enchantment.PROTECTION, 1); }

    public static ItemStack maxStack(ItemStack i, int n) {
        ItemMeta meta = i.getItemMeta();
        if (meta == null) return i;
        meta.setMaxStackSize(n);
        i.setItemMeta(meta);
        return i;
    }

    public static ItemStack lore(ItemStack i, String... lore) {
        ItemMeta meta = i.getItemMeta();
        if (meta == null) return i;
        meta.lore(Txt.lines(lore));
        i.setItemMeta(meta);
        return i;
    }

    public static ItemStack name(ItemStack i, String name) {
        ItemMeta meta = i.getItemMeta();
        if (meta == null) return i;
        meta.displayName(Txt.c(name));
        i.setItemMeta(meta);
        return i;
    }

    public static ItemStack unbreakable(ItemStack i) {
        ItemMeta meta = i.getItemMeta();
        if (meta == null) return i;
        meta.setUnbreakable(true);
        i.setItemMeta(meta);
        return i;
    }

    public static ItemStack hideAll(ItemStack i) {
        ItemMeta meta = i.getItemMeta();
        if (meta == null) return i;
        meta.addItemFlags(ItemFlag.values());
        i.setItemMeta(meta);
        return i;
    }

    /** name of an item as plain text ("" when it has no custom name) */
    public static String nameText(ItemStack i) {
        if (i == null || !i.hasItemMeta() || !i.getItemMeta().hasDisplayName()) return "";
        return Txt.plain(i.getItemMeta().displayName());
    }

    /** Skript's "x is y" for two items: same item ignoring amount */
    public static boolean same(ItemStack a, ItemStack b) {
        if (a == null || b == null) return false;
        return a.isSimilar(b);
    }

    /** item is of material m */
    public static boolean is(ItemStack i, Material m) { return i != null && i.getType() == m; }

    public static boolean isAir(ItemStack i) { return i == null || i.getType().isAir(); }

    public static boolean any(ItemStack i, Material... ms) {
        return i != null && Arrays.asList(ms).contains(i.getType());
    }
}
