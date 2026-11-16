package dev.authoritysmp.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.*;

/**
 * Skript-style variables, so the port can keep every variable name from the scripts.
 * Names are split on "::" exactly like Skript list variables and are case-insensitive.
 * Names starting with "-" (Skript's memory-only variables) are never saved to disk.
 * An unset variable returns null, and every helper treats null the way Skript does
 * (comparisons with an unset value are false, "add 1 to" an unset value gives 1).
 */
public final class Vars {
    private Vars() {}

    /** One level of the variable tree. */
    private static final class Node {
        Object value;
        TreeMap<String, Node> children;

        TreeMap<String, Node> kids() {
            if (children == null) children = new TreeMap<>(Vars::compareIndex);
            return children;
        }
        boolean empty() { return value == null && (children == null || children.isEmpty()); }
    }

    private static final Node ROOT = new Node();

    /** Skript orders list indices numerically when both are numbers, otherwise as text. */
    static int compareIndex(String a, String b) {
        Double x = parse(a), y = parse(b);
        if (x != null && y != null) {
            int c = Double.compare(x, y);
            if (c != 0) return c;
        }
        return a.compareTo(b);
    }

    private static Double parse(String s) {
        if (s.isEmpty() || s.length() > 18) return null;
        char c = s.charAt(0);
        if (!(c == '-' || (c >= '0' && c <= '9'))) return null;
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return null; }
    }

    private static String[] path(String name) {
        return name.toLowerCase(Locale.ROOT).split("::", -1);
    }

    private static Node find(String name, boolean create) {
        Node n = ROOT;
        for (String part : path(name)) {
            if (n.children == null || !n.children.containsKey(part)) {
                if (!create) return null;
                n.kids().put(part, new Node());
            }
            n = n.children.get(part);
        }
        return n;
    }

    // ------------------------------------------------------------------ single values

    public static Object get(String name) {
        Node n = find(name, false);
        return n == null ? null : n.value;
    }

    public static boolean has(String name) { return get(name) != null; }

    public static void set(String name, Object value) {
        if (value == null) { delete(name); return; }
        find(name, true).value = normalize(value);
    }

    /** "delete {x}" - removes the value only (a list below it stays, like Skript). */
    public static void delete(String name) {
        String[] p = path(name);
        deletePath(ROOT, p, 0, false);
    }

    private static boolean deletePath(Node n, String[] p, int i, boolean wholeList) {
        if (i == p.length) {
            if (wholeList) n.children = null; else n.value = null;
            return n.empty();
        }
        if (n.children == null) return n.empty();
        Node c = n.children.get(p[i]);
        if (c == null) return n.empty();
        if (deletePath(c, p, i + 1, wholeList)) n.children.remove(p[i]);
        return n.empty();
    }

    public static Double num(String name) {
        Object o = get(name);
        return o instanceof Number n ? n.doubleValue() : null;
    }

    public static double num(String name, double def) {
        Double d = num(name);
        return d == null ? def : d;
    }

    /** Skript integer read: unset or not a number = null. */
    public static Integer integer(String name) {
        Object o = get(name);
        return o instanceof Number n ? (int) Math.round(n.doubleValue()) : null;
    }

    public static String str(String name) {
        Object o = get(name);
        return o == null ? null : String.valueOf(o);
    }

    public static boolean isTrue(String name) { return Boolean.TRUE.equals(get(name)); }

    /** add x to {var} (unset counts as 0, like Skript). */
    public static double add(String name, double amount) {
        double v = num(name, 0) + amount;
        set(name, v);
        return v;
    }

    /** remove x from {var}. */
    public static double sub(String name, double amount) { return add(name, -amount); }

    /** {var} > x with Skript's rule that an unset value never compares. */
    public static boolean gt(String name, double x) { Double d = num(name); return d != null && d > x; }
    public static boolean ge(String name, double x) { Double d = num(name); return d != null && d >= x; }
    public static boolean lt(String name, double x) { Double d = num(name); return d != null && d < x; }
    public static boolean le(String name, double x) { Double d = num(name); return d != null && d <= x; }
    public static boolean eq(String name, double x) { Double d = num(name); return d != null && d == x; }

    /** Whole numbers are kept as Long, like Skript, so they print as "5" and not "5.0". */
    static Object normalize(Object v) {
        if (v instanceof Double d && !d.isNaN() && !d.isInfinite() && d == Math.rint(d) && Math.abs(d) < 1e15) return d.longValue();
        if (v instanceof Float f) return normalize(f.doubleValue());
        if (v instanceof Integer i) return i.longValue();
        if (v instanceof Short s) return s.longValue();
        if (v instanceof Location l) return l.clone();
        return v;
    }

    // ------------------------------------------------------------------ list variables ("{x::*}")

    /** The direct values of {prefix::*}, in Skript's order. */
    public static List<Object> list(String prefix) {
        Node n = find(prefix, false);
        List<Object> out = new ArrayList<>();
        if (n == null || n.children == null) return out;
        for (Node c : n.children.values()) if (c.value != null) out.add(c.value);
        return out;
    }

    /** index -> value of {prefix::*}. */
    public static LinkedHashMap<String, Object> entries(String prefix) {
        Node n = find(prefix, false);
        LinkedHashMap<String, Object> out = new LinkedHashMap<>();
        if (n == null || n.children == null) return out;
        for (Map.Entry<String, Node> e : n.children.entrySet()) if (e.getValue().value != null) out.put(e.getKey(), e.getValue().value);
        return out;
    }

    public static boolean listSet(String prefix) { return !list(prefix).isEmpty(); }

    public static int size(String prefix) { return list(prefix).size(); }

    /** delete {prefix::*} (everything below the prefix). */
    public static void deleteList(String prefix) { deletePath(ROOT, path(prefix), 0, true); }

    /** add x to {prefix::*} - takes the first free whole-number index starting at 1. */
    public static void listAdd(String prefix, Object value) {
        Node n = find(prefix, true);
        int i = 1;
        while (n.children != null && n.children.containsKey(String.valueOf(i)) && n.children.get(String.valueOf(i)).value != null) i++;
        n.kids().computeIfAbsent(String.valueOf(i), k -> new Node()).value = normalize(value);
    }

    /** {prefix::*} contains x (text compares case-insensitively, like Skript). */
    public static boolean contains(String prefix, Object value) {
        for (Object o : list(prefix)) if (same(o, value)) return true;
        return false;
    }

    /** remove x from {prefix::*} - removes every entry equal to x. */
    public static void listRemove(String prefix, Object value) {
        Node n = find(prefix, false);
        if (n == null || n.children == null) return;
        n.children.values().removeIf(c -> {
            if (c.value != null && same(c.value, value)) {
                c.value = null;
                return c.empty();
            }
            return false;
        });
    }

    /** Skript's "is" for the values we store. */
    public static boolean same(Object a, Object b) {
        if (a == null || b == null) return false;
        if (a instanceof Number x && b instanceof Number y) return x.doubleValue() == y.doubleValue();
        if (a instanceof String x && b instanceof String y) return x.equalsIgnoreCase(y);
        if (a instanceof Entity x && b instanceof Entity y) return x.getUniqueId().equals(y.getUniqueId());
        if (a instanceof OfflinePlayer x && b instanceof OfflinePlayer y) return x.getUniqueId().equals(y.getUniqueId());
        return a.equals(b);
    }

    // ------------------------------------------------------------------ saving

    private static final char SEP = '\u0001';

    public static void save(File file) {
        YamlConfiguration y = new YamlConfiguration();
        y.options().pathSeparator(SEP);
        walk(ROOT, "", (name, value) -> {
            if (name.startsWith("-")) return;
            Object out = toSaved(value);
            if (out != null) y.set(name, out);
        });
        try {
            File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
            y.save(tmp);
            if (!tmp.renameTo(file)) {
                y.save(file);
                tmp.delete();
            }
        } catch (Exception e) {
            Bukkit.getLogger().severe("[AuthoritySMP] could not save variables: " + e);
        }
    }

    public static void load(File file) {
        if (!file.exists()) return;
        YamlConfiguration y = new YamlConfiguration();
        y.options().pathSeparator(SEP);
        try { y.load(file); } catch (Exception e) {
            Bukkit.getLogger().severe("[AuthoritySMP] could not load variables: " + e);
            return;
        }
        for (String key : y.getKeys(false)) set(key, fromSaved(y.get(key)));
    }

    private static Object toSaved(Object v) {
        if (v instanceof Number || v instanceof String || v instanceof Boolean) return v;
        if (v instanceof Location l) return l.getWorld() == null ? null : l;
        if (v instanceof ItemStack i) return i;
        if (v instanceof OfflinePlayer p) return "@player:" + p.getUniqueId();
        if (v instanceof Entity e) return "@entity:" + e.getUniqueId();
        return null;
    }

    private static Object fromSaved(Object v) {
        if (v instanceof String s && s.startsWith("@player:")) {
            try { return Bukkit.getOfflinePlayer(UUID.fromString(s.substring(8))); } catch (Exception e) { return null; }
        }
        if (v instanceof String s && s.startsWith("@entity:")) return null;
        return v;
    }

    interface Visitor { void visit(String name, Object value); }

    private static void walk(Node n, String name, Visitor v) {
        if (n.value != null && !name.isEmpty()) v.visit(name, n.value);
        if (n.children == null) return;
        for (Map.Entry<String, Node> e : n.children.entrySet())
            walk(e.getValue(), name.isEmpty() ? e.getKey() : name + "::" + e.getKey(), v);
    }

    /** Players stored in variables come back as OfflinePlayer after a restart; this gives the online one. */
    public static Player player(Object o) {
        if (o instanceof Player p) return p;
        if (o instanceof OfflinePlayer op) return op.getPlayer();
        return null;
    }
}
