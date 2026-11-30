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
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;

/**
 * Corruption's two paths: the Path of Decay (Festering Wounds, Carrion Feast, Blight Bloom, Grave Tendrils) and the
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

    // Decay: Corruption's purple: a near-black plum, a vivid violet glow and a deep bruised purple
    static final Color ROT_DARK = Fx.rgb(42, 20, 54), ROT_LIGHT = Fx.rgb(176, 80, 220), BLIGHT = Fx.rgb(96, 28, 120),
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
        if (!D.elixirGt(p, 9)) return;
        D.takeElixir(p, 10);
        Material kind = b.getType();
        Location cl = b.getLocation().add(0.5, 0.3, 0.5);
        Fx.sound("block.sculk_vein.place", 1, 0.6, cl);
        Fx.sound("entity.zombie_villager.converted", 0.4, 1.4, cl);
        Fx.draw(12, Particle.BLOCK, cl, U.vec(0.3, 0.2, 0.3), 0, Material.ROOTED_DIRT.createBlockData(), false);
        // with the mod, the mod draws the smoke; the vanilla haze is only for those without it
        boolean mod = ModNet.visuals();
        if (mod) ModNet.decay(cl, c.color.asRGB(), 200);
        Sched.repeat(40, 5, i -> {
            if (b.getType() != kind) return false;
            double r = 3;
            // the cloud: the flower's colour, crumbling to ash at the edges
            for (int k = 0; k < (mod ? 0 : 6); k++) {
                double ang = U.rnd(0, Math.PI * 2), dd = Math.sqrt(U.rnd(0, 1)) * r;
                Location at = cl.clone().add(Math.cos(ang) * dd, U.rnd(0, 1.4) * (1 - dd / (r + 0.5)), Math.sin(ang) * dd);
                Fx.dust(1, U.chance(55) ? c.color : ROT_DARK, U.rnd(1.2, 2.0), at, null, 0, true);
            }
            if (!mod) Fx.dust(2, c.color, 0.8, cl.clone().add(0, 0.5, 0), U.vec(0.1, 0.2, 0.1), 0, false);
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

    // ================================================================== Path of Decay: Eye of Decay (technique 6)

    /** behind your back and above your head */
    static Location behind(Player p) {
        Location l = p.getLocation();
        double yaw = Math.toRadians(l.getYaw());
        return l.clone().add(Math.sin(yaw) * 2.4, 3.3, -Math.cos(yaw) * 2.4);
    }

    /**
     * where `to` (from the eye) falls on a player's screen: -1 off it, else 0 at the edge .. 1 dead centre. Taken as a
     * normal view (70° up and down, a wide screen), a little generous at the edges.
     */
    static double onScreen(Location eye, Vector to) {
        Vector t = to.clone().normalize();
        double yawTo = Math.toDegrees(Math.atan2(-t.getX(), t.getZ()));
        double pitchTo = Math.toDegrees(-Math.asin(Math.max(-1, Math.min(1, t.getY()))));
        double dy = Math.abs(((yawTo - eye.getYaw()) % 360 + 540) % 360 - 180), dp = Math.abs(pitchTo - eye.getPitch());
        double hx = 58, hy = 38;
        if (dy > hx || dp > hy) return -1;
        return 1 - Math.max(dy / hx, dp / hy);
    }

    public static void eyeOfDecay(Player p) {
        if (!rot(p) || !D.skill(p, "corruption.skill.eyeofdecay")) return;
        if (!D.elixirGt(p, 34) || !cdReady(p, 6)) return;
        setCd(p, 6, 45);
        D.takeElixir(p, 35);
        // it hangs behind and above you and follows you
        final Location c = behind(p);
        int life = 200;
        boolean mod = ModNet.visuals();
        if (mod) ModNet.eye(c, life, p);
        Fx.sound("entity.warden.emerge", 0.8, 1.4, c);
        Fx.sound("entity.elder_guardian.curse", 0.6, 0.6, c);
        Fx.sound("block.sculk_shrieker.shriek", 0.8, 0.5, c);
        Map<UUID, double[]> stare = new HashMap<>();
        Sched.repeat(life / 2, 2, i -> {
            if (!p.isOnline() || p.isDead()) return false;
            Location now = behind(p);
            c.setWorld(now.getWorld());
            c.setX(c.getX() + (now.getX() - c.getX()) * 0.5);
            c.setY(c.getY() + (now.getY() - c.getY()) * 0.5);
            c.setZ(c.getZ() + (now.getZ() - c.getZ()) * 0.5);
            if (!mod) {
                Fx.dust(6, BLIGHT, 2, c, U.vec(0.8, 0.5, 0.8), 0, true);
                Fx.dust(3, ROT_LIGHT, 1.2, c, U.vec(0.4, 0.3, 0.4), 0, true);
            }
            if (i % 20 == 0) Fx.sound("entity.warden.heartbeat", 1.5, 0.6, c);
            for (Player o : c.getWorld().getPlayers()) {
                // anyone but you and your trusted sees it (creative players too); only those you could hurt are slowed
                if (o == p || o.isDead() || o.getGameMode() == GameMode.SPECTATOR || D.trusted(p, o)) continue;
                boolean hurt = Life.valid(p, o);
                Location oe = o.getEyeLocation();
                Vector to = c.toVector().subtract(oe.toVector());
                double d = to.length();
                double[] s0 = stare.computeIfAbsent(o.getUniqueId(), k -> new double[]{0, 0});
                // it only has to be on their screen (anywhere, nothing in the way); nearer the middle, the faster it takes them
                double seen = d < 48 && d > 0.5 ? onScreen(oe, to) : -1;
                boolean looking = seen >= 0 && o.getWorld().rayTraceBlocks(oe, to.clone().normalize(), d, FluidCollisionMode.NEVER, true) == null;
                if (looking) s0[0] = Math.min(1, s0[0] + 0.035 + 0.06 * seen);
                else s0[0] = Math.max(0, s0[0] - 0.12);
                if (s0[0] <= 0) continue;
                ModNet.gaze(o, (float) s0[0]);
                if (!ModNet.hasMod(o) && hurt) {
                    U.potion(o, PotionEffectType.NAUSEA, 1, 60);
                    U.potion(o, PotionEffectType.DARKNESS, 1, 40);
                }
                if (s0[0] > 0.3 && hurt) {
                    U.potion(o, PotionEffectType.SLOWNESS, s0[0] > 0.7 ? 2 : 1, 30);
                    U.potion(o, PotionEffectType.WEAKNESS, s0[0] > 0.7 ? 2 : 1, 30);
                }
                // its voice, only for the one staring
                if (looking && s0[1] <= 0) {
                    o.playSound(oe, Sound.ENTITY_ENDERMAN_STARE, SoundCategory.HOSTILE, 1f, 0.6f);
                    s0[1] = 1;
                }
                if (i % 5 == 0) {
                    o.playSound(oe, Sound.AMBIENT_SOUL_SAND_VALLEY_MOOD, SoundCategory.HOSTILE, (float) (0.6 * s0[0]), 0.7f);
                    o.playSound(oe, Sound.BLOCK_SCULK_CATALYST_BLOOM, SoundCategory.HOSTILE, (float) (0.8 * s0[0]), 0.5f);
                }
                if (i % 7 == 0) o.playSound(oe, Sound.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, (float) (1.2 * s0[0]), 0.7f);
                if (s0[0] >= 1 && i % 12 == 0) o.playSound(oe, Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, SoundCategory.HOSTILE, 0.8f, 0.5f);
                if (!looking) s0[1] = 0;
            }
            return true;
        }, () -> {
            Fx.sound("entity.warden.dig", 0.8, 1.6, c);
            Fx.sound("entity.illusioner.cast_spell", 0.8, 0.6, c);
            if (!mod) Fx.draw(20, Particle.LARGE_SMOKE, c, U.vec(0.8, 0.6, 0.8), 0.02, true);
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

    /**
     * A clone: a mannequin wearing your skin and gear (what everyone sees) riding on an invisible zombie (its legs
     * and brain). It follows you, and fights whoever you hit like a player would: sprinting in, strafing, jumping for
     * crits. A hit on a clone breaks it.
     */
    static final class Clone {
        final Mannequin body;
        final Zombie brain;
        final int side;
        int strafe = 1;
        /** tick of its next swing, when it switches strafing direction, and whether it jumped for a crit */
        int nextHit, flipAt, lastPath;
        boolean critJump;

        Clone(Mannequin body, Zombie brain, int side) { this.body = body; this.brain = brain; this.side = side; }

        boolean valid() { return body != null && body.isValid() && brain != null && brain.isValid(); }
    }

    static final Map<UUID, List<Clone>> COPIES = new HashMap<>();
    /** body or brain -> owner */
    static final Map<UUID, UUID> COPY_OF = new HashMap<>();
    /** owner -> who their clones are fighting */
    static final Map<UUID, UUID> FOCUS = new HashMap<>();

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
        Sched.later(2, () -> dress(m, p));
        return m;
    }

    /** puts your armour, held item and offhand on the copy */
    static void dress(Mannequin m, Player p) {
        if (m == null || !m.isValid() || !p.isOnline()) return;
        try {
            var eq = m.getEquipment();
            var pe = p.getEquipment();
            eq.setHelmet(clone(pe.getHelmet()));
            eq.setChestplate(clone(pe.getChestplate()));
            eq.setLeggings(clone(pe.getLeggings()));
            eq.setBoots(clone(pe.getBoots()));
            eq.setItemInMainHand(clone(pe.getItemInMainHand()));
            eq.setItemInOffHand(clone(pe.getItemInOffHand()));
        } catch (Throwable t) { warn("dress", t); }
    }

    static ItemStack clone(ItemStack i) { return i == null ? null : i.clone(); }

    static final Set<String> WARNED = new HashSet<>();
    static void warn(String what, Throwable t) {
        if (WARNED.add(what)) dev.authoritysmp.AuthorityPlugin.get().getLogger().warning("Corruption copy: " + what + " failed: " + t);
    }

    /** the brain takes on its owner: their health, armour, toughness and potion effects */
    static void mirrorStats(Zombie z, Player p, boolean health) {
        try {
            double max = p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue();
            dev.authoritysmp.Core.setBase(z, org.bukkit.attribute.Attribute.MAX_HEALTH, max);
            if (health) z.setHealth(Math.min(max, Math.max(1, p.getHealth())));
            dev.authoritysmp.Core.setBase(z, org.bukkit.attribute.Attribute.ARMOR, p.getAttribute(org.bukkit.attribute.Attribute.ARMOR).getValue());
            dev.authoritysmp.Core.setBase(z, org.bukkit.attribute.Attribute.ARMOR_TOUGHNESS, p.getAttribute(org.bukkit.attribute.Attribute.ARMOR_TOUGHNESS).getValue());
            var kb = p.getAttribute(org.bukkit.attribute.Attribute.KNOCKBACK_RESISTANCE);
            if (kb != null) dev.authoritysmp.Core.setBase(z, org.bukkit.attribute.Attribute.KNOCKBACK_RESISTANCE, kb.getValue());
            try { dev.authoritysmp.Core.setBase(z, org.bukkit.attribute.Attribute.SPAWN_REINFORCEMENTS, 0); } catch (Throwable ignored) {}
        } catch (Throwable t) { warn("stats", t); }
        // your potion effects (its own invisibility stays)
        for (PotionEffect pe : p.getActivePotionEffects()) {
            if (pe.getType() == PotionEffectType.INVISIBILITY) continue;
            z.addPotionEffect(new PotionEffect(pe.getType(), Math.min(pe.getDuration(), 400), pe.getAmplifier(), pe.isAmbient(), false, false));
        }
    }

    static Zombie brain(Location at) {
        return at.getWorld().spawn(at, Zombie.class, z -> {
            z.setAdult();
            z.setSilent(true);
            z.setInvisible(true);
            z.setShouldBurnInDay(false);
            z.setCanPickupItems(false);
            z.setPersistent(false);
            z.setRemoveWhenFarAway(false);
            z.getEquipment().clear();
            for (EquipmentSlot s : EquipmentSlot.values()) try { z.getEquipment().setDropChance(s, 0); } catch (Throwable ignored) {}
            dev.authoritysmp.Core.setBase(z, org.bukkit.attribute.Attribute.MOVEMENT_SPEED, 0.33);
            dev.authoritysmp.Core.setBase(z, org.bukkit.attribute.Attribute.FOLLOW_RANGE, 40);
            dev.authoritysmp.Core.setBase(z, org.bukkit.attribute.Attribute.KNOCKBACK_RESISTANCE, 0.1);
            z.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, PotionEffect.INFINITE_DURATION, 0, false, false, false));
            // no zombie mind at all: cloneTick does all its moving and fighting
            try { Bukkit.getMobGoals().removeAllGoals(z); } catch (Throwable t) { warn("goals", t); }
        });
    }

    public static void mirrorSelf(Player p) {
        if (!deceit(p) || !D.skill(p, "corruption.skill.mirrorself")) return;
        List<Clone> live = COPIES.get(p.getUniqueId());
        if (live != null) {
            live.removeIf(c -> !c.valid());
            // your copies are out: the burst is a double right-click while staring at one
            if (!live.isEmpty()) return;
        }
        if (!D.elixirGt(p, 34) || !cdReady(p, 7)) return;
        setCd(p, 7, 40);
        D.takeElixir(p, 35);
        breakCopies(p, false);
        List<Clone> list = new ArrayList<>();
        for (int side : new int[]{-1, 1}) {
            Location at = safeBeside(p, side);
            Mannequin m = copy(p, at);
            if (m == null) continue;
            Zombie z = brain(at);
            mirrorStats(z, p, true);
            Clone c = new Clone(m, z, side);
            list.add(c);
            COPY_OF.put(m.getUniqueId(), p.getUniqueId());
            COPY_OF.put(z.getUniqueId(), p.getUniqueId());
            Fx.draw(15, Particle.LARGE_SMOKE, at.clone().add(0, 1, 0), U.vec(0.2, 0.5, 0.2), 0.02, false);
            Fx.dust(10, DECEIT_C, 1.2, at.clone().add(0, 1, 0), U.vec(0.3, 0.6, 0.3), 0, false);
        }
        if (list.isEmpty()) { Txt.send(p, "&cYour copies couldn't form (the server log says why)."); return; }
        COPIES.put(p.getUniqueId(), list);
        Fx.sound("entity.illusioner.mirror_move", 1, 1, p);
        Fx.sound("entity.illusioner.cast_spell", 1, 0.8, p);
        Sched.repeat(300, 1, i -> {
            List<Clone> l = COPIES.get(p.getUniqueId());
            if (l != list || !p.isOnline() || p.isDead()) return false;
            l.removeIf(c -> {
                if (c.valid()) return false;
                breakClone(c, true);
                return true;
            });
            if (l.isEmpty()) return false;
            for (Clone c : l) cloneTick(p, c, i);
            return true;
        }, () -> {
            if (COPIES.get(p.getUniqueId()) == list) breakCopies(p, true);
        });
    }

    /** one tick of a clone's mind: it moves and fights like a player would */
    static void cloneTick(Player p, Clone c, int t) {
        Zombie z = c.brain;
        UUID f = FOCUS.get(p.getUniqueId());
        Entity tgt = f != null ? Bukkit.getEntity(f) : null;
        if (tgt != null && (!U.alive(tgt) || !tgt.getWorld().equals(z.getWorld()) || tgt.getLocation().distance(z.getLocation()) > 32 || !Life.valid(p, tgt))) {
            FOCUS.remove(p.getUniqueId());
            tgt = null;
        }
        // nobody to fight yet: it guards you from anything that's after you
        if (tgt == null && t % 10 == 0) {
            Entity threat = null;
            double best = 144;
            for (Entity en : p.getNearbyEntities(12, 6, 12)) {
                if (!(en instanceof org.bukkit.entity.Mob mob) || COPY_OF.containsKey(en.getUniqueId()) || !U.alive(en)) continue;
                LivingEntity mt = mob.getTarget();
                if (mt == null || !(mt.equals(p) || COPY_OF.containsKey(mt.getUniqueId())) || !Life.valid(p, en)) continue;
                double d = en.getLocation().distanceSquared(p.getLocation());
                if (d < best) { best = d; threat = en; }
            }
            if (threat != null) { FOCUS.put(p.getUniqueId(), threat.getUniqueId()); tgt = threat; }
        }
        Location zl = z.getLocation();
        if (tgt instanceof LivingEntity lt) fight(p, c, lt, t);
        else {
            c.critJump = false;
            // it walks back to you like a player would (it never just appears next to you), sprinting when far
            if (z.getWorld().equals(p.getWorld())) {
                Location home = offset(p, c.side);
                double d = zl.distance(home);
                if (d > 1.4) {
                    if (t - c.lastPath >= 4) { z.getPathfinder().moveTo(home, d > 8 ? 1.45 : d > 3 ? 1.15 : 0.8); c.lastPath = t; }
                    if (d > 8 && z.isOnGround() && t % 14 == 0 && z.hasLineOfSight(p)) sprintJump(z, home.toVector().subtract(zl.toVector()));
                } else z.getPathfinder().stopPathfinding();
            }
        }
        if (t % 20 == 0) mirrorStats(z, p, false);
        // the body rides the brain, looking at its target when fighting, where it's going when it runs, and like you otherwise
        Location at = z.getLocation();
        Vector vel = z.getVelocity().setY(0);
        if (tgt != null) {
            Vector look = tgt.getLocation().add(0, tgt.getHeight() * 0.8, 0).toVector().subtract(at.clone().add(0, 1.6, 0).toVector());
            if (look.lengthSquared() > 1e-4) at.setDirection(look);
        } else if (vel.lengthSquared() > 0.012) {
            at.setDirection(vel);
            at.setPitch(0);
        } else {
            at.setYaw(p.getLocation().getYaw());
            at.setPitch(p.getLocation().getPitch());
        }
        c.body.teleport(at);
        try { c.body.setSneaking(tgt == null && p.isSneaking()); } catch (Throwable ignored) {}
        if (t % 10 == 0) Fx.dust(1, SHADOW, 0.9, at.clone().add(0, 0.1, 0), U.vec(0.2, 0, 0.2), 0, false);
    }

    /** chase, circle, jump for crits and swing on its owner's weapon timing */
    static void fight(Player p, Clone c, LivingEntity lt, int t) {
        Zombie z = c.brain;
        Location zl = z.getLocation();
        Vector to = lt.getLocation().toVector().subtract(zl.toVector()).setY(0);
        double d = to.length();
        if (d > 1e-3) to.multiply(1 / d);
        boolean sight = z.hasLineOfSight(lt);
        boolean ground = z.isOnGround();
        // swing timing: the owner's attack speed (with whatever they're holding)
        double speed = 1.6;
        try { speed = p.getAttribute(org.bukkit.attribute.Attribute.ATTACK_SPEED).getValue(); } catch (Throwable ignored) {}
        int cd = (int) Math.max(6, Math.round(20 / Math.max(0.25, speed)));
        int ready = c.nextHit - t;   // ticks until it can swing again

        if (d > 2.9 || !sight) {
            // closing in: the pathfinder round walls, a sprint-jump on open ground
            c.critJump = false;
            if (t - c.lastPath >= 3) { z.getPathfinder().moveTo(lt, d > 7 ? 1.45 : 1.25); c.lastPath = t; }
            if (sight && ground && d > 5 && t % 12 == 0) sprintJump(z, to);
        } else {
            z.getPathfinder().stopPathfinding();
            if (t >= c.flipAt) { c.strafe = -c.strafe; c.flipAt = t + 15 + (int) (Math.random() * 30); }
            if (ground) {
                // circle round them at about sword's length, stepping in when it's about to swing
                double want = ready <= 4 ? 2.0 : 2.6;
                Vector side = new Vector(-to.getZ(), 0, to.getX()).multiply(0.17 * c.strafe);
                Vector radial = to.clone().multiply(Math.max(-0.2, Math.min(0.2, (d - want) * 0.35)));
                Vector v = side.add(radial);
                // jump so the swing comes on the way down (a crit), most of the time
                if (ready <= 5 && ready >= 2 && !c.critJump && Math.random() < 0.75) {
                    c.critJump = true;
                    v.add(to.clone().multiply(0.12));
                    v.setY(0.42);
                } else v.setY(z.getVelocity().getY());
                z.setVelocity(v);
            }
        }
        // the swing: in reach, cooldown up; it holds a jump's swing until it starts falling
        boolean falling = !ground && z.getVelocity().getY() < -0.05;
        if (ready <= 0 && sight && d <= 3.0 && (!c.critJump || falling || ground)) {
            c.nextHit = t + cd;
            c.critJump = false;
            try { z.attack(lt); } catch (Throwable e) { warn("attack", e); }
        }
    }

    static void sprintJump(Zombie z, Vector dir) {
        Vector h = dir.clone().setY(0);
        if (h.lengthSquared() < 1e-4) return;
        h.normalize().multiply(0.5);
        z.setVelocity(h.setY(0.42));
    }

    static final Map<UUID, Long> MIRROR_CLICK = new HashMap<>();

    @EventHandler
    public void mirrorClick(org.bukkit.event.player.PlayerInteractEvent e) {
        if (e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        if (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR && e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        mirrorRmb(e.getPlayer());
    }

    @EventHandler
    public void mirrorClickEntity(org.bukkit.event.player.PlayerInteractEntityEvent e) {
        // the "at" event comes with every entity click too: count the click once
        if (e instanceof org.bukkit.event.player.PlayerInteractAtEntityEvent || e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        mirrorRmb(e.getPlayer());
    }

    /** Technique Burst: right-click twice quickly while staring straight at one of your copies to swap places with it */
    static void mirrorRmb(Player p) {
        List<Clone> live = COPIES.get(p.getUniqueId());
        if (live == null) return;
        live.removeIf(c -> !c.valid());
        if (live.isEmpty()) return;
        long now = System.currentTimeMillis();
        Long last = MIRROR_CLICK.put(p.getUniqueId(), now);
        if (last == null || now - last > 300 || now - last < 40) return;
        MIRROR_CLICK.remove(p.getUniqueId());
        swapWithClone(p, live);
    }

    /** the copy you're staring straight at (nothing in between), or null */
    static Clone staredAt(Player p, List<Clone> live) {
        Set<UUID> mine = new HashSet<>();
        for (Clone c : live) { mine.add(c.body.getUniqueId()); mine.add(c.brain.getUniqueId()); }
        Location eye = p.getEyeLocation();
        var hit = p.getWorld().rayTrace(eye, eye.getDirection(), 48, FluidCollisionMode.NEVER, true, 0.25,
                en -> en != p && mine.contains(en.getUniqueId()));
        if (hit == null || hit.getHitEntity() == null) return null;
        for (Clone c : live) if (hit.getHitEntity().equals(c.body) || hit.getHitEntity().equals(c.brain)) return c;
        return null;
    }

    static void swapWithClone(Player p, List<Clone> live) {
        Clone best = staredAt(p, live);
        if (best == null) return;
        Location a = p.getLocation(), b = best.brain.getLocation();
        Location na = b.clone(), nb = a.clone();
        na.setYaw(a.getYaw()); na.setPitch(a.getPitch());
        Vector va = p.getVelocity();
        for (Location l : new Location[]{a, b}) {
            Fx.draw(20, Particle.LARGE_SMOKE, l.clone().add(0, 1, 0), U.vec(0.3, 0.6, 0.3), 0.02, false);
            Fx.dust(12, DECEIT_C, 1.2, l.clone().add(0, 1, 0), U.vec(0.3, 0.6, 0.3), 0, false);
        }
        Fx.sound("entity.illusioner.mirror_move", 1, 1.3, a);
        Fx.sound("entity.enderman.teleport", 0.7, 1.4, b);
        p.teleport(na);
        p.setVelocity(va);
        best.brain.teleport(nb);
        best.body.teleport(nb);
    }

    /** a clear spot for a clone to one side of you: closer in, or a block up, if there's a wall; your own spot if nothing fits */
    static Location safeBeside(Player p, int side) {
        for (double dist : new double[]{2.2, 1.6, 1.0}) {
            Location l = p.getLocation();
            Vector right = new Vector(-Math.cos(Math.toRadians(l.getYaw())), 0, -Math.sin(Math.toRadians(l.getYaw()))).multiply(-dist * side);
            Location at = l.clone().add(right);
            for (int up = 0; up <= 1; up++) {
                Location t = at.clone().add(0, up, 0);
                if (clear(t) && p.getWorld().rayTraceBlocks(p.getEyeLocation(), t.clone().add(0, 1, 0).toVector().subtract(p.getEyeLocation().toVector()).normalize(),
                        p.getEyeLocation().distance(t.clone().add(0, 1, 0)), FluidCollisionMode.NEVER, true) == null) {
                    t.setYaw(l.getYaw());
                    t.setPitch(l.getPitch());
                    return t;
                }
            }
        }
        return p.getLocation();
    }

    /** room for a player-sized body here */
    static boolean clear(Location t) {
        return t.getBlock().isPassable() && t.clone().add(0, 1, 0).getBlock().isPassable();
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

    static void breakClone(Clone c, boolean sound) {
        Location at = c.body != null && c.body.isValid() ? c.body.getLocation() : c.brain != null ? c.brain.getLocation() : null;
        if (c.body != null) { COPY_OF.remove(c.body.getUniqueId()); c.body.remove(); }
        if (c.brain != null) { COPY_OF.remove(c.brain.getUniqueId()); c.brain.remove(); }
        if (at == null) return;
        Fx.draw(20, Particle.LARGE_SMOKE, at.clone().add(0, 1, 0), U.vec(0.3, 0.5, 0.3), 0.02, false);
        Fx.dust(10, DECEIT_C, 1, at.clone().add(0, 1, 0), U.vec(0.3, 0.5, 0.3), 0, false);
        if (sound) Fx.sound("entity.illusioner.cast_spell", 0.8, 1.4, at);
    }

    static void breakCopies(Player p, boolean sound) {
        List<Clone> l = COPIES.remove(p.getUniqueId());
        FOCUS.remove(p.getUniqueId());
        if (l == null) return;
        for (Clone c : l) breakClone(c, sound);
    }

    static Clone cloneOf(Entity e) {
        UUID owner = COPY_OF.get(e.getUniqueId());
        if (owner == null) return null;
        List<Clone> l = COPIES.get(owner);
        if (l != null) for (Clone c : l) if (c.body == e || c.brain == e) return c;
        return null;
    }

    /** clones have your health: hits on the body go to the brain; it breaks when that runs out */
    @EventHandler(priority = EventPriority.HIGH)
    public void hitCopy(EntityDamageEvent e) {
        Entity v = e.getEntity();
        UUID owner = COPY_OF.get(v.getUniqueId());
        if (owner == null) return;
        Entity a = e instanceof EntityDamageByEntityEvent ? dev.authoritysmp.Core.attacker(e) : null;
        // you and your other clones can't hurt it
        if (a != null && (a.getUniqueId().equals(owner) || COPY_OF.containsKey(a.getUniqueId()))) { e.setCancelled(true); return; }
        Clone c = cloneOf(v);
        if (c == null) { e.setCancelled(true); v.remove(); return; }
        if (v == c.body) {
            e.setCancelled(true);
            if (a == null) return;
            if (c.brain.getNoDamageTicks() > 10) return;
            c.brain.damage(e.getDamage(), a);
            return;
        }
        // the brain takes it; show the hurt on the body
        try { c.body.playHurtAnimation(0); } catch (Throwable ignored) {}
    }

    @EventHandler
    public void cloneDies(EntityDeathEvent e) {
        UUID owner = COPY_OF.get(e.getEntity().getUniqueId());
        if (owner == null) return;
        e.getDrops().clear();
        e.setDroppedExp(0);
        Clone c = cloneOf(e.getEntity());
        if (c == null) return;
        List<Clone> l = COPIES.get(owner);
        if (l != null) l.remove(c);
        Fx.sound("entity.illusioner.mirror_move", 1, 1.5, e.getEntity().getLocation());
        breakClone(c, true);
    }

    /** the clones fight whoever you hit (or whoever hits you, if they aren't fighting yet) */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void focus(EntityDamageByEntityEvent e) {
        Entity a = dev.authoritysmp.Core.attacker(e), v = e.getEntity();
        if (a instanceof Player p && COPIES.containsKey(p.getUniqueId()) && !COPY_OF.containsKey(v.getUniqueId()) && Life.valid(p, v))
            FOCUS.put(p.getUniqueId(), v.getUniqueId());
        else if (v instanceof Player p && COPIES.containsKey(p.getUniqueId()) && a != null && !FOCUS.containsKey(p.getUniqueId())
                && !COPY_OF.containsKey(a.getUniqueId()) && Life.valid(p, a))
            FOCUS.put(p.getUniqueId(), a.getUniqueId());
    }

    /** a clone's hit: like a player's, a crit when it lands one falling */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void cloneHits(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Zombie z) || !COPY_OF.containsKey(z.getUniqueId())) return;
        Clone c = cloneOf(z);
        if (c == null) { e.setCancelled(true); return; }
        boolean crit = !z.isOnGround() && z.getVelocity().getY() < -0.05;
        Player owner = Bukkit.getPlayer(COPY_OF.get(z.getUniqueId()));
        double base = 5;
        try { if (owner != null) base = owner.getAttribute(org.bukkit.attribute.Attribute.ATTACK_DAMAGE).getValue(); } catch (Throwable ignored) {}
        double dmg = base * (crit ? 1.5 : 1);
        e.setDamage(dmg);
        try { c.body.swingMainHand(); } catch (Throwable ignored) {}
        Location at = e.getEntity().getLocation().add(0, e.getEntity().getHeight() * 0.6, 0);
        if (crit) {
            Fx.draw(12, Particle.CRIT, at, U.vec(0.3, 0.3, 0.3), 0.3, false);
            Fx.sound("entity.player.attack.crit", 1, 1, at);
        } else Fx.sound("entity.player.attack.strong", 1, 1, at);
    }

    /** the brains only ever go after who you're fighting */
    @EventHandler(ignoreCancelled = true)
    public void cloneTarget(EntityTargetEvent e) {
        UUID owner = COPY_OF.get(e.getEntity().getUniqueId());
        if (owner == null) return;
        UUID f = FOCUS.get(owner);
        if (e.getTarget() == null || f == null || !e.getTarget().getUniqueId().equals(f)) e.setCancelled(true);
    }

    // ================================================================== Path of Deceit: Stolen Step (an extension: chorus fruit)

    /** players whose next chorus-fruit teleport is replaced by a swap */
    static final Set<UUID> SWAPPING = new HashSet<>();

    @EventHandler(ignoreCancelled = true)
    public void stolenStep(PlayerItemConsumeEvent e) {
        Player p = e.getPlayer();
        if (e.getItem().getType() != Material.CHORUS_FRUIT) return;
        if (!deceit(p) || !D.skill(p, "corruption.skill.stolenstep") || !D.enabled(p, "corruption.stolenstep")) return;
        if (!D.elixirGt(p, 24) || !cdReady(p, 8)) return;
        RayTraceResult r = p.getWorld().rayTraceEntities(p.getEyeLocation(), p.getEyeLocation().getDirection(), 30, 0.6,
                en -> en != p && en instanceof LivingEntity && Life.valid(p, en) && !COPY_OF.containsKey(en.getUniqueId()));
        if (r == null || r.getHitEntity() == null) return;
        Entity t = r.getHitEntity();
        // nothing in the way
        RayTraceResult wall = p.getWorld().rayTraceBlocks(p.getEyeLocation(), p.getEyeLocation().getDirection(), p.getEyeLocation().distance(t.getLocation()), FluidCollisionMode.NEVER, true);
        if (wall != null) return;
        D.takeElixir(p, 25);
        setCd(p, 8, 20);
        SWAPPING.add(p.getUniqueId());
        Sched.later(2, () -> SWAPPING.remove(p.getUniqueId()));
        Location a = p.getLocation(), b = t.getLocation();
        Vector va = p.getVelocity(), vb = t.getVelocity();
        Location na = b.clone(), nb = a.clone();
        na.setYaw(a.getYaw()); na.setPitch(a.getPitch());
        nb.setYaw(b.getYaw()); nb.setPitch(b.getPitch());
        for (Location l : new Location[]{a, b}) {
            Fx.draw(25, Particle.LARGE_SMOKE, l.clone().add(0, 1, 0), U.vec(0.3, 0.6, 0.3), 0.02, false);
            Fx.dust(15, DECEIT_C, 1.2, l.clone().add(0, 1, 0), U.vec(0.3, 0.6, 0.3), 0, false);
            Fx.draw(12, Particle.PORTAL, l.clone().add(0, 1, 0), U.vec(0.3, 0.6, 0.3), 0.6, false);
            Fx.sound("entity.enderman.teleport", 1, 0.6, l);
        }
        Fx.sound("item.chorus_fruit.teleport", 1, 0.7, a);
        Sched.later(1, () -> {
            if (!p.isOnline() || !U.alive(t)) return;
            p.teleport(na);
            t.teleport(nb);
            p.setVelocity(va);
            t.setVelocity(vb);
        });
    }

    /** the fruit's own random teleport is replaced by the swap */
    @EventHandler(ignoreCancelled = true)
    public void noChorusHop(org.bukkit.event.player.PlayerTeleportEvent e) {
        if (!SWAPPING.contains(e.getPlayer().getUniqueId())) return;
        String c = e.getCause().name();
        if (c.contains("CHORUS") || c.contains("CONSUMABLE")) e.setCancelled(true);
    }

    /** Stolen Step became a chorus-fruit extension: switch it on for those who had it, and drop it from their abilities */
    static void stepToExtension(Player p) {
        String u = u(p);
        if (Vars.isTrue("corruption.stepext::" + u)) return;
        Vars.set("corruption.stepext::" + u, true);
        if (!D.skill(p, "corruption.skill.stolenstep")) return;
        Vars.listRemove("enabled::" + u, "corruption.stolenstep");
        Vars.listAdd("enabled::" + u, "corruption.stolenstep");
        for (int n = 1; n <= 2; n++) if (Vars.eq("technique::" + u + "::" + n, 8)) Vars.delete("technique::" + u + "::" + n);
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
        Txt.send(p, "<##A967BC>Corruption now has two paths: <##A43FD0>Decay &7and <##8E7AA8>Deceit&7. Your Corruption skills were reset and &e" + back + "⌀ <##A967BC>refunded.");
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

    /** Grave Tendrils became the Eye of Decay: whoever had it has the eye now */
    static void tendrilsToEye(Player p) {
        String u = u(p);
        if (!D.skill(p, "corruption.skill.gravetendrils")) return;
        Vars.listRemove("skills::" + u, "corruption.skill.gravetendrils");
        if (!D.skill(p, "corruption.skill.eyeofdecay")) Vars.listAdd("skills::" + u, "corruption.skill.eyeofdecay");
    }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Sched.later(10, () -> { if (p.isOnline()) { refund(p); bloomToExtension(p); tendrilsToEye(p); stepToExtension(p); } });
    }

    public static void enable() {
        for (Player p : Bukkit.getOnlinePlayers()) { refund(p); bloomToExtension(p); tendrilsToEye(p); stepToExtension(p); }
        Sched.timer(40, 40, CorruptionPaths::spreadTick);
        Sched.timer(60, 60, CorruptionPaths::doubtTick);
    }

    public static void disable() {
        for (List<Clone> l : COPIES.values()) for (Clone c : l) breakClone(c, false);
        COPIES.clear();
    }
}
