package dev.authoritysmp.auth;

import dev.authoritysmp.core.*;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The shrine page of /admin: everything /shrine does, from one menu. Where it is (set it to the block you look at,
 * or delete it), its cooldown (ready it now; how long after a success / a failure), the scoring system (tiers or the
 * old item values), the mood, and the tier editor.
 */
public final class ShrineAdmin implements Listener {
    static final String ID = "admin.shrine";

    // cooldowns are counted in shrine ticks of 3 seconds: 20 to a minute
    static final double PER_MIN = 20;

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

    static ItemStack pane(Material m) { return Items.named(m, " "); }

    static String mins(double ticks) {
        double m = ticks / PER_MIN;
        if (m < 1) return Txt.n(Math.round(m * 60)) + "s";
        return Txt.n(Math.round(m * 10) / 10.0) + " min";
    }

    public static void open(Player p) {
        Inventory inv = Gui.create(ID, 6, "<##A1FFFF>Shrine");
        Gui.fill(inv, 0, 53, pane(Material.BLACK_STAINED_GLASS_PANE));
        Gui.fill(inv, 0, 8, pane(Material.PURPLE_STAINED_GLASS_PANE));
        Gui.fill(inv, 45, 53, pane(Material.PURPLE_STAINED_GLASS_PANE));
        Location l = Shrine.location();
        double cd = Vars.num("shrine.cooldown", 0);
        Double mood = Vars.num("shrine.random");

        // the overview
        List<String> info = new ArrayList<>();
        info.add(l == null || l.getWorld() == null ? "&7Location: &cnot set"
                : "&7Location: &f" + l.getBlockX() + " " + l.getBlockY() + " " + l.getBlockZ() + " &8(" + l.getWorld().getName() + ")");
        info.add(cd > 0 ? "&7Status: &crecharging &7(" + mins(cd) + " left)" : "&7Status: &aready");
        info.add("&7System: &e" + (Shrine.oldMode() ? "old item values" : "tiers"));
        info.add("&7Mood: " + (mood == null ? "&8none yet" : (mood >= 0 ? "&a+" : "&c") + Shrine.fmt(mood)) + " &8(" + Shrine.fmt(Shrine.RAND_MIN) + " to +" + Shrine.fmt(Shrine.RAND_MAX) + ")");
        info.add("&7Worth needed per skill point: &e" + Shrine.fmt(Shrine.THRESHOLD));
        inv.setItem(4, icon(Material.BEACON, "<##A1FFFF>&lsʜʀɪɴᴇ", info, true));

        // where it is
        inv.setItem(10, icon(Material.LODESTONE, "<##A1FFFF>&lSet the shrine", List.of("&8Moves the shrine to the block", "&8you're looking at (up to 100 blocks).",
                "&8It starts ready to use.", "", "&eClick, then look at a block", "&8Same as /shrine set"), false));
        inv.setItem(11, icon(l == null ? Material.GRAY_DYE : Material.BARRIER, "&c&lDelete the shrine",
                l == null ? List.of("&8There's no shrine set.") : List.of("&8Removes the shrine's location.", "&8The block itself stays.", "", "&cShift-click to confirm", "&8Same as /shrine delete"), false));

        // its cooldown
        inv.setItem(13, icon(cd > 0 ? Material.CLOCK : Material.LIME_DYE, (cd > 0 ? "&e" : "&a") + "&lReady it now",
                List.of(cd > 0 ? "&8Ends the cooldown right away." : "&8It's ready already.", "&8A new mood is rolled.", "", "&eClick", "&8Same as /shrine cooldown"), false));
        inv.setItem(15, cdIcon(true));
        inv.setItem(16, cdIcon(false));

        // how it scores
        boolean old = Shrine.oldMode();
        inv.setItem(28, icon(old ? Material.WRITABLE_BOOK : Material.KNOWLEDGE_BOOK, "<##FFE27A>&lScoring: " + (old ? "&eOld item values" : "&eTiers"), List.of(
                old ? "&a● &fOld item values" : "&8○ Old item values",
                "&8   Every item has its own worth, some count",
                "&8   more for your authority, some take worth away.",
                old ? "&8○ Tiers" : "&a● &fTiers",
                "&8   Items get a tier in the tier editor;",
                "&8   every item of a tier is worth the same.",
                "", "&eClick to switch", "&8Same as /shrine mode old|tiers"), true));
        inv.setItem(30, icon(Material.AMETHYST_CLUSTER, "<##B76BFF>&lTier editor", List.of("&8Which items are in which tier,",
                "&8and what each tier is worth.", old ? "&8(Used when scoring is on tiers.)" : "", "", "&eClick to open", "&8Same as /shrine tiers"), false));
        inv.setItem(32, icon(Material.ENDER_EYE, "<##A1FFFF>&lRoll a new mood", List.of("&8The mood shifts every offering's result,",
                "&8for better or worse. It's re-rolled each time", "&8the shrine becomes ready.", "", "&eClick to roll it now",
                "&eShift-click &7to set it to 0 (no effect)"), false));
        inv.setItem(34, icon(Material.COMPASS, "&f&lTeleport to it", l == null ? List.of("&8There's no shrine set.")
                : List.of("&8Takes you to the shrine.", "", "&eClick"), false));

        inv.setItem(45, icon(Material.ARROW, "&e◀ Back", List.of("&8To the control panel"), false));
        inv.setItem(49, icon(Material.TNT, "&c&lReset the cooldown times", List.of("&7Puts the success and failure", "&7cooldowns back to their defaults.", "", "&cShift-click to confirm"), false));
        inv.setItem(53, icon(Material.OAK_DOOR, "&7Close", List.of(), false));
        p.openInventory(inv);
    }

    static ItemStack cdIcon(boolean success) {
        double v = success ? Shrine.cdSuccess() : Shrine.cdFail(), def = success ? Shrine.SUCCESS : Shrine.FAIL;
        boolean changed = Math.abs(v - def) > 1e-9;
        List<String> lore = new ArrayList<>();
        lore.add(success ? "&8How long the shrine rests after" : "&8How long the shrine rests after");
        lore.add(success ? "&8an offering it accepts." : "&8an offering it rejects.");
        lore.add("");
        lore.add("&7Now: " + (changed ? "&e&l" : "&f&l") + mins(v) + (changed ? " &8(default " + mins(def) + ")" : " &8(default)"));
        lore.add("");
        lore.add("&a◀ Left &7+1 min   &c▶ Right &7−1 min");
        lore.add("&a⇧ Shift-left &7+10 min   &c⇧ Shift-right &7−10 min");
        lore.add("&6✖ Q &7back to default");
        lore.add("&8Same as /shrine " + (success ? "success" : "fail") + " [minutes]");
        return icon(success ? Material.EMERALD : Material.REDSTONE, (success ? "&a" : "&c") + "&lCooldown after a " + (success ? "success" : "failure"), lore, changed);
    }

    static void click(Player p) { Fx.soundTo("ui.button.click", 0.6, 1.2, p); }

    @EventHandler
    public void drag(InventoryDragEvent e) {
        if (ID.equals(Gui.id(e.getView().getTopInventory()))) e.setCancelled(true);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!ID.equals(Gui.id(top))) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || !p.isOp()) return;
        int slot = e.getRawSlot();
        if (slot < 0 || slot >= top.getSize()) return;
        ClickType c = e.getClick();
        switch (slot) {
            case 10 -> {
                p.closeInventory();
                Txt.send(p, "<##A1FFFF>Look at the block for the shrine... &7(setting it in 3 seconds)");
                Fx.soundTo("block.note_block.pling", 0.6, 1.4, p);
                UUID u = p.getUniqueId();
                Sched.later(60, () -> {
                    if (!p.isOnline() || !p.getUniqueId().equals(u)) return;
                    Block b = p.getTargetBlockExact(100);
                    if (b == null) { Txt.send(p, "&cYou weren't looking at a block."); return; }
                    Vars.set("shrine.location", b.getLocation());
                    Vars.set("shrine.cooldown", 1);
                    Txt.send(p, "<##A1FFFF>&eShrine<##A1FFFF> set to the &f" + b.getType().getKey().getKey().replace('_', ' ') + "<##A1FFFF> at &f"
                            + b.getX() + " " + b.getY() + " " + b.getZ());
                    Fx.soundTo("block.beacon.activate", 0.8, 1.2, p);
                });
            }
            case 11 -> {
                if (Shrine.location() == null) return;
                if (!c.isShiftClick()) { Txt.send(p, "&7Shift-click to delete the shrine."); return; }
                Vars.delete("shrine.location");
                Txt.send(p, "<##A1FFFF>Deleted the &eShrine");
                Fx.soundTo("block.beacon.deactivate", 0.8, 1, p);
                open(p);
            }
            case 13 -> {
                Vars.set("shrine.cooldown", 1);
                Txt.send(p, "<##A1FFFF>The &eShrine<##A1FFFF> is ready again.");
                click(p);
                open(p);
            }
            case 15, 16 -> {
                boolean success = slot == 15;
                String key = success ? "shrine.cd.success" : "shrine.cd.fail";
                double def = success ? Shrine.SUCCESS : Shrine.FAIL;
                double v = success ? Shrine.cdSuccess() : Shrine.cdFail();
                switch (c) {
                    case LEFT -> v += PER_MIN;
                    case RIGHT -> v -= PER_MIN;
                    case SHIFT_LEFT -> v += 10 * PER_MIN;
                    case SHIFT_RIGHT -> v -= 10 * PER_MIN;
                    case DROP, CONTROL_DROP -> v = def;
                    default -> { return; }
                }
                // at least one shrine tick (3 seconds)
                v = Math.max(1, Math.min(24 * 60 * PER_MIN, Math.round(v)));
                if (Math.abs(v - def) < 1e-9) Vars.delete(key); else Vars.set(key, (long) v);
                Fx.soundTo("block.note_block.hat", 0.7, c.isLeftClick() ? 1.6 : 1.0, p);
                top.setItem(slot, cdIcon(success));
            }
            case 28 -> {
                if (Shrine.oldMode()) Vars.delete("shrine.mode"); else Vars.set("shrine.mode", "old");
                Txt.send(p, "<##A1FFFF>The shrine now uses " + (Shrine.oldMode() ? "&ethe old item values" : "&ethe tiers") + "<##A1FFFF>.");
                Fx.soundTo("block.lever.click", 0.8, 1.2, p);
                Shrine.refreshOpen();
                open(p);
            }
            case 30 -> { click(p); Shrine.openTierMenu(p); }
            case 32 -> {
                double m = c.isShiftClick() ? 0 : U.rnd(Shrine.RAND_MIN, Shrine.RAND_MAX);
                Vars.set("shrine.random", m);
                Txt.send(p, "<##A1FFFF>Shrine mood: " + (m >= 0 ? "&a+" : "&c") + Shrine.fmt(m));
                Fx.soundTo("block.amethyst_block.chime", 1, 1, p);
                open(p);
            }
            case 34 -> {
                Location l = Shrine.center();
                if (l == null) return;
                p.closeInventory();
                p.teleportAsync(l.clone().add(0, 1, 0));
            }
            case 45 -> { click(p); dev.authoritysmp.Admin.openHub(p); }
            case 49 -> {
                if (!c.isShiftClick()) { Txt.send(p, "&7Shift-click to reset the cooldown times."); return; }
                Vars.delete("shrine.cd.success");
                Vars.delete("shrine.cd.fail");
                Txt.send(p, "<##A1FFFF>Shrine cooldown times reset to their defaults.");
                Fx.soundTo("entity.generic.explode", 0.4, 1.6, p);
                open(p);
            }
            case 53 -> p.closeInventory();
            default -> {}
        }
    }
}
