package dev.authoritysmp.auth;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import dev.authoritysmp.Core;
import dev.authoritysmp.core.*;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

/** wrathUltimate.sk - Blood Manipulation (by blood type) and the Rivers of Resentment */
public final class WrathUlt implements Listener {

    static String u(Entity e) { return D.u(e); }

    static boolean laderite(ItemStack i) { return Items.model(i) == 11 && Items.is(i, Material.PRISMARINE_SHARD); }

    static boolean bloodManip(Player p, String type) {
        return D.isAuth(p, 1) && D.skill(p, "wrath.skill.bloodmanipulation") && Vars.same(Vars.get("bloodtype::" + u(p)), type);
    }

    static String ult(Entity e) { return D.ultCdKey(e); }

    static boolean notSpectator(Entity e) { return Wrath.notSpectator(e); }

    static boolean rightClick(PlayerInteractEvent e) { return Wrath.rightClick(e); }

    // ================================================================== right click dispatch

    @EventHandler
    public void onRight(PlayerInteractEvent e) {
        if (!rightClick(e)) return;
        right(e.getPlayer());
    }

    @EventHandler
    public void onRightEntity(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        right(e.getPlayer());
    }

    static void right(Player p) {
        crimsonRayCount(p);
        crimsonRayCharge(p);
        bloodClots(p);
        sanguineToggle(p);
        scarletToggle(p);
        scarletBlink(p);
        bloodflow(p);
        riverRight(p);
    }

    // ================================================================== Crimson Ray (O)

    static String scaledKey(Player p) { return "rightClick.laderite.scaled::" + u(p); }

    static void crimsonRayCount(Player p) {
        if (!laderite(U.tool(p))) return;
        String k = scaledKey(p);
        Vars.add(k, 1 + Math.floor(Vars.num(k, 0) / 15));
        double r = Vars.num(k, 0) + 1;
        Sched.later(8, () -> {
            if (!Vars.has(k) || !(r > Vars.num(k, 0))) return;
            Runnable done = () -> Vars.delete(k);
            if (bloodManip(p, "O") && Vars.le(ult(p), 0)) {
                if (Vars.ge(k, 100)) Vars.set(k, 100);
                if (D.elixirGe(p, Vars.num(k, 0))) {
                    Sched.later(4, () -> {
                        int t = (int) Vars.num(k, 0);
                        bloodBeam(p, t);
                        Vars.set(ult(p), 5 + Math.floor(t * 1.3));
                        done.run();
                    });
                    return;
                }
            }
            done.run();
        });
    }

    static void crimsonRayCharge(Player p) {
        if (!laderite(U.tool(p))) return;
        if (!bloodManip(p, "O")) return;
        if (!Vars.le(ult(p), 0)) return;
        String k = scaledKey(p);
        double s = Vars.num(k, 0);
        if (Vars.has(k) && s >= 100 && s <= 106 && s == Math.rint(s)) Fx.sound("block.note_block.pling", p);
        if (ModNet.visuals() && Vars.has(k)) ModNet.charging(p, (float) Math.min(s, 100) / 100f);
        if (Vars.ge(k, 100)) {
            Txt.title(p, "", "&a100%", 0, 14, 10);
        } else {
            Txt.title(p, "", "&e" + Txt.of(Vars.get(k)) + "%", 0, 14, 10);
            Fx.sound("entity.experience_orb.pickup", 0.2, 1 + (s / 160), p);
            Fx.sound("entity.vex.hurt", p);
        }
    }

    public static void bloodBeam(Player p, int t) {
        if (!D.elixirGe(p, t)) return;
        if (!Vars.has("-ability..lifeblood::" + u(p))) D.takeElixir(p, t);
        Fx.sound("entity.allay.death", t / 15.0, 0.5, p);
        for (Player o : U.nearPlayers(p.getLocation(), Math.floor(t / 2.0))) {
            if (o == p) continue;
            Vars.add(ult(o), Math.floor(t / 2.0));
        }
        final int loops = t > 99 ? 7 : t > 50 ? 6 : t > 32 ? 5 : t > 19 ? 4 : t > 9 ? 3 : t > 3 ? 2 : 1;
        Color c240 = Fx.rgb(240, 0, 0);
        boolean mod = ModNet.visuals();
        if (mod) ModNet.charge(p, loops * 5, t / 100f);
        // wind-up: loops x (5 dots, a tick each)
        new Object() {
            int i = 1, k = 0;
            void step() {
                if (i > loops) { fire(p, t, loops); return; }
                if (k == 0) {
                    Fx.sound("entity.ender_eye.death", 0.2 + t / 10.0, 0.85 + (i / 15.0), p);
                    if (i == 5) Fx.sound("block.respawn_anchor.deplete", 2, 1, p);
                    if (i == 6) Fx.sound("entity.lightning_bolt.thunder", 3, 0.8, p);
                }
                double size = i / 3.0;
                if (!mod) Fx.dust(1, c240, size, Vec.infront(Vec.above(p.getLocation(), 1.5), 1), null, 0, false);
                k++;
                if (k >= 5) { k = 0; i++; }
                Sched.later(1, this::step);
            }
        }.step();
    }

    static void fire(Player p, int t, int loops) {
        Fx.sound("entity.warden.sonic_boom", 0.2 + t / 10.0, 0.85, p);
        Location d = Vec.above(p.getLocation(), 1.3);
        Vector v = Vec.between(d, Vec.infront(d, 5 + (t / 2.0)));
        Vector sph = Vec.sph(1.25, -90, -90), sph1 = Vec.sph(1.25, 90, -90);
        if (t > 10) Fx.sound("entity.evoker.prepare_summon", 2, 0.7, p);
        if (t > 30) Fx.sound("entity.warden.sonic_boom", 1.5, 0.85, p);
        if (t > 50) Fx.sound("item.totem.use", 1, 1.6, p);
        if (t > 100) {
            Fx.sound("entity.zombie_villager.converted", 2, 1, p);
            Fx.sound("block.beacon.power_select", 2, 0.75, p);
        }
        int llll = (int) (6 + (t / 2.0));
        int damage = (int) Math.floor(t / 7.0), damage1 = (int) Math.floor(t / 12.0), damage2 = (int) Math.floor(t / 130.0);
        int outer = (int) Math.ceil(loops / 1.8);
        Set<UUID> used = new HashSet<>();
        boolean mod = ModNet.visuals();
        if (mod) {
            // where the beam stops (the first solid block, like the damage loop below) and how long it runs
            int stop = llll;
            for (int j = 1; j <= llll; j++) {
                Vector vv = v.clone();
                Vec.setLength(vv, j);
                if (Wrath.solid(Vec.add(d, vv))) { stop = j; break; }
            }
            Vector ve = v.clone();
            Vec.setLength(ve, stop);
            int ticks = outer * ((int) Math.ceil(stop / 10.0) + 3);
            ModNet.beam(d, Vec.add(d, ve), ticks, t / 100f);
        }
        Color c225 = Fx.rgb(225, 0, 0), c255 = Fx.rgb(255, 0, 0), c130 = Fx.rgb(130, 0, 0), red = Fx.color("red");
        new Object() {
            int k = 1, j = 1;
            void step() {
                while (k <= outer) {
                    while (j <= llll) {
                        Vec.setLength(v, j);
                        Location loc = Vec.add(d, v);
                        double ll = (71 - j) / 100.0, ll1 = (71 - j) / 5.0, ll2 = 1 + ((71 - j) / 70.0), ll3 = 0.5 + ((71 - j) / 150.0);
                        double talt = t / 150.0, talt1 = t / 600.0;
                        Vector ot = U.vec(talt, talt, talt);
                        if (!mod) {
                        Fx.dust(2, c225, ll2, loc, null, 0, true);
                        Fx.dust(1, c225, 1.5, loc, null, 0, true);
                        Fx.dust(n(ll1), c255, ll3, loc, U.vec(ll, ll, ll), 0, true);
                        Fx.dust(n(ll1 * 2), c255, ll3, loc, ot, 0, true);
                        if (t > 4) Fx.draw(3, Particle.SMOKE, loc, U.vec(talt1, talt1, talt1), 0, true);
                        if (t > 9) Fx.draw(n(ll1 / 2), Particle.DUST_COLOR_TRANSITION, loc, ot, 0, Fx.dustT(c130, c255, 1.3), true);
                        if (t > 18) Fx.draw(n(ll1 / 2), Particle.DUST_COLOR_TRANSITION, loc, ot, 0, Fx.dustT(red, c130, 1.3), true);
                        if (t > 47) Fx.dust(n(ll1), c255, 1.25, loc, ot, 0, true);
                        if (t > 99) {
                            Vec.setPitch(sph, j * 17);
                            Vec.setYaw(sph1, d.getYaw() + 90);
                            Fx.draw(1, Particle.LARGE_SMOKE, Vec.add(loc, sph), null, 0, true);
                            Vec.setPitch(sph1, j * -17);
                            Vec.setYaw(sph1, d.getYaw() - 90);
                            Fx.draw(1, Particle.LARGE_SMOKE, Vec.add(loc, sph1), null, 0, true);
                        }
                        }
                        if (t > 6 && j % 5 == 0 && k < 4)
                            Wrath.drawRedAttack1(loc, Display.Billboard.HORIZONTAL, loops, loc.getYaw(), loc.getPitch(), 4);
                        if (t > 99) {
                            if (j % 10 == 0 && k < 4) Wrath.drawRedAttack(loc, Display.Billboard.HORIZONTAL, loops, loc.getYaw(), loc.getPitch(), 0.2);
                        } else if (t > 12) {
                            if (j % 10 == 0 && k < 4) Wrath.drawRedAttack(loc, Display.Billboard.HORIZONTAL, loops / 2.0, loc.getYaw(), loc.getPitch(), 0.2);
                        }
                        for (Entity en : U.near(loc, 2)) {
                            if (used.contains(en.getUniqueId())) continue;
                            if (!U.alive(en) || !notSpectator(en)) continue;
                            if (en instanceof Item || en instanceof Projectile || en == p || en instanceof ItemDisplay) continue;
                            U.absoluteDamage(en, p, damage1);
                            Wrath.bleed(en, damage, p, damage2);
                            U.damage(en, 0.2, p);
                            Fx.sound("entity.warden.attack_impact", 1, 1.3, en);
                            used.add(en.getUniqueId());
                        }
                        if (Wrath.solid(loc)) { j = llll + 1; break; }
                        boolean wait = j % 10 == 0;
                        j++;
                        if (wait) { Sched.later(1, this::step); return; }
                    }
                    // end of one pass: wait 3 ticks
                    k++;
                    j = 1;
                    Sched.later(3, this::step);
                    return;
                }
            }
        }.step();
    }

    static int n(double d) { return Math.max(0, (int) d); }

    // ================================================================== Blood Clots (A)

    static void bloodClots(Player p) {
        if (!laderite(U.tool(p))) return;
        if (!bloodManip(p, "A")) return;
        if (!D.elixirGe(p, 25)) return;
        boolean spam = Vars.ge(ult(p), 77);
        if (!spam && !Vars.le(ult(p), 0)) return;
        if (!Vars.has("-ability..lifeblood::" + u(p))) D.takeElixir(p, 25);
        Vars.set(ult(p), 80);
        U.absoluteDamage(p, p, 1);
        if (!spam) {
            Fx.sound("entity.allay.death", 1, 0.5, p);
            for (Player o : U.nearPlayers(p.getLocation(), 30)) if (o != p) Vars.add(ult(o), 20);
        }
        int n = U.rndInt(5, 7);
        new Object() {
            int i = 0;
            void step() {
                while (i < n) {
                    i++;
                    blodClot(Vec.above(p.getLocation(), 1), p, 10);
                    if (U.chance(20)) { Sched.later(1, this::step); return; }
                }
            }
        }.step();
    }

    static Location randomOffset(Location loc, double n1, double n2, double up1, double up2) {
        return loc.clone().add(-U.rnd(n1, n2), U.rnd(up1, up2), -U.rnd(n1, n2));
    }

    static void blodClot(Location loc, Player p, int amo) {
        Fx.sound("block.end_portal_frame.fill", 0.5, 1, loc);
        Fx.sound("item.axe.strip", 3, 0.8, loc);
        Location loc1 = loc.clone().add(-U.rnd(-9, 9), U.rnd(-4, 6), -U.rnd(-9, 9));
        Location loc2 = loc.clone().add(-U.rnd(-5, 5), U.rnd(-5, 5), -U.rnd(-5, 5));
        double d = loc.distance(loc1) * amo;
        List<Location> curve = Shapes.bezier(loc, loc1, loc2, d);
        Color c = Fx.rgb(255, 0, 0), red = Fx.color("red");
        boolean mod = ModNet.visuals();
        if (mod) ModNet.clot(loc, loc1, loc2, (curve.size() + 1) / 2);
        new Object() {
            int idx = 0, counter = 0;
            void step() {
                while (idx < curve.size()) {
                    Location pt = curve.get(idx++);
                    counter++;
                    if (!mod) {
                        Fx.dust(1, c, 1, pt, null, 0, false);
                        if (U.chance(50)) Fx.dust(1, red, 1, pt, null, 0, false);
                        if (U.chance(20)) Fx.draw(1, Particle.SMOKE, pt, null, 0, false);
                    }
                    if (counter % 2 == 0) { Sched.later(1, this::step); return; }
                }
                end();
            }
            void end() {
                Fx.sound("item.axe.strip", 3, 0.8, loc1);
                Fx.sound("entity.dragon_fireball.explode", 0.3, 0.9, loc1);
                if (!mod) {
                    if (U.chance(70)) Fx.draw(1, Particle.EXPLOSION, loc1, null, 0, false);
                    Shapes.firework(loc1, red);
                }
                for (Entity en : U.near(loc1, 4)) {
                    if (en == p || D.trusted(p, en)) continue;
                    if (en instanceof Item || en instanceof Display || en instanceof ExperienceOrb) continue;
                    if (!notSpectator(en) || !U.alive(en)) continue;
                    U.damage(en, 4, DamageType.STARVE);
                    U.setInvulnerable(en, 0);
                    U.potion(en, PotionEffectType.WITHER, 1, 200);
                }
                int m = U.rndInt(3, 5);
                new Object() {
                    int i = 0;
                    void step() {
                        while (i < m) {
                            i++;
                            Wrath.drawRedAttack(loc1, Display.Billboard.HORIZONTAL, U.rnd(4, 8), U.rndInt(-180, 180), U.rndInt(-90, 90), 0.025);
                            if (U.chance(30)) { Sched.later(1, this::step); return; }
                        }
                    }
                }.step();
            }
        }.step();
    }

    // ================================================================== Sanguine Siphoning (B)

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        Vars.delete("-ability..sanguine::" + u(e.getPlayer()));
        Vars.delete("-ability..scarlet::" + u(e.getPlayer()));
    }

    @EventHandler
    public void death(EntityDeathEvent e) {
        Vars.delete("-ability..sanguine::" + u(e.getEntity()));
        Vars.delete("-ability..scarlet::" + u(e.getEntity()));
    }

    static void sanguineToggle(Player p) {
        if (!laderite(U.tool(p))) return;
        if (!bloodManip(p, "B")) return;
        if (!D.elixirGe(p, 7)) return;
        if (!Vars.le(ult(p), 0)) return;
        String k = "-ability..sanguine::" + u(p);
        if (Vars.isTrue(k)) {
            Vars.delete(k);
            Vars.set(ult(p), 120);
            Fx.sound("block.respawn_anchor.charge", 1, 0.6, p);
            Fx.sound("block.beacon.deactivate", 1, 0.6, p);
        } else {
            Fx.sound("block.beacon.power_select", 1.5, 0.8, p);
            Fx.sound("entity.allay.death", 0.3, 0.5, p);
            if (ModNet.visuals()) {
                ModNet.sanguine(p, 20);
                Fx.sound("entity.warden.heartbeat", 1.5, 0.8, p);
                Fx.sound("entity.warden.sonic_charge", 0.4, 1.4, p);
            }
            sanguineHeal(p);
            Vars.set(k, true);
            // (the script then looped "players within 30 blocks of {_p}", which is not set in this event - so nothing)
        }
    }

    public static void sanguineHeal(Player p) {
        Vector v = Vec.sph(1, 0, 0);
        Set<UUID> used = new HashSet<>();
        Color c = Fx.rgb(255, 0, 0);
        Sched.repeat(10, 2, i -> {
            if (!p.isOnline()) return false;
            Fx.dust(1, c, 1, Vec.add(Vec.above(p.getLocation(), 1), v), null, 0, false);
            Vec.addYaw(v, 36);
            for (Entity en : U.near(p.getLocation(), 10)) {
                if (!used.contains(en.getUniqueId())) {
                    if (!U.alive(en) || !notSpectator(en)) continue;
                    if (en instanceof Item || en instanceof Projectile) continue;
                    if (en == p || D.trusted(p, en)) continue;
                    if (en instanceof ItemDisplay || en instanceof ExperienceOrb) continue;
                    U.absoluteDamage(en, p, 0.5);
                    U.damage(en, 0.2, p);
                    U.heal(p, 0.25);
                    Fx.sound("entity.vex.hurt", 1, 1, en);
                    Fx.sound("entity.vex.hurt", 1, 1, p);
                    if (ModNet.visuals()) {
                        ModNet.bite(en);
                        ModNet.drain(en, p, Math.max(4, 18 - i * 2));
                        Fx.sound("item.honey_bottle.drink", 0.8, 0.5, p);
                        Fx.sound("entity.player.hurt_sweet_berry_bush", 0.7, 0.6, en);
                    }
                    used.add(en.getUniqueId());
                } else {
                    Fx.dust(5, c, 1, Vec.above(en.getLocation(), 1), U.vec(0.3, 0.4, 0.3), 0, false);
                    sanguineBlood(en, p);
                }
            }
            return true;
        });
    }

    static void sanguineBlood(Entity e, Player p) {
        Location loc1 = Vec.above(e.getLocation(), 1), loc2 = Vec.infront(e.getLocation(), 2), loc3 = Vec.above(p.getLocation(), 1);
        double d = U.dist(loc1, loc3) * 5;
        if (d == Double.MAX_VALUE * 5) return;
        Vector v = Vec.between(e.getLocation(), p.getLocation());
        List<Location> curve = Shapes.bezier(loc1, loc3, loc2, d);
        Color c = Fx.rgb(255, 0, 0), red = Fx.color("red");
        new Object() {
            int idx = 0, counter = 0;
            void step() {
                while (idx < curve.size()) {
                    Location pt = curve.get(idx++);
                    counter++;
                    Fx.dust(0, c, 0.7, pt, v, 0, false);
                    if (U.chance(50)) Fx.dust(0, red, 0.5, pt, v, 0, false);
                    if (U.chance(10)) Fx.draw(0, Particle.SMOKE, pt, v, 0.04, false);
                    if (counter % 7 == 0) { Sched.later(1, this::step); return; }
                }
            }
        }.step();
    }

    // ================================================================== Scarlet Undulation (AB)

    @EventHandler
    public void noHeal(EntityRegainHealthEvent e) {
        if (e.getRegainReason() != EntityRegainHealthEvent.RegainReason.SATIATED) return;
        if (!(e.getEntity() instanceof Player p)) return;
        if (!Vars.has("-ability..scarlet::" + u(p))) return;
        e.setCancelled(true);
        Fx.draw(1, Particle.SMOKE, p.getLocation(), null, 0.1, false);
    }

    static void scarletToggle(Player p) {
        if (!laderite(U.tool(p))) return;
        if (!bloodManip(p, "AB")) return;
        if (!D.elixirGe(p, 5)) return;
        if (!Vars.le(ult(p), 0)) return;
        String k = "-ability..scarlet::" + u(p);
        if (Vars.isTrue(k)) {
            Vars.delete(k);
            Vars.set(ult(p), 90);
            Fx.sound("entity.evoker.prepare_attack", 0.7, 0.8, p);
            Fx.sound("block.beacon.deactivate", 1, 0.7, p);
            if (ModNet.visuals()) ModNet.scarlet(p, false);
        } else {
            Fx.sound("block.respawn_anchor.charge", 1.5, 0.8, p);
            Fx.sound("entity.allay.death", 0.3, 0.5, p);
            if (ModNet.visuals()) {
                ModNet.scarlet(p, true);
                Fx.sound("entity.warden.heartbeat", 1.5, 1.2, p);
                Fx.sound("entity.ravager.roar", 0.35, 1.7, p);
            }
            scarletUndulate(p);
            Vars.set(k, true);
        }
    }

    public static void scarletUndulate(Player p) {
        String k = "-ability..scarlet::" + u(p);
        Color c = Fx.rgb(255, 0, 0);
        Sched.repeat(20, 1, i -> {
            if (!Vars.isTrue(k) || !p.isOnline()) return false;
            p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 2, 2, false, false, false));
            p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 2, 1, false, false, false));
            p.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 2, 0, false, false, false));
            Location at = Vec.infront(Vec.right(p.getEyeLocation(), 0.11), 0.27);
            Fx.dust(1, c, 0.7, at, null, 0, true);
            if (U.chance(10)) Fx.draw(1, Particle.SMOKE, at, null, 0, true);
            return true;
        });
    }

    @EventHandler
    public void scarletJump(PlayerJumpEvent e) {
        Player p = e.getPlayer();
        if (!Vars.isTrue("-ability..scarlet::" + u(p)) || !p.isSneaking()) return;
        Sched.later(1, () -> {
            Wrath.drawRedAttack(p.getLocation(), Display.Billboard.FIXED, 3.5, 0, -90, 0.025);
            if (ModNet.visuals()) {
                ModNet.burst(Vec.above(p.getLocation(), 0.2), 0.7f);
                Fx.sound("entity.breeze.wind_burst", 0.7, 0.6, p);
            }
            U.push(p, new Vector(0, 0.8, 0));
        });
    }

    @EventHandler
    public void scarletHit(EntityDamageEvent e) {
        Entity a = Core.attacker(e);
        if (a == null || !Vars.isTrue("-ability..scarlet::" + u(a))) return;
        Wrath.drawRedAttack(Vec.above(e.getEntity().getLocation(), 1), Display.Billboard.CENTER, 2.5, 0, 0, 0.025);
        if (ModNet.visuals()) ModNet.burst(Vec.above(e.getEntity().getLocation(), 1), 0.25f);
    }

    static void scarletBlink(Player p) {
        Entity t = Wrath.target(p);
        if (t == null) return;
        if (!Vars.isTrue("-ability..scarlet::" + u(p))) return;
        Location from = Vec.above(p.getLocation(), 1);
        p.teleport(Vec.behind(t.getLocation(), 1.5));
        Sched.later(1, () -> {
            if (ModNet.visuals()) {
                ModNet.blink(from, Vec.above(p.getLocation(), 1));
                Fx.sound("entity.enderman.teleport", 0.7, 0.6, p);
                Fx.sound("item.trident.riptide_1", 0.5, 1.6, p);
            }
            Fx.sound("item.chorus_fruit.teleport", 1, 0.7, p);
            Fx.dust(15, Fx.rgb(255, 0, 0), 1, Vec.above(p.getLocation(), 1), U.vec(0.3, 0.4, 0.3), 0, false);
        });
    }

    // ================================================================== Bloodflow Reversal (RH)

    static void bloodflow(Player p) {
        if (!laderite(U.tool(p))) return;
        if (!bloodManip(p, "RH")) return;
        if (!D.elixirGe(p, 50)) return;
        if (!Vars.le(ult(p), 0)) return;
        D.takeElixir(p, 50);
        Vars.set(ult(p), 150);
        for (Player o : U.nearPlayers(p.getLocation(), 20)) if (o != p) Vars.add(ult(o), 25);
        Fx.sound("block.respawn_anchor.charge", 1, 0.8, p);
        Fx.sound("entity.allay.death", 0.4, 0.5, p);
        Fx.sound("entity.illusioner.prepare_blindness", p);
        Location loc = Vec.above(p.getLocation(), 0.05);
        if (ModNet.visuals()) {
            ModNet.bloodflow(loc, 7.5, 30, 40);
            Fx.sound("entity.warden.sonic_charge", 0.7, 0.6, p);
            Fx.sound("entity.warden.heartbeat", 1.5, 0.6, p);
        }
        double[] yaw = {0};
        Color c = Fx.rgb(255, 0, 0);
        Set<UUID> used = new HashSet<>();
        Sched.repeat(30, 1, k -> {
            for (int j = 1; j <= 8; j++) {
                yaw[0] += 8;
                Vector v = Vec.sph(k / 4.0, (j * 22.5) + yaw[0], 0);
                Fx.dust(1, c, 1.2, Vec.add(loc, v), null, 0, false);
                if (U.chance(50)) Fx.draw(1, Particle.SMOKE, Vec.add(loc, v), null, 0, false);
            }
            return true;
        }, () -> {
            Fx.sound("entity.evoker.cast_spell", loc);
            if (ModNet.visuals()) {
                Fx.sound("entity.elder_guardian.curse", 0.4, 1.5, loc);
                Fx.sound("block.respawn_anchor.deplete", 1, 0.6, loc);
            }
            Sched.repeat(40, 1, k -> {
                for (int j = 1; j <= 8; j++) {
                    yaw[0] += 8;
                    Vector v = Vec.sph(30 / 4.0, (j * 22.5) + yaw[0], 0);
                    Fx.dust(1, c, 1.2, Vec.add(loc, v), null, 0, false);
                    if (U.chance(50)) Fx.draw(1, Particle.SMOKE, Vec.add(loc, v), null, 0, false);
                }
                for (Entity en : U.near(loc, 7.5)) {
                    if (used.contains(en.getUniqueId())) continue;
                    if (!U.alive(en) || !notSpectator(en)) continue;
                    if (en instanceof Item || en instanceof Projectile) continue;
                    if (en == p || D.trusted(p, en)) continue;
                    if (en instanceof ItemDisplay || en instanceof ExperienceOrb) continue;
                    U.absoluteDamage(en, p, 1);
                    Fx.sound("entity.vex.hurt", 1, 1, en);
                    Fx.sound("entity.vex.hurt", 1, 1, p);
                    Fx.sound("entity.illusioner.prepare_blindness", 0.5, 1.2, en);
                    if (ModNet.visuals()) {
                        ModNet.curse(en, 40);
                        Fx.sound("entity.vex.charge", 0.8, 0.6, en);
                    }
                    if (p.hasPotionEffect(PotionEffectType.STRENGTH)) U.potion(en, PotionEffectType.WEAKNESS, 1, 400);
                    if (p.hasPotionEffect(PotionEffectType.SPEED)) U.potion(en, PotionEffectType.SLOWNESS, 2, 400);
                    if (p.hasPotionEffect(PotionEffectType.HASTE)) U.potion(en, PotionEffectType.MINING_FATIGUE, 1, 400);
                    if (p.hasPotionEffect(PotionEffectType.REGENERATION)) U.potion(en, PotionEffectType.WITHER, 1, 400);
                    if (p.hasPotionEffect(PotionEffectType.FIRE_RESISTANCE)) U.potion(en, PotionEffectType.POISON, 1, 400);
                    if (p.hasPotionEffect(PotionEffectType.NIGHT_VISION)) U.potion(en, PotionEffectType.DARKNESS, 1, 400);
                    if (p.hasPotionEffect(PotionEffectType.HERO_OF_THE_VILLAGE)) U.potion(en, PotionEffectType.BAD_OMEN, 1, 400);
                    used.add(en.getUniqueId());
                }
                return true;
            });
        });
    }

    // ================================================================== Rivers of Resentment

    static String keys(Player p) { return "keys::" + u(p); }

    static boolean riversReady(Player p) {
        return laderite(U.tool(p)) && D.isAuth(p, 1) && D.skill(p, "wrath.skill.riversofresentment") && Vars.le(ult(p), 0);
    }

    @EventHandler
    public void riverLeft(PlayerInteractEvent e) {
        if (!Wrath.leftClick(e)) return;
        Player p = e.getPlayer();
        if (!riversReady(p)) return;
        if (Vars.contains(keys(p), "L")) {
            Txt.title(p, "", "&6L&8-&6L", 0, 14, 10);
            Vars.deleteList(keys(p));
            Fx.sound("block.note_block.pling", p);
            river(p, 1);
        } else if (Vars.contains(keys(p), "R")) {
            Txt.title(p, "", "&6R&8-&6L", 0, 14, 10);
            Vars.deleteList(keys(p));
            Fx.sound("block.note_block.pling", p);
            river(p, 2);
        } else {
            Fx.sound("entity.experience_orb.pickup", 0.2, 1 + (Vars.num(scaledKey(p), 0) / 160), p);
            Fx.sound("entity.vex.hurt", p);
            Txt.title(p, "", "&6L&8-&7?", 0, 14, 10);
            Vars.listAdd(keys(p), "L");
            Sched.later(20, () -> Vars.deleteList(keys(p)));
        }
    }

    static void riverRight(Player p) {
        if (!riversReady(p)) return;
        if (Vars.contains(keys(p), "L")) {
            Txt.title(p, "", "&6L&8-&6R", 0, 14, 10);
            Vars.deleteList(keys(p));
            Fx.sound("block.note_block.pling", p);
            river(p, 3);
        } else if (Vars.contains(keys(p), "R")) {
            Txt.title(p, "", "&6R&8-&6R", 0, 14, 10);
            Vars.deleteList(keys(p));
            Fx.sound("block.note_block.pling", p);
            river(p, 4);
        } else {
            Txt.title(p, "", "&6R&8-&7?", 0, 14, 10);
            Fx.sound("entity.experience_orb.pickup", 0.2, 1 + (Vars.num(scaledKey(p), 0) / 160), p);
            Fx.sound("entity.vex.hurt", p);
            Vars.listAdd(keys(p), "R");
            Sched.later(20, () -> Vars.deleteList(keys(p)));
        }
    }

    /** 1 Styx (L-L), 2 Phlegethon (R-L), 3 Lethe (L-R), 4 Cocytus (R-R) */
    static void river(Player p, int which) {
        if (!D.elixirGe(p, 50)) return;
        if (!Vars.le(ult(p), 0)) return;
        D.takeElixir(p, 50);
        Vars.set(ult(p), 150);
        for (Player o : U.nearPlayers(p.getLocation(), 20)) if (o != p) Vars.add(ult(o), 40);
        Fx.sound("entity.evoker.prepare_summon", 2, 0.7, p);
        Fx.sound("entity.zombie_villager.converted", 2, 1, p);
        Fx.sound("block.beacon.power_select", 2, 0.75, p);
        Fx.sound("entity.evoker.cast_spell", 2, 0.75, p);
        Location loc = p.getLocation();
        Set<UUID> used = new HashSet<>();
        Sched.repeat(4, 17, i -> {
            // Styx only ever looped over players
            Collection<? extends Entity> around = which == 1 ? U.nearPlayers(loc, 6) : U.near(loc, 6);
            for (Entity en : around) {
                if (used.contains(en.getUniqueId())) continue;
                if (!U.alive(en) || !notSpectator(en)) continue;
                if (en instanceof Item || en instanceof Projectile || en == p || en instanceof ItemDisplay) continue;
                Fx.sound("entity.warden.attack_impact", 1, 1.3, en);
                switch (which) {
                    case 1 -> {
                        Vars.set(D.fxKey(en, "styx"), 10);
                        used.add(en.getUniqueId());
                        Shapes.effectBossbar(en, 100, "<##774A31>Styxtouched", BossBar.Color.YELLOW);
                    }
                    case 2 -> {
                        Vars.set(D.fxKey(en, "phlegethon"), 20);
                        en.setFireTicks(Math.max(en.getFireTicks(), 160));
                        U.removePotion(en, PotionEffectType.FIRE_RESISTANCE);
                        used.add(en.getUniqueId());
                        Shapes.effectBossbar(en, 200, "<##A23206>Red Inferno", BossBar.Color.RED);
                    }
                    case 3 -> {
                        Vars.set(D.fxKey(en, "lethe"), 20);
                        used.add(en.getUniqueId());
                        Shapes.effectBossbar(en, 200, "<##CAA07F>Forgetful", BossBar.Color.WHITE);
                    }
                    case 4 -> {
                        Vars.set(D.fxKey(en, "cocytus"), 20);
                        U.removePotion(en, PotionEffectType.STRENGTH);
                        U.potion(en, PotionEffectType.SLOWNESS, 4, 400);
                        U.potion(en, PotionEffectType.WEAKNESS, 1, 400);
                        used.add(en.getUniqueId());
                        Shapes.effectBossbar(en, 200, "<##463051>Sorrow", BossBar.Color.PURPLE);
                    }
                    default -> {}
                }
            }
            switch (which) {
                case 1 -> {
                    Shapes.coloredRing(loc, Fx.rgb(190, 150, 0), 1.3, 6, 1, 0.8);
                    Shapes.particleRing(loc, Particle.SMOKE, 6, 1, 0.5);
                }
                case 2 -> {
                    Shapes.coloredRing(loc, Fx.color("orange"), 1.3, 6, 1, 1);
                    Shapes.particleRing(loc, Particle.SMOKE, 6, 1, 0.3);
                    Shapes.particleRing(loc, Particle.FLAME, 6, 1, 0.4);
                }
                case 3 -> {
                    Shapes.coloredRing(loc, Fx.rgb(225, 240, 220), 1.3, 6, 1, 1);
                    Shapes.particleRing(loc, Particle.SMOKE, 6, 1, 0.3);
                }
                case 4 -> {
                    Shapes.coloredRing(loc, Fx.rgb(120, 40, 160), 1.3, 6, 1, 1);
                    Shapes.particleRing(loc, Particle.SMOKE, 6, 1, 0.5);
                }
                default -> {}
            }
            return true;
        });
    }

    @EventHandler
    public void phlegethonBurn(EntityDamageEvent e) {
        Entity v = e.getEntity();
        if (!Vars.gt(D.fxKey(v, "phlegethon"), 0)) return;
        EntityDamageEvent.DamageCause c = e.getCause();
        if (c == EntityDamageEvent.DamageCause.LAVA || c == EntityDamageEvent.DamageCause.FIRE || c == EntityDamageEvent.DamageCause.HOT_FLOOR) {
            U.absoluteDamage(v, v, 0.5);
            e.setDamage(e.getDamage() * 5);
        }
    }

    @EventHandler
    public void styxHold(EntityDamageEvent e) {
        Entity v = e.getEntity();
        if (!Vars.gt(D.fxKey(v, "styx"), 0)) return;
        Vars.add(D.fxKey(v, "styx") + "::count", (e.getDamage() / 2) / 1.5);
        e.setDamage(0);
    }

    @EventHandler
    public void letheMiss(EntityDamageEvent e) {
        Entity a = Core.attacker(e);
        if (a == null || !Vars.gt(D.fxKey(a, "lethe"), 0)) return;
        if (U.chance(40)) {
            e.setCancelled(true);
            Fx.soundTo("block.anvil.land", 0.3, 1, a);
        }
    }

    @EventHandler
    public void letheBreak(BlockBreakEvent e) {
        if (Vars.gt(D.fxKey(e.getPlayer(), "lethe"), 0) && U.chance(40)) {
            e.setCancelled(true);
            Fx.soundTo("block.anvil.land", 0.3, 1, e.getPlayer());
        }
    }

    @EventHandler
    public void lethePlace(BlockPlaceEvent e) {
        if (Vars.gt(D.fxKey(e.getPlayer(), "lethe"), 0) && U.chance(40)) {
            e.setCancelled(true);
            Fx.soundTo("block.anvil.land", 0.3, 1, e.getPlayer());
        }
    }

    @EventHandler
    public void letheEat(PlayerItemConsumeEvent e) {
        if (Vars.gt(D.fxKey(e.getPlayer(), "lethe"), 0) && U.chance(40)) {
            e.setCancelled(true);
            Fx.soundTo("block.anvil.land", 0.3, 1, e.getPlayer());
        }
    }
}
