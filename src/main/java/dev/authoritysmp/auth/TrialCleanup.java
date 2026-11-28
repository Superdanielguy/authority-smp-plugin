package dev.authoritysmp.auth;

import dev.authoritysmp.AuthorityPlugin;
import dev.authoritysmp.core.D;
import dev.authoritysmp.core.Sched;
import dev.authoritysmp.core.Vars;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.File;

/**
 * Shrine trials were scrapped. This only tidies up after them: their arenas' datapack goes, any meadow a trial left
 * in the Spirit World is put back, leftover trial creatures are removed, and anyone still stuck in an old arena world
 * is sent home.
 */
public final class TrialCleanup implements Listener {

    public static void enable() {
        AuthorityPlugin pl = AuthorityPlugin.get();
        File pack = new File(Bukkit.getWorldContainer(), Bukkit.getWorlds().get(0).getName() + "/datapacks/authority_trials");
        if (pack.exists()) {
            try (java.util.stream.Stream<java.nio.file.Path> w = java.nio.file.Files.walk(pack.toPath())) {
                for (java.nio.file.Path q : w.sorted(java.util.Comparator.reverseOrder()).toList()) java.nio.file.Files.deleteIfExists(q);
            } catch (Exception e) {
                pl.getLogger().warning("couldn't remove the old trial arenas' datapack: " + e);
            }
        }
        Sched.later(60, () -> {
            TrialBloom.recover();
            for (World w : Bukkit.getWorlds()) for (Entity e : w.getEntities())
                if (e.getScoreboardTags().contains("authority_trial") || e.getScoreboardTags().contains("authority_rig")) e.remove();
        });
    }

    static boolean oldArena(World w) { return w != null && w.getName().contains("trial_"); }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Sched.later(5, () -> {
            if (!p.isOnline() || !oldArena(p.getWorld())) return;
            Object ret = Vars.get("trial.return::" + D.u(p));
            Location home = ret instanceof Location l && l.getWorld() != null ? l : Bukkit.getWorlds().get(0).getSpawnLocation();
            p.teleport(home);
            Vars.delete("trial.return::" + D.u(p));
        });
    }
}
