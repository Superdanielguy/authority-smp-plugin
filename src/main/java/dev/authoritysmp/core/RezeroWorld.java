package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * /rezeroworld: makes the Six-Faced World continent the server's main world. It installs the AuthorityWorld generator plugin
 * and the biomes datapack into a new world folder, points server.properties and bukkit.yml at it, and copies
 * everyone's inventory, ender chest, advancements and stats over. The old world folder is left exactly as it is (a
 * backup: set level-name back to switch back). Takes effect after a restart; everyone's first join then puts them at
 * the new spawn.
 */
public final class RezeroWorld implements Listener {
    static final String LEVEL = "rezero_world";
    /** where new players start: the countryside outside Capital Arusu */
    static final int SPAWN_X = -4125, SPAWN_Z = -1207;
    static final java.util.Map<String, Long> RESET_ASK = new java.util.HashMap<>();

    static File serverDir() { return new File(".").getAbsoluteFile(); }

    static String currentLevel() {
        try {
            for (String l : Files.readAllLines(new File(serverDir(), "server.properties").toPath()))
                if (l.startsWith("level-name=")) return l.substring("level-name=".length()).trim();
        } catch (Exception ignored) {}
        return "world";
    }

    /** the unique places of the Six-Faced World (block x, z) for /rzwarp */
    record Warp(String name, int x, int z, String label) {}

    static final List<Warp> WARPS = List.of(
            new Warp("capital_arusu", -4360, -1207, "Capital Arusu, Asura Kingdom"),
            new Warp("fittoa", -3774, -1641, "the Fittoa Region"),
            new Warp("ranoa", -3832, -2778, "the Ranoa Kingdom (Northern Territories)"),
            new Warp("neris", -4008, -2989, "the Neris Kingdom"),
            new Warp("basherant", -3399, -2989, "the Basherant Dukedom"),
            new Warp("biheiril", -469, -2321, "the Biheiril Kingdom"),
            new Warp("holy_land_of_the_sword", -5157, -3129, "the Holy Land of the Sword"),
            new Warp("dragon_gods_hole", -2074, -1536, "the Dragon God's Hole"),
            new Warp("strife_zone", -2133, -645, "the Strife Zone"),
            new Warp("shirone", -1406, 199, "the Shirone Kingdom"),
            new Warp("dragon_king_kingdom", -164, 2696, "the Dragon King Kingdom"),
            new Warp("east_port", 328, 2848, "East Port"),
            new Warp("west_port", 1090, 2871, "West Port"),
            new Warp("begaritt_lake", -4418, 2145, "the heart of the Begaritt Continent"),
            new Warp("labyrinth_rapan", -2485, 3047, "the Labyrinth Town of Rapan"),
            new Warp("kurasuma", 2262, -2871, "the Town of Kurasuma (Demon Continent)"),
            new Warp("rikaris", 4372, -2578, "the Town of Rikaris (Demon Continent)"),
            new Warp("demon_lake", 3727, -1875, "the great lake of the Demon Continent"),
            new Warp("wind_port", 4313, 129, "Wind Port"),
            new Warp("zanto_port", 4055, 586, "Zanto Port"),
            new Warp("great_forest", 4079, 1348, "the Great Forest"),
            new Warp("milishion", 3727, 2262, "Capital Milishion, Holy Milis Kingdom"),
            new Warp("heaven", 1149, -3164, "the Heaven Continent")));

    /** /rzwarp <place>: teleports to one of the Six-Faced World's unique places (loads the spot first, lands on the ground) */
    static void warp(org.bukkit.command.CommandSender s, String[] a) {
        if (!(s instanceof Player p)) return;
        org.bukkit.World w = Bukkit.getWorld(LEVEL);
        if (w == null) { Txt.send(s, "&cThe Six-Faced World isn't installed (&f/rezeroworld install&c)."); return; }
        if (a.length == 0) {
            StringBuilder b = new StringBuilder("&6Six-Faced World places: &f");
            for (Warp wp : WARPS) b.append(wp.name()).append("&7, &f");
            Txt.send(p, b.substring(0, b.length() - 6));
            Txt.send(p, "&7Use &f/rzwarp <place>");
            return;
        }
        Warp wp = WARPS.stream().filter(x -> x.name().equalsIgnoreCase(a[0])).findFirst().orElse(null);
        if (wp == null) { Txt.send(p, "&cNo place called &f" + a[0] + "&c. &7/rzwarp lists them."); return; }
        Txt.actionbar(p, "&7Travelling to &f" + wp.label() + "&7...");
        w.getChunkAtAsync(wp.x() >> 4, wp.z() >> 4).thenAccept(ch -> {
            int y = w.getHighestBlockYAt(wp.x(), wp.z()) + 1;
            org.bukkit.Location to = new org.bukkit.Location(w, wp.x() + 0.5, Math.max(y, 64), wp.z() + 0.5, p.getLocation().getYaw(), 10);
            p.teleportAsync(to).thenAccept(ok -> { if (ok) Txt.send(p, "&6You arrive at &e" + wp.label() + "&6."); });
        });
    }

    public static void enable(AuthorityPlugin pl) {
        Cmd.register("rezeroworld", List.of("sixfaced", "worldsetup"), true, (s, a) -> {
            String sub = a.length == 0 ? "" : a[0].toLowerCase();
            if (sub.equals("install")) {
                try {
                    Txt.send(s, install(pl));
                } catch (Exception e) {
                    Txt.send(s, "&cInstalling the Six-Faced World failed: " + e);
                }
                return;
            }
            if (sub.equals("reset")) {
                if (!LEVEL.equals(currentLevel())) { Txt.send(s, "&cThe Six-Faced World isn't the main world, nothing to reset."); return; }
                String key = s.getName();
                Long asked = RESET_ASK.get(key);
                if (a.length < 2 || !a[1].equalsIgnoreCase("confirm") || asked == null || System.currentTimeMillis() - asked > 30_000) {
                    RESET_ASK.put(key, System.currentTimeMillis());
                    Txt.send(s, "&c&lThis wipes the whole Six-Faced World: &call terrain and everything built in it, in every dimension, is deleted at the next restart and generated fresh.");
                    Txt.send(s, "&7Players keep their inventories, ender chests, skills and stats; they start at the new spawn.");
                    Txt.send(s, "&7Type &f/rezeroworld reset confirm &7within 30 seconds to go ahead.");
                    return;
                }
                RESET_ASK.remove(key);
                try {
                    File dir = new File(serverDir(), LEVEL);
                    Files.writeString(new File(dir, "authority_regenerate.txt").toPath(), "requested by " + key + " at " + java.time.Instant.now());
                    Files.writeString(new File(dir, "authority_set_spawn.txt").toPath(), "after the reset");
                    Set<String> ids = new HashSet<>();
                    File[] dats = new File(dir, "players/data").listFiles();
                    if (dats != null) for (File f : dats) if (f.getName().endsWith(".dat")) ids.add(f.getName().replace(".dat", ""));
                    File[] old = new File(dir, "playerdata").listFiles();
                    if (old != null) for (File f : old) if (f.getName().endsWith(".dat")) ids.add(f.getName().replace(".dat", ""));
                    for (Player op : Bukkit.getOnlinePlayers()) ids.add(op.getUniqueId().toString());
                    Files.write(new File(dir, "authority_move_to_spawn.txt").toPath(), ids);
                    Txt.send(s, "&aDone: the Six-Faced World will be wiped and regenerated when the server next starts. &fRestart the server now.");
                } catch (Exception e) {
                    Txt.send(s, "&cCouldn't schedule the reset: " + e);
                }
                return;
            }
            boolean on = LEVEL.equals(currentLevel());
            Txt.send(s, "&6Six-Faced World: " + (on ? "&ainstalled &7(main world: " + LEVEL + ")" : "&7not installed (main world: " + currentLevel() + ")"));
            if (!on) Txt.send(s, "&7Run &f/rezeroworld install&7, then restart the server. The current world is kept as a backup.");
        }, (s, a) -> a.length <= 1 ? List.of("install", "status", "reset") : a.length == 2 && a[0].equalsIgnoreCase("reset") ? List.of("confirm") : List.of());
        Cmd.register("rzwarp", List.of("rzplace"), true, RezeroWorld::warp, (s, a) -> {
            if (a.length > 1) return List.of();
            String pre = a.length == 0 ? "" : a[0].toLowerCase();
            return WARPS.stream().map(Warp::name).filter(n -> n.startsWith(pre)).toList();
        });
        Bukkit.getPluginManager().registerEvents(new RezeroWorld(), pl);
        // the Six-Faced World: a border round the map, and the spawn moved to Asura after a fresh generation
        Sched.later(1, () -> {
            org.bukkit.World w = Bukkit.getWorld(LEVEL);
            if (w == null) return;
            w.getWorldBorder().setCenter(0, 0);
            w.getWorldBorder().setSize(12100);
            File note = new File(serverDir(), LEVEL + "/authority_set_spawn.txt");
            if (note.exists()) {
                w.getChunkAtAsync(SPAWN_X >> 4, SPAWN_Z >> 4).thenAccept(ch -> {
                    w.setSpawnLocation(SPAWN_X, w.getHighestBlockYAt(SPAWN_X, SPAWN_Z) + 1, SPAWN_Z);
                    note.delete();
                    pl.getLogger().info("Six-Faced World: spawn set near Capital Arusu");
                });
            }
        });
        // keep the generator and its biomes up to date with this plugin's build (used from the next restart)
        if (LEVEL.equals(currentLevel())) {
            try {
                refresh(pl, false);
            } catch (Exception e) {
                pl.getLogger().warning("couldn't refresh the Six-Faced World files: " + e);
            }
        }
    }

    static String install(AuthorityPlugin pl) throws Exception {
        String old = currentLevel();
        if (LEVEL.equals(old)) return "&eThe Six-Faced World is already the main world.";
        refresh(pl, true);
        // server.properties: the new world becomes the main one
        File props = new File(serverDir(), "server.properties");
        List<String> lines = new ArrayList<>(Files.readAllLines(props.toPath()));
        boolean set = false;
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).startsWith("level-name=")) { lines.set(i, "level-name=" + LEVEL); set = true; }
        if (!set) lines.add("level-name=" + LEVEL);
        Files.write(props.toPath(), lines);
        // bukkit.yml: generated by AuthorityWorld
        File yml = new File(serverDir(), "bukkit.yml");
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(yml);
        cfg.set("worlds." + LEVEL + ".generator", "AuthorityWorld");
        cfg.save(yml);
        // everyone keeps their stuff: player data, advancements and stats from the old world
        File from = new File(serverDir(), old), to = new File(serverDir(), LEVEL);
        Set<String> moved = new HashSet<>();
        File players = new File(from, "players");
        if (players.isDirectory()) {
            copyTree(players.toPath(), new File(to, "players").toPath());
            File[] dats = new File(players, "data").listFiles();
            if (dats != null) for (File f : dats) if (f.getName().endsWith(".dat")) moved.add(f.getName().replace(".dat", ""));
        }
        // older world layout
        for (String d : new String[]{"playerdata", "advancements", "stats"}) {
            File src = new File(from, d);
            if (!src.isDirectory()) continue;
            copyTree(src.toPath(), new File(to, d).toPath());
            File[] files = src.listFiles();
            if (d.equals("playerdata") && files != null) for (File f : files) if (f.getName().endsWith(".dat")) moved.add(f.getName().replace(".dat", ""));
        }
        // their saved positions are from the old world: send them to the new spawn on their first join
        Files.write(new File(to, "authority_move_to_spawn.txt").toPath(), moved);
        return "&aThe Six-Faced World is set up as the main world (&f" + LEVEL + "&a). &fRestart the server&a to generate it.\n"
                + "&7The old world (&f" + old + "&7) is kept as it is: set level-name back to " + old + " in server.properties to switch back.\n"
                + "&7Everyone keeps their inventory and ender chest; on their first join they start at the new spawn.";
    }

    static void copyTree(Path src, Path dst) throws java.io.IOException {
        try (var walk = Files.walk(src)) {
            for (Path p : (Iterable<Path>) walk::iterator) {
                Path t = dst.resolve(src.relativize(p).toString());
                if (Files.isDirectory(p)) Files.createDirectories(t);
                else { Files.createDirectories(t.getParent()); Files.copy(p, t, StandardCopyOption.REPLACE_EXISTING); }
            }
        }
    }

    /** puts the bundled AuthorityWorld.jar in place and (re)writes the biomes datapack into the new world folder */
    static void refresh(AuthorityPlugin pl, boolean installing) throws Exception {
        File plugins = pl.getDataFolder().getParentFile();
        File jar = new File(plugins, "AuthorityWorld.jar");
        byte[] bundled;
        try (InputStream in = AuthorityPlugin.class.getResourceAsStream("/world/AuthorityWorld.jar")) {
            if (in == null) throw new IllegalStateException("this build has no AuthorityWorld.jar inside");
            bundled = in.readAllBytes();
        }
        if (!jar.exists()) Files.write(jar.toPath(), bundled);
        else if (Files.size(jar.toPath()) != bundled.length || !java.util.Arrays.equals(Files.readAllBytes(jar.toPath()), bundled)) {
            // it's loaded right now: swap it in at the next restart
            File upd = Bukkit.getUpdateFolderFile();
            upd.mkdirs();
            Files.write(new File(upd, "AuthorityWorld.jar").toPath(), bundled);
        }
        Path pack = new File(serverDir(), LEVEL + "/datapacks/rezero").toPath();
        try (ZipInputStream z = new ZipInputStream(new java.io.ByteArrayInputStream(bundled))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (e.isDirectory() || !e.getName().startsWith("datapack/")) continue;
                Path out = pack.resolve(e.getName().substring("datapack/".length()));
                Files.createDirectories(out.getParent());
                Files.write(out, z.readAllBytes());
            }
        }
    }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        File list = new File(serverDir(), LEVEL + "/authority_move_to_spawn.txt");
        if (!list.exists() || !LEVEL.equals(p.getWorld().getName())) return;
        try {
            List<String> ids = new ArrayList<>(Files.readAllLines(list.toPath()));
            if (!ids.remove(p.getUniqueId().toString())) return;
            Files.write(list.toPath(), ids);
            Sched.later(2, () -> {
                if (!p.isOnline()) return;
                p.teleport(p.getWorld().getSpawnLocation());
                Txt.send(p, "&6Welcome to the new world. &7You're at the spawn by the royal capital of Lugunica.");
            });
        } catch (Exception ignored) {}
    }
}
