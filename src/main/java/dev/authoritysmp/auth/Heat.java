package dev.authoritysmp.auth;

import dev.authoritysmp.Core;
import dev.authoritysmp.core.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

/** heat.sk */
public final class Heat implements Listener {

    static String u(Entity e) { return D.u(e); }

    static boolean isAuth(Entity e) { return D.isAuth(e, 2); }

    static String cdKey(Entity e, int slot) { return D.cdKey(e, 2, slot); }

    static boolean cdLe(Entity e, int slot, double v) { return Vars.le(cdKey(e, slot), v); }

    static void setCd(Entity e, int slot, double v) { Vars.set(cdKey(e, slot), v); }

    static boolean serum(Entity e) { return Vars.has("-ability..frozenserum::" + u(e)); }

    /** elixir is not used while Frozen Serum is active */
    static void pay(Player p, double x) { if (!serum(p)) D.takeElixir(p, x); }

    public static void menu(Player p, int page) { HeatMenu.menu(p, page); }

    static boolean trusted(Entity owner, Entity e) { return D.trusted(owner, e); }

    /** light e on fire (Skript's default: 8 seconds) */
    static void ignite(Entity e) { if (e != null) e.setFireTicks(Math.max(e.getFireTicks(), 160)); }

    static String biome(Entity e) {
        return e.getLocation().getBlock().getBiome().getKey().getKey().replace('_', ' ');
    }

    @EventHandler
    public void joinReset(PlayerJoinEvent e) {
        Vars.delete("-ability..frozenserum::" + u(e.getPlayer()));
        Vars.set(cdKey(e.getPlayer(), 13), 0);
    }

    @EventHandler
    public void deathReset(EntityDeathEvent e) { Vars.delete("-ability..frozenserum::" + u(e.getEntity())); }

    // ================================================================== actionbar + passives (5 times a second)

    public static void actionbar(Player p) {
        Sched.repeat(5, 5, i -> {
            if (!p.isOnline()) return false;
            step(p);
            return true;
        });
    }

    static void step(Player p) {
        String uu = u(p);
        if (serum(p)) {
            Fx.dust(10, Fx.rgb(200, 230, 250), 1, Vec.above(p.getLocation(), 1), U.vec(0.3, 0.4, 0.3), 0, true);
            if (p.getFreezeTicks() < 40) {
                Fx.draw(3, Particle.LARGE_SMOKE, p.getLocation(), null, 0.1, false);
                Vars.delete("-ability..frozenserum::" + uu);
                Fx.sound("entity.skeleton.converted_to_stray", 1, 0.6, p);
                Fx.sound("block.beacon.deactivate", p);
                setCd(p, 6, 90);
                Sched.later(1, () -> { if (D.elixirGt(p, 14)) D.takeElixir(p, 15); });
            }
        }
        // players who swapped to the Flame path before the swap fix still hold Frost skills: take them away
        if (D.skill(p, "heat.path.flame")) {
            if (D.skill(p, "heat.skill.frozenserum")) {
                Vars.listRemove("skills::" + uu, "heat.skill.frozenserum");
                Vars.listRemove("technique::" + uu, 6);
            }
            if (D.skill(p, "heat.skill.frostring")) {
                Vars.listRemove("skills::" + uu, "heat.skill.frostring");
                Vars.listRemove("technique::" + uu, 7);
            }
        }
        if (D.skill(p, "heat.skill.fireimmunity")) U.potion(p, PotionEffectType.FIRE_RESISTANCE, 1, 20, true, true);
        if (D.skill(p, "heat.skill.hestia")) {
            Location c = p.getLocation();
            for (int x = -5; x <= 5; x++) for (int y = -5; y <= 5; y++) for (int z = -5; z <= 5; z++) {
                if (x * x + y * y + z * z > 25) continue;
                Material m = c.clone().add(x, y, z).getBlock().getType();
                if (m == Material.CAMPFIRE || m == Material.SOUL_CAMPFIRE) U.potion(p, PotionEffectType.SATURATION, 1, 1);
            }
            if (c.getBlock().getLightLevel() > 14) U.potion(p, PotionEffectType.REGENERATION, 1, 20);
        }
        if (D.skill(p, "heat.skill.habitualcold")) {
            U.removePotion(p, PotionEffectType.SLOWNESS);
            double pct = Math.min(p.getFreezeTicks(), 140) / 140.0;
            Core.setBase(p, Attribute.MOVEMENT_SPEED, 0.1 + (0.05 * pct));
        } else {
            var a = p.getAttribute(Attribute.MOVEMENT_SPEED);
            if (a != null && a.getBaseValue() > 0.1001) a.setBaseValue(0.1);
        }
        if (D.skill(p, "heat.skill.temperate")) {
            String b = biome(p);
            if (b.contains("desert") && U.chance(1)) U.potion(p, PotionEffectType.SATURATION, 1, 1);
            if (b.contains("ice ")) U.potion(p, PotionEffectType.SPEED, 1, 20);
            if (b.contains("nether") || b.contains("warped") || b.contains("basalt") || b.contains("crimson") || b.contains("soul"))
                U.potion(p, PotionEffectType.HASTE, 1, 20);
        }
        String fp = "-heat..flamepiercer::" + uu;
        if (Vars.gt(fp, 0)) setCd(p, 1, -1 * Vars.num(fp));
        if (Vars.eq(fp, 0)) {
            Vars.delete(fp);
            setCd(p, 1, 120);
        }
        if (Vars.eq(cdKey(p, 1), 0)) Vars.set(fp, 2);

        for (Object o : Vars.list("-heat..detonations::" + uu)) {
            if (!(o instanceof Location l)) continue;
            if (U.chance(15)) Fx.dust(1, Fx.rgb(255, 70, 0), 1, l, null, 0, false);
            if (U.chance(5)) Fx.draw(1, Particle.FLAME, l, null, 0, false);
        }

        boolean shown = false;
        ItemStack tool = U.tool(p);
        if (Items.isAir(tool) && D.skill(p, "heat.path.flame") && D.enabled(p, "heat.flamehit")) {
            Txt.actionbar(p, "&6Spontaneous Combustion &a" + Shapes.returnElixir(Vars.integer(cdKey(p, 11)), 15) + " &7| &a"
                    + Shapes.returnElixir(Vars.integer(cdKey(p, 12)), 15));
            shown = true;
        }
        if (Items.isAir(tool) && D.skill(p, "heat.path.frost") && D.enabled(p, "heat.frosthit")) {
            Txt.actionbar(p, "&bFrosted Touch &a" + Shapes.returnElixir(Vars.integer(cdKey(p, 13)), 15) + " &7| &a"
                    + Shapes.returnElixir(Vars.integer(cdKey(p, 14)), 4));
            shown = true;
        }
        if (!shown && Items.model(tool) != 11) Wrath.techniqueBar(p, 2);
        // the terminal (holding a Laderite Crystal, or while the winter lasts)
        AbsoluteZero.bar(p);
    }

    // ================================================================== passives

    @EventHandler
    public void temperateHit(EntityDamageEvent e) {
        Entity a = Core.attacker(e);
        if (a == null || !D.skill(a, "heat.skill.temperate")) return;
        if (biome(a).contains("badland") && U.chance(30)) U.potion(a, PotionEffectType.STRENGTH, 1, 40);
    }

    @EventHandler
    public void frostFreeze(EntityDamageEvent e) {
        Entity a = Core.attacker(e);
        if (a == null || !isAuth(a) || !D.skill(a, "heat.path.frost")) return;
        Entity v = e.getEntity();
        if (v.getFreezeTicks() < 300) v.setFreezeTicks(v.getFreezeTicks() + 45);
    }

    @EventHandler
    public void frostArmor(EntityDamageEvent e) {
        Entity v = e.getEntity();
        if (!isAuth(v) || !D.skill(v, "heat.path.frost")) return;
        if (v.getFreezeTicks() > 20) e.setDamage(Math.max(0, e.getDamage() - 3));
        if (D.skill(v, "heat.skill.habitualcold")) {
            if (U.health(v) < 5) {
                v.setFreezeTicks(v.getFreezeTicks() + 80);
                e.setDamage(Math.max(0, e.getDamage() - 1.5));
            }
            if (U.health(v) < 3) {
                v.setFreezeTicks(v.getFreezeTicks() + 50);
                e.setDamage(Math.max(0, e.getDamage() - 1.5));
            }
        }
    }

    @EventHandler
    public void noFreezeDamage(EntityDamageEvent e) {
        Entity v = e.getEntity();
        if (isAuth(v) && D.skill(v, "heat.skill.habitualcold") && e.getCause() == EntityDamageEvent.DamageCause.FREEZE) e.setCancelled(true);
    }

    @EventHandler
    public void flameIgnite(EntityDamageEvent e) {
        Entity a = Core.attacker(e);
        if (a == null || !isAuth(a) || !D.skill(a, "heat.path.flame")) return;
        if (U.chance(40)) ignite(e.getEntity());
    }

    @EventHandler
    public void flameBurning(EntityDamageEvent e) {
        Entity a = Core.attacker(e);
        if (a == null || !isAuth(a) || !D.skill(a, "heat.path.flame")) return;
        if (a.getFireTicks() > 0) e.setDamage(e.getDamage() + 3);
    }

    @EventHandler
    public void fireResist(EntityDamageEvent e) {
        if (!isAuth(e.getEntity())) return;
        EntityDamageEvent.DamageCause c = e.getCause();
        if (c == EntityDamageEvent.DamageCause.FIRE || c == EntityDamageEvent.DamageCause.LAVA || c == EntityDamageEvent.DamageCause.HOT_FLOOR)
            e.setDamage(e.getDamage() * 0.4);
    }

    /** auto-smelt */
    @EventHandler
    public void smelt(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (!isAuth(p) || p.isSneaking()) return;
        ItemStack tool = U.tool(p);
        if (tool.containsEnchantment(Enchantment.SILK_TOUCH)) return;
        Block b = e.getBlock();
        Location at = b.getLocation();
        Material m = b.getType();
        if (!tool.containsEnchantment(Enchantment.FORTUNE)) {
            if (m == Material.IRON_ORE || m == Material.DEEPSLATE_IRON_ORE) smeltDrop(e, at, new ItemStack(Material.IRON_INGOT));
            if (m == Material.GOLD_ORE || m == Material.DEEPSLATE_GOLD_ORE) smeltDrop(e, at, new ItemStack(Material.GOLD_INGOT));
            if (m == Material.COPPER_ORE || m == Material.DEEPSLATE_COPPER_ORE) smeltDrop(e, at, new ItemStack(Material.COPPER_INGOT, U.rndInt(1, 5)));
        }
        if (m == Material.ANCIENT_DEBRIS) smeltDrop(e, at, new ItemStack(Material.NETHERITE_SCRAP));
    }

    static void smeltDrop(BlockBreakEvent e, Location at, ItemStack drop) {
        e.setDropItems(false);
        at.getWorld().dropItemNaturally(at, drop);
        Fx.draw(3, Particle.FLAME, at, U.vec(0.1, 0.1, 0.1), 0.02, false);
    }

    // ================================================================== fire charge

    @EventHandler
    public void fireCharge(PlayerInteractEvent e) {
        if (!Wrath.rightClick(e)) return;
        Player p = e.getPlayer();
        ItemStack tool = U.tool(p);
        if (!Items.is(tool, Material.FIRE_CHARGE)) return;
        if (!isAuth(p)) return;
        if (!D.elixirGt(p, 19)) return;
        if (U.onCooldown(p, tool)) return;
        p.setCooldown(Material.FIRE_CHARGE, 30);
        pay(p, 20);
        Fx.sound("entity.blaze.shoot", p);
        tool.setAmount(tool.getAmount() - 1);
        Location at = Vec.above(p.getLocation(), 1);
        p.getWorld().spawn(at, LargeFireball.class, f -> {
            f.setYield(2);
            f.setDirection(at.getDirection());
        });
    }

    // ================================================================== Spontaneous Combustion

    @EventHandler
    public void combustLeft(PlayerInteractEvent e) {
        if (!Wrath.leftClick(e)) return;
        Player p = e.getPlayer();
        if (!Items.isAir(U.tool(p))) return;
        Block tb = p.getTargetBlockExact(100);
        if (tb != null) {
            if (p.getLocation().distance(tb.getLocation()) > 4) combustAir(p, 0.2);
            else if (p.getLocation().getPitch() > 10) combustAir(p, 0.2);
        } else combustAir(p, 0.3);
    }

    static void combustAir(Player p, double selfUp) {
        if (!isAuth(p) || !D.skill(p, "heat.path.flame") || !D.enabled(p, "heat.flamehit")) return;
        if (!cdLe(p, 11, 0)) return;
        if (!D.elixirGt(p, 14)) return;
        pay(p, 15);
        setCd(p, 11, 4);
        Location eye = p.getEyeLocation();
        Vector v = Vec.between(eye, Vec.infront(eye, 1.85));
        Vec.setPitch(v, Vec.pitch(v) / 2);
        Location at = Vec.add(Vec.above(p.getLocation(), 1), v);
        Fx.sound("entity.blaze.hurt", at);
        Fx.sound("entity.generic.explode", 0.5, 1, at);
        burst(at);
        for (Entity en : U.near(at, 3.5)) {
            if (en == p || trusted(p, en)) continue;
            U.push(en, Vec.between(at, en.getLocation()), 1);
            U.push(en, U.up(), 0.4);
            ignite(en);
            U.damage(en, 1, DamageType.IN_FIRE);
        }
        for (Entity en : U.near(at, 2)) {
            if (en != p && !trusted(p, en)) U.absoluteDamage(en, p, 1);
            else {
                U.push(en, Vec.between(at, en.getLocation()), 0.7);
                U.push(en, U.up(), selfUp);
            }
        }
    }

    static void burst(Location at) {
        Fx.draw(1, Particle.EXPLOSION, at, null, 0, false);
        Fx.draw(2, Particle.LAVA, at, null, 0.1, false);
        Fx.draw(3, Particle.FLAME, at, null, 0, false);
        Fx.draw(1, Particle.SMOKE, at, null, 0, false);
        Fx.draw(5, Particle.FLAME, at, null, 0.05, false);
    }

    @EventHandler
    public void combustHit(EntityDamageEvent e) {
        if (!(Core.attacker(e) instanceof Player a)) return;
        if (!Items.isAir(U.tool(a))) return;
        if (!isAuth(a) || !D.skill(a, "heat.path.flame") || !D.enabled(a, "heat.flamehit")) return;
        if (!cdLe(a, 11, 0) || !D.elixirGt(a, 14)) return;
        pay(a, 15);
        setCd(a, 11, 4);
        Entity victim = e.getEntity();
        Location l = Vec.above(victim.getLocation(), 1);
        Fx.sound("entity.blaze.hurt", l);
        Fx.sound("entity.generic.explode", 0.5, 1, l);
        burst(l);
        U.absoluteDamage(victim, a, 1);
        for (Entity en : U.near(l, 2.75)) {
            if (en == a || trusted(a, en)) continue;
            U.push(en, Vec.between(l, en.getLocation()), 1);
            U.push(en, U.up(), 0.4);
            ignite(en);
            U.damage(en, 1, DamageType.IN_FIRE);
        }
        U.setInvulnerable(victim, 0);
        if (Vars.gt(cdKey(a, 12), 7)) setCd(a, 12, 18);
    }

    @EventHandler
    public void combustFuse(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        Entity t = e.getRightClicked();
        if (U.dist(p.getLocation(), t.getLocation()) >= 4.5) return;
        if (!Items.isAir(U.tool(p))) return;
        if (t instanceof Villager) return;
        if (!isAuth(p) || !D.skill(p, "heat.path.flame") || !D.enabled(p, "heat.flamehit")) return;
        if (!cdLe(p, 12, 0) || !D.elixirGt(p, 14)) return;
        pay(p, 15);
        setCd(p, 12, 9);
        Fx.sound("entity.tnt.primed", 0.8, 1.1, t);
        boolean[] big = {false};
        Sched.repeat(30, 1, i -> {
            if (Vars.gt(cdKey(p, 12), 10)) { big[0] = true; return false; }
            Fx.draw(1, Particle.SMOKE, t.getLocation(), null, 0, false);
            Fx.draw(1, Particle.FLAME, t.getLocation(), null, 0.02, false);
            return true;
        }, () -> {
            if (t.getLocation().getBlock().getType() == Material.WATER) return;
            Location tl = t.getLocation();
            Fx.sound("entity.dragon_fireball.explode", 0.5, 1, tl);
            Fx.draw(5, Particle.LAVA, Vec.above(tl, 1), null, 0.15, false);
            Fx.draw(15, Particle.FLAME, Vec.above(tl, 1), null, 0.1, false);
            Fx.draw(2, Particle.EXPLOSION, Vec.above(tl, 1), null, 0, false);
            Fx.draw(3, Particle.LARGE_SMOKE, tl, null, 0.04, false);
            U.damage(t, 4, DamageType.EXPLOSION);
            if (big[0]) bigBoom(p, t);
        });
    }

    static void bigBoom(Player p, Entity t) {
        Location tl = t.getLocation();
        Vector v1 = Vec.sph(0.3, 0, 0), v2 = Vec.sph(0.7, 0, 0), v3 = Vec.sph(1.1, 0, 0);
        Location l1 = Vec.above(tl, 1), l2 = Vec.above(tl, 2), l3 = Vec.above(tl, 3);
        Shapes.firework(l1, Fx.color("orange"));
        Fx.draw(1, Particle.EXPLOSION_EMITTER, tl, null, 0, false);
        Fx.draw(30, Particle.LAVA, tl, null, 0.1, false);
        Fx.draw(30, Particle.LAVA, tl, null, 0.5, false);
        Fx.draw(30, Particle.LARGE_SMOKE, tl, null, 0.08, false);
        Fx.draw(30, Particle.LARGE_SMOKE, Vec.above(tl, 1.5), null, 0.05, true);
        Fx.draw(20, Particle.LARGE_SMOKE, Vec.above(tl, 1.5), null, 0.1, true);
        for (int i = 0; i < 30; i++) {
            Location r = tl.clone().add(-U.rnd(-1, 1), 2, -U.rnd(-1, 1));
            Fx.draw(0, Particle.FLAME, Vec.above(tl, 1.5), Vec.between(tl, r), 0.2, true);
        }
        for (int i = 0; i < 10; i++) {
            Fx.draw(1, Particle.FLAME, Vec.add(l1, v1), null, 0, true);
            Vec.addYaw(v1, 36);
            Fx.draw(1, Particle.FLAME, Vec.add(l2, v2), null, 0, true);
            Vec.addYaw(v2, 36);
            Fx.draw(1, Particle.FLAME, Vec.add(l3, v3), null, 0, true);
            Vec.addYaw(v3, 36);
        }
        new Object() {
            int k = 1, j = 1;
            boolean started = false;
            void step() {
                while (k <= 3) {
                    if (!started) {
                        started = true;
                        Location at = t.getLocation();
                        Fx.sound("entity.dragon_fireball.explode", 2, 1, at);
                        Fx.sound("entity.generic.explode", 2, 1, at);
                        Fx.sound("entity.generic.explode", 2, 0.8, at);
                        Fx.sound("entity.firework_rocket.blast", 2, 0.7, at);
                        if (k == 2) {
                            if (!U.alive(t)) return;
                            U.setInvulnerable(t, 0);
                            U.absoluteDamage(t, p, 2);
                            U.damage(t, 3, DamageType.IN_FIRE);
                        }
                    }
                    while (j <= 30) {
                        if (!U.alive(t)) { j = 31; break; }
                        Location at = t.getLocation();
                        Location r = at.clone().add(-U.rnd(-1, 1), 2, -U.rnd(-1, 1));
                        Fx.draw(0, Particle.FLAME, Vec.above(at, 1.5), Vec.between(at, r), 0.2, true);
                        Fx.draw(1, Particle.LARGE_SMOKE, at, null, 0.05, false);
                        boolean wait = j % 4 == 0;
                        j++;
                        if (wait) { Sched.later(1, this::step); return; }
                    }
                    k++;
                    j = 1;
                    started = false;
                }
            }
        }.step();
    }

    // ================================================================== Frosted Touch

    @EventHandler
    public void frostWater(PlayerInteractEvent e) {
        if (!Wrath.rightClick(e)) return;
        Player p = e.getPlayer();
        if (!Items.isAir(U.tool(p))) return;
        frostFluid(p, p.getTargetBlockExact(5, FluidCollisionMode.ALWAYS));
    }

    /**
     * act 9 from the mod: right-clicking water or lava with an empty hand when there's no block behind it within
     * reach sends nothing to the server, so the mod says where the fluid was
     */
    public static void frostFluidAt(Player p, int x, int y, int z) {
        if (!Items.isAir(U.tool(p))) return;
        Block aim = p.getTargetBlockExact(6, FluidCollisionMode.ALWAYS);
        Block b = p.getWorld().getBlockAt(x, y, z);
        // it has to be the fluid you're actually looking at (or right next to it)
        if (aim == null || aim.getLocation().distanceSquared(b.getLocation()) > 2) return;
        frostFluid(p, b);
    }

    static final Map<UUID, Long> LAST_FROST = new HashMap<>();

    static void frostFluid(Player p, Block b) {
        if (b == null || p.getLocation().distance(b.getLocation()) >= 5) return;
        if (b.getType() != Material.WATER && b.getType() != Material.LAVA) return;
        // one right-click, one freeze (the server's own click and the mod's can both arrive)
        long now = System.currentTimeMillis();
        Long last = LAST_FROST.put(p.getUniqueId(), now);
        if (last != null && now - last < 150) return;
        if (!isAuth(p) || !D.skill(p, "heat.path.frost") || !D.enabled(p, "heat.frosthit")) return;
        if (!D.elixirGt(p, 3)) return;
        pay(p, 4);
        Color c = Fx.rgb(180, 180, 250);
        if (b.getType() == Material.WATER) {
            Fx.sound("entity.skeleton.converted_to_stray", 0.8, 1.1, b.getLocation());
            Fx.sound("block.powder_snow.place", 0.8, 1.1, b.getLocation());
            b.setType(Material.FROSTED_ICE);
            Fx.dust(10, c, 1, b.getLocation(), U.vec(0.3, 0.3, 0.3), 0, false);
            Sched.later(30, () -> { if (b.getType() == Material.FROSTED_ICE || b.getType().isAir()) b.setType(Material.WATER); });
        } else {
            Fx.sound("block.lava.extinguish", 0.8, 1.1, b.getLocation());
            b.setType(Material.SMOOTH_BASALT);
            Fx.dust(10, c, 1, b.getLocation(), U.vec(0.3, 0.3, 0.3), 0, false);
            Sched.later(30, () -> { if (b.getType() == Material.SMOOTH_BASALT || b.getType().isAir()) b.setType(Material.LAVA); });
        }
    }

    @EventHandler
    public void frostHit(EntityDamageEvent e) {
        if (!(Core.attacker(e) instanceof Player a)) return;
        if (!Items.isAir(U.tool(a))) return;
        Entity victim = e.getEntity();
        if (U.dist(a.getLocation(), victim.getLocation()) >= 5) return;
        if (!isAuth(a) || !D.skill(a, "heat.path.frost") || !D.enabled(a, "heat.frosthit")) return;
        if (!D.elixirGt(a, 14)) return;
        if (!cdLe(a, 13, 0)) return;
        Color c = Fx.rgb(180, 180, 250);
        if (victim.getFreezeTicks() > 200) {
            // the script took the elixir and the cooldown first and only then checked the victim stood on the ground,
            // so hitting someone mid-jump used it up and froze nothing. Now: find the ground up to 2.5 blocks under
            // them (freeze them there); if there's none, nothing is spent.
            Location ground = null;
            for (double dy = 0.35; dy <= 2.5; dy += 0.25) {
                Location at = Vec.above(victim.getLocation(), -dy);
                if (Wrath.solid(at)) {
                    ground = victim.getLocation().clone();
                    ground.setY(at.getBlock().getBoundingBox().getMaxY());
                    break;
                }
            }
            if (ground == null) return;
            pay(a, 15);
            setCd(a, 13, 10);
            Fx.dust(20, c, 1, Vec.above(victim.getLocation(), 1), U.vec(0.4, 0.5, 0.4), 0, false);
            if (ground.getY() < victim.getLocation().getY() - 0.05) victim.teleport(ground);
            Location vl = victim.getLocation();
            Fx.sound("block.glass.break", 0.7, 1.5, vl);
            Fx.sound("entity.player.hurt_freeze", 1, 0.8, vl);
            Fx.sound("block.powder_snow.place", 1, 0.7, vl);
            Fx.sound("block.amethyst_block.chime", 0.8, 1.6, vl);
            ItemDisplay d = Disp.item(vl, new ItemStack(Material.ICE), 1.5, 2.2, 1.5, null, null, null, 2);
            Location loc = victim.getLocation();
            for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
                if (x * x + y * y + z * z > 4) continue;
                Block b = loc.clone().add(x, y, z).getBlock();
                if (b.getType() == Material.WATER) b.setType(Material.FROSTED_ICE);
            }
            Sched.repeat(25, 2, i -> {
                Material at = victim.getLocation().getBlock().getType();
                if (at == Material.FIRE || at == Material.SOUL_FIRE || at == Material.LAVA) return false;
                if (!U.alive(victim)) return false;
                if (U.dist(victim.getLocation(), loc) > 5) return false;
                Fx.dust(20, c, 1, Vec.above(victim.getLocation(), 1), U.vec(0.4, 0.5, 0.4), 0, false);
                if (d != null && d.isValid()) {
                    Location to = Vec.above(victim.getLocation(), 1);
                    to.setYaw(0);
                    to.setPitch(0);
                    d.teleport(to);
                }
                victim.teleport(loc);
                return true;
            }, () -> {
                Disp.kill(d);
                Fx.sound("block.glass.break", 0.9, 1.2, loc);
                Fx.sound("block.amethyst_cluster.break", 0.8, 1.3, loc);
            });
        } else {
            double neg = -1 * (victim.getFreezeTicks() / 20.0);
            setCd(a, 13, neg);
            Object check = Vars.get(cdKey(a, 13));
            Sched.later(30, () -> {
                if (Vars.lt(cdKey(a, 13), 0) && Vars.same(check, Vars.get(cdKey(a, 13)))) setCd(a, 13, 0);
            });
        }
    }

    // ================================================================== Frozen Serum

    public static void frozenSerum(Player p) {
        if (!isAuth(p) || !D.skill(p, "heat.skill.frozenserum")) return;
        if (!cdLe(p, 6, 0)) return;
        String k = "-ability..frozenserum::" + u(p);
        if (!Vars.has(k)) {
            if (D.elixirGt(p, 14)) {
                p.setFreezeTicks(p.getFreezeTicks() + 160);
                Vars.set(k, true);
                Fx.sound("entity.evoker.cast_spell", p);
                Fx.sound("block.conduit.activate", 1, 1.2, p);
            }
        } else {
            Fx.draw(3, Particle.LARGE_SMOKE, p.getLocation(), null, 0.1, false);
            Vars.delete(k);
            Fx.sound("entity.skeleton.converted_to_stray", 1, 0.6, p);
            Fx.sound("block.beacon.deactivate", p);
            setCd(p, 6, 90);
            Sched.later(1, () -> { if (D.elixirGt(p, 14)) D.takeElixir(p, 15); });
        }
    }

    // ================================================================== Infernal Body / Blazing Jets sound layers

    static void infernalStart(Player p) {
        Location loc = p.getLocation(), mid = Vec.above(loc, 1);
        if (!ModNet.visuals()) {
            Fx.draw(8, Particle.SOUL_FIRE_FLAME, mid, U.vec(0.4, 0.6, 0.4), 0.05, false);
            Fx.draw(3, Particle.SOUL, mid, U.vec(0.4, 0.6, 0.4), 0, true);
        } else {
            ModNet.infernal(p, 0);
            Fx.sound("entity.ghast.shoot", 0.6, 0.5, loc);
            Fx.sound("entity.blaze.shoot", 0.9, 0.4, loc);
        }
        Fx.sound("entity.blaze.shoot", 0.7, 0.6, loc);
        Fx.sound("item.firecharge.use", 0.7, 0.7, loc);
        Fx.sound("particle.soul_escape", 1, 0.7, loc);
        Fx.sound("block.fire.ambient", 1, 0.7, loc);
        Fx.sound("block.respawn_anchor.charge", 0.5, 1.4, loc);
    }

    static void infernalSfx(Player p, int n) {
        Location loc = p.getLocation();
        if (n % 4 == 0) Fx.sound("block.fire.ambient", 0.5, 0.8 + U.rnd(0, 0.5), loc);
        if (n % 7 == 0) Fx.sound("block.lava.pop", 0.4, 0.8 + U.rnd(0, 0.5), loc);
        if (n % 9 == 0) Fx.sound("particle.soul_escape", 0.6, 0.8 + U.rnd(0, 0.5), loc);
        if (n % 15 == 0) Fx.sound("entity.blaze.ambient", 0.35, 0.6, loc);
        if (n % 3 == 1) Fx.sound("entity.blaze.burn", 0.35, 0.5 + U.rnd(0, 0.3), loc);
        if (n % 20 == 10) Fx.sound("entity.blaze.shoot", 0.3, 0.5, loc);
    }

    static void infernalEnd(Player p) {
        Location loc = p.getLocation();
        if (!ModNet.visuals()) Fx.draw(3, Particle.SOUL, Vec.above(loc, 1), U.vec(0.4, 0.6, 0.4), 0, true);
        else ModNet.infernal(p, -1);
        Fx.sound("particle.soul_escape", 1, 0.6, loc);
        Fx.sound("block.fire.extinguish", 0.7, 1.2, loc);
        Fx.sound("block.respawn_anchor.deplete", 0.5, 1.2, loc);
    }

    static void jetStart(Player p) {
        Location loc = p.getLocation();
        if (!ModNet.visuals()) {
            Fx.draw(8, Particle.SOUL_FIRE_FLAME, loc, U.vec(0.4, 0.1, 0.4), 0.05, false);
            Fx.draw(4, Particle.LAVA, loc, U.vec(0.4, 0.2, 0.4), 0, false);
        } else {
            ModNet.jets(p, 140);
            Fx.sound("item.trident.riptide_1", 0.7, 1.3, loc);
            Fx.sound("entity.generic.explode", 0.35, 1.8, loc);
        }
        Fx.sound("entity.firework_rocket.launch", 0.9, 0.7, loc);
        Fx.sound("entity.blaze.shoot", 0.8, 0.7, loc);
        Fx.sound("particle.soul_escape", 0.8, 0.9, loc);
        Fx.sound("block.fire.ambient", 1, 0.8, loc);
    }

    static void jetSfx(Player p, int n) {
        Location loc = p.getLocation();
        if (n % 3 == 0) Fx.sound("block.fire.ambient", 0.5, 1 + U.rnd(0, 0.4), loc);
        if (n % 5 == 0) Fx.sound("entity.firework_rocket.launch", 0.2, 0.6, loc);
        if (n % 6 == 0) Fx.sound("block.lava.pop", 0.4, 0.8 + U.rnd(0, 0.5), loc);
        if (n % 8 == 0) Fx.sound("particle.soul_escape", 0.5, 0.9 + U.rnd(0, 0.4), loc);
        // a roaring burn while flying
        if (!p.isOnGround()) {
            if (n % 2 == 0) Fx.sound("entity.blaze.shoot", 0.35, 0.5 + U.rnd(0, 0.2), loc);
            if (n % 4 == 1) Fx.sound("item.firecharge.use", 0.45, 0.6 + U.rnd(0, 0.3), loc);
            if (n % 10 == 5) Fx.sound("entity.generic.explode", 0.2, 1.9, loc);
        }
    }

    static void jetEnd(Player p) {
        Location loc = p.getLocation();
        if (!ModNet.visuals()) Fx.draw(2, Particle.SOUL, loc, U.vec(0.4, 0.5, 0.4), 0, true);
        else ModNet.jets(p, 0);
        Fx.sound("block.fire.extinguish", 0.7, 1.1, loc);
        Fx.sound("particle.soul_escape", 0.7, 0.7, loc);
    }

    // ================================================================== Infernal Body

    static org.bukkit.scoreboard.Team orangeTeam() {
        var sb = Bukkit.getScoreboardManager().getMainScoreboard();
        var t = sb.getTeam("authority_orange");
        if (t == null) {
            t = sb.registerNewTeam("authority_orange");
            t.color(net.kyori.adventure.text.format.NamedTextColor.GOLD);
        }
        return t;
    }

    static void glow(Player p, boolean on) {
        try {
            if (on) orangeTeam().addEntry(p.getName());
            else orangeTeam().removeEntry(p.getName());
        } catch (Throwable ignored) {}
        p.setGlowing(on);
    }

    public static void infernalBody(Player p) {
        if (!isAuth(p) || !D.skill(p, "heat.skill.infernalbody")) return;
        if (!D.elixirGt(p, 29)) return;
        if (!cdLe(p, 5, 0)) return;
        setCd(p, 5, 60);
        Fx.sound("entity.blaze.death", 1, 0.9, p);
        Fx.sound("entity.blaze.burn", 1, 0.9, p);
        Fx.sound("entity.blaze.hurt", p);
        pay(p, 30);
        String k = "-heat..infernal::" + u(p);
        Vars.set(k, 0);
        glow(p, true);
        infernalStart(p);
        Sched.repeat(200, 2, n -> {
            if (!p.isOnline()) return false;
            Vars.add(k, 3);
            Material at = p.getLocation().getBlock().getType();
            if (at == Material.WATER) {
                Vars.add(k, 2);
                Fx.draw(1, Particle.LARGE_SMOKE, p.getLocation(), null, 0.05, false);
            }
            if (at == Material.LAVA) Vars.sub(k, 2);
            if (at == Material.FIRE || at == Material.SOUL_FIRE) Vars.sub(k, 1);
            String b = biome(p);
            if (b.contains("nether") || b.contains("basalt") || b.contains("crimson") || b.contains("soul") || b.contains("warped")) Vars.sub(k, 1);
            if (Vars.ge(k, 180)) return false;
            Location l = p.getLocation(), up = Vec.above(l, 1);
            if (!ModNet.visuals()) {
                Fx.draw(2, Particle.LAVA, l, null, 0.3, false);
                Fx.draw(2, Particle.FLAME, l, null, 0.07, false);
                Fx.draw(5, Particle.FLAME, up, U.vec(0.3, 0.4, 0.3), 0.07, false);
                Fx.draw(2, Particle.SOUL_FIRE_FLAME, up, U.vec(0.3, 0.4, 0.3), 0.07, false);
                if (U.chance(35)) Fx.draw(1, Particle.SOUL, up, U.vec(0.35, 0.5, 0.35), 0, true);
                if (U.chance(35)) Fx.draw(1, Particle.ELECTRIC_SPARK, up, U.vec(0.3, 0.4, 0.3), 0.1, false);
            } else ModNet.infernal(p, (float) Math.min(1, Vars.num(k, 0) / 180.0)); // every round: the thermometer on the HUD follows it
            infernalSfx(p, n);
            for (Entity en : U.near(l, 2)) {
                if (en == p || trusted(p, en)) continue;
                ignite(en);
                if (en instanceof Player ep) removeTempFireRes(ep);
            }
            return true;
        }, () -> {
            glow(p, false);
            Vars.delete(k);
            Fx.sound("entity.generic.extinguish_fire", p);
            Fx.draw(10, Particle.LARGE_SMOKE, p.getLocation(), null, 0.05, false);
            infernalEnd(p);
        });
    }

    @EventHandler
    public void infernalArmor(EntityDamageEvent e) {
        Entity v = e.getEntity();
        if (!isAuth(v)) return;
        String k = "-heat..infernal::" + u(v);
        if (!Vars.has(k) || !Vars.lt(k, 180)) return;
        if (e.getCause() == EntityDamageEvent.DamageCause.PROJECTILE || e.getCause() == EntityDamageEvent.DamageCause.FIRE) e.setCancelled(true);
    }

    @EventHandler
    public void infernalShot(PlayerInteractEvent e) {
        if (!Wrath.leftClick(e)) return;
        Player p = e.getPlayer();
        if (!isAuth(p)) return;
        String k = "-heat..infernal::" + u(p);
        if (!Vars.has(k) || !Vars.lt(k, 180)) return;
        Vars.add(k, 5);
        Vector v = Vec.between(p.getLocation(), Vec.infront(p.getLocation(), 5));
        Location loc = Vec.above(p.getLocation(), 1);
        Fx.sound("entity.firework_rocket.twinkle", 0.6, 1.3, p);
        boolean vis = ModNet.visuals();
        if (vis) {
            Fx.sound("entity.blaze.shoot", 0.8, 1.2, p);
            Fx.sound("item.firecharge.use", 0.6, 1.5, p);
        }
        for (int i = 1; i <= 5; i++) {
            Vec.setLength(v, i);
            Location at = Vec.add(loc, v);
            if (vis) continue;
            if (U.chance(20)) Fx.draw(1, Particle.LAVA, at, null, 0.1, false);
            if (U.chance(50)) Fx.draw(1, Particle.SMOKE, at, null, 0.1, false);
            Fx.draw(1, Particle.FLAME, at, null, 0, false);
            Fx.draw(1, Particle.FLAME, at, null, 0.05, false);
        }
        Location end = Vec.add(loc, v);
        if (vis) {
            ModNet.fireShot(loc, end);
            Fx.sound("entity.generic.explode", 0.3, 1.6, end);
            Fx.sound("item.firecharge.use", 0.7, 0.7, end);
        }
        Fx.sound("entity.firework_rocket.blast", 1, 1.1, end);
        for (Entity en : U.near(end, 2.5)) {
            if (en == p || trusted(p, en)) continue;
            ignite(en);
            U.damage(en, 1.5, DamageType.IN_FIRE);
            U.setInvulnerable(en, 0);
        }
    }

    // ================================================================== Frost Ring

    public static void frostRing(Player p) {
        if (!isAuth(p) || !D.skill(p, "heat.skill.frostring")) return;
        if (!D.elixirGt(p, 29)) return;
        if (!cdLe(p, 7, 0)) return;
        setCd(p, 7, 60);
        pay(p, 30);
        Fx.sound("entity.skeleton.converted_to_stray", p.getLocation());
        Location loc = Vec.above(p.getLocation(), 0.2);
        if (!ModNet.visuals()) {
            Shapes.particleRing(loc, Particle.SNOWFLAKE, 7, 115, 1);
            Shapes.particleRing(loc, Particle.DOLPHIN, 7, 112, 0.5);
            Shapes.coloredRing(loc, Fx.color("light blue"), 1, 7, 114, 0.5);
        } else {
            // a lighter vanilla ring under the mod's
            Shapes.particleRing(loc, Particle.SNOWFLAKE, 7, 45, 1);
            ModNet.frost(p, loc, 7.2f, 245, 200);
            Fx.sound("entity.breeze.wind_burst", 1, 0.6, loc);
            Fx.sound("entity.breeze.shoot", 0.7, 0.5, loc);
        }
        // the cold slams down
        Fx.sound("block.glass.break", 1, 0.6, loc);
        Fx.sound("entity.player.hurt_freeze", 1, 0.7, loc);
        Fx.sound("block.amethyst_block.resonate", 1, 0.8, loc);
        Fx.sound("entity.generic.explode", 0.35, 1.7, loc);
        Fx.sound("block.powder_snow.place", 1, 0.5, loc);
        FrostGround.start(p, loc);
        Sched.later(5, () -> Sched.repeat(60, 4, ct -> {
            for (Entity en : U.near(loc, 7)) {
                if (en == p || trusted(p, en)) {
                    Vars.set("-heat..noflame::" + u(en), 3);
                    if (en == p) en.setFreezeTicks(en.getFreezeTicks() + 30);
                } else {
                    if (!U.alive(en)) continue;
                    if (en instanceof Item || en instanceof Display) continue;
                    en.setFreezeTicks(en.getFreezeTicks() + 40);
                    U.potion(en, PotionEffectType.SLOWNESS, 3, 14);
                    if (ct % 5 == 0 && ModNet.visuals()) ModNet.chill(en, 24);
                    if (en instanceof LivingEntity && ct % 5 == 0) U.absoluteDamage(en, p, 0.5);
                }
            }
            return true;
        }));
    }

    @EventHandler
    public void noCombust(EntityCombustEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (Vars.has("-heat..noflame::" + u(p))) e.setCancelled(true);
        if (D.skill(p, "heat.skill.habitualcold")) e.setCancelled(true);
    }

    // ================================================================== Blazing Jets

    public static void blazingJets(Player p) {
        if (!isAuth(p) || !D.skill(p, "heat.skill.blazingjets")) return;
        if (!D.elixirGt(p, 24)) return;
        if (!cdLe(p, 4, 0)) return;
        setCd(p, 4, 40);
        pay(p, 25);
        Fx.sound("entity.blaze.death", 0.7, 1, p);
        Fx.sound("entity.blaze.hurt", 2, 1, p);
        Fx.sound("item.firecharge.use", 3, 1, p);
        jetStart(p);
        if (p.isOnGround()) U.push(p, U.up(), 0.45);
        boolean[] s = {false};
        Color orange = Fx.color("orange");
        Sched.repeat(70, 2, c -> {
            if (!U.alive(p)) return false;
            Location l = p.getLocation();
            if (!p.isOnGround()) {
                if (!s[0]) {
                    s[0] = true;
                    Fx.sound("item.firecharge.use", 1, 1, p);
                }
                U.potion(p, PotionEffectType.LEVITATION, 1, 3, true, true);
                U.push(p, l.getDirection(), 0.18);
                if (!ModNet.visuals()) {
                Fx.draw(1, Particle.FLAME, l, null, 0, false);
                Location la = Vec.left(Vec.above(l, 1), 0.36), ra = Vec.right(Vec.above(l, 1), 0.36);
                Fx.draw(1, Particle.FLAME, la, null, 0, false);
                Fx.draw(1, Particle.FLAME, ra, null, 0, false);
                Fx.draw(1, Particle.SOUL_FIRE_FLAME, la, null, 0, false);
                Fx.draw(1, Particle.SOUL_FIRE_FLAME, ra, null, 0, false);
                }
            } else s[0] = false;
            Vector off = U.vec(0.25, 0.15, 0.25);
            if (!ModNet.visuals()) {
                Fx.dust(20, orange, 1, l, off, 0, false);
                Fx.draw(10, Particle.FLAME, l, off, 0, false);
                Fx.draw(3, Particle.SOUL_FIRE_FLAME, l, off, 0, false);
                Fx.draw(3, Particle.SMOKE, l, off, 0, false);
                if (U.chance(40)) Fx.draw(1, Particle.SOUL, l, U.vec(0.3, 0.3, 0.3), 0, true);
                if (U.chance(40)) Fx.draw(2, Particle.ELECTRIC_SPARK, l, U.vec(0.3, 0.2, 0.3), 0.15, false);
                if (U.chance(20)) Fx.draw(1, Particle.LAVA, l, off, 0, false);
            }
            jetSfx(p, c);
            for (Block b : blocksAround(l, 3.5)) if (b.getType() == Material.COBWEB) deleteCob(b);
            if (l.getBlock().getType() == Material.WATER) return false;
            for (Entity en : U.near(l, 3.5)) {
                if (en == p || trusted(p, en)) continue;
                if (!U.alive(en) || en instanceof Item || en instanceof Display) continue;
                ignite(en);
                if (c % 2 == 0 && en instanceof LivingEntity) {
                    U.setInvulnerable(en, 0);
                    U.damage(en, 0.5, DamageType.IN_FIRE);
                }
            }
            return true;
        }, () -> {
            Fx.sound("entity.generic.extinguish_fire", p);
            jetEnd(p);
        });
    }

    static List<Block> blocksAround(Location c, double r) {
        List<Block> out = new ArrayList<>();
        int ri = (int) Math.ceil(r);
        for (int x = -ri; x <= ri; x++) for (int y = -ri; y <= ri; y++) for (int z = -ri; z <= ri; z++) {
            Block b = c.clone().add(x, y, z).getBlock();
            if (b.getLocation().add(0.5, 0.5, 0.5).distanceSquared(c) <= r * r) out.add(b);
        }
        return out;
    }

    // ================================================================== cobwebs

    static void bodyWebs(Player p) {
        Location loc = p.getLocation();
        boolean first = true;
        for (int ix = 0; ix <= 1; ix++) for (int iz = 0; iz <= 1; iz++) for (int iy = 0; iy <= 2; iy++) {
            Block b = loc.clone().add(-0.42 + ix * 0.84, 0.1 + iy * 0.8, -0.42 + iz * 0.84).getBlock();
            if (b.getType() == Material.COBWEB) {
                burnWeb(b, first);
                first = false;
            }
        }
    }

    static void webSound(Location c) {
        Fx.sound("block.cobweb.break", 0.7, 1.5, c);
        Fx.sound("item.firecharge.use", 0.5, 1.7, c);
        Fx.sound("block.fire.ambient", 0.6, 1.3, c);
    }

    static void burnWeb(Block b, boolean snd) {
        if (b.getType() != Material.COBWEB) return;
        b.setType(Material.AIR);
        Location c = b.getLocation().add(0.5, 0.5, 0.5);
        if (snd) webSound(c);
        Fx.draw(12, Particle.FLAME, c, U.vec(0.3, 0.3, 0.3), 0.03, false);
        Fx.draw(8, Particle.DUST_COLOR_TRANSITION, c, U.vec(0.3, 0.3, 0.3), 0, Fx.dustT(Fx.rgb(255, 170, 40), Fx.rgb(60, 30, 20), 1.4), false);
        Fx.draw(3, Particle.LAVA, c, U.vec(0.3, 0.3, 0.3), 0, false);
        Fx.draw(3, Particle.SMOKE, c, U.vec(0.2, 0.2, 0.2), 0.02, false);
        Sched.later(3, () -> {
            Fx.draw(4, Particle.FLAME, c, U.vec(0.25, 0.2, 0.25), 0.01, false);
            Fx.draw(3, Particle.DUST_COLOR_TRANSITION, c, U.vec(0.3, 0.3, 0.3), 0, Fx.dustT(Fx.rgb(255, 120, 30), Fx.rgb(40, 30, 30), 1), false);
            Fx.draw(2, Particle.LARGE_SMOKE, c, U.vec(0.15, 0.2, 0.15), 0.01, false);
        });
    }

    static final Set<Location> BURNING = new HashSet<>();

    static void deleteCob(Block b) {
        Location loc = b.getLocation();
        if (b.getType() != Material.COBWEB || !BURNING.add(loc)) return;
        Color orange = Fx.color("orange");
        Sched.repeat(5, 1, i -> {
            if (loc.getBlock().getType() != Material.COBWEB) return false;
            double ll = i / 12.0;
            int l = i / 2;
            Fx.draw(l, Particle.FLAME, loc, U.vec(ll, ll, ll), 0, false);
            Fx.dust(l, orange, 1, loc, U.vec(ll, ll, ll), 0, false);
            return true;
        }, () -> {
            if (loc.getBlock().getType() == Material.COBWEB) {
                loc.getBlock().setType(Material.AIR);
                webSound(loc.clone().add(0.5, 0.5, 0.5));
            }
            BURNING.remove(loc);
        });
    }

    // ================================================================== Remote Detonation

    public static void detonation(Player p) {
        if (!isAuth(p) || !D.skill(p, "heat.skill.remotedetonation")) return;
        if (!D.elixirGt(p, 19)) return;
        if (!cdLe(p, 3, 0)) return;
        String list = "-heat..detonations::" + u(p);
        if (Vars.size(list) < 5) {
            setCd(p, 3, 4);
            pay(p, 20);
            Vars.listAdd(list, p.getLocation());
            Fx.draw(5, Particle.LAVA, p.getLocation(), null, 0.1, false);
            Fx.sound("block.lava.extinguish", p);
            Fx.draw(5, Particle.LARGE_SMOKE, p.getLocation(), null, 0.07, false);
        } else {
            Txt.send(p, "&cYou already have 5 mines placed. &7Double right click to detonate them.");
        }
    }

    @EventHandler
    public void detClean(PlayerQuitEvent e) { Vars.deleteList("-heat..detonations::" + u(e.getPlayer())); }

    @EventHandler
    public void detCleanDeath(EntityDeathEvent e) { Vars.deleteList("-heat..detonations::" + u(e.getEntity())); }

    @EventHandler
    public void detonate(PlayerInteractEvent e) {
        if (Wrath.rightClick(e)) detonate(e.getPlayer());
    }

    @EventHandler
    public void detonateEntity(PlayerInteractEntityEvent e) {
        if (e.getHand() == EquipmentSlot.HAND) detonate(e.getPlayer());
    }

    static void detonate(Player p) {
        if (!D.skill(p, "heat.skill.remotedetonation")) return;
        String list = "-heat..detonations::" + u(p);
        if (!Vars.listSet(list)) return;
        if (Vars.isTrue("doubleclick::" + u(p))) {
            Vars.delete("doubleclick::" + u(p));
            List<Object> mines = Vars.list(list);
            Vars.deleteList(list);
            setCd(p, 3, 25);
            Color orange = Fx.color("orange");
            new Object() {
                int idx = 0;
                void next() {
                    if (idx >= mines.size()) return;
                    if (!(mines.get(idx++) instanceof Location mine)) { next(); return; }
                    Location t = Vec.above(mine, 0.5);
                    Fx.sound("entity.dragon_fireball.explode", 5, 1, t);
                    Fx.sound("entity.generic.explode", 5, 1, t);
                    Fx.sound("block.respawn_anchor.deplete", 5, 0.7, t);
                    Vector v = Vec.between(mine, Vec.above(mine, 10));
                    Set<UUID> hit = new HashSet<>();
                    for (int j = 1; j <= 10; j++) {
                        Vec.setLength(v, j);
                        Location at = Vec.add(t, v);
                        Fx.draw(10, Particle.LAVA, at, U.vec(0.1, 0.3, 0.1), 0.3, false);
                        Fx.dust(10, orange, 1.5, at, U.vec(0.1, 0.3, 0.1), 0.3, false);
                        for (Entity en : U.near(at, 4.5)) {
                            if (en == p || trusted(p, en)) continue;
                            if (en instanceof Item || !U.alive(en) || en instanceof Projectile || en instanceof Display) continue;
                            if (!(en instanceof LivingEntity)) continue;
                            if (!hit.add(en.getUniqueId())) continue;
                            U.setInvulnerable(en, 0);
                            U.damage(en, 3, p);
                            U.absoluteDamage(en, p, 2);
                            Vector kb = Vec.between(t, en.getLocation());
                            kb.setY(0);
                            if (kb.length() > 0.1) Vec.setLength(kb, 1); else kb = new Vector(0.01, 0, 0);
                            kb.setY(0.6);
                            U.push(en, kb, 0.9);
                            ignite(en);
                        }
                    }
                    Fx.draw(1, Particle.EXPLOSION_EMITTER, t, null, 0, false);
                    Shapes.firework(t, orange);
                    Fx.draw(30, Particle.LAVA, t, null, 0.1, false);
                    Fx.draw(30, Particle.LAVA, t, null, 0.5, false);
                    Fx.draw(30, Particle.LARGE_SMOKE, t, null, 0.08, false);
                    Fx.draw(30, Particle.LARGE_SMOKE, Vec.above(t, 1.5), null, 0.05, true);
                    Fx.draw(20, Particle.LARGE_SMOKE, Vec.above(t, 1.5), null, 0.1, true);
                    for (int i = 0; i < 30; i++) {
                        Location r = t.clone().add(-U.rnd(-1, 1), 2, -U.rnd(-1, 1));
                        Vector vv = Vec.between(t, r);
                        Location up = Vec.above(t, 1.5);
                        Fx.draw(0, Particle.FLAME, up, vv, 0.2, true);
                        Fx.draw(0, Particle.FLAME, up, vv, 0.1, true);
                        Fx.draw(0, Particle.FLAME, up, vv, 0.3, true);
                    }
                    Sched.later(5, this::next);
                }
            }.next();
        } else {
            Vars.set("doubleclick::" + u(p), true);
            Sched.later(4, () -> Vars.delete("doubleclick::" + u(p)));
        }
    }

    // ================================================================== Frost Piercer

    public static void frostPiercer(Player p) {
        if (!isAuth(p) || !D.skill(p, "heat.skill.frostpiercer")) return;
        if (!D.elixirGt(p, 39)) return;
        if (!cdLe(p, 2, 0)) return;
        setCd(p, 2, 80);
        pay(p, 40);
        Fx.sound("entity.warden.sonic_charge", 1, 1.2, p);
        float y = p.getLocation().getYaw();
        Vector v = Vec.sph(1, y - 90, -90), v1 = Vec.sph(1, y - 90, 90), v2 = Vec.sph(1, y + 90, -90), v3 = Vec.sph(1, y + 90, 90);
        Sched.repeat(30, 1, i -> {
            float yaw = p.getLocation().getYaw();
            Location loc = Vec.above(Vec.infront(p.getLocation(), 1), 1);
            Vec.addPitch(v, 6);
            Vec.addPitch(v1, -6);
            Vec.addPitch(v2, 6);
            Vec.addPitch(v3, -6);
            Vec.setYaw(v, yaw - 90);
            Vec.setYaw(v1, yaw - 90);
            Vec.setYaw(v2, yaw + 90);
            Vec.setYaw(v3, yaw + 90);
            Vector push = Vec.between(Vec.add(loc, v), loc), push1 = Vec.between(Vec.add(loc, v1), loc);
            Fx.draw(0, Particle.END_ROD, Vec.add(loc, v), push, 0.05, false);
            Fx.draw(0, Particle.END_ROD, Vec.add(loc, v), push1, 0.05, false);
            Vector push2 = Vec.between(Vec.add(loc, v2), loc), push3 = Vec.between(Vec.add(loc, v3), loc);
            Fx.draw(0, Particle.END_ROD, Vec.add(loc, v2), push2, 0.05, false);
            Fx.draw(0, Particle.END_ROD, Vec.add(loc, v3), push3, 0.05, false);
            return true;
        }, () -> Sched.repeat(3, 5, i -> {
            Fx.sound("entity.warden.sonic_boom", 1, 1.2, p);
            Fx.sound("entity.warden.sonic_boom", 1, 1.2, p);
            Fx.sound("entity.skeleton.converted_to_stray", 1, 0.5, p);
            shootIcicle(Vec.above(Vec.infront(p.getLocation(), 1), 1), p);
            return true;
        }));
    }

    static void shootIcicle(Location from, Player player) {
        Fx.sound("block.glass.break", 1, 0.4, player);
        Fx.sound("entity.evoker.cast_spell", 1, 0.9, player);
        Vector v = Vec.between(Vec.above(Vec.infront(from, 1), 1.3), Vec.infront(Vec.above(from, 1.3), 25));
        Vec.setLength(v, 1);
        Fx.draw(5, Particle.END_ROD, Vec.add(from, v), U.vec(0.2, 0.2, 0.2), 0, false);
        ItemStack snowball = new ItemStack(Material.SNOWBALL);
        Color lb = Fx.color("light blue"), c2 = Fx.rgb(50, 230, 250);
        new Object() {
            int j = 1;
            void step() {
                while (j <= 75) {
                    Location pl = player.getLocation();
                    Vector v1 = Vec.between(Vec.above(Vec.infront(pl, 1), 1.3), Vec.infront(Vec.above(pl, 1.3), 25));
                    Vec.setLength(v, j / 3.0);
                    Vec.setLength(v1, j / 3.0);
                    Location loc = Vec.add(Vec.add(from, v), v1);
                    if (Wrath.solid(loc)) return;
                    if (U.chance(50)) Fx.draw(1, Particle.ITEM, loc, null, 0, snowball, false);
                    Fx.draw(1, Particle.END_ROD, Vec.infront(loc, 1), null, 0.01, true);
                    Fx.draw(3, Particle.DUST_COLOR_TRANSITION, loc, U.vec(0.1, 0.1, 0.1), 0, Fx.dustT(lb, c2, 1), true);
                    for (Entity en : U.near(loc, 1.75)) {
                        if (en == player || trusted(player, en)) continue;
                        if (en instanceof Item || !U.alive(en) || en instanceof Projectile || en instanceof Display) continue;
                        U.absoluteDamage(en, player, 1.25);
                        U.damage(en, 2, player);
                        en.setFreezeTicks(en.getFreezeTicks() + 300);
                        Fx.sound("entity.skeleton.converted_to_stray", en);
                        Fx.soundTo("entity.arrow.hit_player", 0.3, 1, player);
                        U.potion(en, PotionEffectType.SLOWNESS, 5, 80);
                        Fx.draw(20, Particle.ITEM, Vec.above(en.getLocation(), 1), null, 0.1, snowball, false);
                        return;
                    }
                    boolean wait = j % 2 == 0;
                    j++;
                    if (wait) { Sched.later(1, this::step); return; }
                }
            }
        }.step();
    }

    // ================================================================== Flame Piercer

    @EventHandler
    public void fpJoin(PlayerJoinEvent e) { Vars.set("-heat..flamepiercer::" + u(e.getPlayer()), 0); }

    @EventHandler
    public void fpDeath(PlayerDeathEvent e) { Vars.set("-heat..flamepiercer::" + u(e.getEntity()), 0); }

    /** location front blocks in front, right blocks to the right and up blocks above p */
    static Location rel(Player p, double front, double right, double up) {
        return Vec.above(Vec.right(Vec.infront(p.getLocation(), front), right), up);
    }

    public static void flamePiercer(Player p) {
        if (!isAuth(p) || !D.skill(p, "heat.skill.flamepiercer")) return;
        if (!D.elixirGt(p, 24)) return;
        String k = "-heat..flamepiercer::" + u(p);
        if (!Vars.gt(k, 0)) return;
        Vars.sub(k, 1);
        D.takeElixir(p, 25);
        Fx.sound("entity.warden.sonic_charge", 1, 1.2, p);
        double[] n = {2.5};
        Color orange = Fx.color("orange");
        Sched.repeat(25, 1, i -> {
            n[0] -= 0.1;
            double nn = n[0], dn = nn / 2;
            Location[] locs = {
                    rel(p, 1, nn, 1.3), rel(p, 1, -nn, 1.3), rel(p, 1, 0, nn + 1.3), rel(p, 1, 0, 1.3 - nn),
                    rel(p, 1, dn, 1.3 + dn), rel(p, 1, -dn, 1.3 + dn), rel(p, 1, dn, 1.3 - dn), rel(p, 1, -dn, 1.3 - dn)};
            for (Location l : locs) {
                Fx.dust(1, orange, 1, l, null, 0, false);
                if (U.chance(20)) Fx.draw(1, Particle.SMOKE, l, null, 0.05, false);
            }
            return true;
        }, () -> Sched.repeat(6, 1, i -> {
            Fx.dust(1, orange, i, rel(p, 1, 0, 1.3), null, 0, false);
            return true;
        }, () -> fireFlame(p)));
    }

    static void fireFlame(Player p) {
        Fx.sound("entity.warden.sonic_boom", 1, 1.2, p);
        Fx.sound("entity.warden.sonic_boom", 1, 0.5, p);
        Fx.sound("block.bell.use", p);
        U.push(p, p.getLocation().getDirection().multiply(-1), 0.5);
        Fx.sound("entity.ghast.shoot", 3, 1, p);
        Location loc = Vec.above(p.getLocation(), 1.5);
        Vector v = Vec.between(p.getLocation(), Vec.infront(p.getLocation(), 30));
        Vector v1 = Vec.sph(1.7, 0, 0), v2 = Vec.sph(1.7, 0, 0), v3 = Vec.sph(1.7, 0, 0), v4 = Vec.sph(1.7, 0, 0);
        Vector v5 = Vec.sph(1.3, 0, 0), v6 = Vec.sph(1.3, 0, 0);
        Color orange = Fx.color("orange"), gold = Fx.rgb(255, 185, 0);
        Set<UUID> used = new HashSet<>();
        new Object() {
            int j = 1;
            void step() {
                while (j <= 30) {
                    Vec.setLength(v, j);
                    Location ee = Vec.add(loc, v);
                    Fx.draw(0, Particle.FLAME, ee, v, 0.5, false);
                    Fx.dust(1, orange, 4, ee, null, 0, true);
                    Fx.dust(5, gold, 1, ee, U.vec(0.3, 0.3, 0.3), 0, true);
                    Fx.draw(1, Particle.LAVA, ee, null, 0.5, true);
                    Fx.draw(13, Particle.FLAME, ee, U.vec(0.4, 0.4, 0.4), 0, true);
                    Vec.setPitch(v1, j * 10);
                    Fx.draw(0, Particle.SOUL_FIRE_FLAME, Vec.add(ee, v1), v, 0.04, true);
                    Vec.setPitch(v2, j * -10);
                    Fx.draw(0, Particle.SOUL_FIRE_FLAME, Vec.add(ee, v2), v, 0.04, true);
                    Vec.setYaw(v3, j * 20);
                    Fx.draw(0, Particle.SOUL_FIRE_FLAME, Vec.add(ee, v3), v, 0.04, true);
                    Vec.setYaw(v4, j * -20);
                    Fx.draw(0, Particle.SOUL_FIRE_FLAME, Vec.add(ee, v4), v, 0.04, true);
                    Vec.setPitch(v5, j * 10);
                    Vec.setYaw(v5, j * 15);
                    Fx.dust(4, orange, 1.25, Vec.add(ee, v5), U.vec(0.2, 0.2, 0.2), 0, true);
                    Vec.setPitch(v6, j * -10);
                    Vec.setYaw(v6, j * -15);
                    Fx.dust(4, orange, 1.25, Vec.add(ee, v6), U.vec(0.2, 0.2, 0.2), 0, true);
                    Fx.draw(4, Particle.SMOKE, Vec.add(ee, v5), U.vec(0.2, 0.2, 0.2), 0.01, true);
                    Fx.draw(4, Particle.SMOKE, Vec.add(ee, v6), U.vec(0.2, 0.2, 0.2), 0.01, true);
                    for (Entity en : U.near(ee, 2.5)) {
                        if (en == p || trusted(p, en)) continue;
                        if (en instanceof Item || en instanceof Display || en instanceof ExperienceOrb || !U.alive(en)) continue;
                        if (en instanceof Player ep) removeTempFireRes(ep);
                        if (used.add(en.getUniqueId())) {
                            U.push(en, Vec.between(ee, en.getLocation()), 1);
                            U.push(en, U.up(), 0.3);
                            U.damage(en, 3, DamageType.ON_FIRE);
                            U.absoluteDamage(en, p, 2.25);
                            ignite(en);
                        }
                    }
                    boolean wait = j % 3 == 0;
                    j++;
                    if (wait) { Sched.later(1, this::step); return; }
                }
            }
        }.step();
    }

    /** takes fire resistance away for 4 seconds, then gives it back */
    static void removeTempFireRes(Player p) {
        PotionEffect fr = p.getPotionEffect(PotionEffectType.FIRE_RESISTANCE);
        if (fr != null) p.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
        Sched.later(80, () -> {
            if (fr != null && p.isOnline()) p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, fr.getDuration(), fr.getAmplifier(), fr.isAmbient(), fr.hasParticles(), fr.hasIcon()));
        });
    }

    // ================================================================== every tick / every 2 ticks

    public static void enable() {
        Sched.timer(1, 1, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                String k = "-heat..infernal::" + u(p);
                if (Vars.has(k) && Vars.lt(k, 180)) bodyWebs(p);
            }
        });
        Sched.timer(2, 2, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (SnowWalker.active(p) || (isAuth(p) && D.skill(p, "heat.skill.habitualcold"))) SnowWalker.tick(p);
            }
        });
    }

    @EventHandler
    public void snowQuit(PlayerQuitEvent e) { SnowWalker.forget(e.getPlayer()); }

    @EventHandler
    public void snowDeath(PlayerDeathEvent e) { SnowWalker.forget(e.getEntity()); }

    // ================================================================== Frost Ring ground (fake blocks, frostT*)

    static final class FrostGround {
        final Player p;
        final Location c;
        final Map<String, Location> tc = new LinkedHashMap<>();
        final Map<String, Integer> tf = new HashMap<>(), tg = new HashMap<>();
        final Map<String, Double> tr = new HashMap<>(), tj = new HashMap<>();
        final Set<String> tb = new HashSet<>(), tu = new HashSet<>(), tx = new HashSet<>(), tz = new HashSet<>();
        final Map<UUID, Player> tv = new LinkedHashMap<>();

        FrostGround(Player p, Location c) { this.p = p; this.c = c.clone(); }

        static final org.bukkit.block.data.BlockData SNOW_LAYER = Material.SNOW.createBlockData(), AIR = Material.AIR.createBlockData();

        static org.bukkit.block.data.BlockData floor(int code) {
            return switch (code) {
                case 2 -> Material.PACKED_ICE.createBlockData();
                case 3 -> Material.BLUE_ICE.createBlockData();
                case 4 -> Material.ICE.createBlockData();
                default -> Material.SNOW_BLOCK.createBlockData();
            };
        }

        static double sinD(double a) { return Math.sin(Math.toRadians(a)); }
        static double cosD(double a) { return Math.cos(Math.toRadians(a)); }

        static int pattern(double d, double ex, double ez) {
            double x = U.rnd(0, 1);
            if (d < 1.2) return 3;
            if (d >= 6.4) return x < 0.6 ? 3 : 2;
            double a = Math.toDegrees(Math.atan2(ez, ex));
            double df = U.mod(a + 390, 60) - 30;
            double perp = d * Math.abs(sinD(df)), along = d * cosD(df);
            if (perp < 0.65) return 3;
            double v1 = along - 1.9;
            if (v1 > 0.3 && v1 < 1.5 && Math.abs(perp - v1) < 0.5) return 2;
            double v2 = along - 4.5;
            if (v2 > 0.3 && v2 < 1.5 && Math.abs(perp - v2) < 0.5) return 2;
            if (d >= 3.5 && d < 4.1) return 2;
            if (x < 0.8) return 1;
            if (x < 0.94) return 2;
            return 4;
        }

        static int rollDecor() { return U.rnd(0, 1) > 0.65 ? 0 : 1; }

        List<Player> viewers() {
            List<Player> vs = new ArrayList<>();
            for (Player pl : Bukkit.getOnlinePlayers())
                if (pl.getWorld() == c.getWorld() && pl.getLocation().distance(c) < 64) vs.add(pl);
            return vs;
        }

        static void see(Collection<Player> v, Location l, org.bukkit.block.data.BlockData d) {
            for (Player pl : v) if (pl.isOnline() && pl.getWorld() == l.getWorld()) pl.sendBlockChange(l, d);
        }

        static void real(Collection<Player> v, Location l) { see(v, l, l.getBlock().getBlockData()); }

        static void revert(Collection<Player> v, Location fl, int dc, boolean tall) {
            real(v, fl);
            if (dc > 0) real(v, fl.clone().add(0, 1, 0));
            if (tall) real(v, fl.clone().add(0, 2, 0));
        }

        void resend(Player pl) {
            List<Player> one = List.of(pl);
            for (var en : tc.entrySet()) {
                String k = en.getKey();
                Location l = en.getValue();
                see(one, l, floor(tf.get(k)));
                if (tu.contains(k)) see(one, l.clone().add(0, 2, 0), AIR);
                if (tb.contains(k) && tg.get(k) > 0) see(one, l.clone().add(0, 1, 0), SNOW_LAYER);
            }
        }

        static boolean solid(Block b) { return b.getType().isSolid(); }

        void add(String key, double dx, double dz, int fc, double d, List<Player> fr, List<Player> fo) {
            Location l = c.clone().add(dx, 2, dz);
            boolean found = false;
            for (int i = 0; i < 14; i++) {
                if (solid(l.getBlock()) && !solid(l.clone().add(0, 1, 0).getBlock())) { found = true; break; }
                l.add(0, -1, 0);
            }
            if (!found) return;
            int dc = 0;
            boolean tall = false;
            Block ab = l.clone().add(0, 1, 0).getBlock();
            if (ab.getType().isAir()) {
                if (fc == 1) dc = rollDecor();
            } else if (ab.getType() != Material.WATER && ab.getType() != Material.LAVA) {
                dc = 1;
                Block a2 = l.clone().add(0, 2, 0).getBlock();
                Material m = a2.getType();
                if (!m.isAir() && !m.isSolid() && m != Material.WATER && m != Material.LAVA) tall = true;
            }
            tc.put(key, l);
            tf.put(key, fc);
            tg.put(key, dc);
            tr.put(key, d);
            tj.put(key, U.rnd(-0.6, 0.6));
            see(fr, l, floor(fc));
            see(fo, l, floor(fc));
            if (tall) {
                tu.add(key);
                Location a2 = l.clone().add(0, 2, 0);
                see(fr, a2, AIR);
                see(fo, a2, AIR);
            }
        }

        void row(double dx, double rr, List<Player> fr, List<Player> fo) {
            int n = (int) Math.ceil(rr) + 2, rows = 2 * n + 1;
            double cx = c.getX(), cz = c.getZ();
            double wx = Math.floor(cx) + dx, ex = (wx + 0.5) - cx;
            for (int i = 1; i <= rows; i++) {
                int dz = i - 1 - n;
                double wz = Math.floor(cz) + dz, ez = (wz + 0.5) - cz;
                double d = Math.sqrt(ex * ex + ez * ez);
                String key = Txt.n(wx) + "_" + Txt.n(wz);
                if (!tc.containsKey(key) && d < rr) add(key, dx, dz, pattern(d, ex, ez), d, fr, fo);
            }
        }

        void bloom(double br, List<Player> v) {
            Color col = Fx.rgb(220, 240, 255);
            for (var en : tc.entrySet()) {
                String k = en.getKey();
                if (tb.contains(k) || tr.get(k) > br) continue;
                tb.add(k);
                if (tg.get(k) > 0) {
                    see(v, en.getValue().clone().add(0, 1, 0), SNOW_LAYER);
                    if (U.chance(ModNet.visuals() ? 15 : 40)) Fx.dust(2, col, 1, en.getValue().clone().add(0, 1.2, 0), U.vec(0.3, 0.1, 0.3), 0, true);
                }
            }
        }

        void sync(double rr, double br) {
            List<Player> vs = viewers(), fr = new ArrayList<>(), fo = new ArrayList<>();
            for (Player pl : vs) {
                boolean f = pl == p || D.trusted(p, pl);
                (f ? fr : fo).add(pl);
                if (!tv.containsKey(pl.getUniqueId())) {
                    tv.put(pl.getUniqueId(), pl);
                    resend(pl);
                }
            }
            int n = (int) Math.ceil(rr) + 2, rows = 2 * n + 1;
            for (int i = 1; i <= rows; i++) row(i - 1 - n, rr, fr, fo);
            bloom(br, vs);
        }

        List<Player> seen() {
            List<Player> vs = new ArrayList<>();
            for (Player pl : tv.values()) if (pl.isOnline()) vs.add(pl);
            return vs;
        }

        void fade(double gr) {
            List<Player> vs = seen();
            int n = 18;
            Sched.repeat(n + 3, 2, i0 -> {
                int i = i0;
                double pf = ((gr + 1.2) * (1 - ((double) i / n))) - 0.7;
                double ff = ((gr + 1.2) * (1 - ((i - 3.0) / n))) - 0.7;
                for (var en : tc.entrySet()) {
                    String k = en.getKey();
                    Location l = en.getValue();
                    double t = tr.get(k) + tj.get(k);
                    if (t >= pf && tx.add(k)) {
                        if (tg.get(k) > 0) real(vs, l.clone().add(0, 1, 0));
                        if (tu.contains(k)) real(vs, l.clone().add(0, 2, 0));
                    }
                    if (t >= ff && tz.add(k)) real(vs, l);
                }
                return true;
            }, this::clear);
        }

        void clear() {
            List<Player> vs = seen();
            for (var en : tc.entrySet()) revert(vs, en.getValue(), tg.get(en.getKey()), tu.contains(en.getKey()));
            tc.clear(); tf.clear(); tg.clear(); tr.clear(); tj.clear();
            tb.clear(); tu.clear(); tx.clear(); tz.clear(); tv.clear();
        }

        /** frostGround(p, c): runs next to the ring for 245 ticks */
        static void start(Player p, Location c) {
            FrostGround g = new FrostGround(p, c);
            double gro = 7.5;
            int total = 245, ft = 200;
            Color rim = Fx.rgb(185, 232, 255);
            boolean vis = ModNet.visuals();
            FrostSpikes ice = vis ? FrostSpikes.spawn(c) : null;
            Sched.repeat(total, 1, i -> {
                int k = i;
                if (k <= 14) {
                    double fw = gro * Math.min(1, (k + 1) / 8.0);
                    double bw = gro * Math.min(1, Math.max(0, k - 2) / 8.0);
                    g.sync(fw, bw);
                } else if (k < ft) {
                    if (k % 20 == 0) g.sync(gro, gro);
                }
                if (k % 30 == 0 && k < ft) Fx.sound("block.amethyst_block.chime", 0.35, 1.4 + U.rnd(0, 0.5), g.c);
                if (vis && k % 40 == 20 && k < ft) {
                    Fx.sound("entity.breeze.idle_air", 0.6, 0.6 + U.rnd(0, 0.2), g.c);
                    Fx.sound("block.powder_snow.step", 0.8, 0.6, g.c);
                }
                if (k == ft) {
                    if (ice != null) ice.shatter();
                    if (vis) Fx.sound("entity.breeze.wind_burst", 1, 0.8, g.c);
                    g.fade(gro);
                    Fx.sound("block.glass.break", 0.5, 1.6, g.c);
                    Fx.sound("block.powder_snow.break", 0.9, 0.6, g.c);
                    Fx.sound("entity.player.hurt_freeze", 0.4, 1.5, g.c);
                }
                if (k % 2 == 0) {
                    int n0 = vis ? 6 : 20, n = n0;
                    if (k > ft) n = (int) Math.round((double) n0 * (total - k) / (total - ft));
                    for (int j = 0; j < n; j++) {
                        double a = U.rnd(0, 360), r = Math.sqrt(U.rnd(0, 1)) * 7.2;
                        Fx.draw(1, Particle.SNOWFLAKE, g.c.clone().add(cosD(a) * r, 1 + U.rnd(0.5, 6), sinD(a) * r), null, 0, false);
                    }
                }
                if (k < ft) {
                    if (k % 2 == 0) {
                        for (int j = 0; j < (vis ? 1 : 3); j++) {
                            double a = U.rnd(0, 360), r = Math.sqrt(U.rnd(0, 1)) * 7;
                            Fx.draw(1, Particle.END_ROD, g.c.clone().add(cosD(a) * r, 0.3 + U.rnd(0, 1.8), sinD(a) * r), null, 0, false);
                        }
                        for (int j = 0; j < (vis && k % 4 != 0 ? 0 : (vis ? 1 : 2)); j++) {
                            double a = U.rnd(0, 360), r = Math.sqrt(U.rnd(0, 1)) * 7;
                            Fx.draw(1, Particle.CLOUD, g.c.clone().add(cosD(a) * r, 0.15 + U.rnd(0, 0.4), sinD(a) * r), null, 0, false);
                        }
                    }
                    if (k % 4 == 0 && !vis) {
                        for (int ri = 1; ri <= 20; ri++) {
                            double a = ri * 18 + k * 1.5;
                            Fx.dust(1, rim, 1, g.c.clone().add(cosD(a) * 7.1, 0.25, sinD(a) * 7.1), null, 0, true);
                        }
                    }
                }
                return true;
            }, () -> {
                if (ice != null) ice.removeNow();
                Location cc = g.c;
                Fx.sound("block.glass.break", 1, 1.1, cc);
                Fx.sound("block.amethyst_cluster.break", 0.9, 0.8, cc);
                Fx.sound("block.amethyst_block.chime", 0.6, 1.7, cc);
                Fx.sound("block.powder_snow.fall", 1, 0.7, cc);
                Fx.draw(vis ? 15 : 40, Particle.SNOWFLAKE, cc.clone().add(0, 0.6, 0), U.vec(3.5, 0.5, 3.5), 0.02, false);
                Fx.dust(vis ? 6 : 20, Fx.rgb(200, 238, 255), 1.3, cc.clone().add(0, 0.8, 0), U.vec(3.5, 0.6, 3.5), 0, true);
                Sched.later(4, () -> {
                    Fx.sound("entity.player.hurt_freeze", 0.4, 0.8, cc);
                    Fx.sound("block.amethyst_block.chime", 0.35, 1.2, cc);
                });
            });
        }
    }

    // ================================================================== Snow Walker (fake snow blocks on powder snow)

    static final class SnowWalker {
        static final Map<UUID, Map<String, Location>> SHOWN = new HashMap<>();
        static final Map<UUID, Double> LAST_Y = new HashMap<>();
        static final Map<UUID, Integer> COUNT = new HashMap<>();
        static final org.bukkit.block.data.BlockData SNOW = Material.SNOW_BLOCK.createBlockData();

        static boolean active(Player p) {
            Map<String, Location> m = SHOWN.get(p.getUniqueId());
            return m != null && !m.isEmpty();
        }

        static void forget(Player p) {
            SHOWN.remove(p.getUniqueId());
            LAST_Y.remove(p.getUniqueId());
            COUNT.remove(p.getUniqueId());
        }

        static void tick(Player p) {
            UUID id = p.getUniqueId();
            boolean on = isAuth(p) && D.skill(p, "heat.skill.habitualcold") && !p.isDead()
                    && p.getGameMode() != GameMode.SPECTATOR && !p.isSneaking();
            Map<String, Location> neu = new LinkedHashMap<>();
            boolean doLift = false;
            Location loc = p.getLocation();
            double py = loc.getY();
            double liftTo = 0;
            if (on) {
                World w = p.getWorld();
                double px = loc.getX(), pz = loc.getZ();
                Location base = loc.clone().add(0, 0.01, 0);
                int cx = (int) Math.floor(base.getX()), cz = (int) Math.floor(base.getZ()), fy = (int) Math.floor(base.getY());
                int depth = 3;
                Double last = LAST_Y.get(id);
                if (last != null) {
                    double drop = last - py;
                    if (drop > 0.8) depth = Math.min(16, 4 + (int) Math.ceil(drop * 3));
                }
                LAST_Y.put(id, py);
                boolean hasLift = false;
                int liftY = 0;
                Location liftL = null;
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = 1; dy >= -depth; dy--) {
                        Location l = base.clone().add(dx, dy, dz);
                        if (l.getBlock().getType() != Material.POWDER_SNOW) continue;
                        boolean mine = false;
                        if (dy >= 0) {
                            double ex = (cx + dx + 0.5) - px, ez = (cz + dz + 0.5) - pz;
                            mine = ex > -0.85 && ex < 0.85 && ez > -0.85 && ez < 0.85;
                        }
                        if (!mine) {
                            neu.put(w.getName() + "_" + (cx + dx) + "_" + (fy + dy) + "_" + (cz + dz), l);
                        } else if (dx == 0 && dz == 0) {
                            hasLift = true;
                            liftTo = fy + dy + 1;
                            liftY = fy + dy;
                            liftL = l;
                        }
                        break;
                    }
                }
                if (hasLift) {
                    if (!liftL.clone().add(0, 1, 0).getBlock().getType().isSolid()
                            && !liftL.clone().add(0, 2, 0).getBlock().getType().isSolid()
                            && liftTo - py < 2.5) {
                        doLift = true;
                        neu.put(w.getName() + "_" + cx + "_" + liftY + "_" + cz, liftL);
                    }
                }
            } else LAST_Y.remove(id);
            int cnt = COUNT.merge(id, 1, Integer::sum);
            boolean refresh = cnt % 10 == 0;
            Map<String, Location> old = SHOWN.getOrDefault(id, Map.of());
            for (var en : old.entrySet()) {
                if (neu.containsKey(en.getKey())) continue;
                Location l = en.getValue();
                if (l.getWorld() == p.getWorld()) p.sendBlockChange(l, l.getBlock().getBlockData());
            }
            for (var en : neu.entrySet()) {
                if (!old.containsKey(en.getKey()) || refresh) p.sendBlockChange(en.getValue(), SNOW);
            }
            SHOWN.put(id, neu);
            if (doLift) p.teleport(loc.clone().add(0, liftTo - py, 0));
        }
    }
}
