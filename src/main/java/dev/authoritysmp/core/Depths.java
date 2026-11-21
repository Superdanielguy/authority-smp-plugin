package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.BlastingRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Depths: a dark dimension under the overworld (y -512 to -64, from the datapack in resources/depths).
 * Falling out of the bottom of the overworld drops you into its sky at the same x/z; falling out of the bottom of
 * the Depths drops you back into the overworld's sky. Its three ores (palladium, mythril, adamantine) are mushroom
 * stem states the game never makes by itself; the mod draws them, this class mines them slowly and drops the ore.
 */
public final class Depths implements Listener {
    public static final NamespacedKey WORLD = new NamespacedKey("authority", "depths");
    public static final int MIN_Y = -512, TOP = -64;
    static final NamespacedKey ITEM = new NamespacedKey("authority", "item");
    static final NamespacedKey MINING = new NamespacedKey("authority", "ore_mining");

    /** players who just fell through: no fall damage until they land (or a minute passes) */
    static final Map<UUID, Long> FALLING = new HashMap<>();
    /** players mining an ore right now (their break speed is slowed) */
    static final Set<UUID> SLOWED = new HashSet<>();

    // ================================================================== the datapack

    /** copies the datapack into the main world's datapacks folder; returns true if it changed (needs a restart) */
    static boolean install(AuthorityPlugin pl) {
        try {
            List<String> files;
            try (InputStream in = pl.getResource("depths/files.txt")) {
                if (in == null) return false;
                files = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(s -> !s.isBlank()).toList();
            }
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            Map<String, byte[]> data = new HashMap<>();
            for (String f : files) {
                try (InputStream in = pl.getResource("depths/" + f)) {
                    if (in == null) continue;
                    byte[] b = in.readAllBytes();
                    data.put(f, b);
                    md.update(f.getBytes(StandardCharsets.UTF_8));
                    md.update(b);
                }
            }
            String hash = HexFormat.of().formatHex(md.digest());
            File root = levelRoot();
            // an older build put it inside the overworld's own folder, where the game never looks
            File wrong = new File(Bukkit.getWorlds().get(0).getWorldFolder(), "datapacks/authority_depths");
            File dir = new File(root, "datapacks/authority_depths");
            if (!wrong.getCanonicalFile().equals(dir.getCanonicalFile()) && wrong.exists()) deleteTree(wrong);
            pl.getLogger().info("Depths datapack folder: " + dir.getPath());
            File stamp = new File(dir, ".version");
            if (stamp.exists() && Files.readString(stamp.toPath()).trim().equals(hash)) return false;
            if (dir.exists()) deleteTree(dir);
            for (var e : data.entrySet()) {
                File out = new File(dir, e.getKey());
                out.getParentFile().mkdirs();
                Files.write(out.toPath(), e.getValue());
            }
            Files.writeString(stamp.toPath(), hash);
            return true;
        } catch (Exception ex) {
            pl.getLogger().warning("couldn't install the Depths datapack: " + ex);
            return false;
        }
    }

    /**
     * the save's top folder (the one with level.dat, where datapacks/ lives). Since 26.1 each dimension has its own
     * folder under world/dimensions/..., so the overworld's folder isn't the top any more.
     */
    static File levelRoot() {
        File f = Bukkit.getWorlds().get(0).getWorldFolder().getAbsoluteFile();
        for (File d = f; d != null; d = d.getParentFile())
            if (new File(d, "level.dat").exists()) return d;
        return new File(Bukkit.getWorldContainer(), Bukkit.getWorlds().get(0).getName());
    }

    static void deleteTree(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteTree(k);
        f.delete();
    }

    public static World world() { return Bukkit.getWorld(WORLD); }

    public static boolean in(World w) { return w != null && WORLD.equals(w.getKey()); }

    public static void enable(AuthorityPlugin pl) {
        if (install(pl)) pl.getLogger().warning("The Depths datapack was installed or updated: restart the server once more to load it.");
        if (world() == null) pl.getLogger().warning("The Depths dimension isn't loaded yet (restart the server after the datapack is installed).");
        else pl.getLogger().info("The Depths is loaded: " + world().getName());
        registerRecipes();
        pl.getServer().getPluginManager().registerEvents(new Depths(), pl);
        // the fall between the worlds
        Sched.repeat(Integer.MAX_VALUE, 2, i -> {
            World d = world();
            if (d == null) return true;
            World over = Bukkit.getWorlds().get(0);
            for (Player p : Bukkit.getOnlinePlayers()) {
                Location l = p.getLocation();
                if (l.getWorld() == over && l.getY() < over.getMinHeight() - 36) drop(p, d, TOP - 14, true);
                else if (l.getWorld() == d && l.getY() < MIN_Y - 40) drop(p, over, over.getMaxHeight() + 12, false);
            }
            long now = System.currentTimeMillis();
            FALLING.entrySet().removeIf(e -> {
                Player p = Bukkit.getPlayer(e.getKey());
                return p == null || now - e.getValue() > 60_000 || (now - e.getValue() > 1500 && p.isOnGround());
            });
            return true;
        });
        Cmd.register("depths", List.of(), true, (s, a) -> {
            if (!(s instanceof Player p)) return;
            World d = world();
            if (d == null) { Txt.send(s, "&cThe Depths isn't loaded (restart the server)."); return; }
            if (in(p.getWorld())) drop(p, Bukkit.getWorlds().get(0), Bukkit.getWorlds().get(0).getMaxHeight() + 12, false);
            else drop(p, d, TOP - 14, true);
        }, null);
        Cmd.register("depthsitems", List.of("depthsgui"), true, (s, a) -> {
            if (s instanceof Player p) menu(p);
        }, null);
        Cmd.register("depthsitem", List.of(), true, (s, a) -> {
            if (!(s instanceof Player p)) return;
            for (String id : ITEMS.keySet()) p.getInventory().addItem(item(id, 16));
        }, null);
    }

    /** drops p into `to` at the same x/z, at y (or just above the land there), keeping their fall */
    static void drop(Player p, World to, double y, boolean down) {
        Location from = p.getLocation().clone();
        Vector v = p.getVelocity();
        int top = to.getHighestBlockYAt(from.getBlockX(), from.getBlockZ());
        double ty = Math.min(y, to.getMaxHeight() + 30);
        if (top + 3 > ty && down) ty = Math.min(to.getMaxHeight() - 1, top + 3);
        Location dest = new Location(to, from.getX(), ty, from.getZ(), from.getYaw(), from.getPitch());
        FALLING.put(p.getUniqueId(), System.currentTimeMillis());
        ModNet.depthsDrop(p, down);
        p.setFallDistance(0);
        p.teleportAsync(dest).thenRun(() -> Sched.later(1, () -> {
            if (!p.isOnline()) return;
            p.setVelocity(new Vector(v.getX() * 0.3, Math.min(-0.6, v.getY()), v.getZ() * 0.3));
            p.setFallDistance(0);
            if (down) {
                p.playSound(dest, "minecraft:ambient.soul_sand_valley.mood", 1f, 0.5f);
                p.playSound(dest, "minecraft:entity.warden.heartbeat", 0.8f, 0.6f);
            } else p.playSound(dest, "minecraft:entity.player.breath", 0.7f, 0.8f);
        }));
    }

    @EventHandler(ignoreCancelled = true)
    public void damage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        if (e.getCause() == EntityDamageEvent.DamageCause.FALL && FALLING.remove(p.getUniqueId()) != null) {
            e.setCancelled(true);
            p.playSound(p.getLocation(), "minecraft:entity.generic.big_fall", 1f, 0.7f);
            p.playSound(p.getLocation(), "minecraft:block.sculk.break", 1f, 0.5f);
            return;
        }
        // the void never kills on the way between the worlds
        if (e.getCause() == EntityDamageEvent.DamageCause.VOID && world() != null) {
            World w = p.getWorld();
            if (w == Bukkit.getWorlds().get(0) || in(w)) e.setCancelled(true);
        }
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        unslow(e.getPlayer());
    }

    // ================================================================== ores

    enum Ore {
        PALLADIUM("palladium", 1, 0.10, 3, "raw_palladium", Material.DIAMOND_PICKAXE),
        MYTHRIL("mythril", 2, 0.055, 7, "raw_mythril", Material.NETHERITE_PICKAXE),
        ADAMANTINE("adamantine", 3, 0.03, 14, "raw_adamantine", Material.NETHERITE_PICKAXE);

        final String id, raw;
        /** how many of the sides north, east, south (in that order) are closed */
        final int closed;
        /** the break speed with the right pickaxe (the stem itself would break in a few ticks) */
        final double speed;
        final int xp;
        final Material minPick;

        Ore(String id, int closed, double speed, int xp, String raw, Material minPick) {
            this.id = id; this.closed = closed; this.speed = speed; this.xp = xp; this.raw = raw; this.minPick = minPick;
        }
    }

    /** the ore this block is, or null */
    public static Ore ore(Block b) {
        if (b.getType() != Material.MUSHROOM_STEM || !(b.getBlockData() instanceof MultipleFacing f)) return null;
        if (!f.hasFace(BlockFace.UP) || !f.hasFace(BlockFace.DOWN) || !f.hasFace(BlockFace.WEST)) return null;
        boolean n = !f.hasFace(BlockFace.NORTH), e = !f.hasFace(BlockFace.EAST), s = !f.hasFace(BlockFace.SOUTH);
        if (n && !e && !s) return Ore.PALLADIUM;
        if (n && e && !s) return Ore.MYTHRIL;
        if (n && e && s) return Ore.ADAMANTINE;
        return null;
    }

    static int tier(Material m) {
        return switch (m) {
            case WOODEN_PICKAXE, GOLDEN_PICKAXE -> 1;
            case STONE_PICKAXE -> 2;
            case COPPER_PICKAXE -> 2;
            case IRON_PICKAXE -> 3;
            case DIAMOND_PICKAXE -> 4;
            case NETHERITE_PICKAXE -> 5;
            default -> 0;
        };
    }

    static boolean canMine(Ore o, ItemStack tool) {
        return tool != null && tier(tool.getType()) >= tier(o.minPick);
    }

    @EventHandler(ignoreCancelled = true)
    public void startMining(BlockDamageEvent e) {
        Player p = e.getPlayer();
        Ore o = ore(e.getBlock());
        if (o == null) { unslow(p); return; }
        ItemStack tool = p.getInventory().getItemInMainHand();
        double speed;
        if (canMine(o, tool)) {
            speed = o.speed * (tool.getType() == Material.NETHERITE_PICKAXE ? 1.25 : 1.0);
            int eff = tool.getEnchantmentLevel(Enchantment.EFFICIENCY);
            speed *= 1 + 0.22 * eff;
        } else {
            // the wrong tool barely scratches it (an axe would cut a stem fast, so it's slowed even more)
            speed = 0.012;
            if (tool != null && tool.getType().name().endsWith("_AXE")) speed /= 8;
        }
        slow(p, speed);
        if (o != Ore.PALLADIUM) p.playSound(e.getBlock().getLocation(), "minecraft:block.amethyst_block.hit", 0.6f, o == Ore.MYTHRIL ? 1.4f : 0.6f);
    }

    @EventHandler
    public void stopMining(BlockDamageAbortEvent e) {
        unslow(e.getPlayer());
    }

    static void slow(Player p, double speed) {
        AttributeInstance a = p.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (a == null) return;
        a.removeModifier(MINING);
        a.addTransientModifier(new AttributeModifier(MINING, speed - 1, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        SLOWED.add(p.getUniqueId());
    }

    static void unslow(Player p) {
        if (!SLOWED.remove(p.getUniqueId())) return;
        AttributeInstance a = p.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (a != null) a.removeModifier(MINING);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void mined(BlockBreakEvent e) {
        Player p = e.getPlayer();
        unslow(p);
        Ore o = ore(e.getBlock());
        if (o == null) return;
        e.setDropItems(false);
        e.setExpToDrop(0);
        ItemStack tool = p.getInventory().getItemInMainHand();
        Location at = e.getBlock().getLocation().add(0.5, 0.5, 0.5);
        if (!canMine(o, tool)) {
            p.playSound(at, "minecraft:block.deepslate.break", 1f, 0.6f);
            return;
        }
        int n = 1;
        int fortune = tool.getEnchantmentLevel(Enchantment.FORTUNE);
        if (fortune > 0) n += (int) (Math.random() * (fortune + 1) * (o == Ore.ADAMANTINE ? 0.34 : o == Ore.MYTHRIL ? 0.6 : 1.0));
        e.getBlock().getWorld().dropItemNaturally(at, item(o.raw, n));
        e.setExpToDrop(o.xp);
        p.playSound(at, "minecraft:block.deepslate.break", 1f, 0.8f);
        switch (o) {
            case PALLADIUM -> p.playSound(at, "minecraft:block.amethyst_block.break", 0.5f, 1.6f);
            case MYTHRIL -> p.playSound(at, "minecraft:block.amethyst_cluster.break", 1f, 1.2f);
            case ADAMANTINE -> {
                p.playSound(at, "minecraft:block.ancient_debris.break", 1f, 0.6f);
                p.playSound(at, "minecraft:block.respawn_anchor.deplete", 0.6f, 0.5f);
            }
        }
    }

    /** no stems placed by hand (they could be fitted together into fake ores) */
    @EventHandler(ignoreCancelled = true)
    public void place(BlockPlaceEvent e) {
        if (e.getBlockPlaced().getType() == Material.MUSHROOM_STEM) e.setCancelled(true);
    }

    /** ores don't blow up (like ancient debris) */
    @EventHandler(ignoreCancelled = true)
    public void explode(EntityExplodeEvent e) { e.blockList().removeIf(b -> ore(b) != null); }

    @EventHandler(ignoreCancelled = true)
    public void explode(BlockExplodeEvent e) { e.blockList().removeIf(b -> ore(b) != null); }

    // ================================================================== the item menu (/depthsitems)

    static final int[] MENU_SLOTS = {10, 11, 13, 14, 16, 17};

    static void menu(Player p) {
        var inv = Gui.create("depths_items", 3, "&8The Depths: items");
        ItemStack pane = Items.named(Material.BLACK_STAINED_GLASS_PANE, " ");
        Gui.fill(inv, 0, 26, pane);
        int k = 0;
        for (String id : ITEMS.keySet()) {
            ItemStack i = item(id, 1);
            ItemMeta m = i.getItemMeta();
            List<net.kyori.adventure.text.Component> lore = new java.util.ArrayList<>(m.lore() == null ? List.of() : m.lore());
            lore.add(Txt.c(""));
            lore.add(Txt.c("&eClick &7for 1, &eShift-click &7for 64"));
            m.lore(lore);
            i.setItemMeta(m);
            inv.setItem(MENU_SLOTS[k++], i);
        }
        p.openInventory(inv);
    }

    @EventHandler
    public void menuClick(org.bukkit.event.inventory.InventoryClickEvent e) {
        if (!Gui.is(e.getView().getTopInventory(), "depths_items")) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != e.getView().getTopInventory()) return;
        String id = id(e.getCurrentItem());
        if (id == null) return;
        p.getInventory().addItem(item(id, e.isShiftClick() ? 64 : 1)).values()
                .forEach(left -> p.getWorld().dropItem(p.getLocation(), left));
        p.playSound(p.getLocation(), "minecraft:ui.button.click", 0.6f, 1.4f);
    }

    @EventHandler
    public void menuDrag(org.bukkit.event.inventory.InventoryDragEvent e) {
        if (Gui.is(e.getView().getTopInventory(), "depths_items")) e.setCancelled(true);
    }

    // ================================================================== items

    record Def(String name, String color, ItemRarity rarity, String lore) {}

    static final Map<String, Def> ITEMS = new java.util.LinkedHashMap<>();

    static {
        ITEMS.put("raw_palladium", new Def("Raw Palladium", "&#F07A4A", ItemRarity.UNCOMMON, "&7Burning-orange metal from the upper Depths."));
        ITEMS.put("palladium_ingot", new Def("Palladium Ingot", "&#FF946A", ItemRarity.UNCOMMON, "&7Light, bright and tough."));
        ITEMS.put("raw_mythril", new Def("Raw Mythril", "&#7FD9AE", ItemRarity.RARE, "&7Sea-green, and it glows faintly in the dark."));
        ITEMS.put("mythril_ingot", new Def("Mythril Ingot", "&#A4EFC4", ItemRarity.RARE, "&7Cold to the touch, humming with elixir."));
        ITEMS.put("raw_adamantine", new Def("Raw Adamantine", "&#EE3F7E", ItemRarity.EPIC, "&7Torn from the bottom of the world."));
        ITEMS.put("adamantine_ingot", new Def("Adamantine Ingot", "&#FF6FA0", ItemRarity.EPIC, "&7Nothing breaks it."));
    }

    public static ItemStack item(String id, int amount) {
        Def d = ITEMS.get(id);
        ItemStack i = new ItemStack(Material.PAPER, amount);
        ItemMeta m = i.getItemMeta();
        m.displayName(Txt.c(d.color() + d.name()));
        m.lore(Txt.lines(d.lore()));
        m.setRarity(d.rarity());
        m.setItemModel(new NamespacedKey("authoritysmp", id));
        m.getPersistentDataContainer().set(ITEM, PersistentDataType.STRING, id);
        i.setItemMeta(m);
        return i;
    }

    public static String id(ItemStack i) {
        if (i == null || !i.hasItemMeta()) return null;
        return i.getItemMeta().getPersistentDataContainer().get(ITEM, PersistentDataType.STRING);
    }

    static void registerRecipes() {
        for (String metal : List.of("palladium", "mythril", "adamantine")) {
            ItemStack raw = item("raw_" + metal, 1), ingot = item(metal + "_ingot", 1);
            float xp = metal.equals("adamantine") ? 2f : metal.equals("mythril") ? 1.2f : 0.7f;
            NamespacedKey fk = new NamespacedKey("authority", "smelt_" + metal), bk = new NamespacedKey("authority", "blast_" + metal);
            Bukkit.removeRecipe(fk);
            Bukkit.removeRecipe(bk);
            Bukkit.addRecipe(new FurnaceRecipe(fk, ingot, new RecipeChoice.ExactChoice(raw), xp, 200));
            Bukkit.addRecipe(new BlastingRecipe(bk, ingot, new RecipeChoice.ExactChoice(raw), xp, 100));
        }
    }

    /** the custom materials are paper underneath: never let them be used as paper */
    @EventHandler
    public void craft(PrepareItemCraftEvent e) {
        for (ItemStack i : e.getInventory().getMatrix()) {
            if (id(i) != null) { e.getInventory().setResult(null); return; }
        }
    }

    @EventHandler
    public void smith(PrepareSmithingEvent e) {
        for (ItemStack i : e.getInventory().getContents()) if (id(i) != null) { e.setResult(null); return; }
    }

    @EventHandler
    public void anvil(PrepareAnvilEvent e) {
        ItemStack second = e.getInventory().getSecondItem();
        if (id(second) != null) e.setResult(null);
    }
}
