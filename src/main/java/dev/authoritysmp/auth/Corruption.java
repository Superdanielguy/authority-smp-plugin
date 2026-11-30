package dev.authoritysmp.auth;

import com.destroystokyo.paper.event.player.PlayerStopSpectatingEntityEvent;
import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import dev.authoritysmp.AuthorityPlugin;
import dev.authoritysmp.Core;
import dev.authoritysmp.core.*;
import io.papermc.paper.event.entity.EntityLoadCrossbowEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

/** Port of corruption.sk (Authority 5). */
public final class Corruption implements Listener {

    static String u(Entity e) { return D.u(e); }

    static boolean isAuth(Entity e) { return D.isAuth(e, 5); }

    static String cdKey(Entity e, int slot) { return D.cdKey(e, 5, slot); }

    static boolean cdLe(Entity e, int slot, double v) { return Vars.le(cdKey(e, slot), v); }

    static void setCd(Entity e, int slot, double v) { Vars.set(cdKey(e, slot), v); }

    static AuthorityPlugin pl() { return AuthorityPlugin.get(); }

    static boolean undead(EntityType t) {
        Tag<EntityType> tag = Bukkit.getTag("entity_types", NamespacedKey.minecraft("undead"), EntityType.class);
        return tag != null && tag.isTagged(t);
    }

    static void takeOne(Player p, boolean mainHand) {
        ItemStack t = mainHand ? p.getInventory().getItemInMainHand() : p.getInventory().getItemInOffHand();
        if (t.getAmount() > 1) t.setAmount(t.getAmount() - 1);
        else if (mainHand) p.getInventory().setItemInMainHand(null);
        else p.getInventory().setItemInOffHand(null);
    }

    static void hideFromAll(Player p) { for (Player o : Bukkit.getOnlinePlayers()) if (o != p) o.hidePlayer(pl(), p); }

    static void revealToAll(Player p) { for (Player o : Bukkit.getOnlinePlayers()) if (o != p) o.showPlayer(pl(), p); }

    static void killFirstPassenger(Entity e) {
        List<Entity> ps = e.getPassengers();
        if (!ps.isEmpty()) kill(ps.get(0));
    }

    /** Skript's "kill": removes the helper entities without drops */
    static void kill(Entity e) {
        if (e == null) return;
        if (e instanceof LivingEntity le && !(e instanceof ArmorStand) && !(e instanceof Player)) le.setHealth(0);
        e.remove();
    }

    // ================================================================== actionbar

    public static void actionbar(Player p) {
        boolean[] f = {false};
        Sched.repeat(5, 5, i -> {
            if (!p.isOnline()) return false;
            step(p, f);
            return true;
        });
    }

    static boolean shard(ItemStack i) { return Items.any(i, Material.PRISMARINE_SHARD, Material.AMETHYST_SHARD, Material.ECHO_SHARD); }

    static int concCost(ItemStack i) {
        if (Items.is(i, Material.PRISMARINE_SHARD)) return 15;
        if (Items.is(i, Material.ECHO_SHARD)) return 20;
        return 10;
    }

    static void step(Player p, boolean[] f) {
        if (Vars.has("-disguise::" + u(p))) f[0] = true;
        // the terminal (holding a Laderite Crystal, or while Inverted World is open)
        if (InvertedWorld.bar(p)) return;
        ItemStack tool = U.tool(p), off = U.offhand(p);
        boolean conc = D.skill(p, "corruption.skill.concoctions") && D.enabled(p, "corruption.concoctions");
        if (shard(tool)) {
            if (conc) {
                f[0] = true;
                if (U.onCooldown(p, tool)) Txt.actionbar(p, "<##9945AB>Deceitful Concoctions &a" + (int) Math.floor(U.cooldownSeconds(p, tool)) + "s");
                else Txt.actionbar(p, "<##9945AB>Deceitful Concoctions <##2BBBE0>🧪 " + concCost(tool));
            }
        } else if (shard(off)) {
            if (Items.is(tool, Material.CROSSBOW) && conc) {
                f[0] = true;
                if (U.onCooldown(p, tool)) Txt.actionbar(p, "<##9945AB>Deceitful Concoctions &a" + (int) Math.floor(U.cooldownSeconds(p, tool)) + "s");
                else Txt.actionbar(p, "<##9945AB>Deceitful Concoctions <##2BBBE0>🧪 " + concCost(off));
            }
        } else if (Items.is(tool, Material.ENDER_EYE)) {
            if (D.skill(p, "corruption.skill.subversion") && D.enabled(p, "corruption.subversion")) {
                f[0] = true;
                if (U.onCooldown(p, tool)) {
                    Integer cd = Vars.integer(cdKey(p, 11));
                    Txt.actionbar(p, "<##3A0064>Subversion &a" + (cd == null ? "" : Shapes.returnTime(cd)));
                } else Txt.actionbar(p, "<##3A0064>Subversion <##2BBBE0>🧪 40");
            }
        } else if (CorruptionPaths.CURSES.containsKey(tool.getType())) {
            if (D.skill(p, CorruptionMenu.ROT) && D.skill(p, "corruption.skill.blightbloom") && D.enabled(p, "corruption.blightbloom")) {
                f[0] = true;
                Txt.actionbar(p, "<##C266E0>Blight Bloom <##2BBBE0>🧪 10");
            }
        } else if (Items.is(tool, Material.CHORUS_FRUIT)) {
            if (D.skill(p, CorruptionMenu.DECEIT) && D.skill(p, "corruption.skill.stolenstep") && D.enabled(p, "corruption.stolenstep")) {
                f[0] = true;
                Txt.actionbar(p, "<##6B5A8E>Stolen Step &a" + Shapes.returnElixir(Vars.integer(cdKey(p, 8)), 25));
            }
        }
        if (!f[0] && Items.model(tool) != 11) Wrath.techniqueBar(p, 5);
    }

    // ================================================================== passives

    @EventHandler(ignoreCancelled = true)
    public void venom(EntityDamageByEntityEvent e) {
        Entity a = Core.attacker(e);
        if (a == null || !isAuth(a)) return;
        Entity v = e.getEntity();
        if (U.hasPotion(a, PotionEffectType.POISON)) U.potion(v, PotionEffectType.POISON, 1, 100);
        if (U.hasPotion(a, PotionEffectType.WITHER)) U.potion(v, PotionEffectType.WITHER, 1, 100);
        double n = 0;
        for (Player o : U.nearPlayers(a.getLocation(), 10)) if (o != a && isAuth(o)) n += 0.4;
        e.setDamage(e.getDamage() + n * 2);
    }

    /** Friend of Foes: Corruption takes half damage from undead (the script checked the victim's tags, so it never ran) */
    @EventHandler(ignoreCancelled = true)
    public void friendOfFoes(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player v) || !isAuth(v)) return;
        Entity a = Core.attacker(e);
        if (a == null || !undead(a.getType())) return;
        e.setDamage(e.getDamage() * 0.5);
    }

    @EventHandler(ignoreCancelled = true)
    public void evilFriend(EntityTargetEvent e) {
        Entity t = e.getTarget();
        if (t == null || !undead(e.getEntity().getType())) return;
        if (isAuth(t) && D.skill(t, "corruption.skill.evilfriend")) e.setCancelled(true);
    }

    @EventHandler
    public void tame(PlayerInteractEntityEvent e) {
        Player p = e.getPlayer();
        Entity en = e.getRightClicked();
        ItemStack tool = U.tool(p);
        boolean zombie = (en instanceof Zombie && (en.getType() == EntityType.ZOMBIE || en.getType() == EntityType.DROWNED || en.getType() == EntityType.HUSK))
                && Items.is(tool, Material.ROTTEN_FLESH);
        boolean skeleton = (en.getType() == EntityType.SKELETON || en.getType() == EntityType.STRAY) && Items.is(tool, Material.BONE);
        if (!zombie && !skeleton) return;
        // Friend of Evil's feeding (the script let anyone do it)
        if (!isAuth(p) || !D.skill(p, "corruption.skill.evilfriend")) return;
        Player target = null;
        for (Player o : U.nearPlayers(p.getLocation(), 200)) {
            if (o == p || D.trusted(p, o)) continue;
            target = o;
            break;
        }
        if (en instanceof Mob m) m.setTarget(target);
        Fx.draw(10, Particle.HEART, en.getLocation(), U.vec(0.4, 0.4, 0.4), 0.1, false);
        takeOne(p, true);
        if (zombie) {
            Fx.sound("entity.camel.eat", 1, 0.85, en);
            Fx.sound("entity.strider.eat", en);
        } else Fx.sound("entity.mule.eat", 1, 1.1, en);
    }

    // ================================================================== nametags + disguise

    static final String NAMETAG = "authority_nametag";
    static final Map<UUID, Collection<ProfileProperty>> OWN_SKIN = new HashMap<>();

    public static void enable() {
        cleanNametags();
        Cmd.register("parasitedebug", List.of(), true, (s, a) -> {
            if (!(s instanceof Player p)) return;
            int n = 0;
            for (World w : Bukkit.getWorlds()) for (Endermite m : w.getEntitiesByClass(Endermite.class))
                if (u(p).equals(Vars.str("-ability..parasiteowner::" + u(m)))) n++;
            int c = 0;
            for (Player o : Bukkit.getOnlinePlayers()) if (Vars.has("-ability..cyst::" + u(p) + "::" + u(o))) c++;
            Txt.send(p, "&7Parasites out: &f" + n + " &7| Cysts: &f" + c + " &7| Elixir: &f" + Txt.of(Vars.get("elixir::" + u(p))));
        }, null);
        Cmd.register("authimport", List.of(), true, (s, a) -> {
            int n = Migrate.run(s);
            if (n < 0) Txt.send(s, "&cNo export found at plugins/Skript/logs/authority-export.log");
            else Vars.save(new java.io.File(pl().getDataFolder(), "variables.yml"));
        }, null);
    }

    public static void disable() {
        cleanNametags();
        for (Entity e : RIFTS.keySet()) kill(e);
        RIFTS.clear();
    }

    static void cleanNametags() {
        for (World w : Bukkit.getWorlds()) for (ArmorStand a : w.getEntitiesByClass(ArmorStand.class))
            if (a.getScoreboardTags().contains(NAMETAG)) a.remove();
    }

    static String tabName(Player p) {
        Component c = p.playerListName();
        return c == null ? p.getName() : Txt.plain(c);
    }

    /** "set skin of p to skin of name" */
    static void skin(Player p, String name) {
        OWN_SKIN.computeIfAbsent(p.getUniqueId(), k -> textures(p.getPlayerProfile()));
        if (name.equalsIgnoreCase(p.getName())) {
            Collection<ProfileProperty> own = OWN_SKIN.remove(p.getUniqueId());
            if (own != null) { applySkin(p, own); return; }
        }
        Player online = Bukkit.getPlayerExact(name);
        if (online != null && online != p) {
            Collection<ProfileProperty> src = OWN_SKIN.getOrDefault(online.getUniqueId(), textures(online.getPlayerProfile()));
            applySkin(p, src);
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(pl(), () -> {
            try {
                PlayerProfile prof = Bukkit.createProfile(name);
                prof.complete(true);
                Collection<ProfileProperty> t = textures(prof);
                Bukkit.getScheduler().runTask(pl(), () -> { if (p.isOnline()) applySkin(p, t); });
            } catch (Throwable ignored) {}
        });
    }

    static Collection<ProfileProperty> textures(PlayerProfile prof) {
        List<ProfileProperty> out = new ArrayList<>();
        for (ProfileProperty pp : prof.getProperties()) if (pp.getName().equals("textures")) out.add(pp);
        return out;
    }

    static void applySkin(Player p, Collection<ProfileProperty> t) {
        if (t == null || t.isEmpty()) return;
        PlayerProfile prof = p.getPlayerProfile();
        prof.removeProperty("textures");
        for (ProfileProperty pp : t) prof.setProperty(pp);
        p.setPlayerProfile(prof);
    }

    static void customNametag(Player p, String name) {
        if (Vars.has("-customnametag::" + u(p))) killFirstPassenger(p);
        ArmorStand a = p.getWorld().spawn(p.getLocation(), ArmorStand.class, s -> {
            s.setSilent(true);
            s.setInvisible(true);
            s.setMarker(true);
            s.setInvulnerable(true);
            s.setCustomNameVisible(true);
            s.addScoreboardTag(NAMETAG);
            s.customName(Txt.c(name));
        });
        Vars.set("-customnametag::" + u(p), name);
        p.addPassenger(a);
        p.hideEntity(pl(), a);
    }

    static void resetName(Player p) {
        p.playerListName(Txt.c(p.getName()));
        p.displayName(Txt.c(p.getName()));
        skin(p, p.getName());
    }

    static void endDisguiseMob(Player p) {
        Object d = Vars.get("-disguise::" + u(p));
        if (d instanceof Entity e) kill(e);
        Vars.delete("-disguise::" + u(p));
    }

    @EventHandler
    public void passengerDeath(EntityDeathEvent e) { killFirstPassenger(e.getEntity()); }

    @EventHandler
    public void worldChange(PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        killFirstPassenger(p);
        String tab = tabName(p);
        if (!tab.contains(p.getName())) {
            cleanNametags();
            customNametag(p, tab);
        }
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        endDisguiseMob(p);
        cleanNametags();
        killFirstPassenger(p);
        Vars.deleteList("-arrows.amethyst." + u(p));
        Vars.delete("-vanished::" + u(p));
        Vars.deleteList("-arrows.prismarine." + u(p));
    }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Vars.delete("-corruption..rift::" + u(p));
        Sched.later(1, () -> {
            for (Player o : Bukkit.getOnlinePlayers()) if (Vars.has("-disguise::" + u(o))) p.hidePlayer(pl(), o);
        });
    }

    @EventHandler
    public void playerDeath(PlayerDeathEvent e) {
        Player v = e.getEntity();
        endDisguiseMob(v);
        if (!tabName(v).equals(v.getName())) resetName(v);
        for (Player o : Bukkit.getOnlinePlayers()) Vars.delete("-ability..cyst::" + u(o) + "::" + u(v));
        Vars.delete("-vanished::" + u(v));
        Vars.deleteList("-arrows.amethyst." + u(v));
        Vars.deleteList("-arrows.prismarine." + u(v));
    }

    @EventHandler(ignoreCancelled = true)
    public void noEat(PlayerItemConsumeEvent e) {
        if (Vars.has("-disguise::" + u(e.getPlayer()))) e.setCancelled(true);
    }

    static void disguise(Player p, Entity e) {
        String uu = u(p);
        if (e == p) {
            Vars.delete("-customnametag::" + uu);
            Fx.soundTo("block.portal.ambient", 0.7, 1, p);
            Fx.soundTo("block.respawn_anchor.charge", 0.5, 0.8, p);
            setCd(p, 4, 300);
            killFirstPassenger(p);
            resetName(p);
            endDisguiseMob(p);
            return;
        }
        Fx.soundTo("block.portal.ambient", 0.7, 1, p);
        Fx.soundTo("block.respawn_anchor.charge", 0.5, 0.8, p);
        setCd(p, 4, 5);
        killFirstPassenger(p);
        if (e instanceof Player ep) {
            String name = ep.getName();
            p.displayName(Txt.c(name));
            customNametag(p, name);
            p.playerListName(Txt.c(name));
            skin(p, name);
            endDisguiseMob(p);
            return;
        }
        p.playerListName(Txt.c(p.getName()));
        p.displayName(Txt.c(p.getName()));
        skin(p, p.getName());
        EntityType type = e.getType();
        Sched.later(1, () -> {
            if (!type.isSpawnable() || type.getEntityClass() == null) return;
            Entity m = p.getWorld().spawn(p.getLocation(), type.getEntityClass());
            Vars.set("-disguise::" + uu, m);
            hideFromAll(p);
            p.hideEntity(pl(), m);
            int[] c = {10};
            Sched.loopWhile(1, () -> {
                if (!p.isOnline()) return false;
                Object d = Vars.get("-disguise::" + uu);
                if (!(d instanceof Entity de) || !U.alive(de)) return false;
                if (!U.alive(p)) return false;
                de.teleport(p.getLocation());
                Txt.actionbar(p, "&7Disguised - &a" + type.name().toLowerCase(Locale.ROOT).replace('_', ' '));
                c[0]++;
                if (c[0] >= 10) {
                    c[0] = 0;
                    if (de instanceof LivingEntity le) disguiseAggro(le, p);
                }
                return true;
            }, () -> {
                setCd(p, 4, 300);
                endDisguiseMob(p);
                revealToAll(p);
                if (p.isOnline()) disguise(p, p);
            });
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void bodyTarget(EntityTargetEvent e) {
        Entity t = e.getTarget();
        if (t != null && Vars.get("-disguise::" + u(t)) == e.getEntity()) e.setCancelled(true);
    }

    static void disguiseAggro(LivingEntity m, Player owner) {
        if (!U.alive(m)) return;
        if (m instanceof Warden w) w.clearAnger(owner);
        double best = 999;
        Player t = null;
        for (Player o : U.nearPlayers(m.getLocation(), 16)) {
            if (o == owner || D.trusted(owner, o) || !U.alive(o)) continue;
            if (o.getGameMode() != GameMode.SURVIVAL && o.getGameMode() != GameMode.ADVENTURE) continue;
            double d = o.getLocation().distance(m.getLocation());
            if (!(d < best)) continue;
            best = d;
            t = o;
        }
        if (t == null) return;
        if (m instanceof Warden w) w.setAnger(t, 150);
        if (m instanceof Mob mob) mob.setTarget(t);
    }

    @EventHandler(ignoreCancelled = true)
    public void bodyHits(EntityDamageByEntityEvent e) {
        Entity a = Core.attacker(e);
        if (a != null && Vars.get("-disguise::" + u(e.getEntity())) == a) {
            e.setCancelled(true);
            return;
        }
        if (e.getEntity() instanceof Player && a != null && Vars.has("-disguise::" + u(a))) endDisguiseMob((Player) a);
    }

    @EventHandler
    public void bodyDies(EntityDeathEvent e) {
        for (Player o : Bukkit.getOnlinePlayers()) {
            if (Vars.get("-disguise::" + u(o)) != e.getEntity()) continue;
            e.getDrops().clear();
            endDisguiseMob(o);
            revealToAll(o);
            disguise(o, o);
        }
        Entity a = e.getEntity().getKiller();
        if (e.getEntity().getLastDamageCause() instanceof EntityDamageByEntityEvent ee) a = Core.attacker(ee);
        if (a != null && D.skill(a, "corruption.skill.disguise")) Vars.set("-disguise.entity::" + u(a), e.getEntity());
    }

    public static void disguise(Player p) {
        if (!isAuth(p) || !D.skill(p, "corruption.skill.disguise")) return;
        if (!cdLe(p, 4, 0)) return;
        if (Vars.has("-disguise::" + u(p))) disguise(p, p);
        if (!tabName(p).equals(p.getName())) disguise(p, p);
        else if (D.elixirGt(p, 59)) {
            Object e = Vars.get("-disguise.entity::" + u(p));
            if (e instanceof Entity en) {
                D.takeElixir(p, 60);
                disguise(p, en);
            } else Txt.send(p, "<##FF0000>You do not have a last killed entity set");
        }
    }

    // ================================================================== Parasite

    public static void parasite(Player p) {
        if (!isAuth(p) || !D.skill(p, "corruption.skill.parasite")) return;
        if (!D.elixirGt(p, 34) || !cdLe(p, 3, 0)) return;
        setCd(p, 3, 40);
        D.takeElixir(p, 35);
        spawnParasite(p, p.getLocation());
    }

    static void spawnParasite(Player p, Location l) {
        Fx.sound("entity.skeleton_horse.ambient", l);
        Fx.sound("block.trial_spawner.spawn_mob", l);
        Endermite e = l.getWorld().spawn(l, Endermite.class);
        String list = "-ability..parasite::" + u(p);
        Vars.listAdd(list, u(e));
        Vars.set("-ability..parasiteowner::" + u(e), u(p));
        Core.setBase(e, Attribute.MAX_HEALTH, 60);
        e.setHealth(60);
        Core.setBase(e, Attribute.MOVEMENT_SPEED, 0.4);
        Core.setBase(e, Attribute.FOLLOW_RANGE, 40);
        Color purple = Fx.color("purple");
        int[] c = {10};
        Sched.repeat(450, 2, i -> {
            if (!U.alive(e)) return false;
            Fx.dust(1, purple, 1, e.getLocation(), null, 0, false);
            c[0]++;
            if (c[0] >= 5) {
                c[0] = 0;
                parasiteTarget(e, p);
                biteCheck(e, p);
            }
            return true;
        }, () -> {
            Fx.draw(3, Particle.LARGE_SMOKE, e.getLocation(), null, 0, false);
            e.remove();
            Vars.listRemove(list, u(e));
            Vars.delete("-ability..parasiteowner::" + u(e));
        });
    }

    static void infect(Player owner, Player victim) {
        String k = "-ability..cyst::" + u(owner) + "::" + u(victim);
        if (Vars.has(k)) return;
        Vars.set(k, true);
        Fx.dust(5, Fx.color("purple"), 1, Vec.above(victim.getLocation(), 1), U.vec(0.3, 0.4, 0.3), 0, false);
    }

    static void biteCheck(LivingEntity e, Player owner) {
        for (Player o : U.nearPlayers(e.getLocation(), 1.5)) {
            if (o == owner || !U.alive(o)) continue;
            if (o.getGameMode() != GameMode.SURVIVAL && o.getGameMode() != GameMode.ADVENTURE) continue;
            infect(owner, o);
        }
    }

    static void parasiteTarget(LivingEntity e, Player owner) {
        double best = 999;
        Player t = null;
        for (Player o : U.nearPlayers(e.getLocation(), 25)) {
            if (o == owner || D.trusted(owner, o) || !U.alive(o)) continue;
            if (o.getGameMode() != GameMode.SURVIVAL && o.getGameMode() != GameMode.ADVENTURE) continue;
            double d = o.getLocation().distance(e.getLocation());
            if (Vars.has("-ability..cyst::" + u(owner) + "::" + u(o))) d += 30;
            if (!(d < best)) continue;
            best = d;
            t = o;
        }
        if (t != null && e instanceof Mob m) m.setTarget(t);
    }

    @EventHandler(ignoreCancelled = true)
    public void parasiteNoOwner(EntityTargetEvent e) {
        if (!(e.getEntity() instanceof Endermite) || e.getTarget() == null) return;
        if (u(e.getTarget()).equals(Vars.str("-ability..parasiteowner::" + u(e.getEntity())))) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void bite(EntityDamageByEntityEvent e) {
        Entity a = Core.attacker(e);
        if (!(a instanceof Endermite)) return;
        String o = Vars.str("-ability..parasiteowner::" + u(a));
        if (o == null) return;
        e.setDamage(e.getDamage() + 12);
        if (!(e.getEntity() instanceof Player v)) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!u(p).equals(o)) continue;
            infect(p, v);
            parasiteTarget((LivingEntity) a, p);
            break;
        }
    }

    @EventHandler
    public void burst(PlayerInteractEvent e) {
        if (!Wrath.rightClick(e)) return;
        Player p = e.getPlayer();
        if (!D.skill(p, "corruption.skill.parasite")) return;
        // shift + double right-click, so it doesn't go off by accident in a fight
        if (!p.isSneaking()) return;
        String dc = "doubleclick::" + u(p);
        if (Vars.isTrue(dc)) {
            Vars.delete(dc);
            boolean alive = false;
            for (World w : Bukkit.getWorlds()) {
                for (Endermite m : w.getEntitiesByClass(Endermite.class))
                    if (m.isValid() && u(p).equals(Vars.str("-ability..parasiteowner::" + u(m)))) { alive = true; break; }
                if (alive) break;
            }
            if (!alive) Txt.send(p, "&7You need at least &f1&7 living parasite to burst.");
            else if (!Vars.listSet("-ability..cyst::" + u(p))) Txt.send(p, "&7No cysts yet - a parasite has to bite an enemy first.");
            else if (Vars.lt("elixir::" + u(p), 10)) Txt.send(p, "&cYou need &f10&c elixir to burst your parasites.");
            else {
                Fx.sound("entity.endermite.death", 1, 0.7, p);
                Fx.draw(3, Particle.LARGE_SMOKE, p.getLocation(), null, 0, false);
                List<Player> victims = new ArrayList<>();
                for (Player o : Bukkit.getOnlinePlayers()) if (Vars.has("-ability..cyst::" + u(p) + "::" + u(o))) victims.add(o);
                Vars.deleteList("-ability..cyst::" + u(p));
                for (World w : Bukkit.getWorlds()) for (Endermite m : w.getEntitiesByClass(Endermite.class)) {
                    if (!u(p).equals(Vars.str("-ability..parasiteowner::" + u(m)))) continue;
                    Fx.draw(3, Particle.LARGE_SMOKE, m.getLocation(), null, 0, false);
                    m.remove();
                }
                Vars.deleteList("-ability..parasite::" + u(p));
                setCd(p, 3, 90);
                D.takeElixir(p, 10);
                Stepper.each(victims, 1, ve -> {
                    Fx.dust(5, Fx.color("purple"), 2, ve.getLocation(), U.vec(0.2, 0.2, 0.2), 0, false);
                    spawnParasite(p, ve.getLocation());
                    return true;
                });
            }
        } else {
            Vars.set(dc, true);
            Sched.later(4, () -> Vars.delete(dc));
        }
    }

    /** loops a list, waiting `delay` ticks after each element whose body returned true */
    static final class Stepper {
        static <T> void each(List<T> list, int delay, java.util.function.Predicate<T> body) { Sky.each(list, delay, body); }
    }

    // ================================================================== Unveiled

    /** rift endermen -> spawned for a creative player */
    static final Map<Entity, Boolean> RIFTS = new HashMap<>();

    public static void unveiled(Player p) {
        if (!isAuth(p) || !D.skill(p, "corruption.skill.unveiled")) return;
        if (!D.elixirGt(p, 29) || !cdLe(p, 2, 0)) return;
        setCd(p, 2, 13);
        D.takeElixir(p, 30);
        Fx.sound("entity.enderman.teleport", 1, 0.75, p);
        Fx.sound("entity.evoker.cast_spell", p);
        Fx.sound("entity.breeze.slide", 3, 1, p);
        Vector v = Vec.between(p.getLocation(), Vec.infront(p.getLocation(), 10));
        Location loc = Vec.above(p.getLocation(), 0.5);
        riftView(p, 25, v.clone());
        Location[] e = {null};
        Sched.repeat(16, 1, i -> {
            int lv = i;
            if (lv > 2 && p.getGameMode() != GameMode.SPECTATOR) return false;
            Vec.setLength(v, lv / 1.5);
            e[0] = Vec.add(loc, v);
            Fx.draw(1, Particle.WITCH, e[0], null, 0, false);
            Fx.draw(3, Particle.PORTAL, e[0]);
            return true;
        }, () -> {
            if (e[0] == null) return;
            Fx.draw(5, Particle.SMOKE, e[0], null, 0.2, false);
            Fx.draw(10, Particle.SMOKE, e[0], null, 0.1, false);
            Fx.draw(10, Particle.LARGE_SMOKE, e[0], null, 0.05, false);
        });
    }

    static void riftView(Player p, int d, Vector v) {
        Enderman e = p.getWorld().spawn(p.getLocation(), Enderman.class, en -> {
            en.setInvulnerable(true);
            en.setGravity(false);
            en.setSilent(true);
            en.addPotionEffect(new org.bukkit.potion.PotionEffect(PotionEffectType.INVISIBILITY, 9999, 1, false, false));
        });
        e.addPotionEffect(new org.bukkit.potion.PotionEffect(PotionEffectType.INVISIBILITY, 4000, 0, false, false));
        RIFTS.put(e, p.getGameMode() == GameMode.CREATIVE);
        Location loc = p.getLocation();
        p.setGameMode(GameMode.SPECTATOR);
        p.setSpectatorTarget(e);
        Vars.set("-corruption..rift::" + u(p), true);
        Sched.repeat(d, 1, i -> {
            if (p.getGameMode() != GameMode.SPECTATOR) return false;
            Vec.setLength(v, i / 1.5);
            e.teleport(Vec.add(loc, v));
            return true;
        }, () -> Sched.later(1, () -> {
            Vars.delete("-corruption..rift::" + u(p));
            if (p.isOnline()) {
                p.setGameMode(GameMode.SURVIVAL);
                U.push(p, p.getLocation().getDirection(), 0.65);
            }
            RIFTS.remove(e);
            e.remove();
        }));
    }

    @EventHandler(ignoreCancelled = true)
    public void noSpectateTeleport(PlayerTeleportEvent e) {
        if (Vars.isTrue("-corruption..rift::" + u(e.getPlayer())) && e.getCause() == PlayerTeleportEvent.TeleportCause.SPECTATE) e.setCancelled(true);
    }

    @EventHandler
    public void stopSpectating(PlayerStopSpectatingEntityEvent e) {
        if (!(e.getSpectatorTarget() instanceof Enderman)) return;
        Player p = e.getPlayer();
        Sched.now(() -> {
            if (!p.isOnline()) return;
            p.setGameMode(GameMode.SURVIVAL);
            Entity nearest = null;
            double best = Double.MAX_VALUE;
            for (Enderman m : p.getWorld().getEntitiesByClass(Enderman.class)) {
                double d = m.getLocation().distanceSquared(p.getLocation());
                if (d < best) { best = d; nearest = m; }
            }
            if (nearest != null && Boolean.TRUE.equals(RIFTS.get(nearest))) p.setGameMode(GameMode.CREATIVE);
        });
    }

    // ================================================================== Corrosion

    public static void corrosion(Player p) {
        if (!isAuth(p) || !D.skill(p, "corruption.skill.corrosion")) return;
        if (!D.elixirGt(p, 24)) return;
        String k = "-corruption..corrosion::" + u(p);
        int delay = 4;
        if (Vars.gt(cdKey(p, 1), 0)) Vars.delete(k);
        else {
            Vars.add(k, 1);
            if (Vars.eq(k, 2) && D.elixirGt(p, 39)) {
                Txt.title(p, "", "&eᴇɴʜᴀɴᴄᴇᴅ", 0, 10, 2);
                Fx.soundTo("entity.experience_orb.pickup", 1, 1.15, p);
                delay += 2;
            }
        }
        Sched.later(delay, () -> {
            if (!cdLe(p, 1, 0)) return;
            if (!Vars.gt(k, 0)) return;
            boolean extra = Vars.gt(k, 1) && D.elixirGt(p, 39);
            Vars.delete(k);
            Fx.sound("entity.evoker_fangs.attack", 1, 1.2, p);
            Fx.sound("entity.breeze.death", 1, 1.2, p);
            setCd(p, 1, 30);
            D.takeElixir(p, 25);
            if (extra) D.takeElixir(p, 15);
            blast(p, 2.25, 0, 0);
            if (extra) Sched.later(3, () -> {
                blast(p, 1.5, -15, 0);
                Sched.later(4, () -> blast(p, 1.5, 15, 0));
            });
        });
    }

    @EventHandler
    public void corrosionDeath(EntityDeathEvent e) { Vars.delete("-corruption..corrosion::" + u(e.getEntity())); }

    static void damageArmor(LivingEntity e, EquipmentSlot slot, int by) {
        if (e.getEquipment() == null) return;
        ItemStack i = e.getEquipment().getItem(slot);
        if (i == null || i.getType().isAir() || !(i.getItemMeta() instanceof Damageable dm)) return;
        dm.setDamage(Math.max(0, dm.getDamage() + by));
        i.setItemMeta(dm);
        e.getEquipment().setItem(slot, i);
    }

    static void blast(Player p, double radius0, double yaw, double force) {
        double length = 16 + force;
        Vector v = Vec.between(p.getLocation(), Vec.infront(p.getLocation(), length));
        // "rotate {_v} around the y axis by yaw" and then "set yaw of {_v} to yaw of {_v} + yaw": both turn it
        Vec.setYaw(v, Vec.yaw(v) + yaw);
        Vec.setYaw(v, Vec.yaw(v) + yaw);
        Location[] loc = {Vec.infront(p.getEyeLocation(), 1)};
        Fx.sound("entity.llama.spit", 1.5, 1.1, p);
        Fx.sound("entity.generic.extinguish_fire", 1, 1.3, p);
        Location[] stand = {null};
        var tr = Fx.dustT(Fx.rgb(135, 90, 175), Fx.rgb(155, 0, 205), 1.7);
        Sched.repeat(40, 1, i -> {
            int lv = i;
            Vec.setLength(v, lv);
            if (lv > 5) Vec.setPitch(v, Vec.pitch(v) + 0.3 + lv / 10.0);
            stand[0] = Vec.add(loc[0], v);
            if (lv > 4) loc[0] = Vec.above(loc[0], -lv / 100.0);
            if (Wrath.solid(stand[0])) return false;
            Fx.draw(3, Particle.DUST_COLOR_TRANSITION, stand[0], null, 0.01, tr, true);
            Fx.draw(3, Particle.DUST_COLOR_TRANSITION, stand[0], null, 0.01, tr, true);
            return true;
        }, () -> impact(p, stand[0], radius0));
    }

    static void impact(Player p, Location st, double radius0) {
        if (st == null) return;
        Location loc = Vec.above(st, 0.35);
        Fx.sound("block.slime_block.place", 1, 0.7, loc);
        Fx.sound("block.slime_block.break", 1, 0.7, loc);
        Fx.sound("entity.slime.hurt", 1, 0.7, loc);
        double radius = radius0 * 0.65;
        int counter = 0;
        for (Block b : Life.sphere(loc, radius + 1)) {
            if (!b.getType().isSolid()) continue;
            if (!(b.getY() - 1 < st.getY())) continue;
            counter++;
            if (counter % 2 != 0) continue;
            fakeGround(b.getLocation().add(0.5, 0, 0.5));
        }
        Set<UUID> used = new HashSet<>();
        var t1 = Fx.dustT(Fx.rgb(135, 90, 175), Fx.rgb(155, 0, 185), 1.5);
        var t2 = Fx.dustT(Fx.rgb(165, 0, 205), Fx.rgb(135, 90, 155), 1.5);
        Sched.repeat(60, 2, i -> {
            int lv = i;
            for (Entity en : U.near(loc, radius + 1)) {
                if (en == p || D.trusted(p, en)) continue;
                if (used.add(en.getUniqueId())) U.absoluteDamage(en, p, 1.3);
                U.potion(en, PotionEffectType.WITHER, 2, 100);
                U.push(en, U.down(), 0.4);
                U.potion(en, PotionEffectType.SLOWNESS, 5, 5);
                if ((lv - 1) % 2 == 0 && en instanceof LivingEntity le) {
                    for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
                        if (U.chance(25)) damageArmor(le, s, 1);
                }
                if (radius > 1 && (lv - 1) % 4 == 0) U.setInvulnerable(en, 0);
            }
            Fx.draw(7, Particle.DUST_COLOR_TRANSITION, loc, U.vec(radius, 0.15, radius), 0, t1, true);
            Fx.draw(7, Particle.DUST_COLOR_TRANSITION, loc, U.vec(radius, 0.15, radius), 0, t2, true);
            return true;
        });
    }

    static void fakeGround(Location p) {
        ItemDisplay d = Disp.item(Vec.above(p, 0.7), new ItemStack(Material.PURPLE_WOOL), 2, 1, 2, Display.Billboard.FIXED,
                (float) U.rnd(0, 360), (float) U.rnd(-10, 10), 4);
        var t1 = Fx.dustT(Fx.rgb(165, 90, 175), Fx.rgb(185, 0, 205), 1.5);
        var t2 = Fx.dustT(Fx.rgb(185, 0, 205), Fx.rgb(165, 90, 175), 1.5);
        Sched.repeat(57, 2, i -> {
            int lv = i;
            Fx.draw(1, Particle.DUST_COLOR_TRANSITION, p, U.vec(0.5, 0.5, 0.5), 0, t1, true);
            Fx.draw(1, Particle.DUST_COLOR_TRANSITION, p, U.vec(0.5, 0.5, 0.5), 0, t2, true);
            if (d != null && d.isValid()) {
                if (lv % 5 == 0) d.teleport(Vec.above(d.getLocation(), 0.05));
                else if (lv % 5 == 1) d.teleport(Vec.above(d.getLocation(), -0.05));
            }
            return true;
        }, () -> {
            if (d == null) return;
            Fx.sound("entity.slime.squish", 0.2, 0.7, d.getLocation());
            Sched.repeat(6, 1, i -> {
                if (!d.isValid()) return false;
                d.teleport(Vec.above(d.getLocation(), -0.15));
                Block under = Vec.above(d.getLocation(), -0.1).getBlock();
                Fx.draw(5, Particle.BLOCK, d.getLocation(), null, 0, under.getBlockData(), false);
                return true;
            }, () -> Disp.kill(d));
        });
    }

    // ================================================================== Subversion

    @EventHandler
    public void subversion(PlayerInteractEvent e) {
        if (!Wrath.rightClick(e)) return;
        Player p = e.getPlayer();
        if (!Items.is(U.tool(p), Material.ENDER_EYE) || !p.isSneaking() || !isAuth(p)) return;
        if (!D.skill(p, "corruption.skill.subversion") || !D.enabled(p, "corruption.subversion")) return;
        if (!D.elixirGt(p, 39) || !cdLe(p, 11, 0)) return;
        setCd(p, 11, 180);
        String vk = "-vanished::" + u(p);
        Vars.set(vk, true);
        Location l = p.getLocation();
        Color dark = Fx.rgb(50, 50, 50), mid = Fx.rgb(100, 100, 100);
        for (int y : new int[]{0, 120, 240}) Shapes.inwardsCircle(l, dark, 3.5, 20, y);
        for (int y : new int[]{10, 130, 250}) Shapes.inwardsCircle(l, mid, 3.5, 20, y);
        D.takeElixir(p, 40);
        hideFromAll(p);
        takeOne(p, true);
        p.setCooldown(Material.ENDER_EYE, 3600);
        Fx.sound("entity.illusioner.mirror_move", 1, 0.8, p);
        Sched.repeat(150, 2, i -> {
            int lv = i;
            U.potion(p, PotionEffectType.DARKNESS, 1, 100, true, true);
            U.potion(p, PotionEffectType.INVISIBILITY, 1, 8, true, true);
            if (lv % 8 == 0) Fx.draw(1, Particle.SMOKE, p.getLocation(), null, 0, false);
            if (!Vars.isTrue(vk)) return false;
            if (!U.alive(p)) return false;
            return true;
        }, () -> {
            U.removePotion(p, PotionEffectType.DARKNESS);
            revealToAll(p);
            Fx.draw(10, Particle.LARGE_SMOKE, p.getLocation(), null, 0.1, false);
            Fx.sound("block.fire.extinguish", 0.25, 1, p);
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void ambush(EntityDamageByEntityEvent e) {
        Entity a = Core.attacker(e);
        if (!(a instanceof Player p) || !Vars.isTrue("-vanished::" + u(p))) return;
        Vars.delete("-vanished::" + u(p));
        revealToAll(p);
        Entity v = e.getEntity();
        U.potion(v, PotionEffectType.BLINDNESS, 1, 100);
        Sched.later(1, () -> {
            Location l = v.getLocation();
            Color dark = Fx.rgb(50, 50, 50), mid = Fx.rgb(100, 100, 100);
            for (int y : new int[]{0, 120, 240}) Shapes.outwardsCircle(l, dark, 25, y);
            for (int y : new int[]{10, 130, 250}) Shapes.outwardsCircle(l, mid, 25, y);
            Fx.sound("entity.enderman.teleport", p);
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void noHeal(EntityRegainHealthEvent e) {
        if (e.getEntity() instanceof Player p && Vars.isTrue("-vanished::" + u(p))) e.setCancelled(true);
    }

    // ================================================================== Deceitful Concoctions (shards)

    @EventHandler(ignoreCancelled = true)
    public void concoction(EntityDamageByEntityEvent e) {
        if (!(Core.attacker(e) instanceof Player a) || !isAuth(a)) return;
        if (!D.skill(a, "corruption.skill.concoctions") || !D.enabled(a, "corruption.concoctions")) return;
        ItemStack tool = U.tool(a);
        Material m = tool.getType();
        if (m != Material.AMETHYST_SHARD && m != Material.PRISMARINE_SHARD && m != Material.ECHO_SHARD) return;
        if (!(a.getAttackCooldown() > 0.85)) return;
        if (!D.elixirGt(a, 9)) return;
        Entity v = e.getEntity();
        if (U.onCooldown(a, tool)) {
            Txt.send(a, "&cThis ability is in cooldown for &e" + (int) Math.floor(U.cooldownSeconds(a, tool)) + "s");
            return;
        }
        takeOne(a, true);
        D.takeElixir(a, 9);
        U.setCooldown(a, U.tool(a), 80);
        if (m == Material.AMETHYST_SHARD) {
            Color magenta = Fx.color("magenta");
            Sched.repeat(U.rndInt(4, 6), 15, i -> {
                U.damage(v, 1, DamageType.MAGIC);
                Fx.sound("block.amethyst_block.place", 1, 0.9, v);
                Fx.dust(20, magenta, 1, v.getLocation(), U.vec(0.3, 0.4, 0.3), 0, true);
                return true;
            }, () -> {
                Fx.sound("block.amethyst_block.place", 2, 0.7, v);
                Fx.sound("block.amethyst_block.break", 2, 0.9, v);
                U.damage(v, 3, DamageType.MAGIC);
                Fx.dust(30, magenta, 1, v.getLocation(), U.vec(0.4, 0.45, 0.4), 0, true);
            });
        } else if (m == Material.PRISMARINE_SHARD) {
            Sched.later(1, () -> createPuffer(v.getLocation()));
        } else U.potion(v, PotionEffectType.BLINDNESS, 1, 100);
    }

    static void createPuffer(Location l0) {
        Location l = l0.clone();
        PufferFish f = l.getWorld().spawn(l, PufferFish.class);
        Block b = l.getBlock();
        if (!b.getType().isSolid() && b.getType() != Material.WATER) {
            b.setType(Material.WATER);
            Fx.sound("entity.generic.splash", l);
        }
        Fx.sound("entity.puffer_fish.sting", l);
        Sched.later(80, () -> {
            if (l.getBlock().getType() != Material.WATER) return;
            l.getBlock().setType(Material.AIR);
            f.remove();
        });
    }

    // ================================================================== loading shards into crossbows

    static final String AMETHYST = "&fProjectile: [Amethyst Shard]", PRISMARINE = "&fProjectile: [Prismarine Shard]", ECHO = "&fProjectile: [Echo Shard]";

    @EventHandler
    public void load(EntityLoadCrossbowEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (!D.skill(p, "corruption.skill.concoctions") || !D.enabled(p, "corruption.concoctions")) return;
        boolean main = e.getHand() == EquipmentSlot.HAND;
        ItemStack other = main ? U.offhand(p) : U.tool(p);
        Material m = other == null ? Material.AIR : other.getType();
        String line;
        double cost;
        if (m == Material.AMETHYST_SHARD && D.elixirGt(p, 9)) { line = AMETHYST; cost = 10; }
        else if (m == Material.PRISMARINE_SHARD && D.elixirGt(p, 14)) { line = PRISMARINE; cost = 15; }
        else if (m == Material.ECHO_SHARD && D.elixirGt(p, 19)) { line = ECHO; cost = 20; }
        else return;
        D.takeElixir(p, cost);
        Sched.later(1, () -> {
            ItemStack bow = main ? p.getInventory().getItemInMainHand() : p.getInventory().getItemInOffHand();
            addLore(bow, line);
            takeOne(p, !main);
            ItemMeta im = bow.getItemMeta();
            if (im != null) {
                im.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
                bow.setItemMeta(im);
            }
        });
    }

    static List<Component> lore(ItemStack i) {
        if (i == null || !i.hasItemMeta()) return new ArrayList<>();
        List<Component> l = i.getItemMeta().lore();
        return l == null ? new ArrayList<>() : new ArrayList<>(l);
    }

    static void setLore(ItemStack i, List<Component> l) {
        if (i == null || i.getType().isAir()) return;
        ItemMeta m = i.getItemMeta();
        if (m == null) return;
        m.lore(l.isEmpty() ? null : l);
        i.setItemMeta(m);
    }

    static void addLore(ItemStack i, String line) {
        if (i == null || i.getType().isAir()) return;
        List<Component> l = lore(i);
        l.add(Txt.c(line));
        setLore(i, l);
    }

    static boolean hasLore(ItemStack i, String line) {
        String want = Txt.plain(Txt.c(line));
        for (Component c : lore(i)) if (Txt.plain(c).equals(want)) return true;
        return false;
    }

    static void removeLore(ItemStack i, String line) {
        String want = Txt.plain(Txt.c(line));
        List<Component> l = lore(i);
        if (l.removeIf(c -> Txt.plain(c).equals(want))) setLore(i, l);
    }

    // ================================================================== firing them

    /** projectiles already handled */
    static final Set<UUID> FIRED = new HashSet<>();

    @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR, ignoreCancelled = true)
    public void shoot(ProjectileLaunchEvent e) {
        if (e.getEntity().getShooter() instanceof Player p) fired(p, e.getEntity());
    }

    static void fired(Player p, Projectile pr) {
        if (!D.skill(p, "corruption.skill.concoctions") || !D.enabled(p, "corruption.concoctions")) return;
        if (!FIRED.add(pr.getUniqueId())) return;
        Sched.later(100, () -> FIRED.remove(pr.getUniqueId()));
        ItemStack tool = U.tool(p), off = U.offhand(p);
        boolean bowInHand = Items.any(tool, Material.BOW, Material.CROSSBOW);
        for (String line : new String[]{AMETHYST, PRISMARINE, ECHO}) {
            ItemStack src = null;
            if (hasLore(tool, line)) src = tool;
            else if (hasLore(off, line) && !bowInHand) src = off;
            if (src == null) continue;
            if (line.equals(AMETHYST)) Vars.listAdd("-arrows.amethyst." + u(p), u(pr));
            if (line.equals(PRISMARINE)) Vars.listAdd("-arrows.prismarine." + u(p), u(pr));
            removeLore(src, line);
            removeLore(src, "");
            if (line.equals(AMETHYST)) amethystArrow(pr, p);
            else if (line.equals(PRISMARINE)) prismarineArrow(pr);
            else echoArrow(pr, p);
            Sched.later(1, () -> removeLore(U.tool(p), ""));
        }
    }

    @EventHandler
    public void hit(ProjectileHitEvent e) {
        Projectile pr = e.getEntity();
        if (!(pr.getShooter() instanceof Player p)) return;
        String am = "-arrows.amethyst." + u(p), pm = "-arrows.prismarine." + u(p);
        if (Vars.contains(am, u(pr))) Vars.listRemove(am, u(pr));
        if (Vars.contains(pm, u(pr))) {
            Vars.listRemove(pm, u(pr));
            Entity hitE = e.getHitEntity();
            if (hitE != null) {
                Sched.later(1, () -> createPuffer(hitE.getLocation()));
                U.setInvulnerable(hitE, 2);
            } else createPuffer(Vec.above(pr.getLocation(), 0.3));
        }
    }

    /**
     * Skript's "projectile is alive": not dead. (Not isValid(): the launch event comes before the projectile is added
     * to the world, so isValid() is false on the first round and every concoction stopped before it started.)
     */
    static boolean projAlive(Projectile p) { return !p.isDead(); }

    static void amethystArrow(Projectile p, Player shooter) {
        Map<UUID, Entity> d = new LinkedHashMap<>();
        Color magenta = Fx.color("magenta"), purple = Fx.color("purple");
        Sched.repeat(60, 2, i -> {
            Fx.dust(1, magenta, 1, p.getLocation(), null, 0, false);
            Fx.dust(1, purple, 1, p.getLocation(), null, 0, false);
            for (Entity en : U.near(p.getLocation(), 2)) {
                if (d.containsKey(en.getUniqueId()) || en == shooter || !U.alive(en) || en instanceof Projectile || en instanceof Item) continue;
                d.put(en.getUniqueId(), en);
                Fx.sound("block.amethyst_block.place", 1, 0.7, en);
            }
            for (Entity en : d.values()) {
                Location up = Vec.above(en.getLocation(), 1);
                Fx.dust(5, magenta, 1, up, U.vec(0.3, 0.4, 0.3), 0, false);
                Fx.dust(5, purple, 1, up, U.vec(0.3, 0.4, 0.3), 0, false);
                U.potion(en, PotionEffectType.SLOWNESS, 1, 40);
            }
            if (Wrath.solid(Vec.above(p.getLocation(), -0.1))) return false;
            if (!projAlive(p)) return false;
            return true;
        }, () -> {
            for (Entity en : new ArrayList<>(d.values())) {
                U.damage(en, 1);
                U.absoluteDamage(en, shooter, 0.2);
                for (Entity o : U.near(en.getLocation(), 4)) {
                    if (d.containsKey(o.getUniqueId()) || o == shooter || !U.alive(o) || o instanceof Projectile || o instanceof Item) continue;
                    if (o instanceof Player op && op.getGameMode() == GameMode.SPECTATOR) continue;
                    d.put(o.getUniqueId(), o);
                    Fx.sound("block.amethyst_block.place", 1, 0.7, o);
                }
                Fx.sound("block.amethyst_block.break", 1, 0.8, en);
            }
            Sched.later(10, () -> {
                for (Entity en : d.values()) {
                    U.damage(en, 1);
                    U.absoluteDamage(en, shooter, 0.2);
                    Fx.sound("block.amethyst_block.break", 1, 0.8, en);
                }
            });
        });
    }

    static void prismarineArrow(Projectile p) {
        Color blue = Fx.color("blue");
        Sched.repeat(60, 1, i -> {
            Fx.dust(1, blue, 1, p.getLocation(), null, 0, false);
            Fx.draw(1, Particle.FISHING, p.getLocation(), null, 0.1, false);
            if (Wrath.solid(Vec.above(p.getLocation(), -0.1))) return false;
            return projAlive(p);
        });
    }

    static void echoArrow(Projectile p, Player shooter) {
        Sched.later(1, () -> {
            p.remove();
            Location head = shooter.getEyeLocation();
            Location loc = Vec.infront(shooter.getLocation(), 13);
            Vector v = Vec.between(head, loc);
            Fx.sound("entity.warden.sonic_boom", 2, 1.4, shooter);
            Fx.sound("entity.warden.sonic_boom", 2, 0.7, shooter);
            Fx.sound("entity.illusioner.cast_spell", 1, 0.7, shooter);
            List<Location> ee = new ArrayList<>();
            for (int i = 1; i <= 26; i++) {
                Vec.setLength(v, i / 2.0);
                Location at = Vec.add(shooter.getEyeLocation(), v);
                ee.add(at);
                if (i > 2) Fx.draw(1, Particle.SONIC_BOOM, at);
            }
            Sched.later(5, () -> {
                Set<Entity> used = new HashSet<>();
                for (Location at : ee) {
                    for (Entity en : U.near(at, 2.5)) {
                        // each entity is hit once ({_used.%uuid%} in the script)
                        if (en == shooter || !used.add(en)) continue;
                        U.damage(en, 3.75, shooter);
                        U.absoluteDamage(en, shooter, 1.875);
                        Vector to = Vec.between(shooter.getLocation(), en.getLocation());
                        U.push(en, U.up(), 0.5);
                        U.push(en, to, 1.5);
                    }
                }
            });
        });
    }

    public static void menu(Player p, int page) { CorruptionMenu.menu(p, page); }
}
