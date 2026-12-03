package dev.authoritysmp.gen;

import dev.authoritysmp.AuthorityPlugin;
import dev.authoritysmp.gen.ug.MistConfig;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Ravager;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkPopulateEvent;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Unstable Generation's gameplay rules (the mod's gameplay mixins and commands), for a world made with it:
 * the Farlands' ender chest wipe, mob despawning, no fireworks, no portals in the Chunklands, no ancient debris,
 * the Mist's view distance and fog-rain, the ravagers of the Ravenger, adventure mode in the Underworld, totem stasis,
 * and the teleport and settings commands. Only runs when unstable-generation.enabled is on.
 */
public final class UgGameplay implements Listener {
    static AuthorityPlugin pl;
    static final double FAR = 1.2550821E7;

    // the /unstable utility toggles (config: unstable-generation.<key>)
    static final String[][] OPTIONS = {
            {"enderchest_wipe", "enderchest-wipe", "true", "Enderchest Wipe"},
            {"remove_villages", "remove-villages", "false", "Remove Villages"},
            {"remove_ominousvaults", "remove-ominous-vaults", "false", "Remove Ominous Vaults"},
            {"mobs_spawn_farlands", "mobs-spawn-farlands", "false", "Mobs Spawn in Farlands"},
            {"ancient_debris", "ancient-debris", "false", "Ancient Debris Spawn"},
            {"firework_farlands", "firework-farlands", "false", "Fireworks in Farlands"},
            {"netherportal_farlands", "netherportal-farlands", "false", "Netherportals in Chunklands"},
    };

    public static boolean opt(String configKey) {
        if (pl == null) return false;
        for (String[] o : OPTIONS) if (o[1].equals(configKey)) return pl.getConfig().getBoolean("unstable-generation." + configKey, Boolean.parseBoolean(o[2]));
        return false;
    }

    public static void enable(AuthorityPlugin plugin) {
        pl = plugin;
        MistConfig.mistChunks = plugin.getConfig().getInt("unstable-generation.mist-chunks", 1);
        Bukkit.getPluginManager().registerEvents(new UgGameplay(), plugin);
        registerCommands();
        Bukkit.getScheduler().runTaskTimer(plugin, UgGameplay::tick, 1, 1);
        Bukkit.getScheduler().runTaskTimer(plugin, UgGameplay::sweepMobs, 20, 20);
    }

    static boolean far(Location l) {
        return Math.abs(l.getX()) >= FAR || Math.abs(l.getZ()) >= FAR;
    }

    static boolean overworld(World w) {
        return w.getEnvironment() == World.Environment.NORMAL;
    }

    // ---------------------------------------------------------------- ender chest: an empty one out past the Farlands

    @EventHandler(ignoreCancelled = true)
    public void onEnderChest(InventoryOpenEvent e) {
        if (e.getInventory().getType() != InventoryType.ENDER_CHEST || !(e.getPlayer() instanceof Player p)) return;
        if (!opt("enderchest-wipe") || !far(p.getLocation())) return;
        if (e.getInventory().getHolder() == null) return; // already the empty stand-in
        e.setCancelled(true);
        Bukkit.getScheduler().runTask(pl, () -> p.openInventory(Bukkit.createInventory(null, InventoryType.ENDER_CHEST, "Ender Chest")));
    }

    // ---------------------------------------------------------------- mobs don't live in the Farlands

    static boolean keepMob(Mob m) {
        if (m.getCustomName() != null) return true;
        if (m instanceof Tameable t && t.isTamed()) return true;
        if (m.isLeashed()) return true;
        return m instanceof Ravager && Math.abs(m.getLocation().getZ()) >= 1.26E7;
    }

    static boolean mobGone(Entity e) {
        if (!(e instanceof Mob m) || opt("mobs-spawn-farlands")) return false;
        Location l = m.getLocation();
        if (Math.abs(l.getX()) < 1.255E7 && Math.abs(l.getZ()) < 1.255E7) return false;
        return !keepMob(m);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        if (e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.CUSTOM) return; // the Ravenger's own ravagers
        if (mobGone(e.getEntity())) e.setCancelled(true);
    }

    static void sweepMobs() {
        if (opt("mobs-spawn-farlands")) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            Location l = p.getLocation();
            if (Math.abs(l.getX()) < 1.25E7 && Math.abs(l.getZ()) < 1.25E7) continue;
            for (Entity e : p.getNearbyEntities(160, 200, 160)) if (mobGone(e)) e.remove();
        }
    }

    // ---------------------------------------------------------------- no fireworks past the Farlands

    @EventHandler(priority = EventPriority.LOW)
    public void onFirework(PlayerInteractEvent e) {
        if (e.getAction() == Action.PHYSICAL || opt("firework-farlands")) return;
        ItemStack it = e.getItem();
        if (it == null || it.getType() != Material.FIREWORK_ROCKET) return;
        if (!far(e.getPlayer().getLocation())) return;
        e.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
        e.setCancelled(true);
    }

    // ---------------------------------------------------------------- no nether portals in the Chunklands

    @EventHandler(ignoreCancelled = true)
    public void onPortal(PortalCreateEvent e) {
        if (opt("netherportal-farlands") || e.getReason() != PortalCreateEvent.CreateReason.FIRE) return;
        for (BlockState b : e.getBlocks()) {
            int z = b.getZ();
            if (z >= 12650000 && z < 12700000) { e.setCancelled(true); return; }
        }
    }

    // ---------------------------------------------------------------- no ancient debris (nether ore features)

    @EventHandler
    public void onPopulate(ChunkPopulateEvent e) {
        if (opt("ancient-debris") || e.getWorld().getEnvironment() != World.Environment.NETHER) return;
        org.bukkit.Chunk c = e.getChunk();
        if (!c.contains(Material.ANCIENT_DEBRIS.createBlockData())) return;
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++)
                for (int y = 0; y < 128; y++) {
                    Block b = c.getBlock(x, y, z);
                    if (b.getType() == Material.ANCIENT_DEBRIS) b.setType(Material.NETHERRACK, false);
                }
    }

    // ---------------------------------------------------------------- per-tick: the Mist, the Ravenger, the Underworld

    static final Map<UUID, Float> mistGradient = new HashMap<>();
    static final Map<UUID, Boolean> lastMist = new HashMap<>();
    static final Map<UUID, Integer> viewBefore = new HashMap<>();
    static final Set<UUID> inUnderworld = new HashSet<>();

    static boolean inMist(Player p) {
        double z = p.getLocation().getZ();
        return overworld(p.getWorld()) && z >= -200000.0 && z <= -100000.0;
    }

    static void tick() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            mist(p);
            ravenger(p);
            underworld(p);
        }
    }

    static void mist(Player p) {
        UUID id = p.getUniqueId();
        boolean in = inMist(p);
        boolean was = lastMist.getOrDefault(id, false);
        if (in != was) {
            lastMist.put(id, in);
            if (in) {
                viewBefore.putIfAbsent(id, p.getViewDistance());
                p.setViewDistance(Math.max(2, MistConfig.mistChunks));
                p.setSendViewDistance(Math.max(2, MistConfig.mistChunks));
            } else {
                Integer v = viewBefore.remove(id);
                if (v != null) { p.setViewDistance(v); p.setSendViewDistance(v); }
            }
        }
        float prev = mistGradient.getOrDefault(id, 0f), target = in ? 1f : 0f;
        float now = prev < target ? Math.min(prev + 0.02f, target) : prev > target ? Math.max(prev - 0.02f, target) : prev;
        mistGradient.put(id, now);
        boolean fog = now > 0.001f, fading = Math.abs(now - prev) > 1.0E-4f;
        var conn = ((CraftPlayer) p).getHandle().connection;
        if (fog) {
            if (fading || p.getTicksLived() % 20 == 0) {
                conn.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.START_RAINING, 0f));
                conn.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, now));
            }
        } else if (fading && !p.getWorld().hasStorm()) {
            conn.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.STOP_RAINING, 0f));
            conn.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, 0f));
        }
    }

    static double ravengerHeight(int gx, int gz) {
        double large = Math.sin(gx * 0.01) * Math.sin(gz * 0.01) * 22.0;
        double medium = Math.sin(gx * 0.03 + 1.0) * Math.cos(gz * 0.03 + 2.0) * 8.0;
        double small = Math.cos(gx * 0.07) * Math.sin(gz * 0.07) * 2.0;
        return 80.0 + large + medium + small;
    }

    static void ravenger(Player p) {
        if (p.getTicksLived() % 100 != 0 || !overworld(p.getWorld())) return;
        Location l = p.getLocation();
        if (l.getZ() < 1.26E7 || l.getZ() >= 1.262E7) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        if (r.nextFloat() >= 0.1f) return;
        int count = 0;
        for (Entity e : p.getNearbyEntities(96, 48, 96)) if (e instanceof Ravager) count++;
        if (count >= 3) return;
        int dx = r.nextInt(32, 73) * (r.nextBoolean() ? -1 : 1), dz = r.nextInt(32, 73) * (r.nextBoolean() ? -1 : 1);
        int rx = (int) l.getX() + dx, rz = (int) l.getZ() + dz;
        int ry = (int) Math.round(ravengerHeight(rx, rz));
        World w = p.getWorld();
        if (!w.getBlockAt(rx, ry + 1, rz).getType().isAir() || !w.getBlockAt(rx, ry + 2, rz).getType().isAir()) return;
        w.spawn(new Location(w, rx + 0.5, ry + 1, rz + 0.5, r.nextFloat() * 360f, 0f), Ravager.class, CreatureSpawnEvent.SpawnReason.CUSTOM, x -> {});
    }

    static void underworld(Player p) {
        UUID id = p.getUniqueId();
        GameMode gm = p.getGameMode();
        if (gm == GameMode.CREATIVE || gm == GameMode.SPECTATOR) return;
        boolean in = p.getWorld().getEnvironment() == World.Environment.NETHER && p.getLocation().getY() < -50.0;
        if (in && !inUnderworld.contains(id)) {
            p.setGameMode(GameMode.ADVENTURE);
            inUnderworld.add(id);
        } else if (!in && inUnderworld.remove(id)) {
            if (p.getGameMode() == GameMode.ADVENTURE) p.setGameMode(GameMode.SURVIVAL);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Integer v = viewBefore.remove(id);
        if (v != null) { e.getPlayer().setViewDistance(v); e.getPlayer().setSendViewDistance(v); }
        lastMist.remove(id);
        mistGradient.remove(id);
    }

    // ---------------------------------------------------------------- welcome, once per player

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        NamespacedKey k = new NamespacedKey(pl, "ug_welcomed");
        if (p.getPersistentDataContainer().has(k, PersistentDataType.BYTE)) return;
        p.getPersistentDataContainer().set(k, PersistentDataType.BYTE, (byte) 1);
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            p.sendMessage("");
            p.sendMessage("  §d✦ §d§lUNSTABLE GENERATION §r§7(v1.0.7) §8| §7by §dTsunddere");
            p.sendMessage("  §7  Exploring §f• §dGreat Sea, Farlands, Underworld, Spokelands, The Mist");
            p.sendMessage("  §7  Support §f• §d§nyoutube.com/@tsunddere");
            p.sendMessage("");
        }, 40);
    }

    // ---------------------------------------------------------------- totem stasis

    record Stasis(UUID world, double x, double y, double z, float yaw, float pitch) {}
    static final Map<UUID, Stasis> stasis = new HashMap<>();

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTotem(EntityResurrectEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Stasis s = stasis.remove(p.getUniqueId());
        if (s == null) return;
        World w = Bukkit.getWorld(s.world());
        if (w == null) return;
        Bukkit.getScheduler().runTask(pl, () -> {
            Location from = p.getLocation();
            from.getWorld().playSound(from, Sound.ENTITY_PLAYER_TELEPORT, SoundCategory.PLAYERS, 1f, 1f);
            from.getWorld().spawnParticle(Particle.PORTAL, from.clone().add(0, Math.random() * 2, 0), 32, 0.5, 0.5, 0.5, 0.05);
            Location to = new Location(w, s.x(), s.y(), s.z(), s.yaw(), s.pitch());
            p.teleport(to);
            w.playSound(to, Sound.ENTITY_PLAYER_TELEPORT, SoundCategory.PLAYERS, 1f, 1f);
            w.spawnParticle(Particle.PORTAL, to.clone().add(0, Math.random() * 2, 0), 32, 0.5, 0.5, 0.5, 0.05);
        });
    }

    // ---------------------------------------------------------------- commands (op only, like the mod)

    /** where each teleport goes: {x, y (NaN = keep), z, nether?} */
    static final Map<String, Map<String, double[]>> TP = new LinkedHashMap<>();

    static void tp(String cmd, String sub, double x, double y, double z) { tp(cmd, sub, x, y, z, false); }

    static void tp(String cmd, String sub, double x, double y, double z, boolean nether) {
        TP.computeIfAbsent(cmd, k -> new LinkedHashMap<>()).put(sub, new double[]{x, y, z, nether ? 1 : 0});
    }

    static {
        double keep = Double.NaN;
        tp("amplified", "", 62000, 100, 0);
        tp("greatsea", "", -250000, 230, 0);
        tp("greatsea", "start", -250000, 230, 0);
        tp("greatsea", "end", -1000000, 230, 0);
        tp("underworld", "", 0, -40, 0, true);
        tp("mist", "", 0, 100, -100000);
        tp("smuggler", "", -600000, 150, 0);
        tp("farlands", "normal", 1.2550821E7, keep, 0);
        tp("farlands", "negative", -1.2550821E7, keep, 0);
        tp("farlands", "grids", 1.28021E7, keep, 0);
        tp("farlands", "grasshills", 1.263E7, 250, 0);
        tp("farlands", "sandhills", 1.264E7, 250, 0);
        tp("farlands", "sand", 1.2642E7, 250, 0);
        tp("farlands", "grasschunks", 1.2645E7, 250, 0);
        tp("farlands", "spikes", 1.2575E7, keep, 0);
        tp("farlands", "repeating", 1.258E7, 150, 0);
        tp("farlands", "floating", 1.257E7, 150, 0);
        tp("farlands", "cherry", 1.26E7, 100, 0);
        tp("farlands", "chunks", 1.265E7, 200, 0);
        tp("farlands", "decay", 1.28E7, 150, 0);
        tp("spokelands", "", 0, 100, 1.2550825E7);
        tp("spokelands", "normal", 0, 100, 1.2550825E7);
        tp("spokelands", "flowerfield", 0, 100, 1.2552E7);
        tp("spokelands", "wartsfield", 0, 100, 1.2556E7);
        tp("spokelands", "waveylands", 0, 100, 1.2558E7);
        tp("spokelands", "darkforest", 0, 100, 1.2559E7);
        tp("spokelands", "fibers", 1.465, -62, 1.2559502E7);
        tp("spokelands", "bridges", 0, 150, 1.258E7);
        tp("spokelands", "rainbow", 0, 110, 1.259E7);
        tp("spokelands", "ravenger", 0, 110, 1.26E7);
        tp("spokelands", "warpforest", 0, 110, 1.262E7);
    }

    static String name(String cmd, String sub) {
        String s = sub.isEmpty() ? cmd : sub;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static void registerCommands() {
        var map = Bukkit.getCommandMap();
        for (var e : TP.entrySet()) {
            String cmd = e.getKey();
            Map<String, double[]> subs = e.getValue();
            map.register("unstable", new Command(cmd, "Unstable Generation: teleport", "/" + cmd, List.of()) {
                @Override
                public boolean execute(CommandSender s, String label, String[] args) {
                    if (!s.isOp()) { s.sendMessage(ChatColor.RED + "Only operators can use this."); return true; }
                    if (!(s instanceof Player p)) return true;
                    String sub = args.length > 0 ? args[0].toLowerCase() : "";
                    double[] t = subs.get(sub);
                    if (t == null) { s.sendMessage(ChatColor.RED + "/" + cmd + " " + String.join("|", subs.keySet()).replaceFirst("^\\|", "")); return true; }
                    World w = t[3] == 1 ? Bukkit.getWorlds().stream().filter(x -> x.getEnvironment() == World.Environment.NETHER).findFirst().orElse(null)
                            : Bukkit.getWorlds().get(0);
                    if (w == null) return true;
                    Location l = p.getLocation();
                    p.teleport(new Location(w, t[0], Double.isNaN(t[1]) ? l.getY() : t[1], t[2], sub.equals("fibers") ? 0f : l.getYaw(), l.getPitch()));
                    p.sendMessage("Teleported to " + name(cmd, sub) + (sub.isEmpty() ? "" : " (" + name(cmd, "") + ")") + "!");
                    return true;
                }

                @Override
                public List<String> tabComplete(CommandSender s, String alias, String[] args) {
                    List<String> out = new ArrayList<>();
                    if (args.length == 1) for (String k : subs.keySet()) if (!k.isEmpty() && k.startsWith(args[0].toLowerCase())) out.add(k);
                    return out;
                }
            });
        }
        map.register("unstable", new Command("mistconfig", "Unstable Generation: the Mist's view distance", "/mistconfig <1-32>", List.of()) {
            @Override
            public boolean execute(CommandSender s, String label, String[] args) {
                if (!s.isOp()) { s.sendMessage(ChatColor.RED + "Only operators can use this."); return true; }
                int n;
                try { n = Integer.parseInt(args[0]); } catch (Exception ex) { s.sendMessage(ChatColor.RED + "/mistconfig <1-32>"); return true; }
                if (n < 1 || n > 32) { s.sendMessage(ChatColor.RED + "/mistconfig <1-32>"); return true; }
                MistConfig.mistChunks = n;
                pl.getConfig().set("unstable-generation.mist-chunks", n);
                pl.saveConfig();
                lastMist.clear(); // re-apply to anyone in the Mist
                s.sendMessage("§d§lMist view distance set to §f" + n + " chunk" + (n == 1 ? "" : "s") + "§d.");
                return true;
            }
        });
        map.register("unstable", new Command("unstable", "Unstable Generation settings", "/unstable utility <option> <true|false> | /unstable fun totem_stasis", List.of()) {
            @Override
            public boolean execute(CommandSender s, String label, String[] args) {
                if (!s.isOp()) { s.sendMessage(ChatColor.RED + "Only operators can use this."); return true; }
                if (args.length >= 2 && args[0].equalsIgnoreCase("fun") && args[1].equalsIgnoreCase("totem_stasis")) {
                    if (!(s instanceof Player p)) return true;
                    if (p.getInventory().getItemInMainHand().getType() != Material.TOTEM_OF_UNDYING && p.getInventory().getItemInOffHand().getType() != Material.TOTEM_OF_UNDYING) {
                        s.sendMessage("§cNo totem found");
                        return true;
                    }
                    Location l = p.getLocation();
                    stasis.put(p.getUniqueId(), new Stasis(l.getWorld().getUID(), l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch()));
                    return true;
                }
                if (args.length >= 3 && args[0].equalsIgnoreCase("utility")) {
                    for (String[] o : OPTIONS) if (o[0].equalsIgnoreCase(args[1])) {
                        boolean v = Boolean.parseBoolean(args[2]);
                        pl.getConfig().set("unstable-generation." + o[1], v);
                        pl.saveConfig();
                        s.sendMessage(o[3] + " set to " + v);
                        return true;
                    }
                }
                s.sendMessage(ChatColor.RED + getUsage());
                return true;
            }

            @Override
            public List<String> tabComplete(CommandSender s, String alias, String[] args) {
                List<String> out = new ArrayList<>();
                if (args.length == 1) { out.add("utility"); out.add("fun"); }
                else if (args.length == 2 && args[0].equalsIgnoreCase("utility")) for (String[] o : OPTIONS) out.add(o[0]);
                else if (args.length == 2 && args[0].equalsIgnoreCase("fun")) out.add("totem_stasis");
                else if (args.length == 3 && args[0].equalsIgnoreCase("utility")) { out.add("true"); out.add("false"); }
                String last = args[args.length - 1].toLowerCase();
                out.removeIf(x -> !x.startsWith(last));
                return out;
            }
        });
    }
}
