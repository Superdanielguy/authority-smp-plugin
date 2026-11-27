package dev.authoritysmp.auth;

import dev.authoritysmp.Core;
import dev.authoritysmp.core.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

/** Port of life.sk (Authority 4). Briar Prison lives in LifeBriar. */
public final class Life implements Listener {

    // options
    static final int CHAIN_COST = 35, CHAIN_COOLDOWN = 150, CHAIN_WINDUP = 10, CHAIN_RANGE = 24;
    static final double CHAIN_SPEED = 1.5, CHAIN_REEL = 2, CHAIN_SOUND = 1;
    static final boolean CHAIN_MOBS = false;

    static String u(Entity e) { return D.u(e); }

    static boolean isAuth(Entity e) { return D.isAuth(e, 4); }

    static String cdKey(Entity e, int slot) { return D.cdKey(e, 4, slot); }

    static boolean cdLe(Entity e, int slot, double v) { return Vars.le(cdKey(e, slot), v); }

    static void setCd(Entity e, int slot, double v) { Vars.set(cdKey(e, slot), v); }

    static boolean lifeblood(Entity e) { return Vars.has("-ability..lifeblood::" + u(e)); }

    /** remove x elixir unless Lifeblood is running */
    static void pay(Player p, double x) { if (!lifeblood(p)) D.takeElixir(p, x); }

    static double cos(double d) { return Math.cos(Math.toRadians(d)); }

    static double sin(double d) { return Math.sin(Math.toRadians(d)); }

    static String biome(Entity e) { return Heat.biome(e); }

    static boolean any(String s, String... parts) {
        for (String x : parts) if (s.contains(x)) return true;
        return false;
    }

    static String name(Material m) { return m.name().toLowerCase(Locale.ROOT).replace('_', ' '); }

    static String name(Block b) { return name(b.getType()); }

    /** "%tags of x%" contains one of the parts */
    static final Map<Material, String> TAGS = new HashMap<>();

    static boolean tagsContain(Material m, String... parts) {
        String all = TAGS.computeIfAbsent(m, k -> {
            StringBuilder sb = new StringBuilder();
            for (Tag<Material> t : Bukkit.getTags(Tag.REGISTRY_BLOCKS, Material.class)) if (t.isTagged(k)) sb.append(t.getKey()).append(' ');
            for (Tag<Material> t : Bukkit.getTags(Tag.REGISTRY_ITEMS, Material.class)) if (t.isTagged(k)) sb.append(t.getKey()).append(' ');
            return sb.toString();
        });
        return any(all, parts);
    }

    /** the usual "loop-entity is not ..." checks of the Life attacks */
    static boolean valid(Entity owner, Entity en) {
        if (en == owner || D.trusted(owner, en)) return false;
        if (en instanceof Player pl && (pl.getGameMode() == GameMode.SPECTATOR || pl.getGameMode() == GameMode.CREATIVE)) return false;
        if (!U.alive(en)) return false;
        if (en instanceof Arrow || en instanceof Item || en instanceof Display || en instanceof ExperienceOrb) return false;
        return true;
    }

    /** location x north, y west, z above (Skript directions) */
    static Location nwu(Location l, double north, double west, double up) { return l.clone().add(-west, up, -north); }

    // ================================================================== actionbar

    public static void actionbar(Player p) {
        boolean[] f = {false};
        Sched.repeat(5, 5, i -> {
            if (!p.isOnline()) return false;
            step(p, f);
            return true;
        });
    }

    static void step(Player p, boolean[] f) {
        String uu = u(p);
        if (lifeblood(p)) Fx.dust(10, Fx.rgb(255, 70, 60), 1, Vec.above(p.getLocation(), 1), U.vec(0.3, 0.4, 0.3), 0, true);
        if (isAuth(p)) U.removePotion(p, PotionEffectType.WITHER);
        ItemStack tool = U.tool(p);
        if (Items.isAir(tool)) {
            if (D.skill(p, "life.skill.germination") && D.enabled(p, "life.germination")) {
                Txt.actionbar(p, "<##B6E962>Germination &a" + Shapes.returnElixir(Vars.integer(cdKey(p, 11)), 15) + " &7| &a" + Shapes.returnElixir(Vars.integer(cdKey(p, 12)), 15));
                f[0] = true;
            }
        } else if (Items.is(tool, Material.AMETHYST_SHARD)) {
            if (D.skill(p, "life.path.vitality") && D.enabled(p, "life.fracture")) {
                Txt.actionbar(p, "<##DE367A>Heart Fracture &a" + Shapes.returnElixir((int) Math.floor(U.cooldownSeconds(p, tool)), 35));
                f[0] = true;
            }
        } else if (Items.is(tool, Material.SWEET_BERRIES)) {
            if (D.skill(p, "life.skill.berrysnare") && D.enabled(p, "life.berrysnare")) {
                Txt.actionbar(p, "<##B5333B>Berry Snare <##2BBBE0>🧪 5");
                f[0] = true;
            }
        }
        if (!f[0] && Items.model(tool) != 11) Wrath.techniqueBar(p, 4);
    }

    // ================================================================== passives

    @EventHandler
    public void consume(PlayerItemConsumeEvent e) {
        Player p = e.getPlayer();
        Material m = e.getItem().getType();
        if (isAuth(p)) {
            double el = D.elixirOr0(p), mx = Vars.num("elixir.max::" + u(p), 0);
            if (el / mx > 0.99) {
                if (m == Material.GOLDEN_APPLE) U.potion(p, PotionEffectType.ABSORPTION, 2, 2400);
                if (m == Material.ENCHANTED_GOLDEN_APPLE) U.potion(p, PotionEffectType.ABSORPTION, 5, 2400);
            }
            int food = p.getFoodLevel();
            float sat = p.getSaturation();
            Sched.later(1, () -> {
                if (p.getFoodLevel() > food || p.getSaturation() > sat) p.setSaturation(p.getSaturation() + 2);
            });
        }
        if (D.skill(p, "life.path.verdancy") && (m == Material.CARROT || m == Material.GOLDEN_CARROT || m == Material.BEETROOT
                || m == Material.POTATO || m == Material.BAKED_POTATO || m == Material.DRIED_KELP))
            U.potion(p, PotionEffectType.STRENGTH, 1, 160);
    }

    @EventHandler
    public void noWither(EntityPotionEffectEvent e) {
        if (e.getNewEffect() == null || !PotionEffectType.WITHER.equals(e.getNewEffect().getType())) return;
        if (e.getAction() != EntityPotionEffectEvent.Action.ADDED && e.getAction() != EntityPotionEffectEvent.Action.CHANGED) return;
        if (isAuth(e.getEntity())) e.setCancelled(true);
    }

    @EventHandler
    public void leaves(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (!isAuth(p)) return;
        Block b = e.getBlock();
        if (!tagsContain(b.getType(), "leaves")) return;
        if (p.getGameMode() != GameMode.SURVIVAL) return;
        if (Items.is(U.tool(p), Material.SHEARS)) return;
        Location at = b.getLocation().add(0.5, 0.5, 0.5);
        if (U.chance(15)) b.getWorld().dropItemNaturally(at, new ItemStack(Material.APPLE));
        if (U.chance(15)) b.getWorld().dropItemNaturally(at, new ItemStack(Material.STICK));
        if (U.chance(4)) b.getWorld().dropItemNaturally(at, new ItemStack(Material.IRON_NUGGET));
        if (U.chance(2)) b.getWorld().dropItemNaturally(at, new ItemStack(Material.GOLD_NUGGET));
        if (U.chance(1)) b.getWorld().dropItemNaturally(at, new ItemStack(Material.GOLDEN_APPLE));
    }

    @EventHandler
    public void resurrect(EntityResurrectEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (!D.skill(p, "life.path.vitality")) return;
        Sched.later(1, () -> {
            U.potion(p, PotionEffectType.SATURATION, 1, 40);
            U.potion(p, PotionEffectType.REGENERATION, 4, 40);
        });
    }

    // ================================================================== Persistence

    @EventHandler
    public void quit(PlayerQuitEvent e) { Vars.delete("-ability..persistence::" + u(e.getPlayer())); }

    @EventHandler
    public void death(EntityDeathEvent e) { Vars.delete("-ability..persistence::" + u(e.getEntity())); }

    public static void persistence(Player p) {
        if (!isAuth(p) || !D.skill(p, "life.skill.persistence")) return;
        if (!D.elixirGt(p, 5) || !cdLe(p, 6, 0)) return;
        setCd(p, 6, 60);
        pay(p, 6);
        Fx.sound("entity.experience_orb.pickup", p);
        Fx.sound("entity.evoker.cast_spell", p);
        String k = "-ability..persistence::" + u(p);
        Vars.set(k, 0);
        Color pink = Fx.color("pink");
        Sched.repeat(100, 2, i -> {
            if (!U.alive(p)) return false;
            if (Vars.lt("elixir::" + u(p), 10)) return false;
            Fx.dust(5, pink, 1, Vec.above(p.getLocation(), 1), U.vec(0.3, 0.4, 0.3), 0, false);
            if (U.chance(Vars.num(k, 0) / 2)) endRodTo(p);
            if (U.chance(2)) endRodTo(p);
            return true;
        }, () -> {
            for (Object o : Vars.list("-ability..persistence.enemies::" + u(p))) {
                if (!(o instanceof Entity en)) continue;
                fracture(p, en, 2);
                Fx.draw(1, Particle.HEART, Vec.above(p.getLocation(), 1), U.vec(0.3, 0.4, 0.3), 0.2, false);
                persistentDamage(en, Math.round(Vars.num(k, 0) * 0.75));
            }
            Vars.delete(k);
            Vars.deleteList("-ability..persistence.enemies::" + u(p));
        });
    }

    static void endRodTo(Player p) {
        Location r = nwu(p.getLocation(), U.rnd(-4, 4), U.rnd(-4, 4), U.rnd(0, 4));
        Fx.draw(0, Particle.END_ROD, r, Vec.between(r, p.getLocation()), 0.1, false);
    }

    @EventHandler(ignoreCancelled = true)
    public void persistenceHit(EntityDamageEvent e) {
        Entity v = e.getEntity();
        String k = "-ability..persistence::" + u(v);
        if (!Vars.has(k) || !D.elixirGt(v, 5)) return;
        Entity a = e instanceof EntityDamageByEntityEvent ee ? Core.attacker(ee) : null;
        String list = "-ability..persistence.enemies::" + u(v);
        if (a != null && !Vars.contains(list, a)) Vars.listAdd(list, a);
        Vars.add(k, e.getDamage() / 2);
        Fx.sound("entity.vex.hurt", 2, 1, v);
        if (!lifeblood(v)) D.takeElixir(v, 6);
    }

    static void persistentDamage(Entity e, double n) {
        int times = (int) Math.min(n, 40);
        if (times <= 0) return;
        Sched.repeat(times, 2, i -> {
            Fx.draw(3, Particle.DAMAGE_INDICATOR, Vec.above(e.getLocation(), 1), U.vec(0.3, 0.4, 0.3), 0.2, false);
            if (U.health(e) > 0.8) U.damage(e, 0.8, DamageType.MAGIC);
            U.setInvulnerable(e, 0);
            return true;
        });
    }

    // ================================================================== Life Drainer

    static final Set<Material> DRAIN_SKIP1 = EnumSet.of(Material.BEDROCK, Material.OBSIDIAN, Material.CRYING_OBSIDIAN, Material.BARRIER,
            Material.AIR, Material.CAVE_AIR, Material.VOID_AIR, Material.CHEST, Material.BARREL, Material.COBBLED_DEEPSLATE,
            Material.WATER, Material.LAVA, Material.DEEPSLATE, Material.DEAD_HORN_CORAL_BLOCK, Material.GRAY_CONCRETE, Material.BASALT,
            Material.MUD, Material.SMOOTH_BASALT);
    static final Set<Material> DRAIN_SKIP2 = EnumSet.of(Material.BEDROCK, Material.OBSIDIAN, Material.CRYING_OBSIDIAN, Material.BARRIER,
            Material.AIR, Material.CAVE_AIR, Material.VOID_AIR, Material.DEAD_HORN_CORAL_BLOCK, Material.COBBLED_DEEPSLATE, Material.BASALT,
            Material.DEEPSLATE, Material.MUD, Material.GRAY_CONCRETE, Material.SMOOTH_BASALT, Material.WATER, Material.LAVA);
    static final Set<Material> DRAINED = EnumSet.of(Material.DEAD_BUBBLE_CORAL_BLOCK, Material.DEAD_HORN_CORAL_BLOCK, Material.BASALT,
            Material.MUD, Material.SMOOTH_BASALT, Material.GRAY_CONCRETE, Material.DEEPSLATE, Material.COBBLED_DEEPSLATE);

    static boolean shulker(Material m) { return Tag.SHULKER_BOXES.isTagged(m); }

    /** "loop all blocks in radius r of loc" */
    static List<Block> sphere(Location c, double r) {
        List<Block> out = new ArrayList<>();
        Block cb = c.getBlock();
        int ri = (int) Math.ceil(r);
        for (int x = -ri; x <= ri; x++) for (int y = -ri; y <= ri; y++) for (int z = -ri; z <= ri; z++)
            if (x * x + y * y + z * z <= r * r) out.add(cb.getRelative(x, y, z));
        return out;
    }

    /** the block conversion of Life Drainer (wood -> basalt, leaves -> dead coral ...) */
    static void drain(Block b) {
        String n = name(b);
        if (any(n, "wood", "log")) b.setType(Material.BASALT);
        n = name(b);
        if (any(n, "leave", "cane")) b.setType(U.chance(50) ? Material.DEAD_BUBBLE_CORAL_BLOCK : Material.DEAD_HORN_CORAL_BLOCK);
        n = name(b);
        if (n.contains("grass block")) b.setType(U.chance(20) ? Material.COBBLED_DEEPSLATE : Material.SMOOTH_BASALT);
        n = name(b);
        if (n.contains("concrete")) b.setType(Material.GRAY_CONCRETE);
        n = name(b);
        if (any(n, "dirt", "sand", "gravel", "terracot")) {
            b.setType(Material.DEEPSLATE);
            if (U.chance(20)) b.setType(Material.COBBLED_DEEPSLATE);
        }
    }

    static void repair(Player p, EquipmentSlot slot) {
        ItemStack i = p.getInventory().getItem(slot);
        if (i == null || i.getType().isAir() || !(i.getItemMeta() instanceof Damageable dm)) return;
        dm.setDamage(Math.max(0, dm.getDamage() - 1));
        i.setItemMeta(dm);
    }

    static void repairAll(Player p, double chance) {
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
            if (U.chance(chance)) repair(p, s);
    }

    public static void drainer(Player p) {
        if (!isAuth(p) || !D.skill(p, "life.skill.lifedrainer")) return;
        if (!D.elixirGt(p, 49) || !cdLe(p, 5, 0)) return;
        setCd(p, 5, 90);
        pay(p, 50);
        Fx.sound("entity.experience_orb.pickup", p);
        Fx.sound("entity.evoker.prepare_attack", p);
        Location loc = p.getLocation();
        Map<Block, BlockData> e1 = new LinkedHashMap<>();
        Sched.repeat(10, 2, i -> {
            int lv = i;
            if (i > 1) restore(e1);
            for (Block b : sphere(loc, lv / 2.0)) {
                if (DRAIN_SKIP1.contains(b.getType()) || shulker(b.getType())) continue;
                e1.put(b, b.getBlockData());
                Fx.draw(4, Particle.SMOKE, b.getLocation().add(0.5, 1, 0.5), U.vec(0.3, 0.2, 0.3), 0.05, false);
                drain(b);
            }
            return true;
        }, () -> {
            restore(e1);
            drainPhase2(p, loc);
        });
    }

    static void restore(Map<Block, BlockData> m) {
        for (var en : m.entrySet()) {
            Block b = en.getKey();
            if (!b.getBlockData().equals(en.getValue())) b.setBlockData(en.getValue());
        }
    }

    static final Set<EntityType> DRAIN_IMMUNE = EnumSet.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.STRAY, EntityType.HUSK, EntityType.WITHER_SKELETON);

    static void drainPhase2(Player p, Location loc) {
        Fx.sound("block.conduit.activate", 0.8, 1, loc);
        Map<Block, BlockData> e2 = new LinkedHashMap<>();
        for (Block b : sphere(loc, 5.75)) {
            if (DRAIN_SKIP2.contains(b.getType()) || shulker(b.getType())) continue;
            e2.put(b, b.getBlockData());
            Fx.draw(4, Particle.SMOKE, b.getLocation().add(0.5, 1, 0.5), U.vec(0.3, 0.2, 0.3), 0.05, false);
            drain(b);
        }
        double rad = 6;
        Fx.sound("entity.illusioner.prepare_blindness", p);
        Vector[] vs = {Vec.sph(6, 0, 0), Vec.sph(6, 90, 0), Vec.sph(6, 180, 0), Vec.sph(6, 270, 0)};
        Color gray = Fx.color("gray"), dgray = Fx.color("dark gray");
        Location base = Vec.above(loc, 0.5);
        Sched.later(2, () -> Sched.repeat(100, 2, i -> {
            int lv = i;
            boolean more = lv < 100; // the wait is at the start of each round, so the clean-up follows the last round at once
            for (Vector v : vs) Fx.dust(1, gray, 1.5, Vec.add(base, v), null, 0, false);
            for (Vector v : vs) Fx.dust(1, dgray, 1.5, Vec.add(base, v), null, 0, false);
            for (Vector v : vs) Fx.draw(1, Particle.SMOKE, Vec.add(base, v), null, 0.02, false);
            if (lv % 3 == 0) Fx.draw(0, Particle.END_ROD, nwu(loc, U.rnd(-5.5, 5.5), U.rnd(-5.5, 5.5), 0.2), U.vec(0, 0.5, 0), 0.2, false);
            Fx.draw(0, Particle.SMOKE, nwu(loc, U.rnd(-5.5, 5.5), U.rnd(-5.5, 5.5), 0.2), U.vec(0, 0.5, 0), 0.2, false);
            if (lv % 2 == 0) {
                Fx.draw(1, Particle.END_ROD, Vec.add(base, vs[0]), null, 0, false);
                Fx.draw(1, Particle.END_ROD, Vec.add(base, vs[2]), null, 0, false);
            } else {
                Fx.draw(1, Particle.END_ROD, Vec.add(base, vs[1]), null, 0, false);
                Fx.draw(1, Particle.END_ROD, Vec.add(base, vs[3]), null, 0, false);
            }
            for (Vector v : vs) Vec.addYaw(v, 6);
            for (Entity en : U.near(loc, rad)) {
                if (!U.alive(en)) continue;
                if (DRAIN_IMMUNE.contains(en.getType())) continue;
                if (en != p && !D.trusted(p, en)) {
                    if (D.elixirGt(en, 0)) {
                        D.takeElixir(en, 1);
                        repairAll(p, 15);
                    } else {
                        U.potion(en, PotionEffectType.WITHER, 1, 40);
                        U.damage(en, 1, DamageType.WITHER);
                    }
                    if (lv % 3 == 0 && D.elixirGt(en, 0)) D.takeElixir(en, 1);
                } else repairAll(p, 8);
            }
            return more;
        }, () -> {
            Fx.sound("block.conduit.deactivate", 0.2, 0.8, loc);
            List<Map.Entry<Block, BlockData>> back = new ArrayList<>();
            for (var en : e2.entrySet()) if (DRAINED.contains(en.getKey().getType())) back.add(en);
            new Object() {
                int idx = 0;
                void next() {
                    while (idx < back.size()) {
                        var en = back.get(idx++);
                        Block b = en.getKey();
                        if (!DRAINED.contains(b.getType())) continue;
                        b.setBlockData(en.getValue());
                        Fx.draw(10, Particle.SMOKE, b.getLocation().add(0.5, 1, 0.5), U.vec(0.3, 0.2, 0.3), 0.05, false);
                        if (idx % 16 == 0) { Sched.later(1, this::next); return; }
                    }
                }
            }.next();
        }));
    }

    // ================================================================== Bloom Cycle (fruit)

    static final String[] FRUIT_ITEMS = {"cherry_leaves", "blue_ice", "cactus", "fire_coral_block", "moss_block", "mangrove_roots"};
    static final Color[] FRUIT_COLORS = {Fx.color("pink"), Fx.rgb(220, 220, 255), Fx.rgb(120, 180, 50), Fx.color("red"), Fx.color("lime"), Fx.color("brown")};

    /** Skript's "last spawned entity" for the fruit displays */
    static Entity lastSpawned;

    static Entity fruitDisplay(Player p, int fruit) {
        Material m = Material.matchMaterial(FRUIT_ITEMS[fruit]);
        ItemDisplay d = Disp.item(p.getLocation(), new ItemStack(m == null ? Material.STONE : m), 0.5, 0.5, 0.5, null, null, null, 2);
        lastSpawned = d;
        return d;
    }

    public static void fruit(Player p) {
        if (!isAuth(p) || !D.skill(p, "life.skill.bloomcycle")) return;
        if (!D.elixirGt(p, 19)) return;
        String bk = "-life..bloomcycle::" + u(p);
        if (Vars.gt(cdKey(p, 3), 0)) {
            Vars.delete(bk);
            return;
        }
        Vars.add(bk, 1);
        int[] fruit = {-1};
        if (Vars.eq(bk, 1)) {
            Fx.sound("block.rooted_dirt.break", 2, 1, p);
            String b = biome(p);
            if (any(b, "forest", "grove", "lush", "cherry", "plain")) fruit[0] = 0;
            else if (any(b, "snow", "ice", "cold", "taiga")) fruit[0] = 1;
            else if (any(b, "desert", "mesa", "badland", "savanna")) fruit[0] = 2;
            else if (any(b, "ocean", "beach", "river")) fruit[0] = 3;
            else if (any(b, "jungle", "bamboo", "mushroom")) fruit[0] = 4;
            else if (any(b, "swamp", "mangrove", "dripstone")) fruit[0] = 5;
            if (fruit[0] >= 0) fruitDisplay(p, fruit[0]);
            else fruit[0] = U.rndInt(0, 5);
        }
        Entity[] d = {lastSpawned};
        if (Vars.gt(bk, 1) && D.elixirGt(p, 19)) {
            Txt.title(p, "", "&aᴄʏᴄʟɪɴɢ...", 0, 10, 2);
            Fx.soundTo("entity.experience_orb.pickup", 1, 1.15, p);
            Fx.sound("entity.item.pickup", 0.7, 1.15, p);
            fruit[0] = U.rndInt(0, 5);
            pay(p, 10);
            Disp.kill(d[0]);
            d[0] = fruitDisplay(p, fruit[0]);
        }
        Object now = Vars.get(bk);
        boolean[] stopped = {false};
        Sched.repeat(14, 2, i -> {
            if (!Objects.equals(Vars.get(bk), now)) {
                stopped[0] = true;
                Disp.kill(d[0]);
                return false;
            }
            Location at = Vec.above(Vec.infront(p.getLocation(), 1), 1);
            if (fruit[0] >= 0) Fx.dust(1, FRUIT_COLORS[fruit[0]], 1.5, at, null, 0, false);
            if (d[0] != null && d[0].isValid()) d[0].teleport(at);
            return true;
        }, () -> {
            if (!stopped[0] && D.elixirGt(p, 19)) {
                setCd(p, 3, 50);
                Disp.kill(d[0]);
                if (Vars.gt(bk, 1)) pay(p, 15);
                else pay(p, 20);
                Vars.delete(bk);
                Fx.sound("entity.item.pickup", 2, 1.15, p);
                Fx.sound("entity.llama.eat", 2, 1.05, p);
                Fx.sound("entity.player.levelup", 1, 1, p);
                Fx.sound("entity.evoker.cast_spell", 1, 0.8, p);
                eat(p, fruit[0]);
            }
            Disp.kill(d[0]);
        });
    }

    static void eat(Player p, int fruit) {
        Location up = Vec.above(p.getLocation(), 1);
        Vector off = U.vec(0.4, 0.4, 0.4);
        switch (fruit) {
            case 0 -> {
                Fx.dust(20, Fx.color("pink"), 1, up, off, 0, false);
                ringParticles(p, Particle.CHERRY_LEAVES);
                ringParticles(p, Particle.DRAGON_BREATH);
                U.potion(p, PotionEffectType.ABSORPTION, 4, 260, true, true);
                U.potion(p, PotionEffectType.REGENERATION, 2, 260, true, true);
            }
            case 1 -> {
                Fx.dust(20, Fx.color("light blue"), 1, up, off, 0, false);
                ringParticles(p, Particle.DOLPHIN);
                ringParticles(p, Particle.SNOWFLAKE);
                p.setFreezeTicks(140);
                U.potion(p, PotionEffectType.SLOWNESS, 4, 260, true, true);
                U.potion(p, PotionEffectType.RESISTANCE, 3, 260, true, true);
                U.potion(p, PotionEffectType.FIRE_RESISTANCE, 2, 260, true, true);
            }
            case 2 -> {
                Fx.dust(20, Fx.color("green"), 1, up, off, 0, false);
                ringParticles(p, Particle.FALLING_SPORE_BLOSSOM);
                ringParticles(p, Particle.CRIT);
                Vars.set(D.fxKey(p, "cactus"), 13);
                U.potion(p, PotionEffectType.HASTE, 1, 260, true, true);
            }
            case 3 -> {
                Fx.dust(20, Fx.color("red"), 1, up, off, 0, false);
                ringParticles(p, Particle.DOLPHIN);
                ringParticles(p, Particle.FISHING);
                U.potion(p, PotionEffectType.CONDUIT_POWER, 1, 260, true, true);
                U.potion(p, PotionEffectType.STRENGTH, 1, 260, true, true);
                U.potion(p, PotionEffectType.DOLPHINS_GRACE, 1, 260, true, true);
            }
            case 4 -> {
                Fx.dust(20, Fx.color("lime"), 1, up, off, 0, false);
                ringParticles(p, Particle.ITEM_SLIME);
                ringParticles(p, Particle.HAPPY_VILLAGER);
                U.potion(p, PotionEffectType.OOZING, 1, 260, true, true);
                U.potion(p, PotionEffectType.STRENGTH, 1, 260, true, true);
            }
            case 5 -> {
                Fx.dust(20, Fx.color("brown"), 1, up, off, 0, false);
                ringParticles(p, Particle.ELECTRIC_SPARK);
                ringParticles(p, Particle.MYCELIUM);
                U.potion(p, PotionEffectType.JUMP_BOOST, 3, 260, true, true);
                U.potion(p, PotionEffectType.SPEED, 5, 260, true, true);
                U.potion(p, PotionEffectType.MINING_FATIGUE, 1, 260, true, true);
                U.potion(p, PotionEffectType.WEAVING, 2, 260, true, true);
            }
            default -> {}
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void cactusThorns(EntityDamageEvent e) {
        Entity v = e.getEntity();
        if (!Vars.gt(cdKey(v, 3), 0) || !Vars.gt(D.fxKey(v, "cactus"), 0)) return;
        Entity a = e instanceof EntityDamageByEntityEvent ee ? Core.attacker(ee) : null;
        if (a == null) return;
        if (Vars.gt(D.cdKey(a, 1, 2), 65)) Fx.draw(1, Particle.SMOKE, v.getLocation(), null, 0, false);
        else if (a != v) {
            U.absoluteDamage(a, v, 0.5);
            Fx.sound("enchant.thorns.hit", a);
        }
    }

    static void ringParticles(Player p, Particle particle) {
        boolean dragon = particle == Particle.DRAGON_BREATH;
        Object data = dragon && particle.getDataType() == Float.class ? 0.5f : null;
        Vector v = Vec.sph(1, 0, 0), v1 = Vec.sph(1, 180, 0);
        Sched.repeat(130, 2, i -> {
            int lv = i;
            if (!U.alive(p)) return false;
            Location up = Vec.above(p.getLocation(), 1);
            if (!dragon) Fx.draw(0, particle, Vec.add(up, v), v, 0.05, data, false);
            else if (lv % 4 == 0) Fx.draw(0, particle, Vec.add(up, v), v, 0, data, false);
            if (!dragon) Fx.draw(0, particle, Vec.add(up, v1), v1, 0.05, data, false);
            else if (lv % 4 == 0) Fx.draw(0, particle, Vec.add(up, v1), v1, 0, data, false);
            Vec.addYaw(v, 18);
            Vec.addYaw(v1, 18);
            if (particle == Particle.ITEM_SLIME) {
                for (PotionEffectType t : new PotionEffectType[]{PotionEffectType.POISON, PotionEffectType.WITHER, PotionEffectType.SLOWNESS,
                        PotionEffectType.WEAKNESS, PotionEffectType.DARKNESS, PotionEffectType.BLINDNESS}) U.removePotion(p, t);
            }
            if (particle == Particle.FISHING && p.isSwimming()) U.potion(p, PotionEffectType.REGENERATION, 1, 20);
            return true;
        });
    }

    // ================================================================== Spores

    public static void spore(Player p) {
        if (!isAuth(p) || !D.skill(p, "life.path.verdancy")) return;
        if (!D.elixirGt(p, 29) || !cdLe(p, 1, 0)) return;
        setCd(p, 1, 60);
        pay(p, 30);
        Sched.repeat(U.rndInt(8, 10), 4, i -> {
            Location l = p.getLocation();
            spore(nwu(l, U.rnd(-5, 5), U.rnd(-5, 5), U.rnd(0, 3)), p);
            spore(nwu(l, U.rnd(-8, 8), U.rnd(-8, 8), U.rnd(0, 3)), p);
            spore(nwu(l, U.rnd(-11, 11), U.rnd(-11, 11), U.rnd(0, 3)), p);
            return true;
        });
    }

    static int sporeIds;

    /**
     * one spore: forms over 6 ticks, then hangs there for up to 9s as a small cloud of toxic smoke (the mod draws the
     * churning cloud; everyone else sees thick puffs of green dust). The first enemy that touches it is poisoned and it pops.
     */
    static void spore(Location l, Player p) {
        Color dark = Fx.rgb(38, 96, 22), mid = Fx.rgb(70, 140, 34), light = Fx.rgb(132, 196, 64), toxic = Fx.rgb(170, 230, 70);
        boolean mod = ModNet.visuals();
        int id = ++sporeIds, life = 180;
        Sched.repeat(6, 1, i -> {
            // gathering: a few motes pulling together
            double rr = 0.5 * (1 - i / 6.0);
            for (int k = 0; k < 2; k++) {
                double a = U.rnd(0, 360);
                Fx.dust(1, k == 0 ? dark : mid, 0.9, l.clone().add(Math.cos(a) * rr, U.rnd(-0.2, 0.2), Math.sin(a) * rr), null, 0, false);
            }
            return true;
        }, () -> {
            Fx.sound("entity.zombie.infect", 0.7, 1.2, l);
            Fx.sound("block.sculk.spread", 0.6, 0.8, l);
            if (mod) ModNet.spore(id, l, life);
            boolean[] popped = {false};
            Sched.repeat(life / 2, 2, i -> {
                int lv = i;
                if (Wrath.solid(l)) return false;
                if (mod) {
                    // the mod draws the cloud; a light layer of vanilla dust under it
                    if (lv % 2 == 0) Fx.dust(2, mid, 1.6, l, U.vec(0.25, 0.2, 0.25), 0, true);
                } else {
                    // a puffy cloud of mixed greens: big soft dust with a lighter top and a toxic shimmer
                    Fx.dust(3, dark, 2.6, l, U.vec(0.3, 0.2, 0.3), 0, true);
                    Fx.dust(2, mid, 2.2, l.clone().add(0, 0.12, 0), U.vec(0.28, 0.18, 0.28), 0, true);
                    if (lv % 2 == 0) Fx.dust(1, light, 1.8, l.clone().add(0, 0.25, 0), U.vec(0.2, 0.1, 0.2), 0, true);
                    if (lv % 3 == 0) Fx.draw(1, Particle.DUST_COLOR_TRANSITION, l, U.vec(0.15, 0.15, 0.15), 0, Fx.dustT(toxic, dark, 1.4), true);
                }
                if (lv % 5 == 0) Fx.draw(1, Particle.FALLING_SPORE_BLOSSOM, l, U.vec(0.3, 0.1, 0.3), 0, false);
                if (lv % 30 == 0) Fx.sound("block.sculk_vein.place", 0.25, 0.6, l);
                for (Entity en : U.near(l, 2.25)) {
                    if (!valid(p, en)) continue;
                    quickerDamage(en, 100);
                    U.absoluteDamage(en, p, 0.6);
                    U.potion(en, PotionEffectType.POISON, 3, 120);
                    Fx.sound("block.lava.pop", 1, 0.8, l);
                    Fx.sound("entity.breeze.wind_burst", 0.3, 0.4, l);
                    Fx.sound("block.big_dripleaf.tilt_down", 0.8, 0.6, l);
                    // it bursts over them
                    Fx.dust(mod ? 6 : 14, mid, 2, l, U.vec(0.6, 0.5, 0.6), 0, true);
                    Fx.draw(mod ? 2 : 6, Particle.DUST_COLOR_TRANSITION, l, U.vec(0.4, 0.4, 0.4), 0, Fx.dustT(toxic, dark, 1.6), true);
                    Fx.draw(4, Particle.SPORE_BLOSSOM_AIR, l, U.vec(0.5, 0.5, 0.5), 0, false);
                    if (mod) ModNet.sporePop(id, l, true);
                    popped[0] = true;
                    return false;
                }
                return true;
            }, () -> {
                if (popped[0]) return;
                // it thins out and fades
                Fx.dust(4, light, 1.4, l, U.vec(0.4, 0.3, 0.4), 0, false);
                if (mod) ModNet.sporePop(id, l, false);
            });
        });
    }

    static void quickerDamage(Entity e, int t) {
        Sched.repeat(t, 1, i -> {
            if (i % 5 == 0) U.setInvulnerable(e, 0);
            return true;
        });
    }

    // ================================================================== Vine Grasp

    public static void vines(Player p) {
        if (!isAuth(p) || !D.skill(p, "life.skill.vinegrasp")) return;
        if (!D.elixirGt(p, 29) || !cdLe(p, 2, 0)) return;
        setCd(p, 2, 25);
        pay(p, 30);
        Vector v = Vec.between(p.getLocation(), Vec.infront(p.getLocation(), 15));
        Location[] draw = {p.getLocation()};
        Sched.repeat(10, 2, i -> {
            int lv = i;
            Vec.setLength(v, lv * 1.5);
            for (int j = 0; j < 15; j++) {
                if (Wrath.solid(Vec.add(draw[0], v))) draw[0] = Vec.above(draw[0], 0.25);
                else break;
            }
            for (int j = 0; j < 15; j++) {
                if (!Wrath.solid(Vec.add(draw[0], v))) draw[0] = Vec.above(draw[0], -0.25);
                else break;
            }
            Location at = Vec.add(draw[0], v);
            if (lv < 3) vineRoot(at, p);
            else if (tagsContain(at.getBlock().getType(), "dirt", "bamboo", "leav", "logs")) vineRoot(at, p);
            return true;
        });
    }

    static Color soilColor(Location below, boolean second) {
        String n = name(below.getBlock());
        if (n.contains("cherry")) return Fx.color("pink");
        if (any(n, "log", "wood", "dirt")) return Fx.color("brown");
        if (n.contains("sand")) return Fx.rgb(255, 255, 200);
        if (n.contains("stone")) return Fx.color("gray");
        if (n.contains("deepslate")) return Fx.color("dark gray");
        return second ? Fx.color("green") : Fx.rgb(30, 150, 30);
    }

    static void vineRoot(Location loc, Player p) {
        double r1 = U.rnd(0, 360), r2 = r1 + 180;
        Vector v = Vec.sph(0.4, r1, 0), v1 = Vec.sph(0.4, r2, 0);
        Fx.sound("block.roots.place", 3, 1, loc);
        Fx.sound("block.cave_vines.break", 1, 0.8, loc);
        double[] offset = {0.6};
        Location[] loc1 = {null};
        Set<UUID> used = new HashSet<>();
        Runnable spiral = () -> {
            for (int j = 0; j < 15; j++) {
                if (loc1[0] == null) continue; // {_loc1} is not set yet on the first round, so nothing is drawn
                Location below = Vec.above(Vec.add(loc1[0], v1), -0.5);
                boolean cherry = name(below.getBlock()).contains("cherry");
                Location a = Vec.add(loc1[0], v);
                Fx.dust(1, soilColor(below, false), 1.25, a, null, 0, false);
                if (cherry && U.chance(20)) Fx.draw(1, Particle.CHERRY_LEAVES, a, null, 0, false);
                Fx.dust(1, soilColor(below, true), 1.25, Vec.add(loc1[0], v1), null, 0, false);
                Vec.addYaw(v, 20);
                Vec.addYaw(v1, 20);
                loc1[0] = Vec.above(loc1[0], 0.1);
            }
        };
        Sched.repeat(30, 2, i -> {
            int lv = i;
            if (!Wrath.solid(Vec.above(loc, -0.3))) return false;
            for (Entity en : U.near(loc, 2)) {
                if (!valid(p, en)) continue;
                if (used.add(en.getUniqueId())) rooted(en, 34);
            }
            spiral.run();
            if (lv < 5) offset[0] -= 0.1;
            loc1[0] = Vec.above(loc, -offset[0]);
            Vec.setYaw(v, r1);
            Vec.setYaw(v1, r2);
            return true;
        }, () -> {
            if (Wrath.solid(Vec.above(loc, -0.3))) {
                Fx.sound("block.azalea_leaves.break", 0.5, 0.5, loc);
                Fx.sound("block.mangrove_roots.break", 0.5, 0.5, loc);
            }
            Sched.repeat(6, 2, i -> {
                if (!Wrath.solid(Vec.above(loc, -0.3))) return false;
                spiral.run();
                offset[0] += 0.1;
                loc1[0] = Vec.above(loc, -offset[0]);
                Vec.setYaw(v, r1);
                Vec.setYaw(v1, r2);
                return true;
            });
        });
    }

    static void rooted(Entity p, int t) {
        Color green = Fx.color("green");
        Location[] l = {null};
        Sched.repeat(t, 2, i -> {
            if (i > 1) back(p, l[0]);
            l[0] = p.getLocation();
            Fx.dust(3, green, 1, Vec.above(p.getLocation(), 0.8), U.vec(0.2, 0.3, 0.2), 0, false);
            return true;
        }, () -> back(p, l[0]));
    }

    static void back(Entity p, Location l) {
        if (l == null) return;
        Location now = p.getLocation();
        if (now.getWorld() == l.getWorld() && now.distance(l) <= 10) p.teleport(l);
    }

    // ================================================================== Soul Chain

    public static int chainCost() { return CHAIN_COST; }

    public static int briarCost() { return LifeBriar.COST; }

    public static boolean briarHeld(Entity e) { return LifeBriar.held(e); }

    static Entity chainFind(Player p, Location h) {
        for (LivingEntity en : U.nearLiving(h, 1.4)) {
            if (en == p || !U.alive(en)) continue;
            if (en instanceof Player pl && (pl.getGameMode() == GameMode.SPECTATOR || pl.getGameMode() == GameMode.CREATIVE)) continue;
            if (D.trusted(p, en)) continue;
            if (en instanceof ArmorStand) continue;
            if (briarHeld(en)) continue;
            if (!CHAIN_MOBS && !(en instanceof Player)) continue;
            return en;
        }
        return null;
    }

    static void chainDraw(Location a, Location b, int tk) {
        if (a.getWorld() != b.getWorld()) return;
        Vector v = Vec.between(a, b);
        double len = a.distance(b);
        long n = Math.round(len / 0.4);
        n = Math.max(1, Math.min(70, n));
        Vector h1 = Vec.between(a, b).rotateAroundY(Math.toRadians(90)).setY(0);
        if (h1.length() < 0.01) h1 = new Vector(1, 0, 0);
        h1.normalize().multiply(0.08);
        Color red = Fx.rgb(255, 50, 90), pinkish = Fx.rgb(255, 120, 150), light = Fx.rgb(205, 205, 220), dark = Fx.rgb(95, 95, 110);
        for (int i = 1; i <= n; i++) {
            Location q = a.clone().add(v.clone().multiply((double) i / n));
            Vector o = i % 2 == 0 ? h1 : new Vector(0, 0.08, 0);
            Location q1 = q.clone().add(o), q2 = q.clone().subtract(o);
            if (U.mod(i + 700 - tk * 2, 7) == 0) {
                Fx.dust(1, red, 1.2, q, null, 0, true);
                Fx.dust(1, pinkish, 0.8, q1, null, 0, true);
                Fx.dust(1, pinkish, 0.8, q2, null, 0, true);
            } else {
                Fx.dust(1, light, 0.8, q1, null, 0, true);
                Fx.dust(1, dark, 0.8, q2, null, 0, true);
            }
        }
    }

    static void chainHeart(Location h, Vector s, double sc) {
        Color c = Fx.rgb(255, 40, 80);
        for (int i = 1; i <= 16; i++) {
            double t = i * 22.5;
            double x = 16 * Math.pow(sin(t), 3);
            double y = 13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t);
            Vector o = s.clone().multiply(x * sc).add(new Vector(0, y * sc, 0));
            Fx.dust(1, c, 1.1, h.clone().add(o), null, 0, true);
        }
        Fx.draw(2, Particle.DUST_COLOR_TRANSITION, h, U.vec(0.1, 0.1, 0.1), 0, Fx.dustT(Fx.rgb(255, 60, 100), Fx.rgb(255, 230, 235), 1.3), true);
    }

    static void chainBurst(Location c) {
        Fx.dust(14, Fx.rgb(255, 40, 80), 1.4, c, U.vec(0.5, 0.8, 0.5), 0, true);
        Fx.draw(10, Particle.DUST_COLOR_TRANSITION, c, U.vec(0.4, 0.7, 0.4), 0, Fx.dustT(Fx.rgb(255, 60, 100), Fx.rgb(255, 230, 235), 1.5), true);
        Fx.draw(10, Particle.CRIT, c, U.vec(0.4, 0.7, 0.4), 0.3, false);
        Fx.draw(3, Particle.END_ROD, c, U.vec(0.3, 0.6, 0.3), 0.05, false);
        Sched.repeat(4, 1, i -> {
            int lv = i;
            LifeBriar.ring(c, 0.15, lv * 0.7, 8 + lv * 6, 0, 255, 50, 85, 1.2);
            return true;
        });
    }

    static void chainSwap(Player p, LivingEntity t, Location head) {
        double sv = CHAIN_SOUND;
        Fx.draw(12, Particle.CRIT, head, U.vec(0.3, 0.3, 0.3), 0.3, false);
        Fx.dust(12, Fx.rgb(255, 40, 80), 1.4, head, U.vec(0.3, 0.3, 0.3), 0, true);
        Fx.sound("block.chain.hit", 1.6 * sv, 0.9, head);
        Fx.sound("block.anvil.land", 0.4 * sv, 1.8, head);
        Fx.sound("entity.warden.heartbeat", 1.2 * sv, 1.1, head);
        Sched.repeat(8, 1, i -> {
            int lv = i;
            if (!U.alive(t) || !U.alive(p)) return false;
            Location ca = Vec.above(p.getLocation(), 1.15), cb = Vec.above(t.getLocation(), 1);
            chainDraw(ca, cb, lv + 40);
            chainDraw(cb, ca, lv + 40);
            double pt = 0.8 + lv * 0.1;
            Fx.sound("block.chain.step", 0.7 * sv, pt, ca);
            Fx.sound("block.respawn_anchor.charge", 0.3 * sv, pt, cb);
            if (lv % 4 == 1) {
                Fx.sound("entity.warden.heartbeat", sv, 1.2, ca);
                Fx.sound("entity.warden.heartbeat", sv, 1.2, cb);
            }
            return true;
        }, () -> {
            if (!U.alive(t) || !U.alive(p)) return;
            Location a = t.getLocation(), b = p.getLocation();
            double hp1 = p.getHealth(), hp2 = t.getHealth();
            double m1 = U.maxHealth(p) * 2, m2 = U.maxHealth(t) * 2;
            Fx.sound("entity.enderman.teleport", sv, 1.4, a);
            Fx.sound("entity.enderman.teleport", sv, 1.4, b);
            chainBurst(a);
            chainBurst(b);
            p.teleport(a);
            t.teleport(b);
            p.setFallDistance(0);
            t.setFallDistance(0);
            p.setHealth(Math.max(0, Math.min(hp2, m1)));
            t.setHealth(Math.max(0, Math.min(hp1, m2)));
            Fx.sound("entity.enderman.teleport", sv, 1, p);
            Fx.sound("entity.enderman.teleport", sv, 1, t);
            Fx.sound("entity.warden.heartbeat", 1.2 * sv, 1, p);
            Fx.sound("entity.warden.heartbeat", 1.2 * sv, 1, t);
            Fx.sound("block.amethyst_block.chime", sv, 1.7, p);
            Fx.sound("block.amethyst_block.chime", sv, 1.7, t);
            Txt.actionbar(p, "<##FF5C8A>Soul Chain: you swapped places and health with " + t.getName());
            Txt.actionbar(t, "<##FF5C8A>" + p.getName() + " swapped places and health with you!");
            Sched.repeat(4, 1, i -> {
                int lv = i;
                Location ca = Vec.above(p.getLocation(), 1.15), cb = Vec.above(t.getLocation(), 1);
                chainDraw(ca, cb, lv);
                chainDraw(cb, ca, lv);
                return true;
            }, () -> {
                Fx.draw(14, Particle.CRIT, p.getLocation(), U.vec(1, 0.8, 1), 0.4, false);
                Fx.sound("block.chain.break", 1.4 * sv, 0.9, p);
                Fx.sound("block.chain.break", 1.4 * sv, 0.9, t);
                Fx.sound("entity.item.break", 0.6 * sv, 1.4, p);
            });
        });
    }

    static void chainGather(Location c, double f) {
        double r = 1.5 * (1 - f) + 0.25;
        Color red = Fx.rgb(255, 50, 90);
        for (int n = 1; n <= 7; n++) {
            double a = U.rnd(0, 360), b = U.rnd(-60, 60);
            Location q = c.clone().add(cos(a) * cos(b) * r, sin(b) * r, sin(a) * cos(b) * r);
            Fx.dust(1, red, 1.2, q, null, 0, true);
            if (n % 3 == 0) Fx.draw(1, Particle.DUST_COLOR_TRANSITION, q, null, 0, Fx.dustT(Fx.rgb(255, 60, 100), Fx.rgb(255, 230, 235), 1.2), true);
        }
        LifeBriar.ring(c, 0, r * 0.8, 10, f * 200, 255, 90, 120, 1);
    }

    static void chainFly(Player p) {
        double sv = CHAIN_SOUND;
        U.potion(p, PotionEffectType.SLOWNESS, 10, 80);
        int w = CHAIN_WINDUP;
        boolean[] ok = {true};
        double yaw = p.getLocation().getYaw(), pit = p.getLocation().getPitch();
        Vector d = new Vector(-(sin(yaw) * cos(pit)), -sin(pit), cos(yaw) * cos(pit));
        Vector s1 = new Vector(cos(yaw), 0, sin(yaw));
        Fx.sound("block.chain.place", 1.2 * sv, 0.6, p);
        Fx.sound("entity.warden.heartbeat", 1.2 * sv, 0.9, p);
        Fx.sound("block.respawn_anchor.charge", 0.8 * sv, 0.7, p);
        Sched.repeat(w, 1, i -> {
            int wk = i;
            if (!p.isOnline() || !U.alive(p) || briarHeld(p)) { ok[0] = false; return false; }
            double wf = (double) wk / w;
            Location wc = Vec.above(p.getLocation(), 1.15);
            chainGather(wc, wf);
            chainHeart(wc.clone().add(d.clone().multiply(0.5)), s1, 0.01 + 0.025 * wf);
            if (wk % 3 == 1) {
                Fx.sound("block.chain.step", 0.7 * sv, 0.7 + 0.9 * wf, wc);
                Fx.sound("block.respawn_anchor.charge", 0.35 * sv, 0.7 + 0.8 * wf, wc);
            }
            if (wk == Math.round(w / 2.0)) Fx.sound("entity.warden.heartbeat", sv, 1.2, wc);
            if (wk == w) {
                Fx.sound("block.chain.hit", sv, 1.5, wc);
                Fx.sound("block.amethyst_block.chime", 0.8 * sv, 1.9, wc);
                Fx.dust(12, Fx.rgb(255, 40, 80), 1.4, wc, U.vec(0.3, 0.3, 0.3), 0, true);
                Fx.draw(6, Particle.END_ROD, wc, U.vec(0.2, 0.2, 0.2), 0.1, false);
            }
            return true;
        }, () -> {
            if (!ok[0]) {
                U.removePotion(p, PotionEffectType.SLOWNESS);
                Location fc = Vec.above(p.getLocation(), 1.15);
                Fx.draw(10, Particle.SMOKE, fc, U.vec(0.3, 0.3, 0.3), 0.02, false);
                Fx.sound("block.chain.break", sv, 1.1, fc);
                return;
            }
            chainFire(p, d, s1);
        });
    }

    static void chainFire(Player p, Vector d, Vector s1) {
        double sv = CHAIN_SOUND;
        Location c = Vec.above(p.getLocation(), 1.15);
        Location[] head = {c.clone().add(d.clone().multiply(0.6))};
        int ticks = (int) Math.round(CHAIN_RANGE / CHAIN_SPEED);
        String[] state = {"miss"};
        LivingEntity[] hit = {null};
        Fx.sound("item.trident.throw", 1.2 * sv, 1.3, c);
        Fx.sound("block.chain.place", 1.4 * sv, 0.8, c);
        Fx.sound("entity.warden.heartbeat", sv, 1, c);
        Fx.sound("block.respawn_anchor.charge", 0.6 * sv, 1.4, c);
        Fx.dust(10, Fx.rgb(255, 40, 80), 1.4, c, U.vec(0.3, 0.3, 0.3), 0, true);
        Fx.draw(8, Particle.CRIT, c, U.vec(0.2, 0.2, 0.2), 0.3, false);
        chainHeart(c.clone().add(d.clone().multiply(0.5)), s1, 0.035);
        Sched.repeat(ticks, 1, i -> {
            if (!U.alive(p)) return false;
            int k = i;
            Location mid = head[0].clone().add(d.clone().multiply(CHAIN_SPEED / 2));
            head[0] = head[0].clone().add(d.clone().multiply(CHAIN_SPEED));
            if (Wrath.solid(mid)) {
                head[0] = head[0].clone().add(d.clone().multiply(-1.5));
                state[0] = "wall";
                return false;
            }
            if (Wrath.solid(head[0])) {
                head[0] = mid;
                state[0] = "wall";
                return false;
            }
            Entity h = chainFind(p, mid);
            if (h == null) h = chainFind(p, head[0]);
            if (h != null) {
                hit[0] = (LivingEntity) h;
                head[0] = Vec.above(h.getLocation(), 1);
                state[0] = "hit";
            }
            chainDraw(c, head[0], k);
            chainHeart(head[0], s1, 0.025);
            Fx.draw(1, Particle.END_ROD, head[0], null, 0, false);
            if (state[0].equals("hit")) return false;
            Fx.sound("block.chain.step", 0.6 * sv, 1.1 + U.rnd(0, 0.5), head[0]);
            if (k % 3 == 0) Fx.sound("block.respawn_anchor.charge", 0.24 * sv, 0.8 + k * 0.04, head[0]);
            return true;
        }, () -> {
            if (state[0].equals("hit")) {
                U.removePotion(p, PotionEffectType.SLOWNESS);
                chainSwap(p, hit[0], head[0]);
                return;
            }
            if (state[0].equals("wall")) {
                Fx.draw(10, Particle.ELECTRIC_SPARK, head[0], U.vec(0.3, 0.3, 0.3), 0.2, false);
                Fx.draw(8, Particle.CRIT, head[0], U.vec(0.3, 0.3, 0.3), 0.3, false);
                Fx.sound("block.chain.hit", 1.6 * sv, 0.8, head[0]);
                Fx.sound("block.anvil.land", 0.4 * sv, 1.9, head[0]);
            }
            Fx.sound("entity.fishing_bobber.retrieve", sv, 1.2, head[0]);
            double rd = head[0].getWorld() == c.getWorld() ? head[0].distance(c) : 0;
            int rn = (int) Math.round(rd / CHAIN_REEL + 0.5);
            rn = Math.max(3, Math.min(24, rn));
            int frn = rn;
            Sched.repeat(rn, 1, i -> {
                int rk = i;
                Vector back = Vec.between(head[0], c);
                head[0] = head[0].clone().add(back.multiply(1.0 / (frn - rk + 1)));
                chainDraw(c, head[0], 150 - rk);
                chainHeart(head[0], s1, 0.025);
                Fx.draw(1, Particle.END_ROD, head[0], null, 0, false);
                Fx.sound("block.chain.step", 0.6 * sv, 0.9 + 0.6 * rk / frn, head[0]);
                if (rk % 3 == 0) Fx.sound("block.respawn_anchor.charge", 0.24 * sv, 1.6 - 0.6 * rk / frn, head[0]);
                return true;
            }, () -> {
                Fx.dust(12, Fx.rgb(255, 40, 80), 1.4, c, U.vec(0.3, 0.3, 0.3), 0, true);
                Fx.draw(6, Particle.DUST_COLOR_TRANSITION, c, U.vec(0.25, 0.25, 0.25), 0, Fx.dustT(Fx.rgb(255, 60, 100), Fx.rgb(255, 230, 235), 1.3), true);
                Fx.draw(6, Particle.CRIT, c, U.vec(0.2, 0.2, 0.2), 0.3, false);
                LifeBriar.ring(c, 0, 0.45, 10, 0, 255, 90, 120, 1.1);
                Fx.sound("item.trident.return", 0.8 * sv, 1.4, c);
                Fx.sound("block.chain.hit", 0.8 * sv, 1.4, c);
                Fx.sound("entity.warden.heartbeat", 0.8 * sv, 1.3, c);
                U.removePotion(p, PotionEffectType.SLOWNESS);
            });
        });
    }

    public static void chain(Player p) {
        if (!isAuth(p) || !D.skill(p, "life.skill.lifechain")) return;
        if (!D.elixirGe(p, CHAIN_COST) || !cdLe(p, 4, 0)) return;
        setCd(p, 4, CHAIN_COOLDOWN);
        D.takeElixir(p, CHAIN_COST);
        chainFly(p);
    }

    public static void briar(Player p) { LifeBriar.cast(p); }

    // ================================================================== Heart Fracture

    @EventHandler(ignoreCancelled = true)
    public void heartFracture(EntityDamageByEntityEvent e) {
        if (!(Core.attacker(e) instanceof Player a)) return;
        if (!isAuth(a)) return;
        ItemStack tool = U.tool(a);
        if (!Items.is(tool, Material.AMETHYST_SHARD)) return;
        if (!D.skill(a, "life.path.vitality") || !D.enabled(a, "life.fracture")) return;
        if (!D.elixirGt(a, 34)) return;
        Entity v = e.getEntity();
        if (U.onCooldown(a, tool)) {
            Txt.send(a, "&cThis ability is in cooldown for &e" + (int) Math.floor(U.cooldownSeconds(a, tool)) + "s");
            return;
        }
        setCd(a, 11, 2);
        if (tool.getAmount() > 1) tool.setAmount(tool.getAmount() - 1);
        else a.getInventory().setItemInMainHand(null);
        U.setCooldown(a, U.tool(a), 1200);
        pay(a, 35);
        if (v instanceof LivingEntity lv) {
            var at = lv.getAttribute(Attribute.MAX_HEALTH);
            if (at != null) at.setBaseValue(Math.max(1, at.getBaseValue() - 4));
        }
        Fx.sound("entity.evoker.cast_spell", 1, 0.9, a);
        Fx.sound("item.wolf_armor.crack", v);
        Sched.repeat(120, 2, i -> {
            if (!U.alive(v) || !U.alive(a)) return false;
            fracture(v, a, 0.7);
            return true;
        }, () -> {
            Fx.sound("block.beacon.deactivate", v);
            if (v instanceof LivingEntity lv) {
                var at = lv.getAttribute(Attribute.MAX_HEALTH);
                if (at != null) at.setBaseValue(20);
            }
        });
    }

    /** lifeFracture(e, p, s): a pink bezier stream from e to p */
    static void fracture(Entity e, Entity p, double s) {
        Location l1 = Vec.above(e.getLocation(), 1), l2 = Vec.infront(e.getLocation(), 2), l3 = Vec.above(p.getLocation(), 1);
        if (l1.getWorld() != l3.getWorld()) return;
        double d = l1.distance(l3) * 5;
        Vector v = Vec.between(e.getLocation(), p.getLocation());
        List<Location> pts = Shapes.bezier(l1, l3, l2, d);
        Color c1 = Fx.rgb(255, 130, 140), c2 = Fx.rgb(255, 0, 140);
        new Object() {
            int idx = 0, counter = 0;
            void next() {
                while (idx < pts.size()) {
                    Location q = pts.get(idx++);
                    if (e.getWorld() != p.getWorld() || !(e.getLocation().distance(p.getLocation()) < 50)) continue;
                    counter++;
                    Fx.dust(0, c1, s, q, v, 0, false);
                    if (U.chance(50)) Fx.dust(0, c2, s, q, v, 0, false);
                    if (U.chance(5)) Fx.draw(0, Particle.CHERRY_LEAVES, q, v, 0.5, false);
                    if (counter % 7 == 0) { Sched.later(1, this::next); return; }
                }
            }
        }.next();
    }

    // ================================================================== Germination

    @EventHandler
    public void bonemeal(PlayerInteractEvent e) {
        if (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND) return;
        Block b = e.getClickedBlock();
        if (b == null) return;
        Player p = e.getPlayer();
        if (!isAuth(p) || !Items.isAir(U.tool(p))) return;
        if (!D.skill(p, "life.skill.germination") || !D.enabled(p, "life.germination")) return;
        if (!D.elixirGt(p, 14) || !cdLe(p, 12, 0)) return;
        pay(p, 15);
        setCd(p, 12, 6);
        Fx.sound("item.bone_meal.use", 2, 0.8, b.getLocation().add(0.5, 0.5, 0.5));
        b.applyBoneMeal(BlockFace.UP);
    }

    @EventHandler
    public void bloom(PlayerInteractEvent e) {
        if (!Wrath.leftClick(e)) return;
        Player p = e.getPlayer();
        if (!isAuth(p) || !Items.isAir(U.tool(p))) return;
        if (!D.skill(p, "life.skill.germination") || !D.enabled(p, "life.germination")) return;
        if (!D.elixirGt(p, 14) || !cdLe(p, 11, 0)) return;
        Fx.draw(10, Particle.HAPPY_VILLAGER, Vec.above(p.getLocation(), 1), U.vec(0.3, 0.3, 0.3), 0, false);
        pay(p, 15);
        setCd(p, 11, 180);
        Sched.repeat(3, 3, i -> {
            Fx.sound("entity.experience_orb.pickup", 1, i / 7.0 + 1, p);
            return true;
        }, () -> biomeGift(p, p, true));
    }

    static final String[] BIOMES = {"forest", "grove", "mushroom", "old", "beach", "ocean", "birch", "jungle", "plains", "taiga", "desert", "lush", "cherry"};

    /** the biome blessing of Germination: on yourself / an ally (good = true) or a curse on an enemy (good = false) */
    static void biomeGift(Player a, Entity target, boolean good) {
        String b = biome(a);
        if (!any(b, BIOMES)) {
            Fx.sound("block.anvil.land", a);
            return;
        }
        int t = 600;
        if (good) {
            if (any(b, "forest", "grove", "lush")) { pling(a); U.potion(target, PotionEffectType.REGENERATION, 1, t); }
            if (b.contains("mushroom")) { pling(a); U.potion(target, PotionEffectType.ABSORPTION, 4, t); }
            if (b.contains("cherry")) { pling(a); U.potion(target, PotionEffectType.REGENERATION, 2, t); }
            if (b.contains("old growth")) { meal(a, "item.shield.block"); U.potion(target, PotionEffectType.RESISTANCE, 1, t); }
            if (any(b, "beach", "ocean")) { meal(a, "entity.hostile.splash"); U.potion(target, PotionEffectType.DOLPHINS_GRACE, 1, t); }
            if (b.contains("birch")) { meal(a, "entity.player.attack.sweep"); U.potion(target, PotionEffectType.SPEED, 1, t); }
            if (b.contains("jungle")) { meal(a, "block.flowering_azalea.break"); U.potion(target, PotionEffectType.STRENGTH, 1, t); }
            if (b.contains("plains")) { meal(a, "block.note_block.bell"); U.potion(target, PotionEffectType.HERO_OF_THE_VILLAGE, 2, t); }
            if (b.contains("taiga")) { meal(a, "block.note_block.bell"); U.potion(target, PotionEffectType.FIRE_RESISTANCE, 1, t); }
            if (b.contains("desert")) { meal(a, "block.wool.break"); U.potion(target, PotionEffectType.HASTE, 1, t); }
        } else {
            if (any(b, "forest", "grove", "lush")) { pling(a); U.potion(target, PotionEffectType.WITHER, 1, t); }
            if (b.contains("cherry")) { pling(a); U.potion(target, PotionEffectType.WITHER, 2, t); }
            if (b.contains("mushroom")) { pling(a); U.potion(target, PotionEffectType.BLINDNESS, 1, t); }
            if (b.contains("old growth")) { meal(a, "item.shield.block"); U.potion(target, PotionEffectType.DARKNESS, 1, t); }
            if (any(b, "beach", "ocean")) { meal(a, "entity.hostile.splash"); U.potion(target, PotionEffectType.MINING_FATIGUE, 1, t); }
            if (b.contains("birch")) { meal(a, "entity.player.attack.sweep"); U.potion(target, PotionEffectType.SLOWNESS, 3, t); }
            if (b.contains("jungle")) { meal(a, "block.flowering_azalea.break"); U.potion(target, PotionEffectType.POISON, 2, t); }
            if (b.contains("plains")) { meal(a, "block.note_block.bell"); U.potion(target, PotionEffectType.WEAKNESS, 1, t); }
            if (b.contains("taiga")) { meal(a, "block.note_block.bell"); target.setFreezeTicks(600); }
            if (b.contains("desert")) { meal(a, "block.wool.break"); U.potion(target, PotionEffectType.HUNGER, 3, t); }
        }
    }

    static void pling(Player a) {
        Fx.sound("item.bone_meal.use", 2, 0.8, a);
        Fx.sound("block.note_block.pling", 2, 1.3, a);
    }

    static void meal(Player a, String second) {
        Fx.sound("item.bone_meal.use", 2, 0.8, a);
        Fx.sound(second, 1, 0.9, a);
    }

    @EventHandler(ignoreCancelled = true)
    public void germinationHit(EntityDamageByEntityEvent e) {
        Entity v = e.getEntity();
        if (v instanceof ItemFrame) return;
        if (!(Core.attacker(e) instanceof Player a)) return;
        if (!isAuth(a) || !Items.isAir(U.tool(a))) return;
        if (!D.skill(a, "life.skill.germination") || !D.enabled(a, "life.germination")) return;
        if (!D.elixirGt(a, 14) || !cdLe(a, 11, 0)) return;
        Fx.draw(10, Particle.HAPPY_VILLAGER, Vec.above(a.getLocation(), 1), U.vec(0.3, 0.3, 0.3), 0, false);
        pay(a, 15);
        setCd(a, 11, 180);
        if (D.trusted(a, v)) biomeGift(a, v, true);
        else {
            Fx.draw(10, Particle.LARGE_SMOKE, v.getLocation(), U.vec(0.3, 0.3, 0.3), 0.05, false);
            biomeGift(a, v, false);
        }
    }

    public static void menu(Player p, int page) { LifeMenu.menu(p, page); }
}
