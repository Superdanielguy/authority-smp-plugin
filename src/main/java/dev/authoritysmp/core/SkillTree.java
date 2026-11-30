package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import dev.authoritysmp.auth.CorruptionMenu;
import dev.authoritysmp.auth.HeatMenu;
import dev.authoritysmp.auth.LifeMenu;
import dev.authoritysmp.auth.SkyMenu;
import dev.authoritysmp.auth.WrathMenu;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.flattener.ComponentFlattener;
import net.kyori.adventure.text.flattener.FlattenerListener;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * The skill tree screen of the Authority mod. Nothing about the skills is redefined here: the server builds the same
 * menu pages as /skilltree always did (without opening them), sends what is on them to the mod, which draws them as a
 * star map; a click on an orb is replayed on that menu page, so costs, requirements, paths, toggles and ability slots
 * all go through the exact same code as the old chest menu.
 */
public final class SkillTree implements Listener, PluginMessageListener {
    public static final String ACT = "authority:act";

    /** players with the skill tree screen open */
    static final Set<UUID> OPEN = new HashSet<>();
    /** when each player last clicked an orb (menus reopened right after a click refresh the screen) */
    static final Map<UUID, Long> LAST_CLICK = new HashMap<>();
    /** menus being built for the screen (not opened) */
    static final Map<UUID, Deque<Inventory>> CAPTURE = new HashMap<>();
    static final Set<UUID> RESEND = new HashSet<>();

    /** other menus that are part of the tree (Sky's ultimate pages), refreshed instead of opened */
    static final Set<String> TREE_MENUS = Set.of("<##FFE02E>Storm Sovereign", "<##BFE8FF>Seraphic Descent");

    // ------------------------------------------------------------------ boons

    /** a boon: needs `need` (a skill), sits next to the orb whose name has `anchor`; each one cuts ability cooldowns by a percentage */
    record Boon(int auth, int idx, String need, String anchor, String path) {}

    static final int BOON_COST = 10;
    /** each boon cuts ability cooldowns by this much */
    static final double BOON_EACH = 0.10;

    static final List<Boon> BOONS = List.of(
            new Boon(1, 1, "wrath.skill.offensiveengagement", "ᴏғғᴇɴsɪᴠᴇ ᴇɴɢᴀɢᴇᴍᴇɴᴛ", ""),
            new Boon(1, 2, "wrath.skill.lacerate", "ʟᴀᴄᴇʀᴀᴛᴇ", "Passion"),
            new Boon(1, 3, "wrath.skill.vendetta", "ᴠᴇɴᴅᴇᴛᴛᴀ", "Passion"),
            new Boon(1, 4, "wrath.skill.miserymirror", "ᴍɪʀʀᴏʀ ᴏғ ᴍɪsᴇʀʏ", "Indignation"),
            new Boon(1, 5, "wrath.skill.lethalspite", "ʟᴇᴛʜᴀʟ sᴘɪᴛᴇ", "Indignation"),
            new Boon(2, 1, "heat.skill.temperate", "ᴛᴇᴍᴘᴇʀᴀᴛᴇ", ""),
            new Boon(2, 2, "heat.skill.flamepiercer", "ғʟᴀᴍᴇ ᴘɪᴇʀᴄᴇʀ", "Flame"),
            new Boon(2, 3, "heat.skill.infernalbody", "ɪɴғᴇʀɴᴀʟ ʙᴏᴅʏ", "Flame"),
            new Boon(2, 4, "heat.skill.frostpiercer", "ғʀᴏsᴛ ᴘɪᴇʀᴄᴇʀ", "Frost"),
            new Boon(2, 5, "heat.skill.frostring", "ғʀᴏsᴛ ʀɪɴɢ", "Frost"),
            new Boon(3, 1, "sky.skill.billow", "ʙɪʟʟᴏᴡ", ""),
            new Boon(3, 2, "sky.skill.strafe", "sᴛʀᴀғᴇ", ""),
            new Boon(3, 3, "sky.skill.aspirus", "ᴀsᴘɪʀᴜs", ""),
            new Boon(4, 1, "life.skill.germination", "ɢᴇʀᴍɪɴᴀᴛɪᴏɴ", ""),
            new Boon(4, 2, "life.skill.vinegrasp", "ᴠɪɴᴇ ɢʀᴀsᴘ", "Verdancy"),
            new Boon(4, 3, "life.skill.briarprison", "ʙʀɪᴀʀ ᴘʀɪsᴏɴ", "Verdancy"),
            new Boon(4, 4, "life.skill.lifechain", "sᴏᴜʟ ᴄʜᴀɪɴ", "Vitality"),
            new Boon(4, 5, "life.skill.lifedrainer", "ʟɪғᴇ ᴅʀᴀɪɴᴇʀ", "Vitality"),
            new Boon(5, 1, "corruption.skill.corrosion", "ᴄᴏʀʀᴏsɪᴏɴ", "Decay"),
            new Boon(5, 2, "corruption.skill.subversion", "sᴜʙᴠᴇʀsɪᴏɴ", "Deceit"),
            new Boon(5, 3, "corruption.skill.unveiled", "ᴜɴᴠᴇɪʟᴇᴅ", "Deceit"),
            new Boon(5, 4, "corruption.skill.blightbloom", "ʙʟɪɢʜᴛ ʙʟᴏᴏᴍ", "Decay"));

    static String boonKey(Boon b) { return "boon." + b.auth + "." + b.idx; }


    /** one boon's cut, as a fraction */
    static double boonEach(int auth) { return BOON_EACH; }

    /** how much faster this player's ability cooldowns tick down from their boons, as a fraction (0.10 = 10% faster) */
    public static double boonReduction(Player p, Integer auth) {
        if (auth == null) return 0;
        int n = 0;
        for (Boon b : BOONS) if (b.auth == auth && D.skill(p, boonKey(b))) n++;
        return n * boonEach(auth);
    }

    static void buyBoon(Player p, int auth, int idx) {
        if (auth != myAuth(p)) return;
        Boon b = BOONS.stream().filter(x -> x.auth == auth && x.idx == idx).findFirst().orElse(null);
        if (b == null || D.skill(p, boonKey(b))) return;
        if (!D.skill(p, b.need)) {
            Txt.send(p, "<##FF0000>Unlock the skill before this boon first!");
            Fx.soundTo("block.anvil.land", 0.3, 1, p);
            return;
        }
        if (!Vars.gt("points::" + D.u(p), BOON_COST - 1)) {
            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
            Fx.soundTo("block.anvil.land", 0.3, 1, p);
            return;
        }
        Vars.sub("points::" + D.u(p), BOON_COST);
        Vars.listAdd("skills::" + D.u(p), boonKey(b));
        Txt.send(p, "<##A1FFFF>You have unlocked a &eBoon <##A1FFFF>for &e" + BOON_COST + "⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
        Fx.sound("entity.player.levelup", 1, 1.3, p);
    }

    static void writeBoons(DataOutputStream o, Player p, Auth a, boolean mine) throws IOException {
        List<Boon> bs = BOONS.stream().filter(b -> b.auth == a.id).toList();
        o.writeByte(bs.size());
        for (Boon b : bs) {
            boolean has = mine && D.skill(p, boonKey(b)), can = mine && D.skill(p, b.need);
            o.writeByte(b.idx);
            o.writeUTF(b.anchor);
            o.writeByte(has ? 2 : can ? 1 : 0);
            String rgb = String.format("%06X", a.rgb);
            writeText(o, Txt.c("&e&l‹&f✦&e&l› <##" + rgb + ">ʙᴏᴏɴ ᴏғ " + a.name.toLowerCase().chars()
                    .mapToObj(c -> String.valueOf(smallCap((char) c))).reduce("", String::concat)));
            List<String> lore = new ArrayList<>(List.of("&8&oA small blessing of your authority.", "",
                    "&7- &fAbility cooldowns tick down &a" + Math.round(boonEach(a.id) * 100) + "%&7 faster.",
                    "&7 Stacks with your other boons.", ""));
            if (!b.path.isEmpty()) lore.add("&7Path: &f" + b.path);
            // like the skills: the unlock line only shows when you can actually unlock it
            if (has) lore.add("&a✔ Unlocked");
            else if (can) {
                lore.add("&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ");
                lore.add("&8Cost: &e⌀ " + BOON_COST);
            }
            while (!lore.isEmpty() && lore.get(lore.size() - 1).isEmpty()) lore.remove(lore.size() - 1);
            o.writeShort(lore.size());
            for (String l : lore) writeText(o, Txt.c(l));
        }
    }

    static char smallCap(char c) {
        String from = "abcdefghijklmnopqrstuvwxyz", to = "ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ";
        int i = from.indexOf(c);
        return i < 0 ? c : to.charAt(i);
    }

    // ------------------------------------------------------------------ choosing an authority (instead of the /patron chest menu)

    /** opens the star map so a player without an authority picks one by clicking its star */
    public static void openChoose(Player p) {
        OPEN.add(p.getUniqueId());
        send(p, true);
    }

    static int switchCost() { return Math.max(0, AuthorityPlugin.get().getConfig().getInt("authority-switch-cost", 50)); }

    /** switching to another authority from the star map: costs skill points and resets the player's skills, like /patron */
    static void switchTo(Player p, int auth) {
        int cur = myAuth(p);
        if (cur == 0 || auth == cur || auth < 1 || auth > 5) return;
        int cost = switchCost();
        if (!Vars.gt("points::" + D.u(p), cost - 1)) {
            Txt.send(p, "<##FF0000>You need &e" + cost + "⌀ Skill Points <##FF0000>to switch authorities.");
            Fx.soundTo("block.anvil.land", 0.3, 1, p);
            return;
        }
        Vars.sub("points::" + D.u(p), cost);
        dev.authoritysmp.Core.resetAttributes(p);
        Vars.deleteList("skills::" + D.u(p));
        Vars.deleteList("enabled::" + D.u(p));
        dev.authoritysmp.Core.choosePatron(p, auth);
        Txt.send(p, "<##A1FFFF>Switching cost &e" + cost + "⌀<##A1FFFF>, you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
    }

    static void choose(Player p, int auth) {
        if (myAuth(p) != 0 || auth < 1 || auth > 5) return;
        dev.authoritysmp.Core.choosePatron(p, auth);
        send(p, false);
    }

    record Auth(int id, String name, int rgb, String menuId, BiConsumer<Player, Integer> menu) {}

    static final List<Auth> AUTHS = List.of(
            new Auth(1, "WRATH", 0xFF2A2A, "<##FF1F1F>Wrath", WrathMenu::menu),
            new Auth(2, "HEAT", 0xFFA42B, "<##FFB42B>Heat", HeatMenu::menu),
            // Sky's two paths each lead to their ultimate's own menu (101 = Seraphic Descent, 102 = Storm Sovereign)
            new Auth(3, "SKY", 0x8FD8FF, "&fSky", (p, n) -> {
                if (n == 101) dev.authoritysmp.auth.SkyUlt.menuSeraph(p);
                else if (n == 102) dev.authoritysmp.auth.SkyUlt.menuTempest(p);
                else SkyMenu.menu(p, n);
            }),
            new Auth(4, "LIFE", 0x5BFF3A, "<##50FF2B>Life", LifeMenu::menu),
            new Auth(5, "CORRUPTION", 0xA55BFF, "<##513080>Corruption", CorruptionMenu::menu));

    public static void enable(AuthorityPlugin pl) {
        Bukkit.getMessenger().registerIncomingPluginChannel(pl, ACT, new SkillTree());
        Bukkit.getPluginManager().registerEvents(new SkillTree(), pl);
    }

    // ------------------------------------------------------------------ hooks used by Gui

    /** true when a menu should not really be opened, and gives it to the skill tree instead */
    static boolean intercept(Player p, Inventory inv) {
        UUID u = p.getUniqueId();
        Deque<Inventory> c = CAPTURE.get(u);
        if (c != null) {
            c.add(inv);
            return true;
        }
        if (!OPEN.contains(u)) return false;
        Long t = LAST_CLICK.get(u);
        boolean fromClick = t != null && System.currentTimeMillis() - t < 1500;
        String id = Gui.id(inv);
        boolean main = AUTHS.stream().anyMatch(a -> a.menuId.equals(id)) || TREE_MENUS.contains(id);
        if (fromClick && main) {
            // a page refreshed after a click: refresh the screen instead
            resendSoon(p);
            return true;
        }
        // anything else (an ultimate menu, a menu from another command) opens as a normal chest menu
        OPEN.remove(u);
        return false;
    }

    /** closing the menu while the screen is open does nothing (there is no chest menu to close) */
    static boolean keepOpen(Player p) {
        UUID u = p.getUniqueId();
        return CAPTURE.containsKey(u) || OPEN.contains(u);
    }

    // ------------------------------------------------------------------ opening

    public static boolean canOpen(Player p) { return ModNet.visuals() && ModNet.hasMod(p); }

    public static void open(Player p) {
        OPEN.add(p.getUniqueId());
        send(p, true);
    }

    static void resendSoon(Player p) {
        if (!RESEND.add(p.getUniqueId())) return;
        Sched.later(2, () -> {
            RESEND.remove(p.getUniqueId());
            if (p.isOnline() && OPEN.contains(p.getUniqueId())) send(p, false);
        });
    }

    static int myAuth(Player p) {
        Integer a = D.auth(p);
        return a == null ? 0 : a;
    }

    /** the menu pages this player can reach right now (page 1, then the page its path or skill opens) */
    static List<Integer> pages(Player p, int auth) {
        List<Integer> l = new ArrayList<>();
        l.add(1);
        switch (auth) {
            case 1 -> { if (D.skill(p, "wrath.path.indignation")) l.add(2); else if (D.skill(p, "wrath.path.passion")) l.add(3); }
            case 2 -> { if (D.skill(p, "heat.path.flame")) l.add(2); else if (D.skill(p, "heat.path.frost")) l.add(3); }
            case 3 -> {
                if (D.skill(p, "sky.skill.billow")) l.add(2);
                if (D.skill(p, "sky.skill.seraphicdescent")) l.add(101);
                if (D.skill(p, "sky.skill.judgmenttempest")) l.add(102);
            }
            case 4 -> { if (D.skill(p, "life.path.verdancy")) l.add(2); else if (D.skill(p, "life.path.vitality")) l.add(3); }
            case 5 -> { if (D.skill(p, "corruption.path.rot")) l.add(2); else if (D.skill(p, "corruption.path.deceit")) l.add(3); }
            default -> {}
        }
        return l;
    }

    /** every page of an authority's tree (paths you didn't pick included, so the whole tree can be seen) */
    static int[] allPages(int auth) {
        return switch (auth) {
            case 1, 2, 4, 5 -> new int[]{1, 2, 3};
            case 3 -> new int[]{1, 2, 101, 102};
            default -> new int[]{1, 2};
        };
    }

    /** which way a page branches off page 1: -1 left path, 1 right path, 0 straight on (same side as its path orb) */
    static int side(int auth, int page) {
        if (page == 1) return 0;
        return switch (auth) {
            case 1 -> page == 3 ? -1 : 1;   // passion (left) / indignation (right)
            case 2, 4, 5 -> page == 2 ? -1 : 1; // flame, verdancy, rot (left) / frost, vitality, deceit (right)
            case 3 -> page == 101 ? -1 : page == 102 ? 1 : 0; // wind (left) / lightning (right), after page 2
            default -> 0;
        };
    }

    /** skills that come after another skill on the same page (authority:page:slot -> slot), for the map's lines */
    static final Map<String, Integer> AFTER = Map.of(
            "4:2:33", 24,  // Briar Prison after Berry Snare
            "4:3:29", 100, // Soul Chain branches straight off the Path of Vitality (100 = off the path itself)
            "4:2:13", 33,  // Coming Soon at the end of Verdancy
            "4:3:13", 29,  // Coming Soon at the end of Vitality
            "2:2:11", 15,  // Coming Soon at the end of Flame (after Infernal Body, not Remote Detonation)
            "2:2:29", 31,  // Remote Detonation branches off Hestia's Domain, before Blazing Jets (keeps Flame short)
            "2:3:33", 31,  // Frozen Serum branches off Habitual Cold (its pane doesn't touch the rest of the page)
            "4:2:24", 31); // Berry Snare, an extension of Vine Grasp

    /** a menu instruction at the bottom of an unlocked skill's lore ("LMB to select as Ability 1", "Click to Toggle"...) */
    static boolean menuLine(String plain) {
        String t = plain.trim();
        return t.startsWith("LMB to") || t.startsWith("RMB to") || t.startsWith("Click to") || t.startsWith("Currently:") || t.contains("ᴄʟɪᴄᴋ ᴛᴏ");
    }

    /** every skill of each authority (to see what the menu hides behind its placeholders) */
    static final Map<Integer, List<String>> ALL_SKILLS = Map.of(
            1, List.of("wrath.path.indignation", "wrath.path.passion", "wrath.skill.bloodmanipulation", "wrath.skill.crimsoncells", "wrath.skill.crimsonscale",
                    "wrath.skill.ichor", "wrath.skill.lacerate", "wrath.skill.lethalspite", "wrath.skill.lifeblood", "wrath.skill.miserymirror",
                    "wrath.skill.offensiveengagement", "wrath.skill.onslaught", "wrath.skill.riversofresentment", "wrath.skill.slashingrebound",
                    "wrath.skill.vendetta", "wrath.upgrade.powergrab"),
            2, List.of("heat.path.flame", "heat.path.frost", "heat.skill.blazingjets", "heat.skill.fireimmunity", "heat.skill.flamepiercer",
                    "heat.skill.frostpiercer", "heat.skill.frostring", "heat.skill.frozenserum", "heat.skill.habitualcold", "heat.skill.hestia",
                    "heat.skill.infernalbody", "heat.skill.remotedetonation", "heat.skill.temperate", "heat.skill.absolutezero"),
            3, List.of("sky.path.lightning", "sky.path.wind", "sky.skill.aspirus", "sky.skill.billow", "sky.skill.judgmenttempest",
                    "sky.skill.seraphicdescent", "sky.skill.strafe", "sky.skill.whirlwind", "sky.skill.windmanipulation", "sky.skill.windpreservation",
                    "sky.ult.storm.flashstep", "sky.ult.storm.tempest", "sky.ult.storm.barrage", "sky.ult.seraph.superjump", "sky.ult.seraph.axesmash", "sky.ult.seraph.kingsrule"),
            4, List.of("life.path.verdancy", "life.path.vitality", "life.skill.berrysnare", "life.skill.bloomcycle", "life.skill.briarprison", "life.skill.germination",
                    "life.skill.lifechain", "life.skill.lifedrainer", "life.skill.persistence", "life.skill.vinegrasp"),
            5, List.of("corruption.path.rot", "corruption.path.deceit", "corruption.skill.blightbloom", "corruption.skill.eyeofdecay",
                    "corruption.skill.mirrorself", "corruption.skill.stolenstep", "corruption.skill.concoctions", "corruption.skill.corrosion", "corruption.skill.disguise", "corruption.skill.evilfriend",
                    "corruption.skill.parasite", "corruption.skill.subversion", "corruption.skill.unveiled", "corruption.skill.invertedworld"));

    /**
     * builds the page as if the player had every skill of the authority, to read the real skill behind each
     * "previous must be unlocked first" placeholder; the player's skill list is put back exactly as it was
     */
    /** the two paths of each authority: a menu only shows one path's skills at a time */
    static final Map<Integer, String[]> PATHS = Map.of(
            1, new String[]{"wrath.path.passion", "wrath.path.indignation"},
            2, new String[]{"heat.path.flame", "heat.path.frost"},
            3, new String[]{"sky.path.wind", "sky.path.lightning"},
            4, new String[]{"life.path.verdancy", "life.path.vitality"},
            5, new String[]{"corruption.path.rot", "corruption.path.deceit"});

    /** the page with everything unlocked: once down each path */
    static List<Inventory> reveals(Player p, Auth a, int n) {
        List<Inventory> l = new ArrayList<>();
        String[] pair = PATHS.get(a.id);
        if (pair == null) {
            Inventory r = buildReveal(p, a, n, null);
            if (r != null) l.add(r);
        } else for (String skip : pair) {
            Inventory r = buildReveal(p, a, n, skip);
            if (r != null) l.add(r);
        }
        return l;
    }

    /** builds page n as if every skill but `skip` were unlocked, then puts the player's skills back */
    static Inventory buildReveal(Player p, Auth a, int n, String skip) {
        String key = "skills::" + D.u(p);
        java.util.LinkedHashMap<String, Object> saved = Vars.entries(key);
        try {
            if (skip != null && Vars.contains(key, skip)) Vars.listRemove(key, skip);
            for (String sk : ALL_SKILLS.getOrDefault(a.id, List.of())) if (!sk.equals(skip) && !Vars.contains(key, sk)) Vars.listAdd(key, sk);
            return build(p, a, n);
        } finally {
            Vars.deleteList(key);
            for (Map.Entry<String, Object> e : saved.entrySet()) Vars.set(key + "::" + e.getKey(), e.getValue());
        }
    }

    /** builds menu page n of an authority for this player without opening it */
    static Inventory build(Player p, Auth a, int n) {
        UUID u = p.getUniqueId();
        Deque<Inventory> c = new ArrayDeque<>();
        CAPTURE.put(u, c);
        try {
            a.menu.accept(p, n);
        } catch (Throwable t) {
            AuthorityPlugin.get().getLogger().warning("skill tree: building " + a.name + " page " + n + " failed: " + t);
        } finally {
            CAPTURE.remove(u);
        }
        for (Inventory inv : c) if (a.menuId.equals(Gui.id(inv))) return inv;
        return c.isEmpty() ? null : c.peekFirst();
    }

    // ------------------------------------------------------------------ the packet (id 30 on authority:fx)

    /** what an item on a menu page is: 0 skip, 1 locked-but-open skill (book), 2 unlocked (enchanted book),
     *  3 not reachable yet (barrier), 4 unlocked link (lime pane), 5 locked link (red pane), 6 other item */
    static int kind(ItemStack i) {
        if (i == null) return 0;
        Material m = i.getType();
        if (m.isAir() || m == Material.BLACK_STAINED_GLASS_PANE || m == Material.ARROW || m == Material.SUNFLOWER) return 0;
        if (m == Material.BOOK) return 1;
        if (m == Material.ENCHANTED_BOOK) return 2;
        if (m == Material.BARRIER) return 3;
        if (m == Material.LIME_STAINED_GLASS_PANE) return 4;
        if (m == Material.RED_STAINED_GLASS_PANE) return 5;
        return 6;
    }

    static void send(Player p, boolean opening) {
        tidy(p);
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream o = new DataOutputStream(b);
            o.writeByte(30);
            o.writeBoolean(opening);
            int mine = myAuth(p);
            o.writeByte(mine);
            o.writeUTF(Txt.of(Vars.get("points::" + D.u(p))));
            o.writeShort(switchCost());
            o.writeByte(AUTHS.size());
            for (Auth a : AUTHS) {
                o.writeByte(a.id);
                o.writeUTF(a.name);
                o.writeInt(a.rgb);
                List<Inventory> invs = new ArrayList<>();
                List<Integer> nums = new ArrayList<>();
                List<Integer> open = pages(p, a.id);
                for (int n : allPages(a.id)) {
                    Inventory inv = build(p, a, n);
                    if (inv == null) continue;
                    invs.add(inv);
                    nums.add(n);
                }
                o.writeByte(invs.size());
                for (int k = 0; k < invs.size(); k++) {
                    Inventory inv = invs.get(k);
                    o.writeByte(nums.get(k));
                    o.writeByte(side(a.id, nums.get(k)));
                    o.writeBoolean(a.id == mine && open.contains(nums.get(k)));
                    // "previous must be unlocked first" placeholders show the real skill behind them, locked; and
                    // whatever the page shows once everything (down either path) is unlocked is always on the map,
                    // so the tree keeps the same shape whatever you've unlocked
                    List<Inventory> reveals = reveals(p, a, nums.get(k));
                    List<Integer> slots = new ArrayList<>();
                    Map<Integer, ItemStack> shown = new HashMap<>();
                    Map<Integer, Integer> forced = new HashMap<>();
                    for (int s = 0; s < inv.getSize(); s++) {
                        ItemStack it = inv.getItem(s);
                        int ck = kind(it);
                        if (ck == 3 || ck == 0) {
                            ItemStack real = null;
                            boolean link = false;
                            for (Inventory r : reveals) {
                                ItemStack ri = r.getItem(s);
                                int rk = kind(ri);
                                if (rk == 1 || rk == 2) { real = ri; break; }
                                if ((rk == 4 || rk == 5) && ck == 0) link = true;
                            }
                            if (real != null) {
                                it = real;
                                forced.put(s, 3);
                            } else if (link) {
                                it = new ItemStack(Material.RED_STAINED_GLASS_PANE);
                                forced.put(s, 5);
                            } else continue;
                        }
                        slots.add(s);
                        shown.put(s, it);
                    }
                    o.writeShort(slots.size());
                    for (int s : slots) {
                        ItemStack it = shown.get(s);
                        boolean hidden = forced.getOrDefault(s, -1) == 3;
                        o.writeByte(s);
                        o.writeByte(forced.containsKey(s) ? forced.get(s) : kind(it));
                        o.writeByte(AFTER.getOrDefault(a.id + ":" + nums.get(k) + ":" + s, -1));
                        ItemMeta m = it.getItemMeta();
                        writeText(o, m == null ? null : m.displayName());
                        List<Component> lore = m == null ? null : m.lore();
                        List<Component> keep = new ArrayList<>();
                        if (lore != null) for (Component c : lore) {
                            String pl = Txt.plain(c);
                            // the revealed copy is the unlocked version: leave out its "click to select / toggle" lines
                            // (only those: "Using RMB on water..." in the middle of a skill's lore stays)
                            if (hidden && menuLine(pl)) continue;
                            keep.add(c);
                            if (keep.size() >= 60) break;
                        }
                        while (hidden && !keep.isEmpty() && Txt.plain(keep.get(keep.size() - 1)).isBlank()) keep.remove(keep.size() - 1);
                        o.writeShort(keep.size());
                        for (Component c : keep) writeText(o, c);
                    }
                }
                writeBoons(o, p, a, a.id == mine);
            }
            p.sendPluginMessage(AuthorityPlugin.get(), ModNet.CHANNEL, b.toByteArray());
        } catch (IOException ignored) {}
    }

    /** a text as runs of (text, colour, bold/italic/...) so the mod can draw it with the same colours */
    static void writeText(DataOutputStream o, Component c) throws IOException {
        List<Object[]> runs = new ArrayList<>();
        if (c != null) {
            Deque<Style> stack = new ArrayDeque<>();
            stack.push(Style.empty());
            ComponentFlattener.basic().flatten(c, new FlattenerListener() {
                @Override
                public void pushStyle(Style style) { stack.push(stack.peek().merge(style)); }

                @Override
                public void component(String text) {
                    if (text.isEmpty()) return;
                    Style s = stack.peek();
                    int rgb = s.color() == null ? -1 : s.color().value();
                    int f = 0;
                    if (s.decoration(TextDecoration.BOLD) == TextDecoration.State.TRUE) f |= 1;
                    if (s.decoration(TextDecoration.ITALIC) == TextDecoration.State.TRUE) f |= 2;
                    if (s.decoration(TextDecoration.UNDERLINED) == TextDecoration.State.TRUE) f |= 4;
                    if (s.decoration(TextDecoration.STRIKETHROUGH) == TextDecoration.State.TRUE) f |= 8;
                    runs.add(new Object[]{text, rgb, f});
                }

                @Override
                public void popStyle(Style style) { if (stack.size() > 1) stack.pop(); }
            });
        }
        o.writeShort(runs.size());
        for (Object[] r : runs) {
            String t = (String) r[0];
            o.writeUTF(t.length() > 8000 ? t.substring(0, 8000) : t);
            o.writeInt((Integer) r[1]);
            o.writeByte((Integer) r[2]);
        }
    }

    // ------------------------------------------------------------------ clicks from the mod (authority:act)

    @Override
    public void onPluginMessageReceived(String channel, Player p, byte[] data) {
        if (!ACT.equals(channel)) return;
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            int action = in.readByte();
            int[] v = new int[4];
            if (action == 1) for (int i = 0; i < 4; i++) v[i] = in.readByte();
            if (action == 4 || action == 6) v[0] = in.readByte();
            if (action == 5) { v[0] = in.readByte(); v[1] = in.readByte(); }
            if (action == 7) { v[0] = in.readInt(); v[1] = in.readInt(); }
            if (action == 8 || action == 9) { v[0] = in.readInt(); v[1] = in.readInt(); v[2] = in.readInt(); }
            // run it on the main thread, like a normal menu click
            Bukkit.getScheduler().runTask(AuthorityPlugin.get(), () -> {
                if (!p.isOnline()) return;
                switch (action) {
                    case 1 -> click(p, v[0], v[1], v[2], v[3]);
                    case 2 -> {
                        OPEN.remove(p.getUniqueId());
                        // closed without picking an authority: ask again, like the old chest menu did
                        if (myAuth(p) == 0) Sched.later(20, () -> {
                            if (p.isOnline() && myAuth(p) == 0 && !OPEN.contains(p.getUniqueId())) dev.authoritysmp.Core.selectPatron(p);
                        });
                    }
                    case 4 -> choose(p, v[0]);
                    case 6 -> { switchTo(p, v[0]); send(p, false); }
                    case 5 -> { buyBoon(p, v[0], v[1]); send(p, false); }
                    case 7 -> ModSync.reply(p, v[0], v[1]);
                    case 8 -> dev.authoritysmp.auth.LifeSnare.dug(p, v[0], v[1], v[2]);
                    case 9 -> dev.authoritysmp.auth.Heat.frostFluidAt(p, v[0], v[1], v[2]);
                    case 3 -> { if (OPEN.contains(p.getUniqueId())) send(p, false); }
                    default -> {}
                }
            });
        } catch (IOException | RuntimeException ignored) {}
    }

    static void click(Player p, int auth, int page, int slot, int button) {
        UUID u = p.getUniqueId();
        if (!OPEN.contains(u)) return;
        // only your own authority's tree can be changed, and only pages you can reach
        if (auth != myAuth(p) || !pages(p, auth).contains(page)) { send(p, false); return; }
        Auth a = AUTHS.stream().filter(x -> x.id == auth).findFirst().orElse(null);
        if (a == null) return;
        Inventory top = build(p, a, page);
        if (top == null || slot < 0 || slot >= top.getSize()) return;
        ClickType ct = switch (button) {
            case 1 -> ClickType.RIGHT;
            case 2 -> ClickType.SHIFT_LEFT;
            case 3 -> ClickType.SHIFT_RIGHT;
            default -> ClickType.LEFT;
        };
        LAST_CLICK.put(u, System.currentTimeMillis());
        InventoryClickEvent e = new InventoryClickEvent(view(p, top), InventoryType.SlotType.CONTAINER, slot, ct, InventoryAction.PICKUP_ALL);
        Bukkit.getPluginManager().callEvent(e);
        resendSoon(p);
        Sched.later(4, () -> { if (p.isOnline() && OPEN.contains(u)) send(p, false); });
    }

    /** a stand-in for the open chest menu, so the menu's own click handler can run */
    static InventoryView view(Player p, Inventory top) {
        return (InventoryView) Proxy.newProxyInstance(InventoryView.class.getClassLoader(), new Class<?>[]{InventoryView.class}, (proxy, m, args) -> {
            String n = m.getName();
            switch (n) {
                case "getTopInventory": return top;
                case "getBottomInventory": return p.getInventory();
                case "getPlayer": return p;
                case "getType": return top.getType();
                case "getInventory": {
                    int raw = (Integer) args[0];
                    return raw >= 0 && raw < top.getSize() ? top : raw < 0 ? null : p.getInventory();
                }
                case "convertSlot": return args[0];
                case "getItem": {
                    int raw = (Integer) args[0];
                    return raw >= 0 && raw < top.getSize() ? top.getItem(raw) : null;
                }
                case "setItem": {
                    int raw = (Integer) args[0];
                    if (raw >= 0 && raw < top.getSize()) top.setItem(raw, (ItemStack) args[1]);
                    return null;
                }
                case "countSlots": return top.getSize() + p.getInventory().getSize();
                case "getSlotType": return InventoryType.SlotType.CONTAINER;
                case "getCursor": return new ItemStack(Material.AIR);
                case "getTitle": case "getOriginalTitle": return "";
                case "hashCode": return System.identityHashCode(proxy);
                case "equals": return proxy == args[0];
                case "toString": return "SkillTreeView";
                default: break;
            }
            Class<?> r = m.getReturnType();
            if (r == boolean.class) return false;
            if (r == int.class) return 0;
            if (r == long.class) return 0L;
            if (r == float.class) return 0f;
            if (r == double.class) return 0d;
            if (r == short.class) return (short) 0;
            if (r == byte.class) return (byte) 0;
            if (r == char.class) return (char) 0;
            return null;
        });
    }

    // ------------------------------------------------------------------ keeping a tree consistent

    /** each path and the skills/upgrades that only exist down it */
    static final Map<String, List<String>> PATH_ONLY = Map.of(
            "wrath.path.passion", List.of("wrath.skill.vendetta", "wrath.skill.lacerate", "wrath.skill.lifeblood", "wrath.skill.crimsoncells",
                    "wrath.skill.onslaught", "wrath.skill.bloodmanipulation"),
            "wrath.path.indignation", List.of("wrath.skill.miserymirror", "wrath.skill.crimsonscale", "wrath.skill.slashingrebound",
                    "wrath.skill.lethalspite", "wrath.skill.ichor", "wrath.skill.riversofresentment"),
            "heat.path.flame", List.of("heat.skill.flamepiercer", "heat.skill.hestia", "heat.skill.remotedetonation", "heat.skill.blazingjets",
                    "heat.skill.infernalbody"),
            "heat.path.frost", List.of("heat.skill.frostpiercer", "heat.skill.habitualcold", "heat.skill.frozenserum", "heat.skill.frostring", "heat.skill.absolutezero"),
            "sky.path.wind", List.of("sky.skill.seraphicdescent", "sky.ult.seraph.superjump", "sky.ult.seraph.axesmash", "sky.ult.seraph.kingsrule"),
            "sky.path.lightning", List.of("sky.skill.judgmenttempest", "sky.ult.storm.flashstep", "sky.ult.storm.tempest", "sky.ult.storm.barrage"),
            "life.path.verdancy", List.of("life.skill.vinegrasp", "life.skill.bloomcycle", "life.skill.briarprison", "life.skill.thorngaol", "life.skill.berrysnare"),
            "life.path.vitality", List.of("life.skill.lifedrainer", "life.skill.persistence", "life.skill.lifechain", "life.skill.sanctuary"),
            "corruption.path.rot", dev.authoritysmp.auth.CorruptionMenu.pathSkills("corruption.path.rot"),
            "corruption.path.deceit", dev.authoritysmp.auth.CorruptionMenu.pathSkills("corruption.path.deceit"));

    /** the two paths of each authority */
    static final String[][] PATH_PAIRS = {
            {"wrath.path.passion", "wrath.path.indignation"}, {"heat.path.flame", "heat.path.frost"},
            {"sky.path.wind", "sky.path.lightning"}, {"life.path.verdancy", "life.path.vitality"},
            {"corruption.path.rot", "corruption.path.deceit"}};

    /** drops anything left over from a path you've swapped away from (skills, terminal upgrades, boons), and boons
     *  whose skill you no longer have, so a swap really starts the new path clean */
    public static void tidy(Player p) {
        String key = "skills::" + D.u(p);
        boolean changed = false;
        for (String[] pair : PATH_PAIRS) {
            for (int k = 0; k < 2; k++) {
                String mine = pair[k], other = pair[1 - k];
                if (!D.skill(p, mine) || D.skill(p, other)) continue;
                for (String s : PATH_ONLY.get(other)) {
                    if (D.skill(p, s)) { Vars.listRemove(key, s); changed = true; }
                }
            }
        }
        for (Boon b : BOONS) {
            if (D.skill(p, boonKey(b)) && !D.skill(p, b.need)) { Vars.listRemove(key, boonKey(b)); changed = true; }
        }
        if (changed) Vars.deleteList("technique::" + D.u(p));
    }

    @EventHandler
    public void join(org.bukkit.event.player.PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Sched.later(20, () -> { if (p.isOnline()) tidy(p); });
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        UUID u = e.getPlayer().getUniqueId();
        OPEN.remove(u);
        LAST_CLICK.remove(u);
        CAPTURE.remove(u);
    }
}
