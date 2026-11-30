package dev.authoritysmp;

import dev.authoritysmp.core.*;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * /admin: the server's control panel (ops only). A hub with one page per area; the Gameplay page sets explosion and
 * weapon damage, item cooldowns, which risky items can be crafted, and the client locks (fog, fullbright) the mod
 * enforces. Every setting is saved and takes effect straight away.
 */
public final class Admin implements Listener {

    static final String HUB = "admin.hub", GAMEPLAY = "admin.gameplay";

    // ------------------------------------------------------------------ the settings

    /** a number you click up and down */
    record Num(String key, Material icon, String name, String desc, double def, double step, double big, double min, double max, String unit) {
        double get() { return Vars.num("admin." + key, def); }
        void set(double v) {
            v = Math.max(min, Math.min(max, Math.round(v * 100) / 100.0));
            if (Math.abs(v - def) < 1e-9) Vars.delete("admin." + key); else Vars.set("admin." + key, v);
        }
        String show(double v) {
            return switch (unit) {
                case "%" -> Txt.n(v) + "%";
                case "s" -> v <= 0 ? "none" : Txt.n(v) + "s";
                case "hearts" -> v <= 0 ? "no cap" : Txt.n(v) + " ❤";
                default -> Txt.n(v);
            };
        }
    }

    /** an on / off switch */
    record Flag(String key, Material icon, String name, String desc, boolean def) {
        Flag(String key, Material icon, String name, boolean def) { this(key, icon, name, null, def); }
        boolean get() { Object o = Vars.get("admin." + key); return o instanceof Boolean b ? b : def; }
        void set(boolean v) { if (v == def) Vars.delete("admin." + key); else Vars.set("admin." + key, v); }
    }

    static final Num MACE = new Num("dmg.mace", Material.MACE, "Mace damage", "How hard a mace hits (its smash included).", 100, 10, 50, 0, 500, "%");
    static final Num MACE_CAP = new Num("dmg.macecap", Material.IRON_BARS, "Mace hit cap", "The most one mace hit can deal, before armour.", 0, 1, 5, 0, 100, "hearts");
    static final Num CRYSTAL = new Num("dmg.crystal", Material.END_CRYSTAL, "End Crystal damage", "Explosions from end crystals.", 100, 10, 50, 0, 500, "%");
    static final Num CART = new Num("dmg.cart", Material.TNT_MINECART, "TNT Minecart damage", "Explosions from minecarts with TNT.", 100, 10, 50, 0, 500, "%");
    static final Num ANCHOR = new Num("dmg.anchor", Material.RESPAWN_ANCHOR, "Respawn Anchor damage", "Anchors blowing up outside the Nether.", 100, 10, 50, 0, 500, "%");
    static final Num BED = new Num("dmg.bed", Material.RED_BED, "Bed damage", "Beds blowing up in the Nether and End.", 100, 10, 50, 0, 500, "%");
    static final Num TNT = new Num("dmg.tnt", Material.TNT, "TNT damage", "Plain primed TNT.", 100, 10, 50, 0, 500, "%");
    static final Num SMASH = new Num("dmg.smash", Material.HEAVY_CORE, "Mace smash bonus", "The extra damage for falling onto someone (+4 per block for 3 blocks, +2 to 8, then +1).", 100, 10, 25, 0, 300, "%");
    static final Num[] DAMAGE = {MACE, SMASH, MACE_CAP, CRYSTAL, CART, ANCHOR, BED, TNT};

    static final Num DENSITY = new Num("ench.density", Material.ANVIL, "Density strength", "How much of Density's extra smash damage counts (+0.5 per block fallen per level).", 100, 10, 25, 0, 200, "%");
    static final Num BREACH = new Num("ench.breach", Material.NETHERITE_CHESTPLATE, "Breach strength", "How much of Breach's armour cut counts (15% per level).", 100, 10, 25, 0, 200, "%");
    static final Num WINDBURST = new Num("ench.windburst", Material.BREEZE_ROD, "Wind Burst strength", "How high Wind Burst throws you after a smash.", 100, 10, 25, 0, 200, "%");
    static final Num[] ENCHANTS = {DENSITY, BREACH, WINDBURST};

    static final Num PEARL = new Num("cd.pearl", Material.ENDER_PEARL, "Ender Pearl cooldown", "After throwing one. Vanilla: 1s.", 1, 0.5, 5, 0, 300, "s");
    static final Num WIND = new Num("cd.wind", Material.WIND_CHARGE, "Wind Charge cooldown", "After throwing one. Vanilla: 0.5s.", 0.5, 0.5, 5, 0, 300, "s");
    static final Num GAPPLE = new Num("cd.gapple", Material.GOLDEN_APPLE, "Golden Apple cooldown", "After eating one. Vanilla: none.", 0, 1, 10, 0, 600, "s");
    static final Num EGAPPLE = new Num("cd.egapple", Material.ENCHANTED_GOLDEN_APPLE, "Enchanted Apple cooldown", "After eating one. Vanilla: none.", 0, 5, 30, 0, 3600, "s");
    static final Num CHORUS = new Num("cd.chorus", Material.CHORUS_FRUIT, "Chorus Fruit cooldown", "After eating one. Vanilla: 1s.", 1, 0.5, 5, 0, 300, "s");
    static final Num[] COOLDOWNS = {PEARL, WIND, GAPPLE, EGAPPLE, CHORUS};

    static final Flag C_MACE = new Flag("craft.mace", Material.MACE, "Craft Maces", true);
    static final Flag C_CRYSTAL = new Flag("craft.crystal", Material.END_CRYSTAL, "Craft End Crystals", true);
    static final Flag C_CART = new Flag("craft.cart", Material.TNT_MINECART, "Craft TNT Minecarts", true);
    static final Flag C_ANCHOR = new Flag("craft.anchor", Material.RESPAWN_ANCHOR, "Craft Respawn Anchors", true);
    static final Flag C_TNT = new Flag("craft.tnt", Material.TNT, "Craft TNT", true);
    static final Flag C_WIND = new Flag("craft.wind", Material.WIND_CHARGE, "Craft Wind Charges", true);
    static final Flag[] CRAFTING = {C_MACE, C_CRYSTAL, C_CART, C_ANCHOR, C_TNT, C_WIND};

    static final Flag FOG = new Flag("lock.fog", Material.GRAY_STAINED_GLASS, "Force fog", "Fog can't be thinned or turned off by client mods.", true);
    static final Flag BRIGHT = new Flag("lock.bright", Material.GLOWSTONE, "No fullbright", "Brightness is capped at vanilla's highest; no gamma hacks.", true);
    static final Flag[] CLIENT = {FOG, BRIGHT};

    // ------------------------------------------------------------------ the look

    static ItemStack pane(Material m) { return Items.named(m, " "); }

    static ItemStack icon(Material m, String name, List<String> lore, boolean glint) {
        ItemStack i = Items.named(m, name, lore.toArray(new String[0]));
        ItemMeta meta = i.getItemMeta();
        if (meta != null) {
            meta.addItemFlags(ItemFlag.values());
            if (glint) meta.setEnchantmentGlintOverride(true);
            i.setItemMeta(meta);
        }
        return i;
    }

    /** a little meter of how far along its range a value is */
    static String bar(double v, double min, double max, String on, String off) {
        int n = 14;
        int k = (int) Math.round((v - min) / Math.max(1e-9, max - min) * n);
        StringBuilder b = new StringBuilder(on);
        for (int i = 0; i < n; i++) { if (i == k) b.append(off); b.append("▮"); }
        return b.toString();
    }

    static ItemStack numIcon(Num s) {
        double v = s.get();
        boolean changed = Math.abs(v - s.def) > 1e-9;
        List<String> lore = new ArrayList<>();
        lore.add("&8" + s.desc);
        lore.add("");
        lore.add("&7Now: " + (changed ? "&e&l" : "&f&l") + s.show(v) + (changed ? " &8(default " + s.show(s.def) + ")" : " &8(default)"));
        lore.add(bar(Math.min(v, s.max), s.min, s.unit.equals("%") ? 300 : s.max, changed ? "&e" : "&f", "&8"));
        lore.add("");
        lore.add("&a◀ Left &7+" + Txt.n(s.step) + "   &c▶ Right &7−" + Txt.n(s.step));
        lore.add("&a⇧ Shift-left &7+" + Txt.n(s.big) + "   &c⇧ Shift-right &7−" + Txt.n(s.big));
        lore.add("&6✖ Q &7back to default");
        return icon(s.icon, (changed ? "&e" : "&f") + "&l" + s.name, lore, changed);
    }

    static ItemStack flagIcon(Flag f, String onText, String offText) {
        boolean on = f.get();
        List<String> lore = new ArrayList<>();
        if (f.desc != null) lore.add("&8" + f.desc);
        lore.add("");
        lore.add(on ? "&a&l● " + onText : "&c&l○ " + offText);
        lore.add("");
        lore.add("&eClick &7to switch");
        return icon(on ? f.icon : Material.BARRIER, (on ? "&a&l" : "&c&l") + f.name, lore, on);
    }

    static ItemStack header(Material glass, String color, String title, String sub) {
        return icon(glass, color + "&l" + title, List.of("&8" + sub), false);
    }

    // ------------------------------------------------------------------ the menus

    public static void command() {
        Cmd.register("admin", List.of("authadmin", "panel"), true, (s, a) -> {
            if (!(s instanceof Player p)) { Txt.send(s, "&cPlayers only."); return; }
            openHub(p);
        }, null);
    }

    public static void openHub(Player p) {
        Inventory inv = Gui.create(HUB, 3, "<##A1FFFF>Authority Control Panel");
        Gui.fill(inv, 0, 26, pane(Material.BLACK_STAINED_GLASS_PANE));
        Gui.fill(inv, 0, 8, pane(Material.CYAN_STAINED_GLASS_PANE));
        Gui.fill(inv, 18, 26, pane(Material.CYAN_STAINED_GLASS_PANE));
        inv.setItem(4, icon(Material.NETHER_STAR, "<##A1FFFF>&lᴄᴏɴᴛʀᴏʟ ᴘᴀɴᴇʟ", List.of("&8Everything you can change, in one place.",
                "&8Changes save and apply straight away."), true));
        inv.setItem(11, icon(Material.NETHERITE_SWORD, "<##FF6A5A>&lɢᴀᴍᴇᴘʟᴀʏ", List.of("&7Weapon and explosion damage,", "&7item cooldowns, crafting,",
                "&7fog and fullbright locks.", "", "&eClick to open"), true));
        inv.setItem(13, icon(Material.BEACON, "<##A1FFFF>&lsʜʀɪɴᴇ", List.of("&7Where it is, its cooldowns,",
                "&7the scoring system, the mood", "&7and the tier editor.", "", "&eClick to open"), false));
        inv.setItem(15, icon(Material.CRAFTING_TABLE, "<##2BBBE0>&lʀᴇᴄɪᴘᴇs", List.of("&7Edit the server's own recipes.", "", "&eClick to open"), false));
        p.openInventory(inv);
        Fx.soundTo("block.ender_chest.open", 0.6, 1.4, p);
    }

    static void openGameplay(Player p) {
        Inventory inv = Gui.create(GAMEPLAY, 6, "<##FF6A5A>Gameplay");
        Gui.fill(inv, 0, 53, pane(Material.BLACK_STAINED_GLASS_PANE));
        Gui.fill(inv, 0, 8, pane(Material.GRAY_STAINED_GLASS_PANE));
        Gui.fill(inv, 45, 53, pane(Material.GRAY_STAINED_GLASS_PANE));
        inv.setItem(4, icon(Material.NETHERITE_SWORD, "<##FF6A5A>&lɢᴀᴍᴇᴘʟᴀʏ", List.of("&8Hover a setting to see what it does",
                "&8and how to change it."), true));
        inv.setItem(9, header(Material.RED_STAINED_GLASS_PANE, "<##FF5A5A>", "ᴅᴀᴍᴀɢᴇ ▸", "Weapons and explosions"));
        for (int i = 0; i < DAMAGE.length; i++) inv.setItem(10 + i, numIcon(DAMAGE[i]));
        inv.setItem(18, header(Material.LIGHT_BLUE_STAINED_GLASS_PANE, "<##7FD4FF>", "ᴄᴏᴏʟᴅᴏᴡɴs ▸", "How long before you can use it again"));
        for (int i = 0; i < COOLDOWNS.length; i++) inv.setItem(19 + i, numIcon(COOLDOWNS[i]));
        inv.setItem(27, header(Material.ORANGE_STAINED_GLASS_PANE, "<##FFB04A>", "ᴄʀᴀғᴛɪɴɢ ▸", "Which of these can be crafted"));
        for (int i = 0; i < CRAFTING.length; i++) inv.setItem(28 + i, flagIcon(CRAFTING[i], "Can be crafted", "Can't be crafted"));
        inv.setItem(36, header(Material.MAGENTA_STAINED_GLASS_PANE, "<##FF7BD8>", "ᴍᴀᴄᴇ ᴇɴᴄʜᴀɴᴛs ▸", "Each mace enchant on its own"));
        for (int i = 0; i < ENCHANTS.length; i++) inv.setItem(37 + i, numIcon(ENCHANTS[i]));
        inv.setItem(41, header(Material.PURPLE_STAINED_GLASS_PANE, "<##C07BFF>", "ᴄʟɪᴇɴᴛ ▸", "What the Authority mod enforces"));
        inv.setItem(42, flagIcon(FOG, "Fog is forced", "Players can change their fog"));
        inv.setItem(43, flagIcon(BRIGHT, "Fullbright is blocked", "Players can use fullbright"));
        inv.setItem(45, icon(Material.ARROW, "&e◀ Back", List.of("&8To the control panel"), false));
        inv.setItem(49, icon(Material.TNT, "&c&lReset this page", List.of("&7Puts every setting here", "&7back to its default.", "", "&cShift-click to confirm"), false));
        inv.setItem(53, icon(Material.OAK_DOOR, "&7Close", List.of(), false));
        p.openInventory(inv);
    }

    // ------------------------------------------------------------------ clicks

    @EventHandler
    public void drag(InventoryDragEvent e) {
        String id = Gui.id(e.getView().getTopInventory());
        if (HUB.equals(id) || GAMEPLAY.equals(id)) e.setCancelled(true);
    }

    @EventHandler
    public void click(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        String id = Gui.id(top);
        if (!HUB.equals(id) && !GAMEPLAY.equals(id)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || !p.isOp()) return;
        int slot = e.getRawSlot();
        if (slot < 0 || slot >= top.getSize()) return;
        if (HUB.equals(id)) {
            switch (slot) {
                case 11 -> { click(p); openGameplay(p); }
                case 13 -> { click(p); dev.authoritysmp.auth.ShrineAdmin.open(p); }
                case 15 -> { click(p); Recipes.openMain(p); }
                default -> {}
            }
            return;
        }
        ClickType c = e.getClick();
        if (slot == 45) { click(p); openHub(p); return; }
        if (slot == 53) { p.closeInventory(); return; }
        if (slot == 49) {
            if (!c.isShiftClick()) { Txt.send(p, "&7Shift-click to reset the gameplay settings."); return; }
            for (Num n : DAMAGE) n.set(n.def);
            for (Num n : COOLDOWNS) n.set(n.def);
            for (Num n : ENCHANTS) n.set(n.def);
            for (Flag f : CRAFTING) f.set(f.def);
            for (Flag f : CLIENT) f.set(f.def);
            sendLocks();
            Txt.send(p, "<##FF6A5A>Gameplay settings reset to their defaults.");
            Fx.soundTo("entity.generic.explode", 0.4, 1.6, p);
            openGameplay(p);
            return;
        }
        Num num = slot >= 10 && slot < 10 + DAMAGE.length ? DAMAGE[slot - 10] : slot >= 19 && slot < 19 + COOLDOWNS.length ? COOLDOWNS[slot - 19]
                : slot >= 37 && slot < 37 + ENCHANTS.length ? ENCHANTS[slot - 37] : null;
        if (num != null) {
            double v = num.get();
            switch (c) {
                case LEFT -> v += num.step;
                case RIGHT -> v -= num.step;
                case SHIFT_LEFT -> v += num.big;
                case SHIFT_RIGHT -> v -= num.big;
                case DROP, CONTROL_DROP -> v = num.def;
                default -> { return; }
            }
            num.set(v);
            Fx.soundTo("block.note_block.hat", 0.7, c == ClickType.DROP || c == ClickType.CONTROL_DROP ? 0.6 : c.isLeftClick() ? 1.6 : 1.0, p);
            top.setItem(slot, numIcon(num));
            return;
        }
        Flag flag = slot >= 28 && slot < 28 + CRAFTING.length ? CRAFTING[slot - 28] : slot == 42 ? FOG : slot == 43 ? BRIGHT : null;
        if (flag != null) {
            flag.set(!flag.get());
            Fx.soundTo(flag.get() ? "block.lever.click" : "block.wooden_button.click_off", 0.8, flag.get() ? 1.4 : 0.8, p);
            if (flag == FOG || flag == BRIGHT) {
                sendLocks();
                top.setItem(slot, flagIcon(flag, flag == FOG ? "Fog is forced" : "Fullbright is blocked", flag == FOG ? "Players can change their fog" : "Players can use fullbright"));
                Txt.send(p, "<##C07BFF>" + flag.name + "&7: " + (flag.get() ? "&aon" : "&coff") + "&7 (sent to everyone's mod)");
            } else {
                top.setItem(slot, flagIcon(flag, "Can be crafted", "Can't be crafted"));
                try { Bukkit.updateRecipes(); } catch (Throwable ignored) {}
            }
        }
    }

    static void click(Player p) { Fx.soundTo("ui.button.click", 0.6, 1.2, p); }

    // ------------------------------------------------------------------ the client locks (74)

    static void sendLocks() { for (Player p : Bukkit.getOnlinePlayers()) ModNet.locks(p, FOG.get(), BRIGHT.get()); }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        for (long t : new long[]{40, 200}) Sched.later(t, () -> { if (p.isOnline()) ModNet.locks(p, FOG.get(), BRIGHT.get()); });
    }

    // ------------------------------------------------------------------ damage

    static double pct(Num n) { return n.get() / 100.0; }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void damage(EntityDamageByEntityEvent e) {
        Entity d = e.getDamager();
        if (d instanceof EnderCrystal) { scale(e, pct(CRYSTAL)); return; }
        if (d instanceof org.bukkit.entity.minecart.ExplosiveMinecart) { scale(e, pct(CART)); return; }
        if (d instanceof TNTPrimed) { scale(e, pct(TNT)); return; }
        if (d instanceof Player p && e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                && p.getInventory().getItemInMainHand().getType() == Material.MACE) {
            ItemStack mace = p.getInventory().getItemInMainHand();
            boolean smash = p.getFallDistance() > 1.5 && !p.isGliding();
            // Density: its part of the hit is 0.5 per block fallen per level
            int density = mace.getEnchantmentLevel(org.bukkit.enchantments.Enchantment.DENSITY);
            double dk = pct(DENSITY);
            if (smash && density > 0 && Math.abs(dk - 1) > 1e-9)
                e.setDamage(Math.max(0, e.getDamage() - (1 - dk) * 0.5 * density * p.getFallDistance()));
            // the smash bonus on its own: vanilla's +4 a block for the first 3, +2 a block to 8, +1 a block after
            double sk = pct(SMASH);
            if (smash && Math.abs(sk - 1) > 1e-9) {
                double f = p.getFallDistance();
                double bonus = Math.min(f, 3) * 4 + Math.max(0, Math.min(f, 8) - 3) * 2 + Math.max(0, f - 8);
                e.setDamage(Math.max(0, e.getDamage() + (sk - 1) * bonus));
            }
            scale(e, pct(MACE));
            double cap = MACE_CAP.get();
            if (cap > 0 && e.getDamage() > cap * 2) e.setDamage(cap * 2);
            // Breach: armour works (1 - 0.15 x level) as well against it; scale that cut (last: setting the damage
            // above recalculates the armour part)
            int breach = mace.getEnchantmentLevel(org.bukkit.enchantments.Enchantment.BREACH);
            double bk = pct(BREACH);
            if (breach > 0 && Math.abs(bk - 1) > 1e-9) breach(e, breach, bk);
            // Wind Burst: the throw happens right after the hit; scale it on the next tick
            int wind = mace.getEnchantmentLevel(org.bukkit.enchantments.Enchantment.WIND_BURST);
            double wk = pct(WINDBURST);
            if (smash && wind > 0 && Math.abs(wk - 1) > 1e-9) Sched.later(1, () -> {
                if (!p.isOnline()) return;
                org.bukkit.util.Vector v = p.getVelocity();
                if (v.getY() > 0) p.setVelocity(v.setY(v.getY() * wk));
            });
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void blockDamage(EntityDamageByBlockEvent e) {
        if (e.getCause() != EntityDamageEvent.DamageCause.BLOCK_EXPLOSION) return;
        Material m = null;
        try { if (e.getDamagerBlockState() != null) m = e.getDamagerBlockState().getType(); } catch (Throwable ignored) {}
        if (m == null && e.getDamager() != null) m = e.getDamager().getType();
        if (m == null) return;
        if (m == Material.RESPAWN_ANCHOR) scale(e, pct(ANCHOR));
        else if (Tag.BEDS.isTagged(m)) scale(e, pct(BED));
    }

    @SuppressWarnings({"deprecation", "removal"})
    static void breach(EntityDamageEvent e, int level, double k) {
        try {
            var armor = EntityDamageEvent.DamageModifier.ARMOR;
            if (!e.isApplicable(armor)) return;
            double full = Math.max(0, 1 - 0.15 * level), want = Math.max(0, 1 - 0.15 * level * k);
            if (full <= 1e-6) return;
            e.setDamage(armor, e.getDamage(armor) * want / full);
        } catch (Throwable ignored) {}
    }

    static void scale(EntityDamageEvent e, double k) {
        if (Math.abs(k - 1) < 1e-9) return;
        if (k <= 0) { e.setCancelled(true); return; }
        e.setDamage(e.getDamage() * k);
    }

    // ------------------------------------------------------------------ cooldowns

    static void cooldown(Player p, Material m, Num n) {
        double s = n.get();
        if (Math.abs(s - n.def) < 1e-9) return;   // left as vanilla
        Sched.later(1, () -> { if (p.isOnline()) p.setCooldown(m, (int) Math.round(s * 20)); });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void thrown(ProjectileLaunchEvent e) {
        if (!(e.getEntity().getShooter() instanceof Player p)) return;
        if (e.getEntity() instanceof EnderPearl) cooldown(p, Material.ENDER_PEARL, PEARL);
        else if (e.getEntity() instanceof WindCharge) cooldown(p, Material.WIND_CHARGE, WIND);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void ate(PlayerItemConsumeEvent e) {
        Material m = e.getItem().getType();
        if (m == Material.GOLDEN_APPLE) cooldown(e.getPlayer(), m, GAPPLE);
        else if (m == Material.ENCHANTED_GOLDEN_APPLE) cooldown(e.getPlayer(), m, EGAPPLE);
        else if (m == Material.CHORUS_FRUIT) cooldown(e.getPlayer(), m, CHORUS);
    }

    // ------------------------------------------------------------------ crafting

    static boolean blocked(ItemStack result) {
        if (result == null) return false;
        Material m = result.getType();
        for (Flag f : CRAFTING) if (f.icon == m && !f.get()) return true;
        return false;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void prepare(PrepareItemCraftEvent e) {
        if (e.getRecipe() != null && blocked(e.getRecipe().getResult())) e.getInventory().setResult(null);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void craft(CraftItemEvent e) {
        if (blocked(e.getRecipe().getResult())) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player p) Txt.send(p, "&cThat can't be crafted on this server right now.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void crafter(org.bukkit.event.block.CrafterCraftEvent e) {
        if (blocked(e.getResult())) e.setCancelled(true);
    }
}
