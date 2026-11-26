package dev.authoritysmp;

import dev.authoritysmp.auth.*;
import dev.authoritysmp.core.*;
import io.papermc.paper.potion.PotionMix;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.damage.DamageType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;

import java.util.*;

/** authorityMain.sk */
public final class Core implements Listener {

    // ================================================================== items

    public static ItemStack LADERITE, ELIXIR_FRAG, ELIXIR_CRYSTAL, ELIXIR_POT_DRINK, ELIXIR_POT_SPLASH;
    public static final Map<String, ItemStack> EVENT_ITEMS = new LinkedHashMap<>();

    static final String LADERITE_NAME = "<##C576DB>&lʟ<##C674DD>&lᴀ<##C771E0>&lᴅ<##C86FE2>&lᴇ<##C96DE5>&lʀ<##CA6AE7>&lɪ<##CB68E9>&lᴛ<##CC66EC>&lᴇ <##CD61F1>&lᴄ<##CE5FF3>&lʀ<##CF5CF5>&lʏ<##D05AF8>&ls<##D158FA>&lᴛ<##D255FD>&lᴀ<##D353FF>&lʟ";

    static void buildItems() {
        LADERITE = Items.named(Material.PRISMARINE_SHARD, LADERITE_NAME, 11,
                "&8&oThe gods' energy flows through this artifact...", "", "&7Allows the use of &eTerminal Techniques&7.", "");
        Items.glint(LADERITE);
        Items.maxStack(LADERITE, 1);

        ELIXIR_FRAG = Items.named(Material.ECHO_SHARD, "<##2BBBE0>Elixir Fragment", 12);
        Items.glint(ELIXIR_FRAG);
        Items.maxStack(ELIXIR_FRAG, 4);

        ELIXIR_CRYSTAL = Items.named(Material.DIAMOND, "<##05B9F3>&lᴇ<##0EBBF4>&lʟ<##17BDF5>&lɪ<##21BEF6>&lx<##2AC0F7>&lɪ<##33C2F8>&lʀ <##46C5F9>&lᴄ<##4FC7FA>&lʀ<##58C9FB>&lʏ<##61CBFC>&ls<##6BCCFD>&lᴛ<##74CEFE>&lᴀ<##7DD0FF>&lʟ", 13,
                "&8&oA crystal formed from pure elixir...", "", "&7&eRMB&7 to gain &f+10&7 maximum elixir, max &f10&7.", "", "&cWarning: You lose this bonus when you die!", "");
        Items.glint(ELIXIR_CRYSTAL);
        Items.maxStack(ELIXIR_CRYSTAL, 1);

        ELIXIR_POT_DRINK = potion(Material.POTION, "&fPotion of Elixir Regeneration", 14, false);
        ELIXIR_POT_SPLASH = potion(Material.SPLASH_POTION, "&fSplash Potion of Elixir Regeneration", 15, true);

        EVENT_ITEMS.put("laderite", LADERITE);
        EVENT_ITEMS.put("elixirfrag", ELIXIR_FRAG);
        EVENT_ITEMS.put("elixircrystal", ELIXIR_CRYSTAL);
        EVENT_ITEMS.put("elixirpot_drink", ELIXIR_POT_DRINK);
        EVENT_ITEMS.put("elixirpot_splash", ELIXIR_POT_SPLASH);
        EVENT_ITEMS.put("soulscythe", Scythe.ITEM);
    }

    private static ItemStack potion(Material m, String name, int cmd, boolean customLuck) {
        ItemStack i = new ItemStack(m);
        PotionMeta meta = (PotionMeta) i.getItemMeta();
        if (customLuck) {
            // carries its own 3 minute (3600 tick) luck, so it never turns into vanilla's 5 minute luck
            meta.addCustomEffect(new PotionEffect(PotionEffectType.LUCK, 3600, 0), true);
        } else {
            meta.setBasePotionType(PotionType.LUCK);
        }
        meta.displayName(Txt.c(name));
        meta.lore(Txt.lines("&9Elixir Regeneration (03:00)"));
        meta.addEnchant(Enchantment.PROTECTION, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        meta.setCustomModelData(cmd);
        i.setItemMeta(meta);
        return i;
    }

    static void registerRecipes() {
        try {
            Bukkit.getPotionBrewer().addPotionMix(new PotionMix(new NamespacedKey("authority", "elixirpot_drink"),
                    ELIXIR_POT_DRINK.clone(), PotionMix.createPredicateChoice(Core::isAwkward),
                    new RecipeChoice.ExactChoice(ELIXIR_FRAG.clone())));
        } catch (Throwable t) {
            AuthorityPlugin.get().getLogger().warning("could not add the elixir potion brewing recipe: " + t);
        }
        try {
            Bukkit.getPotionBrewer().addPotionMix(new PotionMix(new NamespacedKey("authority", "elixirpot_splash"),
                    ELIXIR_POT_SPLASH.clone(), new RecipeChoice.ExactChoice(ELIXIR_POT_DRINK.clone()),
                    new RecipeChoice.MaterialChoice(Material.GUNPOWDER)));
        } catch (Throwable t) {
            AuthorityPlugin.get().getLogger().warning("could not add the splash elixir brewing recipe: " + t);
        }

        // Elixir Fragment: diamond block / sculk catalyst / diamond block, netherite ingot / ominous bottle / netherite ingot, ...
        NamespacedKey fragKey = new NamespacedKey("authority", "elixir_fragment");
        Bukkit.removeRecipe(fragKey);
        ShapedRecipe frag = new ShapedRecipe(fragKey, ELIXIR_FRAG.clone());
        frag.shape("dcd", "nbn", "dcd");
        frag.setIngredient('d', new RecipeChoice.MaterialChoice(Material.DIAMOND_BLOCK));
        frag.setIngredient('c', new RecipeChoice.MaterialChoice(Material.SCULK_CATALYST));
        frag.setIngredient('n', new RecipeChoice.MaterialChoice(Material.NETHERITE_INGOT));
        frag.setIngredient('b', new RecipeChoice.MaterialChoice(Material.OMINOUS_BOTTLE));
        Bukkit.addRecipe(frag);

        // Elixir Crystal: 4 Elixir Fragments around a heavy core (must be the custom fragment)
        NamespacedKey crystalKey = new NamespacedKey("authority", "elixir_crystal");
        Bukkit.removeRecipe(crystalKey);
        ShapedRecipe crystal = new ShapedRecipe(crystalKey, ELIXIR_CRYSTAL.clone());
        crystal.shape(" f ", "fhf", " f ");
        crystal.setIngredient('f', new RecipeChoice.ExactChoice(ELIXIR_FRAG.clone()));
        crystal.setIngredient('h', new RecipeChoice.MaterialChoice(Material.HEAVY_CORE));
        Bukkit.addRecipe(crystal);
    }

    static boolean isAwkward(ItemStack s) {
        return s != null && s.getType() == Material.POTION && s.getItemMeta() instanceof PotionMeta pm
                && pm.getBasePotionType() == PotionType.AWKWARD;
    }

    // ================================================================== enable

    public static void enable(AuthorityPlugin plugin) {
        killItemDisplays();
        buildItems();
        registerRecipes();
        commands();
        // one main loop for everyone (Skript ran one per player, every second)
        Sched.timer(1, 1, Core::cdTick);
        Sched.timer(2, 20, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                try { authorityTick(p); } catch (Throwable t) {
                    plugin.getLogger().log(java.util.logging.Level.WARNING, "error in the main loop for " + p.getName(), t);
                }
            }
        });
        // the mana bar is refreshed every tick (so the mod's bar follows the elixir closely)
        Sched.timer(1, 1, () -> {
            barTicks += 1;
            for (Player p : Bukkit.getOnlinePlayers()) updateManaBar(p);
        });
        // movement tracker for the elixir regen
        Sched.timer(4, 4, Core::stillTracker);
        // players already online (reload)
        for (Player p : Bukkit.getOnlinePlayers()) createManaBar(p);
    }

    public static void disable() {
        killItemDisplays();
        for (Player p : Bukkit.getOnlinePlayers()) deleteManaBar(p);
    }

    static void killItemDisplays() {
        for (World w : Bukkit.getWorlds()) for (ItemDisplay d : w.getEntitiesByClass(ItemDisplay.class)) d.remove();
    }

    // ================================================================== small functions

    public static void resetBloodtype(Player p) {
        Vars.set("bloodtype::" + D.u(p), U.pick(List.of("O", "A", "B", "AB", "RH")));
    }

    public static double manaFraction(Player p) {
        Double max = D.maxElixir(p), el = D.elixir(p);
        if (max == null || max <= 0 || el == null) return 0;
        return U.clamp(el / max, 0, 1);
    }

    static final Map<UUID, BossBar> BARS = new HashMap<>();

    static String manaTitle(Player p, String color) {
        return color + "🧪 " + Txt.of(Vars.get("elixir::" + D.u(p))) + "/" + Txt.of(Vars.get("elixir.max::" + D.u(p)));
    }

    public static void createManaBar(Player p) {
        deleteManaBar(p);
        BossBar bar = BossBar.bossBar(Txt.c(manaTitle(p, "<##2BBBE0>")), (float) manaFraction(p), BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);
        BARS.put(p.getUniqueId(), bar);
        p.showBossBar(bar);
    }

    /** players whose elixir bar the mod draws (their boss bar is hidden), and what they were last sent */
    static final java.util.Set<UUID> MOD_BAR = new java.util.HashSet<>();
    static final Map<UUID, String> LAST_SENT = new HashMap<>();
    static int barTicks;

    static void updateManaBar(Player p) {
        BossBar bar = BARS.get(p.getUniqueId());
        if (bar == null) return;
        String u = D.u(p);
        float progress = (float) manaFraction(p);
        String title = manaTitle(p, "<##2BBBE0>");
        BossBar.Color color = BossBar.Color.BLUE;
        int mode = 0;
        double cur = Vars.num("elixir::" + u, 0), max = Vars.num("elixir.max::" + u, 100);
        if (elixirLuck(p)) {
            title = manaTitle(p, "&a");
            color = BossBar.Color.GREEN;
            mode = 1;
        }
        if (Vars.isTrue("-ability..lifeblood::" + u)) {
            double v = Math.floor((U.health(p) / 10) * 100);
            progress = (float) U.clamp(v / 100, 0, 1);
            title = "<##FF0048>🧪 " + Txt.n(v) + "/100";
            color = BossBar.Color.RED;
            mode = 2;
            cur = v;
            max = 100;
        }
        if (Vars.isTrue("-ability..frozenserum::" + u)) {
            progress = (float) manaFraction(p);
            title = manaTitle(p, "<##CDF3FF>");
            color = BossBar.Color.WHITE;
            mode = 3;
        }
        if (Vars.has("-sky..seraph::" + u)) {
            progress = (float) manaFraction(p);
            title = manaTitle(p, "<##FFF6D6>");
            color = BossBar.Color.WHITE;
            mode = 4;
        }
        // with the mod: hide the boss bar and let the mod draw its own (sent when it changes, and now and then anyway)
        if (dev.authoritysmp.core.ModNet.visuals() && dev.authoritysmp.core.ModNet.hasMod(p)) {
            if (MOD_BAR.add(p.getUniqueId())) p.hideBossBar(bar);
            Integer au = D.auth(p), ucd = Vars.integer(D.ultCdKey(p));
            int auth = au == null ? 0 : au, ult = ucd == null ? 0 : Math.max(0, ucd);
            float charge = (float) dev.authoritysmp.core.UltCharge.fraction(p);
            int cstate = dev.authoritysmp.core.UltCharge.state(p);
            String key = progress + "|" + cur + "|" + max + "|" + mode + "|" + auth + "|" + ult + "|" + Math.round(charge * 400) + "|" + cstate;
            if (!key.equals(LAST_SENT.get(p.getUniqueId())) || barTicks % 20 == 0) {
                LAST_SENT.put(p.getUniqueId(), key);
                dev.authoritysmp.core.ModNet.elixir(p, progress, (float) cur, (float) max, mode, auth, ult, charge, cstate);
            }
            return;
        }
        if (MOD_BAR.remove(p.getUniqueId())) p.showBossBar(bar);
        bar.progress(progress);
        bar.name(Txt.c(title));
        bar.color(color);
    }

    public static void deleteManaBar(Player p) {
        MOD_BAR.remove(p.getUniqueId());
        LAST_SENT.remove(p.getUniqueId());
        BossBar bar = BARS.remove(p.getUniqueId());
        if (bar != null) p.hideBossBar(bar);
    }

    // ================================================================== events

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Sched.later(0, () -> U.setInvulnerable(p, 30));
    }

    /** trusted players cannot hurt each other */
    @EventHandler(priority = EventPriority.LOW)
    public void trustDamage(EntityDamageByEntityEvent e) {
        Entity attacker = attacker(e);
        if (attacker != null && D.trusted(attacker, e.getEntity())) e.setCancelled(true);
    }

    @EventHandler
    public void totemUntrust(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        if (U.tool(p).getType() != Material.TOTEM_OF_UNDYING) return;
        Entity t = e.getRightClicked();
        if (D.trusted(p, t)) {
            Txt.send(p, "&7Silently Untrusted " + U.name(t));
            Vars.delete("trusted::" + D.u(p) + "::" + D.u(t));
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        String u = D.u(victim);
        Vars.set("elixir::" + u, 0);
        if (Vars.gt("elixir.max::" + u, 100)) Vars.set("elixir.max::" + u, 100);
        if (Vars.listSet("skills::" + u)) {
            int n = Vars.size("skills::" + u);
            Vars.delete("skills::" + u + "::" + n);
            if (Vars.listSet("technique::" + u)) {
                Vars.deleteList("technique::" + u);
                Txt.send(victim, "<##A1FFFF>You have &cdied<##A1FFFF> and you lost your latest &eSkill<##A1FFFF> and your &eTechniques");
            } else {
                Txt.send(victim, "<##A1FFFF>You have &cdied<##A1FFFF> and you lost your latest &eSkill");
            }
        }
        Player attacker = victim.getKiller();
        if (attacker != null) {
            resetAttributes(attacker);
            double vp = Vars.num("points::" + u, 0);
            long steal = (long) Math.floor(vp / 2);
            Vars.add("points::" + D.u(attacker), steal);
            Txt.send(attacker, "<##A1FFFF>You have stolen &e" + steal + "⌀ Skill Points<##A1FFFF> from " + victim.getName());
            Vars.set("points::" + u, vp - steal);
            Txt.send(victim, "<##A1FFFF>Half of your &e⌀ Skill Points<##A1FFFF> have been stolen by &e" + attacker.getName()
                    + "<##A1FFFF>, now at &e" + Txt.of(Vars.get("points::" + u)) + "⌀");
        }
        resetAttributes(victim);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        String u = D.u(p);
        if (!isWhole(Vars.get("elixir.max::" + u))) Vars.set("elixir.max::" + u, 100);
        if (!isWhole(Vars.get("elixir::" + u))) Vars.set("elixir::" + u, 100);
        // a moment after joining, so the mod has said hello and the star map can be used
        if (!Vars.has("authority::" + u) && Vars.isTrue("prog1"))
            Sched.later(40, () -> { if (p.isOnline() && !Vars.has("authority::" + D.u(p))) selectPatron(p); });
        if (!isWhole(Vars.get("points::" + u))) Vars.set("points::" + u, 0);
        if (!Vars.has("bloodtype::" + u)) resetBloodtype(p);
        for (int i = 1; i <= 5; i++) {
            if (!Vars.has("ultimate.technique::" + u + "::" + i)) Vars.set("ultimate.technique::" + u + "::" + i, U.rndInt(101, 105));
        }
        initCooldowns(p);
        createManaBar(p);
        resetAttributes(p);
    }

    static boolean isWhole(Object o) {
        return o instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue());
    }

    static void initCooldowns(Player p) {
        Integer a = D.auth(p);
        String ak = a == null ? "<none>" : String.valueOf(a);
        for (int i = 1; i <= 16; i++) {
            String k = "-cooldown::" + D.u(p) + "::" + ak + "::" + i;
            if (!Vars.has(k)) Vars.set(k, 0);
        }
        if (!Vars.has(D.ultCdKey(p))) Vars.set(D.ultCdKey(p), 0);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        Vars.delete("-still.loc::" + D.u(p));
        Vars.delete("-still.n::" + D.u(p));
        BARS.remove(p.getUniqueId());
    }

    /** elixir crystal: +10 max elixir (up to 150) */
    @EventHandler
    public void crystalUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR && e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        ItemStack tool = U.tool(p);
        if (!Items.same(tool, ELIXIR_CRYSTAL)) return;
        if (U.onCooldown(p, tool)) return;
        if (Vars.lt("elixir.max::" + D.u(p), 150)) {
            tool.setAmount(tool.getAmount() - 1);
            Vars.add("elixir.max::" + D.u(p), 10);
            Fx.sound("block.beacon.power_select", p);
        }
    }

    /** the drinkable elixir potion always gives exactly 3 minutes of luck */
    @EventHandler
    public void onConsume(PlayerItemConsumeEvent e) {
        if (Items.model(e.getItem()) != 14) return;
        Player p = e.getPlayer();
        U.removePotion(p, PotionEffectType.LUCK);
        Sched.later(1, () -> {
            U.removePotion(p, PotionEffectType.LUCK);
            U.potion(p, PotionEffectType.LUCK, 1, 3 * 60 * 20);
        });
    }

    /** laderite crystals never despawn and cannot be destroyed on the ground */
    @EventHandler
    public void noDespawn(ItemDespawnEvent e) {
        ItemStack i = e.getEntity().getItemStack();
        if (i.getType() == Material.PRISMARINE_SHARD && isLaderite(i)) e.setCancelled(true);
    }

    @EventHandler
    public void noBurn(EntityDamageEvent e) {
        if (e.getEntity() instanceof Item it && it.getItemStack().getType() == Material.PRISMARINE_SHARD && isLaderite(it.getItemStack()))
            e.setCancelled(true);
    }

    static boolean isLaderite(ItemStack i) {
        return Items.nameText(i).equals(Txt.plain(Txt.c(LADERITE_NAME)));
    }

    // ================================================================== main loop (authorityTick)

    static void authorityTick(Player p) {
        String u = D.u(p);

        if (Vars.has("-ability..sanguine::" + u)) {
            if (D.elixirGe(p, 7)) {
                D.takeElixir(p, 7);
                WrathUlt.sanguineHeal(p);
            } else {
                Vars.delete("-ability..sanguine::" + u);
                Fx.sound("block.respawn_anchor.charge", 1, 0.6, p);
                Fx.sound("block.beacon.deactivate", 1, 0.6, p);
            }
        }

        if (Vars.has("-ability..scarlet::" + u)) {
            if (D.elixirGe(p, 5)) {
                D.takeElixir(p, 5);
                WrathUlt.scarletUndulate(p);
            } else {
                Vars.delete("-ability..scarlet::" + u);
                Fx.sound("entity.evoker.prepare_attack", 0.7, 0.6, p);
                Fx.sound("block.beacon.deactivate", 1, 0.5, p);
            }
        }

        // elixir regen: one new regen run every second
        if (!Vars.has("-ability..lifeblood::" + u)) {
            if (elixirCanRegen(p)) {
                if (elixirLuck(p)) addManaLuck(p); else addMana(p);
            }
        } else {
            if (U.health(p) > 0.5) U.setHealth(p, U.health(p) - 0.5);
            else U.damage(p, 10, DamageType.STARVE);
        }

        if (Items.model(U.tool(p)) == 301) Scythe.title(p);

        Integer a = D.auth(p);
        if (a != null) {
            switch (a) {
                case 1 -> Wrath.actionbar(p);
                case 2 -> Heat.actionbar(p);
                case 3 -> Sky.actionbar(p);
                case 4 -> Life.actionbar(p);
                case 5 -> Corruption.actionbar(p);
                default -> {}
            }
        }

        // the rivers of Hell (Wrath)
        Vars.sub(D.fxKey(p, "styx"), 1);
        if (Vars.gt(D.fxKey(p, "styx"), 0))
            Fx.dust(5, Fx.rgb(190, 150, 0), 1, Vec.above(p.getLocation(), 0.8), U.vec(0.25, 0.35, 0.2), 0, false);
        if (Vars.eq(D.fxKey(p, "styx"), 0)) {
            Double c = Vars.num(D.fxKey(p, "styx") + "::count");
            if (c != null) U.damage(p, c);
            Vars.delete(D.fxKey(p, "styx") + "::count");
        }
        Vars.sub(D.fxKey(p, "phlegethon"), 1);
        if (Vars.gt(D.fxKey(p, "phlegethon"), 0)) {
            U.removePotion(p, PotionEffectType.FIRE_RESISTANCE);
            Fx.dust(5, Fx.color("orange"), 1, Vec.above(p.getLocation(), 0.8), U.vec(0.25, 0.35, 0.2), 0, false);
        }
        Vars.sub(D.fxKey(p, "lethe"), 1);
        if (Vars.gt(D.fxKey(p, "lethe"), 0))
            Fx.dust(5, Fx.rgb(225, 240, 220), 1, Vec.above(p.getLocation(), 0.8), U.vec(0.25, 0.35, 0.2), 0, false);
        Vars.sub(D.fxKey(p, "cocytus"), 1);
        if (Vars.gt(D.fxKey(p, "cocytus"), 0)) {
            U.removePotion(p, PotionEffectType.STRENGTH);
            Fx.dust(5, Fx.rgb(120, 40, 160), 1, Vec.above(p.getLocation(), 0.8), U.vec(0.25, 0.35, 0.2), 0, false);
        }
        if (Vars.gt("-heat..noflame::" + u, 0)) Vars.sub("-heat..noflame::" + u, 1);
        else Vars.delete("-heat..noflame::" + u);

        Vars.sub(D.fxKey(p, "ichor"), 1);
        Vars.sub(D.fxKey(p, "cactus"), 1);

        AttributeInstance armor = p.getAttribute(Attribute.ARMOR);
        if (armor != null && armor.getValue() < 0 && Vars.eq(D.fxKey(p, "ichor"), 0)) armor.setBaseValue(0);

        // (ability cooldowns count down every tick in cdTick)
        if (Vars.gt(D.ultCdKey(p), 0)) Vars.sub(D.ultCdKey(p), 1);
    }

    // ================================================================== elixir regen

    public static boolean elixirCanRegen(Player p) {
        if (!U.online(p)) return false;
        String u = D.u(p);
        if (Vars.has("-ability..lifeblood::" + u)) return false;
        if (Vars.has("-ability..frozenserum::" + u)) return false;
        if (Vars.has("-sky..seraph::" + u)) return false;
        Double el = D.elixir(p), max = D.maxElixir(p);
        if (el != null && max != null && el >= max) return false;
        return true;
    }

    /** true while the Potion of Elixir Regeneration (luck) is active. Bad Luck does not count. */
    public static boolean elixirLuck(Player p) { return p.hasPotionEffect(PotionEffectType.LUCK); }

    static boolean still(Player p) { return Vars.ge("-still.n::" + D.u(p), 2); }

    static void stillTracker() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            String u = D.u(p);
            Location l = p.getLocation();
            Object o = Vars.get("-still.loc::" + u);
            Vars.set("-still.loc::" + u, l);
            if (!(o instanceof Location old) || old.getWorld() != l.getWorld()) {
                Vars.set("-still.n::" + u, 0);
            } else {
                double dx = l.getX() - old.getX(), dz = l.getZ() - old.getZ();
                if (dx * dx + dz * dz < 0.01) {
                    if (Vars.lt("-still.n::" + u, 10)) Vars.add("-still.n::" + u, 1);
                } else Vars.set("-still.n::" + u, 0);
            }
        }
    }

    static void addMana(Player p) {
        if (!elixirCanRegen(p)) return;
        D.addElixir(p, 1);
        Sched.later(30, () -> {
            if (!elixirCanRegen(p)) return;
            if (still(p)) D.addElixir(p, 1);
            Sched.later(45, () -> {
                if (!elixirCanRegen(p)) return;
                if (still(p)) D.addElixir(p, 1);
                Sched.later(85, () -> {
                    if (!elixirCanRegen(p)) return;
                    if (still(p)) D.addElixir(p, 1);
                });
            });
        });
    }

    static void addManaLuck(Player p) {
        if (!elixirCanRegen(p)) return;
        D.addElixir(p, 1);
        Sched.later(15, () -> {
            if (!elixirCanRegen(p)) return;
            D.addElixir(p, 1);
            Sched.later(15, () -> {
                if (!elixirCanRegen(p)) return;
                if (still(p)) D.addElixir(p, 1);
                Sched.later(25, () -> {
                    if (!elixirCanRegen(p)) return;
                    if (still(p)) D.addElixir(p, 1);
                    Sched.later(65, () -> {
                        if (!elixirCanRegen(p)) return;
                        if (still(p)) D.addElixir(p, 1);
                    });
                });
            });
        });
    }

    // ================================================================== patron menu

    /**
     * Ability cooldowns count down every tick, smoothly, so the action bar can show tenths of a second. When a
     * cooldown is set (say 10) it gets an end time: 10 seconds from now, or 10 / 1.15 with three boons (5% faster
     * each). Each tick the variable is set to what's left of it in its own units (so anything that checks it, like
     * "still in the first 10 seconds", works as before) and the display shows the real seconds left.
     * Entry: [end time in ms, the value last written, speed].
     */
    static final Map<String, double[]> CD_END = new HashMap<>();

    static void cdTick() {
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            Integer a = D.auth(p);
            double speed = 1 + SkillTree.boonReduction(p, a);
            String ak = a == null ? "<none>" : String.valueOf(a), u = D.u(p);
            for (int i = 1; i <= 16; i++) {
                if (a != null && a == 3 && (i == 1 || i == 2)) continue; // Sky counts Billow/Strafe itself
                String k = "-cooldown::" + u + "::" + ak + "::" + i;
                double cur = Vars.num(k, 0);
                double[] e = CD_END.get(k);
                if (!(cur > 0)) { CD_END.remove(k); continue; }
                if (e == null || cur != e[1]) {
                    e = new double[]{now + cur / speed * 1000.0, cur, speed};
                    CD_END.put(k, e);
                } else if (e[2] != speed) {
                    // a boon bought (or lost) mid-cooldown: the rest runs at the new speed
                    e[0] = now + cur / speed * 1000.0;
                    e[2] = speed;
                }
                double left = (e[0] - now) / 1000.0 * e[2];
                if (left <= 1e-6) {
                    Vars.set(k, 0);
                    CD_END.remove(k);
                } else {
                    Vars.set(k, left);
                    e[1] = left;
                }
            }
        }
    }

    /** real seconds left on a cooldown with this value (its units divided by how fast it runs) */
    public static double cdSeconds(String key, double value) {
        double[] e = CD_END.get(key);
        return e == null || e[2] <= 0 ? value : value / e[2];
    }

    public static void selectPatron(Player p) { selectPatron(p, false); }

    /** resets the player and lets them pick an authority: on the mod's star map, or the chest menu (old / no mod) */
    public static void selectPatron(Player p, boolean old) {
        resetAttributes(p);
        Vars.deleteList("skills::" + D.u(p));
        Vars.deleteList("enabled::" + D.u(p));
        if (!old && SkillTree.canOpen(p)) {
            // the mod's patron picker only shows for someone with no authority
            Vars.delete("authority::" + D.u(p));
            SkillTree.openChoose(p);
            return;
        }
        Inventory gui = Gui.create("patron", 5, "&eSelect Your Patron");
        Gui.set(gui, 11, patronItem("<##FAE9C4>ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##FF0000>&lᴡʀᴀᴛʜ", 1, "&7&oAllows the user to manipulate rage and", "&7&ocause bursts of adrenaline."));
        Gui.set(gui, 13, patronItem("<##FAE9C4>ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##FFB42B>&lʜᴇᴀᴛ", 2, "&7&oAllows the user to control the temperature,", "&7&ocreating effects either hot or cold."));
        Gui.set(gui, 15, patronItem("<##FAE9C4>ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##F8F6F0>&lsᴋʏ", 3, "&7&oAllows quick movement and agility,", "&7&owhile maintaining distance and damage."));
        Gui.set(gui, 30, patronItem("<##FAE9C4>ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##50FF2B>&lʟɪғᴇ", 4, "&7&oAllows tilting of the balance of life", "&7&oas well as control over nature."));
        Gui.set(gui, 32, patronItem("<##FAE9C4>ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##513080>&lᴄᴏʀʀᴜᴘᴛɪᴏɴ", 5, "&7&oAllows spreading and inflicting numerous", "&7&odisorienting and deadly effects."));
        p.openInventory(gui);
    }

    static ItemStack patronItem(String name, int cmd, String l1, String l2) {
        ItemStack i = Items.named(Material.CLOCK, name, cmd, l1, l2);
        return Items.glint(i, Enchantment.UNBREAKING, 1);
    }

    @EventHandler
    public void patronClick(InventoryClickEvent e) {
        if (!Gui.is(e.getView().getTopInventory(), "patron")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;
        int slot = e.getSlot();
        int a = switch (slot) { case 11 -> 1; case 13 -> 2; case 15 -> 3; case 30 -> 4; case 32 -> 5; default -> 0; };
        if (a > 0) {
            ItemStack clicked = e.getCurrentItem();
            Txt.send(p, "<##A1FFFF>You have chosen the " + (clicked == null ? "" : legacyName(clicked)));
            Vars.set("authority::" + D.u(p), a);
            p.closeInventory();
            Fx.sound("entity.player.levelup", p);
            Vars.deleteList("technique::" + D.u(p));
        }
        initCooldowns(p);
    }

    static final String[] PATRON_NAMES = {"", "<##FAE9C4>ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##FF0000>&lᴡʀᴀᴛʜ", "<##FAE9C4>ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##FFB42B>&lʜᴇᴀᴛ",
            "<##FAE9C4>ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##F8F6F0>&lsᴋʏ", "<##FAE9C4>ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##50FF2B>&lʟɪғᴇ", "<##FAE9C4>ᴀᴜᴛʜᴏʀɪᴛʏ ᴏғ <##513080>&lᴄᴏʀʀᴜᴘᴛɪᴏɴ"};

    /** the same as clicking that authority in the patron chest menu (used by the mod's star map) */
    public static void choosePatron(Player p, int a) {
        Txt.send(p, "<##A1FFFF>You have chosen the " + PATRON_NAMES[a]);
        Vars.set("authority::" + D.u(p), a);
        Fx.sound("entity.player.levelup", p);
        Vars.deleteList("technique::" + D.u(p));
        initCooldowns(p);
    }

    /** the item's name with its colours, for chat */
    public static String legacyName(ItemStack i) {
        if (i == null || !i.hasItemMeta() || !i.getItemMeta().hasDisplayName()) return "";
        return net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.builder().character('&').hexColors().build()
                .serialize(i.getItemMeta().displayName()).replaceAll("&#([0-9A-Fa-f]{6})", "<##$1>");
    }

    @EventHandler
    public void patronClose(InventoryCloseEvent e) {
        if (!Gui.is(e.getInventory(), "patron")) return;
        if (!(e.getPlayer() instanceof Player p)) return;
        Sched.later(1, () -> {
            if (p.isOnline() && !Vars.has("authority::" + D.u(p))) selectPatron(p);
        });
    }

    // ================================================================== attributes

    public static void resetAttributes(Player p) {
        setBase(p, Attribute.MAX_HEALTH, 20);
        setBase(p, Attribute.MOVEMENT_SPEED, 0.1);
        setBase(p, Attribute.JUMP_STRENGTH, 0.41999998688697815);
        setBase(p, Attribute.SCALE, 1);
        setBase(p, Attribute.BLOCK_INTERACTION_RANGE, 4.5);
        setBase(p, Attribute.ENTITY_INTERACTION_RANGE, 3);
        setBase(p, Attribute.ATTACK_SPEED, 4);
        setBase(p, Attribute.ARMOR, 0);
        setBase(p, Attribute.GRAVITY, 0.08);
        setBase(p, Attribute.SAFE_FALL_DISTANCE, 3);
        if (p.getGameMode() == GameMode.SURVIVAL) p.setFlying(false);
        for (Player o : Bukkit.getOnlinePlayers()) o.showPlayer(AuthorityPlugin.get(), p);
        p.setGravity(true);
        Vars.set("disabled." + D.u(p), 0);
        Object d = Vars.get("-disguise::" + D.u(p));
        if (d instanceof Entity ent) {
            ent.teleport(new Location(ent.getWorld(), 0, -1000, 0));
            ent.remove();
        }
        Vars.delete("-disguise::" + D.u(p));
    }

    public static void setBase(LivingEntity e, Attribute a, double v) {
        AttributeInstance i = e.getAttribute(a);
        if (i != null) i.setBaseValue(v);
    }

    public static double attr(LivingEntity e, Attribute a) {
        AttributeInstance i = e.getAttribute(a);
        return i == null ? 0 : i.getValue();
    }

    // ================================================================== techniques

    public static String getTechnique(int i, Player p) {
        Integer a = D.auth(p);
        if (a == null) return "Unset";
        switch (a) {
            case 1: switch (i) {
                case 1: return "<##9B1E1E>&lʟᴀᴄᴇʀᴀᴛᴇ";
                case 2: return "<##EC5B5B>&lᴍɪʀʀᴏʀ ᴏғ ᴍɪsᴇʀʏ";
                case 3: return "<##674D4D>&lᴠᴇɴᴅᴇᴛᴛᴀ";
                case 4: return "<##FF0048>&lʟɪғᴇʙʟᴏᴏᴅ";
                case 5: return "<##BF0000>&lᴄʀɪᴍsᴏɴ sᴄᴀʟᴇ";
                case 6: return "<##BC4848>&lʟᴇᴛʜᴀʟ sᴘɪᴛᴇ";
            } break;
            case 2: switch (i) {
                case 1: return "<##C67812>&lғʟᴀᴍᴇ ᴘɪᴇʀᴄᴇʀ";
                case 2: return "<##89C8DD>&lғʀᴏsᴛ ᴘɪᴇʀᴄᴇʀ";
                case 3: return "<##C84C47>&lʀᴇᴍᴏᴛᴇ ᴅᴇᴛᴏɴᴀᴛɪᴏɴ";
                case 4: return "<##FD9828>&lʙʟᴀᴢɪɴɢ ᴊᴇᴛs";
                case 5: return "<##FF4824>&lɪɴғᴇʀɴᴀʟ ʙᴏᴅʏ";
                case 6: return "<##65ABC1>&lғʀᴏᴢᴇɴ sᴇʀᴜᴍ";
                case 7: return "<##6CDADE>&lғʀᴏsᴛ ʀɪɴɢ";
            } break;
            case 3: switch (i) {
                case 1: return "<##F1F1F1>&lʙɪʟʟᴏᴡ";
                case 2: return "<##FFFFFF>&lsᴛʀᴀғᴇ";
                case 3: return "<##8EE4F5>&lsʜᴏᴄᴋᴡᴀᴠᴇ";
            } break;
            case 4: switch (i) {
                case 1: return "<##7AA75A>&lsᴘᴏʀᴇ ᴄʟᴏᴜᴅ";
                case 2: return "<##118823>&lᴠɪɴᴇ ɢʀᴀsᴘ";
                case 3: return "<##6A8F00>&lʙʟᴏᴏᴍ ᴄʏᴄʟᴇ";
                case 4: return "<##FF5C8A>&lsᴏᴜʟ ᴄʜᴀɪɴ";
                case 5: return "<##BEA6C1>&lʟɪғᴇ ᴅʀᴀɪɴᴇʀ";
                case 6: return "<##E47EF1>&lᴘᴇʀsɪsᴛᴇɴᴄᴇ";
                case 7: return "<##D6264F>&lʙʀɪᴀʀ ᴘʀɪsᴏɴ";
            } break;
            case 5: switch (i) {
                case 1: return "<##5D3675>&lᴄᴏʀʀᴏsɪᴏɴ";
                case 2: return "<##A967BC>&lᴜɴᴠᴇɪʟᴇᴅ";
                case 3: return "<##47394A>&lғᴇsᴛᴇʀɪɴɢ ᴘᴀʀᴀsɪᴛᴇ";
                case 4: return "<##C19BA9>&lғᴀʟsᴇ ʙᴏᴅʏ";
            } break;
            default: return "Unset";
        }
        return "<none>";
    }

    /** "%getTechnique({technique::uuid::slot}, p)%" - "<none>" when the slot is empty (Skript skips the call) */
    public static String techName(Player p, int slot) {
        Integer t = D.tech(p, slot);
        return t == null ? "<none>" : getTechnique(t, p);
    }

    public static int getTechniqueCost(int i, Player p) {
        Integer a = D.auth(p);
        if (a == null) return 0;
        switch (a) {
            case 1: return switch (i) { case 1 -> 25; case 2 -> 45; case 3 -> 35; case 4 -> 15; case 5 -> 10; case 6 -> 25; default -> 0; };
            case 2: return switch (i) { case 1 -> 25; case 2 -> 40; case 3 -> 30; case 4 -> 25; case 5 -> 30; case 6 -> 15; case 7 -> 30; default -> 0; };
            case 3: return switch (i) { case 1 -> 10; case 2 -> 12; case 3 -> 20; default -> 0; };
            case 4: return switch (i) { case 1 -> 30; case 2 -> 30; case 3 -> 20; case 4 -> Life.chainCost(); case 5 -> 50; case 6 -> 6; case 7 -> Life.briarCost(); default -> 0; };
            case 5: return switch (i) { case 1 -> 25; case 2 -> 30; case 3 -> 35; case 4 -> 60; default -> 0; };
            default: return 0;
        }
    }

    static void ability(Player p, int slot) {
        if (Life.briarHeld(p)) {
            Txt.actionbar(p, "<##D6264F>You are pinned by thorned vines!");
            return;
        }
        Integer a = D.auth(p), t = D.tech(p, slot);
        if (a == null || t == null) {
            if (a != null && a == 5) clearDisguise(p);
            return;
        }
        switch (a) {
            case 1 -> { switch (t) {
                case 1 -> Wrath.lacerate(p); case 2 -> Wrath.misery(p); case 3 -> Wrath.vendetta(p);
                case 4 -> Wrath.lifeblood(p); case 5 -> Wrath.crimsonScale(p); case 6 -> Wrath.spite(p); default -> {} } }
            case 2 -> { switch (t) {
                case 1 -> Heat.flamePiercer(p); case 2 -> Heat.frostPiercer(p); case 3 -> Heat.detonation(p);
                case 4 -> Heat.blazingJets(p); case 5 -> Heat.infernalBody(p); case 6 -> Heat.frozenSerum(p);
                case 7 -> Heat.frostRing(p); default -> {} } }
            case 3 -> { switch (t) {
                case 1 -> Sky.billow(p); case 2 -> Sky.strafe(p); case 3 -> Sky.shockwave(p); default -> {} } }
            case 4 -> { switch (t) {
                case 1 -> Life.spore(p); case 2 -> Life.vines(p); case 3 -> Life.fruit(p); case 4 -> Life.chain(p);
                case 5 -> Life.drainer(p); case 6 -> Life.persistence(p); case 7 -> Life.briar(p); default -> {} } }
            case 5 -> {
                clearDisguise(p);
                switch (t) {
                    case 1 -> Corruption.corrosion(p); case 2 -> Corruption.unveiled(p);
                    case 3 -> Corruption.parasite(p); case 4 -> Corruption.disguise(p); default -> {} }
            }
            default -> {}
        }
    }

    static void clearDisguise(Player p) {
        Object d = Vars.get("-disguise::" + D.u(p));
        if (d instanceof Entity ent) {
            ent.teleport(new Location(ent.getWorld(), 0, -1000, 0));
            ent.remove();
        }
        Vars.delete("-disguise::" + D.u(p));
    }

    // ================================================================== commands

    static void commands() {
        Cmd.register("elixir", List.of("setelixir"), true, (s, a) -> {
            Player t = a.length > 0 ? Cmd.player(a[0]) : null;
            Integer n = a.length > 1 ? Cmd.integer(a[1]) : null;
            if (t == null || n == null) { Txt.send(s, "&cUsage: /elixir <player> <integer>"); return; }
            Vars.set("elixir::" + D.u(t), n);
            Txt.send(s, "<##A1FFFF>You have set &e" + t.getName() + "<##A1FFFF>'s elixir to <##2BBBE0>🧪 " + n);
        }, (s, a) -> a.length <= 1 ? Cmd.players(a.length == 0 ? "" : a[0]) : List.of());

        Cmd.register("trust", List.of(), false, (s, a) -> {
            if (!(s instanceof Player p)) return;
            String u = D.u(p);
            String sub = a.length > 0 ? a[0] : "";
            Player t = a.length > 1 ? Cmd.player(a[1]) : null;
            if (sub.equalsIgnoreCase("add")) {
                if (t != null) {
                    Vars.set("trusted::" + u + "::" + D.u(t), t);
                    Txt.send(p, "&aYou have trusted " + t.getName());
                    Txt.send(t, "&aYou have been trusted by " + p.getName());
                } else Txt.send(p, "&cYou have to specify a player");
            }
            if (sub.equalsIgnoreCase("remove")) {
                if (t != null) {
                    Vars.set("trusted::" + u + "::" + D.u(t), 0);
                    Txt.send(p, "&cYou have untrusted " + t.getName());
                    Txt.send(t, "&cYou have been untrusted by " + p.getName());
                } else Txt.send(p, "&cYou have to specify a player");
            }
            if (sub.equalsIgnoreCase("list")) {
                List<Object> vals = Vars.list("trusted::" + u).stream().filter(v -> !(v instanceof Number) && !"0".equals(v)).toList();
                if (vals.isEmpty()) Txt.send(p, "&cYou do not have any trusted players");
                else Txt.send(p, "&a&lTRUSTED PLAYERS:");
                for (Object v : vals) Txt.send(p, "&7- &a" + Txt.of(v));
            }
            if (sub.equalsIgnoreCase("clear")) {
                Txt.send(p, "&aCleared all trusted players");
                for (Map.Entry<String, Object> en : Vars.entries("trusted::" + u).entrySet()) {
                    if (en.getValue() instanceof Number) continue;
                    Vars.set("trusted::" + u + "::" + en.getKey(), 0);
                    Player o = Vars.player(en.getValue());
                    if (o != null) Txt.send(o, "&cYou have been untrusted by " + p.getName());
                }
            }
        }, (s, a) -> a.length <= 1 ? Cmd.opts(a.length == 0 ? "" : a[0], "add", "remove", "list", "clear")
                : a.length == 2 ? Cmd.players(a[1]) : List.of());

        Cmd.register("prog1", List.of(), true, (s, a) -> {
            if (!Vars.isTrue("prog1")) {
                Vars.set("prog1", true);
                Txt.send(s, "&aEnabled<##A1FFFF> Prog 1");
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "worldborder set 2000 10");
                for (Player p : Bukkit.getOnlinePlayers()) selectPatron(p);
            } else {
                Vars.delete("prog1");
                Txt.send(s, "&cDisabled<##A1FFFF> Prog 1");
            }
        }, null);

        Cmd.register("resetcooldowns", List.of("cooldown"), true, (s, a) -> {
            Player t = a.length > 0 ? Cmd.player(a[0]) : (s instanceof Player p ? p : null);
            if (t == null) return;
            Integer au = D.auth(t);
            String ak = au == null ? "<none>" : String.valueOf(au);
            for (int i = 1; i <= 16; i++) Vars.set("-cooldown::" + D.u(t) + "::" + ak + "::" + i, 0);
            Vars.set(D.ultCdKey(t), 0);
            dev.authoritysmp.core.UltCharge.set(t, dev.authoritysmp.core.UltCharge.MAX);
        }, (s, a) -> a.length <= 1 ? Cmd.players(a.length == 0 ? "" : a[0]) : List.of());

        Cmd.register("eventitem", List.of(), true, (s, a) -> {
            if (!(s instanceof Player p) || a.length == 0) return;
            ItemStack i = EVENT_ITEMS.get(a[0].toLowerCase());
            if (i != null) p.getInventory().addItem(i.clone());
        }, (s, a) -> a.length <= 1 ? Cmd.opts(a.length == 0 ? "" : a[0], EVENT_ITEMS.keySet().toArray(new String[0])) : List.of());

        Cmd.register("info", List.of(), true, (s, a) -> {
            if (a.length == 0) return;
            OfflinePlayer t = Bukkit.getOfflinePlayer(a[0]);
            String u = t.getUniqueId().toString();
            Txt.send(s, "&e⌀ Skill Points: &f" + Txt.of(Vars.get("points::" + u)));
            Txt.send(s, "<##2BBBE0>🧪 Elixir: " + Txt.of(Vars.get("elixir::" + u)) + "/&f" + Txt.of(Vars.get("elixir.max::" + u)));
            Txt.send(s, "&f🏫 Authority: &f" + Txt.of(Vars.get("authority::" + u)));
            Txt.send(s, "&f🛞 Skills: &f" + String.join(", ", Vars.list("skills::" + u).stream().map(Txt::of).toList()));
            Txt.send(s, "&4🩸 Bloodtype: &f" + Txt.of(Vars.get("bloodtype::" + u)));
        }, (s, a) -> a.length <= 1 ? Cmd.players(a.length == 0 ? "" : a[0]) : List.of());

        Cmd.register("loopcheck", List.of(), true, (s, a) ->
                Txt.send(s, "<##A1FFFF>Main loops running for you: &e1 &7(should be 1)"), null);

        Cmd.register("skillpoints", List.of("sp"), false, (s, a) -> {
            if (s instanceof Player p) Txt.send(p, "<##A1FFFF>You have &e" + Txt.of(Vars.get("points::" + D.u(p))) + "⌀ Skill Points");
        }, null);

        Cmd.register("setpoints", List.of("setskillpoints"), true, (s, a) -> {
            Player t = a.length > 0 ? Cmd.player(a[0]) : null;
            Integer n = a.length > 1 ? Cmd.integer(a[1]) : null;
            if (t == null || n == null) { Txt.send(s, "&cUsage: /setpoints <player> <integer>"); return; }
            Vars.set("points::" + D.u(t), n);
            Txt.send(s, "<##A1FFFF>" + t.getName() + " now has &e" + Txt.of(Vars.get("points::" + D.u(t))) + "⌀ Skill Points");
        }, (s, a) -> a.length <= 1 ? Cmd.players(a.length == 0 ? "" : a[0]) : List.of());

        Cmd.register("addpoints", List.of(), true, (s, a) -> {
            Player t = a.length > 0 ? Cmd.player(a[0]) : null;
            Integer n = a.length > 1 ? Cmd.integer(a[1]) : null;
            if (t == null || n == null) { Txt.send(s, "&cUsage: /addpoints <player> <integer>"); return; }
            Vars.add("points::" + D.u(t), n);
            Txt.send(s, "<##A1FFFF>" + t.getName() + " now has &e" + Txt.of(Vars.get("points::" + D.u(t))) + "⌀ Skill Points");
        }, (s, a) -> a.length <= 1 ? Cmd.players(a.length == 0 ? "" : a[0]) : List.of());

        Cmd.register("setbloodtype", List.of(), true, (s, a) -> {
            Player t = a.length > 0 ? Cmd.player(a[0]) : null;
            if (t == null || a.length < 2) { Txt.send(s, "&cUsage: /setbloodtype <player> <text>"); return; }
            Vars.set("bloodtype::" + D.u(t), a[1]);
            Txt.send(s, "<##A1FFFF>" + t.getName() + "'s blood type is now &c" + a[1]);
        }, (s, a) -> a.length <= 1 ? Cmd.players(a.length == 0 ? "" : a[0])
                : a.length == 2 ? Cmd.opts(a[1], "O", "A", "AB", "B", "RH") : List.of());

        Cmd.register("skilltree", List.of("skills", "skill"), false, (s, a) -> {
            if (!(s instanceof Player p)) return;
            Integer au = D.auth(p);
            if (au == null) return;
            // the mod's star map (the mod is required to play; the chest menu is only left for when mod visuals are
            // switched off in the config)
            if (SkillTree.canOpen(p)) {
                SkillTree.open(p);
                return;
            }
            switch (au) {
                case 1 -> Wrath.menu(p, 1);
                case 2 -> Heat.menu(p, 1);
                case 3 -> Sky.menu(p, 1);
                case 4 -> Life.menu(p, 1);
                case 5 -> Corruption.menu(p, 1);
                default -> { return; }
            }
            Fx.sound("block.ender_chest.open", 0.5, 1, p);
        }, null);

        Cmd.register("patron", List.of(), true, (s, a) -> {
            // /patron [player] [old]: "old" uses the chest menu instead of the mod's star map
            boolean old = a.length > 0 && a[a.length - 1].equalsIgnoreCase("old");
            String who = a.length > 0 && !a[0].equalsIgnoreCase("old") ? a[0] : null;
            Player t = who != null ? Cmd.player(who) : (s instanceof Player p ? p : null);
            if (t == null) return;
            // clear the authority first, so the screen that opens knows they have none and shows the patron picker
            Vars.delete("authority::" + D.u(t));
            selectPatron(t, old);
            Fx.soundTo("block.ender_chest.open", t);
        }, (s, a) -> a.length <= 1 ? Cmd.players(a.length == 0 ? "" : a[0]) : a.length == 2 ? Cmd.opts(a[1], "old") : List.of());

        Cmd.register("ability", List.of(), false, (s, a) -> {
            if (!(s instanceof Player p) || a.length == 0) return;
            Integer n = Cmd.integer(a[0]);
            if (n == null) return;
            ability(p, n);
        }, (s, a) -> a.length <= 1 ? Cmd.opts(a.length == 0 ? "" : a[0], "1", "2") : List.of());
    }

    // ================================================================== shared event helpers

    /** Skript's "attacker": the shooter for projectiles, otherwise the damager */
    public static Entity attacker(EntityDamageEvent e) {
        if (!(e instanceof EntityDamageByEntityEvent be)) {
            if (e.getDamageSource().getCausingEntity() != null) return e.getDamageSource().getCausingEntity();
            return null;
        }
        Entity d = be.getDamager();
        if (d instanceof Projectile pr && pr.getShooter() instanceof Entity sh) return sh;
        return d;
    }

    /** Skript's "projectile" in a damage event */
    public static Projectile projectile(EntityDamageEvent e) {
        if (e instanceof EntityDamageByEntityEvent be && be.getDamager() instanceof Projectile pr) return pr;
        return null;
    }
}
