package dev.authoritysmp.auth;

import com.destroystokyo.paper.profile.PlayerProfile;
import dev.authoritysmp.core.*;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;

/**
 * Corruption's two paths: the Path of Rot (Festering Wounds, Carrion Feast, Blight Bloom, Grave Tendrils) and the
 * Path of Deceit (Two Faces, Whispering Doubt, Mirror Self, Stolen Step), plus the one-time refund of the skills that
 * moved into the paths.
 */
public final class CorruptionPaths implements Listener {
    static final String ROT = CorruptionMenu.ROT, DECEIT = CorruptionMenu.DECEIT;

    static String u(Entity e) { return D.u(e); }

    static boolean rot(Entity p) { return D.isAuth(p, 5) && D.skill(p, ROT); }

    static boolean deceit(Entity p) { return D.isAuth(p, 5) && D.skill(p, DECEIT); }

    static boolean cdReady(Player p, int slot) { return Vars.le(D.cdKey(p, 5, slot), 0); }

    static void setCd(Player p, int slot, double s) { Vars.set(D.cdKey(p, 5, slot), s); }

    static final Color ROT_DARK = Fx.rgb(62, 78, 30), ROT_LIGHT = Fx.rgb(130, 160, 60), BLIGHT = Fx.rgb(96, 40, 110),
            DECEIT_C = Fx.rgb(142, 122, 168), SHADOW = Fx.rgb(40, 28, 56);

    // ================================================================== Path of Rot: passives

    /** who of Rot hurt this entity last, and when (for Festering Wounds and Carrion Feast) */
    static final Map<UUID, Object[]> HURT_BY = new HashMap<>();

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void rotMark(EntityDamageByEntityEvent e) {
        Entity a = dev.authoritysmp.Core.attacker(e);
        if (a instanceof Player p && rot(p) && e.getEntity() instanceof LivingEntity v && v != p)
            HURT_BY.put(v.getUniqueId(), new Object[]{p.getUniqueId(), System.currentTimeMillis()});
    }

    static Player rotOwner(Entity v, long within) {
        Object[] o = HURT_BY.get(v.getUniqueId());
        if (o == null || System.currentTimeMillis() - (Long) o[1] > within) return null;
        Player p = Bukkit.getPlayer((UUID) o[0]);
        return p != null && rot(p) ? p : null;
    }

    /** Festering Wounds: milk can't wash away the poison and wither you put on someone */
    @EventHandler(ignoreCancelled = true)
    public void noMilk(EntityPotionEffectEvent e) {
        if (e.getCause() != EntityPotionEffectEvent.Cause.MILK) return;
        PotionEffectType t = e.getModifiedType();
        if (t != PotionEffectType.POISON && t != PotionEffectType.WITHER) return;
        if (rotOwner(e.getEntity(), 15000) != null) e.setCancelled(true);
    }

    /** Festering Wounds: every 2 seconds, poison and wither you put on someone may jump to an enemy next to them */
    static void spreadTick() {
        for (Map.Entry<UUID, Object[]> en : new ArrayList<>(HURT_BY.entrySet())) {
            if (System.currentTimeMillis() - (Long) en.getValue()[1] > 15000) { HURT_BY.remove(en.getKey()); continue; }
            Entity v = Bukkit.getEntity(en.getKey());
            if (!(v instanceof LivingEntity lv) || !U.alive(v)) continue;
            Player p = rotOwner(v, 15000);
            if (p == null) continue;
            for (PotionEffectType t : new PotionEffectType[]{PotionEffectType.POISON, PotionEffectType.WITHER}) {
                PotionEffect pe = lv.getPotionEffect(t);
                if (pe == null || !U.chance(45)) continue;
                for (Entity o : U.near(v.getLocation(), 3)) {
                    if (o == v || !(o instanceof LivingEntity lo) || !Life.valid(p, o) || lo.hasPotionEffect(t)) continue;
                    lo.addPotionEffect(new PotionEffect(t, Math.min(pe.getDuration(), 80), pe.getAmplifier()));
                    HURT_BY.put(o.getUniqueId(), new Object[]{p.getUniqueId(), System.currentTimeMillis()});
                    Location a = v.getLocation().add(0, 1, 0), b = o.getLocation().add(0, 1, 0);
                    Vector d = b.toVector().subtract(a.toVector());
                    for (int i = 0; i <= 6; i++) Fx.dust(1, t == PotionEffectType.POISON ? ROT_LIGHT : BLIGHT, 0.8, a.clone().add(d.clone().multiply(i / 6.0)), null, 0, false);
                    Fx.sound("block.sculk_vein.place", 0.6, 0.7, o);
                    break;
                }
            }
        }
    }

    /** Carrion Feast: an enemy you hurt dies near you: heal 2 hearts and regain 10 elixir */
    @EventHandler
    public void feast(EntityDeathEvent e) {
        LivingEntity v = e.getEntity();
        Player p = rotOwner(v, 10000);
        HURT_BY.remove(v.getUniqueId());
        if (p == null || !p.getWorld().equals(v.getWorld()) || p.getLocation().distance(v.getLocation()) > 16) return;
        U.heal(p, Math.min(2, U.maxHealth(p) - U.health(p)));
        Double max = D.maxElixir(p);
        double room = max == null ? 10 : Math.max(0, max - Vars.num("elixir::" + u(p), 0));
        D.addElixir(p, Math.min(10, room));
        Fx.sound("entity.zombie.infect", 0.6, 0.6, p);
        Fx.sound("entity.generic.eat", 0.8, 0.7, p);
        Location a = v.getLocation().add(0, 1, 0), b = p.getLocation().add(0, 1, 0);
        Vector d = b.toVector().subtract(a.toVector());
        for (int i = 0; i <= 10; i++) Fx.dust(2, i % 2 == 0 ? ROT_DARK : BLIGHT, 1, a.clone().add(d.clone().multiply(i / 10.0)), U.vec(0.1, 0.1, 0.1), 0, false);
        Fx.dust(10, ROT_LIGHT, 1, b, U.vec(0.3, 0.4, 0.3), 0, false);
    }

    // ================================================================== Path of Rot: Blight Bloom (technique 5)

    public static void blightBloom(Player p) {
        if (!rot(p) || !D.skill(p, "corruption.skill.blightbloom")) return;
        if (!D.elixirGt(p, 29) || !cdReady(p, 5)) return;
        Block b = p.getTargetBlockExact(12);
        Location c;
        if (b != null) c = b.getLocation().add(0.5, 1, 0.5);
        else {
            c = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(5));
            for (int i = 0; i < 6 && !c.getBlock().getRelative(0, -1, 0).getType().isSolid(); i++) c.add(0, -1, 0);
        }
        setCd(p, 5, 45);
        D.takeElixir(p, 30);
        Fx.sound("block.big_dripleaf.place", 1, 0.5, c);
        Fx.sound("entity.zombie_villager.converted", 0.6, 0.6, c);
        Fx.sound("block.sculk_shrieker.place", 1, 0.6, c);
        ItemDisplay flower = Disp.item(c.clone().add(0, 0.45, 0), new ItemStack(Material.WITHER_ROSE), 1.1, 1.1, 1.1, Display.Billboard.VERTICAL, null, null, 2);
        Fx.draw(20, Particle.BLOCK, c, U.vec(0.4, 0.1, 0.4), 0, Material.ROOTED_DIRT.createBlockData(), false);
        Sched.repeat(40, 5, i -> {
            double r = 2 + 3 * Math.min(1, i / 24.0);
            // the cloud: heavy rot-green and blight-purple haze, thickest at the bottom
            for (int k = 0; k < 10; k++) {
                double ang = U.rnd(0, Math.PI * 2), dd = Math.sqrt(U.rnd(0, 1)) * r;
                Location at = c.clone().add(Math.cos(ang) * dd, U.rnd(0, 1.6) * (1 - dd / (r + 0.5)) + 0.1, Math.sin(ang) * dd);
                Fx.dust(1, U.chance(65) ? ROT_DARK : BLIGHT, U.rnd(1.4, 2.4), at, null, 0, true);
            }
            if (i % 2 == 0) Fx.draw(2, Particle.SPORE_BLOSSOM_AIR, c.clone().add(0, 1, 0), U.vec(r * 0.5, 0.5, r * 0.5), 0, false);
            Fx.dust(3, ROT_LIGHT, 0.8, c.clone().add(0, 0.9, 0), U.vec(0.15, 0.2, 0.15), 0, false);
            if (i % 6 == 0) Fx.sound("block.sculk_vein.place", 0.5, 0.5, c);
            if (flower != null && flower.isValid()) {
                Location fl = flower.getLocation();
                fl.setYaw((float) (i * 9));
                flower.teleport(fl);
            }
            if (i % 4 == 0) {
                for (Entity en : U.near(c, r)) {
                    if (Math.abs(en.getLocation().getY() - c.getY()) > 2.5) continue;
                    if (en instanceof Endermite m && u(p).equals(Vars.str("-ability..parasiteowner::" + u(m)))) {
                        // your parasites thrive in it
                        U.potion(m, PotionEffectType.SPEED, 2, 40);
                        U.potion(m, PotionEffectType.STRENGTH, 1, 40);
                        continue;
                    }
                    if (!Life.valid(p, en) || !(en instanceof LivingEntity)) continue;
                    U.potion(en, PotionEffectType.POISON, 2, 60);
                    U.potion(en, PotionEffectType.WITHER, 1, 60);
                    U.absoluteDamage(en, p, 0.3);
                    HURT_BY.put(en.getUniqueId(), new Object[]{p.getUniqueId(), System.currentTimeMillis()});
                }
            }
            return true;
        }, () -> {
            Disp.kill(flower);
            Fx.sound("block.big_dripleaf.break", 1, 0.5, c);
            Fx.dust(25, ROT_DARK, 2, c.clone().add(0, 0.6, 0), U.vec(1.2, 0.4, 1.2), 0, true);
        });
    }

    // ================================================================== Path of Rot: Blight Bloom (an extension: cursed flowers)

    /** a flower's curse: the effect, its level, the colour of its cloud */
    record Curse(PotionEffectType type, int tier, Color color, String special) {}

    static final Map<Material, Curse> CURSES = new HashMap<>();
    static void curse(String material, PotionEffectType t, int tier, Color c) { curse(material, t, tier, c, null); }
    static void curse(String material, PotionEffectType t, int tier, Color c, String special) {
        Material m = Material.matchMaterial(material);
        if (m != null) CURSES.put(m, new Curse(t, tier, c, special));
    }
    static {
        curse("DANDELION", PotionEffectType.HUNGER, 2, Fx.rgb(240, 210, 40));
        curse("POPPY", PotionEffectType.WEAKNESS, 1, Fx.rgb(200, 30, 30));
        curse("BLUE_ORCHID", PotionEffectType.SLOWNESS, 2, Fx.rgb(40, 160, 230));
        curse("ALLIUM", PotionEffectType.LEVITATION, 1, Fx.rgb(180, 90, 220));
        curse("AZURE_BLUET", PotionEffectType.BLINDNESS, 1, Fx.rgb(220, 230, 240));
        curse("RED_TULIP", PotionEffectType.WITHER, 1, Fx.rgb(190, 30, 40));
        curse("ORANGE_TULIP", null, 0, Fx.rgb(240, 120, 30), "fire");
        curse("WHITE_TULIP", PotionEffectType.GLOWING, 1, Fx.rgb(235, 235, 235));
        curse("PINK_TULIP", PotionEffectType.NAUSEA, 1, Fx.rgb(240, 150, 190));
        curse("OXEYE_DAISY", PotionEffectType.MINING_FATIGUE, 2, Fx.rgb(240, 240, 200));
        curse("CORNFLOWER", PotionEffectType.DARKNESS, 1, Fx.rgb(60, 80, 200));
        curse("LILY_OF_THE_VALLEY", PotionEffectType.POISON, 2, Fx.rgb(200, 240, 200));
        curse("WITHER_ROSE", PotionEffectType.WITHER, 2, Fx.rgb(40, 30, 30));
        curse("TORCHFLOWER", PotionEffectType.GLOWING, 1, Fx.rgb(255, 150, 40), "fire");
        curse("SUNFLOWER", PotionEffectType.HUNGER, 3, Fx.rgb(250, 200, 30));
        curse("LILAC", PotionEffectType.NAUSEA, 1, Fx.rgb(200, 150, 210));
        curse("ROSE_BUSH", PotionEffectType.WEAKNESS, 2, Fx.rgb(210, 40, 50));
        curse("PEONY", PotionEffectType.SLOWNESS, 1, Fx.rgb(235, 170, 210));
        curse("PITCHER_PLANT", PotionEffectType.OOZING, 1, Fx.rgb(90, 160, 170));
        curse("PINK_PETALS", PotionEffectType.WEAVING, 1, Fx.rgb(250, 180, 210));
        curse("WILDFLOWERS", PotionEffectType.INFESTED, 1, Fx.rgb(240, 220, 120));
        curse("SPORE_BLOSSOM", PotionEffectType.POISON, 1, Fx.rgb(220, 90, 170));
        curse("OPEN_EYEBLOSSOM", PotionEffectType.UNLUCK, 1, Fx.rgb(240, 150, 40));
        curse("CLOSED_EYEBLOSSOM", PotionEffectType.BLINDNESS, 1, Fx.rgb(110, 110, 120));
        curse("CACTUS_FLOWER", null, 0, Fx.rgb(240, 120, 180), "thorns");
    }

    @EventHandler(ignoreCancelled = true)
    public void plantCurse(org.bukkit.event.block.BlockPlaceEvent e) {
        Player p = e.getPlayer();
        Block b = e.getBlockPlaced();
        Curse c = CURSES.get(b.getType());
        if (c == null || !rot(p) || !D.skill(p, "corruption.skill.blightbloom") || !D.enabled(p, "corruption.blightbloom")) return;
        if (!D.elixirGt(p, 9) || !cdReady(p, 5)) return;
        setCd(p, 5, 2);
        D.takeElixir(p, 10);
        Material kind = b.getType();
        Location cl = b.getLocation().add(0.5, 0.3, 0.5);
        Fx.sound("block.sculk_vein.place", 1, 0.6, cl);
        Fx.sound("entity.zombie_villager.converted", 0.4, 1.4, cl);
        Fx.draw(12, Particle.BLOCK, cl, U.vec(0.3, 0.2, 0.3), 0, Material.ROOTED_DIRT.createBlockData(), false);
        Sched.repeat(40, 5, i -> {
            if (b.getType() != kind) return false;
            double r = 3;
            // the cloud: the flower's colour, rotting into dark green at the edges
            for (int k = 0; k < 6; k++) {
                double ang = U.rnd(0, Math.PI * 2), dd = Math.sqrt(U.rnd(0, 1)) * r;
                Location at = cl.clone().add(Math.cos(ang) * dd, U.rnd(0, 1.4) * (1 - dd / (r + 0.5)), Math.sin(ang) * dd);
                Fx.dust(1, U.chance(55) ? c.color : ROT_DARK, U.rnd(1.2, 2.0), at, null, 0, true);
            }
            Fx.dust(2, c.color, 0.8, cl.clone().add(0, 0.5, 0), U.vec(0.1, 0.2, 0.1), 0, false);
            if (i % 2 == 0) {
                for (Entity en : U.near(cl, r)) {
                    if (Math.abs(en.getLocation().getY() - cl.getY()) > 2.5) continue;
                    if (en instanceof Endermite m && u(p).equals(Vars.str("-ability..parasiteowner::" + u(m)))) {
                        U.potion(m, PotionEffectType.SPEED, 2, 40);
                        U.potion(m, PotionEffectType.STRENGTH, 1, 40);
                        continue;
                    }
                    if (!Life.valid(p, en) || !(en instanceof LivingEntity)) continue;
                    if (c.type != null) U.potion(en, c.type, c.tier, c.type == PotionEffectType.LEVITATION ? 15 : 50);
                    if ("fire".equals(c.special)) en.setFireTicks(Math.max(en.getFireTicks(), 50));
                    if ("thorns".equals(c.special)) U.damage(en, 1, p);
                    HURT_BY.put(en.getUniqueId(), new Object[]{p.getUniqueId(), System.currentTimeMillis()});
                }
            }
            if (i % 8 == 0) Fx.sound("block.sculk_vein.place", 0.4, 0.5, cl);
            return true;
        }, () -> {
            if (b.getType() != kind) return;
            // it rots away
            Block up = b.getRelative(0, 1, 0);
            if (up.getType() == kind) up.setType(Material.AIR);
            b.setType(Material.AIR);
            Fx.dust(15, ROT_DARK, 1.6, cl.clone().add(0, 0.4, 0), U.vec(0.4, 0.3, 0.4), 0, false);
            Fx.draw(8, Particle.BLOCK, cl, U.vec(0.3, 0.2, 0.3), 0, Material.ROOTED_DIRT.createBlockData(), false);
            Fx.sound("block.big_dripleaf.break", 0.8, 0.6, cl);
        });
    }

    // ================================================================== Path of Rot: Grave Tendrils (technique 6)

    public static void graveTendrils(Player p) {
        if (!rot(p) || !D.skill(p, "corruption.skill.gravetendrils")) return;
        if (!D.elixirGt(p, 24) || !cdReady(p, 6)) return;
        setCd(p, 6, 25);
        D.takeElixir(p, 25);
        Vector dir = p.getLocation().getDirection().setY(0);
        if (dir.lengthSquared() < 1e-4) dir = new Vector(0, 0, 1);
        dir.normalize();
        Location start = p.getLocation();
        Fx.sound("entity.warden.dig", 0.8, 1.4, p);
        Fx.sound("block.rooted_dirt.break", 1, 0.6, p);
        Set<UUID> hit = new HashSet<>();
        boolean allies = D.skill(p, "corruption.skill.evilfriend");
        final Vector d = dir;
        Sched.repeat(14, 1, i -> {
            Location at = start.clone().add(d.clone().multiply(i + 0.5));
            // stick to the ground
            for (int k = 0; k < 4 && !at.getBlock().getRelative(0, -1, 0).getType().isSolid(); k++) at.add(0, -1, 0);
            for (int k = 0; k < 3 && at.getBlock().getType().isSolid(); k++) at.add(0, 1, 0);
            Fx.draw(14, Particle.BLOCK, at, U.vec(0.4, 0.3, 0.4), 0, Material.ROOTED_DIRT.createBlockData(), false);
            Fx.draw(6, Particle.BLOCK, at.clone().add(0, 0.5, 0), U.vec(0.2, 0.6, 0.2), 0, Material.MANGROVE_ROOTS.createBlockData(), false);
            for (int k = 0; k < 4; k++) Fx.dust(1, k % 2 == 0 ? ROT_DARK : SHADOW, 1.2, at.clone().add(U.rnd(-0.3, 0.3), U.rnd(0, 1.4), U.rnd(-0.3, 0.3)), null, 0, false);
            if (i % 2 == 0) Fx.sound("block.mangrove_roots.break", 0.8, 0.6, at);
            for (Entity en : U.near(at, 1.7)) {
                if (en == p || !hit.add(en.getUniqueId()) || !(en instanceof LivingEntity)) continue;
                if (allies && Corruption.undead(en.getType())) {
                    U.potion(en, PotionEffectType.STRENGTH, 2, 200);
                    U.potion(en, PotionEffectType.SPEED, 1, 200);
                    Fx.dust(8, BLIGHT, 1, en.getLocation().add(0, 1, 0), U.vec(0.3, 0.5, 0.3), 0, false);
                    continue;
                }
                if (!Life.valid(p, en)) continue;
                U.damage(en, 2, p);
                U.potion(en, PotionEffectType.SLOWNESS, 3, 60);
                en.setVelocity(en.getVelocity().setX(0).setZ(0).setY(-0.9));
                HURT_BY.put(en.getUniqueId(), new Object[]{p.getUniqueId(), System.currentTimeMillis()});
                Fx.sound("entity.zombie.attack_wooden_door", 0.5, 0.6, en);
            }
            return true;
        });
    }

    // ================================================================== Path of Deceit: passives

    /** Two Faces: a hit that drops you below 30%: vanish and leave a decoy (once a minute) */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void twoFaces(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p) || !deceit(p)) return;
        double after = p.getHealth() - e.getFinalDamage();
        if (after <= 0 || after > p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue() * 0.3) return;
        if (Vars.num("-corruption.twofaces::" + u(p), 0) > System.currentTimeMillis()) return;
        Vars.set("-corruption.twofaces::" + u(p), (double) (System.currentTimeMillis() + 60000));
        Entity a = dev.authoritysmp.Core.attacker(e);
        Sched.later(1, () -> {
            if (!p.isOnline() || p.isDead()) return;
            Location at = p.getLocation();
            Mannequin m = copy(p, at);
            Vector away = a == null ? at.getDirection().setY(0) : at.toVector().subtract(a.getLocation().toVector()).setY(0);
            if (away.lengthSquared() < 1e-4) away = new Vector(1, 0, 0);
            Vector run = away.normalize().multiply(0.32);
            Fx.draw(20, Particle.LARGE_SMOKE, at.clone().add(0, 1, 0), U.vec(0.3, 0.5, 0.3), 0.02, false);
            Fx.sound("entity.illusioner.mirror_move", 1, 0.8, at);
            Corruption.hideFromAll(p);
            U.potion(p, PotionEffectType.SPEED, 2, 50);
            Sched.repeat(30, 2, i -> {
                if (m == null || !m.isValid()) return false;
                Location ml = m.getLocation().add(run);
                ml.setYaw(at.getYaw());
                if (!ml.getBlock().getType().isSolid()) m.teleport(ml);
                return true;
            }, () -> {
                if (m != null && m.isValid()) {
                    Fx.draw(25, Particle.LARGE_SMOKE, m.getLocation().add(0, 1, 0), U.vec(0.3, 0.5, 0.3), 0.02, false);
                    Fx.sound("entity.illusioner.cast_spell", 1, 1.4, m.getLocation());
                    m.remove();
                }
                if (p.isOnline()) Corruption.revealToAll(p);
            });
        });
    }

    /** Whispering Doubt: every 3 seconds, an enemy near a Deceit player may hear whispers and lose their sight a moment */
    static void doubtTick() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!deceit(p) || p.getGameMode() == GameMode.SPECTATOR) continue;
            for (Player o : U.nearPlayers(p.getLocation(), 8)) {
                if (o == p || !Life.valid(p, o) || !U.chance(25)) continue;
                o.playSound(o.getLocation().add(U.rnd(-2, 2), 0, U.rnd(-2, 2)), Sound.AMBIENT_CAVE, SoundCategory.HOSTILE, 0.6f, (float) U.rnd(0.6, 1.2));
                o.playSound(o.getLocation(), Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, SoundCategory.HOSTILE, 0.3f, 1.6f);
                o.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 30, 0, false, false, false));
            }
        }
    }

    // ================================================================== Path of Deceit: Mirror Self (technique 7)

    /** copies of each player: hitting one breaks it, hitting the player breaks all */
    static final Map<UUID, List<Mannequin>> COPIES = new HashMap<>();
    static final Map<UUID, UUID> COPY_OF = new HashMap<>();
    static final Map<UUID, Integer> SIDE = new HashMap<>();

    /** a stand-in that looks exactly like p (skin, armour, held items) */
    static Mannequin copy(Player p, Location at) {
        Mannequin m;
        try {
            m = at.getWorld().spawn(at, Mannequin.class);
        } catch (Throwable t) {
            dev.authoritysmp.AuthorityPlugin.get().getLogger().warning("Corruption copy: couldn't spawn a mannequin: " + t);
            return null;
        }
        // each part on its own, so one that fails doesn't stop the rest
        try { m.setProfile(ResolvableProfile.resolvableProfile(p.getPlayerProfile())); } catch (Throwable t) { warn("skin", t); }
        try { m.customName(Component.text(p.getName())); m.setCustomNameVisible(true); } catch (Throwable t) { warn("name", t); }
        try { m.setDescription(Component.empty()); } catch (Throwable t) { warn("description", t); }
        try { m.setImmovable(true); } catch (Throwable t) { warn("immovable", t); }
        try { m.setPersistent(false); m.setInvulnerable(false); } catch (Throwable t) { warn("persistent", t); }
        try {
            var eq = m.getEquipment();
            var pe = p.getEquipment();
            for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HAND, EquipmentSlot.OFF_HAND}) {
                ItemStack it = pe.getItem(s);
                eq.setItem(s, it == null ? null : it.clone());
                eq.setDropChance(s, 0);
            }
        } catch (Throwable t) { warn("equipment", t); }
        return m;
    }

    static final Set<String> WARNED = new HashSet<>();
    static void warn(String what, Throwable t) {
        if (WARNED.add(what)) dev.authoritysmp.AuthorityPlugin.get().getLogger().warning("Corruption copy: " + what + " failed: " + t);
    }

    public static void mirrorSelf(Player p) {
        if (!deceit(p) || !D.skill(p, "corruption.skill.mirrorself")) return;
        if (!D.elixirGt(p, 34) || !cdReady(p, 7)) return;
        setCd(p, 7, 40);
        D.takeElixir(p, 35);
        breakCopies(p, false);
        List<Mannequin> list = new ArrayList<>();
        for (int side : new int[]{-1, 1}) {
            Location at = offset(p, side);
            Mannequin m = copy(p, at);
            if (m == null) continue;
            list.add(m);
            SIDE.put(m.getUniqueId(), side);
            COPY_OF.put(m.getUniqueId(), p.getUniqueId());
            Fx.draw(15, Particle.LARGE_SMOKE, at.clone().add(0, 1, 0), U.vec(0.2, 0.5, 0.2), 0.02, false);
        }
        if (list.isEmpty()) Txt.send(p, "&cYour copies couldn't form (the server log says why).");
        COPIES.put(p.getUniqueId(), list);
        Fx.sound("entity.illusioner.mirror_move", 1, 1, p);
        Fx.sound("entity.illusioner.cast_spell", 1, 0.8, p);
        Sched.repeat(200, 1, i -> {
            List<Mannequin> l = COPIES.get(p.getUniqueId());
            if (l != list || !p.isOnline() || p.isDead()) return false;
            l.removeIf(m -> !m.isValid());
            if (l.isEmpty()) return false;
            for (int k = 0; k < l.size(); k++) {
                Mannequin m = l.get(k);
                Location to = offset(p, SIDE.getOrDefault(m.getUniqueId(), 1));
                m.teleport(to);
                m.setSneaking(p.isSneaking());
                if (i % 10 == 0) Fx.dust(1, SHADOW, 0.9, to.clone().add(0, 0.1, 0), U.vec(0.2, 0, 0.2), 0, false);
            }
            return true;
        }, () -> {
            if (COPIES.get(p.getUniqueId()) == list) breakCopies(p, true);
        });
    }

    /** the copy stands 2 blocks to one side of you, facing the same way */
    static Location offset(Player p, int side) {
        Location l = p.getLocation();
        Vector right = new Vector(-Math.cos(Math.toRadians(l.getYaw())), 0, -Math.sin(Math.toRadians(l.getYaw()))).multiply(-2.2 * side);
        Location at = l.clone().add(right);
        at.setYaw(l.getYaw());
        at.setPitch(l.getPitch());
        return at;
    }

    static void breakCopies(Player p, boolean sound) {
        List<Mannequin> l = COPIES.remove(p.getUniqueId());
        if (l == null) return;
        for (Mannequin m : l) {
            COPY_OF.remove(m.getUniqueId());
            SIDE.remove(m.getUniqueId());
            if (!m.isValid()) continue;
            Fx.draw(20, Particle.LARGE_SMOKE, m.getLocation().add(0, 1, 0), U.vec(0.3, 0.5, 0.3), 0.02, false);
            Fx.dust(10, DECEIT_C, 1, m.getLocation().add(0, 1, 0), U.vec(0.3, 0.5, 0.3), 0, false);
            if (sound) Fx.sound("entity.illusioner.cast_spell", 0.8, 1.4, m.getLocation());
            m.remove();
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void hitCopy(EntityDamageEvent e) {
        Entity v = e.getEntity();
        if (v instanceof Mannequin m && COPY_OF.containsKey(m.getUniqueId())) {
            e.setCancelled(true);
            if (!(e instanceof EntityDamageByEntityEvent)) return;
            UUID owner = COPY_OF.remove(m.getUniqueId());
            List<Mannequin> l = COPIES.get(owner);
            if (l != null) l.remove(m);
            Fx.draw(20, Particle.LARGE_SMOKE, m.getLocation().add(0, 1, 0), U.vec(0.3, 0.5, 0.3), 0.02, false);
            Fx.sound("entity.illusioner.mirror_move", 1, 1.5, m.getLocation());
            m.remove();
            return;
        }
        if (v instanceof Player p && e instanceof EntityDamageByEntityEvent && COPIES.containsKey(p.getUniqueId())) breakCopies(p, true);
    }

    // ================================================================== Path of Deceit: Stolen Step (technique 8)

    static final Map<UUID, Object[]> MARK = new HashMap<>();

    public static void stolenStep(Player p) {
        if (!deceit(p) || !D.skill(p, "corruption.skill.stolenstep")) return;
        Object[] mk = MARK.get(p.getUniqueId());
        if (mk != null && System.currentTimeMillis() - (Long) mk[1] < 6000) {
            Entity t = Bukkit.getEntity((UUID) mk[0]);
            MARK.remove(p.getUniqueId());
            if (t == null || !U.alive(t) || !t.getWorld().equals(p.getWorld()) || t.getLocation().distance(p.getLocation()) > 40) {
                Txt.actionbar(p, "<##8E7AA8>Your mark slipped away.");
                return;
            }
            Location a = p.getLocation(), b = t.getLocation();
            Vector va = p.getVelocity(), vb = t.getVelocity();
            Location na = b.clone(), nb = a.clone();
            na.setYaw(a.getYaw()); na.setPitch(a.getPitch());
            nb.setYaw(b.getYaw()); nb.setPitch(b.getPitch());
            for (Location l : new Location[]{a, b}) {
                Fx.draw(25, Particle.LARGE_SMOKE, l.clone().add(0, 1, 0), U.vec(0.3, 0.6, 0.3), 0.02, false);
                Fx.dust(15, DECEIT_C, 1.2, l.clone().add(0, 1, 0), U.vec(0.3, 0.6, 0.3), 0, false);
                Fx.sound("entity.enderman.teleport", 1, 0.6, l);
            }
            p.teleport(na);
            t.teleport(nb);
            p.setVelocity(va);
            t.setVelocity(vb);
            setCd(p, 8, 25);
            return;
        }
        if (!D.elixirGt(p, 24) || !cdReady(p, 8)) return;
        RayTraceResult r = p.getWorld().rayTraceEntities(p.getEyeLocation(), p.getEyeLocation().getDirection(), 25, 0.6,
                en -> en != p && en instanceof LivingEntity && Life.valid(p, en));
        if (r == null || r.getHitEntity() == null) {
            Txt.actionbar(p, "<##8E7AA8>Look at an enemy to mark them.");
            return;
        }
        Entity t = r.getHitEntity();
        D.takeElixir(p, 25);
        MARK.put(p.getUniqueId(), new Object[]{t.getUniqueId(), System.currentTimeMillis()});
        Fx.sound("entity.illusioner.prepare_mirror", 1, 1.3, p);
        Fx.soundTo("block.amethyst_block.resonate", 1, 0.6, p);
        Sched.repeat(30, 4, i -> {
            Object[] m = MARK.get(p.getUniqueId());
            if (m == null || !m[0].equals(t.getUniqueId()) || !U.alive(t)) return false;
            Location at = t.getLocation().add(0, t.getHeight() + 0.4, 0);
            Fx.dust(3, DECEIT_C, 1, at, U.vec(0.15, 0.05, 0.15), 0, false);
            Fx.dust(1, SHADOW, 1.4, at, null, 0, false);
            return true;
        }, () -> {
            Object[] m = MARK.get(p.getUniqueId());
            if (m != null && m[0].equals(t.getUniqueId())) {
                MARK.remove(p.getUniqueId());
                setCd(p, 8, 10);
            }
        });
    }

    // ================================================================== the move to paths: refund once

    static final String MIGRATED = "corruption.paths.refunded::";
    static final Map<String, Integer> MOVED = new LinkedHashMap<>();
    static {
        MOVED.put("corruption.skill.corrosion", 20);
        MOVED.put("corruption.skill.parasite", 30);
        MOVED.put("corruption.skill.subversion", 35);
        MOVED.put("corruption.skill.unveiled", 20);
        MOVED.put("corruption.skill.disguise", 45);
    }

    static void refund(Player p) {
        String u = u(p);
        if (Vars.isTrue(MIGRATED + u)) return;
        Vars.set(MIGRATED + u, true);
        int back = 0;
        for (Map.Entry<String, Integer> en : MOVED.entrySet()) {
            if (!D.skill(p, en.getKey())) continue;
            Vars.listRemove("skills::" + u, en.getKey());
            back += en.getValue();
        }
        for (int i = 1; i <= 4; i++) {
            String b = "boon.5." + i;
            if (D.skill(p, b)) { Vars.listRemove("skills::" + u, b); back += 10; }
        }
        if (back <= 0) return;
        Vars.add("points::" + u, back);
        if (D.isAuth(p, 5)) Vars.deleteList("technique::" + u);
        Txt.send(p, "<##A967BC>Corruption now has two paths: &aRot &7and <##8E7AA8>Deceit&7. Your Corruption skills were reset and &e" + back + "⌀ <##A967BC>refunded.");
    }

    /** Blight Bloom became an extension: switch it on for those who already had it, and drop it from their abilities */
    static void bloomToExtension(Player p) {
        String u = u(p);
        if (Vars.isTrue("corruption.bloomext::" + u)) return;
        Vars.set("corruption.bloomext::" + u, true);
        if (!D.skill(p, "corruption.skill.blightbloom")) return;
        Vars.listRemove("enabled::" + u, "corruption.blightbloom");
        Vars.listAdd("enabled::" + u, "corruption.blightbloom");
        for (int n = 1; n <= 2; n++) if (Vars.eq("technique::" + u + "::" + n, 5)) Vars.delete("technique::" + u + "::" + n);
    }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Sched.later(10, () -> { if (p.isOnline()) { refund(p); bloomToExtension(p); } });
    }

    public static void enable() {
        for (Player p : Bukkit.getOnlinePlayers()) { refund(p); bloomToExtension(p); }
        Sched.timer(40, 40, CorruptionPaths::spreadTick);
        Sched.timer(60, 60, CorruptionPaths::doubtTick);
    }

    public static void disable() {
        for (UUID u : new ArrayList<>(COPIES.keySet())) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) breakCopies(p, false);
        }
    }
}
