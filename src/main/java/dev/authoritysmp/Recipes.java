package dev.authoritysmp;

import dev.authoritysmp.core.Cmd;
import dev.authoritysmp.core.Fx;
import dev.authoritysmp.core.Gui;
import dev.authoritysmp.core.Items;
import dev.authoritysmp.core.Txt;
import dev.authoritysmp.core.Vars;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * /recipes: a book of the server's own recipes. Everyone can look; ops can click Edit to change a crafting recipe
 * (put items from your inventory into the grid), turn it off, or put it back to the default. Changes are saved and
 * take effect straight away.
 */
public final class Recipes implements Listener {

    static final String MAIN = "recipes.main", VIEW = "recipes.view";
    static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};
    static final int RESULT = 25, BACK = 36, RESET = 38, EDIT = 40, SAVE = 40, TOGGLE = 44;

    /** a crafting recipe: its default grid (null = no recipe until an op makes one) */
    record Craft(String id, Supplier<ItemStack> result, Supplier<ItemStack[]> def) {}

    static final List<Craft> CRAFTS = new ArrayList<>();

    static ItemStack m(Material x) { return new ItemStack(x); }

    static void defaults() {
        CRAFTS.clear();
        CRAFTS.add(new Craft("elixir_fragment", () -> Core.ELIXIR_FRAG, () -> new ItemStack[]{
                m(Material.DIAMOND_BLOCK), m(Material.SCULK_CATALYST), m(Material.DIAMOND_BLOCK),
                m(Material.NETHERITE_INGOT), m(Material.OMINOUS_BOTTLE), m(Material.NETHERITE_INGOT),
                m(Material.DIAMOND_BLOCK), m(Material.SCULK_CATALYST), m(Material.DIAMOND_BLOCK)}));
        CRAFTS.add(new Craft("elixir_crystal", () -> Core.ELIXIR_CRYSTAL, () -> new ItemStack[]{
                null, Core.ELIXIR_FRAG.clone(), null,
                Core.ELIXIR_FRAG.clone(), m(Material.HEAVY_CORE), Core.ELIXIR_FRAG.clone(),
                null, Core.ELIXIR_FRAG.clone(), null}));
        CRAFTS.add(new Craft("laderite", () -> Core.LADERITE, () -> null));
    }

    static Craft craft(String id) {
        for (Craft c : CRAFTS) if (c.id.equals(id)) return c;
        return null;
    }

    // ------------------------------------------------------------------ saving and registering

    static boolean off(Craft c) { return Vars.isTrue("recipes." + c.id + ".off"); }

    /** the grid in use: an op's version if there is one, otherwise the default */
    static ItemStack[] grid(Craft c) {
        if (Vars.isTrue("recipes." + c.id + ".custom")) {
            ItemStack[] g = new ItemStack[9];
            for (int i = 0; i < 9; i++) g[i] = Vars.get("recipes." + c.id + ".grid::" + i) instanceof ItemStack s ? s.clone() : null;
            return g;
        }
        ItemStack[] d = c.def.get();
        return d == null ? new ItemStack[9] : d;
    }

    static boolean empty(ItemStack[] g) {
        for (ItemStack s : g) if (s != null && !s.getType().isAir()) return false;
        return true;
    }

    public static void registerAll() {
        defaults();
        for (Craft c : CRAFTS) register(c);
        try { Bukkit.updateRecipes(); } catch (Throwable ignored) {}
    }

    static void register(Craft c) {
        NamespacedKey key = new NamespacedKey("authority", c.id);
        Bukkit.removeRecipe(key);
        ItemStack[] g = grid(c);
        if (off(c) || empty(g)) return;
        // trim to the smallest box, so it can go anywhere in the grid (and in the 2×2 if it fits)
        int r0 = 3, r1 = -1, c0 = 3, c1 = -1;
        for (int i = 0; i < 9; i++) if (g[i] != null && !g[i].getType().isAir()) {
            r0 = Math.min(r0, i / 3); r1 = Math.max(r1, i / 3); c0 = Math.min(c0, i % 3); c1 = Math.max(c1, i % 3);
        }
        ShapedRecipe r = new ShapedRecipe(key, c.result.get().clone());
        List<String> rows = new ArrayList<>();
        java.util.Map<Character, RecipeChoice> choices = new java.util.LinkedHashMap<>();
        char next = 'a';
        java.util.Map<String, Character> seen = new java.util.HashMap<>();
        for (int row = r0; row <= r1; row++) {
            StringBuilder sb = new StringBuilder();
            for (int col = c0; col <= c1; col++) {
                ItemStack s = g[row * 3 + col];
                if (s == null || s.getType().isAir()) { sb.append(' '); continue; }
                ItemStack one = s.clone(); one.setAmount(1);
                boolean exact = !one.isSimilar(new ItemStack(one.getType()));
                String k = exact ? "x" + one.hashCode() + one.getType() : one.getType().name();
                Character ch = seen.get(k);
                if (ch == null) {
                    ch = next++;
                    seen.put(k, ch);
                    choices.put(ch, exact ? new RecipeChoice.ExactChoice(one) : new RecipeChoice.MaterialChoice(one.getType()));
                }
                sb.append(ch);
            }
            rows.add(sb.toString());
        }
        r.shape(rows.toArray(new String[0]));
        choices.forEach(r::setIngredient);
        try { Bukkit.addRecipe(r); } catch (Throwable t) {
            AuthorityPlugin.get().getLogger().warning("could not add the " + c.id + " recipe: " + t);
        }
    }

    // ------------------------------------------------------------------ the book

    public static void command() {
        Cmd.register("recipes", List.of("authrecipes", "serverrecipes"), false, (s, a) -> {
            if (!(s instanceof Player p)) { Txt.send(s, "&cPlayers only."); return; }
            openMain(p);
        }, null);
    }

    /** adds lines under an item's own lore */
    static void addLore(ItemStack i, String... lines) {
        org.bukkit.inventory.meta.ItemMeta meta = i.getItemMeta();
        if (meta == null) return;
        List<net.kyori.adventure.text.Component> l = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        l.addAll(Txt.lines(lines));
        meta.lore(l);
        i.setItemMeta(meta);
    }

    static ItemStack pane(Material m) { return Items.named(m, " "); }

    static void openMain(Player p) {
        Inventory inv = Gui.create(MAIN, 3, "<##2BBBE0>Server Recipes");
        Gui.fill(inv, 0, 26, pane(Material.BLACK_STAINED_GLASS_PANE));
        Gui.fill(inv, 0, 8, pane(Material.CYAN_STAINED_GLASS_PANE));
        Gui.fill(inv, 18, 26, pane(Material.CYAN_STAINED_GLASS_PANE));
        int[] slots = {11, 12, 13, 14, 15};
        int n = 0;
        for (Craft c : CRAFTS) {
            ItemStack show = c.result.get().clone();
            boolean has = !off(c) && !empty(grid(c));
            addLore(show, "", has ? "&7Crafting table" : "&cNo recipe right now", "",
                    "&eClick &7to see the recipe" + (p.isOp() ? " &8(or edit it)" : ""));
            inv.setItem(slots[n++], show);
        }
        ItemStack pot = Core.ELIXIR_POT_DRINK.clone();
        addLore(pot, "", "&7Brewing stand", "", "&eClick &7to see the recipe");
        inv.setItem(slots[n++], pot);
        ItemStack splash = Core.ELIXIR_POT_SPLASH.clone();
        addLore(splash, "", "&7Brewing stand", "", "&eClick &7to see the recipe");
        inv.setItem(slots[n], splash);
        p.openInventory(inv);
    }

    static void openCraft(Player p, Craft c, boolean edit) {
        Inventory inv = Gui.create(VIEW, 5, edit ? "<##2BBBE0>Editing recipe" : "<##2BBBE0>Recipe");
        Gui g = Gui.of(inv);
        g.data.put("id", c.id);
        g.data.put("edit", edit);
        Gui.fill(inv, 0, 44, pane(edit ? Material.GRAY_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE));
        ItemStack[] grid = grid(c);
        for (int i = 0; i < 9; i++) inv.setItem(GRID[i], grid[i] == null ? null : grid[i].clone());
        inv.setItem(23, Items.named(Material.CRAFTING_TABLE, "&f→", "&7Crafting table"));
        ItemStack res = c.result.get().clone();
        if (off(c)) addLore(res, "", "&cThis recipe is turned off");
        else if (empty(grid) && !edit) addLore(res, "", "&cThis has no recipe right now");
        inv.setItem(RESULT, res);
        inv.setItem(BACK, Items.named(Material.ARROW, "&e◀ Back"));
        if (p.isOp()) {
            if (edit) {
                inv.setItem(SAVE, Items.named(Material.LIME_CONCRETE, "&a&lSave",
                        "&f• &7Click an item in &fyour inventory &7to put it", "&7  in the next empty grid slot",
                        "&f• &7Click a grid slot while holding an item", "&7  to put it there",
                        "&f• &7Click a grid slot with an empty hand to clear it",
                        "&f• &7Named or custom items must match exactly", "", "&8Your items are never taken"));
                inv.setItem(RESET, Items.named(Material.TNT, "&cReset to default", "&7Puts back the server's original recipe."));
            } else {
                inv.setItem(EDIT, Items.named(Material.WRITABLE_BOOK, "&e&lEdit recipe", "&7Change what this takes."));
            }
            boolean off = off(c);
            inv.setItem(TOGGLE, Items.named(off ? Material.GRAY_DYE : Material.LIME_DYE, off ? "&cTurned off" : "&aTurned on",
                    "&7Click to turn this recipe " + (off ? "on" : "off") + "."));
        }
        p.openInventory(inv);
    }

    static void openBrew(Player p, boolean splash) {
        Inventory inv = Gui.create(VIEW, 5, "<##2BBBE0>Recipe");
        Gui.of(inv).data.put("id", "brew");
        Gui.fill(inv, 0, 44, pane(Material.BLACK_STAINED_GLASS_PANE));
        ItemStack base;
        if (splash) base = Core.ELIXIR_POT_DRINK.clone();
        else {
            base = new ItemStack(Material.POTION);
            org.bukkit.inventory.meta.PotionMeta pm = (org.bukkit.inventory.meta.PotionMeta) base.getItemMeta();
            pm.setBasePotionType(org.bukkit.potion.PotionType.AWKWARD);
            base.setItemMeta(pm);
        }
        inv.setItem(11, splash ? new ItemStack(Material.GUNPOWDER) : Core.ELIXIR_FRAG.clone());
        inv.setItem(20, Items.named(Material.BREWING_STAND, "&f↓", "&7Brewing stand: the top item goes", "&7in the ingredient slot"));
        inv.setItem(29, base);
        inv.setItem(23, Items.named(Material.ARROW, "&f→"));
        inv.setItem(RESULT, (splash ? Core.ELIXIR_POT_SPLASH : Core.ELIXIR_POT_DRINK).clone());
        inv.setItem(BACK, Items.named(Material.ARROW, "&e◀ Back"));
        p.openInventory(inv);
    }

    // ------------------------------------------------------------------ clicks

    @EventHandler
    public void drag(InventoryDragEvent e) {
        String id = Gui.id(e.getView().getTopInventory());
        if (MAIN.equals(id) || VIEW.equals(id)) e.setCancelled(true);
    }

    @EventHandler
    public void click(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        String id = Gui.id(top);
        if (!MAIN.equals(id) && !VIEW.equals(id)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        int slot = e.getRawSlot();
        if (MAIN.equals(id)) {
            int i = switch (slot) { case 11 -> 0; case 12 -> 1; case 13 -> 2; case 14 -> 3; case 15 -> 4; default -> -1; };
            if (i < 0) return;
            Fx.soundTo("ui.button.click", p);
            if (i < CRAFTS.size()) openCraft(p, CRAFTS.get(i), false);
            else openBrew(p, i == CRAFTS.size() + 1);
            return;
        }
        Gui g = Gui.of(top);
        if (slot == BACK) { Fx.soundTo("ui.button.click", p); openMain(p); return; }
        Craft c = craft(String.valueOf(g.data.get("id")));
        if (c == null || !p.isOp()) return;
        boolean edit = Boolean.TRUE.equals(g.data.get("edit"));
        if (slot == TOGGLE) {
            if (off(c)) Vars.delete("recipes." + c.id + ".off"); else Vars.set("recipes." + c.id + ".off", true);
            register(c);
            try { Bukkit.updateRecipes(); } catch (Throwable ignored) {}
            Txt.send(p, "&7Recipe " + (off(c) ? "&cturned off" : "&aturned on") + "&7.");
            Fx.soundTo("ui.button.click", p);
            if (edit) top.setItem(TOGGLE, Items.named(off(c) ? Material.GRAY_DYE : Material.LIME_DYE, off(c) ? "&cTurned off" : "&aTurned on",
                    "&7Click to turn this recipe " + (off(c) ? "on" : "off") + "."));
            else openCraft(p, c, false);
            return;
        }
        if (!edit) {
            if (slot == EDIT) { Fx.soundTo("ui.button.click", p); openCraft(p, c, true); }
            return;
        }
        if (slot == SAVE) {
            ItemStack[] grid = new ItemStack[9];
            for (int i = 0; i < 9; i++) grid[i] = top.getItem(GRID[i]);
            for (int i = 0; i < 9; i++) {
                if (grid[i] == null || grid[i].getType().isAir()) Vars.delete("recipes." + c.id + ".grid::" + i);
                else Vars.set("recipes." + c.id + ".grid::" + i, grid[i].clone());
            }
            Vars.set("recipes." + c.id + ".custom", true);
            register(c);
            try { Bukkit.updateRecipes(); } catch (Throwable ignored) {}
            Txt.send(p, empty(grid) ? "&7Saved: this now has &cno recipe&7." : "&aRecipe saved.");
            Fx.soundTo("entity.player.levelup", p);
            openCraft(p, c, false);
            return;
        }
        if (slot == RESET) {
            Vars.delete("recipes." + c.id + ".custom");
            for (int i = 0; i < 9; i++) Vars.delete("recipes." + c.id + ".grid::" + i);
            register(c);
            try { Bukkit.updateRecipes(); } catch (Throwable ignored) {}
            Txt.send(p, "&7Recipe put back to the default.");
            Fx.soundTo("ui.button.click", p);
            openCraft(p, c, false);
            return;
        }
        // the grid: copies only, nothing is taken from the op
        int gi = -1;
        for (int i = 0; i < 9; i++) if (GRID[i] == slot) gi = i;
        if (gi >= 0) {
            ItemStack cur = e.getCursor();
            if (cur == null || cur.getType().isAir()) top.setItem(slot, null);
            else { ItemStack one = cur.clone(); one.setAmount(1); top.setItem(slot, one); }
            Fx.soundTo("ui.button.click", p);
            return;
        }
        if (slot >= top.getSize()) {
            ItemStack it = e.getCurrentItem();
            if (it == null || it.getType().isAir()) return;
            for (int s : GRID) if (top.getItem(s) == null || top.getItem(s).getType().isAir()) {
                ItemStack one = it.clone(); one.setAmount(1);
                top.setItem(s, one);
                Fx.soundTo("ui.button.click", p);
                return;
            }
            Txt.send(p, "&7The grid is full: click a slot with an empty hand to clear it.");
        }
    }
}
