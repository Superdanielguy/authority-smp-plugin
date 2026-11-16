package dev.authoritysmp.core;

import org.bukkit.entity.Entity;

/** Shortcuts for the variables every script uses (same names as in Skript). */
public final class D {
    private D() {}

    public static String u(Entity e) { return e.getUniqueId().toString(); }

    /** {authority::uuid} (1 Wrath, 2 Heat, 3 Sky, 4 Life, 5 Corruption), null when unset */
    public static Integer auth(Entity e) { return e == null ? null : Vars.integer("authority::" + u(e)); }

    public static boolean isAuth(Entity e, int a) { Integer x = auth(e); return x != null && x == a; }

    public static Double elixir(Entity e) { return Vars.num("elixir::" + u(e)); }

    public static double elixirOr0(Entity e) { return Vars.num("elixir::" + u(e), 0); }

    public static boolean elixirGt(Entity e, double x) { return Vars.gt("elixir::" + u(e), x); }

    public static boolean elixirGe(Entity e, double x) { return Vars.ge("elixir::" + u(e), x); }

    public static void addElixir(Entity e, double x) { Vars.add("elixir::" + u(e), x); }

    public static void takeElixir(Entity e, double x) { Vars.sub("elixir::" + u(e), x); }

    public static Double maxElixir(Entity e) { return Vars.num("elixir.max::" + u(e)); }

    /** {skills::uuid::*} contains s */
    public static boolean skill(Entity e, String s) { return e != null && Vars.contains("skills::" + u(e), s); }

    /** {enabled::uuid::*} contains s */
    public static boolean enabled(Entity e, String s) { return e != null && Vars.contains("enabled::" + u(e), s); }

    public static double points(Entity e) { return Vars.num("points::" + u(e), 0); }

    /** {-cooldown::uuid::a::slot} */
    public static String cdKey(Entity e, int a, int slot) { return "-cooldown::" + u(e) + "::" + a + "::" + slot; }

    public static Double cd(Entity e, int a, int slot) { return Vars.num(cdKey(e, a, slot)); }

    public static void setCd(Entity e, int a, int slot, double v) { Vars.set(cdKey(e, a, slot), v); }

    /** {technique::uuid::i} */
    public static Integer tech(Entity e, int i) { return Vars.integer("technique::" + u(e) + "::" + i); }

    public static String ultCdKey(Entity e) { return "-cooldown.ult::" + u(e); }

    /** {-effect::uuid::name} */
    public static String fxKey(Entity e, String name) { return "-effect::" + u(e) + "::" + name; }

    public static double effect(Entity e, String name) { return Vars.num(fxKey(e, name), 0); }

    public static boolean effectGt0(Entity e, String name) { return Vars.gt(fxKey(e, name), 0); }

    /** {-ability..name::uuid} is set */
    public static boolean ability(Entity e, String name) { return e != null && Vars.has("-ability.." + name + "::" + u(e)); }

    public static boolean trusted(Entity owner, Entity other) {
        if (owner == null || other == null) return false;
        return Vars.same(Vars.get("trusted::" + u(owner) + "::" + u(other)), other);
    }
}
