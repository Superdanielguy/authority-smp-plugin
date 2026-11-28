package dev.authoritysmp.auth;

import dev.authoritysmp.Core;
import dev.authoritysmp.core.Fx;
import dev.authoritysmp.core.ModNet;
import dev.authoritysmp.core.Rig;
import dev.authoritysmp.core.U;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.data.BlockData;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.*;

/**
 * The creatures of the shrine trials. Each one is an invisible mob doing the walking and fighting; what you see is
 * its gear (hollow armour floats where a body would be), display entities riding it (lanterns, crowns, the things you
 * offered), and the mod's own effects drawn round it (72: wraith bodies, glowing cores, eyes, trails).
 *
 * Every attack is telegraphed: a creature winds up (state 2: it glows brighter), a glyph burns on the ground where a
 * blow will land, and only then does it strike.
 */
final class TrialMobs {
    private TrialMobs() {}

    // the mod's aura types (72)
    static final int A_WISP = 1, A_HOLLOW = 2, A_KNIGHT = 3, A_GLEANER = 4, A_ECHO = 5, A_RIVAL = 6, A_OFFERING = 7, A_KEEPER = 8;
    // one-off effects (71)
    static final int F_AWAKEN = 0, F_EMERGE = 1, F_SLASH = 2, F_GLYPH = 3, F_WAVE = 4, F_PILLAR = 5, F_POP = 6, F_BEAM = 7,
            F_VICTORY = 8, F_FAIL = 9, F_STREAK = 10, F_CHARGE = 11, F_TEAR = 12, F_WALL = 13, F_HEAL = 14, F_BLOOM = 15, F_UNBLOOM = 16;

    static final Map<UUID, TM> BY_ID = new HashMap<>();

    static TM of(Entity e) { return e == null ? null : BY_ID.get(e.getUniqueId()); }

    // ================================================================== the base

    abstract static class TM {
        final Trial trial;
        final Mob brain;
        final String name;
        Rig rig;
        int age, rgb;
        /** the part of the reward this one carries (gleaners) */
        double carry;
        /** the attack it is winding up (0 none) and how long until it lands */
        int windup, windKind;
        int lastPath = -100;
        boolean dying;

        TM(Trial trial, Mob brain, String name, int rgb) {
            this.trial = trial;
            this.brain = brain;
            this.name = name;
            this.rgb = rgb;
            BY_ID.put(brain.getUniqueId(), this);
            brain.customName(net.kyori.adventure.text.Component.text(name));
            brain.setCustomNameVisible(false);
        }

        boolean alive() { return brain.isValid() && !brain.isDead(); }

        /** what the mod draws round it, kept so latecomers can be told too */
        Entity auraOn;
        int auraType, auraExtra;

        void aura(Entity on, int type, int extra) {
            auraOn = on;
            auraType = type;
            auraExtra = extra;
            ModNet.trialAura(on, type, rgb, extra);
        }

        void auraTo(Player p) { if (auraOn != null && auraOn.isValid()) ModNet.trialAuraTo(p, auraOn, auraType, rgb, auraExtra); }

        /** a boss bar for it on the trial HUD */
        boolean boss() { return false; }

        void tick() {
            age++;
            if (!alive()) return;
            // spirits stay in the arena
            Location l = brain.getLocation();
            if (l.getWorld() != trial.center.getWorld() || flat(l, trial.center) > trial.radius + 3) {
                Location back = trial.center.clone().add(U.rnd(-3, 3), 1, U.rnd(-3, 3));
                tp(brain, back);
                fx(F_EMERGE, back.clone().add(0, 1, 0), 0, 1.2f, 0, 0);
            }
            if (!dying) ai();
            if (rig != null && age % 2 == 0) {
                rig.rest();
                animate();
                rig.push();
            }
        }

        void ai() {}

        void animate() {}

        /** it was hit (dmg after armour) */
        void hurt(double dmg, Entity by) {
            ModNet.trialMobState(brain, 1);
        }

        /** its death: a burst of light, and its parts go */
        void die() {
            BY_ID.remove(brain.getUniqueId());
            Location at = brain.getLocation().add(0, brain.getHeight() * 0.5, 0);
            fx(F_POP, at, rgb, (float) Math.max(1, brain.getHeight() * 0.7), 0, 0);
            Fx.sound("block.amethyst_block.break", 1, 0.6, at);
            Fx.sound("entity.allay.death", 0.6, 0.5, at);
            if (rig != null) rig.remove();
        }

        void remove() {
            BY_ID.remove(brain.getUniqueId());
            if (rig != null) rig.remove();
            if (brain.isValid()) brain.remove();
        }

        /** who it goes after: the nearest player in the trial (or anyone inside the light) */
        Player target() {
            Player best = null;
            double bd = Double.MAX_VALUE;
            for (Player p : trial.targets()) {
                double d = p.getLocation().distanceSquared(brain.getLocation());
                if (d < bd) { bd = d; best = p; }
            }
            return best;
        }

        void chase(Entity t, double speed) {
            if (age - lastPath < 4) return;
            lastPath = age;
            brain.getPathfinder().moveTo(t.getLocation(), speed);
        }

        void stop() { brain.getPathfinder().stopPathfinding(); }

        void face(Location at) {
            Vector d = at.toVector().subtract(brain.getLocation().toVector());
            if (d.lengthSquared() < 1e-4) return;
            float yaw = (float) Math.toDegrees(Math.atan2(-d.getX(), d.getZ()));
            brain.setRotation(yaw, 0);
            try { brain.setBodyYaw(yaw); } catch (Throwable ignored) {}
        }

        /** a blow on someone (by this creature, so the kill is its) */
        void hit(LivingEntity v, double dmg, double knock, double up) {
            if (v == null || !U.alive(v)) return;
            v.damage(dmg * trial.dmgScale, brain);
            Vector k = v.getLocation().toVector().subtract(brain.getLocation().toVector()).setY(0);
            if (k.lengthSquared() > 1e-4) k.normalize().multiply(knock);
            v.setVelocity(v.getVelocity().add(k).setY(Math.max(v.getVelocity().getY(), up)));
        }

        /** everyone in reach of `c` (and in front, within `cone` degrees of where it faces, if cone < 360) */
        List<Player> around(Location c, double r, double cone) {
            List<Player> out = new ArrayList<>();
            Vector fwd = brain.getLocation().getDirection().setY(0);
            if (fwd.lengthSquared() > 1e-4) fwd.normalize();
            for (Player p : trial.targets()) {
                Vector to = p.getLocation().toVector().subtract(c.toVector());
                double hy = to.getY();
                to.setY(0);
                if (to.length() > r || hy < -2 || hy > 3.5) continue;
                if (cone < 360 && to.lengthSquared() > 0.5) {
                    double ang = Math.toDegrees(fwd.angle(to.clone().normalize()));
                    if (ang > cone / 2) continue;
                }
                out.add(p);
            }
            return out;
        }

        void windup(int kind, int ticks) {
            windKind = kind;
            windup = ticks;
            ModNet.trialMobState(brain, 2);
        }

        void calm() { ModNet.trialMobState(brain, trial.enraged && boss() ? 3 : 0); }
    }

    // ================================================================== helpers

    /** moves a creature with its riders still on (a plain teleport refuses to move an entity carrying passengers) */
    static void tp(Entity e, Location to) {
        try { e.teleport(to, io.papermc.paper.entity.TeleportFlag.EntityState.RETAIN_PASSENGERS); }
        catch (Throwable t) { e.teleport(to); }
    }

    static double flat(Location a, Location b) { return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ()); }

    static void fx(int kind, Location at, int rgb, float a, float b, float c) { ModNet.trialFx(at, kind, rgb, a, b, c); }

    /** an invisible body for a creature, with no mind of its own (each creature's ai() moves it) */
    static Zombie brain(Location at, double hp, double speed, double armor, double kb, double scale, boolean baby) {
        return at.getWorld().spawn(at, Zombie.class, z -> {
            if (baby) z.setBaby(); else z.setAdult();
            z.setSilent(true);
            z.setInvisible(true);
            z.setShouldBurnInDay(false);
            z.setCanPickupItems(false);
            z.setPersistent(false);
            z.setRemoveWhenFarAway(false);
            z.getEquipment().clear();
            for (EquipmentSlot s : EquipmentSlot.values()) try { z.getEquipment().setDropChance(s, 0); } catch (Throwable ignored) {}
            setup(z, hp, speed, armor, kb, scale);
            try { Bukkit.getMobGoals().removeAllGoals(z); } catch (Throwable ignored) {}
        });
    }

    static void setup(LivingEntity z, double hp, double speed, double armor, double kb, double scale) {
        Core.setBase(z, Attribute.MAX_HEALTH, hp);
        z.setHealth(hp);
        Core.setBase(z, Attribute.MOVEMENT_SPEED, speed);
        Core.setBase(z, Attribute.ARMOR, armor);
        Core.setBase(z, Attribute.KNOCKBACK_RESISTANCE, kb);
        Core.setBase(z, Attribute.FOLLOW_RANGE, 48);
        try { Core.setBase(z, Attribute.SCALE, scale); } catch (Throwable ignored) {}
        try { Core.setBase(z, Attribute.SPAWN_REINFORCEMENTS, 0); } catch (Throwable ignored) {}
        try { Core.setBase(z, Attribute.STEP_HEIGHT, 1.1); } catch (Throwable ignored) {}
        z.addScoreboardTag("authority_trial");
    }

    static ItemStack armor(Material m, TrimMaterial tm, TrimPattern tp, int leather) {
        ItemStack i = new ItemStack(m);
        try {
            if (i.getItemMeta() instanceof ArmorMeta am) {
                if (tm != null && tp != null) am.setTrim(new ArmorTrim(tm, tp));
                if (leather >= 0 && am instanceof LeatherArmorMeta lm) lm.setColor(Color.fromRGB(leather));
                i.setItemMeta(am);
            }
        } catch (Throwable ignored) {}
        return i;
    }

    static ItemStack shiny(Material m) {
        ItemStack i = new ItemStack(m);
        var meta = i.getItemMeta();
        if (meta != null) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            i.setItemMeta(meta);
        }
        return i;
    }

    static void dress(Mob z, ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet, ItemStack hand) {
        var eq = z.getEquipment();
        eq.setHelmet(head);
        eq.setChestplate(chest);
        eq.setLeggings(legs);
        eq.setBoots(feet);
        eq.setItemInMainHand(hand);
        for (EquipmentSlot s : EquipmentSlot.values()) try { eq.setDropChance(s, 0); } catch (Throwable ignored) {}
    }

    static Material mat(String... names) {
        for (String n : names) { Material m = Material.matchMaterial(n); if (m != null) return m; }
        return Material.STONE;
    }

    static Location eye(Mob m) { return m.getLocation().add(0, m.getHeight() * 0.85, 0); }

    // ================================================================== Lantern Wisp: a soul lantern that hunts in swarms

    static final class Wisp extends TM {
        int dash = 40 + (int) (Math.random() * 40);
        Vector drift = new Vector();

        Wisp(Trial t, Location at, boolean corrupt) {
            super(t, spawnWisp(at, t), corrupt ? "Hollow Lantern" : "Lantern Wisp", corrupt ? 0xA45CFF : t.palette);
            rig = new Rig(brain);
            // a real lantern hanging off a length of chain (block displays: solid, lit from inside)
            Material chainM = mat("IRON_CHAIN", "CHAIN");
            Rig.Part chain = rig.block(chainM.createBlockData(), Rig.v(-0.3, 0.7, -0.3), new Quaternionf(), Rig.v(0.6, 0.6, 0.6));
            org.bukkit.block.data.BlockData lampData = (corrupt ? Material.SOUL_LANTERN : Material.LANTERN).createBlockData();
            if (lampData instanceof org.bukkit.block.data.type.Lantern ln) ln.setHanging(true);
            Rig.Part lamp = rig.block(lampData, Rig.v(-0.375, -0.05, -0.375), new Quaternionf(), Rig.v(0.75, 0.75, 0.75));
            rig.bright(chain).bright(lamp);
            aura(brain, A_WISP, corrupt ? 1 : 0);
        }

        @Override void ai() {
            Player t = target();
            if (t == null) return;
            Location me = brain.getLocation(), tl = t.getEyeLocation().subtract(0, 0.4, 0);
            Vector to = tl.toVector().subtract(me.toVector());
            double d = to.length();
            if (d > 1e-3) to.multiply(1 / d);
            if (windup > 0) {
                // it shivers, then darts
                brain.setVelocity(brain.getVelocity().multiply(0.6));
                if (--windup == 0) {
                    brain.setVelocity(to.clone().multiply(1.15));
                    ModNet.trialFx2(me.clone().add(0, 0.5, 0), tl, F_STREAK, rgb, 0.4f);
                    Fx.sound("entity.allay.item_thrown", 1, 1.6, me);
                    calm();
                }
                return;
            }
            // circles in, bobbing, then darts in when it sees an opening
            if (age % 10 == 0) drift = new Vector(U.rnd(-1, 1), U.rnd(-0.3, 0.6), U.rnd(-1, 1)).multiply(0.08);
            Vector side = new Vector(-to.getZ(), 0, to.getX()).multiply(0.07);
            double want = d > 6 ? 0.22 : 0.05;
            brain.setVelocity(brain.getVelocity().multiply(0.75).add(to.clone().multiply(want)).add(side).add(drift));
            if (--dash <= 0 && d < 9) {
                dash = 50 + (int) (Math.random() * 40);
                windup(1, 10);
                Fx.sound("block.amethyst_block.resonate", 0.8, 1.8, me);
            }
            if (d < 1.4 && age % 12 == 0) {
                hit(t, 3, 0.3, 0.2);
                fx(F_POP, tl, rgb, 0.4f, 0, 0);
            }
        }

        @Override void animate() {
            // the lantern swings on its chain from a point above it, and swings harder the faster it flies
            Vector v = brain.getVelocity();
            float speed = (float) Math.min(1, Math.hypot(v.getX(), v.getZ()) * 2.5);
            float sw = (float) Math.sin(age * 0.18) * (0.18f + 0.1f * speed), sw2 = (float) Math.cos(age * 0.13) * 0.14f - speed * 0.55f;
            if (windup > 0) { sw += (float) Math.sin(age * 2.1) * 0.15f; sw2 += 0.25f; }
            Quaternionf r = new Quaternionf().rotateX(sw2).rotateZ(sw);
            org.joml.Vector3f top = Rig.v(0, 1.3 + Math.sin(age * 0.22) * 0.05, 0);
            Rig.hinge(rig.parts.get(0), top, r, Rig.v(-0.3, -0.6, -0.3));
            Rig.hinge(rig.parts.get(1), top, r, Rig.v(-0.375, -0.6 - 0.75, -0.375));
        }
    }

    static Vex spawnWisp(Location at, Trial t) {
        return at.getWorld().spawn(at, Vex.class, v -> {
            v.setSilent(true);
            v.setInvisible(true);
            v.setPersistent(false);
            v.setRemoveWhenFarAway(false);
            v.getEquipment().clear();
            for (EquipmentSlot s : EquipmentSlot.values()) try { v.getEquipment().setDropChance(s, 0); } catch (Throwable ignored) {}
            setup(v, 10 * t.hpScale, 0.6, 0, 0, 1);
            try { Bukkit.getMobGoals().removeAllGoals(v); } catch (Throwable ignored) {}
        });
    }

    // ================================================================== the shroud: the 3D body Hollows and Gleaners wear

    /**
     * Hood (with eyes burning in it), mantle, a long tattered robe, two sleeves with bony claws and two strips trailing
     * behind: the mod's own models (assets/authoritysmp/models/item/trial). It floats, leans into its movement, its
     * robe and tatters trail behind it, its head turns to whoever it's after, and its arms act out every attack.
     */
    static final class Shroud {
        final Rig rig;
        final float s;
        final Rig.Part hood, eyes, mantle, robe, sleeveL, sleeveR, clawL, clawR, tatL, tatR;
        // what the creature wants its body doing this step
        float lean, headYaw, headPitch, armL = 0.15f, armR = 0.15f, spread = 0.12f, curl = 0.2f;
        float sLean, sHeadYaw, sHeadPitch, sArmL, sArmR, sSpread, sCurl;

        Shroud(Rig rig, float s, String eye) {
            this.rig = rig;
            this.s = s;
            org.joml.Vector3f k = Rig.v(s, s, s);
            robe = rig.model("trial/hollow_robe", Rig.v(0, 0.8 * s, 0), Rig.v(s * 1.05, s * 1.1, s * 1.05));
            tatL = rig.model("trial/hollow_tatter", Rig.v(0, 0.8 * s, 0), Rig.v(s, s * 1.1, s));
            tatR = rig.model("trial/hollow_tatter", Rig.v(0, 0.8 * s, 0), Rig.v(s, s * 0.95, s));
            mantle = rig.model("trial/hollow_mantle", Rig.v(0, 1.6 * s, 0), k);
            hood = rig.model("trial/hollow_hood", Rig.v(0, 2.3 * s, 0), k);
            eyes = rig.model("trial/hollow_eyes_" + eye, Rig.v(0, 2.3 * s, 0), k);
            sleeveL = rig.model("trial/hollow_sleeve", Rig.v(0, 1.6 * s, 0), Rig.v(s * 0.9, s, s * 0.9));
            sleeveR = rig.model("trial/hollow_sleeve", Rig.v(0, 1.6 * s, 0), Rig.v(s * 0.9, s, s * 0.9));
            clawL = rig.model("trial/hollow_claw", Rig.v(0, 1, 0), Rig.v(s * 0.8, s * 0.8, s * 0.8));
            clawR = rig.model("trial/hollow_claw", Rig.v(0, 1, 0), Rig.v(s * 0.8, s * 0.8, s * 0.8));
            rig.bright(eyes);
            rig.glide = 2;
        }

        static float ease(float cur, float want, float k) { return cur + (want - cur) * k; }

        /** builds this step's pose (age in ticks, speed in blocks per tick) */
        void pose(int age, double speed, float snap) {
            float k = snap;
            sLean = ease(sLean, lean, k); sHeadYaw = ease(sHeadYaw, headYaw, 0.5f); sHeadPitch = ease(sHeadPitch, headPitch, 0.5f);
            sArmL = ease(sArmL, armL, k); sArmR = ease(sArmR, armR, k); sSpread = ease(sSpread, spread, k); sCurl = ease(sCurl, curl, k);
            float v = (float) Math.min(0.35, speed);
            float bob = (float) Math.sin(age * 0.12) * 0.06f;
            org.joml.Vector3f hip = Rig.v(0, (1.3 + bob) * s, 0);
            Quaternionf body = new Quaternionf().rotateX(sLean + v * 1.4f);
            // the chest and mantle sit on the hips
            Rig.hinge(mantle, hip, body, Rig.v(0, 0.5 * s, 0));
            // the hood on its neck, turning to look
            org.joml.Vector3f neck = new org.joml.Vector3f(0, 0.69f * s, 0).rotate(body).add(hip);
            Quaternionf head = new Quaternionf(body).rotateY(sHeadYaw).rotateX(sHeadPitch + (float) Math.sin(age * 0.07) * 0.05f);
            Rig.hinge(hood, neck, head, Rig.v(0, 0.24 * s, 0.03 * s));
            Rig.hinge(eyes, neck, head, Rig.v(0, 0.24 * s, 0.03 * s));
            // the robe hangs from the hips and trails behind
            Quaternionf robeR = new Quaternionf().rotateX(-v * 1.1f + (float) Math.sin(age * 0.09) * 0.05f).rotateZ((float) Math.sin(age * 0.07) * 0.05f);
            Rig.hinge(robe, new org.joml.Vector3f(hip).sub(0, 0.02f * s, 0), robeR, Rig.v(0, -0.48 * s * 1.1, 0));
            // two strips of it streaming out behind
            for (int i = 0; i < 2; i++) {
                Rig.Part t = i == 0 ? tatL : tatR;
                float side = i == 0 ? 0.18f : -0.16f;
                Quaternionf tr = new Quaternionf().rotateX(0.25f + v * 2.6f + (float) Math.sin(age * 0.21 + i * 1.7) * 0.18f)
                        .rotateZ((float) Math.sin(age * 0.17 + i) * 0.1f);
                Rig.hinge(t, Rig.v(side * s, (1.22 + bob) * s, -0.28 * s), tr, Rig.v(0, -0.5 * s * 1.05, 0));
            }
            // arms from the shoulders, claws from the cuffs
            for (int i = 0; i < 2; i++) {
                boolean left = i == 0;
                float sign = left ? 1 : -1;
                float swing = (left ? sArmL : sArmR) - v * 1.3f + (float) Math.sin(age * 0.1 + i * 2) * 0.08f;
                Quaternionf arm = new Quaternionf(body).rotateX(-swing).rotateZ(sign * (sSpread + 0.04f * (float) Math.sin(age * 0.13 + i)));
                org.joml.Vector3f shoulder = new org.joml.Vector3f(sign * 0.43f * s, 0.64f * s, 0).rotate(body).add(hip);
                Rig.hinge(left ? sleeveL : sleeveR, shoulder, arm, Rig.v(0, -0.5 * s, 0));
                org.joml.Vector3f wrist = new org.joml.Vector3f(0, -0.98f * s, 0).rotate(arm).add(shoulder);
                Rig.hinge(left ? clawL : clawR, wrist, new Quaternionf(arm).rotateX(-sCurl), Rig.v(0, -0.3 * s, 0));
            }
        }

        /** turns the head towards a point */
        void lookAt(Mob brain, Location at, float bodyYawRad) {
            Vector d = at.toVector().subtract(brain.getEyeLocation().toVector());
            double yaw = Math.atan2(-d.getX(), d.getZ());
            double rel = -yaw - bodyYawRad;
            while (rel > Math.PI) rel -= Math.PI * 2;
            while (rel < -Math.PI) rel += Math.PI * 2;
            headYaw = (float) Math.max(-1.1, Math.min(1.1, rel));
            headPitch = (float) Math.max(-0.6, Math.min(0.7, Math.atan2(-d.getY(), Math.hypot(d.getX(), d.getZ())) - sLean));
        }
    }

    // ================================================================== Hollow: a shrouded wraith that lunges

    static final class Hollow extends TM {
        int lungeCd = 40, swingCd = 0, airborne, slash, flinch;
        boolean hitThisLunge;
        final Shroud body;

        Hollow(Trial t, Location at, boolean corrupt) {
            super(t, brain(at, 24 * t.hpScale, 0.31, 2, 0.1, 1.2, false), corrupt ? "Rotted Hollow" : "Hollow", corrupt ? 0xA45CFF : t.palette);
            rig = new Rig(brain);
            body = new Shroud(rig, 1f, corrupt ? "violet" : t.style == Trial.S_SPIRIT ? "cyan" : "gold");
            aura(brain, A_HOLLOW, corrupt ? 1 : 0);
        }

        @Override void animate() {
            Player t = target();
            if (t != null) body.lookAt(brain, t.getEyeLocation(), rig.yaw);
            float snap = 0.45f;
            body.lean = 0.08f; body.armL = 0.15f; body.armR = 0.15f; body.spread = 0.12f; body.curl = 0.25f;
            if (windup > 0 && windKind == 1) {           // gathering itself for the lunge: arms flung back, leaning in
                body.lean = 0.35f; body.armL = -2.1f; body.armR = -2.1f; body.spread = 0.35f; body.curl = 0.8f;
            } else if (windup > 0) {                    // raising its claw
                body.lean = -0.1f; body.armR = 2.7f; body.armL = 0.5f; body.curl = 0.9f;
            } else if (airborne > 0) {                  // reaching out in the leap
                body.lean = 0.55f; body.armL = 1.5f; body.armR = 1.6f; body.spread = 0.28f; body.curl = 0.1f;
                snap = 0.7f;
            }
            if (slash > 0) { slash--; body.armR = -0.7f; body.lean = 0.3f; snap = 0.85f; }
            if (flinch > 0) { flinch--; body.lean = -0.35f; }
            Vector vel = brain.getVelocity();
            body.pose(age, Math.hypot(vel.getX(), vel.getZ()), snap);
        }

        @Override void hurt(double dmg, Entity by) {
            super.hurt(dmg, by);
            flinch = 2;
            Fx.sound("entity.vex.hurt", 0.8, 0.5, brain);
        }

        @Override void ai() {
            Player t = target();
            if (t == null) { stop(); return; }
            double d = brain.getLocation().distance(t.getLocation());
            lungeCd--; swingCd--;
            if (airborne > 0) {
                airborne--;
                if (!hitThisLunge && d < 1.9) {
                    hitThisLunge = true;
                    slash = 3;
                    hit(t, 6, 0.6, 0.25);
                    fx(F_SLASH, t.getLocation().add(0, 1.1, 0), rgb, brain.getLocation().getYaw(), 2.2f, 20);
                    Fx.sound("entity.player.attack.sweep", 1, 0.7, t);
                }
                if (brain.isOnGround() && airborne < 14) airborne = 0;
                return;
            }
            if (windup > 0) {
                face(t.getLocation());
                stop();
                if (--windup == 0) {
                    if (windKind == 1) {
                        // the lunge
                        Vector to = t.getLocation().toVector().subtract(brain.getLocation().toVector()).setY(0);
                        if (to.lengthSquared() > 1e-4) to.normalize();
                        brain.setVelocity(to.multiply(Math.min(1.25, 0.35 + d * 0.13)).setY(0.42));
                        airborne = 20;
                        hitThisLunge = false;
                        Fx.sound("entity.phantom.swoop", 1, 0.55, brain);
                        Fx.sound("entity.vex.charge", 1, 0.5, brain);
                    } else if (d < 3) {
                        slash = 3;
                        hit(t, 5, 0.4, 0.15);
                        fx(F_SLASH, t.getLocation().add(0, 1.1, 0), rgb, brain.getLocation().getYaw(), 1.8f, -25);
                        Fx.sound("entity.player.attack.sweep", 1, 0.9, t);
                    }
                    calm();
                }
                return;
            }
            if (d > 3.5 && d < 9 && lungeCd <= 0 && brain.isOnGround() && brain.hasLineOfSight(t)) {
                lungeCd = 70 + (int) (Math.random() * 30);
                windup(1, 12);
                Fx.sound("entity.vex.ambient", 1, 0.45, brain);
                return;
            }
            if (d <= 2.2 && swingCd <= 0) {
                swingCd = 26;
                windup(2, 7);
                return;
            }
            chase(t, 1.15);
            if (age % 90 == 0) Fx.sound("ambient.soul_sand_valley.mood", 0.5, 1.4, brain);
        }
    }

    // ================================================================== Votive Knight: an empty suit of armour that still keeps its vow

    static final class Knight extends TM {
        int swingCd = 20, slamCd = 120, airborne;
        final List<Wave> waves = new ArrayList<>();

        Knight(Trial t, Location at, boolean corrupt) {
            super(t, brain(at, 55 * t.hpScale, 0.24, 9, 0.6, 1.08, false), corrupt ? "Fallen Knight" : "Votive Knight", corrupt ? 0xA45CFF : t.palette);
            TrimMaterial tm = corrupt ? TrimMaterial.AMETHYST : TrimMaterial.GOLD;
            dress(brain, armor(Material.IRON_HELMET, tm, TrimPattern.SPIRE, -1), armor(Material.IRON_CHESTPLATE, tm, TrimPattern.SPIRE, -1),
                    armor(Material.CHAINMAIL_LEGGINGS, tm, TrimPattern.SPIRE, -1), null, shiny(corrupt ? Material.NETHERITE_SWORD : Material.IRON_SWORD));
            aura(brain, A_KNIGHT, corrupt ? 1 : 0);
        }

        @Override void ai() {
            for (Iterator<Wave> it = waves.iterator(); it.hasNext(); ) if (!it.next().step(this)) it.remove();
            Player t = target();
            if (t == null) { stop(); return; }
            double d = brain.getLocation().distance(t.getLocation());
            swingCd--; slamCd--;
            if (airborne > 0) {
                airborne--;
                if (airborne < 16 && brain.isOnGround()) {
                    airborne = 0;
                    Location g = brain.getLocation();
                    waves.add(new Wave(g, 5.5, 14, 7, rgb));
                    fx(F_WAVE, g.clone().add(0, 0.1, 0), rgb, 5.5f, 14, 0);
                    Fx.sound("entity.generic.explode", 0.6, 1.4, g);
                    Fx.sound("block.anvil.land", 1, 0.5, g);
                    calm();
                }
                return;
            }
            if (windup > 0) {
                face(t.getLocation());
                stop();
                brain.setAggressive(true);
                if (--windup == 0) {
                    brain.setAggressive(false);
                    if (windKind == 1) {
                        brain.swingMainHand();
                        Location c = brain.getLocation().add(0, 1, 0);
                        fx(F_SLASH, c.clone().add(brain.getLocation().getDirection().setY(0).multiply(1.4)), rgb, brain.getLocation().getYaw(), 3.2f, 0);
                        Fx.sound("entity.player.attack.sweep", 1, 0.5, brain);
                        Fx.sound("item.trident.throw", 0.8, 0.6, brain);
                        for (Player p : around(brain.getLocation(), 3.4, 140)) hit(p, 8, 0.8, 0.3);
                        calm();
                    } else {
                        // up it goes, and comes down on the ground hard
                        Vector to = t.getLocation().toVector().subtract(brain.getLocation().toVector()).setY(0);
                        if (to.lengthSquared() > 1e-4) to.normalize().multiply(Math.min(0.7, d * 0.08));
                        brain.setVelocity(to.setY(0.62));
                        airborne = 30;
                        Fx.sound("entity.iron_golem.attack", 1, 0.5, brain);
                    }
                }
                return;
            }
            if (slamCd <= 0 && d < 9) {
                slamCd = 150 + (int) (Math.random() * 60);
                windup(2, 22);
                fx(F_GLYPH, t.getLocation().add(0, 0.05, 0), rgb, 5.5f, 34, 0);
                Fx.sound("block.respawn_anchor.charge", 0.8, 0.6, brain);
                return;
            }
            if (d <= 3.2 && swingCd <= 0) {
                swingCd = 34;
                windup(1, 14);
                Fx.sound("item.armor.equip_iron", 1, 0.6, brain);
                return;
            }
            chase(t, 1.0);
            if (age % 60 == 0) Fx.sound("entity.zombie_villager.converted", 0.25, 0.5, brain);
        }
    }

    /** a ground shockwave rolling outwards: it only catches those standing on the ground (jump it) */
    static final class Wave {
        final Location c;
        final double max, dmg;
        final int ticks, rgb;
        int age;
        final Set<UUID> hit = new HashSet<>();

        Wave(Location c, double max, int ticks, double dmg, int rgb) { this.c = c.clone(); this.max = max; this.ticks = ticks; this.dmg = dmg; this.rgb = rgb; }

        boolean step(TM by) {
            age++;
            double r = max * age / ticks;
            for (Player p : by.trial.targets()) {
                if (hit.contains(p.getUniqueId())) continue;
                double d = flat(p.getLocation(), c), dy = p.getLocation().getY() - c.getY();
                if (Math.abs(d - r) > 0.9 || dy < -1.5 || dy > 1.2) continue;
                if (!p.isOnGround()) continue;   // jumped it
                hit.add(p.getUniqueId());
                by.hit(p, dmg, 0.6, 0.55);
            }
            return age < ticks;
        }
    }

    // ================================================================== Gleaner: a thief of light carrying part of your reward

    static final class Gleaner extends TM {
        final Location escape;
        int channel, blinkCd;
        final Shroud body;

        Gleaner(Trial t, Location at, Location escape, double share) {
            super(t, brain(at, 16 * t.hpScale, 0.34, 0, 0, 1.35, true), "Gleaner", 0xFFD25A);
            this.escape = escape;
            this.carry = share;
            rig = new Rig(brain);
            body = new Shroud(rig, 0.55f, "gold");
            Rig.Part star = rig.item(shiny(Material.NETHER_STAR), Rig.v(0, 0.8, 0.32), Rig.v(0.5, 0.5, 0.5));
            rig.bright(star).glow(star, 0xFFE27A);
            aura(brain, A_GLEANER, 0);
        }

        @Override void ai() {
            Location me = brain.getLocation();
            blinkCd--;
            Player near = target();
            double nd = near == null ? 99 : near.getLocation().distance(me);
            if (flat(me, escape) < 1.6) {
                // slipping out through its tear
                stop();
                if (channel == 0) { fx(F_CHARGE, me.clone().add(0, 0.8, 0), rgb, 1.4f, 30, 0); Fx.sound("block.portal.trigger", 0.6, 1.8, me); }
                if (++channel >= 30) {
                    trial.escaped(this);
                    fx(F_POP, me.clone().add(0, 0.8, 0), rgb, 1.2f, 0, 0);
                    Fx.sound("entity.enderman.teleport", 1, 1.6, me);
                    remove();
                }
                return;
            }
            channel = 0;
            Location go = escape;
            if (near != null && nd < 6) {
                // away from whoever is closest, still edging round towards its tear
                Vector away = me.toVector().subtract(near.getLocation().toVector()).setY(0);
                Vector toEsc = escape.toVector().subtract(me.toVector()).setY(0);
                if (away.lengthSquared() > 1e-4) away.normalize();
                if (toEsc.lengthSquared() > 1e-4) toEsc.normalize();
                Vector dir = away.multiply(1.2).add(toEsc);
                go = me.clone().add(dir.normalize().multiply(5));
                if (flat(go, trial.center) > trial.radius - 1) go = escape;
            }
            if (age - lastPath >= 5) { lastPath = age; brain.getPathfinder().moveTo(go, 1.35); }
            if (age % 4 == 0) fx(F_STREAK, me.clone().add(0, 0.6, 0), rgb, 0.15f, 0, 0);
            if (age % 40 == 0) Fx.sound("entity.allay.ambient_without_item", 0.6, 1.5, me);
        }

        @Override void hurt(double dmg, Entity by) {
            super.hurt(dmg, by);
            Fx.sound("entity.allay.hurt", 1, 1.3, brain);
            if (blinkCd > 0 || !U.chance(45)) return;
            blinkCd = 30;
            for (int i = 0; i < 8; i++) {
                double a = Math.random() * Math.PI * 2, r = U.rnd(3, 6);
                Location to = brain.getLocation().add(Math.cos(a) * r, 0.5, Math.sin(a) * r);
                if (flat(to, trial.center) > trial.radius - 1.5) continue;
                to = to.getWorld().getHighestBlockAt(to).getLocation().add(0.5, 1, 0.5);
                if (Math.abs(to.getY() - brain.getLocation().getY()) > 3) continue;
                ModNet.trialFx2(brain.getLocation().add(0, 0.6, 0), to.clone().add(0, 0.6, 0), F_STREAK, rgb, 0.5f);
                tp(brain, to);
                Fx.sound("entity.enderman.teleport", 0.6, 1.8, to);
                break;
            }
        }

        @Override void animate() {
            // hunched over its stolen light, clutching it to its chest as it runs
            Player t = target();
            if (t != null) body.lookAt(brain, t.getEyeLocation(), rig.yaw);
            body.lean = 0.45f; body.armL = 1.05f; body.armR = 1.05f; body.spread = -0.12f; body.curl = 0.9f;
            if (channel > 0) { body.lean = 0.1f; body.armL = 2.6f; body.armR = 2.6f; body.spread = 0.3f; }
            Vector vel = brain.getVelocity();
            body.pose(age, Math.hypot(vel.getX(), vel.getZ()) * 0.6, 0.5f);
            Rig.Part star = rig.parts.get(rig.parts.size() - 1);
            star.rot.set(new Quaternionf().rotateY(age * 0.25f));
            star.off.set(0, (float) (channel > 0 ? 1.55 : 0.78 + Math.sin(age * 0.2) * 0.04), channel > 0 ? 0.05f : 0.3f);
        }
    }

    // ================================================================== Echo: you, as the shrine remembers you

    static final class Echo extends TM {
        final Mannequin body;
        final UUID of;
        int nextHit, strafe = 1, flipAt, stepCd = 120;
        boolean critJump;

        Echo(Trial t, Location at, Player who) {
            super(t, brain(at, Math.max(20, who.getAttribute(Attribute.MAX_HEALTH).getValue()) * 1.5 * t.hpScale, 0.3, 0, 0.1, 1, false),
                    "Echo of " + who.getName(), 0xDDE6FF);
            this.of = who.getUniqueId();
            Mannequin m = CorruptionPaths.copy(who, at);
            this.body = m;
            if (m != null) {
                try { m.customName(net.kyori.adventure.text.Component.text("Echo of " + who.getName(), net.kyori.adventure.text.format.TextColor.color(0xC9D6FF))); } catch (Throwable ignored) {}
                BY_ID.put(m.getUniqueId(), this);
            }
            CorruptionPaths.mirrorStats((Zombie) brain, who, true);
            Core.setBase(brain, Attribute.MAX_HEALTH, brain.getAttribute(Attribute.MAX_HEALTH).getValue() * 1.5 * t.hpScale);
            brain.setHealth(brain.getAttribute(Attribute.MAX_HEALTH).getValue());
            aura(m != null ? m : brain, A_ECHO, 0);
        }

        @Override boolean alive() { return super.alive() && (body == null || body.isValid()); }

        @Override Player target() {
            Player o = Bukkit.getPlayer(of);
            if (o != null && trial.targets().contains(o)) return o;
            return super.target();
        }

        @Override void ai() {
            Player t = target();
            if (t == null) return;
            Location zl = brain.getLocation();
            Vector to = t.getLocation().toVector().subtract(zl.toVector()).setY(0);
            double d = to.length();
            if (d > 1e-3) to.multiply(1 / d);
            Player me = Bukkit.getPlayer(of);
            double speed = 1.6;
            try { if (me != null) speed = me.getAttribute(Attribute.ATTACK_SPEED).getValue(); } catch (Throwable ignored) {}
            int cd = (int) Math.max(7, Math.round(20 / Math.max(0.25, speed)));
            int ready = nextHit - age;
            stepCd--;
            // Mirror Step: it slips behind you
            if (stepCd <= 0 && d < 10 && d > 2) {
                stepCd = 140 + (int) (Math.random() * 60);
                Vector back = t.getLocation().getDirection().setY(0);
                if (back.lengthSquared() > 1e-4) back.normalize();
                Location to2 = t.getLocation().subtract(back.multiply(1.8));
                to2.setY(t.getLocation().getY());
                if (to2.getBlock().isPassable() && to2.clone().add(0, 1, 0).getBlock().isPassable()) {
                    ModNet.trialFx2(zl.clone().add(0, 1, 0), to2.clone().add(0, 1, 0), F_STREAK, rgb, 0.6f);
                    tp(brain, to2);
                    Fx.sound("entity.illusioner.mirror_move", 1, 0.8, to2);
                    nextHit = Math.min(nextHit, age + 4);
                }
            }
            boolean ground = brain.isOnGround();
            if (d > 2.9 || !brain.hasLineOfSight(t)) {
                critJump = false;
                chase(t, d > 7 ? 1.45 : 1.25);
                if (ground && d > 5 && age % 12 == 0 && brain.hasLineOfSight(t)) brain.setVelocity(to.clone().multiply(0.5).setY(0.42));
            } else {
                stop();
                if (age >= flipAt) { strafe = -strafe; flipAt = age + 15 + (int) (Math.random() * 30); }
                if (ground) {
                    double want = ready <= 4 ? 2.0 : 2.6;
                    Vector v = new Vector(-to.getZ(), 0, to.getX()).multiply(0.17 * strafe)
                            .add(to.clone().multiply(Math.max(-0.2, Math.min(0.2, (d - want) * 0.35))));
                    if (ready <= 5 && ready >= 2 && !critJump && Math.random() < 0.7) { critJump = true; v.add(to.clone().multiply(0.12)); v.setY(0.42); }
                    else v.setY(brain.getVelocity().getY());
                    brain.setVelocity(v);
                }
            }
            boolean falling = !ground && brain.getVelocity().getY() < -0.05;
            // a player's reach: 3 blocks from its eyes to the edge of your hitbox, with nothing in between
            double reach = reachTo(t);
            if (ready <= 0 && reach <= 2.85 && brain.hasLineOfSight(t) && (!critJump || falling || ground)) {
                nextHit = age + cd;
                boolean crit = falling;
                critJump = false;
                if (body != null) try { body.swingMainHand(); } catch (Throwable ignored) {}
                hit(t, weaponDamage() * (crit ? 1.5 : 1), 0.4, 0.1);
                Location at = t.getLocation().add(0, 1.1, 0);
                fx(F_SLASH, at, rgb, zl.getYaw(), crit ? 2.2f : 1.6f, crit ? 30 : -15);
                Fx.sound(crit ? "entity.player.attack.crit" : "entity.player.attack.strong", 1, 0.8, at);
            }
            // the body rides the brain, looking at you
            Location bl = brain.getLocation();
            Vector look = t.getEyeLocation().toVector().subtract(bl.clone().add(0, 1.6, 0).toVector());
            if (look.lengthSquared() > 1e-4) bl.setDirection(look);
            if (body != null && body.isValid()) body.teleport(bl);
        }

        /** from its eyes to the nearest point of your hitbox */
        double reachTo(Player t) {
            org.bukkit.util.BoundingBox bb = t.getBoundingBox();
            Vector e = brain.getEyeLocation().toVector();
            double x = Math.max(bb.getMinX(), Math.min(e.getX(), bb.getMaxX()));
            double y = Math.max(bb.getMinY(), Math.min(e.getY(), bb.getMaxY()));
            double z = Math.max(bb.getMinZ(), Math.min(e.getZ(), bb.getMaxZ()));
            return e.distance(new Vector(x, y, z));
        }

        /** what your weapon would deal (its base damage, sharpness, strength), as if you swung it */
        double weaponDamage() {
            ItemStack w = body != null ? body.getEquipment().getItemInMainHand() : null;
            Material m = w == null ? Material.AIR : w.getType();
            String n = m.name();
            double base;
            if (n.endsWith("_SWORD")) base = n.startsWith("NETHERITE") ? 8 : n.startsWith("DIAMOND") ? 7 : n.startsWith("IRON") ? 6 : n.startsWith("STONE") || n.startsWith("COPPER") ? 5 : 4;
            else if (n.endsWith("_AXE")) base = n.startsWith("NETHERITE") ? 10 : n.startsWith("DIAMOND") || n.startsWith("IRON") || n.startsWith("STONE") ? 9 : 7;
            else if (m == Material.MACE) base = 6;
            else if (m == Material.TRIDENT) base = 9;
            else if (n.endsWith("_SPEAR")) base = n.startsWith("NETHERITE") ? 6 : n.startsWith("DIAMOND") ? 5 : 4;
            else base = 2;
            if (w != null) {
                int sh = w.getEnchantmentLevel(org.bukkit.enchantments.Enchantment.SHARPNESS);
                if (sh > 0) base += 0.5 * sh + 0.5;
            }
            Player me = Bukkit.getPlayer(of);
            if (me != null) {
                PotionEffect str = me.getPotionEffect(PotionEffectType.STRENGTH);
                if (str != null) base += 3 * (str.getAmplifier() + 1);
            }
            return Math.max(4, base);
        }

        @Override void die() {
            super.die();
            if (body != null) { BY_ID.remove(body.getUniqueId()); Fx.sound("entity.illusioner.mirror_move", 1, 1.4, body.getLocation()); body.remove(); }
        }

        @Override void remove() {
            if (body != null) { BY_ID.remove(body.getUniqueId()); body.remove(); }
            super.remove();
        }
    }

    // ================================================================== the Rival: a spirit wielding the authority that opposes yours

    static final String[] RIVAL_NAME = {"", "Crimson Revenant", "Cinder Tyrant", "Storm Herald", "Thornmother", "Hierophant of Rot"};
    static final int[] RIVAL_RGB = {0, 0xFF2A2A, 0xFF8A2B, 0x8FD8FF, 0x5BFF3A, 0xA55BFF};

    /** the authority each one faces: Wrath meets Life, Life meets Corruption, Corruption meets Sky, Sky meets Heat, Heat meets Wrath */
    static int rivalOf(int auth) {
        return switch (auth) { case 1 -> 4; case 4 -> 5; case 5 -> 3; case 3 -> 2; case 2 -> 1; default -> 1 + (int) (Math.random() * 5); };
    }

    static final class Rival extends TM {
        final int kind;
        int swingCd = 20, abilityCd = 60, ability2Cd = 140, beamFor;
        Location beamEnd;
        final List<Location> marks = new ArrayList<>();
        int markFor;

        Rival(Trial t, Location at, int kind) {
            super(t, brain(at, 120 * t.hpScale, 0.25, 10, 0.7, 1.3, false), RIVAL_NAME[kind], RIVAL_RGB[kind]);
            this.kind = kind;
            switch (kind) {
                case 1 -> dress(brain, armor(Material.NETHERITE_HELMET, TrimMaterial.REDSTONE, TrimPattern.RIB, -1),
                        armor(Material.NETHERITE_CHESTPLATE, TrimMaterial.REDSTONE, TrimPattern.RIB, -1),
                        armor(Material.NETHERITE_LEGGINGS, TrimMaterial.REDSTONE, TrimPattern.RIB, -1), null, shiny(Material.NETHERITE_SWORD));
                case 2 -> dress(brain, armor(Material.GOLDEN_HELMET, TrimMaterial.QUARTZ, TrimPattern.SNOUT, -1),
                        armor(Material.GOLDEN_CHESTPLATE, TrimMaterial.QUARTZ, TrimPattern.SNOUT, -1),
                        armor(Material.GOLDEN_LEGGINGS, TrimMaterial.QUARTZ, TrimPattern.SNOUT, -1), null, shiny(Material.BLAZE_ROD));
                case 3 -> dress(brain, armor(Material.DIAMOND_HELMET, TrimMaterial.LAPIS, TrimPattern.FLOW, -1),
                        armor(Material.DIAMOND_CHESTPLATE, TrimMaterial.LAPIS, TrimPattern.FLOW, -1),
                        armor(Material.CHAINMAIL_LEGGINGS, TrimMaterial.LAPIS, TrimPattern.FLOW, -1), null, shiny(Material.TRIDENT));
                case 4 -> dress(brain, armor(Material.LEATHER_HELMET, TrimMaterial.EMERALD, TrimPattern.WILD, 0x3E7A2A),
                        armor(Material.LEATHER_CHESTPLATE, TrimMaterial.EMERALD, TrimPattern.WILD, 0x2F5E22),
                        armor(Material.LEATHER_LEGGINGS, TrimMaterial.EMERALD, TrimPattern.WILD, 0x2F5E22), null, shiny(Material.IRON_HOE));
                default -> dress(brain, armor(Material.NETHERITE_HELMET, TrimMaterial.AMETHYST, TrimPattern.VEX, -1),
                        armor(Material.NETHERITE_CHESTPLATE, TrimMaterial.AMETHYST, TrimPattern.VEX, -1),
                        armor(Material.NETHERITE_LEGGINGS, TrimMaterial.AMETHYST, TrimPattern.VEX, -1), null, shiny(Material.NETHERITE_HOE));
            }
            rig = new Rig(brain);
            // a crown of its authority floating over its head
            Material crown = switch (kind) { case 1 -> Material.REDSTONE_TORCH; case 2 -> Material.BLAZE_POWDER; case 3 -> Material.LIGHTNING_ROD;
                case 4 -> Material.FLOWERING_AZALEA_LEAVES; default -> Material.WITHER_ROSE; };
            for (int i = 0; i < 5; i++) {
                Rig.Part p = rig.item(new ItemStack(crown), Rig.v(0, 2.85, 0), Rig.v(0.38, 0.38, 0.38));
                rig.bright(p);
            }
            aura(brain, A_RIVAL, kind);
        }

        @Override boolean boss() { return true; }

        @Override void animate() {
            for (int i = 0; i < 5; i++) {
                Rig.Part p = rig.parts.get(i);
                double a = age * 0.06 + i * Math.PI * 2 / 5;
                p.off.set((float) Math.cos(a) * 0.55f, 2.85f + (float) Math.sin(age * 0.1 + i) * 0.06f, (float) Math.sin(a) * 0.55f);
                p.rot.set(new Quaternionf().rotateY((float) -a));
            }
        }

        @Override void ai() {
            Player t = target();
            if (t == null) { stop(); return; }
            Location me = brain.getLocation();
            double d = me.distance(t.getLocation());
            swingCd--; abilityCd--; ability2Cd--;
            // telegraphed marks on the ground going off
            if (markFor > 0 && --markFor == 0) { strikeMarks(); marks.clear(); }
            if (beamFor > 0) { beamTick(t); return; }
            if (windup > 0) {
                face(t.getLocation());
                stop();
                brain.setAggressive(true);
                if (windup % 4 == 0) fx(F_CHARGE, eye(brain).add(me.getDirection().multiply(0.6)), rgb, 1.0f, 6, 0);
                if (--windup == 0) { brain.setAggressive(false); release(t, d); calm(); }
                return;
            }
            if (abilityCd <= 0 && d < 16) { abilityCd = 120 + (int) (Math.random() * 40); windup(1, 20); Fx.sound("block.beacon.power_select", 1, 0.5, me); return; }
            if (ability2Cd <= 0 && d < 16) { ability2Cd = 200 + (int) (Math.random() * 60); windup(2, 14); Fx.sound("block.respawn_anchor.charge", 1, 0.7, me); return; }
            if (d <= 3.4 && swingCd <= 0) {
                swingCd = 28;
                brain.swingMainHand();
                fx(F_SLASH, me.clone().add(0, 1.2, 0).add(me.getDirection().setY(0).multiply(1.3)), rgb, me.getYaw(), 3f, 10);
                Fx.sound("entity.player.attack.sweep", 1, 0.6, me);
                for (Player p : around(me, 3.6, 130)) hit(p, 8, 0.7, 0.25);
                return;
            }
            chase(t, 1.1);
        }

        /** its two powers, by authority */
        void release(Player t, double d) {
            Location me = brain.getLocation(), e = eye(brain);
            switch (kind) {
                case 1 -> {
                    if (windKind == 1) {
                        // Crimson Ray along where you stood
                        Vector dir = t.getEyeLocation().toVector().subtract(e.toVector()).normalize();
                        beamEnd = e.clone().add(dir.multiply(18));
                        ModNet.beam(e, beamEnd, 14, 1f);
                        ModNet.impact(beamEnd, 1f);
                        for (Player p : trial.targets()) if (lineDist(e, beamEnd, p.getLocation().add(0, 1, 0)) < 1.3) hit(p, 11, 0.6, 0.2);
                        Fx.sound("entity.warden.sonic_boom", 0.7, 1.4, me);
                    } else {
                        // it blinks to you and strikes
                        Location to = t.getLocation().subtract(t.getLocation().getDirection().setY(0).normalize().multiply(1.6));
                        if (to.getBlock().isPassable()) {
                            ModNet.blink(me.clone().add(0, 1, 0), to.clone().add(0, 1, 0));
                            tp(brain, to);
                            face(t.getLocation());
                            brain.swingMainHand();
                            hit(t, 9, 0.9, 0.3);
                            ModNet.burst(t.getLocation().add(0, 1, 0), 1f);
                            Fx.sound("entity.player.attack.crit", 1, 0.6, t);
                        }
                    }
                }
                case 2 -> {
                    if (windKind == 1) {
                        // a volley of fire
                        for (int i = 0; i < 3; i++) {
                            final int k = i;
                            dev.authoritysmp.core.Sched.later(i * 6L, () -> {
                                if (!alive()) return;
                                Location a = eye(brain), b = t.getLocation().add(U.rnd(-0.6, 0.6), 1, U.rnd(-0.6, 0.6));
                                ModNet.fireShot(a, b);
                                Fx.sound("entity.blaze.shoot", 1, 0.7 + k * 0.1, a);
                                for (Player p : around(b, 1.8, 360)) { hit(p, 4, 0.3, 0.2); p.setFireTicks(Math.max(p.getFireTicks(), 60)); }
                            });
                        }
                    } else {
                        // ice bursting up under everyone
                        for (Player p : trial.targets()) mark(p.getLocation(), 2.6);
                        markFor = 26;
                    }
                }
                case 3 -> {
                    if (windKind == 1) {
                        // lightning called down
                        for (Player p : trial.targets()) {
                            mark(p.getLocation(), 2.3);
                            mark(p.getLocation().add(U.rnd(-4, 4), 0, U.rnd(-4, 4)), 2.3);
                        }
                        markFor = 24;
                        Fx.sound("item.trident.thunder", 0.5, 1.4, me);
                    } else {
                        // arcs jumping between whoever stands close
                        Location from = e;
                        int n = 0;
                        for (Player p : trial.targets()) {
                            if (p.getLocation().distance(me) > 12 || n++ >= 3) continue;
                            ModNet.arc(from, p.getLocation().add(0, 1, 0));
                            from = p.getLocation().add(0, 1, 0);
                            hit(p, 5, 0.2, 0.15);
                            U.potion(p, PotionEffectType.SLOWNESS, 2, 30);
                        }
                        Fx.sound("entity.lightning_bolt.impact", 0.8, 1.6, me);
                    }
                }
                case 4 -> {
                    if (windKind == 1) {
                        // briars burst up round you
                        Location c = t.getLocation();
                        ModNet.briar(c, 3.2, 70, 10);
                        Fx.sound("block.sweet_berry_bush.place", 1, 0.5, c);
                        for (Player p : around(c, 3.2, 360)) { hit(p, 5, 0, 0); U.potion(p, PotionEffectType.SLOWNESS, 4, 50); U.potion(p, PotionEffectType.POISON, 1, 60); }
                    } else {
                        // it mends itself
                        double max = brain.getAttribute(Attribute.MAX_HEALTH).getValue();
                        brain.setHealth(Math.min(max, brain.getHealth() + max * 0.12));
                        fx(F_HEAL, me.clone().add(0, 1.2, 0), rgb, 2f, 0, 0);
                        Fx.sound("block.azalea_leaves.place", 1, 0.6, me);
                        Fx.sound("entity.player.levelup", 0.4, 1.6, me);
                    }
                }
                default -> {
                    if (windKind == 1) {
                        Location c = t.getLocation();
                        ModNet.decay(c, rgb, 100);
                        Fx.sound("block.sculk_catalyst.bloom", 1, 0.6, c);
                        for (Player p : around(c, 3.5, 360)) { U.potion(p, PotionEffectType.WITHER, 2, 80); U.potion(p, PotionEffectType.POISON, 2, 60); }
                    } else {
                        for (int i = 0; i < 2; i++) trial.spawn(new Wisp(trial, me.clone().add(U.rnd(-1.5, 1.5), 2, U.rnd(-1.5, 1.5)), true));
                        Fx.sound("entity.evoker.prepare_summon", 1, 0.6, me);
                    }
                }
            }
        }

        void mark(Location at, double r) {
            Location g = at.clone();
            g.setY(at.getWorld().getHighestBlockYAt(at) + 1.05);
            if (Math.abs(g.getY() - at.getY()) > 4) g.setY(at.getY() + 0.05);
            marks.add(g);
            fx(F_GLYPH, g, rgb, (float) r, 24, 0);
        }

        void strikeMarks() {
            for (Location g : marks) {
                if (kind == 3) {
                    ModNet.bolt(g.clone().add(0, 30, 0), g, 2);
                    ModNet.shock(g, true);
                    for (Player p : around(g, 2.3, 360)) hit(p, 9, 0.4, 0.5);
                    g.getWorld().playSound(g, org.bukkit.Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.8f, 1.2f);
                } else {
                    for (int i = 0; i < 5; i++) {
                        double a = i * Math.PI * 2 / 5 + Math.random();
                        org.joml.Vector3f dir = new org.joml.Vector3f((float) Math.cos(a) * 0.35f, 1f, (float) Math.sin(a) * 0.35f).normalize();
                        ModNet.frostSpike(g.clone().add(Math.cos(a) * 0.6, 0, Math.sin(a) * 0.6), dir, 2.2f, 0.35f, 40);
                    }
                    for (Player p : around(g, 2.6, 360)) { hit(p, 7, 0, 0.6); U.potion(p, PotionEffectType.SLOWNESS, 3, 60); p.setFreezeTicks(140); }
                    g.getWorld().playSound(g, org.bukkit.Sound.BLOCK_GLASS_BREAK, 1f, 0.6f);
                }
            }
        }

        void beamTick(Player t) { beamFor--; }
    }

    static double lineDist(Location a, Location b, Location p) {
        Vector ab = b.toVector().subtract(a.toVector()), ap = p.toVector().subtract(a.toVector());
        double len2 = ab.lengthSquared();
        double k = len2 < 1e-6 ? 0 : Math.max(0, Math.min(1, ap.dot(ab) / len2));
        return a.toVector().add(ab.multiply(k)).distance(p.toVector());
    }

    // ================================================================== Offering Golem: what you gave, turned against you

    static final class Offering extends TM {
        final List<ItemStack> items;
        final int[] regrow;
        int hurlCd = 50, slamCd = 140, airborne;
        final List<Thrown> thrown = new ArrayList<>();
        final List<Wave> waves = new ArrayList<>();

        Offering(Trial t, Location at, List<ItemStack> offered) {
            super(t, brain(at, 80 * t.hpScale, 0.22, 6, 0.8, 1.35, false), "Corrupted Offering", 0x8A3CFF);
            rig = new Rig(brain);
            items = new ArrayList<>();
            List<ItemStack> pool = new ArrayList<>(offered);
            if (pool.isEmpty()) pool.add(new ItemStack(Material.DIAMOND));
            for (int i = 0; i < 10; i++) {
                ItemStack it = pool.get(i % pool.size()).clone();
                it.setAmount(1);
                items.add(it);
                Rig.Part p = rig.item(it, Rig.v(0, 1.4, 0), Rig.v(0.6, 0.6, 0.6));
                p.followYaw = false;
            }
            regrow = new int[items.size()];
            aura(brain, A_OFFERING, 0);
        }

        @Override boolean boss() { return true; }

        @Override void animate() {
            for (int i = 0; i < rig.parts.size(); i++) {
                Rig.Part p = rig.parts.get(i);
                boolean inner = i % 2 == 0;
                double a = age * (inner ? 0.09 : -0.06) + i * Math.PI * 2 / rig.parts.size() * 2;
                double r = inner ? 0.8 : 1.35, y = (inner ? 1.55 : 1.15) + Math.sin(age * 0.08 + i) * 0.18;
                if (windup > 0) r *= 0.75;
                p.off.set((float) (Math.cos(a) * r), (float) y, (float) (Math.sin(a) * r));
                p.rot.set(new Quaternionf().rotateY((float) (age * 0.1 + i)).rotateX((float) Math.sin(age * 0.07 + i) * 0.5f));
                p.hidden = regrow[i] > 0;
            }
        }

        @Override void ai() {
            for (int i = 0; i < regrow.length; i++) if (regrow[i] > 0) regrow[i]--;
            for (Iterator<Thrown> it = thrown.iterator(); it.hasNext(); ) if (!it.next().step(this)) it.remove();
            for (Iterator<Wave> it = waves.iterator(); it.hasNext(); ) if (!it.next().step(this)) it.remove();
            Player t = target();
            if (t == null) { stop(); return; }
            double d = brain.getLocation().distance(t.getLocation());
            hurlCd--; slamCd--;
            if (airborne > 0) {
                airborne--;
                if (airborne < 16 && brain.isOnGround()) {
                    airborne = 0;
                    waves.add(new Wave(brain.getLocation(), 6, 16, 7, rgb));
                    fx(F_WAVE, brain.getLocation().add(0, 0.1, 0), rgb, 6, 16, 0);
                    Fx.sound("block.anvil.land", 1, 0.4, brain);
                    calm();
                }
                return;
            }
            if (windup > 0) {
                face(t.getLocation());
                stop();
                if (--windup == 0) {
                    if (windKind == 1) hurl(t);
                    else { brain.setVelocity(new Vector(0, 0.6, 0)); airborne = 30; }
                    calm();
                }
                return;
            }
            if (slamCd <= 0 && d < 6) { slamCd = 160; windup(2, 18); fx(F_GLYPH, brain.getLocation().add(0, 0.05, 0), rgb, 6, 30, 0); return; }
            if (hurlCd <= 0 && d < 20) { hurlCd = 30 + (int) (Math.random() * 25); windup(1, 10); Fx.sound("entity.illusioner.prepare_mirror", 0.8, 0.7, brain); return; }
            if (d > 5) chase(t, 1.0); else stop();
        }

        void hurl(Player t) {
            int pick = -1;
            for (int i = 0; i < regrow.length; i++) if (regrow[i] <= 0) { pick = i; break; }
            if (pick < 0) return;
            regrow[pick] = 70;
            Rig.Part part = rig.parts.get(pick);
            Location from = brain.getLocation().add(part.off.x, part.off.y, part.off.z);
            Location to = t.getLocation().add(t.getVelocity().clone().multiply(6)).add(0, 0.5, 0);
            final ItemStack flung = items.get(pick);
            ItemDisplay d = from.getWorld().spawn(from, ItemDisplay.class, x -> {
                x.setItemStack(flung);
                x.setPersistent(false);
                x.setTeleportDuration(1);
                x.setBrightness(new Display.Brightness(15, 15));
                x.setGlowing(true);
                x.setGlowColorOverride(Color.fromRGB(0x8A3CFF));
                x.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(), new Quaternionf(), new org.joml.Vector3f(0.9f, 0.9f, 0.9f), new Quaternionf()));
            });
            thrown.add(new Thrown(d, from, to, 16));
            fx(F_GLYPH, to.clone().subtract(0, 0.45, 0), rgb, 1.8f, 16, 0);
            Fx.sound("entity.witch.throw", 1, 0.6, from);
        }

        int regrowIndex(int i) { return i; }

        @Override void die() {
            for (Thrown th : thrown) th.d.remove();
            super.die();
            Location at = brain.getLocation().add(0, 1.4, 0);
            for (ItemStack it : items) Fx.draw(12, Particle.ITEM, at, U.vec(0.6, 0.6, 0.6), 0.25, it, false);
        }

        @Override void remove() {
            for (Thrown th : thrown) th.d.remove();
            super.remove();
        }
    }

    /** a thing hurled along an arc that bursts where it lands */
    static final class Thrown {
        final ItemDisplay d;
        final Location a, b;
        final int ticks;
        int age;

        Thrown(ItemDisplay d, Location a, Location b, int ticks) { this.d = d; this.a = a; this.b = b; this.ticks = ticks; }

        boolean step(TM by) {
            age++;
            double k = (double) age / ticks;
            Location at = a.clone().add(b.clone().subtract(a).toVector().multiply(k)).add(0, Math.sin(k * Math.PI) * 3, 0);
            if (d.isValid()) {
                d.teleport(at);
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(1);
                d.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(), new Quaternionf().rotateXYZ(age * 0.5f, age * 0.3f, 0),
                        new org.joml.Vector3f(0.9f, 0.9f, 0.9f), new Quaternionf()));
            }
            if (age % 2 == 0) fx(F_STREAK, at, by.rgb, 0.2f, 0, 0);
            if (age >= ticks) {
                fx(F_POP, b, by.rgb, 1.4f, 0, 0);
                Fx.sound("entity.generic.explode", 0.5, 1.6, b);
                for (Player p : by.around(b, 1.9, 360)) by.hit(p, 6, 0.5, 0.35);
                d.remove();
                return false;
            }
            return true;
        }
    }

    // ================================================================== Keeper of the Shrine: the one who decides if you are worthy

    static final class Keeper extends TM {
        int swingCd = 40, slamCd = 160, shardCd = 120, judgeCd = 100, beamCd = 160, airborne, phase = 1, dieFor;
        final List<Wave> waves = new ArrayList<>();
        final int[] shardGone = new int[4];
        final List<Location> marks = new ArrayList<>();
        int markFor, beamFor;
        double beamYaw0;
        boolean summoned;

        Keeper(Trial t, Location at) {
            super(t, brain(at, 420 * t.hpScale, 0.22, 12, 1, 2.6, false), "Keeper of the Shrine", t.palette);
            TrimMaterial tm = TrimMaterial.GOLD;
            dress(brain, armor(Material.NETHERITE_HELMET, tm, TrimPattern.SILENCE, -1), armor(Material.NETHERITE_CHESTPLATE, tm, TrimPattern.SILENCE, -1),
                    armor(Material.NETHERITE_LEGGINGS, tm, TrimPattern.SILENCE, -1), armor(Material.NETHERITE_BOOTS, tm, TrimPattern.SILENCE, -1),
                    shiny(Material.NETHERITE_SWORD));
            rig = new Rig(brain);
            // a crown of light over its head
            for (int i = 0; i < 8; i++) {
                Rig.Part p = rig.block(Material.END_ROD.createBlockData(), Rig.v(0, 5.6, 0), new Quaternionf(), Rig.v(0.5, 0.9, 0.5));
                rig.bright(p);
            }
            // its heart: a beacon, burning in its chest
            Rig.Part heart = rig.block(Material.BEACON.createBlockData(), Rig.v(-0.3, 3.05, -0.15), new Quaternionf(), Rig.v(0.6, 0.6, 0.6));
            rig.bright(heart).glow(heart, t.palette);
            // four shards that it hurls
            for (int i = 0; i < 4; i++) {
                Rig.Part p = rig.item(new ItemStack(Material.AMETHYST_CLUSTER), Rig.v(0, 3.4, 0), Rig.v(1.1, 1.1, 1.1));
                p.followYaw = false;
                rig.bright(p).glow(p, t.palette);
            }
            aura(brain, A_KEEPER, 0);
        }

        @Override boolean boss() { return true; }

        @Override void animate() {
            for (int i = 0; i < 8; i++) {
                Rig.Part p = rig.parts.get(i);
                double a = age * 0.03 + i * Math.PI * 2 / 8;
                float r = 0.7f;
                // block displays draw from their corner: shift by half their size to centre them
                p.off.set((float) Math.cos(a) * r - 0.25f, 5.55f + (float) Math.sin(age * 0.12 + i) * 0.05f, (float) Math.sin(a) * r - 0.25f);
                p.rot.set(new Quaternionf().rotateZ((float) Math.cos(a) * 0.25f).rotateX((float) -Math.sin(a) * 0.25f));
            }
            Rig.Part heart = rig.parts.get(8);
            float pulse = 1 + (float) Math.sin(age * (trial.enraged ? 0.45 : 0.2)) * 0.08f;
            heart.scale.set(0.6f * pulse);
            // block displays grow from their corner: keep its middle in the chest as it beats
            heart.off.set(-0.3f * pulse, 3.05f - 0.3f * pulse + 0.3f, -0.3f * pulse + 0.15f);
            for (int i = 0; i < 4; i++) {
                Rig.Part p = rig.parts.get(9 + i);
                double a = age * 0.05 + i * Math.PI / 2;
                p.off.set((float) Math.cos(a) * 3.1f, 3.2f + (float) Math.sin(age * 0.09 + i * 1.7) * 0.4f, (float) Math.sin(a) * 3.1f);
                p.rot.set(new Quaternionf().rotateY((float) -a).rotateZ(0.4f));
                p.hidden = shardGone[i] > 0;
            }
            if (dieFor > 0) {
                // falling apart
                float k = 1 - dieFor / 50f;
                for (Rig.Part p : rig.parts) { p.off.y -= k * k * 4; p.rot.mul(new Quaternionf().rotateX(k * 1.3f)); }
            }
        }

        @Override void tick() {
            if (dieFor > 0) {
                age++;
                dieFor--;
                if (age % 2 == 0) { rig.rest(); animate(); rig.push(); }
                if (dieFor % 6 == 0) {
                    Location at = brain.getLocation().add(U.rnd(-1.5, 1.5), U.rnd(1, 5), U.rnd(-1.5, 1.5));
                    fx(F_POP, at, rgb, 1.6f, 0, 0);
                    Fx.sound("block.amethyst_block.break", 1, 0.5, at);
                }
                if (dieFor == 0) {
                    Location at = brain.getLocation().add(0, 3, 0);
                    fx(F_POP, at, rgb, 5f, 0, 0);
                    fx(F_PILLAR, brain.getLocation(), rgb, 3f, 0, 0);
                    Fx.sound("entity.wither.death", 0.6, 1.4, at);
                    Fx.sound("block.beacon.deactivate", 1.5, 0.5, at);
                    brain.setHealth(0);
                }
                return;
            }
            super.tick();
        }

        /** it doesn't fall at once: it comes apart */
        boolean collapse() {
            if (dieFor > 0) return true;
            dieFor = 50;
            dying = true;
            stop();
            brain.setInvulnerable(true);
            ModNet.trialMobState(brain, 4);
            Fx.sound("entity.elder_guardian.curse", 1, 0.5, brain);
            Fx.sound("block.respawn_anchor.deplete", 1.5, 0.5, brain);
            return true;
        }

        @Override void ai() {
            for (Iterator<Wave> it = waves.iterator(); it.hasNext(); ) if (!it.next().step(this)) it.remove();
            for (int i = 0; i < 4; i++) if (shardGone[i] > 0) shardGone[i]--;
            double frac = brain.getHealth() / brain.getAttribute(Attribute.MAX_HEALTH).getValue();
            if (phase == 1 && frac < 0.6) {
                phase = 2;
                ModNet.trialMobState(brain, 2);
                Fx.sound("entity.warden.roar", 1, 1.2, brain);
                trial.banner("ᴛʜᴇ ᴋᴇᴇᴘᴇʀ ᴊᴜᴅɢᴇs");
                if (!summoned) {
                    summoned = true;
                    for (int i = 0; i < 3; i++) trial.spawn(new Wisp(trial, brain.getLocation().add(U.rnd(-3, 3), 4, U.rnd(-3, 3)), false));
                }
            }
            if (phase == 2 && frac < 0.3) {
                phase = 3;
                trial.enraged = true;
                ModNet.trialMobState(brain, 3);
                Fx.sound("entity.ender_dragon.growl", 1, 0.7, brain);
                trial.banner("ᴛʜᴇ ᴋᴇᴇᴘᴇʀ ʙᴜʀɴs");
                Core.setBase(brain, Attribute.MOVEMENT_SPEED, 0.27);
            }
            if (markFor > 0 && --markFor == 0) {
                for (Location g : marks) {
                    fx(F_PILLAR, g, rgb, 2.6f, 0, 0);
                    g.getWorld().playSound(g, org.bukkit.Sound.ENTITY_GENERIC_EXPLODE, 0.6f, 1.6f);
                    g.getWorld().playSound(g, org.bukkit.Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.8f);
                    for (Player p : around(g, 2.6, 360)) hit(p, 13, 0.3, 0.7);
                }
                marks.clear();
            }
            if (beamFor > 0) { beam(); return; }
            Player t = target();
            if (t == null) { stop(); return; }
            Location me = brain.getLocation();
            double d = me.distance(t.getLocation());
            swingCd--; slamCd--; shardCd--; judgeCd--; beamCd--;
            if (airborne > 0) {
                airborne--;
                if (airborne < 18 && brain.isOnGround()) {
                    airborne = 0;
                    waves.add(new Wave(me, 13, 26, 10, rgb));
                    fx(F_WAVE, me.clone().add(0, 0.1, 0), rgb, 13, 26, 0);
                    Fx.sound("entity.generic.explode", 1, 0.6, me);
                    Fx.sound("entity.warden.attack_impact", 1.5, 0.5, me);
                    calm();
                }
                return;
            }
            if (windup > 0) {
                face(t.getLocation());
                stop();
                brain.setAggressive(true);
                if (windup % 3 == 0) fx(F_CHARGE, me.clone().add(0, 3.1, 0), rgb, 2.2f, 6, 0);
                if (--windup == 0) { brain.setAggressive(false); release(t, d); if (beamFor <= 0) calm(); }
                return;
            }
            if (phase == 3 && beamCd <= 0) { beamCd = 220; windup(4, 34); Fx.sound("block.beacon.power_select", 2, 0.5, me); Fx.sound("entity.warden.sonic_charge", 2, 0.8, me); return; }
            if (phase >= 2 && judgeCd <= 0) { judgeCd = phase == 3 ? 110 : 160; windup(5, 16); Fx.sound("block.bell.use", 2, 0.5, me); return; }
            if (slamCd <= 0 && d < 12) { slamCd = phase == 3 ? 120 : 170; windup(2, 24); fx(F_GLYPH, me.clone().add(0, 0.05, 0), rgb, 13, 46, 0); Fx.sound("block.respawn_anchor.charge", 2, 0.5, me); return; }
            if (shardCd <= 0) { shardCd = phase == 3 ? 70 : 110; windup(3, 14); Fx.sound("block.amethyst_block.resonate", 2, 0.5, me); return; }
            if (d <= 6 && swingCd <= 0) { swingCd = phase == 3 ? 28 : 40; windup(1, phase == 3 ? 10 : 16); Fx.sound("item.armor.equip_netherite", 1.5, 0.5, me); return; }
            chase(t, 1.0);
            if (age % 50 == 0) Fx.sound("entity.warden.heartbeat", 1.5, 0.5, me);
        }

        void release(Player t, double d) {
            Location me = brain.getLocation();
            switch (windKind) {
                case 1 -> {
                    brain.swingMainHand();
                    fx(F_SLASH, me.clone().add(0, 2.4, 0).add(me.getDirection().setY(0).multiply(2.6)), rgb, me.getYaw(), 6.5f, 0);
                    Fx.sound("entity.player.attack.sweep", 2, 0.4, me);
                    Fx.sound("entity.wither.shoot", 0.6, 0.5, me);
                    for (Player p : around(me, 6.2, 150)) hit(p, 12, 1.2, 0.4);
                }
                case 2 -> {
                    Vector to = t.getLocation().toVector().subtract(me.toVector()).setY(0);
                    if (to.lengthSquared() > 1e-4) to.normalize().multiply(Math.min(0.6, d * 0.06));
                    brain.setVelocity(to.setY(0.75));
                    airborne = 34;
                    Fx.sound("entity.ravager.roar", 1.2, 0.6, me);
                }
                case 3 -> {
                    int i = 0;
                    for (Player p : trial.targets()) {
                        for (int k = 0; k < 2 && i < 4; k++, i++) {
                            if (shardGone[i] > 0) continue;
                            shardGone[i] = 80;
                            double a = age * 0.05 + i * Math.PI / 2;
                            Location from = me.clone().add(Math.cos(a) * 3.1, 3.2, Math.sin(a) * 3.1);
                            Location at = p.getLocation().add(U.rnd(-1, 1), 0.3, U.rnd(-1, 1));
                            fx(F_GLYPH, at.clone().subtract(0, 0.25, 0), rgb, 1.6f, 12 + k * 6, 0);
                            final Location fromF = from, atF = at;
                            dev.authoritysmp.core.Sched.later(12 + k * 6L, () -> {
                                if (!alive()) return;
                                ModNet.trialFx2(fromF, atF, F_STREAK, rgb, 0.8f);
                                fx(F_POP, atF, rgb, 1.5f, 0, 0);
                                Fx.sound("block.amethyst_cluster.break", 1.5, 0.6, atF);
                                for (Player q : around(atF, 1.7, 360)) hit(q, 7, 0.4, 0.3);
                            });
                        }
                    }
                }
                case 4 -> {
                    beamFor = 40;
                    Vector to = t.getLocation().toVector().subtract(me.toVector());
                    beamYaw0 = Math.atan2(to.getZ(), to.getX()) - Math.toRadians(70);
                    ModNet.trialMobState(brain, 3);
                }
                case 5 -> {
                    for (Player p : trial.targets()) {
                        markPillar(p.getLocation());
                        markPillar(p.getLocation().add(p.getVelocity().clone().multiply(10)));
                        if (phase == 3) markPillar(p.getLocation().add(U.rnd(-4, 4), 0, U.rnd(-4, 4)));
                    }
                    markFor = 30;
                }
                default -> {}
            }
        }

        void markPillar(Location at) {
            Location g = at.clone();
            g.setY(at.getWorld().getHighestBlockYAt(at) + 1.05);
            if (Math.abs(g.getY() - at.getY()) > 4) g.setY(at.getY() + 0.05);
            marks.add(g);
            fx(F_GLYPH, g, rgb, 2.6f, 30, 0);
        }

        /** the heart's beam, sweeping across the arena */
        void beam() {
            beamFor--;
            Location heart = brain.getLocation().add(0, 3.1, 0);
            double a = beamYaw0 + Math.toRadians(140) * (1 - beamFor / 40.0);
            Location end = heart.clone().add(Math.cos(a) * 22, -2.6, Math.sin(a) * 22);
            if (beamFor % 2 == 0) ModNet.trialFx2(heart, end, F_BEAM, 0xFF5A3A, 0.9f);
            if (beamFor % 4 == 0) for (Player p : trial.targets()) if (lineDist(heart, end, p.getLocation().add(0, 1, 0)) < 1.4) hit(p, 6, 0.3, 0.2);
            if (beamFor % 5 == 0) Fx.sound("block.beacon.ambient", 2, 1.8, heart);
            if (beamFor == 0) calm();
        }

        @Override void die() {
            super.die();
        }
    }

    // ================================================================== who's who in a trial

    static TM make(String what, Trial t, Location at) {
        return switch (what) {
            case "wisp" -> new Wisp(t, at.clone().add(0, 1.5, 0), t.style == Trial.S_CORRUPT);
            case "hollow" -> new Hollow(t, at, t.style == Trial.S_CORRUPT);
            case "knight" -> new Knight(t, at, t.style == Trial.S_CORRUPT);
            case "keeper" -> new Keeper(t, at);
            default -> null;
        };
    }

    static void removePotion(LivingEntity e) { for (PotionEffect pe : e.getActivePotionEffects()) if (pe.getType() != PotionEffectType.INVISIBILITY) e.removePotionEffect(pe.getType()); }

    static BlockData data(Material m) { return m.createBlockData(); }
}
