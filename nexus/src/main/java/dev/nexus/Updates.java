package dev.nexus;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** Keeps Nexus and every installed module on the latest build: newer jars go in plugins/update for the next restart. */
final class Updates {
    private Updates() {}

    static volatile int pending = -1;

    static synchronized String run() {
        Github.Release r = Github.latest();
        if (r.error() != null) return "&c" + r.error();
        Catalog.fetch(true);
        List<String> done = new ArrayList<>();
        List<Plugin> mine = new ArrayList<>();
        mine.add(Nexus.get());
        for (Catalog.Entry e : Catalog.cached()) { Plugin p = Catalog.plugin(e); if (p != null) mine.add(p); }
        File folder = Bukkit.getUpdateFolderFile();
        folder.mkdirs();
        for (Plugin p : mine) {
            Catalog.Entry ce = entryOf(p);
            if (ce != null && !ce.version().isEmpty()) {
                // someone else's plugin: only when the catalog has a different version of it
                if (ce.version().equals(p.getPluginMeta().getVersion())) continue;
            } else if (Nexus.build(p.getPluginMeta().getVersion()) >= r.build()) continue;
            String jar = p == Nexus.get() ? "Nexus.jar" : jarOf(p);
            String url = jar == null ? null : r.assets().get(jar);
            if (url == null) continue;
            File cur = Nexus.fileOf(p);
            File out = new File(folder, cur != null ? cur.getName() : jar), tmp = new File(folder, out.getName() + ".part");
            try {
                if (!Github.download(url, tmp, true)) { tmp.delete(); continue; }
                Files.move(tmp.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
                done.add(p.getName());
            } catch (Exception ignored) {}
        }
        if (done.isEmpty()) return pending == r.build() ? "&eBuild " + r.build() + " is downloaded already: &frestart the server&e." : "&aEverything is up to date &7(build " + r.build() + ").";
        pending = r.build();
        String msg = "&eBuild " + r.build() + " downloaded for &f" + String.join(", ", done) + "&e: &frestart the server &eto update.";
        Bukkit.getScheduler().runTask(Nexus.get(), () -> { for (Player p : Bukkit.getOnlinePlayers()) if (p.isOp()) Nexus.send(p, msg); });
        return msg;
    }

    static Catalog.Entry entryOf(Plugin p) {
        if (p == Nexus.get()) return null;
        for (Catalog.Entry e : Catalog.cached()) if (e.plugin().equalsIgnoreCase(p.getName())) return e;
        return null;
    }

    static String jarOf(Plugin p) {
        for (Catalog.Entry e : Catalog.cached()) if (e.plugin().equalsIgnoreCase(p.getName())) return e.jar();
        return null;
    }
}
