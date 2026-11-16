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


/** Menus of wrath.sk (generated from the script by sk2java.py, then checked by hand). */
public final class WrathMenu implements Listener {

    /** menuWrathUltimate (line 15) */
    public static void ultimate(Player p) {
        Inventory gui = Wm.hopper("<##FF1F1F>Blood Manipulation");
        if (Vars.same(Vars.get("bloodtype::" + D.u(p)), "O")) {
            Gui.set(gui, 0, Items.named(Material.REDSTONE, "<##BE63D7>&l‹&fɪ<##BE63D7>&l› &c&lᴄʀɪᴍsᴏɴ ʀᴀʏ", "&7&oCreates a powerful, chargeable beam that eviscerates", "&7&oanything nearby, in addition to causing bleeding.", "", "&6&lHOLD RMB", "&8Cost: <##2BBBE0>🧪 Ability Charge", ""));
        }
        if (Vars.same(Vars.get("bloodtype::" + D.u(p)), "A")) {
            Gui.set(gui, 0, Items.named(Material.REDSTONE, "<##BE63D7>&l‹&fɪ<##BE63D7>&l› &c&lᴄʟᴏᴛ ʙᴜʀsᴛs", "&7&oLaunches blood clots from your body", "&7&othat explode, causing damage and wither.", "&7&oBlood clots can be spammed.", "", "&6&lRMB", "&8Cost: <##2BBBE0>🧪 25 &f+ &c❤1", ""));
        }
        if (Vars.same(Vars.get("bloodtype::" + D.u(p)), "B")) {
            Gui.set(gui, 0, Items.named(Material.REDSTONE, "<##BE63D7>&l‹&fɪ<##BE63D7>&l› &c&lsᴀɴɢᴜɪɴᴇ sɪᴘʜᴏɴɪɴɢ", "&7&oAll nearby entities have their blood siphoned,", "&7&ohealing you while damaging them.", "&7&oThis effect can be toggled.", "", "&6&lRMB", "&8Cost: <##2BBBE0>🧪 7/s", ""));
        }
        if (Vars.same(Vars.get("bloodtype::" + D.u(p)), "AB")) {
            Gui.set(gui, 0, Items.named(Material.REDSTONE, "<##BE63D7>&l‹&fɪ<##BE63D7>&l› &c&lsᴄᴀʀʟᴇᴛ ᴜɴᴅᴜʟᴀᴛɪᴏɴ", "&7&oEnhances your blood, causing your movements and attacks", "&7&oto be strengthened to a high degree.", "&7&oWhile active, the user doesn't regenerate from natural causes.", "&7&oThis effect can be toggled.", "", "&6&lRMB", "&8Cost: <##2BBBE0>🧪 5/s", ""));
        }
        if (Vars.same(Vars.get("bloodtype::" + D.u(p)), "RH")) {
            Gui.set(gui, 0, Items.named(Material.REDSTONE, "<##BE63D7>&l‹&fɪ<##BE63D7>&l› &c&lʙʟᴏᴏᴅғʟᴏᴡ ʀᴇᴠᴇʀsᴀʟ", "&7&oCreates an area in which all nearby players", "&7&oare applied negative effects for each", "&7&opositive effect you have.", "", "&6&lRMB", "&8Cost: <##2BBBE0>🧪 50", ""));
        }
        Gui.set(gui, 4, Items.named(Material.ARROW, "&fLast Page"));
        p.openInventory(gui);
    }

    /** menuWrathUltimate1 (line 34) */
    public static void ultimate1(Player p) {
        Inventory gui = Wm.hopper("<##FF1F1F>Rivers of Resentment");
        Gui.set(gui, 0, Wm.potion("harming", "<##774A31>&lsᴛʏx", "&7&oThe river of pain.", "&7&oAll touched by it recieve immunity to all attacks.", "&7&oAfter the effect wears off, this damage is applied.", "", "&6&lLMB+LMB", "&8Cost: <##2BBBE0>🧪 50"));
        Gui.set(gui, 1, Wm.potion("healing", "<##A23206>&lᴘʜʟᴇɢᴇᴛʜᴏɴ", "&7&oThe river of flame.", "&7&oAll touched by it are cleansed of fire resistance.", "&7&oAll burning damage taken during this state is stronger.", "", "&6&lRMB+LMB", "&8Cost: <##2BBBE0>🧪 50"));
        Gui.set(gui, 2, Wm.potion("slow falling", "<##CAA07F>&lʟᴇᴛʜᴇ", "&7&oThe river of forgetfulness.", "&7&oAll touched by it have a chance to", "&7&oforget their actions.", "", "&6&lLMB+RMB", "&8Cost: <##2BBBE0>🧪 50"));
        Gui.set(gui, 3, Wm.potion("weakness", "<##463051>&lᴄᴏᴄʏᴛᴜs", "&7&oThe river of sorrow.", "&7&oAll touched by it are slowed and weakened.", "&7&oAdditionally, they lose their strength effect.", "", "&6&lRMB+RMB", "&8Cost: <##2BBBE0>🧪 50"));
        Gui.set(gui, 4, Items.named(Material.ARROW, "&fLast Page"));
        p.openInventory(gui);
    }

    /** menuWrath (line 66) */
    public static void menu(Player p, int n) {
        Inventory gui = Gui.create("<##FF1F1F>Wrath", 6, "<##FF1F1F>Wrath");
        Gui.fill(gui, 45, 53, Items.named(Material.BLACK_STAINED_GLASS_PANE, "&8vvv Previous Page vvv"));
        Gui.fill(gui, 0, 8, Items.named(Material.BLACK_STAINED_GLASS_PANE, "&8^^^ Next Page ^^^"));
        if (n == 1) {
            Gui.set(gui, 45, Items.named(Material.SUNFLOWER, "&e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀ Skill Points"));
            Gui.set(gui, 4, Items.named(Material.ARROW, "&eNext Page"));
            Gui.set(gui, 11, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 15, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 18, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 19, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 21, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 23, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 25, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 26, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            if (D.skill(p, "wrath.skill.offensiveengagement")) {
                Gui.set(gui, 31, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                if (D.skill(p, "wrath.path.passion")) {
                    Gui.set(gui, 21, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 11, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 20, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&fζ&e&l› <##C32000>ᴘᴀᴛʜ ᴏғ ᴘᴀssɪᴏɴ", "&8&oThe path that results in potent emotion.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Target: &7Hitting a single enemy", "&7 &f5&7 consecutive times (without getting hit) &ftargets&7 them,", "&7 causing them to recieve increased damage from you.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Protein Power: &7Eating any protein", "&7 gives stacking strength I for &f7s&7.", ""));
                    Gui.set(gui, 24, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##6E1F46>ᴘᴀᴛʜ ᴏғ ɪɴᴅɪɢɴᴀᴛɪᴏɴ", "&8&oThe path that results in impending revenge.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Weak Point: &7Crits deal", "&7 &f+2&7 damage to the last player that killed you.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FF5050>Retribution:", "&7 Allows you to &ftrack&7 the last", "&7 player that killed you&7. &7Tool: &fCompass", "&8Cooldown: &a⌛ 2m 15s", "&8Cost: <##2BBBE0>🧪 65", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ sᴡᴀᴘ", "&8Cost: &e⌀ 50", "", "&cWarning: Swapping deletes your current path", "&c and its skills!", ""));
                    Gui.set(gui, 18, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##9B1E1E>ʟᴀᴄᴇʀᴀᴛᴇ", "&8&oA powerful dash that cuts whatever is in its way.", "", "&7- &fBase Technique", "&7 Allows you to dash where you are looking,", "&7 dealing damage and causing saturation loss to", "&7 anything caught in between.", "&7- &fTechnique Enhancement", "&7 Increases the dash's range and damage, and makes it instant.", "&7 allowing it to go through walls.", "&8Cooldown: &a⌛ 10s", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 35", ""));
                    if (D.skill(p, "wrath.skill.lacerate")) {
                        Gui.set(gui, 19, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                        Gui.set(gui, 18, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##9B1E1E>ʟᴀᴄᴇʀᴀᴛᴇ", "&8&oA powerful dash that cuts whatever is in its way.", "", "&7- &fBase Technique", "&7 Allows you to dash where you are looking,", "&7 dealing damage and causing saturation loss to", "&7 anything caught in between.", "&7- &fTechnique Enhancement", "&7 Increases the dash's range and damage, as well as", "&7 allowing it to go through walls.", "&8Cooldown: &a⌛ 10s", "&8Cost: <##2BBBE0>🧪 25", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                    }
                } else if (D.skill(p, "wrath.path.indignation")) {
                    Gui.set(gui, 23, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 15, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 20, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##C32000>ᴘᴀᴛʜ ᴏғ ᴘᴀssɪᴏɴ", "&8&oThe path that results in potent emotion.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Target: &7Hitting a single enemy", "&7 &f5&7 consecutive times (without getting hit) &ftargets&7 them,", "&7 causing them to recieve increased damage from you.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Protein Power: &7Eating any protein", "&7 gives stacking strength I for &f7s&7.", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ sᴡᴀᴘ", "&8Cost: &e⌀ 50", "", "&cWarning: Swapping deletes your current path", "&c and its skills!", ""));
                    if (D.enabled(p, "wrath.retribution")) {
                        Gui.set(gui, 24, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&fζ&e&l› <##6E1F46>ᴘᴀᴛʜ ᴏғ ɪɴᴅɪɢɴᴀᴛɪᴏɴ", "&8&oThe path that results in impending revenge.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Weak Point: &7Crits deal", "&7 &f+2&7 damage to the last player that killed you.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FF5050>Retribution:", "&7 Allows you to &ftrack&7 the last", "&7 player that killed you&7. &7Tool: &fCompass", "&8Cooldown: &a⌛ 2m 15s", "&8Cost: <##2BBBE0>🧪 65", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                    } else {
                        Gui.set(gui, 24, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&fζ&e&l› <##6E1F46>ᴘᴀᴛʜ ᴏғ ɪɴᴅɪɢɴᴀᴛɪᴏɴ", "&8&oThe path that results in impending revenge.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Weak Point: &7Crits deal", "&7 &f+2&7 damage to the last player that killed you.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FF5050>Retribution:", "&7 Allows you to &ftrack&7 the last", "&7 player that killed you&7. &7Tool: &fCompass", "&8Cooldown: &a⌛ 2m 15s", "&8Cost: <##2BBBE0>🧪 65", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                    }
                    Gui.set(gui, 26, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##EC5B5B>ᴍɪʀʀᴏʀ ᴏғ ᴍɪsᴇʀʏ", "&8&oA technique that reflects pain back to its source.", "", "&7- &fBase Technique", "&7 Creates orbiting panels that reflect &f75%&7", "&7 of taken damage back to the attacker for &f10s&7.", "&8Cooldown: &a⌛ 1m 15s", "&8Cost: <##2BBBE0>🧪 45", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 35", ""));
                    if (D.skill(p, "wrath.skill.miserymirror")) {
                        Gui.set(gui, 25, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                        Gui.set(gui, 26, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##EC5B5B>ᴍɪʀʀᴏʀ ᴏғ ᴍɪsᴇʀʏ", "&8&oA technique that reflects pain back to its source.", "", "&7- &fBase Technique", "&7 Creates orbiting panels that reflect &f75%&7", "&7 of taken damage back to the attacker for &f10s&7.", "&8Cooldown: &a⌛ 1m 15s", "&8Cost: <##2BBBE0>🧪 45", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                    }
                } else {
                    Gui.set(gui, 20, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##C32000>ᴘᴀᴛʜ ᴏғ ᴘᴀssɪᴏɴ", "&8&oThe path that results in potent emotion.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Target: &7Hitting a single enemy", "&7 &f5&7 consecutive times (without getting hit) &ftargets&7 them,", "&7 causing them to recieve increased damage from you.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Protein Power: &7Eating any protein", "&7 gives stacking strength I for &f7s&7.", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 50", "", "&cWarning: 2 Paths cannot be unlocked at once!", ""));
                    Gui.set(gui, 24, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##6E1F46>ᴘᴀᴛʜ ᴏғ ɪɴᴅɪɢɴᴀᴛɪᴏɴ", "&8&oThe path that results in impending revenge.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Weak Point: &7Crits deal", "&7 &f+2&7 damage to the last player that killed you.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FF5050>Retribution:", "&7 Allows you to &ftrack&7 the last", "&7 player that killed you&7. &7Tool: &fCompass", "&8Cooldown: &a⌛ 2m 15s", "&8Cost: <##2BBBE0>🧪 65", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 50", "", "&cWarning: 2 Paths cannot be unlocked at once!", ""));
                }
                if (D.enabled(p, "wrath.offensiveengagement")) {
                    Gui.set(gui, 22, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› &eᴏғғᴇɴsɪᴠᴇ ᴇɴɢᴀɢᴇᴍᴇɴᴛ", "&8&oThe constant anger of the user causes a natural", "&8&oaptitude toward combat as well as bloodshed.", "", "&7- &fBarrage &6&lLMB", "&7 Thrust multiple physical attacks toward whatever is ", "&7 in front of you, dealing quick bursts of damage. &a⌛ 3s", "&7- &fUppercut &6&lRMB", "&7 Push the target into the air and slam them forward. &a⌛ 8s", "&7Tool: &fEmpty Hand", "&8Cost: <##2BBBE0>🧪 20", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                } else {
                    Gui.set(gui, 22, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› &eᴏғғᴇɴsɪᴠᴇ ᴇɴɢᴀɢᴇᴍᴇɴᴛ", "&8&oThe constant anger of the user causes a natural", "&8&oaptitude toward combat as well as bloodshed.", "", "&7- &fBarrage &6&lLMB", "&7 Thrust multiple physical attacks toward whatever is ", "&7 in front of you, dealing quick bursts of damage. &a⌛ 3s", "&7- &fUppercut &6&lRMB", "&7 Push the target into the air and slam them forward. &a⌛ 8s", "&7Tool: &fEmpty Hand", "&8Cost: <##2BBBE0>🧪 20", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                }
            } else {
                Gui.set(gui, 22, Items.named(Material.BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› &eᴏғғᴇɴsɪᴠᴇ ᴇɴɢᴀɢᴇᴍᴇɴᴛ", "&8&oThe constant anger of the user causes a natural", "&8&oaptitude toward combat as well as bloodshed.", "", "&7- &fBarrage &6&lLMB", "&7 Thrust multiple attacks toward whatever is ", "&7 in front of you, dealing quick bursts of damage. &a⌛ 3s", "&7- &fUppercut &6&lRMB", "&7 Push the target into the air and slam them forward. &a⌛ 8s", "&7Tool: &fEmpty Hand", "&8Cost: <##2BBBE0>🧪 20", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 20", ""));
                Gui.set(gui, 20, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
                Gui.set(gui, 24, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
                Gui.set(gui, 31, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            }
            Gui.set(gui, 40, Items.named(Material.ENCHANTED_BOOK, "<##FF0000>💹&f ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##FF1F1F>&lᴡʀᴀᴛʜ", "&8&oAllows the user to manipulate rage and", "&8&ocause bursts of adrenaline.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Rage: &7Deal &f+0.5&7 damage for", "&7 every &f1&c♥ &7lost, up to &f+4&7.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Power Grab: &7Killing entities gives buffs", "&7 depending on the entity:", "&7 passive mobs give saturation, agressive give strength,", "&7 and players give strength II.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FF5050>Transmission: &7Allows the user to transmit", "&7 half of one of their potion effects onto", "&7 their target at random. Tool: &fHoe", "&8Cooldown: &a⌛ 3.5s", "&8Cost: <##2BBBE0>🧪 25", ""));
            if (D.skill(p, "wrath.upgrade.powergrab")) {
                Gui.set(gui, 41, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 42, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&f↑&e&l› <##FF5050>sᴛʀᴇɴɢᴛʜ sɪᴘʜᴏɴ", "&8&oAllows further stealing of one's essence.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Power Grab: &eT2", "&7 Killing enemies now gives effects for longer.", "&7 In addition, killing any entity now gives", "&7 regeneration.", ""));
            } else {
                Gui.set(gui, 41, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
                Gui.set(gui, 42, Items.named(Material.BOOK, "&e&l‹&f↑&e&l› <##FF5050>sᴛʀᴇɴɢᴛʜ sɪᴘʜᴏɴ", "&8&oAllows further stealing of one's essence.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##FF5050>Power Grab: &eT2", "&7 Killing enemies now gives effects for longer.", "&7 In addition, killing any entity now gives", "&7 regeneration.", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 15", ""));
            }
        } else if (n == 2) {
            Gui.set(gui, 11, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 12, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 13, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 14, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 15, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 22, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 29, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 30, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 31, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##BF0000>ᴄʀɪᴍsᴏɴ sᴄᴀʟᴇ", "&8&oPiercing rage.", "", "&7- &fBase Technique: Stack", "&7 Creates a crimson scale where it was used, &fMax 10&7, &a⌛ 0.5s&7", "&7- &fTechnique Burst &6&l2x RMB", "&7 Shoot all crimson scales, dealing piercing damage, &a⌛ 1m 15s", "&8Cost: <##2BBBE0>🧪 10", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 35", ""));
            Gui.set(gui, 40, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 49, Items.named(Material.ARROW, "&eLast Page"));
            if (D.skill(p, "wrath.skill.crimsonscale")) {
                Gui.set(gui, 40, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 31, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##BF0000>ᴄʀɪᴍsᴏɴ sᴄᴀʟᴇ", "&8&oPiercing rage.", "", "&7- &fBase Technique: Stack", "&7 Creates a crimson scale where it was used, &fMax 10&7, &a⌛ 0.5s&7", "&7- &fTechnique Burst &6&l2x RMB", "&7 Shoot all crimson scales, dealing piercing damage, &a⌛ 1m 15s", "&8Cost: <##2BBBE0>🧪 10", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                Gui.set(gui, 29, Items.named(Material.BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FF1F00>sʟᴀsʜɪɴɢ ʀᴇʙᴏᴜɴᴅ", "&8&oAllows the user to masterfully manipulate their anger", "&8&oin order to control a weapon of pain.", "", "&7- &fBoomerang &6&l2x RMB", "&7 Allows you to throw your sword forward", "&7 coming back to you after a short delay, inflicting bleeding&7.", "&7- &fRebound Blink &6&lLMB", "&7 While the sword is at its peak, teleports you to its location.", "&7Tool: &fSwords", "&8Cooldown: &a⌛ 20s", "&8Cost: <##2BBBE0>🧪 20", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 45", ""));
                Gui.set(gui, 13, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##BC4848>ʟᴇᴛʜᴀʟ sᴘɪᴛᴇ", "&8&oThe user manifests their indignation on an aggressor,", "&8&ooverloading the target to cause temporary weakening.", "", "&7- &fBase Technique", "&7 The next entity that attacks you deals less damage to", "&7 you and gains wither for &f3s&7 when they hit others.", "&8Cooldown: &a⌛ 1m 15s", "&8Cost: <##2BBBE0>🧪 25", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
            }
            if (D.skill(p, "wrath.skill.slashingrebound")) {
                if (D.enabled(p, "wrath.skill.slashingrebound")) {
                    Gui.set(gui, 29, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FF1F00>sʟᴀsʜɪɴɢ ʀᴇʙᴏᴜɴᴅ", "&8&oAllows the user to masterfully manipulate their anger", "&8&oin order to control a weapon of pain.", "", "&7- &fBoomerang &6&l2x RMB", "&7 Allows you to throw your sword forward", "&7 coming back to you after a short delay, inflicting bleeding&7.", "&7- &fRebound Blink &6&lLMB", "&7 While the sword is at its peak, teleports you to its location.", "&7Tool: &fSwords", "&8Cooldown: &a⌛ 20s", "&8Cost: <##2BBBE0>🧪 20", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                } else {
                    Gui.set(gui, 29, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FF1F00>sʟᴀsʜɪɴɢ ʀᴇʙᴏᴜɴᴅ", "&8&oAllows the user to masterfully manipulate their anger", "&8&oin order to control a weapon of pain.", "", "&7- &fBoomerang &6&l2x RMB", "&7 Allows you to throw your sword forward", "&7 coming back to you after a short delay, inflicting bleeding&7.", "&7- &fRebound Blink &6&lLMB", "&7 While the sword is at its peak, teleports you to its location.", "&7Tool: &fSwords", "&8Cooldown: &a⌛ 20s", "&8Cost: <##2BBBE0>🧪 20", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                }
                Gui.set(gui, 30, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
            }
            if (D.skill(p, "wrath.skill.lethalspite")) {
                Gui.set(gui, 22, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 13, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##BC4848>ʟᴇᴛʜᴀʟ sᴘɪᴛᴇ", "&8&oThe user manifests their indignation on an aggressor,", "&8&ooverloading the target to cause temporary weakening.", "", "&7- &fBase Technique", "&7 The next entity that attacks you deals less damage to", "&7 you and gains wither for &f3s&7 when they hit others.", "&8Cooldown: &a⌛ 1m 15s", "&8Cost: <##2BBBE0>🧪 25", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                Gui.set(gui, 15, Items.named(Material.BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FFBA00>ɪᴄʜᴏʀ ᴄᴏɴᴠᴇʀsɪᴏɴ", "&8&oConverts gold and blood into golden blood.", "&8&oThe blood of the gods is now at your use.", "", "&7- &fGolden Bloodstream &6&lRMB", "&7 Shoots a stream of ichor, dealing no damage", "&7 but lowering enemy's armor by &f5&7 for &f3s&7.", "&7Tool: &fGold Nugget &7(Consumes)", "&8Cost: <##2BBBE0>🧪 5", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 40", ""));
                Gui.set(gui, 11, Items.named(Material.BOOK, "<##FF2323>&l‹&f※<##FF2323>&l› <##FF7200>&lʀ<##F56E04>&lɪ<##EB6A09>&lᴠ<##E1660D>&lᴇ<##D86212>&lʀ<##CE5D16>&ls <##BA551F>&lᴏ<##B05123>&lғ <##9D492C>&lʀ<##934531>&lᴇ<##894135>&ls<##7F3D39>&lᴇ<##75393E>&lɴ<##6B3442>&lᴛ<##623047>&lᴍ<##582C4B>&lᴇ<##4E2850>&lɴ<##442454>&lᴛ"));
                Wm.lore(gui, 11, "&8&oThis terminal technique allows the user to", "&8&odraw power from the rivers of Hell.", "&8&oThe effects of these rivers", "&8&odepend on which is being channeled.", "", "&cRequires &b&l‹&fᴛ&b&l› <##BC4848>ʟᴇᴛʜᴀʟ sᴘɪᴛᴇ", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 100", "", "&cWarning: Terminal techniques require Laderite Crystals!", "");
                if (D.skill(p, "wrath.skill.ichor")) {
                    Gui.set(gui, 14, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    if (D.enabled(p, "wrath.skill.ichor")) {
                        Gui.set(gui, 15, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FFBA00>ɪᴄʜᴏʀ ᴄᴏɴᴠᴇʀsɪᴏɴ", "&8&oConverts gold and blood into golden blood.", "&8&oThe blood of the gods is now at your use.", "", "&7- &fGolden Bloodstream &6&lRMB", "&7 Shoots a stream of ichor, dealing no damage", "&7 but lowering enemy's armor by &f5&7 for &f3s&7.", "&7Tool: &fGold Nugget &7(Consumes)", "&8Cost: <##2BBBE0>🧪 5", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                    } else {
                        Gui.set(gui, 15, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FFBA00>ɪᴄʜᴏʀ ᴄᴏɴᴠᴇʀsɪᴏɴ", "&8&oConverts gold and blood into golden blood.", "&8&oThe blood of the gods is now at your use.", "", "&7- &fGolden Bloodstream &6&lRMB", "&7 Shoots a stream of ichor, dealing no damage", "&7 but lowering enemy's armor by &f5&7 for &f3s&7.", "&7Tool: &fGold Nugget &7(Consumes)", "&8Cost: <##2BBBE0>🧪 5", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                    }
                }
                if (D.skill(p, "wrath.skill.riversofresentment")) {
                    Gui.set(gui, 12, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 11, Items.named(Material.ENCHANTED_BOOK, "<##FF2323>&l‹&f※<##FF2323>&l› <##FF7200>&lʀ<##F56E04>&lɪ<##EB6A09>&lᴠ<##E1660D>&lᴇ<##D86212>&lʀ<##CE5D16>&ls <##BA551F>&lᴏ<##B05123>&lғ <##9D492C>&lʀ<##934531>&lᴇ<##894135>&ls<##7F3D39>&lᴇ<##75393E>&lɴ<##6B3442>&lᴛ<##623047>&lᴍ<##582C4B>&lᴇ<##4E2850>&lɴ<##442454>&lᴛ"));
                    Wm.lore(gui, 11, "&8&oThis terminal technique allows the user to", "&8&odraw power from the rivers of Hell.", "&8&oThe effects of these rivers", "&8&odepend on which is being channeled.", "", "&cRequires &b&l‹&fᴛ&b&l› <##BC4848>ʟᴇᴛʜᴀʟ sᴘɪᴛᴇ", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴠɪᴇᴡ", "");
                }
            }
        } else if (n == 3) {
            Gui.set(gui, 13, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 15, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 22, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 24, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 29, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 30, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 31, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##674D4D>ᴠᴇɴᴅᴇᴛᴛᴀ", "&8&oHatred for any item, manifested.", "", "&7- &fBase Technique", "&7 For 1s, gives you time to select a held item.&7", "&7 This item then is disabled from all players", "&7 in a 4 block radius for &f15s&7. Disabling only applies to", "&7 Right clickable items.", "&8Cooldown: &a⌛ 35s", "&8Cost: <##2BBBE0>🧪 35", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
            Gui.set(gui, 32, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 33, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 40, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 14, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 49, Items.named(Material.ARROW, "&eLast Page"));
            if (D.skill(p, "wrath.skill.vendetta")) {
                Gui.set(gui, 40, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 31, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##674D4D>ᴠᴇɴᴅᴇᴛᴛᴀ", "&8&oHatred for any item, manifested.", "", "&7- &fBase Technique", "&7 For 1s, gives you time to select a held item.&7", "&7 This item then is disabled from all players", "&7 in a 4 block radius for &f15s&7. Disabling only applies to", "&7 Right clickable items.", "&8Cooldown: &a⌛ 35s", "&8Cost: <##2BBBE0>🧪 35", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                Gui.set(gui, 13, Items.named(Material.BOOK, "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##7A0C1E>ᴄʀɪᴍsᴏɴ ᴄᴇʟʟs", "&8&oAllows the user to manipulate different emotions", "&8&odepending on their blood type.", "", "&7- &fType <##7A0C1E>O", "&7 Regenerate faster when low&7", "&7- &fType <##7A0C1E>A", "&7 Deal &f+2&7 damage when the opponent has low elixir&7", "&7- &fType <##7A0C1E>B", "&7 Deal &f+2&7 damage when the opponent has high elixir&7", "&7- &fType <##7A0C1E>AB", "&7 Deal &f+1.5&7 damage to living entities&7", "&7- &fType <##7A0C1E>RH", "&7 Deal more damage to enemies offhanding items&7", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 20", ""));
                Gui.set(gui, 29, Items.named(Material.BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##732E28>ᴏɴsʟᴀᴜɢʜᴛ", "&8&oThe constant attacking fuels the attacker", "&8&ointo a powerful frenzy.", "", "&7- &fOnrush &6&lATK+RMB", "&7 Attacking a player with a heavy weapon", "&7 causes you to gain heightened attack speed for &f7.5s&7. &a⌛ 35s&7, <##2BBBE0>🧪 15", "&7- &fForay &6&lSHIFT+RMB", "&7 Launch yourself forward, pushing nearby entities in your", "&7 movement direction and dealing damage on impact, &a⌛ 8s&7, <##2BBBE0>🧪 35", "&7Tool: &fHeavy Weapons", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 35", ""));
                Gui.set(gui, 33, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##FF0048>ʟɪғᴇʙʟᴏᴏᴅ", "&8&oChannels the user's blood into their elixir,", "&8&oallowing them to access a nearly endless", "&8&osupply of elixir while their life slowly drains.", "", "&7- &fBase Technique", "&7 While active, the user's elixir becomes directly&7", "&7 proportional to their health. Any elixir loss", "&7 from abilities during this state is ignored.", "&7 Natural regeneration is disabled in this state.", "&7 The user takes true damage over time.", "&8Cooldown: &a⌛ 45s", "&8Cost: <##2BBBE0>🧪 15", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 40", ""));
                if (D.skill(p, "wrath.skill.crimsoncells")) {
                    Gui.set(gui, 13, Items.named(Material.ENCHANTED_BOOK, "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##7A0C1E>ᴄʀɪᴍsᴏɴ ᴄᴇʟʟs", "&8&oAllows the user to manipulate different emotions", "&8&odepending on their blood type.", "", "&7- &fType <##7A0C1E>O", "&7 Regenerate faster when low&7", "&7- &fType <##7A0C1E>A", "&7 Deal &f+2&7 damage when the opponent has low elixir&7", "&7- &fType <##7A0C1E>B", "&7 Deal &f+2&7 damage when the opponent has high elixir&7", "&7- &fType <##7A0C1E>AB", "&7 Deal &f+1.5&7 damage to living entities&7", "&7- &fType <##7A0C1E>RH", "&7 Deal more damage to enemies offhanding items&7", ""));
                    Gui.set(gui, 22, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                }
                if (D.skill(p, "wrath.skill.lifeblood")) {
                    Gui.set(gui, 33, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##FF0048>ʟɪғᴇʙʟᴏᴏᴅ", "&8&oChannels the user's blood into their elixir,", "&8&oallowing them to access a nearly endless", "&8&osupply of elixir while their life slowly drains.", "", "&7- &fBase Technique", "&7 While active, the user's elixir becomes directly&7", "&7 proportional to their health. Any elixir loss", "&7 from abilities during this state is ignored.", "&7 Natural regeneration is disabled in this state.", "&7 The user takes true damage over time.", "&8Cooldown: &a⌛ 45s", "&8Cost: <##2BBBE0>🧪 15", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                    Gui.set(gui, 32, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 15, Items.named(Material.BOOK, "<##FF2323>&l‹&f※<##FF2323>&l› <##860000>&lʙ<##8D0004>&lʟ<##940007>&lᴏ<##9A000B>&lᴏ<##A1000E>&lᴅ <##AF0016>&lᴍ<##B60019>&lᴀ<##BD001D>&lɴ<##C30020>&lɪ<##CA0024>&lᴘ<##D10027>&lᴜ<##D8002B>&lʟ<##DF002F>&lᴀ<##E60032>&lᴛ<##EC0036>&lɪ<##F30039>&lᴏ<##FA003D>&lɴ"));
                    Wm.lore(gui, 15, "&8&oThis terminal technique is known for both its", "&8&oraw power and hightened senses.", "&8&oAllows the user to manipulate the blood- and feelings-", "&8&oof those it is used on.", "", "&cRequires &b&l‹&fᴛ&b&l› <##FF0048>ʟɪғᴇʙʟᴏᴏᴅ", "&cRequires <##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##7A0C1E>ᴄʀɪᴍsᴏɴ ᴄᴇʟʟs", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 100", "", "&cWarning: Purchasing does not grant every technique", "&c in a Terminal Technique's category!", "&cWarning: Terminal techniques require Laderite Crystals!", "");
                }
                if (D.skill(p, "wrath.skill.onslaught")) {
                    Gui.set(gui, 30, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    if (D.enabled(p, "wrath.skill.onslaught")) {
                        Gui.set(gui, 29, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##732E28>ᴏɴsʟᴀᴜɢʜᴛ", "&8&oThe constant attacking fuels the attacker", "&8&ointo a powerful frenzy.", "", "&7- &fOnrush &6&lATK+RMB", "&7 Attacking a player with a heavy weapon", "&7 causes you to gain heightened attack speed for &f7.5s&7. &a⌛ 35s&7, <##2BBBE0>🧪 15", "&7- &fForay &6&lSHIFT+RMB", "&7 Launch yourself forward, pushing nearby entities in your", "&7 movement direction and dealing damage on impact, &a⌛ 8s&7, <##2BBBE0>🧪 35", "&7Tool: &fHeavy Weapons", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                    } else {
                        Gui.set(gui, 29, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##732E28>ᴏɴsʟᴀᴜɢʜᴛ", "&8&oThe constant attacking fuels the attacker", "&8&ointo a powerful frenzy.", "", "&7- &fOnrush &6&lATK+RMB", "&7 Attacking a player with a heavy weapon", "&7 causes you to gain heightened attack speed for &f7.5s&7. &a⌛ 35s&7, <##2BBBE0>🧪 15", "&7- &fForay &6&lSHIFT+RMB", "&7 Launch yourself forward, pushing nearby entities in your", "&7 movement direction and dealing damage on impact, &a⌛ 8s&7, <##2BBBE0>🧪 35", "&7Tool: &fHeavy Weapons", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                    }
                }
                if (D.skill(p, "wrath.skill.bloodmanipulation")) {
                    Gui.set(gui, 14, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 24, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 15, Items.named(Material.ENCHANTED_BOOK, "<##FF2323>&l‹&f※<##FF2323>&l› <##860000>&lʙ<##8D0004>&lʟ<##940007>&lᴏ<##9A000B>&lᴏ<##A1000E>&lᴅ <##AF0016>&lᴍ<##B60019>&lᴀ<##BD001D>&lɴ<##C30020>&lɪ<##CA0024>&lᴘ<##D10027>&lᴜ<##D8002B>&lʟ<##DF002F>&lᴀ<##E60032>&lᴛ<##EC0036>&lɪ<##F30039>&lᴏ<##FA003D>&lɴ"));
                    Wm.lore(gui, 15, "&8&oThis terminal technique is known for both its", "&8&oraw power and hightened senses.", "&8&oAllows the user to manipulate the blood- and feelings-", "&8&oof those it is used on.", "", "&cRequires &b&l‹&fᴛ&b&l› <##FF0048>ʟɪғᴇʙʟᴏᴏᴅ", "&cRequires <##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##7A0C1E>ᴄʀɪᴍsᴏɴ ᴄᴇʟʟs", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴠɪᴇᴡ", "");
                }
            }
        }
        p.openInventory(gui);
    }

    /** on inventory click (line 46) */
    @EventHandler
    public void click1(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!Gui.is(top, "<##FF1F1F>Blood Manipulation")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != top) return;
        int slot = e.getSlot();
        e.setCancelled(true);
        if (slot == 4) {
            p.closeInventory();
            Sched.later(1, () -> {
                WrathMenu.menu(p, 3);
                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
            });
        }
    }

    /** on inventory click (line 56) */
    @EventHandler
    public void click2(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!Gui.is(top, "<##FF1F1F>Rivers of Resentment")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != top) return;
        int slot = e.getSlot();
        e.setCancelled(true);
        if (slot == 4) {
            p.closeInventory();
            Sched.later(1, () -> {
                WrathMenu.menu(p, 2);
                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
            });
        }
    }

    /** on inventory click (line 226) */
    @EventHandler
    public void click3(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!Gui.is(top, "<##FF1F1F>Wrath")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != top) return;
        int slot = e.getSlot();
        e.setCancelled(true);
        if ((slot >= 0 && slot <= 8)) {
            if (D.skill(p, "wrath.path.indignation")) {
                p.closeInventory();
                Sched.later(1, () -> {
                    WrathMenu.menu(p, 2);
                    Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                });
            } else if (D.skill(p, "wrath.path.passion")) {
                p.closeInventory();
                Sched.later(1, () -> {
                    WrathMenu.menu(p, 3);
                    Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                });
            } else {
                Fx.soundTo("block.anvil.land", 0.3, 1, p);
                Txt.send(p, "<##FF0000>You must first unlock a &ePath");
            }
        }
        if ((slot >= 45 && slot <= 53)) {
            if (!Items.is(top.getItem(4), Material.ARROW)) {
                p.closeInventory();
                Sched.later(1, () -> {
                    WrathMenu.menu(p, 1);
                    Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                });
            }
        }
        if (slot == 42) {
            if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&f↑&e&l› <##FF5050>sᴛʀᴇɴɢᴛʜ sɪᴘʜᴏɴ")) {
                if (Vars.gt("points::" + D.u(p), 9)) {
                    if (!D.skill(p, "wrath.upgrade.powergrab")) {
                        Vars.sub("points::" + D.u(p), 10);
                        Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e10⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                        Vars.listAdd("skills::" + D.u(p), "wrath.upgrade.powergrab");
                        p.closeInventory();
                        Sched.later(1, () -> {
                            Fx.sound("entity.player.levelup", 1, 1, p);
                            WrathMenu.menu(p, 1);
                        });
                    }
                } else {
                    Fx.soundTo("block.anvil.land", 0.3, 1, p);
                    Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                }
            }
        }
        if (slot == 22) {
            if (Wm.nameIs(e.getCurrentItem(), "<##FFB000>&l‹&fᴇ<##FFB000>&l› &eᴏғғᴇɴsɪᴠᴇ ᴇɴɢᴀɢᴇᴍᴇɴᴛ")) {
                if (!D.skill(p, "wrath.skill.offensiveengagement")) {
                    if (Vars.gt("points::" + D.u(p), 19)) {
                        Vars.sub("points::" + D.u(p), 20);
                        Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e20⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                        Vars.listAdd("skills::" + D.u(p), "wrath.skill.offensiveengagement");
                        Vars.listRemove("enabled::" + D.u(p), "wrath.offensiveengagement");
                        Vars.listAdd("enabled::" + D.u(p), "wrath.offensiveengagement");
                        p.closeInventory();
                        Sched.later(1, () -> {
                            Fx.sound("entity.player.levelup", 1, 1, p);
                            WrathMenu.menu(p, 1);
                        });
                    } else {
                        Fx.soundTo("block.anvil.land", 0.3, 1, p);
                        Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                    }
                } else {
                    if (D.enabled(p, "wrath.offensiveengagement")) {
                        Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                        Vars.listRemove("enabled::" + D.u(p), "wrath.offensiveengagement");
                    } else {
                        Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                        Vars.listRemove("enabled::" + D.u(p), "wrath.offensiveengagement");
                        Vars.listAdd("enabled::" + D.u(p), "wrath.offensiveengagement");
                    }
                    Sched.later(1, () -> {
                        WrathMenu.menu(p, 1);
                    });
                }
            }
        }
        if (slot == 20) {
            if (D.skill(p, "wrath.skill.offensiveengagement")) {
                if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&fζ&e&l› <##C32000>ᴘᴀᴛʜ ᴏғ ᴘᴀssɪᴏɴ")) {
                    if (!D.skill(p, "wrath.path.indignation")) {
                        if (!D.skill(p, "wrath.path.passion")) {
                            if (Vars.gt("points::" + D.u(p), 49)) {
                                Vars.sub("points::" + D.u(p), 50);
                                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                                Vars.listAdd("skills::" + D.u(p), "wrath.path.passion");
                                p.closeInventory();
                                Sched.later(1, () -> {
                                    Fx.sound("entity.player.levelup", 1, 1, p);
                                    Fx.sound("item.totem.use", 1, 0.7, p);
                                    WrathMenu.menu(p, 1);
                                });
                            } else {
                                Fx.soundTo("block.anvil.land", 0.3, 1, p);
                                Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                            }
                        }
                    } else {
                        if (Vars.gt("points::" + D.u(p), 49)) {
                            Vars.sub("points::" + D.u(p), 50);
                            Txt.send(p, "<##A1FFFF>You swapped to the " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listRemove("skills::" + D.u(p), "wrath.path.indignation");
                            Vars.listRemove("skills::" + D.u(p), "wrath.skill.miserymirror");
                            Vars.listRemove("skills::" + D.u(p), "wrath.skill.crimsonscale");
                            Vars.listRemove("skills::" + D.u(p), "wrath.skill.slashingrebound");
                            Vars.listRemove("skills::" + D.u(p), "wrath.skill.lethalspite");
                            Vars.listRemove("skills::" + D.u(p), "wrath.skill.ichor");
                            Vars.listRemove("skills::" + D.u(p), "wrath.skill.riversofresentment");
                            Vars.deleteList("technique::" + D.u(p));
                            Vars.listAdd("skills::" + D.u(p), "wrath.path.passion");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                Fx.sound("item.totem.use", 1, 0.7, p);
                                WrathMenu.menu(p, 1);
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
            if (D.skill(p, "wrath.skill.offensiveengagement")) {
                if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&fζ&e&l› <##6E1F46>ᴘᴀᴛʜ ᴏғ ɪɴᴅɪɢɴᴀᴛɪᴏɴ")) {
                    if (!D.skill(p, "wrath.path.passion")) {
                        if (!D.skill(p, "wrath.path.indignation")) {
                            if (Vars.gt("points::" + D.u(p), 49)) {
                                Vars.sub("points::" + D.u(p), 50);
                                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                                Vars.listAdd("skills::" + D.u(p), "wrath.path.indignation");
                                Vars.listRemove("enabled::" + D.u(p), "wrath.retribution");
                                Vars.listAdd("enabled::" + D.u(p), "wrath.retribution");
                                p.closeInventory();
                                Sched.later(1, () -> {
                                    Fx.sound("entity.player.levelup", 1, 1, p);
                                    Fx.sound("item.totem.use", 1, 0.7, p);
                                    WrathMenu.menu(p, 1);
                                });
                            } else {
                                Fx.soundTo("block.anvil.land", 0.3, 1, p);
                                Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                            }
                        } else {
                            if (D.enabled(p, "wrath.retribution")) {
                                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                                Vars.listRemove("enabled::" + D.u(p), "wrath.retribution");
                            } else {
                                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                                Vars.listRemove("enabled::" + D.u(p), "wrath.retribution");
                                Vars.listAdd("enabled::" + D.u(p), "wrath.retribution");
                            }
                            Sched.later(1, () -> {
                                WrathMenu.menu(p, 1);
                            });
                        }
                    } else {
                        if (Vars.gt("points::" + D.u(p), 49)) {
                            Vars.sub("points::" + D.u(p), 50);
                            Txt.send(p, "<##A1FFFF>You swapped to the " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listRemove("skills::" + D.u(p), "wrath.path.passion");
                            Vars.listRemove("skills::" + D.u(p), "wrath.skill.vendetta");
                            Vars.listRemove("skills::" + D.u(p), "wrath.skill.lacerate");
                            Vars.listRemove("skills::" + D.u(p), "wrath.skill.lifeblood");
                            Vars.listRemove("skills::" + D.u(p), "wrath.skill.crimsoncells");
                            Vars.listRemove("skills::" + D.u(p), "wrath.skill.onslaught");
                            Vars.listRemove("skills::" + D.u(p), "wrath.skill.bloodmanipulation");
                            Vars.deleteList("technique::" + D.u(p));
                            Vars.listAdd("skills::" + D.u(p), "wrath.path.indignation");
                            Vars.listRemove("enabled::" + D.u(p), "wrath.retribution");
                            Vars.listAdd("enabled::" + D.u(p), "wrath.retribution");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                Fx.sound("item.totem.use", 1, 0.7, p);
                                WrathMenu.menu(p, 1);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    }
                }
            }
        }
        if (slot == 18) {
            if (D.skill(p, "wrath.skill.offensiveengagement")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##9B1E1E>ʟᴀᴄᴇʀᴀᴛᴇ")) {
                    if (D.skill(p, "wrath.path.passion")) {
                        if (!D.skill(p, "wrath.skill.lacerate")) {
                            if (Vars.gt("points::" + D.u(p), 34)) {
                                Vars.sub("points::" + D.u(p), 35);
                                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e35⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                                Vars.listAdd("skills::" + D.u(p), "wrath.skill.lacerate");
                                p.closeInventory();
                                Sched.later(1, () -> {
                                    Fx.sound("entity.player.levelup", 1, 1, p);
                                    WrathMenu.menu(p, 1);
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
        }
        if (slot == 26) {
            if (D.skill(p, "wrath.skill.offensiveengagement")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##EC5B5B>ᴍɪʀʀᴏʀ ᴏғ ᴍɪsᴇʀʏ")) {
                    if (D.skill(p, "wrath.path.indignation")) {
                        if (!D.skill(p, "wrath.skill.miserymirror")) {
                            if (Vars.gt("points::" + D.u(p), 34)) {
                                Vars.sub("points::" + D.u(p), 35);
                                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e35⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                                Vars.listAdd("skills::" + D.u(p), "wrath.skill.miserymirror");
                                p.closeInventory();
                                Sched.later(1, () -> {
                                    Fx.sound("entity.player.levelup", 1, 1, p);
                                    WrathMenu.menu(p, 1);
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
        }
        if (slot == 31) {
            if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##674D4D>ᴠᴇɴᴅᴇᴛᴛᴀ")) {
                if (D.skill(p, "wrath.path.passion")) {
                    if (!D.skill(p, "wrath.skill.vendetta")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "wrath.skill.vendetta");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                WrathMenu.menu(p, 3);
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
        if (slot == 33) {
            if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##FF0048>ʟɪғᴇʙʟᴏᴏᴅ")) {
                if (D.skill(p, "wrath.skill.vendetta")) {
                    if (!D.skill(p, "wrath.skill.lifeblood")) {
                        if (Vars.gt("points::" + D.u(p), 39)) {
                            Vars.sub("points::" + D.u(p), 40);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e40⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "wrath.skill.lifeblood");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                WrathMenu.menu(p, 3);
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
        if (slot == 13) {
            if (Wm.nameIs(e.getCurrentItem(), "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##7A0C1E>ᴄʀɪᴍsᴏɴ ᴄᴇʟʟs")) {
                if (D.skill(p, "wrath.skill.vendetta")) {
                    if (!D.skill(p, "wrath.skill.crimsoncells")) {
                        if (Vars.gt("points::" + D.u(p), 19)) {
                            Vars.sub("points::" + D.u(p), 20);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e40⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "wrath.skill.crimsoncells");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                WrathMenu.menu(p, 3);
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
            if (D.skill(p, "wrath.skill.vendetta")) {
                if (Wm.nameIs(e.getCurrentItem(), "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##732E28>ᴏɴsʟᴀᴜɢʜᴛ")) {
                    if (!D.skill(p, "wrath.skill.onslaught")) {
                        if (Vars.gt("points::" + D.u(p), 34)) {
                            Vars.sub("points::" + D.u(p), 35);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e35⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "wrath.skill.onslaught");
                            Vars.listRemove("enabled::" + D.u(p), "wrath.skill.onslaught");
                            Vars.listAdd("enabled::" + D.u(p), "wrath.skill.onslaught");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                WrathMenu.menu(p, 3);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        if (D.enabled(p, "wrath.skill.onslaught")) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("enabled::" + D.u(p), "wrath.skill.onslaught");
                        } else {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("enabled::" + D.u(p), "wrath.skill.onslaught");
                            Vars.listAdd("enabled::" + D.u(p), "wrath.skill.onslaught");
                        }
                        Sched.later(1, () -> {
                            WrathMenu.menu(p, 3);
                        });
                    }
                }
            }
        }
        if (slot == 15) {
            if (D.skill(p, "wrath.skill.crimsoncells")) {
                if (D.skill(p, "wrath.skill.lifeblood")) {
                    if (Wm.nameIs(e.getCurrentItem(), "<##FF2323>&l‹&f※<##FF2323>&l› <##860000>&lʙ<##8D0004>&lʟ<##940007>&lᴏ<##9A000B>&lᴏ<##A1000E>&lᴅ <##AF0016>&lᴍ<##B60019>&lᴀ<##BD001D>&lɴ<##C30020>&lɪ<##CA0024>&lᴘ<##D10027>&lᴜ<##D8002B>&lʟ<##DF002F>&lᴀ<##E60032>&lᴛ<##EC0036>&lɪ<##F30039>&lᴏ<##FA003D>&lɴ")) {
                        if (!D.skill(p, "wrath.skill.bloodmanipulation")) {
                            if (Vars.gt("points::" + D.u(p), 99)) {
                                Vars.sub("points::" + D.u(p), 100);
                                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e100⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                                Vars.listAdd("skills::" + D.u(p), "wrath.skill.bloodmanipulation");
                                p.closeInventory();
                                Sched.later(1, () -> {
                                    Fx.sound("entity.player.levelup", 1, 1, p);
                                    Fx.sound("entity.player.levelup", 1, 0.5, p);
                                    Fx.sound("item.totem.use", 1, 0.9, p);
                                    Fx.sound("ui.toast.challenge_complete", 1, 1, p);
                                    WrathMenu.menu(p, 3);
                                });
                            } else {
                                Fx.soundTo("block.anvil.land", 0.3, 1, p);
                                Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                            }
                        } else {
                            if (!D.enabled(p, "wrath.skill.bloodmanipulation")) {
                                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                                p.closeInventory();
                                Sched.later(1, () -> {
                                    WrathMenu.ultimate(p);
                                });
                            }
                        }
                    }
                }
            }
        }
        if (slot == 31) {
            if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##BF0000>ᴄʀɪᴍsᴏɴ sᴄᴀʟᴇ")) {
                if (D.skill(p, "wrath.skill.miserymirror")) {
                    if (!D.skill(p, "wrath.skill.crimsonscale")) {
                        if (Vars.gt("points::" + D.u(p), 34)) {
                            Vars.sub("points::" + D.u(p), 35);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e35⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "wrath.skill.crimsonscale");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                WrathMenu.menu(p, 2);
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
        if (slot == 29) {
            if (Wm.nameIs(e.getCurrentItem(), "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FF1F00>sʟᴀsʜɪɴɢ ʀᴇʙᴏᴜɴᴅ")) {
                if (D.skill(p, "wrath.skill.crimsonscale")) {
                    if (!D.skill(p, "wrath.skill.slashingrebound")) {
                        if (Vars.gt("points::" + D.u(p), 44)) {
                            Vars.sub("points::" + D.u(p), 45);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e45⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "wrath.skill.slashingrebound");
                            Vars.listRemove("enabled::" + D.u(p), "wrath.skill.slashingrebound");
                            Vars.listAdd("enabled::" + D.u(p), "wrath.skill.slashingrebound");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                WrathMenu.menu(p, 2);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        if (D.enabled(p, "wrath.skill.slashingrebound")) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("enabled::" + D.u(p), "wrath.skill.slashingrebound");
                        } else {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("enabled::" + D.u(p), "wrath.skill.slashingrebound");
                            Vars.listAdd("enabled::" + D.u(p), "wrath.skill.slashingrebound");
                        }
                        Sched.later(1, () -> {
                            WrathMenu.menu(p, 2);
                        });
                    }
                }
            }
        }
        if (slot == 13) {
            if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##BC4848>ʟᴇᴛʜᴀʟ sᴘɪᴛᴇ")) {
                if (D.skill(p, "wrath.skill.crimsonscale")) {
                    if (!D.skill(p, "wrath.skill.lethalspite")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "wrath.skill.lethalspite");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                WrathMenu.menu(p, 2);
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
        if (slot == 15) {
            if (Wm.nameIs(e.getCurrentItem(), "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##FFBA00>ɪᴄʜᴏʀ ᴄᴏɴᴠᴇʀsɪᴏɴ")) {
                if (D.skill(p, "wrath.skill.lethalspite")) {
                    if (!D.skill(p, "wrath.skill.ichor")) {
                        if (Vars.gt("points::" + D.u(p), 39)) {
                            Vars.sub("points::" + D.u(p), 40);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e40⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "wrath.skill.ichor");
                            Vars.listRemove("enabled::" + D.u(p), "wrath.skill.ichor");
                            Vars.listAdd("enabled::" + D.u(p), "wrath.skill.ichor");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                WrathMenu.menu(p, 2);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        if (D.enabled(p, "wrath.skill.ichor")) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("enabled::" + D.u(p), "wrath.skill.ichor");
                        } else {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("enabled::" + D.u(p), "wrath.skill.ichor");
                            Vars.listAdd("enabled::" + D.u(p), "wrath.skill.ichor");
                        }
                        Sched.later(1, () -> {
                            WrathMenu.menu(p, 2);
                        });
                    }
                }
            }
        }
        if (slot == 11) {
            if (D.skill(p, "wrath.skill.lethalspite")) {
                if (Wm.nameIs(e.getCurrentItem(), "<##FF2323>&l‹&f※<##FF2323>&l› <##FF7200>&lʀ<##F56E04>&lɪ<##EB6A09>&lᴠ<##E1660D>&lᴇ<##D86212>&lʀ<##CE5D16>&ls <##BA551F>&lᴏ<##B05123>&lғ <##9D492C>&lʀ<##934531>&lᴇ<##894135>&ls<##7F3D39>&lᴇ<##75393E>&lɴ<##6B3442>&lᴛ<##623047>&lᴍ<##582C4B>&lᴇ<##4E2850>&lɴ<##442454>&lᴛ")) {
                    if (!D.skill(p, "wrath.skill.riversofresentment")) {
                        if (Vars.gt("points::" + D.u(p), 99)) {
                            Vars.sub("points::" + D.u(p), 100);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e100⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "wrath.skill.riversofresentment");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                Fx.sound("entity.player.levelup", 1, 0.5, p);
                                Fx.sound("item.totem.use", 1, 0.9, p);
                                Fx.sound("ui.toast.challenge_complete", 1, 1, p);
                                WrathMenu.menu(p, 2);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                        p.closeInventory();
                        Sched.later(1, () -> {
                            WrathMenu.ultimate1(p);
                        });
                    }
                }
            }
        }
    }
}
