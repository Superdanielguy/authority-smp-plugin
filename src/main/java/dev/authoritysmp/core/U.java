package dev.authoritysmp.core;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Small Skript-equivalents used everywhere.
 * IMPORTANT: Skript measures health and damage in HEARTS (a player has 10). Every health/damage helper here takes
 * and returns hearts, so the numbers can be copied straight from the scripts.
 */
public final class U {
    private U() {}

    public static String id(Entity e) { return e.getUniqueId().toString(); }

    // ---------------------------------------------------------------- random

    /** random number between a and b */
    public static double rnd(double a, double b) {
        if (a > b) { double t = a; a = b; b = t; }
        if (a == b) return a;
        return ThreadLocalRandom.current().nextDouble(a, b);
    }

    /** random integer between a and b (both included) */
    public static int rndInt(int a, int b) {
        if (a > b) { int t = a; a = b; b = t; }
        return ThreadLocalRandom.current().nextInt(a, b + 1);
    }

    /** chance of p% */
    public static boolean chance(double percent) { return ThreadLocalRandom.current().nextDouble() * 100 < percent; }

    public static <T> T pick(List<T> list) { return list.isEmpty() ? null : list.get(ThreadLocalRandom.current().nextInt(list.size())); }

    // ---------------------------------------------------------------- entity state

    public static boolean alive(Entity e) {
        return e instanceof LivingEntity le && !le.isDead() && le.isValid();
    }

    public static boolean online(Player p) { return p != null && p.isOnline(); }

    public static boolean creativeOrSpectator(Entity e) {
        return e instanceof Player p && (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR);
    }

    /** "gamemode of e is survival or adventure" - false for mobs (they have no gamemode) */
    public static boolean survivalLike(Entity e) {
        return e instanceof Player p && (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE);
    }

    public static GameMode gamemode(Entity e) { return e instanceof Player p ? p.getGameMode() : null; }

    // ---------------------------------------------------------------- health (hearts)

    public static double health(Entity e) { return e instanceof LivingEntity le ? le.getHealth() / 2.0 : 0; }

    public static double maxHealth(Entity e) {
        if (!(e instanceof LivingEntity le)) return 0;
        AttributeInstance a = le.getAttribute(Attribute.MAX_HEALTH);
        return (a == null ? 20 : a.getValue()) / 2.0;
    }

    public static void setHealth(Entity e, double hearts) {
        if (!(e instanceof LivingEntity le) || le.isDead()) return;
        double hp = Math.max(0, Math.min(maxHealth(le) * 2, hearts * 2));
        le.setHealth(hp);
    }

    /** heal e by n hearts */
    public static void heal(Entity e, double hearts) { setHealth(e, health(e) + hearts); }

    /** damage e by n hearts */
    public static void damage(Entity e, double hearts) {
        if (e instanceof Damageable d && !e.isDead()) d.damage(hearts * 2);
    }

    /** make attacker damage e by n hearts */
    public static void damage(Entity e, double hearts, Entity attacker) {
        if (!(e instanceof Damageable d) || e.isDead()) return;
        if (attacker == null) { d.damage(hearts * 2); return; }
        d.damage(hearts * 2, attacker);
    }

    /** damage e by n hearts with fake cause X (the damage type decides the death message) */
    public static void damage(Entity e, double hearts, DamageType type) {
        if (!(e instanceof Damageable d) || e.isDead()) return;
        d.damage(hearts * 2, DamageSource.builder(type).build());
    }

    public static void damage(Entity e, double hearts, DamageType type, Entity attacker) {
        if (!(e instanceof Damageable d) || e.isDead()) return;
        if (attacker == null) { damage(e, hearts, type); return; }
        d.damage(hearts * 2, DamageSource.builder(type).withCausingEntity(attacker).withDirectEntity(attacker).build());
    }

    /** absoluteDamage from authorityMain: true damage that ignores armor, still counts as a hit by the attacker */
    public static void absoluteDamage(Entity victim, Entity attacker, double hearts) {
        if (!(victim instanceof LivingEntity v)) return;
        if (creativeOrSpectator(v)) return;
        if (health(v) > hearts) {
            setHealth(v, health(v) - hearts);
            if (attacker != null) damage(v, 0.1, attacker); // "make <none> damage" does nothing in Skript
        } else {
            if (attacker != null) damage(v, 0.1, attacker);
            boolean totem = v.getEquipment() != null && (
                    v.getEquipment().getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING
                    || v.getEquipment().getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING);
            if (!totem) setHealth(v, health(v) - hearts);
            else damage(v, 999);
        }
    }

    public static void setInvulnerable(Entity e, int ticks) {
        if (e instanceof LivingEntity le) le.setNoDamageTicks(ticks);
    }

    // ---------------------------------------------------------------- potions

    /** apply type of tier t to e for ticks (tier 1 = level I) */
    public static void potion(Entity e, PotionEffectType type, int tier, int ticks) {
        potion(e, type, tier, ticks, false, true);
    }

    public static void potion(Entity e, PotionEffectType type, int tier, int ticks, boolean ambient, boolean particles) {
        if (!(e instanceof LivingEntity le) || type == null) return;
        le.addPotionEffect(new PotionEffect(type, ticks, Math.max(0, tier - 1), ambient, particles, true));
    }

    public static void removePotion(Entity e, PotionEffectType type) {
        if (e instanceof LivingEntity le && type != null) le.removePotionEffect(type);
    }

    public static boolean hasPotion(Entity e, PotionEffectType type) {
        return e instanceof LivingEntity le && type != null && le.hasPotionEffect(type);
    }

    // ---------------------------------------------------------------- movement

    /** push e direction with velocity v (adds to the current velocity, like Skript) */
    public static void push(Entity e, Vector dir, double speed) {
        if (e == null || dir == null) return;
        Vector d = dir.clone();
        if (d.lengthSquared() == 0) return;
        d.normalize().multiply(speed);
        e.setVelocity(e.getVelocity().add(d));
    }

    public static void push(Entity e, Vector v) {
        if (e != null && v != null) e.setVelocity(e.getVelocity().add(v));
    }

    public static Vector up() { return new Vector(0, 1, 0); }

    public static Vector down() { return new Vector(0, -1, 0); }

    // ---------------------------------------------------------------- items

    public static ItemStack tool(Entity e) {
        if (e instanceof LivingEntity le && le.getEquipment() != null) return le.getEquipment().getItemInMainHand();
        return new ItemStack(Material.AIR);
    }

    public static ItemStack offhand(Entity e) {
        if (e instanceof LivingEntity le && le.getEquipment() != null) return le.getEquipment().getItemInOffHand();
        return new ItemStack(Material.AIR);
    }

    public static boolean is(ItemStack i, Material m) { return i != null && i.getType() == m; }

    public static boolean onCooldown(Player p, ItemStack i) {
        return p != null && i != null && !i.getType().isAir() && p.hasCooldown(i);
    }

    /** seconds left on the cooldown of item i for p */
    public static double cooldownSeconds(Player p, ItemStack i) {
        if (p == null || i == null || i.getType().isAir()) return 0;
        return p.getCooldown(i) / 20.0;
    }

    public static void setCooldown(Player p, ItemStack i, int ticks) {
        if (p != null && i != null && !i.getType().isAir()) p.setCooldown(i, ticks);
    }

    /** Skript "%tags of item%" contains "minecraft:hoes" etc. */
    public static boolean tagged(ItemStack i, Tag<Material> tag) { return i != null && tag.isTagged(i.getType()); }

    // ---------------------------------------------------------------- entities around

    /** all entities in radius r of loc */
    public static List<Entity> near(Location loc, double r) {
        if (loc == null || loc.getWorld() == null) return List.of();
        List<Entity> out = new ArrayList<>();
        for (Entity e : loc.getWorld().getNearbyEntities(loc, r, r, r)) {
            if (e.getLocation().distanceSquared(loc) <= r * r) out.add(e);
        }
        return out;
    }

    public static List<LivingEntity> nearLiving(Location loc, double r) {
        List<LivingEntity> out = new ArrayList<>();
        for (Entity e : near(loc, r)) if (e instanceof LivingEntity le && !le.isDead()) out.add(le);
        return out;
    }

    public static List<Player> nearPlayers(Location loc, double r) {
        List<Player> out = new ArrayList<>();
        for (Entity e : near(loc, r)) if (e instanceof Player p) out.add(p);
        return out;
    }

    public static double dist(Location a, Location b) {
        if (a == null || b == null || a.getWorld() != b.getWorld()) return Double.MAX_VALUE;
        return a.distance(b);
    }

    /** Skript "%entity%" text (players print their name, mobs their type / custom name) */
    public static String name(Entity e) { return Txt.of(e); }

    public static Vector vec(double x, double y, double z) { return new Vector(x, y, z); }

    public static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

    /** mod(a, b) like Skript (always 0..b) */
    public static double mod(double a, double b) {
        double m = a % b;
        return m < 0 ? m + b : m;
    }
}
