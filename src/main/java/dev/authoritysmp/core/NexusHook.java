package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import org.bukkit.Bukkit;

/**
 * Authority as a Nexus module. Nexus (the base plugin) is what checks players' mods and sends them the right
 * Authority mod build, and what installs / updates / wipes this plugin from its /nexus menu.
 *
 * Nexus's classes are only touched in {@link Real}, which is only loaded when Nexus is running, so this plugin
 * still starts fine without it (then it fetches Nexus by itself, see {@link Updater#ensureNexus}).
 */
public final class NexusHook {
    private NexusHook() {}

    public static boolean present() { return Bukkit.getPluginManager().isPluginEnabled("Nexus"); }

    public static void enable(AuthorityPlugin pl) {
        if (present()) {
            try { Real.register(pl); }
            catch (Throwable t) { pl.getLogger().warning("Couldn't register with Nexus: " + t); }
            return;
        }
        // the first start of this build on a server without Nexus yet: get it, it takes over on the next restart
        Bukkit.getScheduler().runTaskLaterAsynchronously(pl, () -> pl.getLogger().info(Txt.plain(Txt.c(Updater.ensureNexus(pl)))), 20 * 5);
    }

    static final class Real {
        static void register(AuthorityPlugin pl) {
            dev.nexus.Nexus.register(pl, "authority", "Authority SMP",
                    () -> dev.nexus.Nexus.resourceJar(AuthorityPlugin.class, "modjar", "AuthorityMod.jar", "AuthorityMod"));
        }
    }
}
