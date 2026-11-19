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
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

/** wrath.sk */
public final class Wrath implements Listener {

    // ================================================================== tool classes

    public static boolean hoe(ItemStack i) { return U.tagged(i, Tag.ITEMS_HOES); }

    public static boolean sword(ItemStack i) { return U.tagged(i, Tag.ITEMS_SWORDS); }

    /** axes + the other heavy weapons */
    public static boolean axe(ItemStack i) {
        return U.tagged(i, Tag.ITEMS_AXES) || Items.is(i, Material.MACE) || Items.is(i, Material.TRIDENT);
    }

    static boolean isAuth(Entity e) { return D.isAuth(e, 1); }

    static String u(Entity e) { return D.u(e); }

    public static void menu(Player p, int page) { WrathMenu.menu(p, page); }

    static boolean rightClick(PlayerInteractEvent e) {
        return e.getHand() == EquipmentSlot.HAND && (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK);
    }

    static boolean leftClick(PlayerInteractEvent e) {
        return e.getHand() == EquipmentSlot.HAND && (e.getAction() == Action.LEFT_CLICK_AIR || e.getAction() == Action.LEFT_CLICK_BLOCK);
    }

    /** loop-entity is not {trusted::%p's uuid%::%loop-entity's uuid%} */
    static boolean trusted(Entity owner, Entity e) { return D.trusted(owner, e); }

    /** "loop-entity's gamemode is not spectator" (true for mobs) */
    static boolean notSpectator(Entity e) { return !(e instanceof Player p) || p.getGameMode() != GameMode.SPECTATOR; }

    static Entity target(Player p) { return p.getTargetEntity(100); }

    static Block targetBlock(Player p) { return p.getTargetBlockExact(100); }

    static boolean solid(Location l) { return l != null && l.getBlock().getType().isSolid(); }

    /** knock e direction with force f */
    static void knock(Entity e, Vector dir, double force) {
        if (e instanceof LivingEntity le && dir.lengthSquared() > 0) le.knockback(force, -dir.getX(), -dir.getZ());
    }

    // ================================================================== death message

    @EventHandler
    public void lifebloodDeath(PlayerDeathEvent e) {
        Player v = e.getEntity();
        if (v.getLastDamageCause() == null || v.getLastDamageCause().getCause() != EntityDamageEvent.DamageCause.STARVATION) return;
        if (!Vars.has("-ability..lifeblood::" + u(v))) return;
        Player k = v.getKiller();
        if (k != null) e.deathMessage(Txt.c(v.getName() + "'s lifeblood evaporated while fighting " + k.getName()));
        else e.deathMessage(Txt.c(v.getName() + "'s lifeblood evaporated"));
    }

    // ================================================================== actionbar

    public static void actionbar(Player p) {
        Sched.repeat(5, 5, i -> {
            if (!p.isOnline()) return false;
            actionbarStep(p);
            Sched.later(5, () -> { if (p.isOnline()) actionbarClear(p); });
            return true;
        });
    }

    static void actionbarStep(Player p) {
        String uu = u(p);
        if (Vars.has("-ability..lifeblood::" + uu))
            Fx.dust(10, Fx.rgb(255, 70, 60), 1, Vec.above(p.getLocation(), 1), U.vec(0.3, 0.4, 0.3), 0, true);
        if (D.skill(p, "wrath.skill.crimsoncells") && Vars.same(Vars.get("bloodtype::" + uu), "O") && U.health(p) < 5)
            U.potion(p, PotionEffectType.REGENERATION, 2, 80);

        ItemStack tool = U.tool(p);
        boolean shown = false;
        if (hoe(tool)) {
            shown = true;
            if (U.onCooldown(p, tool)) Txt.actionbar(p, "<##FF5050>Transmission &a" + Txt.n(U.cooldownSeconds(p, tool)) + "s");
            else Txt.actionbar(p, "<##FF5050>Transmission <##2BBBE0>🧪 25");
        } else if (axe(tool)) {
            if (D.skill(p, "wrath.skill.onslaught") && D.enabled(p, "wrath.skill.onslaught")) {
                Txt.actionbar(p, "<##732E28>Onslaught &a" + Shapes.returnElixir(cdInt(p, 13), 15) + " &7| &a" + Shapes.returnElixir(cdInt(p, 14), 35));
                shown = true;
            }
        } else if (Items.isAir(tool)) {
            if (D.skill(p, "wrath.skill.offensiveengagement") && D.enabled(p, "wrath.offensiveengagement")) {
                Txt.actionbar(p, "&eOffensive Engagement &a" + Shapes.returnElixir(cdInt(p, 11), 20) + " &7| &a" + Shapes.returnElixir(cdInt(p, 12), 20));
                shown = true;
            }
        } else if (Items.is(tool, Material.COMPASS)) {
            if (D.skill(p, "wrath.path.indignation") && D.enabled(p, "wrath.retribution")) {
                Txt.actionbar(p, "<##FF5050>Retribution &a" + Shapes.returnElixir(cdInt(p, 10), 65));
                shown = true;
            }
        } else if (sword(tool)) {
            if (D.skill(p, "wrath.skill.slashingrebound") && D.enabled(p, "wrath.skill.slashingrebound")) {
                Txt.actionbar(p, "<##FF5050>Slashing Rebound &a" + Shapes.returnElixir(cdInt(p, 15), 20));
                shown = true;
            }
        } else if (Items.is(tool, Material.GOLD_NUGGET)) {
            if (D.skill(p, "wrath.skill.ichor") && D.enabled(p, "wrath.skill.ichor")) {
                Txt.actionbar(p, "<##FFBA00>Ichor Conversion &a" + Shapes.returnElixir(cdInt(p, 16), 5));
                shown = true;
            }
        }

        if (!shown && Items.model(tool) != 11) techniqueBar(p, 1);

        // terminals
        if (Items.is(tool, Material.PRISMARINE_SHARD) && Items.model(tool) == 11) {
            String bt = Vars.str("bloodtype::" + uu);
            if (D.skill(p, "wrath.skill.bloodmanipulation") && bt != null) {
                String name = switch (bt.toUpperCase()) {
                    case "O" -> "ᴄʀɪᴍsᴏɴ ʀᴀʏ";
                    case "A" -> "ᴄʟᴏᴛ ʙᴜʀsᴛs";
                    case "B" -> "sᴀɴɢᴜɪɴᴇ sɪᴘʜᴏɴɪɴɢ";
                    case "AB" -> "sᴄᴀʀʟᴇᴛ ᴜɴᴅᴜʟᴀᴛɪᴏɴ";
                    case "RH" -> "ʙʟᴏᴏᴅғʟᴏᴡ ʀᴇᴠᴇʀsᴀʟ";
                    default -> null;
                };
                if (name != null) terminalBar(p, name);
            }
            if (D.skill(p, "wrath.skill.riversofresentment")) terminalBar(p, "ʀɪᴠᴇʀs ᴏғ ʀᴇsᴇɴᴛᴍᴇɴᴛ");
        }
    }

    static void terminalBar(Player p, String name) {
        Integer cd = Vars.integer(D.ultCdKey(p));
        String t = cd == null ? "" : Shapes.returnTime(cd);
        if (!t.isEmpty()) Txt.actionbar(p, "<##FF0000>&k&lI &c&l" + name + " <##FF0000>&k&lI &a" + t);
        else Txt.actionbar(p, "<##FF0000>&k&lI &c&l" + name + " <##FF0000>&k&lI");
    }

    /** the two technique slots with their cooldowns (shared by every authority; a = authority number) */
    public static void techniqueBar(Player p, int a) {
        Integer t1 = D.tech(p, 1), t2 = D.tech(p, 2);
        String display = "<none>";
        if (t1 != null) {
            display = display.replace("<none>", "");
            int cost1 = Core.getTechniqueCost(t1, p);
            display += Core.getTechnique(t1, p) + " &a" + Shapes.returnElixir(Vars.integer(D.cdKey(p, a, t1)), cost1) + " ";
        }
        if (t2 != null) {
            int cost2 = Core.getTechniqueCost(t2, p);
            display = display.replace("<none>", "");
            display += " " + Core.getTechnique(t2, p) + " &a" + Shapes.returnElixir(Vars.integer(D.cdKey(p, a, t2)), cost2);
        }
        if (!display.contains("<none>")) Txt.actionbar(p, display);
    }

    static void actionbarClear(Player p) {
        ItemStack tool = U.tool(p);
        if (hoe(tool)) return;
        if (sword(tool)) return;
        if (Items.is(tool, Material.COMPASS)) return;
        if (Items.model(tool) == 11) return;
        if (Items.model(U.offhand(p)) == 11) return;
        if (axe(tool)) return;
        if (Items.is(tool, Material.GOLD_NUGGET)) return;
        if (!Items.isAir(tool) && D.tech(p, 1) == null && D.tech(p, 2) == null) Txt.actionbar(p, "");
    }

    static Integer cdInt(Player p, int slot) { return Vars.integer(D.cdKey(p, 1, slot)); }

    static boolean cdLe(Player p, int slot, double v) { return Vars.le(D.cdKey(p, 1, slot), v); }

    static void setCd(Player p, int slot, double v) { Vars.set(D.cdKey(p, 1, slot), v); }

    // ================================================================== Ichor Conversion

    @EventHandler
    public void ichor(PlayerInteractEvent e) {
        if (!rightClick(e)) return;
        ichorUse(e.getPlayer());
    }

    @EventHandler
    public void ichorEntity(PlayerInteractEntityEvent e) {
        if (e.getHand() == EquipmentSlot.HAND) ichorUse(e.getPlayer());
    }

    static void ichorUse(Player p) {
        if (!D.skill(p, "wrath.skill.ichor")) return;
        if (!D.enabled(p, "wrath.skill.ichor")) return;
        ItemStack tool = U.tool(p);
        if (!Items.is(tool, Material.GOLD_NUGGET)) return;
        if (!D.elixirGe(p, 5)) return;
        D.takeElixir(p, 5);
        tool.setAmount(tool.getAmount() - 1);
        Fx.sound("block.pointed_dripstone.drip_water_into_cauldron", 3, 1.2, p);
        Location loc = Vec.above(p.getLocation(), 1);
        Location loc1 = Vec.infront(p.getLocation(), 5);
        Location loc2 = Vec.infront(p.getLocation(), 10);
        Entity te = target(p);
        if (te != null) loc2 = te.getLocation();
        else {
            for (int i = 0; i < 25; i++) {
                if (solid(loc2)) {
                    if (solid(Vec.above(loc2, 0.5))) loc2 = Vec.above(loc2, 0.5);
                    else break;
                } else loc2 = Vec.above(loc2, -0.3);
            }
        }
        for (int i = 0; i < 5; i++) {
            if (loc1.getY() < loc2.getY()) loc1 = Vec.above(loc1, 1);
            else break;
        }
        List<Location> curve = Shapes.bezier(loc, loc2, loc1, 45);
        Color yellow = Fx.color("yellow");
        if (ModNet.visuals()) ModNet.ichor(p, loc, loc2, loc1);
        new Object() {
            int idx = 0, n = 0;
            Entity t = null;
            void step() {
                while (idx < curve.size()) {
                    Location pt = curve.get(idx);
                    n++;
                    Fx.dust(1, yellow, 0.65, pt, null, 0, false);
                    if (n % 7 == 0) {
                        // wait 1 tick, then check for entities at this point
                        Sched.later(1, () -> { if (check(pt)) after(); else { idx++; step(); } });
                        return;
                    }
                    if (check(pt)) { after(); return; }
                    idx++;
                }
                after();
            }
            boolean check(Location pt) {
                for (Entity en : U.near(pt, 1)) {
                    if (en == p) continue;
                    if (!notSpectator(en)) continue;
                    if (trusted(p, en)) continue;
                    Vars.set(D.fxKey(en, "ichor"), 3);
                    if (en instanceof LivingEntity le) Core.setBase(le, Attribute.ARMOR, -5);
                    if (ModNet.visuals()) ModNet.ichorMark(en, 60);
                    t = en;
                    return true;
                }
                return false;
            }
            void after() {
                Entity tt = t;
                Sched.repeat(30, 2, i -> {
                    if (tt == null) return true;
                    if (Vars.gt(D.fxKey(tt, "ichor"), 0))
                        Fx.dust(10, yellow, 1, Vec.above(tt.getLocation(), 0.7), U.vec(0.25, 0.4, 0.25), 0, false);
                    if (i > 12 && Vars.gt(D.fxKey(tt, "ichor"), 2)) return false;
                    return true;
                }, () -> {
                    if (tt != null && Vars.le(D.fxKey(tt, "ichor"), 0) && tt instanceof LivingEntity le) Core.setBase(le, Attribute.ARMOR, 0);
                });
            }
        }.step();
    }

    @EventHandler
    public void quitClean(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        Vars.delete("-slashingrebound.target::" + u(p));
        Vars.delete("-onslaught.target::" + u(p));
        Vars.delete(D.fxKey(p, "ichor"));
        Vars.delete("-engagement.target::" + u(p));
        Vars.delete("-wrath..lacerate::" + u(p));
        Vars.delete("-ability..lifeblood::" + u(p));
        Vars.deleteList("-ability..crimsonscale::" + u(p));
        Vars.delete("-ability..spite::" + u(p));
    }

    @EventHandler
    public void deathClean(EntityDeathEvent e) {
        Entity v = e.getEntity();
        Vars.delete("-slashingrebound.target::" + u(v));
        Vars.delete("-onslaught.target::" + u(v));
        Vars.delete(D.fxKey(v, "ichor"));
        Vars.delete("-ability..lifeblood::" + u(v));
        Vars.delete("-engagement.target::" + u(v));
        Vars.delete("-wrath..lacerate::" + u(v));
        Vars.deleteList("-ability..crimsonscale::" + u(v));
        Vars.delete("-ability..spite::" + u(v));
    }

    public static void unload() {
        Vars.deleteList("-engagement.target");
        Vars.deleteList("-wrath..lacerate");
        Vars.deleteList("-ability..lifeblood");
        Vars.deleteList("-ability..crimsonscale");
        Vars.deleteList("-ability..spite");
    }

    // ================================================================== Slashing Rebound

    static Entity rebound(Player p) { return Vars.get("-slashingrebound.target::" + u(p)) instanceof Entity en ? en : null; }

    @EventHandler
    public void reboundThrow(PlayerInteractEvent e) {
        if (!rightClick(e)) return;
        Player p = e.getPlayer();
        if (Vars.has("-slashingrebound.target::" + u(p))) { e.setCancelled(true); }
        reboundThrow(p);
    }

    @EventHandler
    public void reboundThrowEntity(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        if (Vars.has("-slashingrebound.target::" + u(p))) e.setCancelled(true);
        reboundThrow(p);
    }

    static void reboundThrow(Player p) {
        ItemStack tool = U.tool(p);
        if (!sword(tool)) return;
        if (!D.skill(p, "wrath.skill.slashingrebound")) return;
        if (Vars.has("-slashingrebound.target::" + u(p))) return;
        if (!D.enabled(p, "wrath.skill.slashingrebound")) return;
        if (!cdLe(p, 15, 0)) return;
        if (!D.elixirGt(p, 19)) return;
        if (Vars.isTrue("doubleclick::" + u(p))) {
            Vars.delete("doubleclick::" + u(p));
            U.setCooldown(p, tool, 50);
            setCd(p, 15, 20);
            D.takeElixir(p, 20);
            ItemDisplay d = Disp.item(Vec.above(p.getLocation(), 1), new ItemStack(Material.NETHERITE_SWORD), 1, 1, 1,
                    null, p.getLocation().getYaw() - 90, null, 2);
            if (d == null) return;
            Vars.set("-slashingrebound.target::" + u(p), d);
            d.setItemStack(tool.clone());
            if (ModNet.visuals()) ModNet.spin(d, 30);
            double damage = 0;
            Material m = tool.getType();
            if (m == Material.WOODEN_SWORD || m == Material.GOLDEN_SWORD || m == Material.STONE_SWORD) damage = 2;
            if (m.getKey().getKey().contains("copper")) damage = 2;
            if (m == Material.IRON_SWORD) damage = 2.5;
            if (m == Material.DIAMOND_SWORD) damage = 3;
            if (m == Material.NETHERITE_SWORD) damage = 3.5;
            if (tool.containsEnchantment(Enchantment.SHARPNESS)) damage += 0.5;
            final double dmg = damage;
            double[] yaw = {0};
            Color red = Fx.rgb(255, 0, 0);
            Sched.repeat(20, 1, i -> {
                Entity tg = rebound(p);
                if (tg == null || !U.alive(p)) return false;
                Core.setBase(p, Attribute.ATTACK_SPEED, 0);
                if (i == 1) Fx.sound("entity.evoker_fangs.attack", 1, 0.7, p);
                Vector v = Vec.between(p.getLocation(), Vec.infront(p.getLocation(), i / 4.0));
                Location at = Vec.add(Vec.above(p.getLocation(), 1.4), v);
                Disp.move(tg, at);
                yaw[0] += 35;
                tg.setRotation((float) (p.getLocation().getYaw() - 90 + yaw[0]), -90);
                Fx.dust(5, red, 1, at, U.vec(0.2, 0.2, 0.2), 0, false);
                for (Entity en : U.near(tg.getLocation(), 2)) {
                    if (en == p || !notSpectator(en)) continue;
                    U.push(en, v, 0.05);
                    if (trusted(p, en)) continue;
                    U.damage(en, 4, p);
                    U.damage(en, dmg, DamageType.GENERIC);
                    // bleed(loop-entity, 3, {_p}, 0.3) never ran in the script ({_p} is not set in this event)
                }
                Sched.later(1, () -> { if (i == 17) { Entity t2 = rebound(p); if (t2 != null) Fx.sound("entity.player.attack.sweep", 1, 0.7, t2); } });
                return true;
            }, () -> Sched.repeat(10, 1, i -> {
                Entity tg = rebound(p);
                if (tg == null || !U.alive(p)) return false;
                Core.setBase(p, Attribute.ATTACK_SPEED, 0);
                Vector v = Vec.between(p.getLocation(), Vec.infront(p.getLocation(), (10 - i) / 2.5));
                Location at = Vec.add(Vec.above(p.getLocation(), 1.4), v);
                Disp.move(tg, at);
                yaw[0] += 35;
                tg.setRotation((float) (p.getLocation().getYaw() - 90 + yaw[0]), -90);
                Fx.dust(5, red, 1, at, U.vec(0.2, 0.2, 0.2), 0, false);
                for (Entity en : U.near(tg.getLocation(), 2)) {
                    if (en == p) continue;
                    U.push(en, v, 0.05);
                    if (trusted(p, en)) continue;
                    U.damage(en, 4, p);
                    U.damage(en, dmg, DamageType.GENERIC);
                }
                return true;
            }, () -> {
                Entity tg = rebound(p);
                Disp.kill(tg);
                Vars.delete("-slashingrebound.target::" + u(p));
                Core.setBase(p, Attribute.ATTACK_SPEED, 4);
            }));
        } else {
            Vars.set("doubleclick::" + u(p), true);
            Sched.later(4, () -> Vars.delete("doubleclick::" + u(p)));
        }
    }

    @EventHandler
    public void reboundBlink(PlayerInteractEvent e) {
        if (!leftClick(e)) return;
        Player p = e.getPlayer();
        boolean had = Vars.has("-slashingrebound.target::" + u(p));
        if (sword(U.tool(p)) && D.skill(p, "wrath.skill.slashingrebound") && D.enabled(p, "wrath.skill.slashingrebound") && had) {
            Entity tg = rebound(p);
            if (Vars.gt(D.cdKey(p, 1, 15), 17) && Vars.lt(D.cdKey(p, 1, 15), 20) && D.elixirGt(p, 4) && tg != null) {
                D.takeElixir(p, 5);
                Fx.sound("entity.ender_eye.death", 1, 1, p);
                Vector v = Vec.between(p.getLocation(), tg.getLocation());
                double d = U.dist(p.getLocation(), tg.getLocation());
                Color red = Fx.color("red");
                for (int i = 1; i <= (int) (d * 4); i++) {
                    Vec.setLength(v, i / 4.0);
                    Fx.dust(1, red, 1.5, Vec.add(p.getLocation(), v), null, 0, false);
                }
                Location to = tg.getLocation().clone();
                if (ModNet.visuals()) ModNet.blink(Vec.above(p.getLocation(), 1), Vec.above(to, 1));
                to.setYaw(p.getLocation().getYaw());
                to.setPitch(p.getLocation().getPitch());
                p.teleport(to);
                Disp.kill(tg);
                Vars.delete("-slashingrebound.target::" + u(p));
                Sched.later(1, () -> {
                    Fx.draw(15, Particle.PORTAL, p.getLocation(), null, 0, false);
                    Fx.sound("entity.player.attack.knockback", 1, 0.5, p);
                    Fx.sound("entity.illusioner.mirror_move", 1, 1.1, p);
                });
            }
        }
        if (Vars.has("-slashingrebound.target::" + u(p)) || had) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void reboundNoHit(EntityDamageByEntityEvent e) {
        Entity a = Core.attacker(e);
        if (a != null && Vars.has("-slashingrebound.target::" + u(a))) e.setCancelled(true);
    }

    @EventHandler
    public void reboundNoSwap(PlayerItemHeldEvent e) {
        if (Vars.has("-slashingrebound.target::" + u(e.getPlayer()))) e.setCancelled(true);
    }

    // ================================================================== Onslaught

    @EventHandler
    public void onslaughtMark(EntityDamageEvent e) {
        Entity a = Core.attacker(e);
        if (!(a instanceof Player p)) return;
        if (!D.skill(p, "wrath.skill.onslaught")) return;
        if (!D.enabled(p, "wrath.skill.onslaught")) return;
        if (p.isSneaking()) return;
        if (!axe(U.tool(p))) return;
        if (!D.elixirGe(p, 15)) return;
        Vars.set("-onslaught.target::" + u(p), e.getEntity());
        Sched.later(10, () -> Vars.delete("-onslaught.target::" + u(p)));
    }

    @EventHandler
    public void onslaughtUse(PlayerInteractEvent e) {
        if (!rightClick(e)) return;
        onslaught(e.getPlayer());
        foray(e.getPlayer());
    }

    @EventHandler
    public void onslaughtUseEntity(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        onslaught(e.getPlayer());
        foray(e.getPlayer());
    }

    static void onslaught(Player p) {
        if (!D.skill(p, "wrath.skill.onslaught")) return;
        if (!D.enabled(p, "wrath.skill.onslaught")) return;
        if (!axe(U.tool(p))) return;
        Entity t = target(p);
        if (t == null || !Vars.same(Vars.get("-onslaught.target::" + u(p)), t)) return;
        if (!cdLe(p, 13, 0)) return;
        if (!D.elixirGe(p, 15)) return;
        setCd(p, 13, 35);
        Vars.delete("-onslaught.target::" + u(p));
        D.takeElixir(p, 15);
        Fx.sound("entity.wind_charge.wind_burst", 1.5, 1, t);
        Fx.sound("entity.blaze.hurt", 2, 1.5, p);
        if (ModNet.visuals()) ModNet.onslaught(t);
        Core.setBase(p, Attribute.ATTACK_SPEED, 5);
        Sched.later(150, () -> Core.setBase(p, Attribute.ATTACK_SPEED, 4));
    }

    static void foray(Player p) {
        if (!D.skill(p, "wrath.skill.onslaught")) return;
        if (!D.enabled(p, "wrath.skill.onslaught")) return;
        if (!axe(U.tool(p))) return;
        if (!p.isSneaking()) return;
        if (!D.elixirGe(p, 35)) return;
        if (!(cdLe(p, 14, 0) || Vars.gt(D.cdKey(p, 1, 14), 6))) return;
        setCd(p, 14, 8);
        D.takeElixir(p, 35);
        p.setGravity(false);
        U.push(p, p.getLocation().getDirection(), 1);
        Fx.sound("entity.shulker_bullet.hurt", p);
        Fx.sound("entity.breeze.shoot", p);
        float yaw = p.getLocation().getYaw(), pitch = p.getLocation().getPitch();
        Vector v = Vec.between(p.getLocation(), Vec.infront(p.getLocation(), 1));
        Color red = Fx.color("red");
        Sched.repeat(10, 1, i -> {
            if (!U.alive(p)) return false;
            if (i == 4) drawRedAttack1(Vec.above(p.getLocation(), 1), Display.Billboard.HORIZONTAL, 7, yaw, pitch / 1.5, 9);
            if (i == 9) p.setGravity(true);
            Fx.dust(3, red, 1, Vec.above(p.getLocation(), 1), U.vec(0.3, 0.4, 0.3), 0, false);
            if (i == 4 || i == 8) forayHit(p, v, 0.75);
            return true;
        }, () -> {
            drawRedAttack1(Vec.above(p.getLocation(), 1), Display.Billboard.HORIZONTAL, 6, yaw, pitch / 1.5, 5);
            forayHit(p, v, 0.9);
        });
    }

    static void forayHit(Player p, Vector v, double vel) {
        for (Entity en : U.near(p.getLocation(), 3)) {
            if (en == p || !notSpectator(en)) continue;
            U.push(en, U.up(), 0.1);
            U.push(en, v, vel);
            if (trusted(p, en)) continue;
            U.damage(en, 5, p);
        }
    }

    // ================================================================== Offensive Engagement

    @EventHandler
    public void barrage(PlayerInteractEvent e) {
        if (!leftClick(e)) return;
        Player p = e.getPlayer();
        if (!Vars.lt(D.cdKey(p, 1, 1), 6)) return;
        if (!Vars.lt(D.cdKey(p, 1, 12), 5)) return;
        if (!Items.isAir(U.tool(p))) return;
        Block tb = targetBlock(p);
        if (tb != null) {
            if (p.getLocation().distance(tb.getLocation()) > 4) barrageAir(p, 0.15);
        } else barrageAir(p, 0.14);
    }

    static Location jitter(Location loc) {
        return loc.clone().add(-U.rnd(-0.5, 0.5), U.rnd(-0.8, 0.8), -U.rnd(-0.5, 0.5));
    }

    static Location randomAround(Location loc) {
        Location ee = jitter(loc);
        int guard = 0;
        while (ee.distance(loc) <= 0.4 && guard++ < 1000) ee = jitter(loc);
        return ee;
    }

    static void barrageAir(Player p, double abs) {
        if (!isAuth(p)) return;
        if (!D.skill(p, "wrath.skill.offensiveengagement")) return;
        if (!D.enabled(p, "wrath.offensiveengagement")) return;
        if (!cdLe(p, 11, 0)) return;
        if (!D.elixirGt(p, 19)) return;
        if (!Vars.has("-ability..lifeblood::" + u(p))) D.takeElixir(p, 20);
        setCd(p, 11, 3);
        Location eye = p.getEyeLocation();
        Vector v = Vec.between(eye, Vec.infront(eye, 2));
        Vec.setPitch(v, Vec.pitch(v) / 2);
        Sched.repeat(9, 1, i -> {
            Location loc = Vec.add(Vec.above(p.getLocation(), 1.2), v);
            Location ee = randomAround(loc);
            drawRedAttack(ee);
            if (!U.alive(p)) return false;
            for (Entity en : U.near(ee, 1.75)) {
                if (en == p || trusted(p, en)) continue;
                if (!notSpectator(en)) continue;
                U.absoluteDamage(en, p, abs);
                U.damage(en, U.hasPotion(p, PotionEffectType.STRENGTH) ? 1 : 0.75, p);
                U.setInvulnerable(en, 0);
            }
            p.swingMainHand();
            return true;
        });
    }

    @EventHandler
    public void barrageHit(EntityDamageEvent e) {
        Entity a = Core.attacker(e);
        if (!(a instanceof Player p)) return;
        if (!Vars.lt(D.cdKey(p, 1, 1), 6)) return;
        if (!Vars.lt(D.cdKey(p, 1, 12), 5)) return;
        if (!Items.isAir(U.tool(p))) return;
        if (!isAuth(p)) return;
        if (!D.skill(p, "wrath.skill.offensiveengagement")) return;
        if (!D.enabled(p, "wrath.offensiveengagement")) return;
        if (!cdLe(p, 11, 0)) return;
        if (!D.elixirGt(p, 19)) return;
        if (!Vars.has("-ability..lifeblood::" + u(p))) D.takeElixir(p, 20);
        setCd(p, 11, 3);
        int times = e.getCause() == EntityDamageEvent.DamageCause.PROJECTILE ? 5 : 11;
        Entity victim = e.getEntity();
        Sched.repeat(times, 1, i -> {
            Location loc = Vec.above(victim.getLocation(), 1.2);
            Location ee = randomAround(loc);
            drawRedAttack(ee);
            if (!U.alive(victim) || !U.alive(p)) return false;
            if (U.dist(victim.getLocation(), ee) <= 5) {
                U.absoluteDamage(victim, p, 0.07);
                if (i < 5) {
                    U.damage(victim, U.hasPotion(p, PotionEffectType.STRENGTH) ? 0.6 : 0.4, p);
                    knock(victim, Vec.between(victim.getLocation(), p.getLocation()), 0.1);
                }
                if (U.chance(30)) knock(victim, Vec.between(victim.getLocation(), p.getLocation()), 0.1);
                U.setInvulnerable(victim, 0);
            }
            p.swingMainHand();
            return true;
        });
    }

    @EventHandler
    public void uppercut(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        Entity clicked = e.getRightClicked();
        boolean wasTarget = Vars.same(Vars.get("-engagement.target::" + u(p)), clicked);
        uppercutStart(p, clicked);
        if (wasTarget) uppercutSlam(p, clicked);
    }

    static void uppercutStart(Player p, Entity t) {
        if (U.dist(p.getLocation(), t.getLocation()) >= 4.5) return;
        if (!Items.isAir(U.tool(p))) return;
        if (solid(Vec.above(p.getLocation(), 1.5))) return;
        if (t instanceof Villager) return;
        if (!isAuth(p)) return;
        if (!D.skill(p, "wrath.skill.offensiveengagement")) return;
        if (!D.enabled(p, "wrath.offensiveengagement")) return;
        if (!cdLe(p, 12, 0)) return;
        if (!D.elixirGt(p, 19)) return;
        if (!Vars.has("-ability..lifeblood::" + u(p))) D.takeElixir(p, 20);
        setCd(p, 12, 7);
        Fx.sound("entity.player.attack.knockback", 0.6, 0.7, p);
        Sched.later(1, () -> {
            Entity now = target(p);
            if (now != null) Vars.set("-engagement.target::" + u(p), now);
            else Vars.delete("-engagement.target::" + u(p));
            p.swingMainHand();
            knock(t, Vec.between(p.getLocation(), t.getLocation()), 1);
            U.push(t, U.up(), 0.7);
            float yaw = p.getLocation().getYaw();
            drawRedAttack(t.getLocation(), Display.Billboard.FIXED, 2.5, yaw, 90, 0.025);
            drawRedAttack(t.getLocation(), Display.Billboard.FIXED, 1.5, yaw, 90, 0.025);
            Fx.draw(2, Particle.POOF, p.getLocation(), null, 0.05, false);
            U.push(p, U.up(), 0.9);
            Sched.later(10, () -> {
                if (U.alive(t)) {
                    p.swingMainHand();
                    knock(t, Vec.between(p.getLocation(), t.getLocation()), 1.5);
                    Fx.sound("entity.player.attack.knockback", 2, 0.5, p);
                    Fx.sound("entity.wind_charge.wind_burst", 1, 0, p);
                    Vector v = Vec.setLength(Vec.between(p.getLocation(), t.getLocation()), 2.5);
                    Location at = Vec.add(Vec.above(p.getLocation(), 1), v);
                    drawRedAttack(at, Display.Billboard.FIXED, 4.5, yaw, 0, 0.025);
                    drawRedAttack(at, Display.Billboard.FIXED, 3, yaw, 0, 0.025);
                    U.absoluteDamage(t, p, 0.5);
                    U.damage(t, 2, p);
                }
                Sched.later(10, () -> Vars.delete("-engagement.target::" + u(p)));
            });
        });
    }

    static void uppercutSlam(Player p, Entity t) {
        if (U.dist(p.getLocation(), t.getLocation()) >= 8) return;
        if (!Items.isAir(U.tool(p))) return;
        if (t instanceof Villager) return;
        Vars.delete("-engagement.target::" + u(p));
        if (!isAuth(p)) return;
        if (!D.skill(p, "wrath.skill.offensiveengagement")) return;
        if (!D.enabled(p, "wrath.offensiveengagement")) return;
        if (!Vars.ge(D.cdKey(p, 1, 12), 5)) return;
        if (!D.elixirGt(p, 4)) return;
        if (!Vars.has("-ability..lifeblood::" + u(p))) D.takeElixir(p, 5);
        knock(t, Vec.between(p.getLocation(), t.getLocation()), 0.8);
        U.push(t, U.up(), 0.1);
        Fx.draw(3, Particle.POOF, t.getLocation(), null, 0.2, false);
        Sched.later(19, () -> {
            if (solid(Vec.above(t.getLocation(), -0.1))) return;
            Fx.draw(4, Particle.POOF, p.getLocation(), null, 0.1, false);
            Fx.sound("entity.breeze.shoot", 0.5, 1.4, p);
            noMove(p, 7);
            Sched.later(1, () -> {
                if (!U.alive(p)) return;
                p.teleport(Vec.behind(t.getLocation(), 3.5));
                Fx.sound("entity.zombie.attack_iron_door", 0.7, 0.8, t);
                Fx.sound("entity.player.attack.knockback", 2, 0.5, p);
                float yaw = p.getLocation().getYaw();
                Vector v = Vec.setLength(Vec.between(p.getLocation(), t.getLocation()), 2);
                Location at = Vec.add(Vec.above(p.getLocation(), 1), v);
                drawRedAttack(at, Display.Billboard.FIXED, 4.5, yaw, 70, 0.025);
                p.swingMainHand();
                Sched.later(1, () -> {
                    drawRedAttack(at, Display.Billboard.FIXED, 3, yaw, 70, 0.025);
                    U.absoluteDamage(t, p, 1);
                    U.damage(t, 5, p);
                    Sched.later(1, () -> U.push(t, U.down(), 2));
                });
            });
        });
    }

    public static void noMove(Player p, int ticks) {
        Sched.repeat(ticks, 1, i -> {
            p.setVelocity(new Vector(0, 0, 0));
            return true;
        });
    }

    // ================================================================== Lethal Spite

    public static void spite(Player p) {
        if (!isAuth(p)) return;
        if (!D.skill(p, "wrath.skill.lethalspite")) return;
        if (!cdLe(p, 6, 0)) return;
        if (!D.elixirGt(p, 24)) return;
        String k = "-ability..spite::" + u(p);
        Vars.set(k, true);
        D.takeElixir(p, 25);
        setCd(p, 6, 75);
        Fx.sound("entity.evoker.cast_spell", p);
        Fx.sound("entity.evoker.prepare_attack", 1, 1.1, p);
        if (ModNet.visuals()) ModNet.spite(p, 160);
        Vector v = Vec.sph(1, 0, 0), v1 = Vec.sph(1, 20, 0), v2 = Vec.sph(1, 40, 0);
        Sched.repeat(80, 2, i -> {
            if (!Vars.isTrue(k) || !U.alive(p)) return false;
            Location at = Vec.above(p.getLocation(), 1.2);
            Vec.addYaw(v, 20);
            Fx.dust(1, Fx.rgb(245, 0, 0), 1, Vec.add(at, v), null, 0, false);
            Vec.addYaw(v1, 20);
            Fx.dust(1, Fx.rgb(205, 0, 0), 1, Vec.add(at, v), null, 0, false);
            Vec.addYaw(v2, 20);
            Fx.dust(1, Fx.rgb(165, 0, 0), 1, Vec.add(at, v), null, 0, false);
            return true;
        }, () -> Vars.delete(k));
    }

    @EventHandler
    public void spiteTrigger(EntityDamageEvent e) {
        Entity victim = e.getEntity();
        if (!Vars.gt(D.cdKey(victim, 1, 6), 60)) return;
        if (!Vars.isTrue("-ability..spite::" + u(victim))) return;
        Vars.delete("-ability..spite::" + u(victim));
        Entity a = Core.attacker(e);
        if (a == null) return;
        Fx.sound("entity.illusioner.prepare_blindness", a);
        Fx.draw(5, Particle.LARGE_SMOKE, a.getLocation(), null, 0.12, false);
        Fx.draw(5, Particle.LARGE_SMOKE, a.getLocation(), null, 0.05, false);
        Fx.draw(30, Particle.SMOKE, a.getLocation(), null, 0.1, false);
        Vars.set("-ability..spite::" + u(a), victim);
        if (ModNet.visuals()) ModNet.spiteMark(a, 200);
        Sched.repeat(100, 2, i -> {
            Location at = Vec.above(a.getLocation(), 1);
            Fx.dust(4, Fx.rgb(165, 0, 0), 1, at, U.vec(0.3, 0.4, 0.3), 0, false);
            Fx.dust(4, Fx.rgb(205, 0, 0), 1, at, U.vec(0.3, 0.4, 0.3), 0, false);
            Fx.draw(4, Particle.SMOKE, at, U.vec(0.3, 0.4, 0.3), 0, false);
            return true;
        }, () -> Vars.delete("-ability..spite::" + u(a)));
    }

    @EventHandler
    public void spiteEffect(EntityDamageEvent e) {
        Entity a = Core.attacker(e);
        if (a == null) return;
        Object s = Vars.get("-ability..spite::" + u(a));
        if (s instanceof Entity se && se.getUniqueId().equals(e.getEntity().getUniqueId()))
            e.setDamage(Math.max(0, e.getDamage() - 7));
        if (s != null) U.potion(a, PotionEffectType.WITHER, 1, 60);
    }

    // ================================================================== Lifeblood

    @EventHandler
    public void lifebloodNoHeal(EntityRegainHealthEvent e) {
        if (e.getRegainReason() != EntityRegainHealthEvent.RegainReason.SATIATED) return;
        if (!(e.getEntity() instanceof Player p)) return;
        if (!Vars.has("-ability..lifeblood::" + u(p))) return;
        e.setCancelled(true);
        Fx.draw(1, Particle.SMOKE, p.getLocation(), null, 0.15, false);
    }

    public static void lifeblood(Player p) {
        if (!isAuth(p)) return;
        if (!D.skill(p, "wrath.skill.lifeblood")) return;
        if (!cdLe(p, 4, 0)) return;
        String k = "-ability..lifeblood::" + u(p);
        if (!Vars.has(k)) {
            if (D.elixirGt(p, 14)) {
                Vars.set(k, true);
                Fx.sound("entity.evoker.cast_spell", p);
                Fx.sound("block.respawn_anchor.set_spawn", 1, 1.2, p);
                if (ModNet.visuals()) {
                    // keeps the mod's aura alive while Lifeblood lasts, and ends it when it's gone
                    Sched.repeat(Integer.MAX_VALUE, 20, i -> {
                        if (!p.isOnline()) return false;
                        if (!Vars.has(k) || !U.alive(p)) { ModNet.lifeblood(p, false); return false; }
                        ModNet.lifeblood(p, true);
                        return true;
                    });
                }
            }
        } else {
            Fx.draw(3, Particle.LARGE_SMOKE, p.getLocation(), null, 0.1, false);
            Vars.delete(k);
            if (ModNet.visuals()) ModNet.lifeblood(p, false);
            Fx.sound("block.respawn_anchor.charge", 1, 0.6, p);
            setCd(p, 4, 45);
            Sched.later(1, () -> { if (D.elixirGt(p, 14)) D.takeElixir(p, 15); });
        }
    }

    // ================================================================== Vendetta

    public static void vendetta(Player p) {
        if (!isAuth(p)) return;
        if (!D.skill(p, "wrath.skill.vendetta")) return;
        if (!D.elixirGt(p, 34)) return;
        if (!cdLe(p, 3, 0)) return;
        setCd(p, 3, 35);
        if (!Vars.has("-ability..lifeblood::" + u(p))) D.takeElixir(p, 35);
        Vector v = Vec.sph(1, 0, 0);
        Fx.sound("block.beacon.power_select", 1, 1.25, p);
        Color red = Fx.rgb(255, 0, 0), dark = Fx.rgb(50, 50, 50);
        boolean mod = ModNet.visuals();
        if (mod) ModNet.vendetta(p, 31);
        Sched.repeat(22, 1, i -> {
            double off = (23 - i) / 60.0;
            for (int k = 0; k < 20; k++) {
                if (mod && k % 2 == 1) { Vec.addYaw(v, 18); continue; }
                Vec.addYaw(v, 18);
                Fx.dust(5, red, 0.9, Vec.add(p.getLocation(), v), U.vec(off, off, off), 0, true);
                Fx.dust(1, dark, 0.9, Vec.add(p.getLocation(), v), U.vec(0.05, 0.05, 0.05), 0, true);
            }
            return true;
        }, () -> Sched.repeat(5, 1, i -> {
            for (int k = 0; k < 20; k++) {
                if (mod && k % 2 == 1) { Vec.addYaw(v, 18); continue; }
                Vec.addYaw(v, 18);
                Fx.dust(5, red, 0.9, Vec.add(p.getLocation(), v), U.vec(0.03, 0.03, 0.03), 0, true);
                Fx.dust(1, dark, 0.9, Vec.add(p.getLocation(), v), U.vec(0.01, 0.01, 0.01), 0, true);
            }
            return true;
        }, () -> Sched.later(4, () -> {
            ItemStack disable = U.tool(p).clone();
            Fx.sound("entity.illusioner.prepare_mirror", p);
            Fx.sound("entity.experience_orb.pickup", p);
            Location loc = p.getLocation();
            Shapes.coloredRingSlow(loc, red, 1, 8, 20, 1);
            if (mod) ModNet.vendettaField(loc, 3, 16, 56);
            java.util.Set<java.util.UUID> marked = new java.util.HashSet<>();
            Sched.later(12, () -> {
                Fx.sound("entity.evoker.prepare_attack", loc);
                Sched.repeat(20, 2, i -> {
                    for (Player o : U.nearPlayers(loc, 3)) {
                        if (o == p || trusted(p, o)) continue;
                        if (!U.alive(o)) continue;
                        if (!Items.isAir(disable)) o.setCooldown(disable, 300);
                        if (mod && marked.add(o.getUniqueId())) ModNet.sealed(o, 60);
                    }
                    return true;
                }, () -> Fx.sound("entity.evoker.cast_spell", 1, 0.7, loc));
            });
        })));
    }

    // ================================================================== Mirror of Misery

    public static void misery(Player p) {
        if (!isAuth(p)) return;
        if (!D.skill(p, "wrath.skill.miserymirror")) return;
        if (!D.elixirGt(p, 44)) return;
        if (!cdLe(p, 2, 0)) return;
        setCd(p, 2, 75);
        D.takeElixir(p, 45);
        Fx.sound("block.respawn_anchor.charge", 1, 1, p);
        Sched.repeat(2, 2, i -> {
            Fx.sound("block.end_portal_frame.fill", 1, 0.8, p);
            Fx.sound("entity.armadillo.hurt_reduced", 1, 1.2, p);
            return true;
        }, () -> Sched.now(() -> {
            // the two textured orbs (red dye model 16) start 1 block above you and circle you with the dust
            // with mod visuals the mod draws both orbs itself on the exact same orbit (the display entities trail
            // behind by their teleport smoothing, so they and the dust are left out)
            boolean mod = ModNet.visuals();
            Location start = Vec.above(p.getLocation(), 1);
            ItemDisplay d = mod ? null : Disp.item(start, Disp.dye(16), 0.3, 0.3, 0.01, Display.Billboard.CENTER, null, null, 2);
            ItemDisplay d1 = mod ? null : Disp.item(start, Disp.dye(16), 0.3, 0.3, 0.01, Display.Billboard.CENTER, null, null, 2);
            if (mod) ModNet.mirror(p, d, d1, 200);
            double[] yaw = {0, 180};
            Color red = Fx.rgb(255, 0, 0);
            Sched.repeat(200, 1, i -> {
                if (!U.alive(p)) return false;
                double num = 1.5 - (i / 200.0);
                Vector v = Vec.sph(num, yaw[0], 0), v1 = Vec.sph(num, yaw[1], 0);
                yaw[0] += 10;
                yaw[1] += 10;
                Location at = Vec.above(p.getLocation(), 1);
                if (!mod) {
                    Fx.dust(1, red, 1.25, Vec.add(at, v), null, 0, true);
                    Fx.dust(1, red, 1.25, Vec.add(at, v1), null, 0, true);
                }
                Disp.move(d, Vec.add(at, v));
                Disp.move(d1, Vec.add(at, v1));
                return true;
            }, () -> {
                Fx.sound("block.respawn_anchor.deplete", 1, 1.2, p);
                Disp.kill(d);
                Disp.kill(d1);
            });
        }));
    }

    /** while active (cooldown >= 65) 75% of the damage actually lost (health + absorption) is reflected as true damage */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void miseryReflect(EntityDamageEvent e) {
        Entity victim = e.getEntity();
        if (!isAuth(victim)) return;
        if (!D.skill(victim, "wrath.skill.miserymirror")) return;
        if (!Vars.ge(D.cdKey(victim, 1, 2), 65)) return;
        Entity a = Core.attacker(e);
        if (!(a instanceof LivingEntity) || a == victim) return;
        double pct = 0.75;
        double before = lost(victim);
        Sched.later(1, () -> {
            double after = U.alive(victim) ? lost(victim) : 0;
            double d = before - after;
            if (d <= 0 || !U.alive(a)) return;
            if (Vars.ge(D.cdKey(a, 1, 2), 65) || Vars.gt(D.fxKey(a, "cactus"), 0)) {
                Fx.draw(3, Particle.SMOKE, Vec.above(victim.getLocation(), 0.5), U.vec(0.3, 0.3, 0.3), 0.01, true);
            } else {
                Fx.sound("enchant.thorns.hit", 1, 0, victim);
                U.absoluteDamage(a, victim, d * pct);
                if (ModNet.visuals()) ModNet.reflect(victim, a);
                Fx.dust(7, Fx.rgb(255, 0, 0), 1.25, Vec.above(victim.getLocation(), 1), U.vec(0.3, 0.45, 0.3), 0, true);
                Fx.draw(3, Particle.SMOKE, Vec.above(victim.getLocation(), 0.5), U.vec(0.3, 0.3, 0.3), 0.01, true);
                U.setInvulnerable(a, 0);
            }
        });
    }

    /** health + absorption, in hearts */
    static double lost(Entity e) {
        if (!(e instanceof LivingEntity le)) return 0;
        return U.health(le) + le.getAbsorptionAmount() / 2.0;
    }

    // ================================================================== Lacerate

    public static void lacerate(Player p) {
        if (!isAuth(p)) return;
        if (!D.skill(p, "wrath.skill.lacerate")) return;
        if (!D.elixirGt(p, 24)) return;
        String k = "-wrath..lacerate::" + u(p);
        long delay = 0;
        if (Vars.gt(D.cdKey(p, 1, 1), 0)) {
            Vars.delete(k);
        } else {
            Vars.add(k, 1);
            if (Vars.eq(k, 2) && D.elixirGt(p, 34)) {
                Txt.title(p, "", "&eᴇɴʜᴀɴᴄᴇᴅ", 0, 10, 2);
                Fx.soundTo("entity.experience_orb.pickup", 1, 1.15, p);
                delay = 2;
            }
        }
        Sched.later(delay + 4, () -> lacerateFire(p));
    }

    static void lacerateFire(Player p) {
        String k = "-wrath..lacerate::" + u(p);
        if (!cdLe(p, 1, 0)) return;
        if (!Vars.gt(k, 0)) return;
        boolean extra = Vars.gt(k, 1) && D.elixirGt(p, 34);
        Fx.sound("entity.evoker_fangs.attack", 1, 1.2, p);
        Fx.sound("entity.breeze.death", 1, 1.2, p);
        setCd(p, 1, 10);
        if (!Vars.has("-ability..lifeblood::" + u(p))) {
            D.takeElixir(p, 25);
            if (extra) D.takeElixir(p, 10);
        }
        Vars.delete(k);
        Vector v = Vec.between(p.getLocation(), Vec.infront(p.getLocation(), 5));
        U.push(p, v, 1.3);
        U.push(p, U.up(), 0.2);
        Location to = Vec.add(Vec.above(p.getLocation(), 0.2), v);
        for (int i = 0; i < 5; i++) if (solid(to)) to = Vec.above(to, 1);
        final Location dest = to;
        boolean mod = ModNet.visuals();
        Runnable dash = () -> Sched.repeat(15, 1, i -> {
            if (!U.alive(p)) return false;
            if (mod && i == 0) ModNet.lacerate(p, 15, extra);
            Fx.dust(1, Fx.color("red"), 2, Vec.above(p.getLocation(), 1), null, 0, true);
            Fx.dust(mod ? 3 : 7, Fx.rgb(255, 0, 0), 1, Vec.above(p.getLocation(), 1), U.vec(0.3, 0.45, 0.3), 0, true);
            Sched.later(1, () -> {
                if (i % 3 != 0 || !p.isOnline()) return;
                Fx.sound("entity.player.attack.sweep", 0.2, U.rnd(0.5, 1.2), p);
                Fx.draw(1, Particle.SWEEP_ATTACK, p.getLocation(), null, 0, false);
                for (Entity en : U.near(p.getLocation(), 2)) {
                    if (en == p || trusted(p, en)) continue;
                    if (!notSpectator(en) || !U.alive(en)) continue;
                    if (en instanceof Item || en instanceof Display || en instanceof ExperienceOrb) continue;
                    U.damage(en, 3, p);
                    U.absoluteDamage(en, p, 0.3);
                    if (mod) ModNet.cut(en, p, extra);
                    if (extra) bleed(en, 7, p, 0.75); else bleed(en, 4, p, 0.45);
                    if (en instanceof Player ep) ep.setSaturation(Math.max(0, ep.getSaturation() - 10));
                }
            });
            return true;
        });
        if (extra) {
            if (mod) ModNet.blink(Vec.above(p.getLocation(), 1), Vec.above(dest, 1));
            p.teleport(dest);
            Sched.later(1, () -> {
                Fx.sound("entity.ender_eye.death", 1.5, 1.15, p);
                U.push(p, v, 1.25);
                U.push(p, U.up(), 0.25);
                dash.run();
            });
        } else dash.run();
    }

    /** bleed(p, t, a, d=1) */
    public static void bleed(Entity e, int times, Player a, double d) {
        Sched.repeat(times, 25, i -> {
            if (!U.alive(e)) return false;
            U.damage(e, d / 1.5, DamageType.GENERIC);
            U.absoluteDamage(e, a, d / 7);
            U.setInvulnerable(e, 0);
            boolean mod = ModNet.visuals();
            if (mod) ModNet.bleed(e);
            Fx.dust(mod ? 5 : 10, Fx.rgb(255, 0, 0), 1, Vec.above(e.getLocation(), 1), U.vec(0.3, 0.4, 0.3), 0, true);
            return true;
        });
    }

    // ================================================================== Crimson Scale

    public static void crimsonScale(Player p) {
        if (!isAuth(p)) return;
        if (!D.skill(p, "wrath.skill.crimsonscale")) return;
        if (!D.elixirGt(p, 9)) return;
        if (!cdLe(p, 5, 0)) return;
        String list = "-ability..crimsonscale::" + u(p);
        // (the script's 0.5 second check between scales never stopped anything, see the notes)
        if (Vars.size(list) >= 10) {
            Txt.send(p, "&cYou already have 10 crimson scales placed. &7Double right click to shoot them.");
            return;
        }
        Fx.sound("entity.ender_eye.death", 1, 0.7, p);
        Fx.sound("entity.evoker.cast_spell", 1, 1.2, p);
        Vars.set("-ability..scalelast::" + u(p), (double) System.currentTimeMillis());
        D.takeElixir(p, 10);
        Location loc = Vec.above(p.getLocation(), 1);
        Vars.listAdd(list, loc);
        if (ModNet.visuals()) ModNet.scale(p, loc);
        Vector v = Vec.between(loc, Vec.infront(loc, 1));
        Color red = Fx.rgb(255, 0, 0), dark = Fx.rgb(175, 0, 0);
        Sched.repeat(200, 2, i -> {
            if (!Vars.contains(list, loc) || !U.alive(p)) return false;
            for (int j = 1; j <= 3; j++) {
                Vec.setLength(v, j / 3.0);
                double num = (5 - j) / 2.0;
                Fx.dust(2, red, num, Vec.add(loc, v), null, 0, false);
            }
            Fx.dust(5, red, 0.8, Vec.add(loc, v), v, 0, false);
            Fx.dust(1, dark, 0.9, loc, null, 0, false);
            if (U.chance(15)) Fx.draw(0, Particle.SMOKE, loc, v, 0.07, false);
            return true;
        }, () -> {
            if (Vars.contains(list, loc)) {
                for (Object o : Vars.list(list)) if (o instanceof Location l) Shapes.firework(l, Fx.color("red"));
                if (ModNet.visuals()) ModNet.scaleClear(p);
            }
            Vars.deleteList(list);
        });
    }

    @EventHandler
    public void crimsonBurst(PlayerInteractEvent e) {
        if (rightClick(e)) crimsonBurst(e.getPlayer());
    }

    @EventHandler
    public void crimsonBurstEntity(PlayerInteractEntityEvent e) {
        if (e.getHand() == EquipmentSlot.HAND) crimsonBurst(e.getPlayer());
    }

    static void crimsonBurst(Player p) {
        if (!D.skill(p, "wrath.skill.crimsonscale")) return;
        if (!cdLe(p, 5, 0)) return;
        String list = "-ability..crimsonscale::" + u(p);
        if (!Vars.listSet(list)) return;
        if (!D.elixirGt(p, 9)) return;
        if (Vars.isTrue("doubleclick::" + u(p))) {
            Vars.delete("doubleclick::" + u(p));
            List<Object> scales = Vars.list(list);
            Vars.deleteList(list);
            setCd(p, 5, 75);
            D.takeElixir(p, 10);
            Color c1 = Fx.rgb(255, 0, 0), c2 = Fx.rgb(155, 0, 0);
            new Object() {
                int idx = 0;
                void next() {
                    if (idx >= scales.size()) return;
                    if (!(scales.get(idx++) instanceof Location l)) { next(); return; }
                    Shapes.firework(l, Fx.color("red"));
                    if (ModNet.visuals()) ModNet.scaleFire(p, l);
                    Vector v = Vec.between(l, Vec.infront(l, 7));
                    Fx.sound("entity.breeze.hurt", 1, 1.15, l);
                    for (int j = 1; j <= 14; j++) {
                        Vec.setLength(v, j / 2.0);
                        Location at = Vec.add(l, v);
                        if (solid(at)) break;
                        Fx.draw(4, Particle.DUST_COLOR_TRANSITION, at, v, 0, Fx.dustT(c1, c2, 1), false);
                        Fx.draw(1, Particle.DUST_COLOR_TRANSITION, at, null, 0, Fx.dustT(c1, c2, 2), false);
                        if (j % 3 == 0) {
                            for (Entity en : U.near(at, 2)) {
                                if (!U.alive(en) || !notSpectator(en)) continue;
                                if (en instanceof Item || en instanceof Projectile || en instanceof ItemDisplay || en instanceof ExperienceOrb) continue;
                                if (en == p || trusted(p, en)) continue;
                                U.setInvulnerable(en, 0);
                                U.absoluteDamage(en, p, 0.45);
                                Fx.sound("entity.player.attack.sweep", 1, 1.25, en);
                            }
                        }
                    }
                    long w = (U.chance(70) ? 1 : 0) + (U.chance(40) ? 1 : 0);
                    if (w == 0) next(); else Sched.later(w, this::next);
                }
            }.next();
        } else {
            Vars.set("doubleclick::" + u(p), true);
            Sched.later(4, () -> Vars.delete("doubleclick::" + u(p)));
        }
    }

    // ================================================================== red attack sprites

    /** drawRedAttack(loc, display=center, size=1, yaw=0, pitch=0, special=0.025) */
    public static void drawRedAttack(Location loc, Display.Billboard display, double size, double yaw, double pitch, double special) {
        if (loc == null) return;
        if (U.chance(40)) Fx.sound("entity.player.attack.sweep", 0.5, 0.7, loc);
        else Fx.sound("entity.player.attack.knockback", 0.6, 0.7, loc);
        float fy = (float) yaw, fp = (float) pitch;
        if (ModNet.visuals()) ModNet.strike(loc, size, yaw, pitch, display == Display.Billboard.CENTER ? 0 : display == Display.Billboard.HORIZONTAL ? 2 : 1);
        ItemDisplay d1 = Disp.item(loc, Disp.dye(17), size - 0.5, size - 0.5, 0.01, display, fy, fp, 0);
        ItemDisplay d2 = Disp.item(loc, Disp.dye(18), size + 1, size + 1, special + 0.475, display, fy, fp, 0);
        ItemDisplay d3 = Disp.item(loc, Disp.dye(18), (size + 1) / 2, (size + 1) / 2, special, display, fy, fp, 0);
        if (U.chance(20)) Fx.draw(2, Particle.POOF, loc, null, 0.05, true);
        Sched.later(7, () -> { Disp.kill(d1); Disp.kill(d2); Disp.kill(d3); });
    }

    public static void drawRedAttack(Location loc) { drawRedAttack(loc, Display.Billboard.CENTER, 1, 0, 0, 0.025); }

    /** drawRedAttack1(loc, display=center, size=1, yaw=0, pitch=0, special=0.025) */
    public static void drawRedAttack1(Location loc, Display.Billboard display, double size, double yaw, double pitch, double special) {
        if (loc == null) return;
        Fx.sound("entity.player.attack.knockback", 0.6, 0.7, loc);
        if (ModNet.visuals()) ModNet.strike(loc, size, yaw, pitch, display == Display.Billboard.CENTER ? 0 : display == Display.Billboard.HORIZONTAL ? 2 : 1);
        ItemDisplay d2 = Disp.item(loc, Disp.dye(18), size + 1, size + 1, special, display, (float) yaw, (float) pitch, 0);
        if (U.chance(20)) Fx.draw(2, Particle.POOF, loc, null, 0.05, true);
        Sched.later(9, () -> Disp.kill(d2));
    }

    // ================================================================== passives

    /** Rage: +0.5 damage for every heart lost below 10 (up to +4) */
    @EventHandler
    public void rage(EntityDamageEvent e) {
        Entity a = Core.attacker(e);
        if (a == null || !isAuth(a)) return;
        double h = U.health(a);
        double add = 0;
        for (int t = 9; t >= 2; t--) if (h <= t) add += 0.5;
        if (add > 0) e.setDamage(e.getDamage() + add * 2);
    }

    /** Power Grab */
    @EventHandler
    public void powerGrab(EntityDeathEvent e) {
        LivingEntity victim = e.getEntity();
        Entity a = Core.attacker(victim.getLastDamageCause());
        if (a == null || !isAuth(a)) return;
        if (D.skill(a, "wrath.upgrade.powergrab")) {
            U.potion(a, PotionEffectType.REGENERATION, 1, 240);
            if (victim instanceof Monster) U.potion(a, PotionEffectType.STRENGTH, 1, 120);
            if (victim instanceof Player) U.potion(a, PotionEffectType.STRENGTH, 2, 120);
            else U.potion(a, PotionEffectType.SATURATION, 1, 2);
        }
        if (victim instanceof Monster) U.potion(a, PotionEffectType.STRENGTH, 1, 120);
        if (victim instanceof Player) U.potion(a, PotionEffectType.STRENGTH, 2, 120);
        else U.potion(a, PotionEffectType.SATURATION, 1, 2);
    }

    // ================================================================== Transmission

    @EventHandler
    public void transmission(EntityDamageEvent e) {
        if (!(Core.attacker(e) instanceof Player a)) return;
        if (!isAuth(a)) return;
        Entity victim = e.getEntity();
        if (!U.alive(victim)) return;
        ItemStack tool = U.tool(a);
        if (!hoe(tool)) return;
        if (U.onCooldown(a, tool)) {
            Txt.send(a, "&cThis ability is in cooldown for &e" + Txt.n(U.cooldownSeconds(a, tool)) + "s");
        } else if (Vars.lt("elixir::" + u(a), 25)) {
            Txt.send(a, "&cYou need &f25&c elixir to use Transmission.");
        } else {
            List<PotionEffect> fx = new ArrayList<>(a.getActivePotionEffects());
            if (fx.isEmpty()) {
                Txt.send(a, "&cYou have no potion effects to transmit.");
                return;
            }
            PotionEffect pe = U.pick(fx);
            PotionEffectType t = pe.getType();
            int dur = pe.isInfinite() ? 200 : pe.getDuration() / 2;
            int tier = (int) Math.floor(pe.getAmplifier() / 2.0) + 1;
            if (!Vars.has("-ability..lifeblood::" + u(a))) D.takeElixir(a, 25);
            U.setCooldown(a, tool, 70);
            a.removePotionEffect(t);
            U.potion(a, t, tier, dur);
            U.potion(victim, t, tier, dur);
        }
    }

    // ================================================================== Retribution

    static void retributionTrack(Player p, Player k) {
        Sched.repeat(120, 10, i -> {
            if (!p.isOnline()) return false;
            if (k.isOnline() && k.getWorld() == p.getWorld()) p.setCompassTarget(k.getLocation());
            return true;
        });
    }

    @EventHandler
    public void retribution(PlayerInteractEvent e) {
        if (!rightClick(e)) return;
        Player p = e.getPlayer();
        if (!Items.is(U.tool(p), Material.COMPASS)) return;
        if (!isAuth(p)) return;
        if (!D.skill(p, "wrath.path.indignation")) return;
        String lock = "-retribution.lock::" + u(p);
        if (Vars.has(lock)) return;
        Vars.set(lock, true);
        ItemStack tool = U.tool(p);
        if (D.enabled(p, "wrath.retribution")) {
            if (U.onCooldown(p, tool)) {
                Txt.send(p, "&cThis ability is in cooldown for &e" + Txt.n(U.cooldownSeconds(p, tool)) + "s");
            } else if (Vars.le("elixir::" + u(p), 64)) {
                Txt.send(p, "&cYou need &f65&c elixir to track your killer.");
            } else if (!Vars.has("-lastkilled::" + u(p))) {
                Txt.send(p, "&cYou cannot track anyone as noone has killed you");
            } else {
                Player t = Vars.player(Vars.get("-lastkilled::" + u(p)));
                if (t == null || !t.isOnline()) {
                    Txt.send(p, "&cThe player you are trying to track is offline");
                } else {
                    Fx.sound("entity.evoker.cast_spell", p);
                    if (!Vars.has("-ability..lifeblood::" + u(p))) D.takeElixir(p, 65);
                    U.setCooldown(p, tool, 2700);
                    Txt.send(t, "&4You feel someone tracking you...");
                    Txt.send(p, "&cTracking &f" + t.getName() + "&c for 60 seconds.");
                    retributionTrack(p, t);
                }
            }
        } else {
            Txt.send(p, "&cRetribution is toggled &lOFF&c - click the Path of Indignation in the Wrath menu to turn it on.");
        }
        Sched.later(5, () -> Vars.delete(lock));
    }

    /** Weak Point: crits deal +2 to the last player that killed you */
    @EventHandler
    public void weakPoint(EntityDamageByEntityEvent e) {
        if (!e.isCritical()) return;
        Entity a = Core.attacker(e);
        if (a == null) return;
        if (!Vars.same(Vars.get("-lastkilled::" + u(a)), e.getEntity())) return;
        if (!isAuth(a) || !D.skill(a, "wrath.path.indignation")) return;
        e.setDamage(e.getDamage() + 4);
        Fx.dust(5, Fx.rgb(255, 0, 0), 1, Vec.above(e.getEntity().getLocation(), 1), U.vec(0.2, 0.3, 0.2), 0.5, false);
    }

    @EventHandler
    public void lastKilled(PlayerDeathEvent e) {
        Player k = e.getEntity().getKiller();
        if (k != null) Vars.set("-lastkilled::" + u(e.getEntity()), k);
    }

    // ================================================================== Passion

    static final Set<Material> PROTEIN = EnumSet.of(Material.COOKED_BEEF, Material.COOKED_PORKCHOP, Material.COOKED_CHICKEN,
            Material.COOKED_RABBIT, Material.RABBIT_STEW, Material.COOKED_MUTTON);

    @EventHandler
    public void protein(PlayerItemConsumeEvent e) {
        if (!PROTEIN.contains(e.getItem().getType())) return;
        Player p = e.getPlayer();
        if (isAuth(p) && D.skill(p, "wrath.path.passion")) U.potion(p, PotionEffectType.STRENGTH, 1, 140);
    }

    /** Target: 5 hits in a row on one enemy. (The script checks a cooldown variable that is never set, so this never
     *  went past its first check; kept the same.) */
    @EventHandler
    public void passionTarget(EntityDamageEvent e) {
        Entity a = Core.attacker(e);
        if (a == null || !isAuth(a)) return;
        if (!D.skill(a, "wrath.path.passion")) return;
        if (!Vars.le("cooldown::" + u(a) + "::1::11", 0)) return;
        Entity victim = e.getEntity();
        if (Vars.same(Vars.get("-wrath..target::" + u(victim)), a)) {
            Vars.delete("wrath..target.count::" + u(victim));
            Vars.delete("wrath..target.set::" + u(a));
        }
        String cnt = "wrath..target.count::" + u(a);
        if (!Vars.has(cnt)) Vars.set(cnt, 0);
        else if (Vars.same(Vars.get("-wrath..target::" + u(a)), victim)) {
            Vars.add(cnt, 1);
            if (Vars.gt(cnt, 4) && !Vars.has("wrath..target.set::" + u(a))) {
                e.setDamage(e.getDamage() + 3);
                if (a instanceof Player ap && victim instanceof Player vp) targetParticle(ap, vp);
                Vars.delete(cnt);
            }
        }
        if (Vars.has("wrath..target.set::" + u(a))) e.setDamage(e.getDamage() + 3);
        Vars.set("-wrath..target::" + u(a), victim);
    }

    static void targetParticle(Player a, Player ee) {
        Vars.set("wrath..target.set::" + u(a), ee);
        Vector v = Vec.sph(0.35, 0, 0);
        Sched.repeat(400, 1, i -> {
            Vec.addYaw(v, 15);
            a.spawnParticle(Particle.DUST, Vec.add(Vec.above(ee.getLocation(), 2.2), v), 1, 0, 0, 0, 0, Fx.dust(Fx.rgb(255, 0, 0), 0.75), true);
            return U.alive(ee) && U.alive(a);
        }, () -> Vars.delete("wrath..target.set::" + u(a)));
    }

    // ================================================================== Crimson Cells

    static final Set<EntityType> LIVING_PREY = EnumSet.of(EntityType.PLAYER, EntityType.SHEEP, EntityType.COW, EntityType.PIG,
            EntityType.VILLAGER, EntityType.EVOKER, EntityType.VINDICATOR, EntityType.RABBIT, EntityType.HORSE, EntityType.PILLAGER,
            EntityType.CAT, EntityType.SPIDER, EntityType.CAVE_SPIDER, EntityType.CHICKEN);

    @EventHandler
    public void crimsonCells(EntityDamageEvent e) {
        if (!(Core.attacker(e) instanceof Player a)) return;
        if (!D.skill(a, "wrath.skill.crimsoncells")) return;
        Entity victim = e.getEntity();
        String bt = Vars.str("bloodtype::" + u(a));
        if (victim instanceof Player) {
            if ("A".equalsIgnoreCase(bt)) {
                if (Vars.lt("elixir::" + u(victim), 40)) e.setDamage(e.getDamage() + 2);
            } else if ("B".equalsIgnoreCase(bt)) {
                Double el = D.elixir(victim), max = D.maxElixir(victim);
                if (el != null && max != null && el > max / 1.5) e.setDamage(e.getDamage() + 2);
            }
        }
        if ("AB".equalsIgnoreCase(bt) && LIVING_PREY.contains(victim.getType())) e.setDamage(e.getDamage() + 1.5);
        if ("RH".equalsIgnoreCase(bt) && !Items.isAir(U.offhand(victim))) e.setDamage(e.getDamage() + 2);
    }
}
