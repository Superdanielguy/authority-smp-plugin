package dev.authoritysmp.auth;

import dev.authoritysmp.core.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

/**
 * shrineTiers.sk - the shrine with operator-assigned tiers.
 * Operators put items into 7 tiers with /shrine tiers; players offer items at the altar.
 */
public final class Shrine implements Listener {

    // ---------------------------------------------------------------- options
    static final double THRESHOLD = 350;
    static final int SUCCESS = 200, FAIL = 20;       // cooldown ticks (1 tick = 3 seconds)
    static final double RAND_MIN = -500, RAND_MAX = 200;
    static final double[] WORTH = {0, 1, 4, 12, 35, 100, 300, 800};

    // n, colour, icon, name, roman
    static final String[] HEX = {"", "B8BEC6", "7BE35A", "5CC8FF", "B76BFF", "FFC933", "FF5A5A", "E8FFFF"};
    static final Material[] ICON = {null, Material.COPPER_INGOT, Material.IRON_INGOT, Material.GOLD_INGOT,
            Material.AMETHYST_SHARD, Material.DIAMOND, Material.NETHERITE_INGOT, Material.NETHER_STAR};
    static final String[] NAME = {"", "ᴄᴏᴍᴍᴏɴ", "ᴜɴᴄᴏᴍᴍᴏɴ", "ʀᴀʀᴇ", "ᴇᴘɪᴄ", "ʟᴇɢᴇɴᴅᴀʀʏ", "ᴍʏᴛʜɪᴄ", "ᴅɪᴠɪɴᴇ"};
    static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII"};

    static final String ALTAR = "shrine.altar", MENU = "shrine.tiers", EDITOR = "shrine.editor";

    static String tierName(int t) {
        if (t < 1 || t > 7) return "&7Tier";
        String h = HEX[t];
        return "<##" + h + ">&l‹&f" + ROMAN[t] + "<##" + h + ">&l› <##" + h + ">" + NAME[t];
    }

    static ItemStack tierIcon(int t) { return Items.named(ICON[t], tierName(t)); }

    // ---------------------------------------------------------------- saved data

    static Location location() { return Vars.get("shrine.location") instanceof Location l ? l : null; }

    /** the name an item is saved under: a plain diamond is "diamond"; a renamed / enchanted one is a different item */
    static String key(ItemStack i) {
        String base = i.getType().getKey().getKey().replace('_', ' ');
        ItemStack one = i.clone();
        one.setAmount(1);
        if (!one.hasItemMeta() || one.isSimilar(new ItemStack(one.getType()))) return base;
        return base + " #" + Integer.toHexString(one.getItemMeta().getAsString().hashCode());
    }

    static int tierOf(ItemStack i) {
        if (Items.isAir(i)) return 0;
        Integer t = Vars.integer("shrine.t.of::" + key(i));
        return t == null ? 0 : t;
    }

    static double worthOf(int t) {
        Double w = Vars.num("shrine.t.worth::" + t);
        if (w != null) return w;
        return t >= 1 && t <= 7 ? WORTH[t] : 0;
    }

    static String fmt(double n) { return Txt.n(Math.round(n * 10) / 10.0); }

    static double cdSuccess() { return Vars.num("shrine.cd.success", SUCCESS); }

    static double cdFail() { return Vars.num("shrine.cd.fail", FAIL); }

    // ---------------------------------------------------------------- altar layout (rows 2-4, columns 2-8)

    static int offerSlot(int k) {
        if (k <= 7) return 9 + k;
        if (k <= 14) return 11 + k;
        return 13 + k;
    }

    static final Set<Integer> OFFER = new HashSet<>();
    static { for (int k = 1; k <= 21; k++) OFFER.add(offerSlot(k)); }

    static int filled(Inventory inv) {
        int n = 0;
        for (int k = 1; k <= 21; k++) if (!Items.isAir(inv.getItem(offerSlot(k)))) n++;
        return n;
    }

    static int worthy(Inventory inv) {
        int n = 0;
        for (int k = 1; k <= 21; k++) if (tierOf(inv.getItem(offerSlot(k))) > 0) n++;
        return n;
    }

    static double total(Inventory inv) {
        double total = 0;
        for (int k = 1; k <= 21; k++) {
            ItemStack i = inv.getItem(offerSlot(k));
            int t = tierOf(i);
            if (t > 0) total += i.getAmount() * worthOf(t);
        }
        return total;
    }

    static void consume(Inventory inv) {
        for (int k = 1; k <= 21; k++) if (tierOf(inv.getItem(offerSlot(k))) > 0) inv.setItem(offerSlot(k), null);
    }

    static void giveBack(Player p, Inventory inv) {
        for (int k = 1; k <= 21; k++) {
            int n = offerSlot(k);
            ItemStack i = inv.getItem(n);
            if (Items.isAir(i)) continue;
            inv.setItem(n, null);
            Map<Integer, ItemStack> left = p.getInventory().addItem(i);
            for (ItemStack l : left.values()) p.getWorld().dropItem(p.getLocation(), l);
        }
    }

    // ---------------------------------------------------------------- altar display

    static final Map<UUID, Inventory> OPEN = new HashMap<>();
    static final Set<UUID> REFRESH = new HashSet<>(), OPENING = new HashSet<>();

    static void legend(Inventory inv, int t, double c, double raw) {
        int slot = 36 + t;
        ItemStack icon = tierIcon(t);
        Items.lore(icon, "&7Worth per item: &f" + fmt(worthOf(t)), "&7Offered: &f" + Txt.n(c) + " &7item(s)", "&7Counts as: &e" + fmt(raw));
        inv.setItem(slot, icon);
    }

    static void button(Inventory inv, Player p, double total, double dead) {
        String tot = fmt(total);
        Object pts = Vars.get("points::" + D.u(p));
        inv.setItem(51, Items.named(Material.EMERALD, "<##FFE27A>&l‹&f⌀<##FFE27A>&l› <##FFE27A>sᴋɪʟʟ ᴘᴏɪɴᴛs",
                "&7You currently have &e" + (pts == null ? "0" : Txt.of(pts)) + "⌀"));
        String star = "<##FFE27A>&l‹&f+<##FFE27A>&l› <##FFE27A>sᴀᴄʀɪғɪᴄᴇ";
        if (total >= THRESHOLD) {
            long sp = (long) Math.ceil(total / THRESHOLD);
            inv.setItem(49, Items.named(Material.NETHER_STAR, star, "&7Offering worth: &e" + tot,
                    "&a✔ &7Enough for about &e" + sp + "⌀ &7skill point(s)", "&8The shrine's mood may sway the result.", "", "&eClick to sacrifice"));
        } else if (total > 0) {
            inv.setItem(49, Items.named(Material.NETHER_STAR, star, "&7Offering worth: &e" + tot,
                    "&c✘ &7Below the &e" + Txt.n(THRESHOLD) + " &7the shrine asks for", "&8Only a kind mood would accept it.", "", "&eClick to sacrifice"));
        } else {
            inv.setItem(49, Items.named(Material.NETHER_STAR, star, "&7Nothing of worth offered yet.",
                    "&8Put items into the altar above.", "", "&eClick to sacrifice"));
        }
        if (dead > 0) {
            inv.setItem(45, Items.named(Material.BARRIER, "<##FF5A5A>&l‹&f!<##FF5A5A>&l› <##FF5A5A>ɴᴏ ᴛɪᴇʀ",
                    "&7&f" + Txt.n(dead) + " &7offered item(s) are not in any tier.", "&8They are worth nothing and stay with you.", ""));
        } else {
            inv.setItem(45, pane(Material.PURPLE_STAINED_GLASS_PANE));
        }
    }

    static void refresh(Player p) {
        Inventory inv = OPEN.get(p.getUniqueId());
        if (inv == null) return;
        double total = 0, dead = 0;
        double[] cnt = new double[8], raw = new double[8];
        for (int k = 1; k <= 21; k++) {
            ItemStack i = inv.getItem(offerSlot(k));
            if (Items.isAir(i)) continue;
            int amt = i.getAmount();
            int t = tierOf(i);
            if (t > 0) {
                double w = amt * worthOf(t);
                cnt[t] += amt;
                raw[t] += w;
                total += w;
            } else dead += amt;
        }
        for (int t = 1; t <= 7; t++) legend(inv, t, cnt[t], raw[t]);
        button(inv, p, total, dead);
    }

    /** refresh a moment after a click (the click has not moved the items yet when the event fires) */
    static void queueRefresh(Player p) {
        if (!OPEN.containsKey(p.getUniqueId())) return;
        if (!REFRESH.add(p.getUniqueId())) return;
        Sched.later(2, () -> {
            REFRESH.remove(p.getUniqueId());
            refresh(p);
        });
    }

    static ItemStack pane(Material m) { return Items.named(m, " "); }

    /** players at a Spirit World shrine: the same altar, but their own shrine (no shared cooldown, its own mood) */
    static final Set<UUID> SPIRIT = new HashSet<>();

    /** the Shrine Altar for a Spirit World shrine (dev.authoritysmp.core.SpiritWorld) */
    public static void openSpiritAltar(Player p) {
        SPIRIT.add(p.getUniqueId());
        openAltar(p);
    }

    static boolean spirit(Player p) { return SPIRIT.contains(p.getUniqueId()); }

    static void openAltar(Player p) {
        if (!spirit(p) && !(Vars.le("shrine.cooldown", 0))) return;
        if (OPENING.contains(p.getUniqueId())) return;
        Fx.soundTo("block.conduit.activate", p);
        Inventory gui = Gui.create(ALTAR, 6, "<##A1FFFF>Shrine Altar");
        Gui.fill(gui, 0, 53, pane(Material.BLACK_STAINED_GLASS_PANE));
        Gui.fill(gui, 0, 8, pane(Material.PURPLE_STAINED_GLASS_PANE));
        Gui.fill(gui, 45, 53, pane(Material.PURPLE_STAINED_GLASS_PANE));
        for (int n : OFFER) gui.setItem(n, null);
        gui.setItem(47, Items.named(Material.BOOK, "<##A1FFFF>&l‹&f?<##A1FFFF>&l› <##A1FFFF>ʜᴏᴡ ɪᴛ ᴡᴏʀᴋs",
                "&7• &fPut items into the altar", "&7• &fEach item has a tier set by the staff", "&7• &fHigher tiers are worth more",
                "&7• &fReach &e" + Txt.n(THRESHOLD) + " &fworth for skill points", "&7• &fItems without a tier stay with you",
                "&7• &fThe shrine's mood shifts the result", "&8  (it can help or hurt)"));
        REFRESH.remove(p.getUniqueId());
        OPENING.add(p.getUniqueId());
        p.openInventory(gui);
        OPEN.put(p.getUniqueId(), gui);
        refresh(p);
        Sched.later(5, () -> OPENING.remove(p.getUniqueId()));
    }

    // ---------------------------------------------------------------- operator menus

    static final Map<UUID, Integer> ED_TIER = new HashMap<>(), ED_PAGE = new HashMap<>();
    static final Map<UUID, Map<Integer, String>> ED_KEYS = new HashMap<>();
    static final Map<UUID, Inventory> ED_INV = new HashMap<>();

    static void openTiers(Player p) {
        Inventory gui = Gui.create(MENU, 3, "<##A1FFFF>Shrine Tiers");
        Gui.fill(gui, 0, 26, pane(Material.BLACK_STAINED_GLASS_PANE));
        Gui.fill(gui, 0, 8, pane(Material.PURPLE_STAINED_GLASS_PANE));
        Gui.fill(gui, 18, 26, pane(Material.PURPLE_STAINED_GLASS_PANE));
        int[] c = new int[8];
        for (Object v : Vars.list("shrine.t.of")) if (v instanceof Number n && n.intValue() >= 1 && n.intValue() <= 7) c[n.intValue()]++;
        for (int t = 1; t <= 7; t++) {
            ItemStack icon = tierIcon(t);
            Items.lore(icon, "&7Worth per item: &e" + fmt(worthOf(t)), "&7Items in this tier: &f" + c[t], "", "&eClick to edit");
            gui.setItem(9 + t, icon);
        }
        gui.setItem(22, Items.named(Material.BOOK, "<##A1FFFF>&l‹&f?<##A1FFFF>&l› <##A1FFFF>sʜʀɪɴᴇ ᴛɪᴇʀs",
                "&7• &fPick a tier to edit it", "&7• &fClick items in your inventory to add them", "&7• &fItems without a tier are worth nothing",
                "&7• &fEvery item of a tier is worth the same", "&7• &fYou can change a tier's worth in its editor"));
        p.openInventory(gui);
    }

    static void openEditor(Player p, int t) {
        Inventory gui = Gui.create(EDITOR, 6, "<##A1FFFF>Shrine Tier Editor");
        Gui.fill(gui, 0, 53, pane(Material.BLACK_STAINED_GLASS_PANE));
        Gui.fill(gui, 36, 44, pane(Material.PURPLE_STAINED_GLASS_PANE));
        Gui.fill(gui, 45, 53, pane(Material.PURPLE_STAINED_GLASS_PANE));
        for (int i = 0; i <= 35; i++) gui.setItem(i, null);
        int[][] btn = {{37, -100}, {38, -10}, {39, -1}, {41, 1}, {42, 10}, {43, 100}};
        for (int[] b : btn) {
            boolean up = b[1] > 0;
            gui.setItem(b[0], Items.named(up ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE,
                    (up ? "&a&l+" : "&c&l") + b[1], up ? "&7Raises the worth of every item" : "&7Lowers the worth of every item",
                    "&7in this tier by &f" + Math.abs(b[1]) + "&7."));
        }
        gui.setItem(45, Items.named(Material.ARROW, "&e◀ Back to the tiers"));
        p.openInventory(gui);
        ED_INV.put(p.getUniqueId(), gui);
        ED_TIER.put(p.getUniqueId(), t);
        ED_PAGE.put(p.getUniqueId(), 1);
        renderEditor(p);
    }

    static void renderEditor(Player p) {
        Inventory inv = ED_INV.get(p.getUniqueId());
        Integer t = ED_TIER.get(p.getUniqueId());
        if (inv == null || t == null) return;
        int page = ED_PAGE.getOrDefault(p.getUniqueId(), 1);
        List<String> keys = new ArrayList<>();
        for (Map.Entry<String, Object> en : Vars.entries("shrine.t.of").entrySet())
            if (en.getValue() instanceof Number n && n.intValue() == t) keys.add(en.getKey());
        int count = keys.size();
        int pages = Math.max(1, (int) Math.ceil(count / 36.0));
        page = Math.max(1, Math.min(page, pages));
        ED_PAGE.put(p.getUniqueId(), page);
        String wt = fmt(worthOf(t));
        Map<Integer, String> slotKeys = new HashMap<>();
        for (int i = 0; i <= 35; i++) inv.setItem(i, null);
        int start = (page - 1) * 36;
        for (int k = 1; k <= 36; k++) {
            int idx = start + k;
            if (idx > count) break;
            String key = keys.get(idx - 1);
            Object it = Vars.get("shrine.t.item::" + key);
            if (!(it instanceof ItemStack stack)) continue;
            ItemStack show = stack.clone();
            Items.lore(show, "", "&7Worth each: &e" + wt, "", "&cClick to remove");
            inv.setItem(k - 1, show);
            slotKeys.put(k - 1, key);
        }
        ED_KEYS.put(p.getUniqueId(), slotKeys);
        ItemStack icon = tierIcon(t);
        Items.lore(icon, "&7Worth per item: &e" + wt, "&7Items in this tier: &f" + count, "", "&8Use the buttons next to this to change the worth");
        inv.setItem(40, icon);
        inv.setItem(47, page > 1 ? Items.named(Material.ARROW, "&e◀ Previous page", "&7Page &f" + page + "&7/&f" + pages)
                : pane(Material.PURPLE_STAINED_GLASS_PANE));
        inv.setItem(51, page < pages ? Items.named(Material.ARROW, "&eNext page ▶", "&7Page &f" + page + "&7/&f" + pages)
                : pane(Material.PURPLE_STAINED_GLASS_PANE));
        inv.setItem(49, Items.named(Material.BOOK, "<##A1FFFF>&l‹&f?<##A1FFFF>&l› <##A1FFFF>ᴛɪᴇʀ ᴇᴅɪᴛᴏʀ",
                "&7Editing: " + tierName(t), "", "&f• &7Click an item in &fyour inventory", "&7  to add it to this tier",
                "&f• &7Click an item in the list to remove it", "&f• &7Adding an item moves it out of its old tier", "", "&8Page " + page + "/" + pages));
    }

    static String itemName(ItemStack i) {
        String n = Items.nameText(i);
        return n.isEmpty() ? i.getType().getKey().getKey().replace('_', ' ') : n;
    }

    static void assign(Player p, ItemStack i, int t) {
        String k = key(i);
        Integer old = Vars.integer("shrine.t.of::" + k);
        if (old != null && old == t) {
            Txt.send(p, "<##A1FFFF>&e" + itemName(i) + "<##A1FFFF> is already in " + tierName(t));
            Fx.soundTo("entity.villager.no", p);
            return;
        }
        Vars.set("shrine.t.of::" + k, t);
        ItemStack one = i.clone();
        one.setAmount(1);
        Vars.set("shrine.t.item::" + k, one);
        Fx.soundTo("entity.experience_orb.pickup", p);
        if (old != null) Txt.send(p, "<##A1FFFF>Moved &e" + itemName(i) + "<##A1FFFF> from " + tierName(old) + "<##A1FFFF> to " + tierName(t));
        else Txt.send(p, "<##A1FFFF>Added &e" + itemName(i) + "<##A1FFFF> to " + tierName(t));
        renderEditor(p);
    }

    static void remove(Player p, String k, int t) {
        Object it = Vars.get("shrine.t.item::" + k);
        Vars.delete("shrine.t.of::" + k);
        Vars.delete("shrine.t.item::" + k);
        Fx.soundTo("block.anvil.land", 0.3, 1, p);
        Txt.send(p, "<##A1FFFF>Removed &e" + (it instanceof ItemStack s ? itemName(s) : k) + "<##A1FFFF> from " + tierName(t));
        renderEditor(p);
    }

    static void addWorth(Player p, int t, int d) {
        double w = U.clamp(worthOf(t) + d, 0, 100000);
        Vars.set("shrine.t.worth::" + t, w);
        Fx.soundTo("ui.button.click", p);
        renderEditor(p);
    }

    // ---------------------------------------------------------------- events: altar

    @EventHandler
    public void altarClick(InventoryClickEvent e) {
        if (!Gui.is(e.getView().getTopInventory(), ALTAR) || !(e.getWhoClicked() instanceof Player p)) return;
        Inventory top = e.getView().getTopInventory();
        if (e.getClickedInventory() == null) return;
        if (e.getClickedInventory() != top) {
            queueRefresh(p);   // shift-clicking items in or out
            return;
        }
        int slot = e.getSlot();
        if (OFFER.contains(slot)) { queueRefresh(p); return; }
        e.setCancelled(true);
        if (slot == 49) sacrifice(p, top);
    }

    @EventHandler
    public void altarDrag(InventoryDragEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String id = Gui.id(e.getView().getTopInventory());
        if (ALTAR.equals(id)) {
            for (int raw : e.getRawSlots()) {
                if (raw < e.getView().getTopInventory().getSize() && !OFFER.contains(raw)) { e.setCancelled(true); return; }
            }
            queueRefresh(p);
        } else if (MENU.equals(id) || EDITOR.equals(id)) e.setCancelled(true);
    }

    static void sacrifice(Player p, Inventory inv) {
        if (spirit(p)) { spiritSacrifice(p, inv); return; }
        if (!Vars.le("shrine.cooldown", 0)) {
            Txt.send(p, "&cThe shrine has already been used and is still recharging.");
            Fx.soundTo("entity.villager.no", p);
            return;
        }
        if (filled(inv) == 0) {
            Txt.send(p, "&cThe shrine demands an offering.");
            Fx.soundTo("entity.villager.no", p);
            return;
        }
        if (worthy(inv) == 0) {
            Txt.send(p, "&cThe shrine has no use for these items. &7(None of them are in a tier.)");
            Fx.soundTo("entity.villager.no", p);
            return;
        }
        double total = total(inv);
        Fx.sound("entity.experience_orb.pickup", p);
        Double mood = Vars.num("shrine.random");
        if (mood != null) total += mood;
        consume(inv);
        Location loc = location();
        if (total >= THRESHOLD) {
            int sp = (int) Math.ceil(total / THRESHOLD);
            Vars.set("shrine.cooldown", cdSuccess());
            p.closeInventory();
            Txt.send(p, "<##A1FFFF>The &eShrine<##A1FFFF> accepts your offering. &e+" + sp + "⌀");
            if (loc != null) {
                Fx.draw(30, Particle.FIREWORK, loc, null, 0.1, false);
                strikeFake(loc);
                awardSkillPoints(p, sp);
                Shapes.firework(Vec.above(loc, 0.5), Fx.color("black"));
            } else awardSkillPoints(p, sp);
        } else {
            Vars.set("shrine.cooldown", cdFail());
            p.closeInventory();
            Txt.send(p, "&cThe shrine rejects your offering.");
            strikeFake(p.getLocation());
            if (loc != null) Shapes.firework(Vec.above(loc, 0.5), Fx.color("black"));
            if (total <= 0) {
                U.potion(p, PotionEffectType.WEAKNESS, 1, 10 * 60 * 20);
                if (U.chance(50)) U.potion(p, PotionEffectType.MINING_FATIGUE, 1, 10 * 60 * 20);
                if (U.chance(50)) U.potion(p, PotionEffectType.DARKNESS, 1, 10 * 60 * 20);
                Fx.draw(1, Particle.ELDER_GUARDIAN, p.getLocation(), null, 0, false);
                Fx.sound("entity.elder_guardian.curse", p);
            }
        }
    }

    /** a Spirit World offering: the same tiers, worth and threshold, judged by that shrine's own mood */
    static void spiritSacrifice(Player p, Inventory inv) {
        if (filled(inv) == 0) {
            Txt.send(p, "&cThe shrine demands an offering.");
            Fx.soundTo("entity.villager.no", p);
            return;
        }
        if (worthy(inv) == 0) {
            Txt.send(p, "&cThe shrine has no use for these items. &7(None of them are in a tier.)");
            Fx.soundTo("entity.villager.no", p);
            return;
        }
        double total = total(inv);
        Vars.add("spirit.worth::" + D.u(p), total); // kept for the trials to come
        total += U.rnd(RAND_MIN, RAND_MAX);
        Fx.sound("entity.experience_orb.pickup", p);
        consume(inv);
        p.closeInventory();
        if (total >= THRESHOLD) {
            int sp = (int) Math.ceil(total / THRESHOLD);
            Txt.send(p, "<##A1FFFF>The &eSpirit Shrine<##A1FFFF> accepts your offering. &e+" + sp + "⌀");
            Fx.draw(30, Particle.END_ROD, p.getLocation(), null, 0.1, false);
            awardSkillPoints(p, sp);
            dev.authoritysmp.core.SpiritWorld.offered(p);
        } else {
            Txt.send(p, "&cThe shrine rejects your offering.");
            Fx.sound("block.beacon.deactivate", p);
        }
    }

    static void strikeFake(Location l) {
        if (l != null && l.getWorld() != null) l.getWorld().strikeLightningEffect(l);
    }

    @EventHandler
    public void altarClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        String id = Gui.id(e.getInventory());
        if (ALTAR.equals(id)) {
            giveBack(p, e.getInventory());
            SPIRIT.remove(p.getUniqueId());
            OPEN.remove(p.getUniqueId());
            REFRESH.remove(p.getUniqueId());
        } else if (EDITOR.equals(id) && ED_INV.get(p.getUniqueId()) == e.getInventory()) {
            ED_INV.remove(p.getUniqueId());
            ED_TIER.remove(p.getUniqueId());
            ED_PAGE.remove(p.getUniqueId());
            ED_KEYS.remove(p.getUniqueId());
        }
    }

    // ---------------------------------------------------------------- events: operator menus

    @EventHandler
    public void menuClick(InventoryClickEvent e) {
        String id = Gui.id(e.getView().getTopInventory());
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (MENU.equals(id)) {
            e.setCancelled(true);
            if (e.getClickedInventory() != e.getView().getTopInventory()) return;
            int slot = e.getSlot();
            if (slot >= 10 && slot <= 16) {
                int t = slot - 9;
                Fx.soundTo("ui.button.click", p);
                p.closeInventory();
                Sched.later(1, () -> openEditor(p, t));
            }
        } else if (EDITOR.equals(id)) {
            e.setCancelled(true);
            Integer t = ED_TIER.get(p.getUniqueId());
            if (t == null || e.getClickedInventory() == null) return;
            if (e.getClickedInventory() != e.getView().getTopInventory()) {
                ItemStack it = e.getCurrentItem();
                if (Items.isAir(it)) Txt.send(p, "&cThat slot is empty.");
                else assign(p, it, t);
                return;
            }
            int slot = e.getSlot();
            switch (slot) {
                case 45 -> {
                    Fx.soundTo("ui.button.click", p);
                    p.closeInventory();
                    Sched.later(1, () -> openTiers(p));
                }
                case 47 -> page(p, -1);
                case 51 -> page(p, 1);
                case 37 -> addWorth(p, t, -100);
                case 38 -> addWorth(p, t, -10);
                case 39 -> addWorth(p, t, -1);
                case 41 -> addWorth(p, t, 1);
                case 42 -> addWorth(p, t, 10);
                case 43 -> addWorth(p, t, 100);
                default -> {
                    if (slot >= 0 && slot <= 35) {
                        ItemStack cur = e.getCursor();
                        if (!Items.isAir(cur)) { assign(p, cur, t); return; }
                        String k = ED_KEYS.getOrDefault(p.getUniqueId(), Map.of()).get(slot);
                        if (k != null) remove(p, k, t);
                    }
                }
            }
        }
    }

    static void page(Player p, int d) {
        ED_PAGE.merge(p.getUniqueId(), d, Integer::sum);
        Fx.soundTo("ui.button.click", p);
        renderEditor(p);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID u = e.getPlayer().getUniqueId();
        OPEN.remove(u);
        OPENING.remove(u);
        REFRESH.remove(u);
        ED_INV.remove(u);
        ED_TIER.remove(u);
        ED_PAGE.remove(u);
        ED_KEYS.remove(u);
    }

    // ---------------------------------------------------------------- the shrine block

    @EventHandler(priority = EventPriority.LOW)
    public void onBreak(BlockBreakEvent e) {
        Location l = location();
        if (l != null && e.getBlock().getLocation().getWorld() == l.getWorld() && e.getBlock().getLocation().distance(l) <= 0.1)
            e.setCancelled(true);
    }

    @EventHandler
    public void onClickShrine(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() == Action.PHYSICAL) return;
        Location l = location();
        if (l == null) return;
        Player p = e.getPlayer();
        Block clicked = e.getClickedBlock();
        boolean hit = clicked != null && sameBlock(clicked.getLocation(), l);
        if (!hit) {
            Block target = p.getTargetBlockExact(100);
            hit = target != null && sameBlock(target.getLocation(), l);
        }
        if (!hit) return;
        e.setCancelled(true);
        if (Vars.le("shrine.cooldown", 0)) openAltar(p);
    }

    static boolean sameBlock(Location a, Location b) {
        return a.getWorld() == b.getWorld() && a.getBlockX() == b.getBlockX() && a.getBlockY() == b.getBlockY() && a.getBlockZ() == b.getBlockZ();
    }

    /** every 3 seconds: cooldown tick, the new mood, and the particle column */
    static void every3s() {
        if (Vars.gt("shrine.cooldown", 0)) {
            Vars.sub("shrine.cooldown", 1);
            if (Vars.eq("shrine.cooldown", 0)) {
                Vars.set("shrine.random", U.rnd(RAND_MIN, RAND_MAX));
                Location l = location();
                if (l != null) {
                    Fx.sound("block.conduit.activate", 5, 0.8, l);
                    Fx.sound("block.conduit.activate", 5, 1, l);
                    Shapes.firework(l, Fx.color("white"));
                    Shapes.firework(l, Fx.color("black"));
                }
            }
        }
        Location loc0 = location();
        if (loc0 == null) return;
        Vector v = Vec.sph(0.8, 0, 0), v1 = Vec.sph(0.8, 180, 0), v11 = Vec.sph(0.8, 0, 0);
        Vector[] vs = {Vec.sph(1.5, 0, 0), Vec.sph(1.5, 120, 0), Vec.sph(1.5, 240, 0)};
        Location loc1 = loc0.clone();
        Location[] loc = {loc0.clone()};
        Color dark = Fx.rgb(50, 50, 50), white = Fx.color("white");
        Sched.repeat(30, 1, i -> {
            if (Vars.gt("shrine.cooldown", 0)) {
                double n = i / 20.0;
                Vector off = U.vec(0, n, 0);
                Fx.draw(0, Particle.DUST, Vec.add(loc[0], v), off, 0.2, Fx.dust(dark, 1.3), true);
                Fx.draw(0, Particle.DUST, Vec.add(loc[0], v), off, 0.2, Fx.dust(white, 1.3), true);
                Vec.addYaw(v, 24);
                Fx.draw(0, Particle.DUST, Vec.add(loc[0], v1), off, 0.2, Fx.dust(white, 1.3), true);
                Fx.draw(0, Particle.DUST, Vec.add(loc[0], v1), off, 0.2, Fx.dust(dark, 1.3), true);
                Vec.addYaw(v1, 24);
            }
            Fx.draw(1, Particle.END_ROD, Vec.add(loc1, v11), null, 0, true);
            for (Vector x : vs) {
                Fx.draw(1, Particle.FIREWORK, Vec.add(loc[0], x), null, 0, true);
                Vec.addYaw(x, 24);
            }
            Vec.addYaw(v11, 24);
            loc[0] = Vec.above(loc[0], 0.25);
            return true;
        });
    }

    static void every6s() {
        Location l = location();
        if (l == null) return;
        if (Vars.gt("shrine.cooldown", 0)) Fx.sound("block.beacon.ambient", 3, U.rnd(0.6, 0.8), l);
        else Fx.sound("block.beacon.ambient", 3, U.rnd(1, 1.1), l);
    }

    public static void awardSkillPoints(Player p, int n) {
        String u = D.u(p);
        long wait = n > 20 ? 4 : n > 11 ? 7 : n > 4 ? 10 : 13;
        Sched.repeat(n, wait, i -> {
            Vars.add("points::" + u, 1);
            if (p.isOnline()) {
                Fx.draw(5, Particle.WAX_OFF, Vec.above(p.getLocation(), 1), U.vec(0.3, 0.3, 0.3), 0.3, false);
                Fx.sound("entity.experience_orb.pickup", 1, 1.15, p);
            }
            return true;
        }, () -> {
            if (!p.isOnline()) return;
            Fx.sound("entity.player.levelup", 1, 0.7, p);
            Fx.sound("block.conduit.activate", 1, 0.7, p);
            Fx.sound("block.respawn_anchor.charge", 1, 0.7, p);
            Fx.sound("block.beacon.activate", 1, 0.7, p);
        });
    }


    // ---------------------------------------------------------------- the preset: the old shrine.sk's item values, put into the tiers

    /** what each item was worth in the old shrine.sk (its base value; the extra for one authority isn't used here) */
    static final Object[][] OLD_VALUES = {
            {"diamond", 50}, {"diamond_block", 450}, {"iron_ingot", 0.5}, {"iron_block", 4.5},
            {"emerald", 0.3}, {"gold_ingot", 0.3}, {"emerald_block", 3}, {"gold_block", 3},
            {"netherite_scrap", 150}, {"ancient_debris", 150}, {"netherite_ingot", 650}, {"netherite_block", 5850},
            {"redstone", 1}, {"redstone_block", 9}, {"lapis_lazuli", 1.1}, {"lapis_block", 10},
            {"copper_ingot", 1}, {"copper_block", 9}, {"amethyst_shard", 5}, {"amethyst_block", 5},
            {"golden_carrot", 4.5}, {"golden_apple", 40}, {"enchanted_golden_apple", 450},
            {"charcoal", 1}, {"flint", 2}, {"quartz", 5}, {"quartz_block", 20},
            {"nether_star", 2400}, {"beacon", 2600}, {"heavy_core", 1200},
            {"honeycomb", 25}, {"ink_sac", 7}, {"glow_ink_sac", 30}, {"turtle_scute", 40}, {"armadillo_scute", 5},
            {"slime_ball", 1}, {"prismarine_shard", 20}, {"nautilus_shell", 45}, {"heart_of_the_sea", 170},
            {"fire_charge", 10}, {"conduit", 650}, {"blaze_rod", 9}, {"blaze_powder", 4.5}, {"breeze_rod", 11},
            {"wind_charge", 4}, {"ender_pearl", 40}, {"ender_eye", 45}, {"echo_shard", 85}, {"pufferfish", 12},
            {"blue_ice", 8}, {"book", 2}, {"magma_cream", 4}, {"ghast_tear", 75}, {"glowstone_dust", 2},
            {"glowstone", 18}, {"cake", 120}, {"totem_of_undying", 225}, {"wither_skeleton_skull", 225}, {"tnt", 50},
            {"end_crystal", 1000}, {"respawn_anchor", 420}, {"obsidian", 35}, {"crying_obsidian", 45},
            {"sculk", 13}, {"sculk_sensor", 13}, {"sculk_catalyst", 80}, {"moss_block", 0.5}, {"big_dripleaf", 0.5},
            {"torchflower", 15}, {"bamboo", 1},
            // whole groups (item tags)
            {"#trim_templates", 75}, {"#logs", 1}, {"#skulls", 450}, {"#flowers", 0.5}
    };
    /** coral items (the old script used the corals tag) */
    static final double CORAL = 4;

    /** the tier whose worth is closest to v (on a log scale, so 40 lands nearer 35 than 100) */
    static int nearestTier(double v) {
        int best = 1;
        double bd = Double.MAX_VALUE;
        for (int t = 1; t <= 7; t++) {
            double d = Math.abs(Math.log(Math.max(0.01, v)) - Math.log(worthOf(t)));
            if (d < bd - 1e-9) { bd = d; best = t; }
        }
        return best;
    }

    static void preset(org.bukkit.command.CommandSender s, boolean overwrite) {
        Map<Material, Double> vals = new java.util.LinkedHashMap<>();
        for (Object[] row : OLD_VALUES) {
            String name = (String) row[0];
            double v = ((Number) row[1]).doubleValue();
            if (name.startsWith("#")) {
                org.bukkit.Tag<Material> tag = Bukkit.getTag(org.bukkit.Tag.REGISTRY_ITEMS, NamespacedKey.minecraft(name.substring(1)), Material.class);
                if (tag == null) continue;
                for (Material m : tag.getValues()) vals.putIfAbsent(m, v);
            } else {
                Material m = Material.matchMaterial(name);
                if (m != null) vals.put(m, v);
            }
        }
        for (Material m : Material.values())
            if (m.isItem() && !m.isLegacy() && m.name().contains("CORAL") && !m.name().contains("DEAD")) vals.putIfAbsent(m, CORAL);
        int added = 0, moved = 0, kept = 0;
        int[] per = new int[8];
        for (Map.Entry<Material, Double> en : vals.entrySet()) {
            ItemStack one = new ItemStack(en.getKey());
            String k = key(one);
            Integer old = Vars.integer("shrine.t.of::" + k);
            int t = nearestTier(en.getValue());
            if (old != null && !overwrite) { kept++; continue; }
            if (old != null && old == t) { kept++; continue; }
            Vars.set("shrine.t.of::" + k, t);
            Vars.set("shrine.t.item::" + k, one);
            per[t]++;
            if (old != null) moved++; else added++;
        }
        StringBuilder sb = new StringBuilder();
        for (int t = 1; t <= 7; t++) if (per[t] > 0) sb.append("\n&7 • ").append(tierName(t)).append("&7: &f").append(per[t]);
        Txt.send(s, "<##A1FFFF>Shrine preset loaded: &e" + added + "<##A1FFFF> added, &e" + moved + "<##A1FFFF> moved, &e" + kept
                + "<##A1FFFF> left as they were" + (overwrite ? "" : " &8(use /shrine preset overwrite to replace those)") + sb);
        if (s instanceof Player p) Fx.soundTo("entity.player.levelup", p);
    }

    // ---------------------------------------------------------------- command

    public static void enable() {
        Sched.timer(60, 60, Shrine::every3s);
        Sched.timer(120, 120, Shrine::every6s);
        Cmd.register("shrine", List.of(), true, (s, a) -> {
            String sub = a.length > 0 ? a[0].toLowerCase() : "";
            Player p = s instanceof Player pl ? pl : null;
            switch (sub) {
                case "set" -> {
                    if (p == null) return;
                    Block b = p.getTargetBlockExact(100);
                    if (b != null) {
                        Vars.set("shrine.location", b.getLocation());
                        Vars.set("shrine.cooldown", 1);
                        Txt.send(p, "<##A1FFFF>&eShrine<##A1FFFF> location set to your targetted block");
                    } else Txt.send(p, "&cYou are not looking at a block");
                }
                case "cooldown" -> {
                    Txt.send(s, "<##A1FFFF>Reset the cooldown of the &eShrine");
                    Vars.set("shrine.cooldown", 1);
                }
                case "tiers" -> { if (p != null) openTiers(p); }
                case "preset" -> preset(s, a.length > 1 && a[1].equalsIgnoreCase("overwrite"));
                case "success", "fail" -> {
                    boolean succ = sub.equals("success");
                    Double m = a.length > 1 ? Cmd.number(a[1]) : null;
                    if (a.length > 1 && m != null) {
                        if (m <= 0) { Txt.send(s, "&cThe cooldown has to be more than 0 minutes."); return; }
                        long ticks = Math.max(1, Math.round(m * 20));
                        Vars.set(succ ? "shrine.cd.success" : "shrine.cd.fail", ticks);
                        Txt.send(s, "<##A1FFFF>Shrine cooldown after a &e" + sub + "<##A1FFFF> sacrifice set to &e" + Txt.n(ticks / 20.0) + " minute(s)");
                    } else {
                        double min = (succ ? cdSuccess() : cdFail()) / 20;
                        Txt.send(s, "<##A1FFFF>Cooldown after a &e" + (succ ? "successful" : "failed") + "<##A1FFFF> sacrifice: &e" + Txt.n(min)
                                + " minute(s)&7 (change it with /shrine " + sub + " [minutes])");
                    }
                }
                default -> {
                    if (a.length == 0) { Txt.send(s, "&cUsage: /shrine <set|cooldown|delete|tiers|preset|success|fail>"); return; }
                    Txt.send(s, "<##A1FFFF>Deleted the &eShrine");
                    Vars.delete("shrine.location");
                }
            }
        }, (s, a) -> a.length <= 1 ? Cmd.opts(a.length == 0 ? "" : a[0], "set", "cooldown", "delete", "tiers", "preset", "success", "fail")
                : a.length == 2 && a[0].equalsIgnoreCase("preset") ? Cmd.opts(a[1], "overwrite") : List.of());
    }
}
