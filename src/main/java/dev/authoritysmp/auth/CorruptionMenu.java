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

import java.util.ArrayList;
import java.util.List;

/**
 * Corruption's menu. Page 1: the authority, Friend of Evil, Deceitful Concoctions and the two paths
 * (Decay on the left, Deceit on the right) with each path's first skill. Page 2: the Path of Decay. Page 3: the Path of
 * Deceit. Same layout rules as Heat's menu, so the skill tree draws it the same way.
 */
public final class CorruptionMenu implements Listener {
    public static final String ID = "<##513080>Corruption";
    public static final String ROT = "corruption.path.rot", DECEIT = "corruption.path.deceit";
    static final int PATH_COST = 50;

    /** a skill on the menu: where it sits, what it needs, its technique number (0 = none) and toggle (null = none) */
    record Skill(String key, int page, int slot, String name, List<String> lore, int cost, String need, String path, int tech, String toggle) {}

    /** a link pane: lime once `key` is unlocked */
    record Pane(int page, int slot, String key) {}

    static final String TECH = "&b&l‹&fᴛ&b&l› ", ENH = "<##FFB000>&l‹&fᴇ<##FFB000>&l› ";

    static final List<Skill> SKILLS = List.of(
            // ---------------------------------------------------------------- page 1
            new Skill("corruption.skill.evilfriend", 1, 42, "&e&l‹&f↑&e&l› <##851E1E>ғʀɪᴇɴᴅ ᴏғ ᴇᴠɪʟ",
                    List.of("&8&oThe user's corruptive nature is now", "&8&oseen by the evils of the world.", "",
                            "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##551E6D>Friend of Foes: &eT2", "&7 All undead creatures treat you as their own.",
                            "&7 In addition, feeding these creatures their parts", "&7 causes them to seek out nearby players."),
                    25, null, null, 0, null),
            new Skill("corruption.skill.concoctions", 1, 22, ENH + "<##9945AB>ᴅᴇᴄᴇɪᴛғᴜʟ ᴄᴏɴᴄᴏᴄᴛɪᴏɴs",
                    List.of("&8&oThe corrupted individual experiences knowledge", "&8&oof dangerous new ways to inject enemies.", "",
                            "&7- &fInjection &6&lATK", "&7 Inject the target entity with a special ", "&7 effect depending on your held shard, &a⌛ 4s",
                            "&7- &fCreative Torture &6&lLOAD", "&7 Load a shard into a crossbow. Only players with the ",
                            "&7 authority of corruption can use them, &a⌛ 0.5s", "&7Tool: &fShard Items", "&8Cost: <##2BBBE0>🧪 10/15/20"),
                    25, null, null, 0, "corruption.concoctions"),
            new Skill("corruption.skill.corrosion", 1, 18, TECH + "<##5D3675>ᴄᴏʀʀᴏsɪᴏɴ",
                    List.of("&8&oThe user spits corruptive acids", "&8&othat damage both enemies and armor.", "",
                            "&7- &fBase Technique", "&7 Spit a large ball of sticky corrosion", "&7 that breaks armor durability extra fast.",
                            "&7- &fTechnique Enhancement", "&7 Shoot multiple corrosion puddles.", "&8Cooldown: &a⌛ 30s", "&8Cost: <##2BBBE0>🧪 25"),
                    20, ROT, ROT, 1, null),
            new Skill("corruption.skill.subversion", 1, 26, ENH + "<##3A0064>sᴜʙᴠᴇʀsɪᴏɴ",
                    List.of("&8&oThe deceitful nature of the user is", "&8&ofinally manifested in physical form.", "",
                            "&7- &fShadow Visions &6&lSNEAK+RMB", "&7 Makes the player completely invisible for &f15s",
                            "&7 at the cost of affecting the user's sight.", "&7 All regeneration is disabled.",
                            "&7 Attacking during this form exits the state", "&7 and blinds the hit enemy, &a⌛ 3m",
                            "&7Tool: &fEye of Ender", "&8Cost: <##2BBBE0>🧪 40"),
                    35, DECEIT, DECEIT, 0, "corruption.subversion"),
            // ---------------------------------------------------------------- page 2: the Path of Decay
            new Skill("corruption.skill.parasite", 2, 31, TECH + "<##47394A>ғᴇsᴛᴇʀɪɴɢ ᴘᴀʀᴀsɪᴛᴇ",
                    List.of("&8&oCorruption reaches a living form,", "&8&othough weak, can spread its plague to many.", "",
                            "&7- &fBase Technique: Stack", "&7 Summon a hardy corruptive parasite that hunts",
                            "&7 enemies for &f45s&7. As it bites, it forms", "&7 cysts on them&7.",
                            "&7- &fTechnique Burst &6&lSHIFT + 2x RMB", "&7 Kills the parasite; all cysts form new parasites.",
                            "&7 Atleast 1 parasite must be alive to work.", "&8Cooldown: &a⌛ 1m 30s", "&8Cost: <##2BBBE0>🧪 35"),
                    30, "corruption.skill.corrosion", ROT, 3, null),
            new Skill("corruption.skill.blightbloom", 2, 13, ENH + "<##C266E0>ʙʟɪɢʜᴛ ʙʟᴏᴏᴍ",
                    List.of("&8&oFlowers that should never have grown.", "",
                            "&7- &fCursed Garden &6&lRMB", "&7 Any flower you plant rots on the spot and breathes",
                            "&7 out a cloud for &f10s&7. Each kind of flower carries",
                            "&7 its own curse: lily of the valley poisons, wither", "&7 roses wither, azure bluets blind, alliums lift,",
                            "&7 cornflowers darken, and so on for every flower.",
                            "&7 Your parasites inside the clouds grow stronger.", "&7Tool: &fFlowers &7(Consumes)", "&8Cost: <##2BBBE0>🧪 10"),
                    35, "corruption.skill.parasite", ROT, 0, "corruption.blightbloom"),
            new Skill("corruption.skill.eyeofdecay", 2, 29, TECH + "<##B04FE0>ᴀʙʏssᴀʟ ɢᴀᴢᴇ",
                    List.of("&8&oWhen you look into the abyss...", "",
                            "&7- &fBase Technique", "&7 A giant eye opens behind and above you for &f10s&7",
                            "&7 and follows you wherever you go.",
                            "&7 Anyone who has it on their screen is pulled in:", "&7 their sight closes into the eye, violet veins crawl",
                            "&7 in, and the abyss stares back. The longer they", "&7 see it, the slower and weaker they grow.",
                            "&8Cooldown: &a⌛ 45s", "&8Cost: <##2BBBE0>🧪 35"),
                    30, "corruption.skill.parasite", ROT, 6, null),
            // ---------------------------------------------------------------- page 3: the Path of Deceit
            new Skill("corruption.skill.disguise", 3, 31, TECH + "<##C19BA9>ғᴀʟsᴇ ʙᴏᴅʏ",
                    List.of("&8&oAllows the user to cover themselves in", "&8&othe skin of the last killed enemy.", "",
                            "&7- &fBase Technique", "&7 Disguise as the last player or entity",
                            "&7 you killed. Sneaking while disguised as a player", "&7 does not hide your nametag. Attacking while disguised",
                            "&7 as an entity kicks you out of the form.", "&7 Disguised entities behave as normal.",
                            "&7 Eating is disabled while disguised as an entity.", "&8Cooldown: &a⌛ 5m", "&8Cost: <##2BBBE0>🧪 60"),
                    45, null, DECEIT, 4, null),
            new Skill("corruption.skill.mirrorself", 3, 13, TECH + "<##8E7AA8>ᴍɪʀʀᴏʀ sᴇʟғ",
                    List.of("&8&oWhich one of you is real?", "",
                            "&7- &fBase Technique", "&7 Two copies of you step out of your shadow for &f15s&7.",
                            "&7 They follow you and fight whoever you hit,", "&7 strafing and landing crits like a real player.",
                            "&7 They have your health, armour, effects and gear.",
                            "&7- &fTechnique Burst &6&l2x RMB", "&7 Swap places with the copy you're staring at.",
                            "&8Cooldown: &a⌛ 40s", "&8Cost: <##2BBBE0>🧪 35"),
                    35, "corruption.skill.disguise", DECEIT, 7, null),
            new Skill("corruption.skill.unveiled", 3, 29, TECH + "<##A967BC>ᴜɴᴠᴇɪʟᴇᴅ",
                    List.of("&8&oThe eyes open to true light,", "&8&oentering the reversed plane of existance.", "",
                            "&7- &fBase Technique", "&7 Travel through blocks like a ghost.",
                            "&7 You cannot change your direction while dashing.", "&8Cooldown: &a⌛ 14s", "&8Cost: <##2BBBE0>🧪 30"),
                    20, "corruption.skill.disguise", DECEIT, 2, null),
            new Skill("corruption.skill.stolenstep", 3, 33, ENH + "<##6B5A8E>sᴛᴏʟᴇɴ sᴛᴇᴘ",
                    List.of("&8&oYour place is theirs. Theirs is yours.", "",
                            "&7- &fTwisted Fruit &6&lHOLD RMB", "&7 Eat a chorus fruit while looking at an enemy",
                            "&7 to swap places with them, keeping your speed.", "&7 Looking at no one, the fruit works as normal.",
                            "&8Cooldown: &a⌛ 20s", "&8Cost: <##2BBBE0>🧪 25", "&7Tool: &fChorus Fruit &7(Consumes)"),
                    30, "corruption.skill.disguise", DECEIT, 0, "corruption.stolenstep"),
            // the Path of Deceit's terminal technique, after Mirror Self
            new Skill(InvertedWorld.SKILL, 3, 15, InvertedWorld.NAME, InvertedWorld.lore(),
                    InvertedWorld.SKILL_COST, "corruption.skill.mirrorself", DECEIT, 0, null));

    static final List<Pane> PANES = List.of(
            new Pane(1, 41, "corruption.skill.evilfriend"),
            new Pane(1, 31, "corruption.skill.concoctions"), new Pane(1, 13, "corruption.skill.concoctions"),
            new Pane(1, 21, ROT), new Pane(1, 11, ROT), new Pane(1, 19, "corruption.skill.corrosion"), new Pane(1, 9, "corruption.skill.corrosion"),
            new Pane(1, 23, DECEIT), new Pane(1, 15, DECEIT), new Pane(1, 25, "corruption.skill.subversion"), new Pane(1, 17, "corruption.skill.subversion"),
            new Pane(2, 40, "corruption.skill.parasite"), new Pane(2, 22, "corruption.skill.blightbloom"), new Pane(2, 30, "corruption.skill.eyeofdecay"),
            new Pane(3, 40, "corruption.skill.disguise"), new Pane(3, 22, "corruption.skill.mirrorself"),
            new Pane(3, 30, "corruption.skill.unveiled"), new Pane(3, 32, "corruption.skill.stolenstep"),
            new Pane(3, 14, InvertedWorld.SKILL));

    static final String ROT_NAME = "&e&l‹&fζ&e&l› <##3D0A66>ᴘᴀᴛʜ ᴏғ ᴅᴇᴄᴀʏ", DECEIT_NAME = "&e&l‹&fζ&e&l› <##8E7AA8>ᴘᴀᴛʜ ᴏғ ᴅᴇᴄᴇɪᴛ";
    static final List<String> ROT_LORE = List.of("&8&oAll things wither in the end:", "&8&oplague, rot and the restless dead.", "",
            "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##A43FD0>Festering Wounds: &7Milk can't cure the", "&7 poison and wither you inflict, and now and then",
            "&7 they spread to an enemy close by.", "",
            "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##A43FD0>Carrion Feast: &7When an enemy you've", "&7 hurt dies near you, you heal and regain elixir.");
    static final List<String> DECEIT_LORE = List.of("&8&oNothing you see is real:", "&8&oillusions, stolen faces and the reversed plane.", "",
            "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##8E7AA8>Two Faces: &7When a hit drops you low, you", "&7 vanish and leave a decoy of yourself behind, &a⌛ 1m",
            "",
            "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##8E7AA8>Whispering Doubt: &7Enemies near you hear", "&7 whispers, and their sight darkens now and then.");

    static String u(Player p) { return D.u(p); }

    static boolean owns(Player p, String key) { return key != null && D.skill(p, key); }

    public static void menu(Player p, int i) {
        Inventory gui = Gui.create(ID, 6, ID);
        Gui.fill(gui, 45, 53, Items.named(Material.BLACK_STAINED_GLASS_PANE, "&8vvv Previous Page vvv"));
        Gui.fill(gui, 0, 8, Items.named(Material.BLACK_STAINED_GLASS_PANE, "&8^^^ Next Page ^^^"));
        if (i == 1) {
            Gui.set(gui, 45, Items.named(Material.SUNFLOWER, "&e" + Txt.of(Vars.get("points::" + u(p))) + "⌀ Skill Points"));
            Gui.set(gui, 4, Items.named(Material.ARROW, "&eNext Page"));
            Gui.set(gui, 40, Items.named(Material.ENCHANTED_BOOK, "<##513080>💹&f ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##513080>&lᴄᴏʀʀᴜᴘᴛɪᴏɴ", "&8&oAllows spreading and inflicting numerous", "&8&odisorienting and deadly effects.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##551E6D>Plague: &7When affected by damaging debuffs,", "&7 apply the same debuffs to hit enemies.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##551E6D>Child of Corruption: &7You deal increased damage ", "&7 when nearby other players with corruption.", "", "<##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##551E6D>Friend of Foes: &7Recieve reduced", "&7 damage from undead enemies.", ""));
            pathOrb(gui, p, 20, ROT, DECEIT, ROT_NAME, ROT_LORE);
            pathOrb(gui, p, 24, DECEIT, ROT, DECEIT_NAME, DECEIT_LORE);
        } else {
            Gui.set(gui, 49, Items.named(Material.ARROW, "&eLast Page"));
        }
        for (Pane pn : PANES) if (pn.page == i) Gui.set(gui, pn.slot, owns(p, pn.key)
                ? Items.named(Material.LIME_STAINED_GLASS_PANE, "&a✔ Unlocked")
                : Items.named(Material.RED_STAINED_GLASS_PANE, "<##FF0000>❌ Not Unlocked"));
        for (Skill s : SKILLS) if (s.page == i) Gui.set(gui, s.slot, item(p, s));
        Gui.open(p, gui);
    }

    /** the book for a skill: unlocked (with its select / toggle lines), can unlock, or the "previous first" barrier */
    static ItemStack item(Player p, Skill s) {
        List<String> l = new ArrayList<>(s.lore);
        l.add("");
        if (owns(p, s.key)) {
            if (s.tech > 0) { l.add("&fLMB &7to select as &fAbility 1"); l.add("&fRMB &7to select as &fAbility 2"); }
            else if (s.toggle != null) { l.add("&fClick &7to &fToggle"); l.add(D.enabled(p, s.toggle) ? "&7Currently: &a&lON" : "&7Currently: &c&lOFF"); }
            else l.remove(l.size() - 1);
            l.add("");
            return Items.named(Material.ENCHANTED_BOOK, s.name, l.toArray(new String[0]));
        }
        if (!available(p, s)) return Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!");
        l.add("&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ");
        l.add("&8Cost: &e⌀ " + s.cost);
        l.add("");
        return Items.named(Material.BOOK, s.name, l.toArray(new String[0]));
    }

    static boolean available(Player p, Skill s) {
        if (s.path != null && !owns(p, s.path)) return false;
        return s.need == null || owns(p, s.need);
    }

    static void pathOrb(Inventory gui, Player p, int slot, String path, String other, String name, List<String> lore) {
        if (!owns(p, "corruption.skill.concoctions")) {
            Gui.set(gui, slot, Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!"));
            return;
        }
        List<String> l = new ArrayList<>(lore);
        l.add("");
        if (owns(p, path)) {
            l.remove(l.size() - 1);
            Gui.set(gui, slot, Items.named(Material.ENCHANTED_BOOK, name, l.toArray(new String[0])));
            return;
        }
        if (owns(p, other)) {
            l.addAll(List.of("&f&lᴄʟɪᴄᴋ ᴛᴏ sᴡᴀᴘ", "&8Cost: &e⌀ " + PATH_COST, "", "&cWarning: Swapping deletes your current path", "&c and its skills!", ""));
        } else {
            l.addAll(List.of("&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ " + PATH_COST, "", "&cWarning: 2 Paths cannot be unlocked at once!", ""));
        }
        Gui.set(gui, slot, Items.named(Material.BOOK, name, l.toArray(new String[0])));
    }

    /** every skill that belongs to a path (dropped when you swap away from it) */
    public static List<String> pathSkills(String path) {
        List<String> l = new ArrayList<>();
        for (Skill s : SKILLS) if (path.equals(s.path)) l.add(s.key);
        return l;
    }

    static void reopen(Player p, int page, boolean levelUp) {
        Gui.close(p);
        Sched.later(1, () -> {
            if (levelUp) Fx.sound("entity.player.levelup", 1, 1, p);
            menu(p, page);
        });
    }

    static boolean pay(Player p, int cost) {
        if (!Vars.gt("points::" + u(p), cost - 1)) {
            Fx.soundTo("block.anvil.land", 0.3, 1, p);
            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
            return false;
        }
        Vars.sub("points::" + u(p), cost);
        return true;
    }

    static int pageOf(Inventory top) {
        ItemStack it = top.getItem(4);
        if (Items.is(it, Material.ARROW)) return 1;
        // pages 2 and 3 have the same frame: tell them apart by what's in slot 31
        ItemStack r = top.getItem(31);
        for (Skill s : SKILLS) if (s.page == 3 && s.slot == 31 && r != null && (Wm.nameIs(r, s.name))) return 3;
        for (Skill s : SKILLS) if (s.page == 2 && s.slot == 31 && r != null && (Wm.nameIs(r, s.name))) return 2;
        // a barrier there: look at the others
        for (Skill s : SKILLS) if (s.page != 1) {
            ItemStack x = top.getItem(s.slot);
            if (x != null && Wm.nameIs(x, s.name)) return s.page;
        }
        return 2;
    }

    @EventHandler
    public void click(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!Gui.is(top, ID)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != top) return;
        int slot = e.getSlot();
        int page = pageOf(top);
        if (page == 1 && slot >= 0 && slot <= 8) {
            if (owns(p, ROT)) reopen(p, 2, false);
            else if (owns(p, DECEIT)) reopen(p, 3, false);
            else {
                Fx.soundTo("block.anvil.land", 0.3, 1, p);
                Txt.send(p, "<##FF0000>You must first unlock a &ePath");
            }
            return;
        }
        if (page != 1 && slot >= 45 && slot <= 53) {
            reopen(p, 1, false);
            return;
        }
        if (page == 1 && (slot == 20 || slot == 24)) {
            if (!owns(p, "corruption.skill.concoctions")) return;
            String path = slot == 20 ? ROT : DECEIT, other = slot == 20 ? DECEIT : ROT;
            if (owns(p, path)) return;
            if (!pay(p, PATH_COST)) return;
            ItemStack cur = e.getCurrentItem();
            if (owns(p, other)) {
                Vars.listRemove("skills::" + u(p), other);
                for (String s : pathSkills(other)) Vars.listRemove("skills::" + u(p), s);
                Vars.deleteList("technique::" + u(p));
                Txt.send(p, "<##A1FFFF>You swapped to the " + Core.legacyName(cur) + " <##A1FFFF>for &e" + PATH_COST + "⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + u(p))) + "⌀");
            } else {
                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(cur) + " <##A1FFFF>for &e" + PATH_COST + "⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + u(p))) + "⌀");
            }
            Vars.listAdd("skills::" + u(p), path);
            Gui.close(p);
            Sched.later(1, () -> {
                Fx.sound("entity.player.levelup", 1, 1, p);
                Fx.sound("item.totem.use", 1, 0.7, p);
                menu(p, 1);
            });
            return;
        }
        for (Skill s : SKILLS) {
            if (s.page != page || s.slot != slot) continue;
            ItemStack cur = e.getCurrentItem();
            if (cur == null || !Wm.nameIs(cur, s.name)) return;
            if (!owns(p, s.key)) {
                if (!available(p, s) || !pay(p, s.cost)) return;
                Txt.send(p, "<##A1FFFF>You have unlocked " + Core.legacyName(cur) + " <##A1FFFF>for &e" + s.cost + "⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + u(p))) + "⌀");
                Vars.listAdd("skills::" + u(p), s.key);
                if (s.toggle != null) {
                    Vars.listRemove("enabled::" + u(p), s.toggle);
                    Vars.listAdd("enabled::" + u(p), s.toggle);
                }
                reopen(p, page, true);
                return;
            }
            if (s.tech > 0) {
                int n = e.isRightClick() ? 2 : e.isLeftClick() ? 1 : 0;
                if (n == 0) return;
                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                Vars.listRemove("technique::" + u(p), s.tech);
                Vars.set("technique::" + u(p) + "::" + n, s.tech);
                Txt.send(p, "<##A1FFFF>You have swapped your &fAbility " + n + "<##A1FFFF> to " + Core.techName(p, n));
            } else if (s.toggle != null) {
                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
                boolean on = D.enabled(p, s.toggle);
                Vars.listRemove("enabled::" + u(p), s.toggle);
                if (!on) Vars.listAdd("enabled::" + u(p), s.toggle);
                Sched.later(1, () -> menu(p, page));
            }
            return;
        }
    }
}
