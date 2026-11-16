package dev.authoritysmp.auth;

import dev.authoritysmp.Core;
import dev.authoritysmp.core.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.function.Predicate;

/** Port of sky.sk (Authority 3). */
public final class Sky implements Listener {

    // options
    static final int STATIC_CRITS = 3, STATIC_ZEUS = 2, STATIC_WINDOW = 4, STATIC_STUN = 5;
    static final double STATIC_FAKE = 2.5, STATIC_ABSOLUTE = 1.5;

    static String u(Entity e) { return D.u(e); }

    static boolean isAuth(Entity e) { return D.isAuth(e, 3); }

    static String cdKey(Entity e, int slot) { return D.cdKey(e, 3, slot); }

    static boolean cdLe(Entity e, int slot, double v) { return Vars.le(cdKey(e, slot), v); }

    static void setCd(Entity e, int slot, double v) { Vars.set(cdKey(e, slot), v); }

    static boolean solidBelow(Entity e, double d) { return e.getLocation().clone().add(0, -d, 0).getBlock().getType().isSolid(); }

    static boolean windCharged(Entity e) { return U.hasPotion(e, PotionEffectType.WIND_CHARGED); }

    /** the long list of "loop-entity is not ..." checks every Sky attack uses */
    static boolean valid(Entity owner, Entity en) {
        if (en == owner || D.trusted(owner, en)) return false;
        if (en instanceof Player pl && (pl.getGameMode() == GameMode.SPECTATOR || pl.getGameMode() == GameMode.CREATIVE)) return false;
        if (!U.alive(en)) return false;
        if (en instanceof Arrow) return false;
        if (en instanceof Item || en instanceof Display || en instanceof ExperienceOrb) return false;
        return true;
    }

    /** the "target block within 4 blocks" check in front of every hand/feather ability */
    static boolean use(Player p) {
        var b = Wrath.targetBlock(p);
        return b == null || !(p.getLocation().distance(b.getLocation().add(0.5, 0.5, 0.5)) < 4);
    }

    /** loops a snapshot of a list, waiting `delay` ticks after each element whose body returned true */
    static <T> void each(List<T> list, int delay, Predicate<T> body) {
        new Object() {
            int i = 0;
            void next() {
                while (i < list.size()) {
                    if (body.test(list.get(i++))) {
                        Sched.later(delay, this::next);
                        return;
                    }
                }
            }
        }.next();
    }

    // ================================================================== actionbar

    static String skyLabel(Player p, int t, int cost) {
        if (t == 1 && Vars.le("-sky..billow::" + u(p), 0)) return "<##2BBBE0>🧪 " + cost + " &7| &e0";
        return Shapes.returnElixir(Vars.integer(cdKey(p, t)), cost);
    }

    static double strafeLeft(Player p) {
        Object o = Vars.get("-sky..strafe::" + u(p));
        if (!(o instanceof Long t0)) return 0;
        double ticks = Math.floor((System.currentTimeMillis() - t0) / 50.0);
        double left = 140 - ticks;
        if (left <= 0) return 0;
        return Math.ceil(left / 20);
    }

    public static void actionbar(Player p) {
        boolean[] f = {false};
        Sched.repeat(4, 5, i -> {
            if (!p.isOnline()) return false;
            if (i > 0) afterWait(p, f[0]);
            step(p, i + 1, f);
            return true;
        }, () -> { if (p.isOnline()) afterWait(p, f[0]); });
    }

    static void step(Player p, int lv, boolean[] f) {
        String uu = u(p);
        if (p.getLocation().getY() > 100) U.potion(p, PotionEffectType.SPEED, 1, 40, true, true);

        if ((lv == 2 || lv == 4) && D.skill(p, "sky.skill.billow") && solidBelow(p, 0.1)) {
            String b = "-sky..billow::" + uu;
            int max = (D.skill(p, "sky.skill.windpreservation") && p.getLocation().getY() > 60) ? 3 : 2;
            if (Vars.lt(b, max)) {
                Vars.add(b, 1);
                Vars.set("-sky..cancel1::" + uu, false);
            }
        }

        double left = strafeLeft(p);
        if (left > 0 && solidBelow(p, 1.3)) {
            Object o = Vars.get("-sky..strafe::" + uu);
            if (o instanceof Long t0) Vars.set("-sky..strafe::" + uu, t0 - 250);
            left = strafeLeft(p);
        }
        setCd(p, 2, left);

        Double bl = Vars.num("-sky..billow::" + uu);
        setCd(p, 1, -1 * (bl == null ? 0 : bl));
        if (Vars.eq(cdKey(p, 1), 0)) setCd(p, 1, 1);

        Core.setBase(p, Attribute.SAFE_FALL_DISTANCE, D.skill(p, "sky.skill.windmanipulation") ? 8 : 3);

        if (D.skill(p, "sky.path.lightning") && p.getWorld().isThundering()) U.potion(p, PotionEffectType.HASTE, 1, 20, true, true);

        String dj = "-effect::" + uu + "::doublejump";
        if (windCharged(p)) {
            if (!Boolean.FALSE.equals(Vars.get(dj))) {
                Vars.set(dj, true);
                p.setAllowFlight(true);
                if (D.skill(p, "sky.skill.windmanipulation")) Core.setBase(p, Attribute.GRAVITY, 0.07);
            }
        } else if (Vars.has(dj)) {
            p.setAllowFlight(false);
            Vars.delete(dj);
            Core.setBase(p, Attribute.GRAVITY, 0.08);
        }

        ItemStack tool = U.tool(p);
        if (Items.isAir(tool)) {
            if (D.skill(p, "sky.skill.whirlwind") && D.enabled(p, "sky.skill.whirlwind")) {
                Txt.actionbar(p, "<##C7EFFF>Whirlwind &a" + Shapes.returnElixir(Vars.integer(cdKey(p, 11)), 10) + " &7| &a" + Shapes.returnElixir(Vars.integer(cdKey(p, 12)), 15));
                f[0] = true;
            }
        } else if (Items.is(tool, Material.FEATHER)) {
            if (D.skill(p, "sky.skill.aspirus") && D.enabled(p, "sky.skill.aspirus")) {
                Txt.actionbar(p, "&fAspirus &a" + Shapes.returnElixir(Vars.integer(cdKey(p, 13)), 20));
                f[0] = true;
            }
        }

        if (!f[0] && Items.model(tool) != 11) {
            Integer t1 = D.tech(p, 1), t2 = D.tech(p, 2);
            String display = "<none>";
            if (t1 != null) {
                display = display.replace("<none>", "");
                int cost1 = Core.getTechniqueCost(t1, p);
                display += Core.getTechnique(t1, p) + " &a" + skyLabel(p, t1, cost1) + " ";
            }
            if (t2 != null) {
                int cost2 = Core.getTechniqueCost(t2, p);
                display = display.replace("<none>", "");
                display += " " + Core.getTechnique(t2, p) + " &a" + skyLabel(p, t2, cost2);
            }
            if (!display.contains("<none>")) Txt.actionbar(p, display);
        }

        if (Items.is(tool, Material.PRISMARINE_SHARD) && Items.model(tool) == 11) {
            Integer cd = Vars.integer(D.ultCdKey(p));
            String t = cd == null ? "" : Shapes.returnTime(cd);
            if (D.skill(p, "sky.path.lightning") && D.skill(p, "sky.skill.judgmenttempest")) {
                if (!t.isEmpty()) Txt.actionbar(p, "<##FFE02E>&k&lI &e&lsᴛᴏʀᴍ sᴏᴠᴇʀᴇɪɢɴ <##FFE02E>&k&lI &a" + t);
                else Txt.actionbar(p, "<##FFE02E>&k&lI &e&lsᴛᴏʀᴍ sᴏᴠᴇʀᴇɪɢɴ <##FFE02E>&k&lI");
            }
            if (D.skill(p, "sky.path.wind") && D.skill(p, "sky.skill.seraphicdescent")) {
                if (!t.isEmpty()) Txt.actionbar(p, "<##BFE8FF>&k&lI &f&lsᴇʀᴀᴘʜɪᴄ ᴅᴇsᴄᴇɴᴛ <##BFE8FF>&k&lI &a" + t);
                else Txt.actionbar(p, "<##BFE8FF>&k&lI &f&lsᴇʀᴀᴘʜɪᴄ ᴅᴇsᴄᴇɴᴛ <##BFE8FF>&k&lI");
            }
        }
        if (Vars.has("-sky..storm::" + uu))
            Txt.actionbar(p, "<##FFE02E>&l⚡ &e&lᴊᴜᴅɢᴍᴇɴᴛ ᴛᴇᴍᴘᴇsᴛ <##FFE02E>&l⚡ &f" + Txt.n(Math.ceil(Vars.num("-sky..storm::" + uu) / 20)) + "s");
        if (Vars.has("-sky..zeus::" + uu))
            Txt.actionbar(p, "<##FFE02E>&l⚡ &e&lsᴛᴏʀᴍ sᴏᴠᴇʀᴇɪɢɴ <##FFE02E>&l⚡ &f" + Txt.n(Math.ceil(Vars.num("-sky..zeus::" + uu) / 20)) + "s &7| &b➤ &f" + Txt.of(Vars.get("-sky..zflash::" + uu)));
        if (Vars.has("-sky..seraph::" + uu))
            Txt.actionbar(p, "<##BFE8FF>&l✦ &f&lsᴇʀᴀᴘʜɪᴄ ᴅᴇsᴄᴇɴᴛ <##BFE8FF>&l✦ &f" + Txt.n(Math.ceil(Vars.num("-sky..seraph::" + uu) / 20)) + "s &7| &e⬆ &f" + Txt.of(Vars.get("-sky..jumps::" + uu)));
    }

    static void afterWait(Player p, boolean f) {
        String uu = u(p);
        if (Items.model(U.tool(p)) == 11) return;
        if (f) return;
        if (Items.model(U.offhand(p)) == 11) return;
        if (Vars.has("-sky..storm::" + uu) || Vars.has("-sky..zeus::" + uu) || Vars.has("-sky..seraph::" + uu)) return;
        if (!Items.isAir(U.tool(p)) && D.tech(p, 1) == null && D.tech(p, 2) == null) Txt.actionbar(p, "");
    }

    // ================================================================== Static Shock

    public static int staticZeusCrits() { return STATIC_ZEUS; }

    static void staticShock(Entity p, Entity v) {
        Sched.later(1, () -> {
            if (!U.alive(v)) return;
            Location vl = v.getLocation(), pl = Vec.above(p.getLocation(), 1), el = Vec.above(v.getLocation(), 1);
            Fx.sound("entity.firework_rocket.twinkle", 1, 1.4, v);
            Fx.sound("item.trident.thunder", 0.5, 1.6, v);
            U.setInvulnerable(v, 0);
            U.damage(v, STATIC_FAKE, DamageType.LIGHTNING_BOLT);
            U.absoluteDamage(v, p, STATIC_ABSOLUTE);
            paralyze(v, STATIC_STUN);
            Shapes.lightningTo(pl, el, 6);
            Shapes.coloredRing(vl, Fx.color("light blue"), 1, 1);
            Shapes.particleRing(vl, Particle.BUBBLE, 1, 2, 1);
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void staticHit(EntityDamageByEntityEvent e) {
        Entity a = Core.attacker(e);
        if (!(a instanceof Player p)) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        if (!(e.getDamage() > 1.0)) return;
        if (!isAuth(p) || !D.skill(p, "sky.path.lightning")) return;
        Entity v = e.getEntity();
        if (v == p) return;
        String uu = u(p);
        if (e.isCritical()) {
            Object last = Vars.get("-sky..critlast::" + uu);
            if (last instanceof Long t0 && System.currentTimeMillis() - t0 > STATIC_WINDOW * 1000L) Vars.set("-sky..critstreak::" + uu, 0);
            Vars.set("-sky..critlast::" + uu, System.currentTimeMillis());
            Vars.add("-sky..critstreak::" + uu, 1);
            int need = Vars.has("-sky..zeus::" + uu) ? STATIC_ZEUS : STATIC_CRITS;
            if (Vars.ge("-sky..critstreak::" + uu, need)) {
                Vars.set("-sky..critstreak::" + uu, 0);
                if (!D.trusted(p, v)) staticShock(p, v);
            }
        } else Vars.set("-sky..critstreak::" + uu, 0);
    }

    // ================================================================== damage passives

    @EventHandler(ignoreCancelled = true)
    public void damagePassives(EntityDamageEvent e) {
        Entity v = e.getEntity();
        var cause = e.getCause();
        if (cause == EntityDamageEvent.DamageCause.LIGHTNING && D.skill(v, "sky.path.lightning")) {
            e.setCancelled(true);
            return;
        }
        if (cause == EntityDamageEvent.DamageCause.FALL && isAuth(v)) {
            if (D.skill(v, "sky.path.wind")) {
                e.setCancelled(true);
                Fx.draw(3, Particle.CLOUD, v.getLocation(), null, 0.03, false);
                return;
            } else if (D.skill(v, "sky.skill.windmanipulation")) {
                e.setDamage(e.getDamage() * 0.15);
                Fx.draw(3, Particle.CLOUD, v.getLocation(), null, 0.03, false);
            } else {
                e.setDamage(e.getDamage() * 0.25);
                Fx.draw(2, Particle.CLOUD, v.getLocation(), null, 0.03, false);
            }
        }
        if (cause != EntityDamageEvent.DamageCause.ENTITY_ATTACK && cause == EntityDamageEvent.DamageCause.PROJECTILE
                && D.skill(v, "sky.path.wind") && U.chance(50)) {
            e.setCancelled(true);
            Fx.sound("entity.breeze.land", 1, 1.3, v);
            Entity pr = e instanceof EntityDamageByEntityEvent ee ? ee.getDamager() : null;
            if (pr != null) Fx.draw(3, Particle.CLOUD, pr.getLocation(), null, 0.05, false);
            return;
        }
        if (cause == EntityDamageEvent.DamageCause.FALL && Vars.has("-effect::" + u(v) + "::doublejump")) e.setCancelled(true);
    }

    static boolean isMelee(ItemStack i) {
        if (i == null) return false;
        Material m = i.getType();
        return Tag.ITEMS_SWORDS.isTagged(m) || Tag.ITEMS_AXES.isTagged(m) || m == Material.MACE || m == Material.TRIDENT;
    }

    @EventHandler
    public void heldChange(PlayerItemHeldEvent e) {
        Player p = e.getPlayer();
        if (!D.skill(p, "sky.path.wind")) return;
        if (isMelee(p.getInventory().getItem(e.getNewSlot()))) Core.setBase(p, Attribute.ATTACK_SPEED, 4.2);
        else if (Core.attr(p, Attribute.ATTACK_SPEED) == 4.2) Core.setBase(p, Attribute.ATTACK_SPEED, 4);
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        Vars.delete("-effect::" + u(e.getPlayer()) + "::doublejump");
        Vars.delete("-bowdraw::" + u(e.getPlayer()));
    }

    @EventHandler
    public void death(EntityDeathEvent e) {
        Vars.delete("-effect::" + u(e.getEntity()) + "::doublejump");
        Vars.delete("-bowdraw::" + u(e.getEntity()));
    }

    // ================================================================== double jump

    @EventHandler
    public void flight(PlayerToggleFlightEvent e) {
        Player p = e.getPlayer();
        if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE) return;
        e.setCancelled(true);
        p.setAllowFlight(false);
        String dj = "-effect::" + u(p) + "::doublejump";
        if (isAuth(p)) {
            if (Boolean.TRUE.equals(Vars.get(dj))) {
                Vars.set(dj, false);
                Fx.sound("entity.shulker_bullet.hurt", 0.8, 1.2, p);
                U.push(p, U.up(), 0.5);
                U.push(p, p.getLocation().getDirection(), 0.85);
                Sched.repeat(100, 1, i -> {
                    if (!U.alive(p)) return false;
                    if (i + 1 > 5 && solidBelow(p, 0.1)) return false;
                    Fx.draw(1, Particle.CLOUD, p.getLocation(), null, 0.01, true);
                    return true;
                }, () -> afterJump(p, dj));
                SkyUlt.seraphFlight(p);
                return;
            }
        }
        SkyUlt.seraphFlight(p);
        Sched.later(20, () -> { if (Boolean.FALSE.equals(Vars.get(dj))) Vars.set(dj, true); });
    }

    static void afterJump(Player p, String dj) {
        Sched.later(20, () -> { if (Boolean.FALSE.equals(Vars.get(dj))) Vars.set(dj, true); });
    }

    // ================================================================== Overcharge (bows)

    @EventHandler
    public void bowDraw(PlayerInteractEvent e) {
        if (!Wrath.rightClick(e)) return;
        Player p = e.getPlayer();
        if (!isAuth(p)) return;
        if (Items.is(U.tool(p), Material.BOW)) Vars.set("-bowdraw::" + u(p), System.currentTimeMillis());
        if (Items.is(U.offhand(p), Material.BOW)) Vars.set("-bowdraw::" + u(p), System.currentTimeMillis());
    }

    @EventHandler
    public void shoot(ProjectileLaunchEvent e) {
        if (!(e.getEntity().getShooter() instanceof Player p)) return;
        if (!isAuth(p)) return;
        if (!Items.is(U.tool(p), Material.BOW) && !Items.is(U.offhand(p), Material.BOW)) return;
        Object o = Vars.get("-bowdraw::" + u(p));
        double extra = (o instanceof Long t0 ? Math.floor((System.currentTimeMillis() - t0) / 50.0) : 0) - 20;
        if (extra > 100) extra = 100;
        Vars.delete("-bowdraw::" + u(p));
        if (extra > 0) {
            int draw = (int) (extra / 5);
            Fx.draw(draw, Particle.CLOUD, Vec.above(Vec.infront(p.getLocation(), 1), 1), null, extra / 150, false);
            Fx.sound("entity.breeze.jump", extra / 20, 0.9, p);
            Fx.sound("entity.breeze.shoot", extra / 15, 0.7, p);
            Location head = p.getEyeLocation();
            U.push(e.getEntity(), Vec.between(head, Vec.infront(head, 1)), extra / 25);
        }
        if (extra >= 100) Fx.sound("entity.breeze.wind_burst", 2, 0, p);
    }

    // ================================================================== Whirlwind

    static void drawSwirl(Player at, int time, double size, double yaw, double pitch0, double special, boolean small) {
        double[] num = {size}, pitch = {pitch0};
        int[] reverse = {1};
        ItemDisplay d1 = Disp.item(at.getLocation(), Disp.dye(25), size, size, 0.1, Display.Billboard.FIXED, (float) yaw, 0f, 2);
        Vector v = Vec.sph(size / 3, yaw, 0);
        Sched.repeat(time, 1, i -> {
            int lv = i + 1;
            int inner = (int) (size * 6);
            Location above = Vec.above(at.getLocation(), 1);
            for (int j = 1; j <= inner; j++) {
                if (!small) {
                    Vec.setYaw(v, j * 60 / size);
                    if (U.chance(30)) Fx.draw(1, Particle.EFFECT, Vec.add(Vec.above(at.getLocation(), 0.9), v), null, 0, new Particle.Spell(Color.WHITE, 1f), false);
                }
            }
            if (d1 != null && d1.isValid()) {
                Location to = above.clone();
                to.setYaw(0);
                to.setPitch((float) pitch[0]);
                d1.teleport(to);
                d1.setRotation(0, (float) pitch[0]);
            }
            if (lv % 2 == 0) {
                if (small) {
                    if (U.chance(40)) Fx.sound("entity.player.attack.sweep", 0.1, 0.7, at.getLocation());
                    else Fx.sound("entity.player.attack.knockback", 0.12, 0.7, at.getLocation());
                } else {
                    if (U.chance(75)) Fx.sound("entity.player.attack.sweep", 0.5, 0.9, at.getLocation());
                    else Fx.sound("entity.player.attack.knockback", 0.42, 0.7, at.getLocation());
                }
            }
            if (lv % 8 == 0) reverse[0] = reverse[0] == -1 ? 1 : -1;
            if (small) {
                pitch[0] += reverse[0] * 5;
                num[0] += reverse[0] * special / 10;
            } else {
                pitch[0] += reverse[0] * special;
                num[0] += reverse[0] * 0.05;
            }
            if (d1 != null && d1.isValid()) Disp.scale(d1, num[0], num[0], 0.1);
            return true;
        }, () -> Disp.kill(d1));
    }

    @EventHandler
    public void skyslash(PlayerInteractEvent e) {
        if (!Wrath.leftClick(e)) return;
        Player p = e.getPlayer();
        if (!Items.isAir(U.tool(p)) || !use(p)) return;
        if (!isAuth(p) || !D.skill(p, "sky.skill.whirlwind") || !D.enabled(p, "sky.skill.whirlwind")) return;
        if (!D.elixirGt(p, 9) || !cdLe(p, 11, 0)) return;
        setCd(p, 11, 1);
        D.takeElixir(p, 10);
        Location loc = p.getEyeLocation();
        Vector v = Vec.between(loc, Vec.infront(p.getEyeLocation(), 10));
        Vector v1 = v.clone().rotateAroundY(Math.toRadians(-90));
        Vec.setPitch(v1, U.rndInt(-90, 90));
        Vector v2 = v.clone().rotateAroundY(Math.toRadians(90));
        Vec.setPitch(v2, -Vec.pitch(v1));
        Set<UUID> used = new HashSet<>();
        Particle.Spell white = new Particle.Spell(Color.WHITE, 1f);
        Sched.repeat(10, 1, i -> {
            Vec.setLength(v, (i + 1) * 1.5);
            Location locE = Vec.add(loc, v);
            if (Wrath.solid(locE)) return false;
            Fx.sound("entity.player.attack.sweep", 0.2, 0.9, locE);
            for (int j = 1; j <= 14; j++) {
                Vec.setLength(v1, j / 7.0);
                Vec.setLength(v2, j / 7.0);
                Location a = Vec.add(locE, v1), b = Vec.add(locE, v2);
                Fx.draw(1, Particle.EFFECT, a, null, 0, white, false);
                Fx.draw(1, Particle.EFFECT, b, null, 0, white, false);
                if (U.chance(20)) Fx.dust(1, Color.WHITE, 1, a, null, 0, false);
                if (U.chance(20)) Fx.dust(1, Color.WHITE, 1, b, null, 0, false);
                if (U.chance(30)) Fx.draw(1, Particle.SMALL_GUST, a, null, 0, false);
                if (U.chance(30)) Fx.draw(1, Particle.SMALL_GUST, b, null, 0, false);
                if (j == 7) {
                    for (Location c : new Location[]{a, b}) {
                        for (Entity en : U.near(c, 2)) {
                            if (used.contains(en.getUniqueId()) || !valid(p, en)) continue;
                            U.damage(en, 1.25, p);
                            U.absoluteDamage(en, p, 1.35);
                            used.add(en.getUniqueId());
                        }
                    }
                }
            }
            // "loop all entities within 2.75 blocks of {_v}": {_v} is a vector, not a location, so this loop never ran
            return true;
        });
    }

    @EventHandler
    public void swirl(PlayerInteractEvent e) {
        if (!Wrath.rightClick(e)) return;
        Player p = e.getPlayer();
        if (!Items.isAir(U.tool(p)) || !use(p)) return;
        if (!isAuth(p) || !D.skill(p, "sky.skill.whirlwind") || !D.enabled(p, "sky.skill.whirlwind")) return;
        if (!D.elixirGt(p, 14) || !cdLe(p, 12, 0)) return;
        setCd(p, 12, 7);
        D.takeElixir(p, 15);
        drawSwirl(p, 25, 3.5, 0, 85, 0.6, false);
        Fx.sound("entity.breeze.hurt", p);
        int n = 0;
        for (Entity en : U.near(p.getLocation(), 4.5)) if (valid(p, en)) n++;
        if (n > 1) drawSwirl(p, 21, 2.5, 0, 75, 3, true);
        if (n > 2) drawSwirl(p, 24, 2, 0, -75, 3, true);
        if (n > 3) drawSwirl(p, 24, 2, 0, 90, 5, true);
        if (n > 4) drawSwirl(p, 24, 3, 0, 85, 1, true);
        if (n > 5) drawSwirl(p, 24, 2.5, 0, 15, 10, true);
        if (n > 6) {
            drawSwirl(p, 24, 2.5, 0, -25, 10, true);
            n = 6;
        }
        double nn = n + 3;
        Sched.repeat(5, 5, i -> {
            for (Entity en : U.near(p.getLocation(), 3.75)) {
                if (!valid(p, en)) continue;
                U.damage(en, 0.5, p);
                U.absoluteDamage(en, p, nn / 6);
                Wrath.knock(en, Vec.between(p.getLocation(), en.getLocation()), 0.25);
                U.setInvulnerable(en, 4);
            }
            return true;
        });
    }

    // ================================================================== Aspirus

    static void takeOne(Player p) {
        ItemStack t = p.getInventory().getItemInMainHand();
        if (t.getAmount() > 1) t.setAmount(t.getAmount() - 1);
        else p.getInventory().setItemInMainHand(null);
    }

    @EventHandler
    public void exhale(PlayerInteractEvent e) {
        if (!Wrath.leftClick(e)) return;
        Player p = e.getPlayer();
        if (!Items.is(U.tool(p), Material.FEATHER) || !use(p)) return;
        if (!isAuth(p) || !D.skill(p, "sky.skill.aspirus") || !D.enabled(p, "sky.skill.aspirus")) return;
        if (!D.elixirGt(p, 19) || !cdLe(p, 13, 0)) return;
        setCd(p, 13, 12);
        D.takeElixir(p, 20);
        takeOne(p);
        Fx.sound("entity.breeze.shoot", 1, 1.2, p);
        Fx.sound("entity.breeze.idle_ground", p);
        Fx.sound("entity.breeze.death", p);
        Fx.sound("entity.breeze.wind_burst", 1, 0.9, p);
        Color c1 = Fx.rgb(210, 210, 240);
        Vector off = U.vec(0.05, 0.05, 0.05);
        Sched.repeat(15, 2, i -> {
            Location loc = Vec.above(p.getLocation(), 1);
            Vector v = Vec.between(p.getLocation(), Vec.infront(p.getLocation(), 7));
            Shapes.skySwirl(loc, p, Particle.SMALL_GUST, off, 0.03, 0.7);
            Shapes.skySwirl(loc, p, Particle.EFFECT, off, 0.01, 0.6);
            Shapes.coloredSwirl(loc, p, c1, Color.WHITE, 0.01, 0.7);
            Location d = Vec.above(Vec.infront(p.getLocation(), 6.5), 1);
            for (Entity en : U.near(d, 7)) {
                if (!valid(p, en)) continue;
                U.push(en, U.vec(0, 0.2, 0));
                Fx.sound("entity.shulker_bullet.hit", 0.3, 1, en);
                Wrath.knock(en, Vec.between(p.getLocation(), en.getLocation()), 1.15);
            }
            Location r = Vec.above(Vec.right(Vec.infront(p.getLocation(), 1.5), U.rnd(-2, 2)), U.rnd(0, 4));
            Fx.draw(0, Particle.CLOUD, r, v, 0.1, false);
            Sched.later(1, () -> {
                Location r2 = Vec.above(Vec.right(Vec.infront(p.getLocation(), 1.5), U.rnd(-2, 2)), U.rnd(0, 4));
                Fx.draw(0, Particle.CLOUD, r2, v, 0.1, false);
            });
            return true;
        });
    }

    @EventHandler
    public void inhale(PlayerInteractEvent e) {
        if (!Wrath.rightClick(e)) return;
        Player p = e.getPlayer();
        if (!Items.is(U.tool(p), Material.FEATHER) || !use(p)) return;
        if (!isAuth(p) || !D.skill(p, "sky.skill.aspirus") || !D.enabled(p, "sky.skill.aspirus")) return;
        if (!D.elixirGt(p, 19) || !cdLe(p, 13, 0)) return;
        setCd(p, 13, 12);
        D.takeElixir(p, 20);
        takeOne(p);
        Fx.sound("entity.breeze.shoot", 1, 0.8, p);
        Fx.sound("entity.breeze.shoot", 1, 1, p);
        Fx.sound("entity.breeze.idle_ground", 1, 0.9, p);
        Fx.sound("entity.breeze.wind_burst", 1, 0.8, p);
        Color c1 = Fx.rgb(210, 210, 240);
        Vector off = U.vec(0.05, 0.05, 0.05);
        Sched.repeat(15, 2, i -> {
            Location loc = Vec.above(p.getLocation(), 1);
            Shapes.skySwirl(loc, p, Particle.SMALL_GUST, off, 0.03, 0.4);
            Shapes.skySwirl(loc, p, Particle.EFFECT, off, 0.01, 0.35);
            Shapes.coloredSwirl(loc, p, c1, Color.WHITE, 0.01, 0.4);
            Location d = Vec.above(Vec.infront(p.getLocation(), 6), 1);
            for (Entity en : U.near(d, 5.5)) {
                if (!valid(p, en)) continue;
                Fx.sound("entity.shulker_bullet.hurt", 0.3, 1, en);
                Wrath.knock(en, Vec.between(en.getLocation(), p.getLocation()), 0.55);
            }
            for (Entity en : U.near(p.getLocation(), 2.5)) {
                if (!valid(p, en)) continue;
                U.absoluteDamage(en, p, 0.3);
                U.damage(en, 0.1, p);
                U.setInvulnerable(en, 2);
            }
            Vector v = Vec.between(p.getLocation(), Vec.behind(p.getLocation(), 6));
            Runnable puff = () -> {
                Location r = Vec.above(Vec.right(Vec.infront(p.getLocation(), 7), U.rnd(-2, 2)), U.rnd(0, 4));
                Fx.draw(0, Particle.CLOUD, r, v, 0.1, false);
                Fx.draw(0, Particle.CLOUD, Vec.infront(p.getLocation(), 2), null, 0.03, false);
            };
            puff.run();
            Sched.later(1, puff);
            return true;
        });
    }

    // ================================================================== Shockwave

    static void paralyze(Entity p, int t) {
        Color lb = Fx.color("light blue");
        Location[] l = {null};
        Sched.repeat(t, 3, i -> {
            if (i > 0) back(p, l);
            l[0] = p.getLocation();
            Fx.dust(3, lb, 1, Vec.above(p.getLocation(), 0.8), U.vec(0.2, 0.3, 0.2), 0, false);
            return true;
        }, () -> back(p, l));
    }

    private static void back(Entity p, Location[] l) {
        Location now = p.getLocation();
        if (l[0] != null && now.getWorld() == l[0].getWorld() && now.distance(l[0]) <= 10) p.teleport(l[0]);
    }

    static void chainShock(Entity p, Player owner, List<Entity> except0, int max) {
        List<Entity> except = new ArrayList<>(except0);
        except.add(p);
        if (!(max < 1)) return;
        String chain = "-sky..chain::" + u(owner);
        Sched.later(8, () -> {
            int[] hit = {0};
            each(U.near(p.getLocation(), 10), 4, en -> {
                if (!(hit[0] < 2)) return false;
                if (except.contains(en)) return false;
                if (Vars.contains(chain, en)) return false;
                if (en.getWorld() != owner.getWorld() || !(en.getLocation().distance(owner.getLocation()) > 10)) return false;
                if (!valid(owner, en)) return false;
                hit[0]++;
                except.add(en);
                Vars.listAdd(chain, en);
                U.damage(en, 2.5, DamageType.LIGHTNING_BOLT);
                if (U.health(en) > 2) U.absoluteDamage(en, owner, 1.5);
                if (U.chance(75)) paralyze(en, 6);
                Shapes.lightningTo(Vec.above(p.getLocation(), 1), Vec.above(en.getLocation(), 1), 15);
                chainShock(en, owner, except, max + 1);
                Fx.sound("entity.firework_rocket.twinkle", 2, 1.25, en);
                return true;
            });
        });
    }

    public static void shockwave(Player p) {
        if (!isAuth(p) || !D.skill(p, "sky.path.lightning")) return;
        if (!D.elixirGt(p, 19) || !cdLe(p, 3, 0)) return;
        int n = 0;
        for (Entity en : U.near(p.getLocation(), 10)) if (valid(p, en)) n++;
        if (!(n > 0)) return;
        Fx.sound("item.trident.thunder", 1, 1.1, p);
        setCd(p, 3, 16);
        Vars.deleteList("-sky..chain::" + u(p));
        D.takeElixir(p, 20);
        Fx.sound("entity.firework_rocket.twinkle", 2, 1.25, p);
        Shapes.coloredRing(p.getLocation(), Fx.color("light blue"), 1, 2);
        Shapes.particleRing(p.getLocation(), Particle.BUBBLE, 1, 5, 1);
        each(U.near(p.getLocation(), 10), 2, en -> {
            if (!valid(p, en)) return false;
            U.damage(en, 4.5, DamageType.LIGHTNING_BOLT);
            U.absoluteDamage(en, p, 3);
            if (U.chance(90)) paralyze(en, 8);
            Shapes.lightningTo(Vec.above(p.getLocation(), 1), Vec.above(en.getLocation(), 1), 15);
            chainShock(en, p, List.of(p), 0);
            Fx.sound("entity.firework_rocket.twinkle", 2, 1.25, en);
            return true;
        });
    }

    // ================================================================== Billow

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Vars.set("-sky..billow::" + u(e.getPlayer()), 0);
        Vars.set("-sky..cancel::" + u(e.getPlayer()), false);
    }

    public static void billow(Player p) {
        if (!isAuth(p) || !D.skill(p, "sky.skill.billow")) return;
        if (!D.elixirGt(p, 9)) return;
        String uu = u(p), b = "-sky..billow::" + uu, cancel = "-sky..cancel::" + uu, cancel1 = "-sky..cancel1::" + uu;
        if (!Vars.gt(b, 0)) return;
        if (solidBelow(p, 0.22)) return;
        if (Vars.isTrue(cancel)) return;
        Vars.set(cancel, true);
        if (!Boolean.FALSE.equals(Vars.get(cancel1))) Vars.set(cancel1, true);
        else Vars.delete(cancel1);
        Sched.later(8, () -> Vars.set(cancel, false));
        if (D.skill(p, "sky.skill.windpreservation")) {
            if (p.getLocation().getY() > 60) {
                if (!Vars.isTrue(cancel1)) D.takeElixir(p, 10);
                else if (Vars.gt(b, 2)) D.takeElixir(p, 10);
            } else D.takeElixir(p, 10);
        } else D.takeElixir(p, 10);
        Vars.sub(b, 1);
        if (D.skill(p, "sky.skill.windmanipulation")) U.potion(p, PotionEffectType.SPEED, 2, 80, true, true);
        if (p.getLocation().getBlock().getType() == Material.WATER) return;
        boolean wc = windCharged(p);
        Vector vel = p.getVelocity();
        if (vel.getY() < 0.8) {
            vel.setY(0.8);
            if (wc) vel.setY(vel.getY() + 0.1);
        } else {
            if (wc) vel.setY(vel.getY() + 0.1);
            vel.setY(vel.getY() + 0.5);
        }
        if (vel.getX() < 1.5 && vel.getX() > -1.5) {
            vel.setX(vel.getX() * 1.75);
            if (wc) vel.setX(vel.getX() * 1.1);
        }
        if (vel.getZ() < 1.5 && vel.getZ() > -1.5) {
            vel.setZ(vel.getZ() * 1.75);
            if (wc) vel.setZ(vel.getZ() * 1.1);
        }
        p.setVelocity(vel);
        Vector fwd = p.getLocation().getDirection(), back = fwd.clone().multiply(-1);
        if (p.getVelocity().getX() == 0) {
            U.push(p, back, 0.05);
            if (wc) U.push(p, back, 0.05);
        } else {
            U.push(p, fwd, 0.15);
            if (wc) U.push(p, fwd, 0.05);
        }
        if (p.getVelocity().getZ() == 0) {
            U.push(p, back, 0.1);
            if (wc) U.push(p, back, 0.05);
        } else {
            U.push(p, fwd, 0.15);
            if (wc) U.push(p, fwd, 0.1);
        }
        Fx.draw(12, Particle.CLOUD, p.getLocation(), U.vec(0.25, 0.05, 0.25), 0, false);
        Fx.sound("block.sand.break", 0.7, 0.9, p);
    }

    // ================================================================== Strafe

    public static void strafe(Player p) {
        if (!isAuth(p) || !D.skill(p, "sky.skill.strafe")) return;
        if (!D.elixirGt(p, 11)) return;
        if (!(strafeLeft(p) <= 0)) return;
        Vars.set("-sky..strafe::" + u(p), System.currentTimeMillis());
        setCd(p, 2, 7);
        D.takeElixir(p, 12);
        if (D.skill(p, "sky.skill.windmanipulation")) U.potion(p, PotionEffectType.SPEED, 2, 80, true, true);
        Fx.sound("entity.shulker_bullet.hit", 0.2, 1.2, p);
        Fx.sound("block.sand.break", 1, 0.9, p);
        var in = p.getCurrentInput();
        int fw = 0, rt = 0;
        if (in.isForward()) fw++;
        if (in.isBackward()) fw--;
        if (in.isRight()) rt++;
        if (in.isLeft()) rt--;
        Vector v = null;
        if (fw * fw + rt * rt == 0) {
            if (in.isSneak()) v = new Vector(0, -1, 0);
            else if (in.isJump()) v = new Vector(0, 1, 0);
            else fw = 1;
        }
        if (v == null) {
            double yaw = Math.toRadians(p.getLocation().getYaw());
            double x = (-1 * Math.sin(yaw) * fw) + (-1 * Math.cos(yaw) * rt);
            double z = (Math.cos(yaw) * fw) + (-1 * Math.sin(yaw) * rt);
            v = new Vector(x, 0, z);
        }
        Vec.setLength(v, 1);
        U.push(p, v, 1.15);
        Fx.draw(7, Particle.CLOUD, p.getLocation(), null, 0.1, false);
        U.potion(p, PotionEffectType.SLOW_FALLING, 1, 6);
        Sched.repeat(60, 1, i -> {
            if (!U.alive(p)) return false;
            if (i + 1 > 2 && solidBelow(p, 0.1)) return false;
            Fx.dust(1, Color.WHITE, 1, p.getLocation(), null, 0, false);
            return true;
        });
    }

    public static void menu(Player p, int page) { SkyMenu.menu(p, page); }
}
