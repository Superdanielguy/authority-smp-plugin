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


/** Menus of sky.sk (generated from the script by sk2java.py, then checked by hand). */
public final class SkyMenu implements Listener {

    /** menuSky (line 28) */
    public static void menu(Player p, int n) {
        Inventory gui = Gui.create("&fSky", 6, "&fSky");
        Gui.fill(gui, 45, 53, Items.named(Material.BLACK_STAINED_GLASS_PANE, "&8vvv Previous Page vvv"));
        Gui.fill(gui, 0, 8, Items.named(Material.BLACK_STAINED_GLASS_PANE, "&8^^^ Next Page ^^^"));
        if (n == 1) {
            Gui.set(gui, 45, Items.named(Material.SUNFLOWER, "&e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀ Skill Points"));
            Gui.set(gui, 4, Items.named(Material.ARROW, "&eNext Page"));
            Gui.set(gui, 13, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 18, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 19, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 20, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 22, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##F1F1F1>ʙɪʟʟᴏᴡ", "&8&oThe user compacts air into a current", "&8&oof upward velocity, causing a boost of momentum.", "", "&7- &fBase Technique", "&7 Pushes you upwards. This effect increases&7", "&7 depending on your momentum, <##2BBBE0>🧪 10", "&8Cooldown: &a⌛ 0.5 sec", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 35", ""));
            Gui.set(gui, 23, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 24, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 29, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 31, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 38, Items.named(Material.BOOK, "&e&l‹&f↑&e&l› &fᴡɪɴᴅ ᴍᴀɴɪᴘᴜʟᴀᴛɪᴏɴ", "&8&oAllows advanced control over air.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Wind Cushion: &eT2", "&7 Take &f85%&7 less damage from falls", "&7 on common ground. Additionally, your", "&7 safe fall distance is increased.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Lightened Load: &7After technique", "&7 activation, gain speed 2 for &f4s&7.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Sky Charged: &eT2", "&7 You have lowered gravity while the", "&7 wind charged effect is active.", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 25", ""));
            Gui.set(gui, 39, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 40, Items.named(Material.ENCHANTED_BOOK, "<##F8F6F0>💹&f ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##F8F6F0>&lsᴋʏ", "&8&oAllows quick movement and agility,", "&8&owhile maintaining distance and damage.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Wind Cushion: &7Take &f75%&7 less damage", "&7 from falls on common ground.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Overcharge: &7You are able to", "&7 charge your bows more than normal.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Sky Charged: &7You can double jump", "&7 while you have the &fWind Charged&7 effect.", "&7 Additionally, you take no fall damage with it.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Fresh Air: &7Move faster", "&7 while at high elevation.", ""));
            if (D.skill(p, "sky.skill.billow")) {
                Gui.set(gui, 31, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 22, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##F1F1F1>ʙɪʟʟᴏᴡ", "&8&oThe user compacts air into a current", "&8&oof upward velocity, causing a boost of momentum.", "", "&7- &fBase Technique &e2x", "&7 Pushes you upwards. This effect increases&7", "&7 depending on your momentum.", "&7 Recharges when on the ground, <##2BBBE0>🧪 10", "&8Cooldown: &a⌛ 0.5 sec", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                // the link up to page 2 lights once Aspirus (its first skill) is bought, not with Billow
                if (D.skill(p, "sky.skill.aspirus")) Gui.set(gui, 13, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 24, Items.named(Material.BOOK, "&e&l‹&f↑&e&l› &fᴡɪɴᴅ ᴘʀᴇsᴇʀᴠᴀᴛɪᴏɴ", "&8&oAllows the user to preserve elixir", "&8&owhen in their natural area, the sky.", "", "&b&l‹&fᴛ&b&l› <##F1F1F1>ʙɪʟʟᴏᴡ &eT2", "&7 Adds an extra jump. Additionally,", "&7 the 2nd and 3rd jumps do not consume elixir.", "&7 This upgrade only applies at y > 60.", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 50", ""));
                if (D.skill(p, "sky.skill.windpreservation")) {
                    Gui.set(gui, 23, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 24, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&f↑&e&l› &fᴡɪɴᴅ ᴘʀᴇsᴇʀᴠᴀᴛɪᴏɴ", "&8&oAllows the user to preserve elixir", "&8&owhen in their natural area, the sky.", "", "&b&l‹&fᴛ&b&l› <##F1F1F1>ʙɪʟʟᴏᴡ &eT2", "&7 Adds an extra jump. Additionally,", "&7 the 2nd and 3rd jumps do not consume elixir.", "&7 This upgrade only applies at y > 60.", ""));
                }
            }
            if (D.skill(p, "sky.skill.windmanipulation")) {
                Gui.set(gui, 38, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&f↑&e&l› &fᴡɪɴᴅ ᴍᴀɴɪᴘᴜʟᴀᴛɪᴏɴ", "&8&oAllows advanced control over air.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Wind Cushion: &eT2", "&7 Take &f85%&7 less damage from falls", "&7 on common ground. Additionally, your", "&7 safe fall distance is increased.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Lightened Load: &7After technique", "&7 activation, gain speed 2 for &f4s&7.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Sky Charged: &eT2", "&7 You have lowered gravity while the", "&7 wind charged effect is active.", ""));
                Gui.set(gui, 39, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 20, Items.named(Material.BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##C7EFFF>ᴡʜɪʀʟᴡɪɴᴅ", "&8&oAllows the user to precisely control wind", "&8&oin order to create slashes at incredible speed.", "", "&7- &fSkyslash &6&lLMB", "&7 Creates a slash of air that deals damage, &a⌛ 1s&7, <##2BBBE0>🧪 10", "&7- &fSwirl &6&lRMB", "&7 Create a slash of air around you, dealing", "&7 more damage when more enemies are nearby, &a⌛ 7s&7, <##2BBBE0>🧪 15", "&7Tool: &fEmpty Hand", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
                if (D.skill(p, "sky.skill.whirlwind")) {
                    Gui.set(gui, 29, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    if (D.enabled(p, "sky.skill.whirlwind")) {
                        Gui.set(gui, 20, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##C7EFFF>ᴡʜɪʀʟᴡɪɴᴅ", "&8&oAllows the user to precisely control wind", "&8&oin order to create slashes at incredible speed.", "", "&7- &fSkyslash &6&lLMB", "&7 Creates a slash of air that deals damage, &a⌛ 1s&7, <##2BBBE0>🧪 10", "&7- &fSwirl &6&lRMB", "&7 Create a slash of air around you, dealing", "&7 more damage when more enemies are nearby, &a⌛ 7s&7, <##2BBBE0>🧪 15", "&7Tool: &fEmpty Hand", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                    } else {
                        Gui.set(gui, 20, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##C7EFFF>ᴡʜɪʀʟᴡɪɴᴅ", "&8&oAllows the user to precisely control wind", "&8&oin order to create slashes at incredible speed.", "", "&7- &fSkyslash &6&lLMB", "&7 Creates a slash of air that deals damage, &a⌛ 1s&7, <##2BBBE0>🧪 10", "&7- &fSwirl &6&lRMB", "&7 Create a slash of air around you, dealing", "&7 more damage when more enemies are nearby, &a⌛ 7s&7, <##2BBBE0>🧪 15", "&7Tool: &fEmpty Hand", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                    }
                    Gui.set(gui, 18, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##FFFFFF>sᴛʀᴀғᴇ", "&8&oAllows the user to strafe.", "", "&7- &fBase Technique", "&7 Boost in your movement direction. The cooldown&7", "&7 of this ability lowers when on solid ground.", "&8Cooldown: &a⌛ 7s", "&8Cost: <##2BBBE0>🧪 12", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 40", ""));
                    if (D.skill(p, "sky.skill.strafe")) {
                        Gui.set(gui, 19, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                        Gui.set(gui, 18, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##FFFFFF>sᴛʀᴀғᴇ", "&8&oAllows the user to strafe.", "", "&7- &fBase Technique", "&7 Boost in your movement direction. The cooldown&7", "&7 of this ability lowers when on solid ground.", "&8Cooldown: &a⌛ 7s", "&8Cost: <##2BBBE0>🧪 12", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                    }
                }
            }
        }
        if (n == 2) {
            Gui.set(gui, 11, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 15, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 20, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 24, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 29, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 30, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 32, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 31, Items.named(Material.BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› &fᴀsᴘɪʀᴜs", "&8&oAllows the user to used compressed wind to", "&8&ocreate a strong pushing or pulling force.", "", "&7- &fExhale &6&lLMB", "&7 Create a windstream that pushes out.&7", "&7- &fInhale &6&lRMB", "&7 Create a windstream that pulls in.&7", "&8Cooldown: &a⌛ 12s", "&8Cost: <##2BBBE0>🧪 20", "&7Tool: &fFeather &7(Consumes)", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
            Gui.set(gui, 33, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 40, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            if (D.skill(p, "sky.skill.aspirus")) {
                Gui.set(gui, 40, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                if (D.enabled(p, "sky.skill.aspirus")) {
                    Gui.set(gui, 31, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› &fᴀsᴘɪʀᴜs", "&8&oAllows the user to used compressed wind to", "&8&ocreate a strong pushing or pulling force.", "", "&7- &fExhale &6&lLMB", "&7 Create a windstream that pushes out.&7", "&7- &fInhale &6&lRMB", "&7 Create a windstream that pulls in.&7", "&8Cooldown: &a⌛ 12s", "&8Cost: <##2BBBE0>🧪 20", "&7Tool: &fFeather &7(Consumes)", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                } else {
                    Gui.set(gui, 31, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› &fᴀsᴘɪʀᴜs", "&8&oAllows the user to used compressed wind to", "&8&ocreate a strong pushing or pulling force.", "", "&7- &fExhale &6&lLMB", "&7 Create a windstream that pushes out.&7", "&7- &fInhale &6&lRMB", "&7 Create a windstream that pulls in.&7", "&8Cooldown: &a⌛ 12s", "&8Cost: <##2BBBE0>🧪 20", "&7Tool: &fFeather &7(Consumes)", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                }
                Gui.set(gui, 33, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##C7EFF3>ᴘᴀᴛʜ ᴏғ ʟɪɢʜᴛɴɪɴɢ", "&8&oThe path that lets the user manipulate", "&8&othe sky's most powerful energy.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &bVolt Absorber: &7During thunderstorms, you", "&7 gain haste. You are also immune to lightning.&7", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##8EE4F5>Static Shock: &7Every &f3rd&7 critical hit", "&7 in a row shocks and briefly stuns the target.", "", "&b&l‹&fᴛ&b&l› <##8EE4F5>sʜᴏᴄᴋᴡᴀᴠᴇ", "&7 Creates electric tendrils that run from", "&7 nearby players. This effect deals heavy damage", "&7 and has a &f75%&7 chance to stun.", "&8Cooldown: &a⌛ 16s", "&8Cost: <##2BBBE0>🧪 20", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 50", "", "&cWarning: 2 Paths cannot be unlocked at once!", ""));
                Gui.set(gui, 29, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##E3E3E3>ᴘᴀᴛʜ ᴏғ ᴡɪɴᴅ", "&8&oThe path that lets the user control and", "&8&ocoordinate powerful wind currents.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Wind Cushion: &eT3", "&7 Reduces fall damage by 100%.&7", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Wind Barrier: &7Has a 50%", "&7 chance to block incoming projectiles.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Swift Strikes: &7Gain extra", "&7 attack speed when holding most weapons.", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 50", "", "&cWarning: 2 Paths cannot be unlocked at once!", ""));
                if (D.skill(p, "sky.path.wind")) {
                    Gui.set(gui, 30, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 29, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&fζ&e&l› <##E3E3E3>ᴘᴀᴛʜ ᴏғ ᴡɪɴᴅ", "&8&oThe path that lets the user control and", "&8&ocoordinate powerful wind currents.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Wind Cushion: &eT3", "&7 Reduces fall damage by 100%.&7", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Wind Barrier: &7Has a 50%", "&7 chance to block incoming projectiles.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Swift Strikes: &7Gain extra", "&7 attack speed when holding most weapons.", ""));
                    Gui.set(gui, 11, Items.named(Material.BOOK, "<##BFE8FF>&l‹&f※<##BFE8FF>&l› <##FFE9A8>&ls<##FFECB4>&lᴇ<##FFEFC1>&lʀ<##FFF2CD>&lᴀ<##FFF6DA>&lᴘ<##FFF9E6>&lʜ<##FFFCF3>&lɪ<##FFFFFF>&lᴄ <##F6FCFF>&lᴅ<##EDF8FF>&lᴇ<##E4F5FF>&ls<##DAF2FF>&lᴄ<##D1EFFF>&lᴇ<##C8EBFF>&lɴ<##BFE8FF>&lᴛ"));
                    Wm.lore(gui, 11, SkyUlt.seraphLore(false).toArray(new String[0]));
                    if (D.skill(p, "sky.skill.seraphicdescent")) {
                        Gui.set(gui, 20, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                        Gui.set(gui, 11, Items.named(Material.ENCHANTED_BOOK, "<##BFE8FF>&l‹&f※<##BFE8FF>&l› <##FFE9A8>&ls<##FFECB4>&lᴇ<##FFEFC1>&lʀ<##FFF2CD>&lᴀ<##FFF6DA>&lᴘ<##FFF9E6>&lʜ<##FFFCF3>&lɪ<##FFFFFF>&lᴄ <##F6FCFF>&lᴅ<##EDF8FF>&lᴇ<##E4F5FF>&ls<##DAF2FF>&lᴄ<##D1EFFF>&lᴇ<##C8EBFF>&lɴ<##BFE8FF>&lᴛ"));
                        Wm.lore(gui, 11, SkyUlt.seraphLore(true).toArray(new String[0]));
                    }
                    Gui.set(gui, 33, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##C7EFF3>ᴘᴀᴛʜ ᴏғ ʟɪɢʜᴛɴɪɴɢ", "&8&oThe path that lets the user manipulate", "&8&othe sky's most powerful energy.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &bVolt Absorber: &7During thunderstorms, you", "&7 gain haste. You are also immune to lightning.&7", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##8EE4F5>Static Shock: &7Every &f3rd&7 critical hit", "&7 in a row shocks and briefly stuns the target.", "", "&b&l‹&fᴛ&b&l› <##8EE4F5>sʜᴏᴄᴋᴡᴀᴠᴇ", "&7 Creates electric tendrils that run from", "&7 nearby players. This effect deals heavy damage", "&7 and has a &f75%&7 chance to stun.", "&8Cooldown: &a⌛ 16s", "&8Cost: <##2BBBE0>🧪 20", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ sᴡᴀᴘ", "&8Cost: &e⌀ 50", "", "&cWarning: Swapping deletes your current path", "&c and its skills!", ""));
                } else if (D.skill(p, "sky.path.lightning")) {
                    Gui.set(gui, 32, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 29, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##E3E3E3>ᴘᴀᴛʜ ᴏғ ᴡɪɴᴅ", "&8&oThe path that lets the user control and", "&8&ocoordinate powerful wind currents.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Wind Cushion: &eT3", "&7 Reduces fall damage by 100%.&7", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Wind Barrier: &7Has a 50%", "&7 chance to block incoming projectiles.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E9E9E9>Swift Strikes: &7Gain extra", "&7 attack speed when holding most weapons.", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 50", "", "&cWarning: Swapping deletes your current path", "&c and its skills!", ""));
                    Gui.set(gui, 15, Items.named(Material.BOOK, "<##FFE02E>&l‹&f※<##FFE02E>&l› <##62D2FF>&ls<##78D8FF>&lᴛ<##8FDFFF>&lᴏ<##A5E5FF>&lʀ<##BCECFF>&lᴍ <##D2F2FF>&ls<##E9F9FF>&lᴏ<##FFFFFF>&lᴠ<##FFFAE3>&lᴇ<##FFF5C7>&lʀ<##FFF0AB>&lᴇ<##FFEC90>&lɪ<##FFE258>&lɢ<##FFDD3C>&lɴ"));
                    Wm.lore(gui, 15, SkyUlt.tempestLore(false).toArray(new String[0]));
                    if (D.skill(p, "sky.skill.judgmenttempest")) {
                        Gui.set(gui, 24, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                        Gui.set(gui, 15, Items.named(Material.ENCHANTED_BOOK, "<##FFE02E>&l‹&f※<##FFE02E>&l› <##62D2FF>&ls<##78D8FF>&lᴛ<##8FDFFF>&lᴏ<##A5E5FF>&lʀ<##BCECFF>&lᴍ <##D2F2FF>&ls<##E9F9FF>&lᴏ<##FFFFFF>&lᴠ<##FFFAE3>&lᴇ<##FFF5C7>&lʀ<##FFF0AB>&lᴇ<##FFEC90>&lɪ<##FFE258>&lɢ<##FFDD3C>&lɴ"));
                        Wm.lore(gui, 15, SkyUlt.tempestLore(true).toArray(new String[0]));
                    }
                    Gui.set(gui, 33, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&fζ&e&l› <##C7EFF3>ᴘᴀᴛʜ ᴏғ ʟɪɢʜᴛɴɪɴɢ", "&8&oThe path that lets the user manipulate", "&8&othe sky's most powerful energy.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› &bVolt Absorber: &7During thunderstorms, you", "&7 gain haste. You are also immune to lightning.&7", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##8EE4F5>Static Shock: &7Every &f3rd&7 critical hit", "&7 in a row shocks and briefly stuns the target.", "", "&b&l‹&fᴛ&b&l› <##8EE4F5>sʜᴏᴄᴋᴡᴀᴠᴇ", "&7 Creates electric tendrils that run from", "&7 nearby players. This effect deals heavy damage", "&7 and has a &f75%&7 chance to stun.", "&8Cooldown: &a⌛ 16s", "&8Cost: <##2BBBE0>🧪 20", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                }
            }
        }
        if (n != 1) {
            Gui.set(gui, 49, Items.named(Material.ARROW, "&eLast Page"));
        }
        Gui.open(p, gui);
    }

    /** on inventory click (line 136) */
    @EventHandler
    public void click1(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!Gui.is(top, "menuSky1")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != top) return;
        int slot = e.getSlot();
        e.setCancelled(true);
    }

    /** on inventory click (line 141) */
    @EventHandler
    public void click2(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!Gui.is(top, "&fSky")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != top) return;
        int slot = e.getSlot();
        e.setCancelled(true);
        if ((slot >= 0 && slot <= 8)) {
            if (D.skill(p, "sky.skill.billow")) {
                Gui.close(p);
                Sched.later(1, () -> {
                    SkyMenu.menu(p, 2);
                    Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                });
            }
        }
        if ((slot >= 45 && slot <= 53)) {
            Gui.close(p);
            Sched.later(1, () -> {
                SkyMenu.menu(p, 1);
                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
            });
        }
        if (slot == 29) {
            if (D.skill(p, "sky.skill.aspirus")) {
                if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&fζ&e&l› <##E3E3E3>ᴘᴀᴛʜ ᴏғ ᴡɪɴᴅ")) {
                    if (!D.skill(p, "sky.path.lightning")) {
                        if (!D.skill(p, "sky.path.wind")) {
                            if (Vars.gt("points::" + D.u(p), 49)) {
                                Vars.sub("points::" + D.u(p), 50);
                                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                                Vars.listAdd("skills::" + D.u(p), "sky.path.wind");
                                Gui.close(p);
                                Sched.later(1, () -> {
                                    Fx.sound("entity.player.levelup", 1, 1, p);
                                    Fx.sound("item.totem.use", 1, 0.7, p);
                                    SkyMenu.menu(p, 2);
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
                            Vars.listRemove("skills::" + D.u(p), "sky.path.lightning");
                            Vars.listRemove("skills::" + D.u(p), "sky.skill.judgmenttempest");
                            Vars.listRemove("skills::" + D.u(p), "sky.skill.seraphicdescent");
                            for (String up : new String[]{SkyUlt.STORM_FLASH, SkyUlt.STORM_TEMPEST, SkyUlt.STORM_BARRAGE, SkyUlt.SERAPH_JUMP, SkyUlt.SERAPH_SMASH, SkyUlt.SERAPH_KING}) Vars.listRemove("skills::" + D.u(p), up);
                            Vars.deleteList("technique::" + D.u(p));
                            Vars.listAdd("skills::" + D.u(p), "sky.path.wind");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                Fx.sound("item.totem.use", 1, 0.7, p);
                                SkyMenu.menu(p, 2);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    }
                }
            }
        }
        if (slot == 33) {
            if (D.skill(p, "sky.skill.aspirus")) {
                if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&fζ&e&l› <##C7EFF3>ᴘᴀᴛʜ ᴏғ ʟɪɢʜᴛɴɪɴɢ")) {
                    if (!D.skill(p, "sky.path.wind")) {
                        if (!D.skill(p, "sky.path.lightning")) {
                            if (Vars.gt("points::" + D.u(p), 49)) {
                                Vars.sub("points::" + D.u(p), 50);
                                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                                Vars.listAdd("skills::" + D.u(p), "sky.path.lightning");
                                Gui.close(p);
                                Core.setBase(p, org.bukkit.attribute.Attribute.ATTACK_SPEED, 4);
                                Sched.later(1, () -> {
                                    Fx.sound("entity.player.levelup", 1, 1, p);
                                    Fx.sound("item.totem.use", 1, 0.7, p);
                                    SkyMenu.menu(p, 2);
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
                    } else {
                        if (Vars.gt("points::" + D.u(p), 49)) {
                            Vars.sub("points::" + D.u(p), 50);
                            Txt.send(p, "<##A1FFFF>You swapped to the " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listRemove("skills::" + D.u(p), "sky.path.wind");
                            Vars.listRemove("skills::" + D.u(p), "sky.skill.judgmenttempest");
                            Vars.listRemove("skills::" + D.u(p), "sky.skill.seraphicdescent");
                            for (String up : new String[]{SkyUlt.STORM_FLASH, SkyUlt.STORM_TEMPEST, SkyUlt.STORM_BARRAGE, SkyUlt.SERAPH_JUMP, SkyUlt.SERAPH_SMASH, SkyUlt.SERAPH_KING}) Vars.listRemove("skills::" + D.u(p), up);
                            Vars.deleteList("technique::" + D.u(p));
                            Vars.listAdd("skills::" + D.u(p), "sky.path.lightning");
                            Gui.close(p);
                            Core.setBase(p, org.bukkit.attribute.Attribute.ATTACK_SPEED, 4);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                Fx.sound("item.totem.use", 1, 0.7, p);
                                SkyMenu.menu(p, 2);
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
            if (D.skill(p, "sky.path.lightning")) {
                if (Wm.nameIs(e.getCurrentItem(), "<##FFE02E>&l‹&f※<##FFE02E>&l› <##62D2FF>&ls<##78D8FF>&lᴛ<##8FDFFF>&lᴏ<##A5E5FF>&lʀ<##BCECFF>&lᴍ <##D2F2FF>&ls<##E9F9FF>&lᴏ<##FFFFFF>&lᴠ<##FFFAE3>&lᴇ<##FFF5C7>&lʀ<##FFF0AB>&lᴇ<##FFEC90>&lɪ<##FFE258>&lɢ<##FFDD3C>&lɴ")) {
                    if (!D.skill(p, "sky.skill.judgmenttempest")) {
                        double sc = SkyUlt.tempestSkillCost();
                        if (Vars.ge("points::" + D.u(p), sc)) {
                            Vars.sub("points::" + D.u(p), sc);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e" + Txt.of(sc) + "⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "sky.skill.judgmenttempest");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                Fx.sound("entity.player.levelup", 1, 0.5, p);
                                Fx.sound("item.totem.use", 1, 0.9, p);
                                Fx.sound("ui.toast.challenge_complete", 1, 1, p);
                                SkyMenu.menu(p, 2);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                        Gui.close(p);
                        Sched.later(1, () -> {
                            SkyUlt.menuTempest(p);
                        });
                    }
                }
            }
        }
        if (slot == 11) {
            if (D.skill(p, "sky.path.wind")) {
                if (Wm.nameIs(e.getCurrentItem(), "<##BFE8FF>&l‹&f※<##BFE8FF>&l› <##FFE9A8>&ls<##FFECB4>&lᴇ<##FFEFC1>&lʀ<##FFF2CD>&lᴀ<##FFF6DA>&lᴘ<##FFF9E6>&lʜ<##FFFCF3>&lɪ<##FFFFFF>&lᴄ <##F6FCFF>&lᴅ<##EDF8FF>&lᴇ<##E4F5FF>&ls<##DAF2FF>&lᴄ<##D1EFFF>&lᴇ<##C8EBFF>&lɴ<##BFE8FF>&lᴛ")) {
                    if (!D.skill(p, "sky.skill.seraphicdescent")) {
                        double sc = SkyUlt.seraphSkillCost();
                        if (Vars.ge("points::" + D.u(p), sc)) {
                            Vars.sub("points::" + D.u(p), sc);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e" + Txt.of(sc) + "⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "sky.skill.seraphicdescent");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                Fx.sound("entity.player.levelup", 1, 0.5, p);
                                Fx.sound("item.totem.use", 1, 0.9, p);
                                Fx.sound("ui.toast.challenge_complete", 1, 1, p);
                                SkyMenu.menu(p, 2);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                        Gui.close(p);
                        Sched.later(1, () -> {
                            SkyUlt.menuSeraph(p);
                        });
                    }
                }
            }
        }
        if (slot == 22) {
            if (Vars.eq("authority::" + D.u(p), 3)) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##F1F1F1>ʙɪʟʟᴏᴡ")) {
                    if (!D.skill(p, "sky.skill.billow")) {
                        if (Vars.gt("points::" + D.u(p), 34)) {
                            Vars.sub("points::" + D.u(p), 35);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e35⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "sky.skill.billow");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                SkyMenu.menu(p, 1);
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
        if (slot == 38) {
            if (Vars.eq("authority::" + D.u(p), 3)) {
                if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&f↑&e&l› &fᴡɪɴᴅ ᴍᴀɴɪᴘᴜʟᴀᴛɪᴏɴ")) {
                    if (!D.skill(p, "sky.skill.windmanipulation")) {
                        if (Vars.gt("points::" + D.u(p), 24)) {
                            Vars.sub("points::" + D.u(p), 25);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e25⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "sky.skill.windmanipulation");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                SkyMenu.menu(p, 1);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    }
                }
            }
        }
        if (slot == 20) {
            if (Wm.nameIs(e.getCurrentItem(), "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##C7EFFF>ᴡʜɪʀʟᴡɪɴᴅ")) {
                if (D.skill(p, "sky.skill.windmanipulation")) {
                    if (!D.skill(p, "sky.skill.whirlwind")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "sky.skill.whirlwind");
                            Vars.listRemove("enabled::" + D.u(p), "sky.skill.whirlwind");
                            Vars.listAdd("enabled::" + D.u(p), "sky.skill.whirlwind");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                SkyMenu.menu(p, 1);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        if (D.enabled(p, "sky.skill.whirlwind")) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("enabled::" + D.u(p), "sky.skill.whirlwind");
                        } else {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("enabled::" + D.u(p), "sky.skill.whirlwind");
                            Vars.listAdd("enabled::" + D.u(p), "sky.skill.whirlwind");
                        }
                        Sched.later(1, () -> {
                            SkyMenu.menu(p, 1);
                        });
                    }
                }
            }
        }
        if (slot == 18) {
            if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##FFFFFF>sᴛʀᴀғᴇ")) {
                if (D.skill(p, "sky.skill.whirlwind")) {
                    if (!D.skill(p, "sky.skill.strafe")) {
                        if (Vars.gt("points::" + D.u(p), 39)) {
                            Vars.sub("points::" + D.u(p), 40);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e40⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "sky.skill.strafe");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                SkyMenu.menu(p, 1);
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
        if (slot == 24) {
            if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&f↑&e&l› &fᴡɪɴᴅ ᴘʀᴇsᴇʀᴠᴀᴛɪᴏɴ")) {
                if (D.skill(p, "sky.skill.billow")) {
                    if (!D.skill(p, "sky.skill.windpreservation")) {
                        if (Vars.gt("points::" + D.u(p), 49)) {
                            Vars.sub("points::" + D.u(p), 50);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "sky.skill.windpreservation");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                SkyMenu.menu(p, 1);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    }
                }
            }
        }
        if (slot == 31) {
            if (Wm.nameIs(e.getCurrentItem(), "<##FFB000>&l‹&fᴇ<##FFB000>&l› &fᴀsᴘɪʀᴜs")) {
                if (D.skill(p, "sky.skill.billow")) {
                    if (!D.skill(p, "sky.skill.aspirus")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "sky.skill.aspirus");
                            Vars.listRemove("enabled::" + D.u(p), "sky.skill.aspirus");
                            Vars.listAdd("enabled::" + D.u(p), "sky.skill.aspirus");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                SkyMenu.menu(p, 2);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    } else {
                        if (D.enabled(p, "sky.skill.aspirus")) {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("enabled::" + D.u(p), "sky.skill.aspirus");
                        } else {
                            Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                            Vars.listRemove("enabled::" + D.u(p), "sky.skill.aspirus");
                            Vars.listAdd("enabled::" + D.u(p), "sky.skill.aspirus");
                        }
                        Sched.later(1, () -> {
                            SkyMenu.menu(p, 2);
                        });
                    }
                }
            }
        }
    }
}
