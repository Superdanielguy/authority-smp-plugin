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


/** Menus of life.sk (generated from the script by sk2java.py, then checked by hand). */
public final class LifeMenu implements Listener {

    /** menuLife (line 41) */
    public static void menu(Player p, int i) {
        Inventory gui = Gui.create("<##50FF2B>Life", 6, "<##50FF2B>Life");
        Gui.fill(gui, 45, 53, Items.named(Material.BLACK_STAINED_GLASS_PANE, "&8vvv Previous Page vvv"));
        Gui.fill(gui, 0, 8, Items.named(Material.BLACK_STAINED_GLASS_PANE, "&8^^^ Next Page ^^^"));
        if (i == 1) {
            Gui.set(gui, 45, Items.named(Material.SUNFLOWER, "&e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀ Skill Points"));
            Gui.set(gui, 4, Items.named(Material.ARROW, "&eNext Page"));
            Gui.set(gui, 13, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 11, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 15, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 20, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 21, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 22, Items.named(Material.BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##B6E962>ɢᴇʀᴍɪɴᴀᴛɪᴏɴ", "&8&oThe user's blood adapts to the natural", "&8&oenergy flowing through it.", "", "&7- &fAdaptation &6&lLMB", "&7 Apply an effect to you, an enemy, or teammate ", "&7 depending on the biome you are in. &a⌛ 3m", "&7- &fGreen Thumb &6&lRMB", "&7 Grow the block you are looking at. &a⌛ 6s", "&7Tool: &fEmpty Hand", "&8Cost: <##2BBBE0>🧪 15", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 20", ""));
            Gui.set(gui, 23, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 24, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 31, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 40, Items.named(Material.ENCHANTED_BOOK, "<##50FF2B>💹&f ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##50FF2B>&lʟɪғᴇ", "&8&oAllows tilting of the balance of life", "&8&oas well as control over nature.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##8DDD80>Nourished: &7Gain &f+2&7 saturation from foods.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##8DDD80>Strong Heart: &7You are immune to withering.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##8DDD80>Life Guard: &7Recieve increased", "&7 absorption from golden apples while", "&7 at &f100%&7 elixir.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##8DDD80>Nature's Gifts: &7Recieve increased", "&7 rewards from mining all leaves.", ""));
            if (D.skill(p, "life.skill.germination")) {
                Gui.set(gui, 31, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                if (D.enabled(p, "life.germination")) {
                    Gui.set(gui, 22, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##B6E962>ɢᴇʀᴍɪɴᴀᴛɪᴏɴ", "&8&oThe user's blood adapts to the natural", "&8&oenergy flowing through it.", "", "&7- &fAdaptation &6&lLMB", "&7 Apply an effect to you, an enemy, or teammate ", "&7 depending on the biome you are in. &a⌛ 3m", "&7- &fGreen Thumb &6&lRMB", "&7 Grow the block you are looking at. &a⌛ 6s", "&7Tool: &fEmpty Hand", "&8Cost: <##2BBBE0>🧪 15", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                } else {
                    Gui.set(gui, 22, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##B6E962>ɢᴇʀᴍɪɴᴀᴛɪᴏɴ", "&8&oThe user's blood adapts to the natural", "&8&oenergy flowing through it.", "", "&7- &fAdaptation &6&lLMB", "&7 Apply an effect to you, an enemy, or teammate ", "&7 depending on the biome you are in. &a⌛ 3m", "&7- &fGreen Thumb &6&lRMB", "&7 Grow the block you are looking at. &a⌛ 6s", "&7Tool: &fEmpty Hand", "&8Cost: <##2BBBE0>🧪 15", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                }
                Gui.set(gui, 20, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##23CA00>ᴘᴀᴛʜ ᴏғ ᴠᴇʀᴅᴀɴᴄʏ", "&8&oThe path that allows controlling growth.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##27A420>Garden Master: &7All vegetables give stacking", "&7 strength&7 for 8 seconds.", "", "&b&l‹&fᴛ&b&l› <##7AA75A>sᴘᴏʀᴇ ᴄʟᴏᴜᴅ", "&7 Creates many small spores nearby the player.", "&7 If enemies touch these spores, they are", "&7 affected by very strong poison.", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 30", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 50", "", "&cWarning: 2 Paths cannot be unlocked at once!", ""));
                Gui.set(gui, 24, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##EF00C2>ᴘᴀᴛʜ ᴏғ ᴠɪᴛᴀʟɪᴛʏ", "&8&oThe path that allows the user to both heal", "&8&oand drain life at the same time.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##DC90E0>Full Revival: &7Totems give significantly", "&7 better levels of healing when popped.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##DE367A>Heart Fracture: &7Removes &f2&7 permanent", "&7 hearts from the target for &f12s&7.", "&7Tool: &fAmethyst Shard", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 35", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 50", "", "&cWarning: 2 Paths cannot be unlocked at once!", ""));
                if (D.skill(p, "life.path.verdancy")) {
                    Gui.set(gui, 21, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 13, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 11, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 20, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&fζ&e&l› <##23CA00>ᴘᴀᴛʜ ᴏғ ᴠᴇʀᴅᴀɴᴄʏ", "&8&oThe path that allows controlling growth.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##27A420>Garden Master: &7All vegetables give stacking", "&7 strength&7 for 8 seconds.", "", "&b&l‹&fᴛ&b&l› <##7AA75A>sᴘᴏʀᴇ ᴄʟᴏᴜᴅ", "&7 Creates many small spores nearby the player.", "&7 If enemies touch these spores, they are", "&7 affected by very strong poison.", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 30", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", "", "&cWarning: 2 Paths cannot be unlocked at once!", ""));
                    Gui.set(gui, 24, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##EF00C2>ᴘᴀᴛʜ ᴏғ ᴠɪᴛᴀʟɪᴛʏ", "&8&oThe path that allows the user to both heal", "&8&oand drain life at the same time.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##DC90E0>Full Revival: &7Totems give significantly", "&7 better levels of healing when popped.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##DE367A>Heart Fracture: &7Removes &f2&7 permanent", "&7 hearts from the target for &f12s&7.", "&7Tool: &fAmethyst Shard", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 35", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ sᴡᴀᴘ", "&8Cost: &e⌀ 50", "", "&cWarning: Swapping deletes your current path", "&c and its skills!", ""));
                }
                if (D.skill(p, "life.path.vitality")) {
                    Gui.set(gui, 23, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 13, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 15, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    if (D.enabled(p, "life.fracture")) {
                        Gui.set(gui, 24, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&fζ&e&l› <##EF00C2>ᴘᴀᴛʜ ᴏғ ᴠɪᴛᴀʟɪᴛʏ", "&8&oThe path that allows the user to both heal", "&8&oand drain life at the same time.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##DC90E0>Full Revival: &7Totems give significantly", "&7 better levels of healing when popped.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##DE367A>Heart Fracture: &7Removes &f2&7 permanent", "&7 hearts from the target for &f12s&7.", "&7Tool: &fAmethyst Shard", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 35", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                    } else {
                        Gui.set(gui, 24, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&fζ&e&l› <##EF00C2>ᴘᴀᴛʜ ᴏғ ᴠɪᴛᴀʟɪᴛʏ", "&8&oThe path that allows the user to both heal", "&8&oand drain life at the same time.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##DC90E0>Full Revival: &7Totems give significantly", "&7 better levels of healing when popped.", "", "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##DE367A>Heart Fracture: &7Removes &f2&7 permanent", "&7 hearts from the target for &f12s&7.", "&7Tool: &fAmethyst Shard", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 35", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                    }
                    Gui.set(gui, 20, Items.named(Material.BOOK, "&e&l‹&fζ&e&l› <##23CA00>ᴘᴀᴛʜ ᴏғ ᴠᴇʀᴅᴀɴᴄʏ", "&8&oThe path that allows controlling growth.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##27A420>Garden Master: &7All vegetables give stacking", "&7 strength&7 for 8 seconds.", "", "&b&l‹&fᴛ&b&l› <##7AA75A>sᴘᴏʀᴇ ᴄʟᴏᴜᴅ", "&7 Creates many small spores nearby the player.", "&7 If enemies touch these spores, they are", "&7 affected by very strong poison.", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 30", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ sᴡᴀᴘ", "&8Cost: &e⌀ 50", "", "&cWarning: Swapping deletes your current path", "&c and its skills!", ""));
                }
            }
        }
        if (i == 2) {
            Gui.set(gui, 13, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 22, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 29, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 30, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 31, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##118823>ᴠɪɴᴇ ɢʀᴀsᴘ", "&8&oControlled vines follow the user's will.", "", "&7- &fBase Technique", "&7 Summon multiple vines infront of you&7", "&7 that restrict movement if touched.", "&7 Far range vines only work on natural", "&7 materials, such as dirt or grass.", "&8Cooldown: &a⌛ 25s", "&8Cost: <##2BBBE0>🧪 30", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
            Gui.set(gui, 33, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 40, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 42, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            if (D.skill(p, "life.skill.briarprison")) {
                Gui.set(gui, 42, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 33, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##D6264F>ʙʀɪᴀʀ ᴘʀɪsᴏɴ", "&8&oA wall of thorned vines and roses rises around the user.", "&8&oAnyone who touches it is wrapped in vines and roses", "&8&owhile the thorns poison them.", "", "&7- &fBase Technique", "&7 Raises a ring of twisting vines " + Txt.n(LifeBriar.RADIUS * 2) + " blocks wide", "&7 that stands for " + Txt.n(LifeBriar.RING_TIME) + "s. Anyone who touches it", "&7 is wrapped in vines and roses until they wither: they cannot", "&7 move, attack or use abilities, and are poisoned the whole time.", "&8Cooldown: &a⌛ " + Txt.n(LifeBriar.COOLDOWN) + "s", "&8Cost: <##2BBBE0>🧪 " + LifeBriar.COST + "", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
            }
            if (D.skill(p, "life.skill.vinegrasp")) {
                Gui.set(gui, 40, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 31, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##118823>ᴠɪɴᴇ ɢʀᴀsᴘ", "&8&oControlled vines follow the user's will.", "", "&7- &fBase Technique", "&7 Summon multiple vines infront of you&7", "&7 that restrict movement if touched.", "&7 Far range vines only work on natural", "&7 materials, such as dirt or grass.", "&8Cooldown: &a⌛ 25s", "&8Cost: <##2BBBE0>🧪 30", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                Gui.set(gui, 29, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##6A8F00>ʙʟᴏᴏᴍ ᴄʏᴄʟᴇ", "&8&oAllows the user to dig up fruits from the", "&8&onearby land, with the ability to cycle seasons.", "", "&7- &fBase Technique", "&7 Dig and eat a fruit from the ground, which&7", "&7 has various effects depending on the biome.", "&7- &fTechnique Reroll <##2BBBE0>🧪 10", "&7 Randomizes the fruit you have.", "&7 Rerolls do not depend on biome.", "&8Cooldown: &a⌛ 50s", "&8Cost: <##2BBBE0>🧪 20", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
                Gui.set(gui, 13, Items.named(Material.BOOK, "&cComing Soon..."));
                if (D.skill(p, "life.skill.bloomcycle")) {
                    Gui.set(gui, 30, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 29, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##6A8F00>ʙʟᴏᴏᴍ ᴄʏᴄʟᴇ", "&8&oAllows the user to dig up fruits from the", "&8&onearby land, with the ability to cycle seasons.", "", "&7- &fBase Technique", "&7 Dig and eat a fruit from the ground, which&7", "&7 has various effects depending on the biome.", "&7- &fTechnique Reroll <##2BBBE0>🧪 10", "&7 Randomizes the fruit you have.", "&7 Rerolls do not depend on biome.", "&8Cooldown: &a⌛ 50s", "&8Cost: <##2BBBE0>🧪 20", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                }
            }
            berrySnare(gui, p);
            // Briar Prison comes after Berry Snare
            if (D.skill(p, "life.skill.berrysnare"))
                if (!D.skill(p, "life.skill.briarprison")) Gui.set(gui, 33, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##D6264F>ʙʀɪᴀʀ ᴘʀɪsᴏɴ", "&8&oA wall of thorned vines and roses rises around the user.", "&8&oAnyone who touches it is wrapped in vines and roses", "&8&owhile the thorns poison them.", "", "&7- &fBase Technique", "&7 Raises a ring of twisting vines " + Txt.n(LifeBriar.RADIUS * 2) + " blocks wide", "&7 that stands for " + Txt.n(LifeBriar.RING_TIME) + "s. Anyone who touches it", "&7 is wrapped in vines and roses until they wither: they cannot", "&7 move, attack or use abilities, and are poisoned the whole time.", "&8Cooldown: &a⌛ " + Txt.n(LifeBriar.COOLDOWN) + "s", "&8Cost: <##2BBBE0>🧪 " + LifeBriar.COST + "", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 40", ""));
        }
        if (i == 3) {
            Gui.set(gui, 13, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 22, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 29, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 31, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##BEA6C1>ʟɪғᴇ ᴅʀᴀɪɴᴇʀ", "&8&oRemoves life itself from the nearby environment,", "&8&ocausing loss in elixir to all nearby.", "", "&7- &fBase Technique", "&7 Creates an area of life drainage.&7", "&7 All nearby players lose their elixir,", "&7 and once it is low enough, lose life aswell.", "&7 All living entities lose life inside the area.", "&7 You and your teammates armor is healed in the area.", "&8Cooldown: &a⌛ 1m 30s", "&8Cost: <##2BBBE0>🧪 50", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 35", ""));
            Gui.set(gui, 32, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 33, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 38, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 40, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            if (D.skill(p, "life.skill.lifechain")) {
                Gui.set(gui, 38, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 29, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##FF5C8A>sᴏᴜʟ ᴄʜᴀɪɴ", "&8&oA chain of living blood shoots from the user's chest,", "&8&obinding the user to whoever it catches.", "", "&7- &fBase Technique", "&7 Fires a heart-tipped chain out of the user's chest.", "&7 If it hits another player, the two instantly swap", "&7 places and health.", "&7 It winds up for a moment before it fires. You cannot move", "&7 from the moment you use it until it hits someone or", "&7 reels back into you.", "&8Cooldown: &a⌛ 2m 30s", "&8Cost: <##2BBBE0>🧪 " + Life.CHAIN_COST + "", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
            }
            if (D.skill(p, "life.skill.lifedrainer")) {
                Gui.set(gui, 40, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 31, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##BEA6C1>ʟɪғᴇ ᴅʀᴀɪɴᴇʀ", "&8&oRemoves life itself from the nearby environment,", "&8&ocausing loss in elixir to all nearby.", "", "&7- &fBase Technique", "&7 Creates an area of life drainage.&7", "&7 All nearby players lose their elixir,", "&7 and once it is low enough, lose life aswell.", "&7 All living entities lose life inside the area.", "&7 You and your teammates armor is healed in the area.", "&8Cooldown: &a⌛ 1m 30s", "&8Cost: <##2BBBE0>🧪 50", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                Gui.set(gui, 13, Items.named(Material.BOOK, "&cComing Soon..."));
                Gui.set(gui, 33, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##E47EF1>ᴘᴇʀsɪsᴛᴇɴᴄᴇ", "&8&oThe user's life chooses to keep going.", "", "&7- &fBase Technique", "&7 All taken damage within the next &f10s&7", "&7 uses up elixir. Once the effect ends,", "&7 all enemies who damaged you during the effect", "&7 take &f60%&7 of the damage you absorbed.", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 6", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 35", ""));
                if (D.skill(p, "life.skill.persistence")) {
                    // Soul Chain comes after Persistence
                    if (!D.skill(p, "life.skill.lifechain")) Gui.set(gui, 29, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##FF5C8A>sᴏᴜʟ ᴄʜᴀɪɴ", "&8&oA chain of living blood shoots from the user's chest,", "&8&obinding the user to whoever it catches.", "", "&7- &fBase Technique", "&7 Fires a heart-tipped chain out of the user's chest.", "&7 If it hits another player, the two instantly swap", "&7 places and health.", "&7 It winds up for a moment before it fires. You cannot move", "&7 from the moment you use it until it hits someone or", "&7 reels back into you.", "&8Cooldown: &a⌛ 2m 30s", "&8Cost: <##2BBBE0>🧪 " + Life.CHAIN_COST + "", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 40", ""));
                    Gui.set(gui, 32, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 33, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##E47EF1>ᴘᴇʀsɪsᴛᴇɴᴄᴇ", "&8&oThe user's life chooses to keep going.", "", "&7- &fBase Technique", "&7 All taken damage within the next &f10s&7", "&7 uses up elixir. Once the effect ends,", "&7 all enemies who damaged you during the effect", "&7 take &f60%&7 of the damage you absorbed.", "&8Cooldown: &a⌛ 1m", "&8Cost: <##2BBBE0>🧪 8", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                }
            }
        }
        if (i != 1) {
            Gui.set(gui, 49, Items.named(Material.ARROW, "&eLast Page"));
        }
        Gui.open(p, gui);
    }

    static final String SNARE_NAME = "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##B5333B>ʙᴇʀʀʏ sɴᴀʀᴇ";
    static final String[] SNARE_LORE = {"&8&oEvery bush becomes a trap.", "",
            "&7- &fBramble Trap &6&lRMB", "&7 Sweet berries you plant grow into full bushes", "&7 that hold enemies like cobwebs and poison",
            "&7 them while they're stuck inside. They wither", "&7 away after &f30s&7. Every bush planted costs elixir.", "&7Tool: &fSweet Berries &7(Consumes)", "&8Cost: <##2BBBE0>🧪 5"};

    /** Berry Snare: an extension of Vine Grasp on the Path of Verdancy (slot 24, hangs off Vine Grasp) */
    static void berrySnare(Inventory gui, Player p) {
        if (!D.skill(p, "life.skill.vinegrasp")) {
            Gui.set(gui, 24, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            return;
        }
        java.util.List<String> l = new java.util.ArrayList<>(java.util.List.of(SNARE_LORE));
        l.add("");
        if (D.skill(p, "life.skill.berrysnare")) {
            l.add("&fClick &7to &fToggle");
            l.add(D.enabled(p, "life.berrysnare") ? "&7Currently: &a&lON" : "&7Currently: &c&lOFF");
            l.add("");
            Gui.set(gui, 24, Items.named(Material.ENCHANTED_BOOK, SNARE_NAME, l.toArray(new String[0])));
        } else {
            l.add("&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ");
            l.add("&8Cost: &e⌀ 30");
            l.add("");
            Gui.set(gui, 24, Items.named(Material.BOOK, SNARE_NAME, l.toArray(new String[0])));
        }
    }

    @EventHandler
    public void snareClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!Gui.is(top, "<##50FF2B>Life")) return;
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != top || e.getSlot() != 24) return;
        if (!Wm.nameIs(e.getCurrentItem(), SNARE_NAME) || !D.skill(p, "life.skill.vinegrasp")) return;
        e.setCancelled(true);
        if (!D.skill(p, "life.skill.berrysnare")) {
            if (!Vars.gt("points::" + D.u(p), 29)) {
                Fx.soundTo("block.anvil.land", 0.3, 1, p);
                Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                return;
            }
            Vars.sub("points::" + D.u(p), 30);
            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
            Vars.listAdd("skills::" + D.u(p), "life.skill.berrysnare");
            Vars.listRemove("enabled::" + D.u(p), "life.berrysnare");
            Vars.listAdd("enabled::" + D.u(p), "life.berrysnare");
            Gui.close(p);
            Sched.later(1, () -> {
                Fx.sound("entity.player.levelup", 1, 1, p);
                LifeMenu.menu(p, 2);
            });
            return;
        }
        Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
        boolean on = D.enabled(p, "life.berrysnare");
        Vars.listRemove("enabled::" + D.u(p), "life.berrysnare");
        if (!on) Vars.listAdd("enabled::" + D.u(p), "life.berrysnare");
        Sched.later(1, () -> LifeMenu.menu(p, 2));
    }

    /** on inventory click (line 145) */
    @EventHandler
    public void click1(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!Gui.is(top, "<##50FF2B>Life")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != top) return;
        int slot = e.getSlot();
        e.setCancelled(true);
        if ((slot >= 0 && slot <= 8)) {
            if (D.skill(p, "life.path.verdancy")) {
                Gui.close(p);
                Sched.later(1, () -> {
                    LifeMenu.menu(p, 2);
                    Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                });
            } else if (D.skill(p, "life.path.vitality")) {
                Gui.close(p);
                Sched.later(1, () -> {
                    LifeMenu.menu(p, 3);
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
                    LifeMenu.menu(p, 1);
                    Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                });
            }
        }
        if (slot == 33) {
            if (D.skill(p, "life.skill.lifedrainer")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##E47EF1>ᴘᴇʀsɪsᴛᴇɴᴄᴇ")) {
                    if (!D.skill(p, "life.skill.persistence")) {
                        if (Vars.gt("points::" + D.u(p), 34)) {
                            Vars.sub("points::" + D.u(p), 35);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e35⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "life.skill.persistence");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                LifeMenu.menu(p, 3);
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
            if (D.skill(p, "life.path.vitality")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##BEA6C1>ʟɪғᴇ ᴅʀᴀɪɴᴇʀ")) {
                    if (!D.skill(p, "life.skill.lifedrainer")) {
                        if (Vars.gt("points::" + D.u(p), 34)) {
                            Vars.sub("points::" + D.u(p), 35);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e35⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "life.skill.lifedrainer");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                LifeMenu.menu(p, 3);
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
            if (D.skill(p, "life.skill.persistence")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##FF5C8A>sᴏᴜʟ ᴄʜᴀɪɴ")) {
                    if (!D.skill(p, "life.skill.lifechain")) {
                        if (Vars.gt("points::" + D.u(p), 39)) {
                            Vars.sub("points::" + D.u(p), 40);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e40⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "life.skill.lifechain");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                LifeMenu.menu(p, 3);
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
        if (slot == 33) {
            if (D.skill(p, "life.skill.berrysnare")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##D6264F>ʙʀɪᴀʀ ᴘʀɪsᴏɴ")) {
                    if (!D.skill(p, "life.skill.briarprison")) {
                        if (Vars.gt("points::" + D.u(p), 39)) {
                            Vars.sub("points::" + D.u(p), 40);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e40⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "life.skill.briarprison");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                LifeMenu.menu(p, 2);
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
        if (slot == 29) {
            if (D.skill(p, "life.skill.vinegrasp")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##6A8F00>ʙʟᴏᴏᴍ ᴄʏᴄʟᴇ")) {
                    if (!D.skill(p, "life.skill.bloomcycle")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "life.skill.bloomcycle");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                LifeMenu.menu(p, 2);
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
        if (slot == 31) {
            if (D.skill(p, "life.path.verdancy")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##118823>ᴠɪɴᴇ ɢʀᴀsᴘ")) {
                    if (!D.skill(p, "life.skill.vinegrasp")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e30⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "life.skill.vinegrasp");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                LifeMenu.menu(p, 2);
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
        if (slot == 20) {
            if (D.skill(p, "life.skill.germination")) {
                if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&fζ&e&l› <##23CA00>ᴘᴀᴛʜ ᴏғ ᴠᴇʀᴅᴀɴᴄʏ")) {
                    if (!D.skill(p, "life.path.vitality")) {
                        if (!D.skill(p, "life.path.verdancy")) {
                            if (Vars.gt("points::" + D.u(p), 49)) {
                                Vars.sub("points::" + D.u(p), 50);
                                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                                Vars.listAdd("skills::" + D.u(p), "life.path.verdancy");
                                Gui.close(p);
                                Sched.later(1, () -> {
                                    Fx.sound("entity.player.levelup", 1, 1, p);
                                    Fx.sound("item.totem.use", 1, 0.7, p);
                                    LifeMenu.menu(p, 1);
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
                    } else {
                        if (Vars.gt("points::" + D.u(p), 49)) {
                            Vars.sub("points::" + D.u(p), 50);
                            Txt.send(p, "<##A1FFFF>You swapped to the " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listRemove("skills::" + D.u(p), "life.path.vitality");
                            Vars.listRemove("skills::" + D.u(p), "life.skill.lifedrainer");
                            Vars.listRemove("skills::" + D.u(p), "life.skill.persistence");
                            Vars.listRemove("skills::" + D.u(p), "life.skill.lifechain");
                            Vars.listRemove("skills::" + D.u(p), "life.skill.sanctuary");
                            Vars.deleteList("technique::" + D.u(p));
                            Vars.listAdd("skills::" + D.u(p), "life.path.verdancy");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                Fx.sound("item.totem.use", 1, 0.7, p);
                                LifeMenu.menu(p, 1);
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
            if (D.skill(p, "life.skill.germination")) {
                if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&fζ&e&l› <##EF00C2>ᴘᴀᴛʜ ᴏғ ᴠɪᴛᴀʟɪᴛʏ")) {
                    if (!D.skill(p, "life.path.verdancy")) {
                        if (!D.skill(p, "life.path.vitality")) {
                            if (Vars.gt("points::" + D.u(p), 49)) {
                                Vars.sub("points::" + D.u(p), 50);
                                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                                Vars.listAdd("skills::" + D.u(p), "life.path.vitality");
                                Vars.listRemove("enabled::" + D.u(p), "life.fracture");
                                Vars.listAdd("enabled::" + D.u(p), "life.fracture");
                                Gui.close(p);
                                Sched.later(1, () -> {
                                    Fx.sound("entity.player.levelup", 1, 1, p);
                                    Fx.sound("item.totem.use", 1, 0.7, p);
                                    LifeMenu.menu(p, 1);
                                });
                            } else {
                                Fx.soundTo("block.anvil.land", 0.3, 1, p);
                                Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                            }
                        } else {
                            if (D.enabled(p, "life.fracture")) {
                                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                                Vars.listRemove("enabled::" + D.u(p), "life.fracture");
                            } else {
                                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                                Vars.listRemove("enabled::" + D.u(p), "life.fracture");
                                Vars.listAdd("enabled::" + D.u(p), "life.fracture");
                            }
                            Sched.later(1, () -> {
                                LifeMenu.menu(p, 1);
                            });
                        }
                    } else {
                        if (Vars.gt("points::" + D.u(p), 49)) {
                            Vars.sub("points::" + D.u(p), 50);
                            Txt.send(p, "<##A1FFFF>You swapped to the " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e50⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listRemove("skills::" + D.u(p), "life.path.verdancy");
                            Vars.listRemove("skills::" + D.u(p), "life.skill.vinegrasp");
                            Vars.listRemove("skills::" + D.u(p), "life.skill.bloomcycle");
                            Vars.listRemove("skills::" + D.u(p), "life.skill.briarprison");
                            Vars.listRemove("skills::" + D.u(p), "life.skill.thorngaol");
                            Vars.listRemove("skills::" + D.u(p), "life.skill.berrysnare");
                            Vars.deleteList("technique::" + D.u(p));
                            Vars.listAdd("skills::" + D.u(p), "life.path.vitality");
                            Vars.listRemove("enabled::" + D.u(p), "life.fracture");
                            Vars.listAdd("enabled::" + D.u(p), "life.fracture");
                            Gui.close(p);
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                Fx.sound("item.totem.use", 1, 0.7, p);
                                LifeMenu.menu(p, 1);
                            });
                        } else {
                            Fx.soundTo("block.anvil.land", 0.3, 1, p);
                            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                        }
                    }
                }
            }
        }
        if (slot == 22) {
            if (Wm.nameIs(e.getCurrentItem(), "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##B6E962>ɢᴇʀᴍɪɴᴀᴛɪᴏɴ")) {
                if (!D.skill(p, "life.skill.germination")) {
                    if (Vars.gt("points::" + D.u(p), 19)) {
                        Vars.sub("points::" + D.u(p), 20);
                        Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e20⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                        Vars.listAdd("skills::" + D.u(p), "life.skill.germination");
                        Vars.listRemove("enabled::" + D.u(p), "life.germination");
                        Vars.listAdd("enabled::" + D.u(p), "life.germination");
                        Gui.close(p);
                        Sched.later(1, () -> {
                            Fx.sound("entity.player.levelup", 1, 1, p);
                            LifeMenu.menu(p, 1);
                        });
                    } else {
                        Fx.soundTo("block.anvil.land", 0.3, 1, p);
                        Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                    }
                } else {
                    if (D.enabled(p, "life.germination")) {
                        Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                        Vars.listRemove("enabled::" + D.u(p), "life.germination");
                    } else {
                        Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                        Vars.listRemove("enabled::" + D.u(p), "life.germination");
                        Vars.listAdd("enabled::" + D.u(p), "life.germination");
                    }
                    Sched.later(1, () -> {
                        LifeMenu.menu(p, 1);
                    });
                }
            }
        }
    }
}
