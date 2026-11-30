package dev.authoritysmp.auth;

import dev.authoritysmp.Core;
import dev.authoritysmp.core.*;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;


/** Menus of heat.sk (generated from the script by sk2java.py, then checked by hand). */
public final class HeatMenu implements Listener {

    /** menuHeat (line 15) */
    public static void menu(Player p, int i) {
        Inventory gui = Gui.create("<##FFB42B>Heat", 6, "<##FFB42B>Heat");
        Gui.fill(gui, 45, 53, Items.named(Material.BLACK_STAINED_GLASS_PANE, "&8vvv Previous Page vvv"));
        Gui.fill(gui, 0, 8, Items.named(Material.BLACK_STAINED_GLASS_PANE, "&8^^^ Next Page ^^^"));
        if (i == 1) {
            Gui.set(gui, 45, Items.named(Material.SUNFLOWER, "&e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀ Skill Points"));
            Gui.set(gui, 4, Items.named(Material.ARROW, "&eNext Page"));
            Gui.set(gui, 9, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 11, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 15, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 17, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 18, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 19, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 20, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 21, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 22, Items.named(Material.BOOK, "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E3B661>ᴛᴇᴍᴘᴇʀᴀᴛᴇ ᴀᴅᴀᴘᴛᴀᴛɪᴏɴ", "&8&oAllows the user to adapt to the temperature.", "", "&7- &fDesert", "&7 Gain small sparks of saturation.", "&7- &fIce Spikes", "&7 Gain permanent speed.", "&7- &fBadlands", "&7 Gain strength when attacking.", "&7- &fNether", "&7 Gain permanent haste.", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 20", ""));
            Gui.set(gui, 23, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 24, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 25, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 26, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 31, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 40, Items.named(Material.ENCHANTED_BOOK, "<##FFB42B>💹&f ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##FFB42B>&lʜᴇᴀᴛ", "&8&oAllows the user to control the temperature", "&8&ocreating effects either hot or cold.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E5B176>Heat Adaptation: &7Take", "&7 &f60%&7 less damage from fire sources.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E5B176>Autosmelter: &7You autosmelt", "&7 mined ores when not using fortune.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› &6Fireball: &7Right clicking a &fFire Charge", "&7 while facing the air shoots it.", "&8Cooldown: &a⌛ 1.5s", "&8Cost: <##2BBBE0>🧪 20", ""));
            Gui.set(gui, 41, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 42, Items.named(Material.BOOK, "&e&l‹&f↑&e&l› &6ғɪʀᴇ ɪᴍᴍᴜɴɪᴛʏ", "&8&oGrants complete immunity to fire.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E5B176>Heat Adaptation &eT2", "&7 You now have permanent fire resistance.", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 40", ""));
            if (D.skill(p, "heat.skill.fireimmunity")) {
                Gui.set(gui, 42, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&f↑&e&l› &6ғɪʀᴇ ɪᴍᴍᴜɴɪᴛʏ", "&8&oGrants complete immunity to fire.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E5B176>Heat Adaptation &eT2", "&7 You now have permanent fire resistance.", ""));
                Gui.set(gui, 41, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
            }
            if (D.skill(p, "heat.skill.temperate")) {
                Gui.set(gui, 31, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 22, Items.named(Material.ENCHANTED_BOOK, "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E3B661>ᴛᴇᴍᴘᴇʀᴀᴛᴇ ᴀᴅᴀᴘᴛᴀᴛɪᴏɴ", "&8&oAllows the user to adapt to the temperature.", "", "&7- &fDesert", "&7 Gain small sparks of saturation.", "&7- &fIce Spikes", "&7 Gain permanent speed.", "&7- &fBadlands", "&7 Gain strength when attacking.", "&7- &fNether", "&7 Gain permanent haste.", ""));
                Gui.set(gui, 20, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##FF7200>ᴘᴀᴛʜ ᴏғ ғʟᴀᴍᴇ", "&8&oAllows the user to add positive thermal", "&8&oenergy to nearby surroundings.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &6Touch of Flames: &f40%", "&7 chance to light opponent on fire.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &6Heat Strengthening: &7Deal more damage", "&7 while on fire.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› &6Spontaneous Combustion:", "&7 &fLMB&7 causes a small combustion where you are facing.", "&7 The explosion launches nearby entities back, &a⌛ 4s", "&7 Using &fRMB&7 on a enemy creates a delayed bomb, &a⌛ 9s", "&7Tool: &fEmpty Hand", "&8Cost: <##2BBBE0>🧪 15", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 50", "", "&cWarning: 2 Paths cannot be unlocked at once!", ""));
                Gui.set(gui, 24, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##A0D2E2>ᴘᴀᴛʜ ᴏғ ғʀᴏsᴛ", "&8&oAllows the user to add negative thermal", "&8&oenergy into focused points.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &bTouch of Frost: &7All hits", "&7 slowly freeze opponents.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &bCold Encasing: &7Take less damage", "&7 while under the effects of frost.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› &bFrosted Touch:", "&7 Using &fRMB&7 on water or lava turns", "&7 it into a solid counterpart&7, <##2BBBE0>🧪 5", "&7 Using &fLMB&7 on a player that is cold", "&7 &ffreezes&7 them, <##2BBBE0>🧪 15", "&7Tool: &fEmpty Hand", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 50", "", "&cWarning: 2 Paths cannot be unlocked at once!", ""));
                if (D.skill(p, "heat.path.flame")) {
                    Gui.set(gui, 21, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 11, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 18, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##C67812>ғʟᴀᴍᴇ ᴘɪᴇʀᴄᴇʀ", "&8&oCompress fire in order to launch a devastating beam.", "", "&7- &fBase Technique &e2x", "&7 Launch a beam of fire that deals damage&7", "&7 and removes fire resistance for a few seconds.", "&8Cooldown: &a⌛ 2m", "&8Cost: <##2BBBE0>🧪 25", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
                    if (D.enabled(p, "heat.flamehit")) {
                        Gui.set(gui, 20, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&fζ&e&l› <##FF7200>ᴘᴀᴛʜ ᴏғ ғʟᴀᴍᴇ", "&8&oAllows the user to add positive thermal", "&8&oenergy to nearby surroundings.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &6Touch of Flames: &f40%", "&7 chance to light opponent on fire.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &6Heat Strengthening: &7Deal more damage", "&7 while on fire.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› &6Spontaneous Combustion:", "&7 &fLMB&7 causes a small combustion where you are facing.", "&7 The explosion launches nearby entities back, &a⌛ 4s", "&7 Using &fRMB&7 on a enemy creates a delayed bomb, &a⌛ 9s", "&7Tool: &fEmpty Hand", "&8Cost: <##2BBBE0>🧪 15", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                    } else {
                        Gui.set(gui, 20, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&fζ&e&l› <##FF7200>ᴘᴀᴛʜ ᴏғ ғʟᴀᴍᴇ", "&8&oAllows the user to add positive thermal", "&8&oenergy to nearby surroundings.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &6Touch of Flames: &f40%", "&7 chance to light opponent on fire.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &6Heat Strengthening: &7Deal more damage", "&7 while on fire.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› &6Spontaneous Combustion:", "&7 &fLMB&7 causes a small combustion where you are facing.", "&7 The explosion launches nearby entities back, &a⌛ 4s", "&7 Using &fRMB&7 on a enemy creates a delayed bomb, &a⌛ 9s", "&7Tool: &fEmpty Hand", "&8Cost: <##2BBBE0>🧪 15", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                    }
                    Gui.set(gui, 24, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##A0D2E2>ᴘᴀᴛʜ ᴏғ ғʀᴏsᴛ", "&8&oAllows the user to add negative thermal", "&8&oenergy into focused points.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &bTouch of Frost: &7All hits", "&7 slowly freeze opponents.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &bCold Encasing: &7Take less damage", "&7 while under the effects of frost.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› &bFrosted Touch:", "&7 Using &fRMB&7 on water or lava turns", "&7 it into a solid counterpart&7, <##2BBBE0>🧪 5", "&7 Using &fLMB&7 on a player that is cold", "&7 &ffreezes&7 them, <##2BBBE0>🧪 15", "&7Tool: &fEmpty Hand", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ sᴡᴀᴘ", "&8Cost: &e⌀ 50", "", "&cWarning: Swapping deletes your current path", "&c and its skills!", ""));
                    if (D.skill(p, "heat.skill.flamepiercer")) {
                        Gui.set(gui, 19, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                        Gui.set(gui, 9, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                        Gui.set(gui, 18, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##C67812>ғʟᴀᴍᴇ ᴘɪᴇʀᴄᴇʀ", "&8&oCompress fire in order to launch a devastating beam.", "", "&7- &fBase Technique &e2x", "&7 Launch a beam of fire that deals damage&7", "&7 and removes fire resistance for a few seconds.", "&8Cooldown: &a⌛ 2m", "&8Cost: <##2BBBE0>🧪 25", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                    }
                }
                if (D.skill(p, "heat.path.frost")) {
                    Gui.set(gui, 23, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 15, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 26, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##89C8DD>ғʀᴏsᴛ ᴘɪᴇʀᴄᴇʀ", "&8&oFreeze ambient water to form powerful icicles.", "", "&7- &fBase Technique", "&7 Launch &f3&7 consecutive icicles that deal damage&7", "&7 and freeze whoever stabbed.", "&8Cooldown: &a⌛ 1m 20s", "&8Cost: <##2BBBE0>🧪 40", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
                    if (D.enabled(p, "heat.frosthit")) {
                        Gui.set(gui, 24, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&fζ&e&l› <##A0D2E2>ᴘᴀᴛʜ ᴏғ ғʀᴏsᴛ", "&8&oAllows the user to add negative thermal", "&8&oenergy into focused points.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &bTouch of Frost: &7All hits", "&7 slowly freeze opponents.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &bCold Encasing: &7Take less damage", "&7 while under the effects of frost.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› &bFrosted Touch:", "&7 Using &fRMB&7 on water or lava turns", "&7 it into a solid counterpart&7, <##2BBBE0>🧪 4", "&7 Using &fLMB&7 on a player that is cold", "&7 &ffreezes&7 them, <##2BBBE0>🧪 15", "&7Tool: &fEmpty Hand", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                    } else {
                        Gui.set(gui, 24, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&fζ&e&l› <##A0D2E2>ᴘᴀᴛʜ ᴏғ ғʀᴏsᴛ", "&8&oAllows the user to add negative thermal", "&8&oenergy into focused points.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &bTouch of Frost: &7All hits", "&7 slowly freeze opponents.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &bCold Encasing: &7Take less damage", "&7 while under the effects of frost.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› &bFrosted Touch:", "&7 Using &fRMB&7 on water or lava turns", "&7 it into a solid counterpart&7, <##2BBBE0>🧪 4", "&7 Using &fLMB&7 on a player that is cold", "&7 &ffreezes&7 them, <##2BBBE0>🧪 15", "&7Tool: &fEmpty Hand", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                    }
                    Gui.set(gui, 20, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##FF7200>ᴘᴀᴛʜ ᴏғ ғʟᴀᴍᴇ", "&8&oAllows the user to add positive thermal", "&8&oenergy to nearby surroundings.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &6Touch of Flames: &f30%", "&7 chance to light opponent on fire.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &6Heat Strengthening: &7Deal more damage", "&7 while on fire.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› &6Spontaneous Combustion:", "&7 &fLMB&7 causes a small combustion where you are facing.", "&7 The explosion launches nearby entities back, &a⌛ 4s", "&7 Using &fRMB&7 on a enemy creates a delayed bomb, &a⌛ 9s", "&7Tool: &fEmpty Hand", "&8Cost: <##2BBBE0>🧪 15", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ sᴡᴀᴘ", "&8Cost: &e⌀ 50", "", "&cWarning: Swapping deletes your current path", "&c and its skills!", ""));
                    if (D.skill(p, "heat.skill.frostpiercer")) {
                        Gui.set(gui, 25, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                        Gui.set(gui, 17, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                        Gui.set(gui, 26, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##89C8DD>ғʀᴏsᴛ ᴘɪᴇʀᴄᴇʀ", "&8&oFreeze ambient water to form powerful icicles.", "", "&7- &fBase Technique", "&7 Launch &f3&7 consecutive icicles that deal damage&7,", "&7 freeze whoever stabbed, and move toward where you look.", "&8Cooldown: &a⌛ 1m 20s", "&8Cost: <##2BBBE0>🧪 40", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                    }
                }
            }
        }
        if (i == 2) {
            Gui.set(gui, 11, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 12, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 13, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 14, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 15, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 20, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 22, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 29, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 31, Items.named(Material.BOOK, "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5D00>ʜᴇsᴛɪᴀ's ᴅᴏᴍᴀɪɴ", "&8&oYou learn how to use the flames to", "&8&oheal your wounds.", "", "&7 Being near bright sources regenerates you,", "&7 and being near campfires restores your hunger.", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 20", ""));
            Gui.set(gui, 38, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 40, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            if (D.skill(p, "heat.skill.hestia")) {
                Gui.set(gui, 31, Items.named(Material.ENCHANTED_BOOK, "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5D00>ʜᴇsᴛɪᴀ's ᴅᴏᴍᴀɪɴ", "&8&oYou learn how to use the flames to", "&8&oheal your wounds.", "", "&7 Being near bright sources regenerates you,", "&7 and being near campfires restores your hunger.", ""));
                Gui.set(gui, 40, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 13, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##FD9828>ʙʟᴀᴢɪɴɢ ᴊᴇᴛs", "&8&oAllows the user to propel themselves forward", "&8&oburning away at all nearby.", "", "&7- &fBase Technique", "&7 Launch yourself forwards in a trail of flame for &f7s&7,", "&7 burning and damaging nearby entities and", "&7 destroying nearby cobwebs.&7", "&8Cooldown: &a⌛ 40s", "&8Cost: <##2BBBE0>🧪 25", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
                if (D.skill(p, "heat.skill.blazingjets")) {
                    Gui.set(gui, 13, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##FD9828>ʙʟᴀᴢɪɴɢ ᴊᴇᴛs", "&8&oAllows the user to propel themselves forward", "&8&owhile in the air, burning away at all nearby.", "", "&7- &fBase Technique", "&7 Launch yourself forwards in a trail of flame for &f7s&7,", "&7 burning and damaging nearby entities and", "&7 destroying nearby cobwebs.&7", "&8Cooldown: &a⌛ 40s", "&8Cost: <##2BBBE0>🧪 25", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                    Gui.set(gui, 22, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 15, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##FF4824>ɪɴғᴇʀɴᴀʟ ʙᴏᴅʏ", "&8&oAllows the user to heat their body to its", "&8&omaximum, vaporizing anything around.", "", "&7- &fBase Technique", "&7 Heat your body up to its extreme,", "&7 causing all incoming projectiles to vaporize.&7", "&7 Attacking during this state releases fire,", "&7 which makes the ability last shorter.", "&7 This state lasts for &f8s&7, but lasts", "&7 longer if you are in heat or fire sources.", "&7 Cobwebs stuck on your body are melted away.", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 30", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
                    Gui.set(gui, 11, Items.named(Material.BOOK, "&cComing Soon..."));
                    if (D.skill(p, "heat.skill.infernalbody")) {
                        Gui.set(gui, 14, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                        Gui.set(gui, 15, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##FF4824>ɪɴғᴇʀɴᴀʟ ʙᴏᴅʏ", "&8&oAllows the user to heat their body to its", "&8&omaximum, vaporizing anything around.", "", "&7- &fBase Technique", "&7 Heat your body up to its extreme,", "&7 causing all incoming projectiles to vaporize.&7", "&7 Attacking during this state releases fire,", "&7 which makes the ability last shorter.", "&7 This state lasts for &f8s&7, but lasts", "&7 longer if you are in heat or fire sources.", "&7 Cobwebs stuck on your body are melted away.", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 30", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                    }
                }
            }
            if (D.skill(p, "heat.skill.hestia")) {
                Gui.set(gui, 29, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##C84C47>ʀᴇᴍᴏᴛᴇ ᴅᴇᴛᴏɴᴀᴛɪᴏɴ", "&8&oCreate a focused burst of flame in", "&8&oa compacted location.", "", "&7- &fBase Technique: Stack", "&7 Create an almost undetectable mine at your location.&7", "&7 The mine does not explode when stepped on,", "&7 &fMax 5&7.", "&7- &fTechnique Burst &6&l2x RMB", "&7 Explode all mines you placed, dealing high damage", "&7 and launching enemies away.", "&8Cooldown: &a⌛ 4s &7(25s after a burst)", "&8Cost: <##2BBBE0>🧪 20 &7per mine", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
                if (D.skill(p, "heat.skill.remotedetonation")) {
                    Gui.set(gui, 38, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 29, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##C84C47>ʀᴇᴍᴏᴛᴇ ᴅᴇᴛᴏɴᴀᴛɪᴏɴ", "&8&oCreate a focused burst of flame in", "&8&oa compacted location.", "", "&7- &fBase Technique: Stack", "&7 Create an almost undetectable mine at your location.&7", "&7 The mine does not explode when stepped on,", "&7 &fMax 5&7.", "&7- &fTechnique Burst &6&l2x RMB", "&7 Explode all mines you placed, dealing high damage", "&7 and launching enemies away.", "&8Cooldown: &a⌛ 4s &7(25s after a burst)", "&8Cost: <##2BBBE0>🧪 20 &7per mine", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                    Gui.set(gui, 11, Items.named(Material.BOOK, "&cComing Soon..."));
                }
            }
        }
        if (i == 3) {
            Gui.set(gui, 11, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 12, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 13, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 22, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 31, Items.named(Material.BOOK, "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##ACBCFF>ʜᴀʙɪᴛᴜᴀʟ ᴄᴏʟᴅ", "&8&oIce is now your friend.", "", "&7- &fConstant Cold", "&7 You are completely immune to the effects", "&7 of cold and slowness, and don't burn.", "&7- &fFrost Shell", "&7 As your health lowers, you become colder.", "&7 This makes you take increasingly less damage.", "&7- &fSnow Walker", "&7 You walk on top of powdered snow", "&7 instead of sinking in. Sneak to dive in.", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
            Gui.set(gui, 33, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 40, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 42, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            if (D.skill(p, "heat.skill.frostpiercer")) {
                Gui.set(gui, 33, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##65ABC1>ғʀᴏᴢᴇɴ sᴇʀᴜᴍ", "&8&oYou are able to freeze the elixir", "&8&oin your bloodstream.", "", "&7- &fBase Technique", "&7 Your elixir does not change from its", "&7 current number. This effect only works", "&7 While under the effects of frost.", "&8Cooldown: &a⌛ 1m 30s", "&8Cost: <##2BBBE0>🧪 15", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
                if (D.skill(p, "heat.skill.frozenserum")) {
                    Gui.set(gui, 42, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 33, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##65ABC1>ғʀᴏᴢᴇɴ sᴇʀᴜᴍ", "&8&oYou are able to freeze the elixir", "&8&oin your bloodstream.", "", "&7- &fBase Technique", "&7 Your elixir does not change from its", "&7 current number. This effect only works", "&7 While under the effects of frost.", "&8Cooldown: &a⌛ 1m 30s", "&8Cost: <##2BBBE0>🧪 15", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                }
            }
            if (D.skill(p, "heat.skill.habitualcold")) {
                Gui.set(gui, 40, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 31, Items.named(Material.ENCHANTED_BOOK, "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##ACBCFF>ʜᴀʙɪᴛᴜᴀʟ ᴄᴏʟᴅ", "&8&oIce is now your friend.", "", "&7- &fConstant Cold", "&7 You are completely immune to the effects", "&7 of cold and slowness, and don't burn.", "&7- &fFrost Shell", "&7 As your health lowers, you become colder.", "&7 This makes you take increasingly less damage.", "&7- &fSnow Walker", "&7 You walk on top of powdered snow", "&7 instead of sinking in. Sneak to dive in.", ""));
                Gui.set(gui, 13, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##6CDADE>ғʀᴏsᴛ ʀɪɴɢ", "&8&oCondense frost into specific patterns", "&8&oand create focused cold.", "", "&7- &fBase Technique", "&7 Create a wide circle of frost (&f7 blocks&7) that heavily", "&7 slows, freezes and chills enemies while in it.", "&7 You are immune from fire while in the ring.", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 30", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 35", ""));
                if (D.skill(p, "heat.skill.frostring")) {
                    Gui.set(gui, 13, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##6CDADE>ғʀᴏsᴛ ʀɪɴɢ", "&8&oCondense frost into specific patterns", "&8&oand create focused cold.", "", "&7- &fBase Technique", "&7 Create a wide circle of frost (&f7 blocks&7) that heavily", "&7 slows, freezes and chills enemies while in it.", "&7 You are immune from fire while in the ring.", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 30", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                    Gui.set(gui, 22, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    // the Path of Frost's terminal technique, after Frost Ring
                    absoluteZero(gui, p);
                }
            }
        }
        if (i != 1) {
            Gui.set(gui, 49, Items.named(Material.ARROW, "&eLast Page"));
        }
        Gui.open(p, gui);
    }

    static void absoluteZero(Inventory gui, Player p) {
        java.util.List<String> l = new java.util.ArrayList<>(AbsoluteZero.lore());
        l.add("");
        if (D.skill(p, AbsoluteZero.SKILL)) {
            Gui.set(gui, 12, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
            l.remove(l.size() - 1);
            Gui.set(gui, 11, Items.named(Material.ENCHANTED_BOOK, AbsoluteZero.NAME, l.toArray(new String[0])));
        } else {
            l.add("&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ");
            l.add("&8Cost: &e⌀ " + AbsoluteZero.SKILL_COST);
            l.add("");
            Gui.set(gui, 11, Items.named(Material.BOOK, AbsoluteZero.NAME, l.toArray(new String[0])));
        }
    }

    /** buying Absolute Zero (slot 11 on the Frost page) */
    @EventHandler
    public void zeroClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!Gui.is(top, "<##FFB42B>Heat") || e.getClickedInventory() != top || e.getSlot() != 11) return;
        if (!(e.getWhoClicked() instanceof Player p) || !Wm.nameIs(e.getCurrentItem(), AbsoluteZero.NAME)) return;
        e.setCancelled(true);
        if (D.skill(p, AbsoluteZero.SKILL) || !D.skill(p, "heat.skill.frostring")) return;
        if (!Vars.ge("points::" + D.u(p), AbsoluteZero.SKILL_COST)) {
            Fx.soundTo("block.anvil.land", 0.3, 1, p);
            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
            return;
        }
        Vars.sub("points::" + D.u(p), AbsoluteZero.SKILL_COST);
        Vars.listAdd("skills::" + D.u(p), AbsoluteZero.SKILL);
        Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e" + AbsoluteZero.SKILL_COST + "⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
        Gui.close(p);
        Sched.later(1, () -> {
            Fx.sound("entity.player.levelup", 1, 1, p);
            Fx.sound("item.totem.use", 1, 0.9, p);
            Fx.sound("ui.toast.challenge_complete", 1, 1, p);
            HeatMenu.menu(p, 3);
        });
    }

    /** on inventory click (line 162) */
    @EventHandler
    public void click1(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!Gui.is(top, "<##FFB42B>Heat")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != top) return;
        int slot = e.getSlot();
        e.setCancelled(true);
        if ((slot >= 0 && slot <= 8)) {
            if (D.skill(p, "heat.path.flame")) {
                Gui.close(p);
                Sched.later(1, () -> {
                    HeatMenu.menu(p, 2);
                    Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                });
            } else if (D.skill(p, "heat.path.frost")) {
                Gui.close(p);
                Sched.later(1, () -> {
                    HeatMenu.menu(p, 3);
                    Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                });
            } else {
                Fx.soundTo("block.anvil.land", 0.3, 1, p);
                Txt.send(p, "<##FF0000>You must first unlock a &ePath");
            }
        }
        if ((slot >= 45 && slot <= 53)) {
            if (!Items.is(top.getItem(4), Material.ARROW)) {
                Gui.close(p);
                Sched.later(1, () -> {
                    HeatMenu.menu(p, 1);
                    Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                });
            }
        }
        if (slot == 13) {
            if (D.skill(p, "heat.skill.habitualcold")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##6CDADE>ғʀᴏsᴛ ʀɪɴɢ")) {
                    if (!D.skill(p, "heat.skill.frostring")) {
                        if (Vars.gt("points::" + D.u(p), 34)) {
                            Vars.sub("points::" + D.u(p), 35);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e35⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "heat.skill.frostring");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                HeatMenu.menu(p, 3);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        if (e.isLeftClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 7);
                            Vars.set("technique::" + D.u(p) + "::1", 7);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 1<##A1FFFF> to " + Core.techName(p, 1));
                        } else if (e.isRightClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 7);
                            Vars.set("technique::" + D.u(p) + "::2", 7);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 2<##A1FFFF> to " + Core.techName(p, 2));
                        }
                    }
                }
            }
        }
        if (slot == 33) {
            if (D.skill(p, "heat.skill.frostpiercer")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##65ABC1>ғʀᴏᴢᴇɴ sᴇʀᴜᴍ")) {
                    if (!D.skill(p, "heat.skill.frozenserum")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "heat.skill.frozenserum");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                HeatMenu.menu(p, 3);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        if (e.isLeftClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 6);
                            Vars.set("technique::" + D.u(p) + "::1", 6);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 1<##A1FFFF> to " + Core.techName(p, 1));
                        } else if (e.isRightClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 6);
                            Vars.set("technique::" + D.u(p) + "::2", 6);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 2<##A1FFFF> to " + Core.techName(p, 2));
                        }
                    }
                }
            }
        }
        if (slot == 31) {
            if (D.skill(p, "heat.path.frost")) {
                if (Wm.nameIs(e.getCurrentItem(), "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##ACBCFF>ʜᴀʙɪᴛᴜᴀʟ ᴄᴏʟᴅ")) {
                    if (!D.skill(p, "heat.skill.habitualcold")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "heat.skill.habitualcold");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                HeatMenu.menu(p, 3);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    }
                }
            }
        }
        if (slot == 15) {
            if (D.skill(p, "heat.skill.blazingjets")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##FF4824>ɪɴғᴇʀɴᴀʟ ʙᴏᴅʏ")) {
                    if (!D.skill(p, "heat.skill.infernalbody")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "heat.skill.infernalbody");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                HeatMenu.menu(p, 2);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        if (e.isLeftClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 5);
                            Vars.set("technique::" + D.u(p) + "::1", 5);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 1<##A1FFFF> to " + Core.techName(p, 1));
                        } else if (e.isRightClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 5);
                            Vars.set("technique::" + D.u(p) + "::2", 5);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 2<##A1FFFF> to " + Core.techName(p, 2));
                        }
                    }
                }
            }
        }
        if (slot == 13) {
            if (D.skill(p, "heat.skill.hestia")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##FD9828>ʙʟᴀᴢɪɴɢ ᴊᴇᴛs")) {
                    if (!D.skill(p, "heat.skill.blazingjets")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "heat.skill.blazingjets");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                HeatMenu.menu(p, 2);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        if (e.isLeftClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 4);
                            Vars.set("technique::" + D.u(p) + "::1", 4);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 1<##A1FFFF> to " + Core.techName(p, 1));
                        } else if (e.isRightClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 4);
                            Vars.set("technique::" + D.u(p) + "::2", 4);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 2<##A1FFFF> to " + Core.techName(p, 2));
                        }
                    }
                }
            }
        }
        if (slot == 31) {
            if (D.skill(p, "heat.path.flame")) {
                if (Wm.nameIs(e.getCurrentItem(), "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5D00>ʜᴇsᴛɪᴀ's ᴅᴏᴍᴀɪɴ")) {
                    if (!D.skill(p, "heat.skill.hestia")) {
                        if (Vars.gt("points::" + D.u(p), 19)) {
                            Vars.sub("points::" + D.u(p), 20);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e20⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "heat.skill.hestia");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                HeatMenu.menu(p, 2);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    }
                }
            }
        }
        if (slot == 29) {
            if (D.skill(p, "heat.skill.hestia")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##C84C47>ʀᴇᴍᴏᴛᴇ ᴅᴇᴛᴏɴᴀᴛɪᴏɴ")) {
                    if (!D.skill(p, "heat.skill.remotedetonation")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "heat.skill.remotedetonation");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                HeatMenu.menu(p, 2);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        if (e.isLeftClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 3);
                            Vars.set("technique::" + D.u(p) + "::1", 3);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 1<##A1FFFF> to " + Core.techName(p, 1));
                        } else if (e.isRightClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 3);
                            Vars.set("technique::" + D.u(p) + "::2", 3);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 2<##A1FFFF> to " + Core.techName(p, 2));
                        }
                    }
                }
            }
        }
        if (slot == 42) {
            if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&f↑&e&l› &6ғɪʀᴇ ɪᴍᴍᴜɴɪᴛʏ")) {
                if (!D.skill(p, "heat.skill.fireimmunity")) {
                    if (Vars.gt("points::" + D.u(p), 49)) {
                        Vars.sub("points::" + D.u(p), 50);
                        Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e40⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                        Vars.listAdd("skills::" + D.u(p), "heat.skill.fireimmunity");
                        Gui.close(p);
                        Sched.later(1, () -> {
                            Fx.sound("entity.player.levelup", 1, 1, p);
                            HeatMenu.menu(p, 1);
                        });
                    } else {
                        Fx.soundTo("block.anvil.land", 0.3, 1, p);
                        Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                    }
                }
            }
        }
        if (slot == 26) {
            if (D.skill(p, "heat.path.frost")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##89C8DD>ғʀᴏsᴛ ᴘɪᴇʀᴄᴇʀ")) {
                    if (!D.skill(p, "heat.skill.frostpiercer")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "heat.skill.frostpiercer");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                HeatMenu.menu(p, 1);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        if (e.isLeftClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 2);
                            Vars.set("technique::" + D.u(p) + "::1", 2);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 1<##A1FFFF> to " + Core.techName(p, 1));
                        } else if (e.isRightClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 2);
                            Vars.set("technique::" + D.u(p) + "::2", 2);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 2<##A1FFFF> to " + Core.techName(p, 2));
                        }
                    }
                }
            }
        }
        if (slot == 18) {
            if (D.skill(p, "heat.path.flame")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##C67812>ғʟᴀᴍᴇ ᴘɪᴇʀᴄᴇʀ")) {
                    if (!D.skill(p, "heat.skill.flamepiercer")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "heat.skill.flamepiercer");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                HeatMenu.menu(p, 1);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        if (e.isLeftClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 1);
                            Vars.set("technique::" + D.u(p) + "::1", 1);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 1<##A1FFFF> to " + Core.techName(p, 1));
                        } else if (e.isRightClick()) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("technique::" + D.u(p), 1);
                            Vars.set("technique::" + D.u(p) + "::2", 1);
                            Txt.send(p, "<##A1FFFF>You have swapped your &fAbility 2<##A1FFFF> to " + Core.techName(p, 2));
                        }
                    }
                }
            }
        }
        if (slot == 22) {
            if (Wm.nameIs(e.getCurrentItem(), "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E3B661>ᴛᴇᴍᴘᴇʀᴀᴛᴇ ᴀᴅᴀᴘᴛᴀᴛɪᴏɴ")) {
                if (!D.skill(p, "heat.skill.temperate")) {
                    if (Vars.gt("points::" + D.u(p), 19)) {
                        Vars.sub("points::" + D.u(p), 20);
                        Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e20⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                        Vars.listAdd("skills::" + D.u(p), "heat.skill.temperate");
                        Gui.close(p);
                        Sched.later(1, () -> {
                            Fx.sound("entity.player.levelup", 1, 1, p);
                            HeatMenu.menu(p, 1);
                        });
                    } else {
                        Fx.soundTo("block.anvil.land", 0.3, 1, p);
                        Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                    }
                }
            }
        }
        if (slot == 20) {
            if (D.skill(p, "heat.skill.temperate")) {
                if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&fζ&e&l› <##FF7200>ᴘᴀᴛʜ ᴏғ ғʟᴀᴍᴇ")) {
                    if (!D.skill(p, "heat.path.frost")) {
                        if (!D.skill(p, "heat.path.flame")) {
                            if (Vars.gt("points::" + D.u(p), 49)) {
                                Vars.sub("points::" + D.u(p), 50);
                                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                                Vars.listAdd("skills::" + D.u(p), "heat.path.flame");
                                Vars.listRemove("enabled::" + D.u(p), "heat.flamehit");
                                Vars.listAdd("enabled::" + D.u(p), "heat.flamehit");
                                Gui.close(p);
                                Sched.later(1, () -> {
                                    Fx.sound("entity.player.levelup", 1, 1, p);
                                    Fx.sound("item.totem.use", 1, 0.7, p);
                                    HeatMenu.menu(p, 1);
                                });
                            } else {
                                Fx.soundTo("block.anvil.land", 0.3, 1, p);
                                Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                            }
                        } else {
                            if (D.enabled(p, "heat.flamehit")) {
                                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                                Vars.listRemove("enabled::" + D.u(p), "heat.flamehit");
                            } else {
                                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                                Vars.listRemove("enabled::" + D.u(p), "heat.flamehit");
                                Vars.listAdd("enabled::" + D.u(p), "heat.flamehit");
                            }
                            Sched.later(1, () -> {
                                HeatMenu.menu(p, 1);
                            });
                        }
                    } else {
                        if (Vars.gt("points::" + D.u(p), 49)) {
                            Vars.sub("points::" + D.u(p), 50);
                            Txt.send(p, "<##A1FFFF>You swapped to the " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listRemove("skills::" + D.u(p), "heat.path.frost");
                            Vars.listRemove("skills::" + D.u(p), "heat.skill.frostpiercer");
                            Vars.listRemove("skills::" + D.u(p), "heat.skill.habitualcold");
                            Vars.listRemove("skills::" + D.u(p), "heat.skill.frozenserum");
                            Vars.listRemove("skills::" + D.u(p), "heat.skill.frostring");
                            Vars.listRemove("skills::" + D.u(p), AbsoluteZero.SKILL);
                            Vars.deleteList("technique::" + D.u(p));
                            Vars.listAdd("skills::" + D.u(p), "heat.path.flame");
                            Vars.listRemove("enabled::" + D.u(p), "heat.flamehit");
                            Vars.listAdd("enabled::" + D.u(p), "heat.flamehit");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                Fx.sound("item.totem.use", 1, 0.7, p);
                                HeatMenu.menu(p, 1);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    }
                }
            }
        }
        if (slot == 24) {
            if (D.skill(p, "heat.skill.temperate")) {
                if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&fζ&e&l› <##A0D2E2>ᴘᴀᴛʜ ᴏғ ғʀᴏsᴛ")) {
                    if (!D.skill(p, "heat.path.flame")) {
                        if (!D.skill(p, "heat.path.frost")) {
                            if (Vars.gt("points::" + D.u(p), 49)) {
                                Vars.sub("points::" + D.u(p), 50);
                                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                                Vars.listAdd("skills::" + D.u(p), "heat.path.frost");
                                Vars.listRemove("enabled::" + D.u(p), "heat.frosthit");
                                Vars.listAdd("enabled::" + D.u(p), "heat.frosthit");
                                Gui.close(p);
                                Sched.later(1, () -> {
                                    Fx.sound("entity.player.levelup", 1, 1, p);
                                    Fx.sound("item.totem.use", 1, 0.7, p);
                                    HeatMenu.menu(p, 1);
                                });
                            } else {
                                Fx.soundTo("block.anvil.land", 0.3, 1, p);
                                Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                            }
                        } else {
                            if (D.enabled(p, "heat.frosthit")) {
                                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                                Vars.listRemove("enabled::" + D.u(p), "heat.frosthit");
                            } else {
                                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                                Vars.listRemove("enabled::" + D.u(p), "heat.frosthit");
                                Vars.listAdd("enabled::" + D.u(p), "heat.frosthit");
                            }
                            Sched.later(1, () -> {
                                HeatMenu.menu(p, 1);
                            });
                        }
                    } else {
                        if (Vars.gt("points::" + D.u(p), 49)) {
                            Vars.sub("points::" + D.u(p), 50);
                            Txt.send(p, "<##A1FFFF>You swapped to the " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listRemove("skills::" + D.u(p), "heat.path.flame");
                            Vars.listRemove("skills::" + D.u(p), "heat.skill.flamepiercer");
                            Vars.listRemove("skills::" + D.u(p), "heat.skill.hestia");
                            Vars.listRemove("skills::" + D.u(p), "heat.skill.remotedetonation");
                            Vars.listRemove("skills::" + D.u(p), "heat.skill.blazingjets");
                            Vars.listRemove("skills::" + D.u(p), "heat.skill.infernalbody");
                            Vars.deleteList("technique::" + D.u(p));
                            Vars.listAdd("skills::" + D.u(p), "heat.path.frost");
                            Vars.listRemove("enabled::" + D.u(p), "heat.frosthit");
                            Vars.listAdd("enabled::" + D.u(p), "heat.frosthit");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                Fx.sound("item.totem.use", 1, 0.7, p);
                                HeatMenu.menu(p, 1);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    }
                }
            }
        }
    }
}
