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
 * /rezeroworld: makes the Re:Zero continent the server's main world. It installs the AuthorityWorld generator plugin
 * and the biomes datapack into a new world folder, points server.properties and bukkit.yml at it, and copies
 * everyone's inventory, ender chest, advancements and stats over. The old world folder is left exactly as it is (a
 * backup: set level-name back to switch back). Takes effect after a restart; everyone's first join then puts them at
 * the new spawn.
 */
public final class RezeroWorld implements Listener {
    static final String LEVEL = "rezero_world";
    static final java.util.Map<String, Long> RESET_ASK = new java.util.HashMap<>();

    static File serverDir() { return new File(".").getAbsoluteFile(); }

    static String currentLevel() {
        try {
            for (String l : Files.readAllLines(new File(serverDir(), "server.properties").toPath()))
                if (l.startsWith("level-name=")) return l.substring("level-name=".length()).trim();
        } catch (Exception ignored) {}
        return "world";
    }

    /** the unique places of the Re:Zero world (block x, z) for /rzwarp */
    record Warp(String name, int x, int z, String label) {}

    static final List<Warp> WARPS = List.of(
            new Warp("capital", 1876, -680, "the Royal Capital of Lugunica (south gate)"),
            new Warp("lugunica_castle", 1876, -880, "Lugunica Castle"),
            new Warp("priestella", -710, -1440, "Priestella, the Water Gate City"),
            new Warp("flugel_tree", 2499, -1230, "Flügel's Tree"),
            new Warp("pleiades_watchtower", 7453, -420, "the Pleiades Watchtower"),
            new Warp("sealing_shrine", 7860, -440, "the shrine of the Evil Sealing Stone"),
            new Warp("mirula", 6420, -770, "Mirula, the last town before the dunes"),
            new Warp("roswaal_mansion", 3450, -1600, "Roswaal's mansion"),
            new Warp("arlam_village", 3270, -1580, "Arlam Village"),
            new Warp("sanctuary", 3640, -1860, "the Sanctuary of Kremaldy"),
            new Warp("lupugana", 600, 2640, "Lupugana, the Vollachian imperial capital"),
            new Warp("crystal_palace", 600, 2450, "the Crystal Palace"),
            new Warp("kararagi_city", -5581, -280, "a Kararagi trade city"),
            new Warp("jimuna_volcano", -4672, -3078, "the Jimuna Volcano"),
            new Warp("pardochia", 2398, -4505, "Sacred Mountain Pardochia"),
            new Warp("mount_kanai", 3837, -3528, "Mount Kanai"),
            new Warp("eder_snowfield", 770, -3230, "the Eder Snowfield"),
            new Warp("great_glacier", 23, -2822, "the Great Glacier"),
            new Warp("elior_forest", 4773, -2280, "the Elior Forest"),
            new Warp("blacksnake_zone", 430, -1024, "the Blacksnake Contamination Zone"),
            new Warp("lifaus_plains", 3212, -1058, "the Lifaus Plains"),
            new Warp("castour_fields", 4909, -570, "the Castour Fields"),
            new Warp("hyelara_plateau", 3111, -27, "the Hyelara Plateau (Elven Woods)"),
            new Warp("magolya_plateau", -2759, -481, "the Magolya Plateau"),
            new Warp("empty_wasteland", -3946, -2246, "the Empty Wasteland"),
            new Warp("crimson_hills", -5134, -2483, "the Crimson Hills"),
            new Warp("crumbly_desert", -4727, 652, "the Crumbly Desert"),
            new Warp("zarestia_bed", -6660, -705, "Zarestia's Bed"),
            new Warp("augria_dunes", 7182, -787, "the Augria Sand Dunes"),
            new Warp("gairahal_tropics", -486, 855, "the Gairahal Tropics"),
            new Warp("aihiya_swamp", 3959, 1093, "the Aihiya Swamp"),
            new Warp("shamrock_valley", 4977, 855, "Shamrock Valley"),
            new Warp("buddheim_jungle", 6503, 2742, "the Buddheim Jungle"),
            new Warp("faradar_savanna", 2805, 3637, "the Faradar Savanna"),
            new Warp("caged_insects", 1041, 2945, "the Forest of Caged Insects"),
            new Warp("gladiator_island", -5560, 2650, "Ginunhive, the gladiators' island"),
            new Warp("great_waterfall", 91, 3162, "the Great Waterfall (edge of the world)"));

    /** /rzwarp <place>: teleports to one of the Re:Zero world's unique places (loads the spot first, lands on the ground) */
    static void warp(org.bukkit.command.CommandSender s, String[] a) {
        if (!(s instanceof Player p)) return;
        org.bukkit.World w = Bukkit.getWorld(LEVEL);
        if (w == null) { Txt.send(s, "&cThe Re:Zero world isn't installed (&f/rezeroworld install&c)."); return; }
        if (a.length == 0) {
            StringBuilder b = new StringBuilder("&6Re:Zero places: &f");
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
        Cmd.register("rezeroworld", List.of(), true, (s, a) -> {
            String sub = a.length == 0 ? "" : a[0].toLowerCase();
            if (sub.equals("install")) {
                try {
                    Txt.send(s, install(pl));
                } catch (Exception e) {
                    Txt.send(s, "&cInstalling the Re:Zero world failed: " + e);
                }
                return;
            }
            if (sub.equals("reset")) {
                if (!LEVEL.equals(currentLevel())) { Txt.send(s, "&cThe Re:Zero world isn't the main world, nothing to reset."); return; }
                String key = s.getName();
                Long asked = RESET_ASK.get(key);
                if (a.length < 2 || !a[1].equalsIgnoreCase("confirm") || asked == null || System.currentTimeMillis() - asked > 30_000) {
                    RESET_ASK.put(key, System.currentTimeMillis());
                    Txt.send(s, "&c&lThis wipes the whole Re:Zero world: &call terrain and everything built in it, in every dimension, is deleted at the next restart and generated fresh.");
                    Txt.send(s, "&7Players keep their inventories, ender chests, skills and stats; they start at the new spawn.");
                    Txt.send(s, "&7Type &f/rezeroworld reset confirm &7within 30 seconds to go ahead.");
                    return;
                }
                RESET_ASK.remove(key);
                try {
                    File dir = new File(serverDir(), LEVEL);
                    Files.writeString(new File(dir, "authority_regenerate.txt").toPath(), "requested by " + key + " at " + java.time.Instant.now());
                    Set<String> ids = new HashSet<>();
                    File[] dats = new File(dir, "players/data").listFiles();
                    if (dats != null) for (File f : dats) if (f.getName().endsWith(".dat")) ids.add(f.getName().replace(".dat", ""));
                    File[] old = new File(dir, "playerdata").listFiles();
                    if (old != null) for (File f : old) if (f.getName().endsWith(".dat")) ids.add(f.getName().replace(".dat", ""));
                    for (Player op : Bukkit.getOnlinePlayers()) ids.add(op.getUniqueId().toString());
                    Files.write(new File(dir, "authority_move_to_spawn.txt").toPath(), ids);
                    Txt.send(s, "&aDone: the Re:Zero world will be wiped and regenerated when the server next starts. &fRestart the server now.");
                } catch (Exception e) {
                    Txt.send(s, "&cCouldn't schedule the reset: " + e);
                }
                return;
            }
            boolean on = LEVEL.equals(currentLevel());
            Txt.send(s, "&6Re:Zero world: " + (on ? "&ainstalled &7(main world: " + LEVEL + ")" : "&7not installed (main world: " + currentLevel() + ")"));
            if (!on) Txt.send(s, "&7Run &f/rezeroworld install&7, then restart the server. The current world is kept as a backup.");
        }, (s, a) -> a.length <= 1 ? List.of("install", "status", "reset") : a.length == 2 && a[0].equalsIgnoreCase("reset") ? List.of("confirm") : List.of());
        Cmd.register("rzwarp", List.of("rzplace"), true, RezeroWorld::warp, (s, a) -> {
            if (a.length > 1) return List.of();
            String pre = a.length == 0 ? "" : a[0].toLowerCase();
            return WARPS.stream().map(Warp::name).filter(n -> n.startsWith(pre)).toList();
        });
        Bukkit.getPluginManager().registerEvents(new RezeroWorld(), pl);
        // keep the generator and its biomes up to date with this plugin's build (used from the next restart)
        if (LEVEL.equals(currentLevel())) {
            try {
                refresh(pl, false);
            } catch (Exception e) {
                pl.getLogger().warning("couldn't refresh the Re:Zero world files: " + e);
            }
        }
    }

    static String install(AuthorityPlugin pl) throws Exception {
        String old = currentLevel();
        if (LEVEL.equals(old)) return "&eThe Re:Zero world is already the main world.";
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
        return "&aThe Re:Zero world is set up as the main world (&f" + LEVEL + "&a). &fRestart the server&a to generate it.\n"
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
