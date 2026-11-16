package dev.authoritysmp.auth;

import dev.authoritysmp.core.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;

/** scythe.sk - the Soul Scythe */
public final class Scythe implements Listener {

    public static final ItemStack ITEM = build();

    private static ItemStack build() {
        ItemStack i = Items.named(Material.IRON_HOE, "&bSoul Scythe", 301);
        ItemMeta m = i.getItemMeta();
        m.setUnbreakable(true);
        m.addEnchant(Enchantment.SHARPNESS, 7, true);
        m.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
        m.addAttributeModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(NamespacedKey.minecraft("scythe.attack_damage"),
                8, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        m.addAttributeModifier(Attribute.ATTACK_SPEED, new AttributeModifier(NamespacedKey.minecraft("scythe.attack_speed"),
                -2.8, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        m.addAttributeModifier(Attribute.ENTITY_INTERACTION_RANGE, new AttributeModifier(NamespacedKey.minecraft("scythe.attack_range"),
                0.5, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        i.setItemMeta(m);
        return i;
    }

    static String returnSoulColor(Integer i) {
        if (i == null) return "";
        return switch (i) {
            case 0 -> "<##292929>"; case 1 -> "<##343434>"; case 2 -> "<##474747>"; case 3 -> "<##545454>";
            case 4 -> "<##676767>"; case 5 -> "<##757575>"; case 6 -> "<##868686>"; case 7 -> "<##9B9B9B>";
            case 8 -> "<##B1B1B1>"; case 9 -> "<##C3C3C3>"; case 10 -> "&f";
            default -> "";
        };
    }

    /** true when the item is a Soul Scythe (model data 301, or the name as a fallback) */
    public static boolean scytheItem(ItemStack i) {
        if (Items.model(i) == 301) return true;
        return Items.nameText(i).contains("Soul Scythe");
    }

    static String chargeKey(Entity p) { return "-soulcharge::" + D.u(p); }

    static String lastKey(Entity p) { return "-scythe.last::" + D.u(p); }

    /** full-strength swing (on 26.2 the cooldown is already reset inside the hit, so fall back to time since the last hit) */
    static boolean scytheFull(Player p) {
        float cd = p.getAttackCooldown();
        if (cd > 0.85) return true;
        if (cd < 0.1) {
            Double last = Vars.num(lastKey(p));
            if (last == null) return true;
            return System.currentTimeMillis() - last >= 720;
        }
        return false;
    }

    /** the charge dot under the crosshair, refreshed 5 times a second while the scythe is held */
    public static void title(Player p) {
        Sched.repeat(5, 5, i -> {
            if (!p.isOnline()) return false;
            if (scytheItem(U.tool(p))) {
                Txt.title(p, "", returnSoulColor(Vars.integer(chargeKey(p))) + "●", 0, 8, 0);
            }
            return true;
        });
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) { Vars.set(chargeKey(e.getPlayer()), 1); }

    /** players already online when the plugin starts */
    public static void init() {
        for (Player p : Bukkit.getOnlinePlayers()) if (!Vars.has(chargeKey(p))) Vars.set(chargeKey(p), 1);
    }

    @EventHandler
    public void onClick(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (beam(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onClickEntity(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (beam(e.getPlayer())) e.setCancelled(true);
    }

    /** right click: the soul beam (needs 5 charge). Returns true when the click should be cancelled. */
    static boolean beam(Player p) {
        if (!scytheItem(U.tool(p))) return false;
        if (!Vars.gt(chargeKey(p), 4)) return false;
        if (!scytheFull(p)) return false;
        ItemStack tool = U.tool(p);
        if (U.onCooldown(p, tool)) return true;
        Vars.sub(chargeKey(p), 5);
        p.swingMainHand();
        U.setCooldown(p, tool, 40);
        Fx.sound("entity.evoker.cast_spell", p);
        Fx.sound("entity.blaze.hurt", 0.5, 1.3, p);
        final Location loc = Vec.above(p.getLocation(), 1);
        final Vector v = Vec.between(loc, Vec.infront(loc, 15));
        final float yaw = p.getLocation().getYaw();
        final Vector sph = Vec.sph(1, yaw, -90), sph1 = Vec.sph(1, yaw, -90);
        final Vector cir = Vec.sph(0.7, yaw, -90), cir1 = Vec.sph(0.7, yaw, -90);
        final Location front = Vec.infront(loc, 1);
        // wind-up circle: 10 steps, a tick every 2 steps
        new Object() {
            int i = 1, t = 0;
            void step() {
                while (i <= 10) {
                    Vec.setPitch(sph, i * 20);
                    Vec.setYaw(sph, yaw - 90);
                    Vec.setYaw(sph1, yaw - 90);
                    Fx.draw(5, Particle.SMOKE, Vec.add(front, sph), U.vec(0.04, 0.04, 0.04), 0, true);
                    Vec.setPitch(sph1, i * -20);
                    Fx.draw(5, Particle.SMOKE, Vec.add(front, sph1), U.vec(0.04, 0.04, 0.04), 0, true);
                    i++;
                    t++;
                    if (t > 1) {
                        t = 0;
                        Sched.later(1, this::step);
                        return;
                    }
                }
                fire(p, loc, v, cir, cir1);
            }
        }.step();
        return false;
    }

    static void fire(Player p, Location loc, Vector v, Vector cir, Vector cir1) {
        Fx.sound("entity.axolotl.splash", 2, 1.4, p);
        Fx.sound("entity.warden.sonic_boom", 0.8, 1, p);
        Fx.sound("entity.vex.hurt", 2, 0.7, Vec.infront(loc, 1));
        Fx.sound("entity.firework_rocket.blast", p);
        Fx.sound("entity.ghast.shoot", 1, 1, p);
        Set<java.util.UUID> used = new HashSet<>();
        Color c1 = Fx.rgb(100, 100, 160);
        Color lg = Fx.color("light gray"), wh = Fx.color("white");
        new Object() {
            int j = 1, t = 0;
            void step() {
                while (j <= 30) {
                    Vec.setLength(v, j / 2.0);
                    Location draw = Vec.add(loc, v);
                    Fx.dust(30, c1, 1, draw, U.vec(0.11, 0.11, 0.11), 0, true);
                    Fx.draw(16, Particle.DUST_COLOR_TRANSITION, draw, U.vec(0.08, 0.08, 0.08), 0, Fx.dustT(lg, wh, 1.3), true);
                    Fx.draw(4, Particle.SOUL, draw, U.vec(0.11, 0.11, 0.11), 0, true);
                    Vec.setPitch(cir, j * 20);
                    Vec.setPitch(cir1, j * -20);
                    if (j < 22) {
                        Fx.draw(0, Particle.END_ROD, Vec.add(draw, cir), v, 0.05, true);
                        Fx.draw(0, Particle.END_ROD, Vec.add(draw, cir1), v, 0.05, true);
                    }
                    for (Entity en : U.near(draw, 1.5)) {
                        if (used.contains(en.getUniqueId())) continue;
                        if (!U.alive(en) || en instanceof Item || en instanceof Projectile || en instanceof Player) continue;
                        U.damage(en, 18, DamageType.WITHER);
                        Fx.sound("entity.warden.attack_impact", 0.5, 1.3, en);
                        used.add(en.getUniqueId());
                    }
                    if (draw.getBlock().getType().isSolid()) return;
                    j++;
                    t++;
                    if (t > 1) {
                        t = 0;
                        Sched.later(1, this::step);
                        return;
                    }
                }
            }
        }.step();
    }

    /** remembers when each player last hit with the scythe (written 2 ticks later, see scytheFull) */
    @EventHandler
    public void stamp(EntityDamageByEntityEvent e) {
        if (!(dev.authoritysmp.Core.attacker(e) instanceof Player p)) return;
        if (!scytheItem(U.tool(p))) return;
        Sched.later(2, () -> Vars.set(lastKey(p), (double) System.currentTimeMillis()));
    }

    /** charge-up, slash damage and the crit pull */
    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(dev.authoritysmp.Core.attacker(e) instanceof Player p)) return;
        if (!scytheItem(U.tool(p))) return;
        if (e.getCause() == EntityDamageEvent.DamageCause.PROJECTILE) return;
        if (!scytheFull(p)) return;
        if (!Vars.has(chargeKey(p))) Vars.set(chargeKey(p), 1);
        if (Vars.lt(chargeKey(p), 10)) {
            Vars.add(chargeKey(p), 1);
            Fx.sound("entity.vex.hurt", 2, 0.85, p);
        }
        if (p.isSprinting()) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        Entity victim = e.getEntity();
        if (!U.alive(victim)) return;
        if (victim instanceof Player vp && vp.isBlocking()) return;
        e.setDamage(e.getDamage() + 4);
        if (e.getDamage() / 2 <= 2) return;
        Location sweep = Vec.above(Vec.infront(p.getLocation(), 1), 1);
        Fx.draw(0, Particle.SWEEP_ATTACK, sweep, null, 0, false);
        Fx.sound("entity.player.attack.sweep", 0.8, 0.85, p);
        Fx.sound("entity.zombie.attack_iron_door", 0.2, 1.3, p);
        if (e.isCritical()) {
            U.push(victim, Vec.between(victim.getLocation(), p.getLocation()), 1.25);
            for (Entity en : U.near(victim.getLocation(), 1.25)) {
                if (en == victim || en == p) continue;
                U.push(en, Vec.between(en.getLocation(), p.getLocation()), 1);
            }
        }
    }
}
