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


/** Menus of corruption.sk (generated from the script by sk2java.py, then checked by hand). */
public final class CorruptionMenu implements Listener {

    /** menuCorruption (line 15) */
    public static void menu(Player p, int i) {
        Inventory gui = Gui.create("<##513080>Corruption", 6, "<##513080>Corruption");
        Gui.fill(gui, 45, 53, Items.named(Material.BLACK_STAINED_GLASS_PANE, "&8vvv Previous Page vvv"));
        Gui.fill(gui, 0, 8, Items.named(Material.BLACK_STAINED_GLASS_PANE, "&8^^^ Next Page ^^^"));
        if (i == 1) {
            Gui.set(gui, 45, Items.named(Material.SUNFLOWER, "&e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀ Skill Points"));
            Gui.set(gui, 4, Items.named(Material.ARROW, "&eNext Page"));
            Gui.set(gui, 11, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 13, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 20, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 21, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 22, Items.named(Material.BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##9945AB>ᴅᴇᴄᴇɪᴛғᴜʟ ᴄᴏɴᴄᴏᴄᴛɪᴏɴs", "&8&oThe corrupted individual experiences knowledge", "&8&oof dangerous new ways to inject enemies.", "", "&7- &fInjection &6&lATK", "&7 Inject the target entity with a special ", "&7 effect depending on your held shard, &a⌛ 4s", "&7- &fCreative Torture &6&lLOAD", "&7 Load a shard into a crossbow. Only players with the ", "&7 authority of corruption can use them, &a⌛ 0.5s", "&7Tool: &fShard- Items", "&8Cost: <##2BBBE0>🧪 10/15/20", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 25", ""));
            Gui.set(gui, 23, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 24, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 31, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 40, Items.named(Material.ENCHANTED_BOOK, "<##513080>💹&f ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##513080>&lᴄᴏʀʀᴜᴘᴛɪᴏɴ", "&8&oAllows spreading and inflicting numerous", "&8&odisorienting and deadly effects.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##551E6D>Plague: &7When affected by damaging debuffs,", "&7 apply the same debuffs to hit enemies.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##551E6D>Child of Corruption: &7You deal increased damage ", "&7 when nearby other players with corruption.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##551E6D>Friend of Foes: &7Recieve reduced", "&7 damage from undead enemies.", ""));
            Gui.set(gui, 41, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 42, Items.named(Material.BOOK, "&e&l‹&f↑&e&l› <##851E1E>ғʀɪᴇɴᴅ ᴏғ ᴇᴠɪʟ", "&8&oThe user's corruptive nature is now", "&8&oseen by the evils of the world.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##551E6D>Friend of Foes: &eT2", "&7 All undead creatures treat you as their own.", "&7 In addition, feeding these creatures their parts", "&7 causes them to seek out nearby players.", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 25", ""));
            if (D.skill(p, "corruption.skill.evilfriend")) {
                Gui.set(gui, 41, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 42, Items.named(Material.ENCHANTED_BOOK, "&e&l‹&f↑&e&l› <##851E1E>ғʀɪᴇɴᴅ ᴏғ ᴇᴠɪʟ", "&8&oThe user's corruptive nature is now", "&8&oseen by the evils of the world.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##551E6D>Friend of Foes: &eT2", "&7 All undead creatures treat you as their own.", "&7 In addition, feeding these creatures their parts", "&7 causes them to seek out nearby players.", ""));
            }
            if (D.skill(p, "corruption.skill.concoctions")) {
                Gui.set(gui, 31, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 13, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                if (D.enabled(p, "corruption.concoctions")) {
                    Gui.set(gui, 22, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##9945AB>ᴅᴇᴄᴇɪᴛғᴜʟ ᴄᴏɴᴄᴏᴄᴛɪᴏɴs", "&8&oThe corrupted individual experiences knowledge", "&8&oof dangerous new ways to inject enemies.", "", "&7- &fInjection &6&lATK", "&7 Inject the target entity with a special ", "&7 effect depending on your held shard, &a⌛ 4s", "&7- &fCreative Torture &6&lLOAD", "&7 Load a shard into a crossbow. Only players with the ", "&7 authority of corruption can use them, &a⌛ 0.5s", "&7Tool: &fShard- Items", "&8Cost: <##2BBBE0>🧪 10/15/20", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                } else {
                    Gui.set(gui, 22, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##9945AB>ᴅᴇᴄᴇɪᴛғᴜʟ ᴄᴏɴᴄᴏᴄᴛɪᴏɴs", "&8&oThe corrupted individual experiences knowledge", "&8&oof dangerous new ways to inject enemies.", "", "&7- &fInjection &6&lATK", "&7 Inject the target entity with a special ", "&7 effect depending on your held shard, &a⌛ 4s", "&7- &fCreative Torture &6&lLOAD", "&7 Load a shard into a crossbow. Only players with the ", "&7 authority of corruption can use them, &a⌛ 0.5s", "&7Tool: &fShard- Items", "&8Cost: <##2BBBE0>🧪 10/15/20", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                }
                Gui.set(gui, 20, Items.named(Material.BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##3A0064>sᴜʙᴠᴇʀsɪᴏɴ", "&8&oThe deceitful nature of the user is", "&8&ofinally manifested in physical form.", "", "&7- &fShadow Visions &6&lSNEAK+RMB", "&7 Makes the player completely invisible for &f15s", "&7 at the cost of affecting the user's sight.", "&7 All regeneration is disabled.", "&7 Attacking during this form exits the state", "&7 and blinds the hit enemy, &a⌛ 3m", "&7Tool: &fEye of Ender", "&8Cost: <##2BBBE0>🧪 40", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 35", ""));
                Gui.set(gui, 24, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##5D3675>ᴄᴏʀʀᴏsɪᴏɴ", "&8&oThe user spits corruptive acids", "&8&othat damage both enemies and armor.", "", "&7- &fBase Technique", "&7 Spit a large ball of sticky corrosion", "&7 that breaks armor durability extra fast.", "&7- &fTechnique Enhancement", "&7 Shoot multiple corrosion puddles.", "&8Cooldown: &a⌛ 30s", "&8Cost: <##2BBBE0>🧪 30", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 20", ""));
                if (D.skill(p, "corruption.skill.corrosion")) {
                    Gui.set(gui, 23, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 24, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##5D3675>ᴄᴏʀʀᴏsɪᴏɴ", "&8&oThe user spits corruptive acids", "&8&othat damage both enemies and armor.", "", "&7- &fBase Technique", "&7 Spit a large ball of sticky corrosion", "&7 that breaks armor durability extra fast.", "&7- &fTechnique Enhancement", "&7 Shoot multiple corrosion puddles.", "&8Cooldown: &a⌛ 30s", "&8Cost: <##2BBBE0>🧪 25", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                }
                if (D.skill(p, "corruption.skill.subversion")) {
                    Gui.set(gui, 11, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 21, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    if (D.enabled(p, "corruption.subversion")) {
                        Gui.set(gui, 20, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##3A0064>sᴜʙᴠᴇʀsɪᴏɴ", "&8&oThe deceitful nature of the user is", "&8&ofinally manifested in physical form.", "", "&7- &fShadow Visions &6&lSNEAK+RMB", "&7 Makes the player completely invisible for &f15s", "&7 at the cost of affecting the user's sight.", "&7 All regeneration is disabled.", "&7 Attacking during this form exits the state", "&7 and blinds the hit enemy, &a⌛ 3m", "&7Tool: &fEye of Ender", "&8Cost: <##2BBBE0>🧪 40", "", "&fClick &7to &fToggle", "&7Currently: &a&lON", ""));
                    } else {
                        Gui.set(gui, 20, Items.named(Material.ENCHANTED_BOOK, "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##3A0064>sᴜʙᴠᴇʀsɪᴏɴ", "&8&oThe deceitful nature of the user is", "&8&ofinally manifested in physical form.", "", "&7- &fShadow Visions &6&lSNEAK+RMB", "&7 Makes the player completely invisible for &f15s", "&7 at the cost of affecting the user's sight.", "&7 All regeneration is disabled.", "&7 Attacking during this form exits the state", "&7 and blinds the hit enemy, &a⌛ 3m", "&7Tool: &fEye of Ender", "&8Cost: <##2BBBE0>🧪 40", "", "&fClick &7to &fToggle", "&7Currently: &c&lOFF", ""));
                    }
                }
            }
        }
        if (i == 2) {
            Gui.set(gui, 13, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 22, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 29, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 31, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##47394A>ғᴇsᴛᴇʀɪɴɢ ᴘᴀʀᴀsɪᴛᴇ", "&8&oCorruption reaches a living form,", "&8&othough weak, can spread its plague to many.", "", "&7- &fBase Technique: Stack", "&7 Summon a hardy corruptive parasite that hunts", "&7 enemies for &f45s&7. As it bites, it forms", "&7 cysts on them&7.", "&7- &fTechnique Burst &6&l2x RMB", "&7 Kills the parasite; all cysts form new ones.", "&7 Atleast 1 parasite must be alive to work.", "&8Cooldown: &a⌛ 1m 30s", "&8Cost: <##2BBBE0>🧪 35", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 30", ""));
            Gui.set(gui, 32, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 33, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            Gui.set(gui, 38, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            Gui.set(gui, 40, Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
            if (D.skill(p, "corruption.skill.subversion")) {
                Gui.set(gui, 29, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##A967BC>ᴜɴᴠᴇɪʟᴇᴅ", "&8&oThe eyes open to true light,", "&8&oentering the reversed plane of existance.", "", "&7- &fBase Technique", "&7 Travel through blocks like a ghost.", "&7 You cannot change your direction while dashing.", "&8Cooldown: &a⌛ 14s", "&8Cost: <##2BBBE0>🧪 30", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 20", ""));
                if (D.skill(p, "corruption.skill.unveiled")) {
                    Gui.set(gui, 38, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 29, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##A967BC>ᴜɴᴠᴇɪʟᴇᴅ", "&8&oThe eyes open to true light,", "&8&oentering the reversed plane of existance.", "", "&7- &fBase Technique", "&7 Travel through blocks like a ghost.", "&7 You cannot change your direction while dashing.", "&8Cooldown: &a⌛ 14s", "&8Cost: <##2BBBE0>🧪 30", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                }
            }
            if (D.skill(p, "corruption.skill.parasite")) {
                Gui.set(gui, 13, Items.named(Material.BOOK, "&cComing Soon..."));
                Gui.set(gui, 40, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                Gui.set(gui, 31, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##47394A>ғᴇsᴛᴇʀɪɴɢ ᴘᴀʀᴀsɪᴛᴇ", "&8&oCorruption reaches a living form,", "&8&othough weak, can spread its plague to many.", "", "&7- &fBase Technique: Stack", "&7 Summon a hardy corruptive parasite that hunts", "&7 enemies for &f45s&7. As it bites, it forms", "&7 cysts on them&7.", "&7- &fTechnique Burst &6&l2x RMB", "&7 Kills the parasite; all cysts form new parasites.", "&7 Atleast 1 parasite must be alive to work.", "&8Cooldown: &a⌛ 1m 30s", "&8Cost: <##2BBBE0>🧪 35", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                Gui.set(gui, 33, Items.named(Material.BOOK, "&b&l‹&fᴛ&b&l› <##C19BA9>ғᴀʟsᴇ ʙᴏᴅʏ", "&8&oAllows the user to cover themselves in", "&8&othe skin of the last killed enemy.", "", "&7- &fBase Technique", "&7 Disguise as the last player or entity", "&7 you killed. Sneaking while disguised as a player", "&7 does not hide your nametag. Attacking while disguised", "&7 as an entity kicks you out of the form.", "&7 Disguised entities behave as normal.", "&7 Eating is disabled while disguised as an entity.", "&8Cooldown: &a⌛ 5m", "&8Cost: <##2BBBE0>🧪 60", "", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ 45", ""));
                if (D.skill(p, "corruption.skill.disguise")) {
                    Gui.set(gui, 32, Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked"));
                    Gui.set(gui, 33, Items.named(Material.ENCHANTED_BOOK, "&b&l‹&fᴛ&b&l› <##C19BA9>ғᴀʟsᴇ ʙᴏᴅʏ", "&8&oAllows the user to cover themselves in", "&8&othe skin of the last killed enemy.", "", "&7- &fBase Technique", "&7 Disguise as the last player or entity", "&7 you killed. Sneaking while disguised as a player", "&7 does not hide your nametag. Attacking while disguised", "&7 as an entity kicks you out of the form.", "&7 Disguised entities behave as normal.", "&7 Eating is disabled while disguised as an entity.", "&8Cooldown: &a⌛ 5m", "&8Cost: <##2BBBE0>🧪 60", "", "&fLMB &7to select as &fAbility 1", "&fRMB &7to select as &fAbility 2", ""));
                }
            }
        }
        if (i != 1) {
            Gui.set(gui, 49, Items.named(Material.ARROW, "&eLast Page"));
        }
        p.openInventory(gui);
    }

    /** on inventory click (line 99) */
    @EventHandler
    public void click1(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!Gui.is(top, "GUI")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != top) return;
        int slot = e.getSlot();
        e.setCancelled(true);
    }

    /** on inventory click (line 104) */
    @EventHandler
    public void click2(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!Gui.is(top, "<##513080>Corruption")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != top) return;
        int slot = e.getSlot();
        e.setCancelled(true);
        if ((slot >= 0 && slot <= 8)) {
            if (D.skill(p, "corruption.skill.concoctions")) {
                p.closeInventory();
                Sched.later(1, () -> {
                    CorruptionMenu.menu(p, 2);
                    Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                });
            }
        }
        if ((slot >= 45 && slot <= 53)) {
            if (!Items.is(top.getItem(4), Material.ARROW)) {
                p.closeInventory();
                Sched.later(1, () -> {
                    CorruptionMenu.menu(p, 1);
                    Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                });
            }
        }
        if (slot == 33) {
            if (D.skill(p, "corruption.skill.parasite")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##C19BA9>ғᴀʟsᴇ ʙᴏᴅʏ")) {
                    if (!D.skill(p, "corruption.skill.disguise")) {
                        if (Vars.gt("points::" + D.u(p), 44)) {
                            Vars.sub("points::" + D.u(p), 45);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e45⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "corruption.skill.disguise");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                CorruptionMenu.menu(p, 2);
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
            if (D.skill(p, "corruption.skill.concoctions")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##47394A>ғᴇsᴛᴇʀɪɴɢ ᴘᴀʀᴀsɪᴛᴇ")) {
                    if (!D.skill(p, "corruption.skill.parasite")) {
                        if (Vars.gt("points::" + D.u(p), 29)) {
                            Vars.sub("points::" + D.u(p), 30);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e20⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "corruption.skill.parasite");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                CorruptionMenu.menu(p, 2);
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
        if (slot == 29) {
            if (D.skill(p, "corruption.skill.subversion")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##A967BC>ᴜɴᴠᴇɪʟᴇᴅ")) {
                    if (!D.skill(p, "corruption.skill.unveiled")) {
                        if (Vars.gt("points::" + D.u(p), 19)) {
                            Vars.sub("points::" + D.u(p), 20);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e20⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "corruption.skill.unveiled");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                CorruptionMenu.menu(p, 2);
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
            if (Wm.nameIs(e.getCurrentItem(), "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##3A0064>sᴜʙᴠᴇʀsɪᴏɴ")) {
                if (!D.skill(p, "corruption.skill.subversion")) {
                    if (Vars.gt("points::" + D.u(p), 34)) {
                        Vars.sub("points::" + D.u(p), 35);
                        Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e35⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                        Vars.listAdd("skills::" + D.u(p), "corruption.skill.subversion");
                        Vars.listRemove("enabled::" + D.u(p), "corruption.subversion");
                        Vars.listAdd("enabled::" + D.u(p), "corruption.subversion");
                        p.closeInventory();
                        Sched.later(1, () -> {
                            Fx.sound("entity.player.levelup", 1, 1, p);
                            CorruptionMenu.menu(p, 1);
                        });
                    } else {
                        Fx.soundTo("block.anvil.land", 0.3, 1, p);
                        Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                    }
                } else {
                    if (D.enabled(p, "corruption.subversion")) {
                        Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                        Vars.listRemove("enabled::" + D.u(p), "corruption.subversion");
                    } else {
                        Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                        Vars.listRemove("enabled::" + D.u(p), "corruption.subversion");
                        Vars.listAdd("enabled::" + D.u(p), "corruption.subversion");
                    }
                    Sched.later(1, () -> {
                        CorruptionMenu.menu(p, 1);
                    });
                }
            }
        }
        if (slot == 24) {
            if (D.skill(p, "corruption.skill.concoctions")) {
                if (Wm.nameIs(e.getCurrentItem(), "&b&l‹&fᴛ&b&l› <##5D3675>ᴄᴏʀʀᴏsɪᴏɴ")) {
                    if (!D.skill(p, "corruption.skill.corrosion")) {
                        if (Vars.gt("points::" + D.u(p), 19)) {
                            Vars.sub("points::" + D.u(p), 20);
                            Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e20⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                            Vars.listAdd("skills::" + D.u(p), "corruption.skill.corrosion");
                            p.closeInventory();
                            Sched.later(1, () -> {
                                Fx.sound("entity.player.levelup", 1, 1, p);
                                CorruptionMenu.menu(p, 1);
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
            if (Wm.nameIs(e.getCurrentItem(), "<##FFB000>&l‹&fᴇ<##FFB000>&l› <##9945AB>ᴅᴇᴄᴇɪᴛғᴜʟ ᴄᴏɴᴄᴏᴄᴛɪᴏɴs")) {
                if (!D.skill(p, "corruption.skill.concoctions")) {
                    if (Vars.gt("points::" + D.u(p), 24)) {
                        Vars.sub("points::" + D.u(p), 25);
                        Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e25⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                        Vars.listAdd("skills::" + D.u(p), "corruption.skill.concoctions");
                        Vars.listRemove("enabled::" + D.u(p), "corruption.concoctions");
                        Vars.listAdd("enabled::" + D.u(p), "corruption.concoctions");
                        p.closeInventory();
                        Sched.later(1, () -> {
                            Fx.sound("entity.player.levelup", 1, 1, p);
                            CorruptionMenu.menu(p, 1);
                        });
                    } else {
                        Fx.soundTo("block.anvil.land", 0.3, 1, p);
                        Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                    }
                } else {
                    if (D.enabled(p, "corruption.concoctions")) {
                        Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                        Vars.listRemove("enabled::" + D.u(p), "corruption.concoctions");
                    } else {
                        Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                        Vars.listRemove("enabled::" + D.u(p), "corruption.concoctions");
                        Vars.listAdd("enabled::" + D.u(p), "corruption.concoctions");
                    }
                    Sched.later(1, () -> {
                        CorruptionMenu.menu(p, 1);
                    });
                }
            }
        }
        if (slot == 42) {
            if (Wm.nameIs(e.getCurrentItem(), "&e&l‹&f↑&e&l› <##851E1E>ғʀɪᴇɴᴅ ᴏғ ᴇᴠɪʟ")) {
                if (Vars.gt("points::" + D.u(p), 24)) {
                    if (!D.skill(p, "corruption.skill.evilfriend")) {
                        Vars.sub("points::" + D.u(p), 25);
                        Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(e.getCurrentItem()) + " <##A1FFFF>for &e25⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
                        Vars.listAdd("skills::" + D.u(p), "corruption.skill.evilfriend");
                        p.closeInventory();
                        Sched.later(1, () -> {
                            Fx.sound("entity.player.levelup", 1, 1, p);
                            CorruptionMenu.menu(p, 1);
                        });
                    }
                } else {
                    Fx.soundTo("block.anvil.land", 0.3, 1, p);
                    Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
                }
            }
        }
    }
}
