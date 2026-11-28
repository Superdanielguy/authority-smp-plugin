package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * The Spirit World and the Astral Realm were removed. This tidies up after them: their datapack and saved ground are
 * deleted as the plugin loads (the server already read its datapacks by then, so the two dimensions are gone for good
 * from the next restart), and anyone still standing in one is sent to their spawn point.
 */
public final class RealmCleanup implements Listener {

    /** while the plugin loads, before any world */
    public static void preload(AuthorityPlugin pl) {
        String level = "world";
        try {
            for (String l : Files.readAllLines(new File(Bukkit.getWorldContainer(), "server.properties").toPath()))
                if (l.startsWith("level-name=")) level = l.substring("level-name=".length()).trim();
        } catch (Exception ignored) {}
        File root = Bukkit.getWorldContainer();
        for (File f : new File[]{
                new File(root, level + "/datapacks/authority_spirit"),
                new File(root, level + "/dimensions/authority/spirit"),
                new File(root, level + "/dimensions/authority/astral"),
                new File(root, "authority_spirit"),
                new File(pl.getDataFolder(), "rifts.yml"),
                new File(pl.getDataFolder(), "spirit-barrier.done")}) delete(pl, f);
    }

    static void delete(AuthorityPlugin pl, File f) {
        if (!f.exists()) return;
        try (Stream<Path> w = Files.walk(f.toPath())) {
            for (Path q : w.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(q);
        } catch (Exception e) {
            pl.getLogger().warning("couldn't remove " + f + ": " + e);
        }
    }

    public static void enable(AuthorityPlugin pl) {
        Bukkit.getPluginManager().registerEvents(new RealmCleanup(), pl);
        Sched.later(20, () -> { for (Player p : Bukkit.getOnlinePlayers()) sendHome(p); });
    }

    static boolean oldRealm(World w) {
        return w != null && (w.getKey().getNamespace().equals("authority") || w.getName().contains("authority_spirit") || w.getName().contains("authority_astral"));
    }

    static void sendHome(Player p) {
        if (!p.isOnline() || !oldRealm(p.getWorld())) return;
        Location home = p.getRespawnLocation();
        if (home == null || oldRealm(home.getWorld())) home = Bukkit.getWorlds().get(0).getSpawnLocation();
        p.teleport(home);
    }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Sched.later(5, () -> sendHome(p));
    }
}
