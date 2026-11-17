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
            case 5 -> { if (D.skill(p, "corruption.skill.concoctions")) l.add(2); }
            default -> {}
        }
        return l;
    }

    /** every page of an authority's tree (paths you didn't pick included, so the whole tree can be seen) */
    static int[] allPages(int auth) {
        return switch (auth) {
            case 1, 2, 4 -> new int[]{1, 2, 3};
            case 3 -> new int[]{1, 2, 101, 102};
            default -> new int[]{1, 2};
        };
    }

    /** which way a page branches off page 1: -1 left path, 1 right path, 0 straight on (same side as its path orb) */
    static int side(int auth, int page) {
        if (page == 1) return 0;
        return switch (auth) {
            case 1 -> page == 3 ? -1 : 1;   // passion (left) / indignation (right)
            case 2, 4 -> page == 2 ? -1 : 1; // flame, verdancy (left) / frost, vitality (right)
            case 3 -> page == 101 ? -1 : page == 102 ? 1 : 0; // wind (left) / lightning (right), after page 2
            default -> 0;
        };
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
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream o = new DataOutputStream(b);
            o.writeByte(30);
            o.writeBoolean(opening);
            int mine = myAuth(p);
            o.writeByte(mine);
            o.writeUTF(Txt.of(Vars.get("points::" + D.u(p))));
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
                    List<Integer> slots = new ArrayList<>();
                    for (int s = 0; s < inv.getSize(); s++) if (kind(inv.getItem(s)) != 0) slots.add(s);
                    o.writeShort(slots.size());
                    for (int s : slots) {
                        ItemStack it = inv.getItem(s);
                        o.writeByte(s);
                        o.writeByte(kind(it));
                        ItemMeta m = it.getItemMeta();
                        writeText(o, m == null ? null : m.displayName());
                        List<Component> lore = m == null ? null : m.lore();
                        int nl = lore == null ? 0 : Math.min(lore.size(), 60);
                        o.writeShort(nl);
                        for (int l = 0; l < nl; l++) writeText(o, lore.get(l));
                    }
                }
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
            // run it on the main thread, like a normal menu click
            Bukkit.getScheduler().runTask(AuthorityPlugin.get(), () -> {
                if (!p.isOnline()) return;
                switch (action) {
                    case 1 -> click(p, v[0], v[1], v[2], v[3]);
                    case 2 -> OPEN.remove(p.getUniqueId());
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

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        UUID u = e.getPlayer().getUniqueId();
        OPEN.remove(u);
        LAST_CLICK.remove(u);
        CAPTURE.remove(u);
    }
}
