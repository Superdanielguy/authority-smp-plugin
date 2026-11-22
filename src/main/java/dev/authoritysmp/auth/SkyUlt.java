package dev.authoritysmp.auth;

import dev.authoritysmp.core.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

/** Port of skyUltimate.sk: Storm Sovereign (Path of Lightning) and Seraphic Descent (Path of Wind). */
public final class SkyUlt implements Listener {

    // ---------------------------------------------------------------- options: Storm Sovereign
    static final int ZEUS_COST = 35, FINALE_COST = 60, COOLDOWN = 180, SKILL_COST = 100;
    static final int ZEUS_DURATION = 1200, ZEUS_SPEED = 3, ZEUS_HASTE = 3, ZEUS_FLASHES = 2, ZEUS_RECHARGE = 40, ZEUS_FLASH_COST = 10;
    static final double ZEUS_FLASH_DIST = 10, ZEUS_WINDOW = 0.35, FINALE_ANGLE = 60;
    static final int DURATION = 400, WINDUP = 10;
    static final double RADIUS = 20, CLOUD_HEIGHT = 22;
    static final int STRIKE_MIN = 28, STRIKE_MAX = 48, STUN_TICKS = 24, FINAL_STUN_TICKS = 50;
    static final double DIRECT_DAMAGE = 1.5, SPLASH_DAMAGE = 0.75, SPLASH_RADIUS = 3.5, FINAL_DAMAGE = 4;
    static final double SOUND_SCALE = 0.35;
    static final int FLASH_CHANCE = 40;
    // ---------------------------------------------------------------- options: Seraphic Descent
    static final int WIND_COST = 35, WIND_COOLDOWN = 150, WIND_SKILL_COST = 100, WIND_DURATION = 1200, JUMPS = 2, JUMP_DELAY = 12;
    static final double JUMP_POWER = 1.8, JUMP_FORWARD = 0.35, GLIDE_SPEED = 0.8, GLIDE_EXIT = 0.85;
    static final double WIND_DRAIN = 1.2, WIND_GLIDE_DRAIN = 1.5, WIND_SMASH_GAIN = 10, WIND_JUMP_COST = 5, WIND_SFX = 1;
    static final double SMASH_MIN = 1.5, SMASH_SCALE = 0.75, SMASH_MAX = 30, SMASH_RADIUS = 3.5, SMASH_SPLASH = 3;
    static final double BOUNCE_POWER = 1.6, BOUNCE_FALL = 0.02, BOUNCE_MAX = 2.2;

    static String u(Entity e) { return D.u(e); }

    static double cos(double deg) { return Math.cos(Math.toRadians(deg)); }

    static double sin(double deg) { return Math.sin(Math.toRadians(deg)); }

    static double r(double a, double b) { return U.rnd(a, b); }

    static Location at(Location c, double x, double y, double z) { return c.clone().add(x, y, z); }

    static void dust(int n, int cr, int cg, int cb, double size, Location l, Vector off) {
        Fx.dust(n, Fx.rgb(cr, cg, cb), size, l, off, 0, true);
    }

    static void p(int n, Particle pt, Location l, Vector off, double extra) { Fx.draw(n, pt, l, off, extra, true); }

    static Vector v(double x, double y, double z) { return new Vector(x, y, z); }

    static void title(Player p, String t, String s, double stay, double in, double out) {
        Txt.title(p, t, s, (int) Math.round(in * 20), (int) Math.round(stay * 20), (int) Math.round(out * 20));
    }

    static void fakeLightning(Location l) {
        if (l != null && l.getWorld() != null) l.getWorld().strikeLightningEffect(l);
    }

    /** true = the Authority mod draws the glow (lighter vanilla particles underneath) */
    static boolean vis() { return ModNet.visuals(); }

    static boolean laderite(ItemStack i) { return Items.model(i) == 11 && Items.is(i, Material.PRISMARINE_SHARD); }

    // ================================================================== skill tree helpers

    static String fmtTime(double s) {
        if (s >= 60) {
            double m = Math.floor(s / 60), rr = s - m * 60;
            if (rr > 0) return Txt.n(m) + "m " + Txt.n(rr) + "s";
            return Txt.n(m) + "m";
        }
        return Txt.n(s) + "s";
    }

    public static double tempestSkillCost() { return SKILL_COST; }

    public static double seraphSkillCost() { return WIND_SKILL_COST; }

    public static List<String> tempestLore(boolean unlocked) {
        List<String> l = new ArrayList<>(List.of("&8&oThis terminal technique makes the user the", "&8&ovessel of the storm itself, lightning",
                "&8&ocoiled around every limb.", "", "&cRequires <##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##C7EFF3>ᴘᴀᴛʜ ᴏғ ʟɪɢʜᴛɴɪɴɢ"));
        if (unlocked) l.addAll(List.of("", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴠɪᴇᴡ"));
        else l.addAll(List.of("", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ " + SKILL_COST, "", "&cWarning: Terminal techniques require Laderite Crystals!"));
        return l;
    }

    public static List<String> seraphLore(boolean unlocked) {
        List<String> l = new ArrayList<>(List.of("&8&oThis terminal technique grants the user a", "&8&oheavenly form, light as a feather and",
                "&8&ostriking like a falling star.", "", "&cRequires <##EDADFF>&l‹&fᴘ<##EDADFF>&l› <##E3E3E3>ᴘᴀᴛʜ ᴏғ ᴡɪɴᴅ"));
        if (unlocked) l.addAll(List.of("", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴠɪᴇᴡ"));
        else l.addAll(List.of("", "&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ", "&8Cost: &e⌀ " + WIND_SKILL_COST, "", "&cWarning: Terminal techniques require Laderite Crystals!"));
        return l;
    }

    static final String TEMPEST_TITLE = "<##FFE02E>Storm Sovereign", SERAPH_TITLE = "<##BFE8FF>Seraphic Descent";

    // ---------------------------------------------------------------- terminal upgrades (bought one after another)
    public static final String STORM_FLASH = "sky.ult.storm.flashstep", STORM_TEMPEST = "sky.ult.storm.tempest", STORM_BARRAGE = "sky.ult.storm.barrage";
    public static final String SERAPH_JUMP = "sky.ult.seraph.superjump", SERAPH_SMASH = "sky.ult.seraph.axesmash", SERAPH_KING = "sky.ult.seraph.kingsrule";
    static final double KING_RADIUS = 7, KING_DAMAGE = 2;
    static final int KING_STUN = 50, KING_COOLDOWN = 400, KING_COST = 25;
    /** each upgrade: skill, cost, the skill it needs first */
    static final String[] STORM_UPS = {STORM_FLASH, STORM_TEMPEST, STORM_BARRAGE};
    static final int[] STORM_COSTS = {40, 50, 60};
    static final String[] SERAPH_UPS = {SERAPH_JUMP, SERAPH_SMASH, SERAPH_KING};
    static final int[] SERAPH_COSTS = {40, 50, 60};

    /** an orb on a terminal page: owned (enchanted book), can buy (book), or needs the one before (barrier) */
    static ItemStack upgrade(Player p, String base, String[] ups, int[] costs, int k, String name, List<String> lore) {
        String sk = ups[k];
        String need = k == 0 ? base : ups[k - 1];
        List<String> l = new ArrayList<>(lore);
        l.add("&e&l‹&f↑&e&l› &7Terminal upgrade " + (k + 1) + "/" + ups.length);
        l.add("");
        if (D.skill(p, sk)) {
            l.add("&a✔ Unlocked");
            l.add("");
            return Items.named(Material.ENCHANTED_BOOK, name, l.toArray(new String[0]));
        }
        if (!D.skill(p, need)) return Items.named(Material.BARRIER, "<##FF0000>❌ ᴘʀᴇᴠɪᴏᴜs ᴍᴜsᴛ ʙᴇ ᴜɴʟᴏᴄᴋᴇᴅ ғɪʀsᴛ!");
        l.add("&f&lᴄʟɪᴄᴋ ᴛᴏ ᴜɴʟᴏᴄᴋ");
        l.add("&8Cost: &e⌀ " + costs[k]);
        l.add("");
        return Items.named(Material.BOOK, name, l.toArray(new String[0]));
    }

    static ItemStack baseOrb(String name, List<String> lore) {
        List<String> l = new ArrayList<>(lore);
        l.add("&e&l‹&f※&e&l› &7Base form (comes with the terminal)");
        l.add("");
        return Items.named(Material.ENCHANTED_BOOK, name, l.toArray(new String[0]));
    }

    public static void menuTempest(Player p) {
        Inventory gui = Wm.hopper(TEMPEST_TITLE);
        String dur = Txt.n(ZEUS_DURATION / 20.0), sd = Txt.n(DURATION / 20.0);
        String base = "sky.skill.judgmenttempest";
        Gui.set(gui, 3, baseOrb("<##FFE02E>&lᴢᴇᴜs ғᴏʀᴍ", List.of("&7&oLightning coils around every limb of the user.", "&7&oYou move at the speed of the storm and", "&7&oyour critical hits shock your enemies.", "", "&7- &fSpeed III &7and &fHaste III", "&7- &fCritical hits stun", "", "&6&lRMB", "&7Tool: &bLaderite Crystal", "&8Duration: &a⌛ " + dur + "s", "&8Needs: &6a full terminal charge", "&8Cost: <##2BBBE0>🧪 " + ZEUS_COST, "")));
        Gui.set(gui, 2, upgrade(p, base, STORM_UPS, STORM_COSTS, 0, "<##62D2FF>&lғʟᴀsʜ sᴛᴇᴘ", List.of("&7&oThe user moves faster than thunder can follow.", "&7&oDash forward in a flash of lightning.", "&7&oYou hold &f" + ZEUS_FLASHES + "&7&o steps that slowly come back.", "", "&6&lDOUBLE RMB &7in the Zeus Form", "&8Cost: <##2BBBE0>🧪 " + ZEUS_FLASH_COST + " &7(per step)", "")));
        Gui.set(gui, 1, upgrade(p, base, STORM_UPS, STORM_COSTS, 1, "<##8FDFFF>&lᴊᴜᴅɢᴍᴇɴᴛ ᴛᴇᴍᴘᴇsᴛ", List.of("&7&oThe sky answers, and nothing beneath it is spared.", "&7&oEnds the Zeus Form and calls down a storm that", "&7&ofollows you, striking and stunning every", "&7&oenemy around you.", "", "&6&lTHROW TRIDENT &7while looking up", "&8Duration: &a⌛ " + sd + "s", "&8Cost: <##2BBBE0>🧪 " + FINALE_COST, "")));
        Gui.set(gui, 0, upgrade(p, base, STORM_UPS, STORM_COSTS, 2, "<##FFFAE3>&lғɪɴᴀʟ ʙᴀʀʀᴀɢᴇ", List.of("&7&oWhen the storm breaks, the heavens fall.", "&7&oA final, devastating barrage strikes everything", "&7&ostill standing in the storm.", "", "&6&lAUTOMATIC &7when the storm ends", "&8Cost: <##2BBBE0>🧪 Included", "")));
        Gui.set(gui, 4, Items.named(Material.ARROW, "&fLast Page"));
        Gui.open(p, gui);
    }

    public static void menuSeraph(Player p) {
        Inventory gui = Wm.hopper(SERAPH_TITLE);
        String dur = Txt.n(WIND_DURATION / 20.0), gd = Txt.n(Math.round(WIND_DRAIN * WIND_GLIDE_DRAIN * 100) / 100.0);
        String base = "sky.skill.seraphicdescent";
        Gui.set(gui, 3, baseOrb("<##FFE9A8>&lᴀɴɢᴇʟ ᴡɪɴɢs", List.of("&7&oThe wind lifts the user on wings of light,", "&7&oa halo burning above their head.", "&7&oSpread them to ride the sky.", "", "&7- &fHeavenly Glide &6&lHOLD SNEAK &7in mid-air", "&7 Glide wherever you look (drains <##2BBBE0>🧪 " + gd + "/s&7)", "", "&6&lRMB", "&7Tool: &bLaderite Crystal", "&8Duration: &a⌛ " + dur + "s", "&8Needs: &6a full terminal charge", "&8Cost: <##2BBBE0>🧪 " + WIND_COST + " &f+ <##2BBBE0>🧪 " + Txt.n(WIND_DRAIN) + "/s", "")));
        Gui.set(gui, 2, upgrade(p, base, SERAPH_UPS, SERAPH_COSTS, 0, "<##B8FFC8>&lsᴜᴘᴇʀ ᴊᴜᴍᴘ", List.of("&7&oA single beat of the wings throws the user", "&7&ohigh into the sky. You get &f" + JUMPS + "&7&o jumps", "&7&obefore you have to land.", "", "&6&lDOUBLE TAP JUMP", "&8Cost: <##2BBBE0>🧪 " + Txt.n(WIND_JUMP_COST) + " &7(per jump)", "")));
        Gui.set(gui, 0, upgrade(p, base, SERAPH_UPS, SERAPH_COSTS, 2, "<##FFF6C8>&lᴋɪɴɢ's ʀᴜʟᴇ", List.of("&7&oAll who stand before the seraph must kneel.", "&7&oA wave of holy light forces every enemy close", "&7&oto you down to their knees, stunned and", "&7&opinned to the ground.", "", "&7- Radius &f" + Txt.n(KING_RADIUS) + " blocks&7, stun &f" + Txt.n(KING_STUN / 20.0) + "s", "", "&6&lRMB &7in the Angel Form", "&7Tool: &bLaderite Crystal", "&8Cooldown: &a⌛ " + Txt.n(KING_COOLDOWN / 20.0) + "s", "&8Cost: <##2BBBE0>🧪 " + KING_COST, "")));
        Gui.set(gui, 1, upgrade(p, base, SERAPH_UPS, SERAPH_COSTS, 1, "<##FFB58A>&lᴀxᴇ sᴍᴀsʜ", List.of("&7&oAn axe that falls like a star hits like a mace.", "&7&oThe farther you fall, the harder it hits.", "&7&oEnemies are blasted away, you launch back", "&7&oup and some of your elixir returns.", "", "&6&lATK &7while falling with an axe", "&8Restores: <##2BBBE0>🧪 " + Txt.n(WIND_SMASH_GAIN), "")));
        Gui.set(gui, 4, Items.named(Material.ARROW, "&fLast Page"));
        Gui.open(p, gui);
    }

    /** buying the next terminal upgrade */
    static void buy(Player p, String base, String[] ups, int[] costs, int k, Runnable reopen) {
        if (k < 0 || k >= ups.length || !D.skill(p, base) || D.skill(p, ups[k])) return;
        if (!D.skill(p, k == 0 ? base : ups[k - 1])) {
            Txt.send(p, "<##FF0000>Unlock the upgrade before this one first!");
            Fx.soundTo("block.anvil.land", 0.3, 1, p);
            return;
        }
        if (!Vars.gt("points::" + D.u(p), costs[k] - 1)) {
            Fx.soundTo("block.anvil.land", 0.3, 1, p);
            Txt.send(p, "<##FF0000>You do not have the required &e⌀ Skill Points");
            return;
        }
        Vars.sub("points::" + D.u(p), costs[k]);
        Vars.listAdd("skills::" + D.u(p), ups[k]);
        Txt.send(p, "<##A1FFFF>You have unlocked a &eTerminal Upgrade <##A1FFFF>for &e" + costs[k] + "⌀, <##A1FFFF>you now have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀");
        p.closeInventory();
        Sched.later(1, () -> {
            Fx.sound("entity.player.levelup", 1, 1, p);
            Fx.sound("block.beacon.power_select", 1, 1.4, p);
            reopen.run();
        });
    }

    @EventHandler
    public void menuClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        boolean storm = Gui.is(top, TEMPEST_TITLE);
        if (!storm && !Gui.is(top, SERAPH_TITLE)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != top) return;
        int slot = e.getSlot();
        if (slot == 4) {
            p.closeInventory();
            Sched.later(1, () -> {
                SkyMenu.menu(p, 2);
                Fx.soundTo("entity.experience_orb.pickup", 1, 1.1, p);
            });
            return;
        }
        if (slot >= 0 && slot <= 2) {
            // the base sits innermost (slot 3), the last upgrade outermost (slot 0)
            if (storm) buy(p, "sky.skill.judgmenttempest", STORM_UPS, STORM_COSTS, 2 - slot, () -> menuTempest(p));
            else buy(p, "sky.skill.seraphicdescent", SERAPH_UPS, SERAPH_COSTS, 2 - slot, () -> menuSeraph(p));
        }
    }

    // ================================================================== using them

    @EventHandler
    public void cast(PlayerInteractEvent e) {
        if (!Wrath.rightClick(e)) return;
        Player p = e.getPlayer();
        if (!laderite(U.tool(p)) || !Sky.isAuth(p)) return;
        if (Vars.has("-sky..seraph::" + u(p))) {
            if (D.skill(p, SERAPH_KING)) kingsRule(p);
            return;
        }
        String cd = D.ultCdKey(p);
        if (D.skill(p, "sky.path.lightning") && D.skill(p, "sky.skill.judgmenttempest")
                && D.elixirGe(p, ZEUS_COST) && UltCharge.ready(p)) {
            D.takeElixir(p, ZEUS_COST);
            UltCharge.pop(p);
            zeusCast(p);
        }
        if (D.skill(p, "sky.path.wind") && D.skill(p, "sky.skill.seraphicdescent")
                && D.elixirGe(p, WIND_COST) && UltCharge.ready(p)) {
            D.takeElixir(p, WIND_COST);
            UltCharge.pop(p);
            seraphCast(p);
        }
    }

    /** inside the Zeus form: every quick pair of right clicks is one flash step */
    @EventHandler
    public void flashClick(PlayerInteractEvent e) {
        if (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR && e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        String uid = u(p);
        if (!Vars.has("-sky..zeus::" + uid)) return;
        boolean dup = false, recent = false;
        Object last = Vars.get("-sky..zlast::" + uid);
        long now = System.currentTimeMillis();
        if (last instanceof Long t0) {
            long gap = now - t0;
            if (gap < 60) dup = true;
            else if (gap <= ZEUS_WINDOW * 1000) recent = true;
        }
        if (dup) return;
        boolean pair = recent && Vars.isTrue("-sky..zarm::" + uid);
        Vars.set("-sky..zlast::" + uid, now);
        if (pair) {
            Vars.delete("-sky..zarm::" + uid);
            if (!D.skill(p, STORM_FLASH)) return;
            if (Vars.gt("-sky..zflash::" + uid, 0)) {
                if (D.elixirGe(p, ZEUS_FLASH_COST)) zeusDash(p);
                else {
                    Fx.soundTo("block.note_block.bass", 0.6, 0.6, p);
                    Txt.send(p, "&cYou need &f" + ZEUS_FLASH_COST + " elixir &cto flash step.");
                }
            } else Fx.soundTo("block.note_block.bass", 0.6, 0.6, p);
        } else Vars.set("-sky..zarm::" + uid, true);
    }

    /** the finale: throwing a trident at the sky inside the form */
    @EventHandler
    public void finale(ProjectileLaunchEvent e) {
        if (!(e.getEntity().getShooter() instanceof Player p)) return;
        String uid = u(p);
        if (!Vars.has("-sky..zeus::" + uid)) return;
        boolean hold = Items.is(U.tool(p), Material.TRIDENT) || Items.is(U.offhand(p), Material.TRIDENT);
        if (!hold) return;
        if (!(p.getLocation().getPitch() < -FINALE_ANGLE)) return;
        if (!D.skill(p, STORM_TEMPEST)) return;
        e.setCancelled(true);
        if (!Vars.has("-sky..zfinale::" + uid)) {
            if (D.elixirGe(p, FINALE_COST)) {
                D.takeElixir(p, FINALE_COST);
                Vars.set("-sky..zfinale::" + uid, true);
            } else {
                Fx.soundTo("block.note_block.bass", 0.6, 0.6, p);
                Txt.send(p, "&cYou need &f" + FINALE_COST + " elixir &cto call the storm. &7Throw the trident again when you have enough.");
            }
        }
    }

    // ================================================================== the Zeus form

    static void zeusCast(Player p) {
        String uid = u(p);
        int total = ZEUS_DURATION, rc = ZEUS_RECHARGE;
        boolean[] ok = {true};
        String[] why = {""};
        Location c0 = p.getLocation();
        Location[] last = {c0};
        int[] nb = {50};
        Vars.set("-sky..zeus::" + uid, total);
        Vars.set("-sky..zflash::" + uid, ZEUS_FLASHES);
        Vars.set("-sky..zrech::" + uid, 0);
        Vars.delete("-sky..zlast::" + uid);
        Vars.delete("-sky..zarm::" + uid);
        Vars.delete("-sky..zfinale::" + uid);
        U.potion(p, PotionEffectType.SPEED, ZEUS_SPEED, 60);
        U.potion(p, PotionEffectType.HASTE, ZEUS_HASTE, 60);

        title(p, "&e&l⚡ &f&lsᴛᴏʀᴍ sᴏᴠᴇʀᴇɪɢɴ &e&l⚡", "&bYou are the storm", 2, 0.3, 0.6);
        if (vis()) ModNet.zeus(p, total);
        fakeLightning(c0);
        stormBolt(at(c0, 0, 28, 0), c0, 3);
        zeusBurst(c0, true);
        zeusShockwave(c0);
        Fx.sound("entity.lightning_bolt.thunder", 2, 1, c0);
        Fx.sound("entity.lightning_bolt.impact", 2, 1.2, c0);
        Fx.sound("item.trident.thunder", 2, 1, c0);
        Fx.sound("block.beacon.activate", 2, 1.7, c0);
        Fx.sound("entity.warden.sonic_boom", 1.5, 1.4, c0);
        Fx.sound("entity.generic.explode", 1, 1.3, c0);
        Fx.sound("entity.firework_rocket.twinkle", 1.5, 1.2, c0);

        Sched.repeat(total, 1, idx -> {
            int i = idx;
            if (!p.isOnline() || !U.alive(p)) { ok[0] = false; return false; }
            if (Vars.has("-sky..zfinale::" + uid)) { why[0] = "finale"; return false; }
            Location c = p.getLocation(), cu = at(c, 0, 1, 0);
            Vars.set("-sky..zeus::" + uid, total - i);
            if (i % 20 == 1) {
                U.potion(p, PotionEffectType.SPEED, ZEUS_SPEED, 60);
                U.potion(p, PotionEffectType.HASTE, ZEUS_HASTE, 60);
            }
            if (Vars.lt("-sky..zflash::" + uid, ZEUS_FLASHES) && rc > 0) {
                Vars.add("-sky..zrech::" + uid, 1);
                if (Vars.ge("-sky..zrech::" + uid, rc)) {
                    Vars.set("-sky..zrech::" + uid, 0);
                    Vars.add("-sky..zflash::" + uid, 1);
                    Fx.sound("entity.experience_orb.pickup", 0.8, 1.9, c);
                    Fx.sound("block.amethyst_block.chime", 0.8, 1.7, c);
                    p(14, Particle.ELECTRIC_SPARK, cu, v(0.4, 0.6, 0.4), 0.25);
                    p(6, Particle.END_ROD, cu, v(0.3, 0.5, 0.3), 0.1);
                }
            }
            double sc = i < 20 ? i / 20.0 : 1;
            if (i % 2 == 0) {
                Vector mv = c.getWorld() == last[0].getWorld() ? c.toVector().subtract(last[0].toVector()) : new Vector();
                zeusAura(p, i, sc, mv);
                last[0] = c;
            }
            if (i <= 20) {
                stormRing(c, 1.5, 14, i * 24, i * 0.11, 255, 240, 130, 1.5, true);
                stormRing(c, 1.5, 14, 180 + i * 24, i * 0.11, 120, 210, 255, 1.5, true);
                p(vis() ? 2 : 6, Particle.END_ROD, c, v(0.8, 0.2, 0.8), 0.25);
                if (i <= 10 && !vis()) {
                    for (int h = 0; h < 8; h++) {
                        Location bp = at(c, 0, h * 1.5, 0);
                        p(1, Particle.END_ROD, bp, v(0.12, 0.2, 0.12), 0.02);
                        dust(1, 255, 245, 170, 2, bp, v(0.15, 0.2, 0.15));
                    }
                }
                if (i % 4 == 0) Fx.sound("block.beacon.power_select", 1.5, 0.6 + i * 0.05, c);
                if (i == 20) {
                    zeusBurst(c, false);
                    Fx.sound("entity.lightning_bolt.impact", 1.5, 1.6, c);
                    Fx.sound("entity.firework_rocket.blast", 1.5, 1.4, c);
                    Fx.sound("item.trident.thunder", 1.5, 1.4, c);
                }
            }
            if (i % 8 == 0) {
                Fx.sound("block.sculk_sensor.clicking", 0.5, 1.8, c);
                if (U.chance(60)) Fx.sound("entity.lightning_bolt.impact", 0.25, 2, c);
            }
            if (i >= nb[0]) {
                nb[0] = i + U.rndInt(45, 90);
                double ra = r(0, 360), rd = r(3, 6.5);
                Location gl = at(c, rd * cos(ra), 0.1, rd * sin(ra));
                Location bt = at(gl, r(-3, 3), 18, r(-3, 3));
                stormBolt(bt, gl, 2);
                zeusBurst(gl, false);
                Fx.sound("entity.lightning_bolt.thunder", 0.8, 1.2, gl);
                Fx.sound("entity.lightning_bolt.impact", 0.8, 1.3, gl);
            }
            return true;
        }, () -> {
            for (String k : new String[]{"zeus", "zflash", "zrech", "zlast", "zarm", "zfinale"}) Vars.delete("-sky.." + k + "::" + uid);
            if (vis() && p.isOnline()) ModNet.zeus(p, 0);
            if (p.isOnline()) {
                U.removePotion(p, PotionEffectType.SPEED);
                U.removePotion(p, PotionEffectType.HASTE);
                if (ok[0]) {
                    if (why[0].equals("finale")) zeusFinale(p);
                    else zeusFade(p);
                }
            }
        });
    }

    static void zeusFade(Player p) {
        Location c = p.getLocation(), cu = at(c, 0, 1, 0);
        title(p, "", "&7The storm leaves you...", 1.5, 0, 0.5);
        p(vis() ? 14 : 40, Particle.ELECTRIC_SPARK, cu, v(1, 1, 1), 0.3);
        p(vis() ? 6 : 20, Particle.END_ROD, cu, v(1, 1, 1), 0.15);
        p(vis() ? 4 : 12, Particle.CLOUD, cu, v(0.8, 0.8, 0.8), 0.05);
        zeusBurst(c, false);
        stormRing(c, 2.5, 22, 0, 0.2, 150, 215, 255, 1.8, true);
        for (int k = 0; k < 4; k++) {
            Location g1 = at(c, r(-2, 2), 0.1, r(-2, 2));
            Location g2 = at(g1, r(-2, 2), 0.1, r(-2, 2));
            stormArc(g1, g2);
        }
        Fx.sound("block.beacon.deactivate", 1.5, 1.5, c);
        Fx.sound("entity.lightning_bolt.impact", 1, 1.5, c);
        Fx.sound("entity.firework_rocket.twinkle", 1, 0.8, c);
    }

    static void zeusAura(Player p, int t, double sc, Vector mv) {
        if (vis()) return;
        Location c = p.getLocation();
        for (int k = 0; k < 2; k++) {
            Location a1 = at(c, r(-0.55, 0.55), r(0.1, 1.8), r(-0.55, 0.55));
            Location a2 = at(a1, r(-0.7, 0.7), r(-0.5, 0.5), r(-0.7, 0.7));
            stormArc(a1, a2);
        }
        var tr = Fx.dustT(Fx.rgb(255, 245, 150), Fx.rgb(90, 190, 255), 1.3);
        for (int s = 0; s < 6; s++) {
            double a = t * 26 + s * 60;
            double hh = 0.15 + (U.mod(t * 3 + s * 11, 18) / 10);
            Location pt = at(c, 0.8 * cos(a) * sc, hh, 0.8 * sin(a) * sc);
            p(1, Particle.ELECTRIC_SPARK, pt, null, 0);
            Fx.draw(1, Particle.DUST_COLOR_TRANSITION, pt, null, 0, tr, true);
        }
        zeusCrown(p, t, sc);
        zeusMantle(p, sc);
        if (t % 4 == 0) {
            Location g1 = at(c, r(-1.3, 1.3), 0.1, r(-1.3, 1.3));
            Location g2 = at(g1, r(-1.2, 1.2), 0.05, r(-1.2, 1.2));
            stormArc(g1, g2);
            stormRing(c, 1.1, 10, t * 15, 0.1, 150, 215, 255, 1.2, true);
        }
        zeusWake(p, mv);
    }

    static void zeusCrown(Player p, int t, double sc) {
        Location c = p.getLocation();
        for (int k = 0; k < 5; k++) {
            double a = t * 9 + k * 72;
            Location b = at(c, 0.42 * cos(a) * sc, 2.05, 0.42 * sin(a) * sc);
            dust(1, 255, 238, 120, 1.4, b, null);
            p(1, Particle.ELECTRIC_SPARK, b, null, 0);
            Location tip = at(b, r(-0.08, 0.08), 0.35 + r(0, 0.2), r(-0.08, 0.08));
            p(1, Particle.END_ROD, tip, null, 0);
            p(1, Particle.ELECTRIC_SPARK, tip, null, 0);
        }
    }

    static void zeusMantle(Player p, double sc) {
        Location c = p.getLocation();
        double yaw = c.getYaw();
        double rx = -cos(yaw), rz = -sin(yaw), bx = sin(yaw), bz = -cos(yaw);
        for (int side = -1; side <= 1; side += 2) {
            for (int j = 0; j < 3; j++) {
                double ang = 20 + j * 28, up = 0.55 - j * 0.4;
                double dx = bx * cos(ang) + rx * side * sin(ang);
                double dz = bz * cos(ang) + rz * side * sin(ang);
                Location cur = at(c, rx * side * 0.25, 1.45, rz * side * 0.25);
                for (int k = 1; k <= 3; k++) {
                    cur = at(cur, dx * 0.5 * sc + r(-0.12, 0.12), up * 0.5 * sc + r(-0.1, 0.1), dz * 0.5 * sc + r(-0.12, 0.12));
                    p(1, Particle.ELECTRIC_SPARK, cur, null, 0);
                    dust(1, 150, 215, 255, 1.2, cur, null);
                }
                p(1, Particle.END_ROD, cur, null, 0);
            }
        }
    }

    static void zeusWake(Player p, Vector mv) {
        Vector vv = mv.clone().setY(0);
        if (!(vv.length() > 0.25)) return;
        vv.normalize();
        Location c = p.getLocation();
        for (int n = 1; n <= 4; n++) {
            Location pt = c.clone().add(vv.clone().multiply(-(n * 0.7)));
            pt = at(pt, r(-0.25, 0.25), 0.2 + r(0, 1.2), r(-0.25, 0.25));
            p(2, Particle.ELECTRIC_SPARK, pt, v(0.1, 0.1, 0.1), 0.05);
            p(1, Particle.END_ROD, pt, null, 0);
            dust(1, 120, 205, 255, 1.4, pt, v(0.1, 0.1, 0.1));
        }
        if (U.chance(60)) {
            Location s1 = c.clone().add(vv.clone().multiply(-1.2)).add(0, 0.8, 0);
            Location s2 = at(s1, r(-0.6, 0.6), r(-0.6, 0.6), r(-0.6, 0.6));
            stormArc(s1, s2);
        }
    }

    static void zeusShockwave(Location c) {
        Sched.repeat(6, 1, idx -> {
            int k = idx;
            double rr = k * 1.1;
            stormRing(c, rr, (int) Math.floor(rr * 5) + 10, 0, 0.2, 255, 245, 160, 1.8, true);
            Location g1 = at(c, rr * cos(k * 60), 0.1, rr * sin(k * 60));
            Location g2 = at(g1, r(-1.5, 1.5), 0.05, r(-1.5, 1.5));
            stormArc(g1, g2);
            return true;
        });
    }

    static void zeusBurst(Location g, boolean big) {
        Location gu = at(g, 0, 0.3, 0);
        if (vis()) {
            ModNet.shock(g, big);
            p(8, Particle.ELECTRIC_SPARK, gu, v(0.6, 0.3, 0.6), 0.35);
            p(1, big ? Particle.EXPLOSION_EMITTER : Particle.EXPLOSION, g, null, 0);
            return;
        }
        p(20, Particle.ELECTRIC_SPARK, gu, v(0.6, 0.3, 0.6), 0.35);
        p(10, Particle.END_ROD, gu, v(0.3, 0.2, 0.3), 0.3);
        dust(8, 255, 250, 190, 3, gu, v(0.4, 0.3, 0.4));
        dust(10, 110, 200, 255, 2.2, gu, v(0.9, 0.3, 0.9));
        int ns = 20;
        double sp = 0.35;
        if (big) {
            ns = 36;
            sp = 0.7;
            p(1, Particle.EXPLOSION_EMITTER, g, null, 0);
        } else p(1, Particle.EXPLOSION, g, null, 0);
        for (int k = 0; k < ns; k++) {
            double a = k * (360.0 / ns);
            p(0, Particle.ELECTRIC_SPARK, gu, v(cos(a), 0.04, sin(a)), sp);
            p(0, Particle.END_ROD, gu, v(cos(a), 0.02, sin(a)), sp);
        }
    }

    static boolean solid(Location l) { return l.getBlock().getType().isSolid(); }

    static void zeusDash(Player p) {
        Location o = p.getLocation();
        double yaw = o.getYaw(), pit = o.getPitch();
        if (pit > 0) pit = 0;
        double dx = -(sin(yaw) * cos(pit)), dy = -sin(pit), dz = cos(yaw) * cos(pit);
        Location cur = o.clone();
        int n = 0, max = (int) Math.ceil(ZEUS_FLASH_DIST * 2);
        while (n < max) {
            Location tryL = at(cur, dx * 0.5, dy * 0.5, dz * 0.5);
            boolean free = !solid(tryL) && !solid(at(tryL, 0, 1, 0));
            if (!free) {
                tryL = at(tryL, 0, 1, 0);
                free = !solid(tryL) && !solid(at(tryL, 0, 1, 0));
            }
            if (!free) break;
            cur = tryL;
            n++;
        }
        if (n < 2) {
            Fx.soundTo("block.note_block.bass", 0.7, 1.4, p);
            p(8, Particle.ELECTRIC_SPARK, at(o, 0, 1, 0), v(0.3, 0.4, 0.3), 0.1);
        } else {
            double fx = Math.floor(cur.getX()) + 0.5, fz = Math.floor(cur.getZ()) + 0.5;
            Location to = at(cur, fx - cur.getX(), 0, fz - cur.getZ());
            to.setYaw(p.getLocation().getYaw());
            to.setPitch(p.getLocation().getPitch());
            p.teleport(to);
            Vars.sub("-sky..zflash::" + u(p), 1);
            D.takeElixir(p, ZEUS_FLASH_COST);
            zeusTrail(o, to);
        }
    }

    static void zeusTrail(Location a, Location b) {
        Location a1 = at(a, 0, 1, 0), b1 = at(b, 0, 1, 0);
        Vector vv = b1.toVector().subtract(a1.toVector());
        double len = vv.length();
        int n = (int) Math.ceil(len * 4);
        Fx.sound("item.trident.riptide_3", 1.2, 1.5, a);
        Fx.sound("entity.lightning_bolt.impact", 1, 1.8, a);
        Fx.sound("entity.firework_rocket.blast", 1, 1.7, b);
        Fx.sound("item.trident.thunder", 1, 1.5, b);
        Fx.sound("entity.warden.sonic_boom", 0.4, 2, b);
        Fx.sound("entity.lightning_bolt.thunder", 0.5, 1.8, b);
        stormBolt(a1, b1, 2);
        stormBolt(at(a1, 0, -0.5, 0), at(b1, 0, 0.3, 0), 1);
        if (vis()) ModNet.dash(a1, b1);
        var tr = Fx.dustT(Fx.rgb(255, 255, 255), Fx.rgb(70, 170, 255), 1.6);
        for (int k = 0; k <= n; k++) {
            double f = n == 0 ? 0 : (double) k / n;
            Location pt = a1.clone().add(vv.clone().multiply(f));
            if (vis()) {
                if (k % 2 == 0) p(1, Particle.END_ROD, pt, null, 0);
                continue;
            }
            p(1, Particle.END_ROD, pt, null, 0);
            p(1, Particle.ELECTRIC_SPARK, pt, v(0.2, 0.3, 0.2), 0.05);
            Fx.draw(1, Particle.DUST_COLOR_TRANSITION, pt, v(0.15, 0.25, 0.15), 0, tr, true);
            if (k % 3 == 0) p(1, Particle.SOUL_FIRE_FLAME, pt, null, 0.01);
        }
        zeusBurst(a, false);
        zeusBurst(b, false);
        stormRing(b, 1.5, 18, 0, 0.2, 255, 245, 160, 1.6, true);
        Sched.later(2, () -> Sched.repeat(5, 2, w -> {
            int cnt = 5 - w;
            for (int m = 0; m < cnt; m++) {
                double f1 = r(0, 1), f2 = f1 + r(-0.2, 0.2);
                Location p1 = a1.clone().add(vv.clone().multiply(f1));
                Location p2 = at(a1.clone().add(vv.clone().multiply(f2)), r(-0.7, 0.7), r(-0.7, 0.7), r(-0.7, 0.7));
                stormArc(p1, p2);
            }
            return true;
        }));
    }

    static void zeusFinale(Player p) {
        zeusSpear(p);
        tempestCast(p);
    }

    static void zeusSpear(Player p) {
        Location c = p.getLocation(), hand = at(c, 0, 1.6, 0);
        double yaw = c.getYaw(), rx = -cos(yaw), rz = -sin(yaw);
        Fx.sound("item.trident.throw", 2, 0.7, c);
        Fx.sound("item.trident.riptide_3", 2, 0.7, c);
        Fx.sound("entity.lightning_bolt.impact", 1.5, 0.8, c);
        p(30, Particle.ELECTRIC_SPARK, hand, v(0.5, 0.3, 0.5), 0.3);
        zeusBurst(c, false);
        var tr = Fx.dustT(Fx.rgb(255, 255, 255), Fx.rgb(90, 190, 255), 1.8);
        if (vis()) ModNet.dash(hand, at(hand, 0, 24, 0));
        Sched.repeat(6, 1, idx -> {
            int k = idx;
            if (!vis()) for (int s = 1; s <= 8; s++) {
                Location pt = at(hand, 0, (k - 1) * 4 + s * 0.5, 0);
                p(2, Particle.END_ROD, pt, v(0.1, 0.05, 0.1), 0.01);
                dust(2, 255, 245, 160, 2, pt, v(0.15, 0.1, 0.15));
                p(2, Particle.ELECTRIC_SPARK, pt, v(0.3, 0.2, 0.3), 0.05);
                Fx.draw(1, Particle.DUST_COLOR_TRANSITION, pt, v(0.1, 0.1, 0.1), 0, tr, true);
                double a = k * 70 + s * 45;
                p(1, Particle.ELECTRIC_SPARK, at(pt, 0.6 * cos(a), 0, 0.6 * sin(a)), null, 0);
            }
            Location gh = at(hand, 0, k * 4, 0);
            for (double px = -0.4; px <= 0.41; px += 0.2) {
                dust(1, 255, 235, 110, 1.6, at(gh, rx * px, 0.1, rz * px), null);
                p(1, Particle.END_ROD, at(gh, rx * px, 0.3, rz * px), null, 0);
                p(2, Particle.END_ROD, at(gh, rx * px, 0.55, rz * px), null, 0);
            }
            double pi = 0.5 + k * 0.15;
            Fx.sound("entity.firework_rocket.launch", 1, pi, c);
            Fx.sound("block.beacon.power_select", 1.5, pi, c);
            return true;
        }, () -> {
            Location top = at(hand, 0, 24, 0);
            zeusBurst(top, true);
            stormRing(top, 3, 24, 0, 0, 255, 245, 160, 2, true);
            stormRing(top, 6, 40, 0, 0, 150, 215, 255, 2, true);
            fakeLightning(top);
            Fx.sound("entity.lightning_bolt.thunder", 3, 0.6, c);
            Fx.sound("entity.generic.explode", 1.5, 0.6, top);
            Fx.sound("item.trident.thunder", 2, 0.8, c);
            Fx.sound("entity.warden.sonic_boom", 1.5, 0.9, c);
        });
    }

    // ================================================================== storm helpers

    static Location stormDisc(Location c, double rad, double y) {
        double a = r(0, 360), d = rad * Math.sqrt(r(0, 1));
        return at(c, d * cos(a), y, d * sin(a));
    }

    static boolean stormTarget(Entity e, Player p) {
        if (e == p) return false;
        if (!U.alive(e)) return false;
        if (e instanceof ArmorStand) return false;
        if (D.trusted(p, e)) return false;
        if (e instanceof Player pl && (pl.getGameMode() == GameMode.SPECTATOR || pl.getGameMode() == GameMode.CREATIVE)) return false;
        return true;
    }

    static void stormFlash(Location g) {
        if (U.chance(FLASH_CHANCE)) fakeLightning(g);
    }

    static void stormRing(Location c, double rad, int n, double rot, double y, int cr, int cg, int cb, double size, boolean sparks) {
        for (int i = 1; i <= n; i++) {
            double a = rot + i * (360.0 / n);
            Location pt = at(c, rad * cos(a), y, rad * sin(a));
            dust(1, cr, cg, cb, size, pt, null);
            if (sparks) p(1, Particle.ELECTRIC_SPARK, pt, v(0.1, 0.2, 0.1), 0.04);
        }
    }

    static void stormHelix(Location c, int i) {
        for (int k = 1; k <= 3; k++) {
            double a = i * 25 + k * 120;
            double hh = 0.1 + (U.mod(i * 4 + k * 7, 20) / 10);
            Location pt = at(c, 1.3 * cos(a), hh, 1.3 * sin(a));
            p(1, Particle.ELECTRIC_SPARK, pt, null, 0);
            dust(1, 120, 210, 255, 1.3, pt, null);
        }
    }

    static void stormFork(Location a) {
        double x = 0, y = 0, z = 0, sx = r(-0.7, 0.7), sz = r(-0.7, 0.7);
        for (int i = 0; i < 5; i++) {
            x = x + sx + r(-0.3, 0.3);
            y = y - 0.7;
            z = z + sz + r(-0.3, 0.3);
            Location pt = at(a, x, y, z);
            p(1, Particle.ELECTRIC_SPARK, pt, null, 0);
            dust(1, 150, 210, 255, 1.2, pt, v(0.05, 0.05, 0.05));
        }
    }

    static void stormArc(Location a, Location b) {
        if (a.getWorld() != b.getWorld()) return;
        if (vis()) { ModNet.arc(a, b); return; }
        long n = Math.round(a.distance(b) / 0.45);
        if (!(n > 1)) return;
        double dx = b.getX() - a.getX(), dy = b.getY() - a.getY(), dz = b.getZ() - a.getZ();
        double jx = 0, jy = 0, jz = 0;
        for (int i = 1; i <= n; i++) {
            double t = (double) i / n, f = 1 - t;
            jx += r(-0.3, 0.3);
            jy += r(-0.2, 0.2);
            jz += r(-0.3, 0.3);
            Location pt = at(a, dx * t + jx * f, dy * t + jy * f, dz * t + jz * f);
            p(1, Particle.ELECTRIC_SPARK, pt, null, 0);
            dust(1, 190, 235, 255, 1.1, pt, null);
        }
    }

    static void stormBolt(Location top, Location bottom, int width) {
        if (top.getWorld() != bottom.getWorld()) return;
        double len = top.distance(bottom);
        long n = Math.round(len / 0.9);
        if (!(n > 2)) return;
        double dx = bottom.getX() - top.getX(), dy = bottom.getY() - top.getY(), dz = bottom.getZ() - top.getZ();
        double jx = 0, jz = 0, px = 0, py = 0, pz = 0;
        double gs = 1.8 + 0.5 * width, go = 0.12 + 0.06 * width;
        if (vis()) {
            // the mod draws the bolt; a few vanilla sparks along it
            ModNet.bolt(top, bottom, width);
            for (int i = 1; i <= n; i += 3) p(1, Particle.ELECTRIC_SPARK, at(top, dx * i / n, dy * i / n, dz * i / n), v(0.3, 0.3, 0.3), 0.05);
            return;
        }
        for (int i = 1; i <= n; i++) {
            double t = (double) i / n, f = 1 - t;
            jx += r(-0.9, 0.9);
            jz += r(-0.9, 0.9);
            double ox = dx * t + jx * f + r(-0.3, 0.3), oy = dy * t, oz = dz * t + jz * f + r(-0.3, 0.3);
            Location pt = at(top, ox, oy, oz);
            Location mid = at(top, (ox + px) / 2, (oy + py) / 2, (oz + pz) / 2);
            px = ox; py = oy; pz = oz;
            p(1, Particle.END_ROD, pt, null, 0);
            dust(1, 235, 248, 255, 1.3, pt, v(0.04, 0.04, 0.04));
            dust(2, 80, 160, 255, gs, pt, v(go, go, go));
            p(1, Particle.ELECTRIC_SPARK, pt, v(0.12, 0.12, 0.12), 0.04);
            dust(1, 200, 232, 255, 1.5, mid, null);
            if (width >= 3) dust(3, 255, 245, 170, 3, pt, v(0.35, 0.35, 0.35));
            if (t < 0.8 && U.chance(10)) stormFork(pt);
        }
    }

    static void stormImpact(Location g, boolean big, double vol) {
        if (vis()) {
            ModNet.shock(g, big);
            p(6, Particle.ELECTRIC_SPARK, g, v(0.6, 0.15, 0.6), 0.35);
            p(1, big ? Particle.EXPLOSION_EMITTER : Particle.EXPLOSION, g, null, 0);
        } else stormImpactParticles(g, big);
        stormImpactSound(g, big, vol);
    }

    static void stormImpactParticles(Location g, boolean big) {
        p(18, Particle.ELECTRIC_SPARK, g, v(0.6, 0.15, 0.6), 0.35);
        p(10, Particle.END_ROD, g, v(0.3, 0.1, 0.3), 0.3);
        dust(6, 255, 250, 190, 3, g, v(0.4, 0.3, 0.4));
        dust(10, 110, 200, 255, 2.2, g, v(0.9, 0.25, 0.9));
        p(5, Particle.LARGE_SMOKE, g, v(0.5, 0.1, 0.5), 0.03);
        int ns = 20;
        double sp = 0.35;
        if (big) {
            ns = 36;
            sp = 0.7;
            p(1, Particle.EXPLOSION_EMITTER, g, null, 0);
        } else p(1, Particle.EXPLOSION, g, null, 0);
        for (int i = 1; i <= ns; i++) {
            double a = i * (360.0 / ns);
            p(0, Particle.ELECTRIC_SPARK, g, v(cos(a), 0.04, sin(a)), sp);
            p(0, Particle.END_ROD, g, v(cos(a), 0.02, sin(a)), sp);
        }
    }

    static void stormImpactSound(Location g, boolean big, double vol) {
        double pi = r(0.9, 1.4), pl = r(0.6, 1);
        double v1 = vol, v2 = 2 * vol, v3 = 3 * vol, v5 = 5 * vol;
        Fx.sound("entity.lightning_bolt.impact", Math.min(v3, 1) * SOUND_SCALE, pi, g);
        Fx.sound("entity.lightning_bolt.thunder", Math.min(v5, 1) * SOUND_SCALE, pl, g);
        if (vol >= 1) {
            Fx.sound("item.trident.thunder", Math.min(v2, 1) * SOUND_SCALE, 1.3, g);
            Fx.sound("entity.firework_rocket.blast", Math.min(v1, 1) * SOUND_SCALE, 1.9, g);
            Fx.sound("entity.firework_rocket.twinkle", Math.min(v1, 1) * SOUND_SCALE, 1.6, g);
        }
        if (big) {
            Fx.sound("entity.generic.explode", Math.min(v2, 1) * SOUND_SCALE, 0.8, g);
            Fx.sound("entity.warden.sonic_boom", Math.min(v2, 1) * SOUND_SCALE, 1.2, g);
        }
    }

    // ================================================================== stun

    static final class Stun {
        final Entity e;
        double left;
        Location loc;
        Stun(Entity e) { this.e = e; }
    }

    static final Map<UUID, Map<UUID, Stun>> STUNS = new HashMap<>();

    static void stormStun(Entity e, Player p, int t) {
        if (!U.alive(e)) return;
        Map<UUID, Stun> m = STUNS.computeIfAbsent(p.getUniqueId(), k -> new LinkedHashMap<>());
        Stun s = m.get(e.getUniqueId());
        if (s == null && e instanceof Player ep) title(ep, "&e&l⚡", "&bShocked!", 0.8, 0, 0.2);
        double cur = s == null ? 0 : s.left;
        if (s == null) {
            s = new Stun(e);
            m.put(e.getUniqueId(), s);
        }
        s.left = Math.max(cur, t);
        s.loc = e.getLocation();
        U.potion(e, PotionEffectType.SLOWNESS, 8, t);
        U.potion(e, PotionEffectType.WEAKNESS, 4, t);
        U.potion(e, PotionEffectType.MINING_FATIGUE, 3, t);
    }

    static void stormStunTick(Player p) {
        Map<UUID, Stun> m = STUNS.get(p.getUniqueId());
        if (m == null) return;
        for (var it = m.values().iterator(); it.hasNext(); ) {
            Stun s = it.next();
            Entity se = s.e;
            if (!U.alive(se)) { it.remove(); continue; }
            s.left -= 2;
            if (s.left <= 0) { it.remove(); continue; }
            Location anc = s.loc;
            if (se.getWorld() == anc.getWorld() && se.getLocation().distance(anc) > 1.6) {
                Location to = anc.clone();
                to.setYaw(se.getLocation().getYaw());
                to.setPitch(se.getLocation().getPitch());
                se.teleport(to);
            }
            Location sl = se.getLocation();
            p(vis() ? 1 : 3, Particle.ELECTRIC_SPARK, at(sl, 0, 1, 0), v(0.35, 0.6, 0.35), 0.12);
            if (U.chance(35)) {
                Location a1 = at(sl, r(-0.5, 0.5), r(0.1, 1.7), r(-0.5, 0.5));
                Location a2 = at(sl, r(-0.5, 0.5), r(0.1, 1.7), r(-0.5, 0.5));
                stormArc(a1, a2);
            }
        }
    }

    /** the top of the first solid block straight down from (x, fromY, z), checking no lower than block y = minY; null if none */
    static Location firstSolidBelow(World w, double x, double fromY, double z, int minY) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        for (int y = (int) Math.floor(fromY); y >= Math.max(minY, w.getMinHeight()); y--) {
            if (w.getBlockAt(bx, y, bz).getType().isSolid()) return new Location(w, x, y + 1, z);
        }
        return null;
    }

    /** the ground under a point of the cloud (where a bolt from there lands) */
    static Location groundUnder(World w, double x, double cloudY, double z) {
        return firstSolidBelow(w, x, cloudY, z, (int) Math.floor(cloudY) - 64);
    }

    static void stormStrike(Entity e, Player p, double dmg, int stun, boolean big, double cloudY) {
        if (!U.alive(e)) return;
        Location g = e.getLocation(), gh = at(g, 0, 0.1, 0);
        if (g.getY() >= cloudY) return;
        Location bt = new Location(g.getWorld(), g.getX() + r(-1.5, 1.5), cloudY, g.getZ() + r(-1.5, 1.5));
        // the bolt comes straight down from the cloud: anything solid above them (a roof, the ground over a cave) takes it
        Location roof = firstSolidBelow(g.getWorld(), g.getX(), cloudY, g.getZ(), (int) Math.ceil(g.getY() + e.getHeight()));
        if (roof != null) {
            stormBolt(bt, roof, big ? 3 : 2);
            stormImpact(roof, big, big ? 1.6 : 1);
            return;
        }
        if (big) {
            stormBolt(bt, gh, 3);
            stormImpact(gh, true, 1.6);
            stormFlash(g);
        } else {
            stormBolt(bt, gh, 2);
            stormImpact(gh, false, 1);
            if (U.chance(40)) stormFlash(g);
        }
        U.absoluteDamage(e, p, dmg);
        stormStun(e, p, stun);
        for (int i = 0; i < 3; i++) {
            Location a1 = at(g, r(-0.5, 0.5), r(0.1, 1.7), r(-0.5, 0.5));
            Location a2 = at(g, r(-0.5, 0.5), r(0.1, 1.7), r(-0.5, 0.5));
            stormArc(a1, a2);
        }
        double rad = big ? SPLASH_RADIUS * 2 : SPLASH_RADIUS;
        for (LivingEntity le : U.nearLiving(g, rad)) {
            if (le == e || !stormTarget(le, p)) continue;
            Location sg = le.getLocation();
            Location a1 = at(g, 0, 1, 0), a2 = at(sg, 0, 1, 0);
            stormArc(a1, a2);
            p(8, Particle.ELECTRIC_SPARK, a2, v(0.3, 0.5, 0.3), 0.2);
            U.absoluteDamage(le, p, SPLASH_DAMAGE);
            stormStun(le, p, (int) Math.round(stun / 2.0));
        }
    }

    // ================================================================== the storm

    static final Map<String, Integer> STORMS = new HashMap<>();
    static final Map<String, String> STORM_OLD = new HashMap<>();

    static void tempestCast(Player p) {
        World w = p.getWorld();
        String wn = w.getName(), uid = u(p);
        int wi = WINDUP / 2, si = DURATION / 2, total = wi + si;
        boolean[] ok = {true};
        int cnt = STORMS.merge(wn, 1, Integer::sum);
        if (cnt == 1) {
            String old = "clear";
            if (w.isThundering()) old = "thunder";
            else if (w.hasStorm()) old = "rain";
            STORM_OLD.put(wn, old);
        }
        w.setStorm(true);
        w.setThundering(true);
        Vars.set("-sky..storm::" + uid, WINDUP + DURATION);

        title(p, "&e&l⚡ ᴊᴜᴅɢᴍᴇɴᴛ ᴛᴇᴍᴘᴇsᴛ ⚡", "&bThe heavens answer your call", 2, 0.3, 0.6);
        Fx.sound("entity.lightning_bolt.thunder", SOUND_SCALE, 0.5, p);
        Fx.sound("entity.warden.sonic_charge", SOUND_SCALE, 0.6, p);
        Fx.sound("block.beacon.activate", SOUND_SCALE, 0.5, p);
        Fx.sound("item.trident.thunder", SOUND_SCALE, 0.7, p);
        Fx.sound("entity.ender_dragon.growl", SOUND_SCALE, 1.4, p);

        Map<UUID, Integer> nx = new HashMap<>();
        // the storm stays where it was called
        Location sc = p.getLocation().clone();
        double cloudY = sc.getY() + CLOUD_HEIGHT;
        if (vis()) ModNet.storm(p, sc, RADIUS, CLOUD_HEIGHT, wi * 2, total * 2);
        Sched.repeat(total, 2, idx -> {
            int i = idx;
            if (!p.isOnline() || !U.alive(p) || p.getWorld() != w) { ok[0] = false; return false; }
            Location c = sc, top = at(sc, 0, CLOUD_HEIGHT, 0), pc = p.getLocation();
            Vars.set("-sky..storm::" + uid, Math.max((total - i) * 2, 0));

            int nb = 16;
            if (i < wi) nb = (int) Math.floor(((double) i / wi) * 16);
            for (int k = 0; k < (vis() ? nb / 3 : nb); k++) {
                Location pt = stormDisc(top, RADIUS, r(-1.5, 1.5));
                dust(vis() ? 1 : 3, 40, 42, 62, 4, pt, v(2.6, 0.7, 2.6));
                p(1, Particle.LARGE_SMOKE, pt, v(2, 0.5, 2), 0.01);
            }
            if (U.chance(50)) {
                Location pt = stormDisc(top, RADIUS, 0);
                dust(4, 200, 230, 255, 3, pt, v(2, 0.6, 2));
                p(6, Particle.ELECTRIC_SPARK, pt, v(2.4, 0.6, 2.4), 0.2);
            }
            if (U.chance(45)) {
                Location a1 = stormDisc(top, RADIUS, 0);
                stormArc(a1, at(a1, r(-6, 6), r(-1, 1), r(-6, 6)));
            }
            stormRing(top, RADIUS, 10, i * 11, 0, 150, 215, 255, 1.2, true);
            stormHelix(pc, i);
            if (i % 4 == 0) stormRing(c, RADIUS, 48, 0, 0.15, 120, 205, 255, 1.5, false);

            if (i <= wi) {
                double hh = ((double) i / wi) * CLOUD_HEIGHT;
                stormRing(c, 2.5, 20, 0, hh, 255, 245, 160, 1.6, true);
                p(vis() ? 3 : 8, Particle.END_ROD, c, v(1.2, 0.2, 1.2), 0.25);
                Fx.sound("block.beacon.power_select", SOUND_SCALE, 0.5 + ((double) i / wi) * 1.2, p);
                if (i == wi) {
                    Location hit = groundUnder(w, top.getX(), cloudY, top.getZ());
                    if (hit == null) hit = c;
                    stormBolt(top, hit, 3);
                    stormImpact(hit, true, 2);
                    stormFlash(hit);
                    Fx.sound("entity.lightning_bolt.thunder", SOUND_SCALE, 0.5, c);
                    Fx.sound("entity.generic.explode", SOUND_SCALE, 0.6, c);
                }
            } else {
                int s = i - wi;
                List<LivingEntity> tg = new ArrayList<>();
                for (LivingEntity le : U.nearLiving(sc, RADIUS)) {
                    if (!stormTarget(le, p)) continue;
                    tg.add(le);
                    UUID k = le.getUniqueId();
                    if (!nx.containsKey(k)) nx.put(k, i + U.rndInt(1, 5));
                    if (i >= nx.get(k)) {
                        nx.put(k, i + U.rndInt(STRIKE_MIN / 2, STRIKE_MAX / 2));
                        stormStrike(le, p, DIRECT_DAMAGE, STUN_TICKS, false, cloudY);
                    }
                }
                for (int k = 0; k < 2; k++) {
                    if (!U.chance(40)) continue;
                    Location gl = stormDisc(c, RADIUS, 0.1);
                    if (!tg.isEmpty() && U.chance(60)) {
                        LivingEntity ent = tg.get(U.rndInt(1, tg.size()) - 1);
                        gl = at(ent.getLocation(), r(-4, 4), 0.1, r(-4, 4));
                    }
                    gl = groundUnder(w, gl.getX(), cloudY, gl.getZ());
                    if (gl == null) continue;
                    Location bt = new Location(w, gl.getX() + r(-1.5, 1.5), cloudY, gl.getZ() + r(-1.5, 1.5));
                    stormBolt(bt, gl, 1);
                    stormImpact(gl, false, 0.7);
                    if (U.chance(6)) stormFlash(gl);
                }
                for (int k = 0; k < 3; k++) {
                    Location d1 = stormDisc(c, RADIUS, 0);
                    Location g1 = groundUnder(w, d1.getX(), cloudY, d1.getZ());
                    if (g1 == null) continue;
                    g1.add(0, 0.15, 0);
                    stormArc(g1, at(g1, r(-3, 3), 0.05, r(-3, 3)));
                }
                if (U.chance(35)) Fx.sound("entity.lightning_bolt.thunder", SOUND_SCALE, r(0.6, 1.1), stormDisc(c, RADIUS, 0));
                if (s % 20 == 0) {
                    Fx.sound("entity.lightning_bolt.thunder", SOUND_SCALE, 0.5, p);
                    Fx.sound("block.beacon.ambient", SOUND_SCALE, 0.5, p);
                }
                int age = s % 40;
                if (age == 0) {
                    Fx.sound("entity.lightning_bolt.thunder", SOUND_SCALE, 0.5, p);
                    Fx.sound("entity.warden.sonic_boom", SOUND_SCALE, 1.6, p);
                    Fx.sound("item.trident.thunder", SOUND_SCALE, 0.6, p);
                    stormFlash(c);
                }
                if (age <= 8) {
                    double rr = age * 2.4;
                    stormRing(c, rr, (int) Math.floor(rr * 4) + 16, 0, 0.3, 210, 240, 255, 1.8, true);
                }
            }
            stormStunTick(p);
            return true;
        }, () -> {
            int left = STORMS.merge(wn, -1, Integer::sum);
            if (left <= 0) {
                String old = STORM_OLD.get(wn);
                if ("clear".equals(old)) {
                    w.setStorm(false);
                    w.setThundering(false);
                } else if ("rain".equals(old)) {
                    w.setStorm(true);
                    w.setThundering(false);
                }
                STORMS.remove(wn);
                STORM_OLD.remove(wn);
            }
            Vars.delete("-sky..storm::" + uid);
            if (vis() && p.isOnline()) ModNet.storm(p, sc, RADIUS, CLOUD_HEIGHT, 0, 0);
            Runnable clear = () -> STUNS.remove(p.getUniqueId());
            if (!ok[0] || !D.skill(p, STORM_BARRAGE)) { clear.run(); return; }
            Location ft = at(sc, 0, CLOUD_HEIGHT, 0), fg = groundUnder(w, sc.getX(), cloudY, sc.getZ());
            Location fc = fg == null ? sc : fg;
            Fx.sound("entity.lightning_bolt.thunder", SOUND_SCALE, 0.5, fc);
            Fx.sound("entity.generic.explode", SOUND_SCALE, 0.6, fc);
            Fx.sound("entity.warden.sonic_boom", SOUND_SCALE, 0.8, fc);
            Fx.sound("item.trident.thunder", SOUND_SCALE, 0.6, fc);
            Fx.sound("entity.ender_dragon.growl", SOUND_SCALE, 0.7, fc);
            title(p, "", "&e&l⚡ &bThe storm breaks &e&l⚡", 1.5, 0, 0.5);
            stormBolt(ft, fc, 3);
            stormImpact(fc, true, 2);
            stormFlash(fc);
            for (LivingEntity le : U.nearLiving(sc, RADIUS)) {
                if (stormTarget(le, p)) stormStrike(le, p, FINAL_DAMAGE, FINAL_STUN_TICKS, true, cloudY);
            }
            Sched.repeat(25, 2, idx -> {
                int o = idx;
                double r1 = o * 2.4;
                if (r1 <= RADIUS) stormRing(fc, r1, (int) Math.floor(r1 * 4) + 16, 0, 0.3, 255, 245, 170, 2, true);
                double r2 = (o - 4) * 2.4;
                if (r2 > 0 && r2 <= RADIUS) stormRing(fc, r2, (int) Math.floor(r2 * 4) + 16, 0, 0.3, 255, 245, 170, 2, true);
                if (p.isOnline()) stormStunTick(p);
                return true;
            }, clear);
        });
    }

    // ================================================================== Seraphic Descent

    /** called by Sky's flight-toggle handler, right after it (same order as the two Skript triggers) */
    static void seraphFlight(Player p) {
        if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE) return;
        String uid = u(p);
        if (!Vars.has("-sky..seraph::" + uid)) return;
        if (!D.skill(p, SERAPH_JUMP)) return;
        if (!Vars.gt("-sky..jumps::" + uid, 0)) return;
        if (!Vars.le("-sky..jumpcd::" + uid, 0)) return;
        if (D.elixirGe(p, WIND_JUMP_COST)) {
            Vars.sub("-sky..jumps::" + uid, 1);
            D.takeElixir(p, WIND_JUMP_COST);
            Vars.set("-sky..jumpcd::" + uid, JUMP_DELAY);
            Vars.set("-sky..flap::" + uid, 12);
            double yaw = p.getLocation().getYaw();
            p.setVelocity(v(-sin(yaw) * JUMP_FORWARD, JUMP_POWER, cos(yaw) * JUMP_FORWARD));
            seraphJumpFx(p);
        } else Fx.soundTo("block.note_block.bass", 0.6, 0.6, p);
    }

    static void stashWind(Player p) {
        PotionEffect pe = p.getPotionEffect(PotionEffectType.WIND_CHARGED);
        if (pe != null) {
            Vars.set("-sky..wcsave::" + u(p), pe);
            p.removePotionEffect(PotionEffectType.WIND_CHARGED);
        }
    }

    static void restoreWind(Player p) {
        String k = "-sky..wcsave::" + u(p);
        if (Vars.get(k) instanceof PotionEffect pe && p.isOnline()) {
            if (U.alive(p)) p.addPotionEffect(pe);
            Vars.delete(k);
        }
    }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (!Vars.has("-sky..wcsave::" + u(p))) return;
        Sched.later(20, () -> { if (!Vars.has("-sky..seraph::" + u(p))) restoreWind(p); });
    }

    @EventHandler
    public void smash(EntityDamageByEntityEvent e) {
        if (!(dev.authoritysmp.Core.attacker(e) instanceof Player a)) return;
        if (!Vars.has("-sky..seraph::" + u(a))) return;
        if (!D.skill(a, SERAPH_SMASH)) return;
        if (!(e.getDamage() > 4)) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        ItemStack tool = U.tool(a);
        if (tool == null || !Tag.ITEMS_AXES.isTagged(tool.getType())) return;
        if (a.isOnGround()) return;
        Entity v = e.getEntity();
        if (v == a) return;
        double fd = a.getFallDistance();
        if (!(fd > SMASH_MIN)) return;
        if (!seraphTarget(v, a)) return;
        double b = 4 * Math.min(fd, 3);
        if (fd > 3) b += 2 * Math.min(fd - 3, 5);
        if (fd > 8) b += fd - 8;
        b = Math.min(b * SMASH_SCALE, SMASH_MAX);
        e.setDamage(e.getDamage() + b * 2);
        a.setFallDistance(0);
        seraphSmash(a, v, fd);
    }

    // ================================================================== King's Rule (last Seraph upgrade)

    static final Map<UUID, Long> KING_CD = new HashMap<>();

    /** every enemy close to the seraph is forced to kneel: pinned to the ground, crouched and stunned */
    static void kingsRule(Player p) {
        long now = System.currentTimeMillis();
        Long until = KING_CD.get(p.getUniqueId());
        if (until != null && until > now) {
            Fx.soundTo("block.note_block.bass", 0.6, 0.6, p);
            Txt.actionbar(p, "<##FFF6C8>King's Rule &a" + (int) Math.ceil((until - now) / 1000.0) + "s");
            return;
        }
        if (!D.elixirGe(p, KING_COST)) {
            Fx.soundTo("block.note_block.bass", 0.6, 0.6, p);
            Txt.send(p, "&cYou need &f" + KING_COST + " elixir &cfor King's Rule.");
            return;
        }
        D.takeElixir(p, KING_COST);
        KING_CD.put(p.getUniqueId(), now + KING_COOLDOWN * 50L);
        Location c = p.getLocation();
        Fx.sound("block.bell.use", 2, 0.5, c);
        Fx.sound("block.bell.resonate", 1.5, 0.8, c);
        Fx.sound("block.beacon.power_select", 1.5, 1.6, c);
        Fx.sound("entity.warden.sonic_boom", 0.6, 1.8, c);
        Fx.sound("item.trident.riptide_3", 1, 0.6, c);
        // a pillar of light on the seraph, then a golden ring rolling out across the ground
        for (int i = 0; i < 14; i++) dust(6, 255, 240, 170, 1.6, at(c, 0, i * 0.4, 0), v(0.15, 0.1, 0.15));
        p(30, Particle.END_ROD, at(c, 0, 1, 0), v(0.3, 1.2, 0.3), 0.08);
        p(1, Particle.FLASH, at(c, 0, 1, 0), null, 0);
        Sched.repeat(8, 1, i -> {
            double rr = KING_RADIUS * i / 8.0;
            int n = (int) Math.max(12, rr * 9);
            for (int k = 0; k < n; k++) {
                double a = 360.0 * k / n;
                Location q = at(c, cos(a) * rr, 0.15, sin(a) * rr);
                dust(1, 255, 236, 150, 1.4, q, null);
                if (k % 3 == 0) dust(1, 255, 255, 235, 0.8, at(q, 0, 0.35, 0), null);
            }
            return true;
        });
        List<LivingEntity> kneel = new ArrayList<>();
        for (LivingEntity le : U.nearLiving(c, KING_RADIUS)) {
            if (!seraphTarget(le, p)) continue;
            kneel.add(le);
            U.damage(le, KING_DAMAGE, p);
            le.setVelocity(new Vector(0, -1.5, 0));
            U.potion(le, PotionEffectType.SLOWNESS, 8, KING_STUN);
            U.potion(le, PotionEffectType.WEAKNESS, 4, KING_STUN);
            U.potion(le, PotionEffectType.MINING_FATIGUE, 3, KING_STUN);
            U.potion(le, PotionEffectType.JUMP_BOOST, 250, KING_STUN, false, false); // jump boost 250+ stops jumping
            if (le instanceof Player t) {
                t.setPose(Pose.SNEAKING, true);
                title(t, "&e&l✦", "<##FFF6C8>Kneel.", 1.6, 0, 0.4);
                Fx.soundTo("block.anvil.land", 0.5, 0.6, t);
            }
            Fx.sound("block.amethyst_block.resonate", 1, 0.6, le.getLocation());
        }
        if (kneel.isEmpty()) return;
        Map<UUID, Location> anchor = new HashMap<>();
        for (LivingEntity le : kneel) anchor.put(le.getUniqueId(), le.getLocation());
        Sched.repeat(KING_STUN, 1, i -> {
            for (LivingEntity le : kneel) {
                if (!U.alive(le)) continue;
                Location an = anchor.get(le.getUniqueId()), l = le.getLocation();
                if (l.getWorld() == an.getWorld() && (l.distanceSquared(an) > 0.25 || l.getY() > an.getY() + 0.2)) {
                    Location to = an.clone();
                    to.setYaw(l.getYaw());
                    to.setPitch(Math.max(l.getPitch(), 35)); // heads bowed
                    le.teleport(to);
                }
                if (le instanceof Player t && t.getPose() != Pose.SNEAKING) t.setPose(Pose.SNEAKING, true);
                // a halo of light pressing down on each of them
                if (i % 3 == 0) {
                    double h = le.getHeight() + 0.35, rot = i * 9;
                    for (int k = 0; k < 10; k++) {
                        double a = rot + k * 36;
                        dust(1, 255, 236, 150, 0.9, at(le.getLocation(), cos(a) * 0.45, h, sin(a) * 0.45), null);
                    }
                    if (i % 6 == 0) p(1, Particle.END_ROD, at(le.getLocation(), r(-0.4, 0.4), h + 0.6, r(-0.4, 0.4)), v(0, -0.05, 0), 0.02);
                }
            }
            return true;
        }, () -> {
            for (LivingEntity le : kneel) {
                if (le instanceof Player t && t.isOnline()) t.setPose(Pose.STANDING, false);
                if (U.alive(le)) le.removePotionEffect(PotionEffectType.JUMP_BOOST);
            }
        });
    }

    static boolean seraphTarget(Entity e, Entity p) {
        if (e == p) return false;
        if (!U.alive(e)) return false;
        if (e instanceof ArmorStand) return false;
        if (D.trusted(p, e)) return false;
        if (e instanceof Player pl && (pl.getGameMode() == GameMode.SPECTATOR || pl.getGameMode() == GameMode.CREATIVE)) return false;
        return true;
    }

    static void seraphRing(Location c, double rad, int n, double rot, double y, int cr, int cg, int cb, double size) {
        for (int k = 0; k < n; k++) {
            double a = rot + k * (360.0 / n);
            dust(1, cr, cg, cb, size, at(c, rad * cos(a), y, rad * sin(a)), null);
        }
    }

    static void seraphBurstRing(Location c, int n, double speed) {
        for (int k = 0; k < n; k++) {
            double a = k * (360.0 / n);
            p(0, Particle.CLOUD, c, v(cos(a), 0.05, sin(a)), speed);
            p(0, Particle.END_ROD, c, v(cos(a), 0.03, sin(a)), speed);
        }
    }

    static void seraphWings(Player p, int t, double sc, boolean glide, double fl) {
        Location c = p.getLocation();
        double yaw = c.getYaw();
        double rx = -cos(yaw), rz = -sin(yaw), bx = sin(yaw), bz = -cos(yaw);
        double w = 0.5 - 0.5 * cos(t * 11.25);
        double cm = w, alpha = 14 - 28 * w, phi = 30, ry = p.isSneaking() ? 1.1 : 1.35;
        if (fl > 0) {
            double sw = sin(t * 55);
            alpha = (22 + fl) * sw - 8;
            cm = 0.5 - 0.5 * sw;
        }
        if (glide) {
            phi = 8;
            alpha = 5 * sin(t * 10);
            cm = 0.15 * w;
        }
        double phi2 = phi - 10 * cm;
        for (int s = 1; s >= -1; s -= 2) {
            for (int f = 0; f < 8; f++) {
                double th = 55 - 9 * f + alpha;
                double len = (1.2 + 1.4 * sin(22.5 * (f + 0.5))) * sc;
                for (int k = 1; k <= 6; k++) {
                    double uu0 = k / 6.0, uu = uu0 * uu0, rr = uu0 * len;
                    double h = rr * cos(th), vv = rr * sin(th) - 0.35 * uu * sc;
                    h = h * (1 - 0.42 * cm * uu);
                    vv = vv - 0.15 * cm * uu * sc;
                    double pc = phi2 - 60 * cm * uu;
                    double xr = s * (0.25 + h * cos(pc)), zb = 0.25 + h * sin(pc);
                    Location pt = at(c, rx * xr + bx * zb, ry + vv, rz * xr + bz * zb);
                    int bl = 255 - (int) Math.round(135 * uu0);
                    dust(1, 255, 255, bl, 1.1, pt, null);
                    if (k == 6) {
                        if (U.chance(35)) p(1, Particle.END_ROD, pt, null, 0);
                        if (glide) p(1, Particle.CLOUD, pt, null, 0.01);
                    }
                }
            }
        }
    }

    static void seraphAmbience(Player p, int t, boolean glide, double fl) {
        Location c = p.getLocation();
        double sv = WIND_SFX;
        if (t % 40 == 2) Fx.sound("block.beacon.ambient", 0.2 * sv, 1.3, c);
        if (!glide && fl <= 0) {
            if (t % 32 == 6) {
                Fx.sound("entity.phantom.flap", 0.22 * sv, 1.7, c);
                Fx.sound("entity.parrot.fly", 0.3 * sv, 0.9, c);
            }
            if (t % 32 == 22) Fx.sound("entity.phantom.flap", 0.14 * sv, 1.4, c);
        }
    }

    static void seraphHalo(Player p, int t) {
        Location c = p.getLocation();
        double hy = (p.isSneaking() ? 1.95 : 2.2) + 0.05 * sin(t * 9);
        for (int k = 0; k < 18; k++) {
            double a = k * 20 + t * 6;
            dust(1, 255, 224, 110, 1.2, at(c, 0.45 * cos(a), hy, 0.45 * sin(a)), null);
        }
        dust(2, 255, 255, 225, 0.8, at(c, 0, hy, 0), v(0.3, 0.02, 0.3));
        if (U.chance(40)) {
            double a = r(0, 360);
            p(1, Particle.END_ROD, at(c, 0.45 * cos(a), hy, 0.45 * sin(a)), null, 0);
        }
    }

    static void seraphTrail(Player p, double vx, double vy, double vz) {
        Location c = p.getLocation();
        double yaw = c.getYaw();
        double rx = -cos(yaw), rz = -sin(yaw), bx = sin(yaw), bz = -cos(yaw);
        for (int s = 1; s >= -1; s -= 2) {
            for (int k = 0; k < 4; k++) {
                double back = k * 0.25;
                Location pt = at(c, (rx * 2.45 * s + bx * 0.6) - vx * back, 1.9 - vy * back, (rz * 2.45 * s + bz * 0.6) - vz * back);
                dust(1, 255, 255, 235, 1.4, pt, null);
                p(1, Particle.CLOUD, pt, null, 0.003);
                if (k == 0) p(1, Particle.END_ROD, pt, null, 0);
            }
        }
        Location wp = at(c, bx * 0.5 - vx * 0.6, 1, bz * 0.5 - vz * 0.6);
        p(3, Particle.CLOUD, wp, v(0.3, 0.3, 0.3), 0.01);
        dust(2, 255, 224, 110, 1.2, wp, v(0.25, 0.25, 0.25));
    }

    static void seraphJumpFx(Player p) {
        Location c = p.getLocation(), cu = at(c, 0, 1, 0);
        p(24, Particle.END_ROD, cu, v(1, 1, 1), 0.2);
        p(14, Particle.CLOUD, c, v(0.8, 0.1, 0.8), 0.08);
        dust(10, 255, 255, 255, 2, cu, v(0.9, 0.7, 0.9));
        seraphBurstRing(c, 20, 0.35);
        Fx.sound("entity.ender_dragon.flap", 1.5, 1.3, c);
        Fx.sound("entity.breeze.wind_burst", 1.2, 1.1, c);
        Fx.sound("entity.phantom.flap", 1, 1.4, c);
        Fx.sound("block.amethyst_block.chime", 1, 1.6, c);
    }

    static void seraphSmashFx(Location g, double fd) {
        p(1, Particle.EXPLOSION, g, null, 0);
        p(20, Particle.CLOUD, g, v(0.6, 0.2, 0.6), 0.25);
        p(14, Particle.END_ROD, g, v(0.4, 0.3, 0.4), 0.3);
        dust(12, 255, 224, 110, 2.5, g, v(0.7, 0.4, 0.7));
        seraphBurstRing(g, 28, 0.55);
        for (int h = 0; h < 5; h++) {
            Location cp = at(g, 0, h, 0);
            p(3, Particle.CLOUD, cp, v(0.3, 0.1, 0.3), 0.02);
            p(1, Particle.END_ROD, cp, null, 0);
        }
        if (fd > 5) Fx.sound("item.mace.smash_ground_heavy", 2, 1, g);
        else Fx.sound("item.mace.smash_ground", 2, 1, g);
        Fx.sound("entity.wind_charge.wind_burst", 2, 0.9, g);
        Fx.sound("entity.generic.explode", 1, 1.6, g);
        Fx.sound("item.trident.thunder", 1, 1.5, g);
    }

    static void seraphSmash(Player p, Entity vic, double fd) {
        Location vl = vic.getLocation();
        seraphSmashFx(vl, fd);
        for (LivingEntity le : U.nearLiving(vl, SMASH_RADIUS)) {
            if (le == vic || !seraphTarget(le, p)) continue;
            Location el = at(le.getLocation(), 0, 0.5, 0);
            U.push(le, el.toVector().subtract(vl.toVector()), 0.9);
            U.push(le, U.up(), 0.3);
            U.absoluteDamage(le, p, SMASH_SPLASH);
        }
        double bp = Math.min(BOUNCE_POWER + fd * BOUNCE_FALL, BOUNCE_MAX);
        p.setVelocity(v(0, bp, 0));
        Vars.set("-sky..jumps::" + u(p), JUMPS);
        Double el = D.elixir(p);
        if (el != null) {
            Double mx = D.maxElixir(p);
            if (mx == null) mx = 100.0;
            Vars.set("elixir::" + u(p), Math.min(el + WIND_SMASH_GAIN, mx));
        }
        Fx.sound("entity.experience_orb.pickup", 0.6, 1.4, p);
        p(10, Particle.END_ROD, p.getLocation(), v(0.4, 0.6, 0.4), 0.05);
    }

    static void seraphCast(Player p) {
        String uid = u(p);
        int total = WIND_DURATION;
        boolean[] ok = {true}, gliding = {false};
        double[] lv = {0, 0, 0}, acc = {0};
        String[] why = {""};
        Vars.set("-sky..seraph::" + uid, total);
        Vars.set("-sky..jumps::" + uid, JUMPS);
        Vars.set("-sky..jumpcd::" + uid, 0);
        Vars.set("-sky..flap::" + uid, 0);
        stashWind(p);
        p.setAllowFlight(true);

        title(p, "&f&l✦ &e&lsᴇʀᴀᴘʜɪᴄ ᴅᴇsᴄᴇɴᴛ &f&l✦", "&bThe wind lifts you on angel wings", 2, 0.3, 0.6);
        Fx.sound("block.beacon.activate", 3, 1.4, p);
        Fx.sound("item.totem.use", 1.5, 1.2, p);
        Fx.sound("entity.ender_dragon.flap", 3, 0.9, p);
        Fx.sound("block.bell.use", 3, 1.5, p);
        Fx.sound("entity.player.levelup", 2, 0.8, p);

        Sched.repeat(total, 1, idx -> {
            int i = idx;
            if (!p.isOnline() || !U.alive(p)) { ok[0] = false; return false; }
            Location c = p.getLocation();
            Vars.set("-sky..seraph::" + uid, total - i);
            if (p.hasPotionEffect(PotionEffectType.WIND_CHARGED)) stashWind(p);
            p.setAllowFlight(true);

            if (Vars.gt("-sky..jumpcd::" + uid, 0)) Vars.sub("-sky..jumpcd::" + uid, 1);
            else if (p.isOnGround()) Vars.set("-sky..jumps::" + uid, JUMPS);

            double fl = Vars.num("-sky..flap::" + uid, 0);
            if (fl > 0) Vars.sub("-sky..flap::" + uid, 1);

            boolean wasGlide = gliding[0], glide = false;
            if (!p.isOnGround() && p.isSneaking() && Vars.le("-sky..jumpcd::" + uid, 0)) {
                if (gliding[0]) glide = true;
                else if (p.getFallDistance() > 0.4) glide = true;
            }
            gliding[0] = glide;
            if (glide) {
                double yaw = c.getYaw(), pit = c.getPitch(), cp = cos(pit);
                double vx = -sin(yaw) * cp * GLIDE_SPEED, vz = cos(yaw) * cp * GLIDE_SPEED;
                double vy = (-sin(pit) * GLIDE_SPEED * 0.7) - 0.05;
                if (vy > 0.12) vy = 0.12;
                if (vy > -0.25) p.setFallDistance(0);
                lv[0] = vx; lv[1] = vy; lv[2] = vz;
                p.setVelocity(v(vx, vy, vz));
                seraphTrail(p, vx, vy, vz);
                if (!wasGlide) {
                    Fx.sound("entity.phantom.flap", 0.8, 1.2, p);
                    Fx.sound("entity.wind_charge.throw", 0.6, 1.5, p);
                }
                if (i % 6 == 0) Fx.sound("entity.phantom.flap", 0.35, 1.5, p);
            } else if (wasGlide && !p.isOnGround()) {
                p.setVelocity(v(lv[0] * GLIDE_EXIT, lv[1] * 0.5, lv[2] * GLIDE_EXIT));
            }

            double rate = WIND_DRAIN / 20;
            if (glide) rate *= WIND_GLIDE_DRAIN;
            acc[0] += rate;
            if (acc[0] >= 1) {
                double pts = Math.floor(acc[0]);
                D.takeElixir(p, pts);
                acc[0] -= pts;
            }
            if (Vars.le("elixir::" + uid, 0)) {
                Vars.set("elixir::" + uid, 0);
                why[0] = "elixir";
                return false;
            }

            double sc = i < 20 ? i / 20.0 : 1;
            if (i % 2 == 0) {
                seraphWings(p, i, sc, glide, fl);
                seraphHalo(p, i);
                seraphAmbience(p, i, glide, fl);
            }
            if (i <= 20) {
                seraphRing(c, 1.5, 16, i * 18, i * 0.1, 255, 235, 150, 1.4);
                p(6, Particle.END_ROD, c, v(0.8, 0.2, 0.8), 0.25);
                if (i == 20) {
                    seraphBurstRing(c, 24, 0.5);
                    Fx.sound("entity.breeze.wind_burst", 2, 0.9, c);
                    Fx.sound("entity.ender_dragon.flap", 3, 1.1, c);
                }
            }
            if (i % 4 == 0) {
                double yaw = c.getYaw();
                Location fp = at(c, sin(yaw) * 0.8 + r(-1.5, 1.5), 1 + r(-0.4, 1), -cos(yaw) * 0.8 + r(-1.5, 1.5));
                p(0, Particle.END_ROD, fp, v(0, -1, 0), 0.04);
            }
            return true;
        }, () -> {
            for (String k : new String[]{"seraph", "jumps", "jumpcd", "flap"}) Vars.delete("-sky.." + k + "::" + uid);
            if (!p.isOnline()) return;
            restoreWind(p);
            if (why[0].equals("elixir")) title(p, "&f&l✦", "&7Your wings fade... you ran out of elixir", 1.5, 0.2, 0.5);
            if ((p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE) && !p.hasPotionEffect(PotionEffectType.WIND_CHARGED))
                p.setAllowFlight(false);
            Location c = p.getLocation(), cu = at(c, 0, 1.2, 0);
            p(40, Particle.END_ROD, cu, v(1.2, 1, 1.2), 0.2);
            p(20, Particle.CLOUD, cu, v(1, 0.8, 1), 0.1);
            seraphBurstRing(c, 24, 0.4);
            Fx.sound("block.beacon.deactivate", 2, 1.3, c);
            Fx.sound("entity.breeze.wind_burst", 1.5, 1.4, c);
            Fx.sound("entity.phantom.flap", 1.5, 0.8, c);
        });
    }
}
