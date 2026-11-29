package dev.nexus;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * What can be installed: catalog.json in the latest release, one entry per module (its id, name, the plugin's name,
 * its jar there, an icon and a line about it).
 */
final class Catalog {
    private Catalog() {}

    /** `version`: set for a plugin that isn't built here (someone else's, its jar kept in the repo): it's only
     *  updated when the catalog lists a different version, instead of by build number */
    record Entry(String id, String name, String plugin, String jar, String icon, String description, String version) {}

    static volatile List<Entry> cache = new ArrayList<>();
    static volatile int cacheBuild;
    static volatile long cacheAt;
    static volatile String error;

    static List<Entry> cached() { return cache; }

    /** fetches the catalog (at most once a minute unless forced); call off the main thread */
    static synchronized List<Entry> fetch(boolean force) {
        if (!force && System.currentTimeMillis() - cacheAt < 60_000 && !cache.isEmpty()) return cache;
        Github.Release r = Github.latest();
        if (r.error() != null) { error = r.error(); return cache; }
        String url = r.assets().get("catalog.json");
        if (url == null) { error = "the latest build has no catalog.json"; return cache; }
        try {
            String text = Github.text(url);
            if (text == null) { error = "couldn't download catalog.json"; return cache; }
            List<Entry> out = new ArrayList<>();
            JsonElement root = JsonParser.parseString(text);
            JsonArray arr = root.isJsonArray() ? root.getAsJsonArray() : root.getAsJsonObject().getAsJsonArray("modules");
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                out.add(new Entry(s(o, "id"), s(o, "name"), s(o, "plugin"), s(o, "jar"), s(o, "icon"), s(o, "description"), s(o, "version")));
            }
            cache = out;
            cacheBuild = r.build();
            cacheAt = System.currentTimeMillis();
            error = null;
        } catch (Exception e) {
            error = "catalog.json couldn't be read: " + e.getMessage();
        }
        return cache;
    }

    static String s(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : ""; }

    static Entry find(String id) {
        for (Entry e : cache) if (e.id().equalsIgnoreCase(id) || e.name().equalsIgnoreCase(id) || e.plugin().equalsIgnoreCase(id)) return e;
        return null;
    }

    static Plugin plugin(Entry e) { return Bukkit.getPluginManager().getPlugin(e.plugin()); }

    static File pluginsDir() { return Nexus.get().getDataFolder().getParentFile(); }

    /** the jar that's waiting to be loaded at the next start (downloaded, not yet running) */
    static boolean waiting(Entry e) { return plugin(e) == null && new File(pluginsDir(), e.jar()).exists(); }

    /** removed while running: it stops at the next restart */
    static boolean leaving(Entry e) {
        Plugin p = plugin(e);
        if (p == null) return false;
        File f = Nexus.fileOf(p);
        return f != null && !f.exists();
    }

    /** downloads a module into the plugins folder (it starts at the next restart) */
    static String install(String id) {
        fetch(false);
        Entry e = find(id);
        if (e == null) return "&cThere's no module called &f" + id + "&c" + (error == null ? "." : " &8(" + error + ")");
        if (plugin(e) != null && !leaving(e)) return "&e" + e.name() + " &7is installed already.";
        Github.Release r = Github.latest();
        if (r.error() != null) return "&c" + r.error();
        String url = r.assets().get(e.jar());
        if (url == null) return "&cBuild " + r.build() + " has no " + e.jar() + ".";
        try {
            File out = new File(pluginsDir(), e.jar()), tmp = new File(pluginsDir(), e.jar() + ".part");
            if (!Github.download(url, tmp, true)) { tmp.delete(); return "&cDownloading " + e.name() + " failed."; }
            Files.move(tmp.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return "&a" + e.name() + " installed &7(build " + r.build() + ")&a: &frestart the server &ato start it.";
        } catch (Exception ex) {
            return "&cCouldn't install " + e.name() + ": " + ex.getMessage();
        }
    }

    /** takes a module's jar out of the plugins folder (it keeps running until the restart; its data stays) */
    static String uninstall(String id) {
        Entry e = find(id);
        Plugin p = e == null ? Bukkit.getPluginManager().getPlugin(id) : plugin(e);
        if (p == null && e != null && waiting(e)) {
            new File(pluginsDir(), e.jar()).delete();
            return "&7" + e.name() + " won't be installed after all.";
        }
        if (p == null || p == Nexus.get()) return "&cThat module isn't installed.";
        File f = Nexus.fileOf(p);
        if (f == null || !f.delete()) return "&cCouldn't remove " + p.getName() + "'s jar.";
        new File(Bukkit.getUpdateFolderFile(), f.getName()).delete();
        return "&7" + p.getName() + " &7is uninstalled: it stops when the server &frestarts&7. &8(Its data stays: /nexus wipe to remove it.)";
    }
}
