package dev.nexus;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import java.util.*;

/**
 * /nexus: every module the repo offers, what's installed and what isn't. Click one to install it, shift-right-click
 * to uninstall; the buttons below update everything and wipe data.
 */
final class Menu implements Listener {

    static final class Holder implements InventoryHolder {
        final String page;
        Inventory inv;
        final Map<Integer, String> slots = new HashMap<>();
        Holder(String page) { this.page = page; }
        @Override public Inventory getInventory() { return inv; }
    }

    static final int[] MODULE_SLOTS = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
    /** a wipe click waiting for its second, confirming click */
    static final Map<UUID, String> CONFIRM = new HashMap<>();
    static final Map<UUID, Long> CONFIRM_AT = new HashMap<>();

    static ItemStack item(Material m, String name, List<String> lore, boolean glint) {
        ItemStack i = new ItemStack(m);
        ItemMeta meta = i.getItemMeta();
        meta.displayName(Nexus.c(name));
        List<net.kyori.adventure.text.Component> l = new ArrayList<>();
        for (String s : lore) l.add(Nexus.c(s));
        meta.lore(l);
        meta.addItemFlags(ItemFlag.values());
        if (glint) meta.setEnchantmentGlintOverride(true);
        i.setItemMeta(meta);
        return i;
    }

    static ItemStack pane(Material m) { return item(m, " ", List.of(), false); }

    static Material mat(String name, Material def) {
        Material m = name == null || name.isBlank() ? null : Material.matchMaterial(name);
        return m == null || !m.isItem() ? def : m;
    }

    static void open(Player p) {
        Holder h = new Holder("main");
        Inventory inv = Bukkit.createInventory(h, 54, Nexus.c("&3&lɴᴇxᴜs &8· &7modules"));
        h.inv = inv;
        draw(h, true);
        p.openInventory(inv);
        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.4f, 1.6f);
        // the catalog comes from GitHub: fetch it, then draw again
        Bukkit.getScheduler().runTaskAsynchronously(Nexus.get(), () -> {
            Catalog.fetch(false);
            Bukkit.getScheduler().runTask(Nexus.get(), () -> { if (p.getOpenInventory().getTopInventory() == inv) draw(h, false); });
        });
    }

    static void draw(Holder h, boolean loading) {
        Inventory inv = h.inv;
        h.slots.clear();
        for (int i = 0; i < 54; i++) inv.setItem(i, pane(Material.BLACK_STAINED_GLASS_PANE));
        for (int i = 0; i < 9; i++) inv.setItem(i, pane(Material.CYAN_STAINED_GLASS_PANE));
        for (int i = 45; i < 54; i++) inv.setItem(i, pane(Material.CYAN_STAINED_GLASS_PANE));
        int mine = Nexus.build(Nexus.get().getPluginMeta().getVersion());
        List<String> head = new ArrayList<>(List.of("&7The base your modules run on.", "",
                "&8Build " + mine + (Catalog.cacheBuild > 0 ? " &8· latest " + Catalog.cacheBuild : ""), "&8Repo: " + Github.repo()));
        if (Catalog.error != null) { head.add(""); head.add("&c" + Catalog.error); }
        inv.setItem(4, item(Material.BEACON, "&b&lɴᴇxᴜs", head, true));
        inv.setItem(10, item(Material.BOOK, "&f&lᴍᴏᴅᴜʟᴇs", List.of("&7Everything this server can run.", "",
                "&a● &7installed   &e● &7restart to finish", "&8● &7not installed"), false));
        List<Catalog.Entry> list = Catalog.cached();
        if (list.isEmpty()) {
            inv.setItem(22, item(loading ? Material.CLOCK : Material.BARRIER, loading ? "&7Loading the catalog..." : "&cNo modules found",
                    loading ? List.of() : List.of("&7" + (Catalog.error == null ? "The latest build lists no modules." : Catalog.error)), false));
        }
        for (int i = 0; i < list.size() && i < MODULE_SLOTS.length; i++) {
            Catalog.Entry e = list.get(i);
            Plugin pl = Catalog.plugin(e);
            boolean installed = pl != null && !Catalog.leaving(e), waiting = Catalog.waiting(e), leaving = Catalog.leaving(e);
            List<String> lore = new ArrayList<>();
            for (String line : wrap(e.description(), 34)) lore.add("&7" + line);
            lore.add("");
            if (installed) {
                int b = Nexus.build(pl.getPluginMeta().getVersion());
                lore.add("&a● Installed &8(build " + b + ")");
                if (Catalog.cacheBuild > b) lore.add("&e  Build " + Catalog.cacheBuild + " is out: &fUpdate everything &ebelow");
                lore.add("");
                lore.add("&c⇧ Shift-right-click &7to uninstall");
            } else if (waiting) {
                lore.add("&e● Installed: &frestart the server &eto start it");
                lore.add("");
                lore.add("&c⇧ Shift-right-click &7to cancel");
            } else if (leaving) {
                lore.add("&e● Uninstalled: stops at the next restart");
            } else {
                lore.add("&8● Not installed");
                lore.add("");
                lore.add("&a▶ Click &7to install");
            }
            inv.setItem(MODULE_SLOTS[i], item(mat(e.icon(), Material.CHEST), (installed ? "&a&l" : waiting ? "&e&l" : "&f&l") + e.name(), lore, installed));
            h.slots.put(MODULE_SLOTS[i], e.id());
        }
        Set<String> wiping = Wipe.pending();
        inv.setItem(48, item(Material.SPYGLASS, "&b&lᴜᴘᴅᴀᴛᴇ ᴇᴠᴇʀʏᴛʜɪɴɢ", List.of("&7Downloads the newest build of Nexus", "&7and every installed module.",
                "&7They swap in at the next restart.", "", "&a▶ Click"), false));
        List<String> wl = new ArrayList<>(List.of("&7Deletes a module's data (settings,", "&7saved progress) when the server stops,", "&7so it starts fresh.", ""));
        if (!wiping.isEmpty()) { wl.add("&eWaiting to wipe: &f" + String.join(", ", wiping)); wl.add("&8Shift-click to cancel"); wl.add(""); }
        wl.add("&a▶ Click &7to choose");
        inv.setItem(50, item(Material.TNT, "&c&lᴡɪᴘᴇ ᴅᴀᴛᴀ", wl, !wiping.isEmpty()));
        inv.setItem(49, item(Material.CLOCK, "&7Refresh", List.of("&8Fetch the catalog again"), false));
        inv.setItem(53, item(Material.OAK_DOOR, "&7Close", List.of(), false));
    }

    static void openWipe(Player p) {
        Holder h = new Holder("wipe");
        Inventory inv = Bukkit.createInventory(h, 27, Nexus.c("&4&lᴡɪᴘᴇ ᴅᴀᴛᴀ"));
        h.inv = inv;
        for (int i = 0; i < 27; i++) inv.setItem(i, pane(Material.BLACK_STAINED_GLASS_PANE));
        for (int i = 0; i < 9; i++) inv.setItem(i, pane(Material.RED_STAINED_GLASS_PANE));
        for (int i = 18; i < 27; i++) inv.setItem(i, pane(Material.RED_STAINED_GLASS_PANE));
        int slot = 10;
        for (Nexus.Module m : Nexus.MODULES.values()) {
            if (m.plugin() == Nexus.get() || slot > 15) continue;
            inv.setItem(slot, item(Material.TNT_MINECART, "&c&l" + m.name(), List.of("&7Wipes " + m.plugin().getName() + "'s data folder", "&7when the server stops.", "",
                    "&c▶ Click twice &7to confirm"), false));
            h.slots.put(slot++, m.id());
        }
        inv.setItem(16, item(Material.TNT, "&4&lᴇᴠᴇʀʏᴛʜɪɴɢ", List.of("&7Every module's data.", "&8(Nexus keeps its own settings and token.)", "",
                "&c▶ Click twice &7to confirm"), true));
        h.slots.put(16, "all");
        inv.setItem(18, item(Material.ARROW, "&e◀ Back", List.of(), false));
        p.openInventory(inv);
    }

    static List<String> wrap(String s, int width) {
        List<String> out = new ArrayList<>();
        if (s == null || s.isBlank()) return out;
        StringBuilder line = new StringBuilder();
        for (String w : s.split(" ")) {
            if (line.length() + w.length() + 1 > width && line.length() > 0) { out.add(line.toString()); line.setLength(0); }
            if (line.length() > 0) line.append(' ');
            line.append(w);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    @EventHandler
    public void drag(InventoryDragEvent e) { if (e.getView().getTopInventory().getHolder(false) instanceof Holder) e.setCancelled(true); }

    @EventHandler
    public void click(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder(false) instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || !p.isOp()) return;
        int slot = e.getRawSlot();
        if (slot < 0 || slot >= h.inv.getSize()) return;
        ClickType c = e.getClick();
        if (h.page.equals("wipe")) {
            if (slot == 18) { open(p); return; }
            String id = h.slots.get(slot);
            if (id == null) return;
            long now = System.currentTimeMillis();
            if (id.equals(CONFIRM.get(p.getUniqueId())) && now - CONFIRM_AT.getOrDefault(p.getUniqueId(), 0L) < 6000) {
                CONFIRM.remove(p.getUniqueId());
                Nexus.send(p, Wipe.schedule(id));
                p.playSound(p.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.5f, 1.4f);
                open(p);
            } else {
                CONFIRM.put(p.getUniqueId(), id);
                CONFIRM_AT.put(p.getUniqueId(), now);
                Nexus.send(p, "&eClick it again to wipe &f" + (id.equals("all") ? "every module's" : id + "'s") + " &edata.");
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.6f);
            }
            return;
        }
        switch (slot) {
            case 53 -> { p.closeInventory(); return; }
            case 49 -> {
                Bukkit.getScheduler().runTaskAsynchronously(Nexus.get(), () -> { Catalog.fetch(true); Bukkit.getScheduler().runTask(Nexus.get(), () -> draw(h, false)); });
                p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
                return;
            }
            case 48 -> { p.closeInventory(); Nexus.get().async(p, Updates::run); return; }
            case 50 -> {
                if (c.isShiftClick() && !Wipe.pending().isEmpty()) { Wipe.cancel(); Nexus.send(p, "&aNo data will be wiped."); draw(h, false); return; }
                openWipe(p);
                return;
            }
            default -> {}
        }
        String id = h.slots.get(slot);
        if (id == null) return;
        Catalog.Entry en = Catalog.find(id);
        if (en == null) return;
        boolean installed = Catalog.plugin(en) != null && !Catalog.leaving(en);
        if (c == ClickType.SHIFT_RIGHT && (installed || Catalog.waiting(en))) {
            Nexus.send(p, Catalog.uninstall(id));
            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.6f, 1.2f);
            draw(h, false);
            return;
        }
        if (!installed && !Catalog.waiting(en) && c.isLeftClick()) {
            p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.8f, 1.2f);
            Nexus.send(p, "&7Downloading &f" + en.name() + "&7...");
            Bukkit.getScheduler().runTaskAsynchronously(Nexus.get(), () -> {
                String r = Catalog.install(id);
                Bukkit.getScheduler().runTask(Nexus.get(), () -> { Nexus.send(p, r); if (p.getOpenInventory().getTopInventory() == h.inv) draw(h, false); });
            });
        }
    }
}
