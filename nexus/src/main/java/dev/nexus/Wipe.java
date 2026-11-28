package dev.nexus;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.nio.file.Files;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Wiping a module's data: its folder in plugins/ is deleted when the server stops (after the module has saved and
 * shut down, so it can't write it back), and it starts fresh on the next start. Nexus's own settings (the token) stay.
 */
final class Wipe {
    private Wipe() {}

    static File file() { return new File(Nexus.get().getDataFolder(), "wipe.txt"); }

    static Set<String> pending() {
        Set<String> out = new LinkedHashSet<>();
        try { if (file().exists()) for (String l : Files.readAllLines(file().toPath())) if (!l.isBlank()) out.add(l.trim()); } catch (Exception ignored) {}
        return out;
    }

    static String schedule(String id) {
        Set<String> names = pending();
        if (id.equalsIgnoreCase("all")) {
            for (Nexus.Module m : Nexus.MODULES.values()) if (m.plugin() != Nexus.get()) names.add(m.plugin().getName());
            for (Catalog.Entry e : Catalog.cached()) if (Catalog.plugin(e) != null) names.add(e.plugin());
        } else {
            Plugin p = null;
            Nexus.Module m = Nexus.MODULES.get(id.toLowerCase());
            if (m != null) p = m.plugin();
            Catalog.Entry e = Catalog.find(id);
            if (p == null && e != null) p = Catalog.plugin(e);
            if (p == null) p = Bukkit.getPluginManager().getPlugin(id);
            if (p == null || p == Nexus.get()) return "&cThere's no installed module called &f" + id + "&c.";
            names.add(p.getName());
        }
        if (names.isEmpty()) return "&cNothing to wipe.";
        try {
            file().getParentFile().mkdirs();
            Files.write(file().toPath(), names);
        } catch (Exception e) {
            return "&cCouldn't save the wipe: " + e.getMessage();
        }
        return "&e" + String.join(", ", names) + "&e's data will be wiped when the server stops: &frestart the server &eto start fresh. &8(/nexus unwipe to cancel)";
    }

    static void cancel() { file().delete(); }

    static void perform(Nexus n) {
        Set<String> names = pending();
        if (names.isEmpty()) return;
        File plugins = n.getDataFolder().getParentFile();
        for (String name : names) {
            File dir = new File(plugins, name);
            if (dir.equals(n.getDataFolder())) continue;
            try {
                Nexus.deleteTree(dir);
                n.getLogger().info("Wiped " + name + "'s data.");
            } catch (Exception e) {
                n.getLogger().warning("couldn't wipe " + name + "'s data: " + e);
            }
        }
        cancel();
    }
}
