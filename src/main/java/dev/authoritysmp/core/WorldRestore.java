package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Undoes the old custom world (the Re:Zero / Six-Faced generator): if the server is still pointed at it, the main
 * world goes back to the vanilla "world" folder at the next restart, the generator plugin is removed, and everyone
 * keeps their inventory (their player data is copied back) and starts at the vanilla spawn on their first join.
 */
public final class WorldRestore implements Listener {
    static final String OLD = "rezero_world", VANILLA = "world", NOTE = "authority_back_to_spawn.txt";

    static File serverDir() { return Bukkit.getWorldContainer().getAbsoluteFile(); }

    public static void enable(AuthorityPlugin pl) {
        Bukkit.getPluginManager().registerEvents(new WorldRestore(), pl);
        try {
            restore(pl);
        } catch (Exception e) {
            pl.getLogger().warning("couldn't switch back to the vanilla world: " + e);
        }
    }

    static void restore(AuthorityPlugin pl) throws Exception {
        File plugins = pl.getDataFolder().getParentFile();
        // the generator plugin isn't needed any more
        for (File f : new File[]{new File(plugins, "AuthorityWorld.jar"), new File(Bukkit.getUpdateFolderFile(), "AuthorityWorld.jar")})
            if (f.exists() && !f.delete()) f.deleteOnExit();
        File props = new File(serverDir(), "server.properties");
        if (!props.exists()) return;
        List<String> lines = new ArrayList<>(Files.readAllLines(props.toPath()));
        boolean onOld = false;
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).trim().equals("level-name=" + OLD)) { lines.set(i, "level-name=" + VANILLA); onOld = true; }
        if (!onOld) return;
        Files.write(props.toPath(), lines);
        File yml = new File(serverDir(), "bukkit.yml");
        if (yml.exists()) {
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(yml);
            cfg.set("worlds." + OLD, null);
            cfg.save(yml);
        }
        // everyone keeps what they had: their player data goes back with them
        File from = new File(serverDir(), OLD), to = new File(serverDir(), VANILLA);
        Set<String> ids = new HashSet<>();
        for (String d : new String[]{"players", "playerdata", "advancements", "stats"}) {
            File src = new File(from, d);
            if (!src.isDirectory()) continue;
            Path s = src.toPath(), t = new File(to, d).toPath();
            try (Stream<Path> walk = Files.walk(s)) {
                for (Path p : walk.toList()) {
                    Path q = t.resolve(s.relativize(p).toString());
                    if (Files.isDirectory(p)) Files.createDirectories(q);
                    else {
                        Files.createDirectories(q.getParent());
                        Files.copy(p, q, StandardCopyOption.REPLACE_EXISTING);
                        String n = p.getFileName().toString();
                        if (n.endsWith(".dat")) ids.add(n.replace(".dat", ""));
                    }
                }
            }
        }
        to.mkdirs();
        Files.write(new File(to, NOTE).toPath(), ids);
        pl.getLogger().warning("The server goes back to the vanilla world (" + VANILLA + ") at the next restart. The old custom world folder ("
                + OLD + ") is left as it is: delete it whenever you like. RESTART THE SERVER.");
    }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        File list = new File(serverDir(), VANILLA + "/" + NOTE);
        if (!list.exists() || !VANILLA.equals(Bukkit.getWorlds().get(0).getName())) return;
        try {
            List<String> ids = new ArrayList<>(Files.readAllLines(list.toPath()));
            if (!ids.remove(p.getUniqueId().toString())) return;
            Files.write(list.toPath(), ids);
            Sched.later(2, () -> { if (p.isOnline()) p.teleport(Bukkit.getWorlds().get(0).getSpawnLocation()); });
        } catch (Exception ignored) {}
    }
}
