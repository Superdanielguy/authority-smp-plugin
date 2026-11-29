package dev.nexus;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Supplier;

/**
 * Nexus: the base the server's modules run on. Modules (Authority SMP and whatever comes next) are installed from its
 * menu (/nexus), kept up to date from the repo's releases, and can have their data wiped. Each module can carry the
 * client half of itself (a Fabric mod); the Nexus mod on the player's side says what it has when they join, and gets
 * sent whatever it's missing or is out of date.
 */
public final class Nexus extends JavaPlugin {

    static Nexus instance;

    public static Nexus get() { return instance; }

    // ------------------------------------------------------------------ the module API

    /** a module's client mod: the jar, its build, the version of its sources, and the file name to save it under */
    public record ClientJar(byte[] jar, int build, String src, String fileName) {}

    /** a module running on this server */
    public record Module(String id, String name, Plugin plugin, Supplier<ClientJar> client) {}

    static final Map<String, Module> MODULES = new LinkedHashMap<>();

    /**
     * Called by a module as it enables. `client` gives its Fabric mod (or null if it has none); players are sent it
     * when they join with an older one, or without it.
     */
    public static void register(Plugin plugin, String id, String name, Supplier<ClientJar> client) {
        // read once: the jar on disk only changes at a restart
        Supplier<ClientJar> once = client == null ? null : new Supplier<>() {
            boolean done;
            ClientJar v;
            public synchronized ClientJar get() { if (!done) { v = client.get(); done = true; } return v; }
        };
        MODULES.put(id, new Module(id, name, plugin, once));
        if (instance != null) instance.getLogger().info("Module " + name + " (" + id + ") registered.");
    }

    /** reads a client jar out of a plugin's own jar (CI puts it in as <dir>/<file>.jar with build.txt and src.txt) */
    public static ClientJar resourceJar(Class<?> from, String dir, String jarName, String fileStem) {
        try (var in = from.getResourceAsStream("/" + dir + "/" + jarName); var bn = from.getResourceAsStream("/" + dir + "/build.txt");
             var sr = from.getResourceAsStream("/" + dir + "/src.txt")) {
            if (in == null || bn == null) return null;
            byte[] jar = in.readAllBytes();
            int build = Integer.parseInt(new String(bn.readAllBytes()).trim());
            String src = sr == null ? "" : new String(sr.readAllBytes()).trim();
            return new ClientJar(jar, build, src, fileStem + "-1.0." + build + ".jar");
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ enable / disable

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        migrateToken();
        // the repo was renamed from authority-smp-plugin to nexus
        if (Github.OLD_REPO.equalsIgnoreCase(getConfig().getString("github.repo", ""))) { getConfig().set("github.repo", Github.REPO); saveConfig(); }
        ClientSync.enable(this);
        Bukkit.getPluginManager().registerEvents(new Menu(), this);
        // Nexus's own client half: the Nexus mod
        register(this, "nexus", "Nexus", () -> resourceJar(Nexus.class, "nexusmod", "NexusMod.jar", "NexusMod"));
        // plugins that don't know about Nexus, whose client mod Nexus carries for them (once every plugin is enabled)
        Bukkit.getScheduler().runTask(this, this::registerExternal);
        command("nexus", List.of("modules", "nx"), this::onCommand, this::tab);
        if (getConfig().getBoolean("auto-update.enabled", true)) {
            long every = Math.max(5, getConfig().getLong("auto-update.check-minutes", 30)) * 60 * 20;
            Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> getLogger().info("auto-update: " + plain(Updates.run())), 20 * 40, every);
        }
    }

    @Override
    public void onDisable() {
        // Nexus goes last (every module depends on it), so modules have saved their data before it's wiped
        Wipe.perform(this);
    }

    /**
     * clients.txt lists other people's plugins Nexus carries a client mod for: "id|name|plugin|file stem" per line,
     * the mod in clients/<id>/<stem>.jar (with build.txt and src.txt, put there by CI)
     */
    void registerExternal() {
        try (var in = Nexus.class.getResourceAsStream("/clients.txt")) {
            if (in == null) return;
            for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
                String[] f = line.trim().split("\\|");
                if (f.length < 4 || line.startsWith("#") || MODULES.containsKey(f[0])) continue;
                Plugin p = Bukkit.getPluginManager().getPlugin(f[2]);
                if (p == null || !p.isEnabled()) continue;
                String id = f[0], stem = f[3];
                register(p, id, f[1], () -> resourceJar(Nexus.class, "clients/" + id, stem + ".jar", stem));
            }
        } catch (Exception e) {
            getLogger().warning("couldn't read clients.txt: " + e);
        }
    }

    /** the first time: the GitHub token AuthoritySMP already had */
    void migrateToken() {
        String t = getConfig().getString("github.token", "");
        if (t != null && !t.isBlank()) return;
        File old = new File(getDataFolder().getParentFile(), "AuthoritySMP/config.yml");
        if (!old.exists()) return;
        String tok = YamlConfiguration.loadConfiguration(old).getString("auto-update.token", "");
        if (tok == null || tok.isBlank()) return;
        getConfig().set("github.token", tok);
        String repo = YamlConfiguration.loadConfiguration(old).getString("auto-update.repo", "");
        if (repo != null && !repo.isBlank()) getConfig().set("github.repo", repo);
        saveConfig();
        getLogger().info("Took the GitHub token over from AuthoritySMP's config.");
    }

    // ------------------------------------------------------------------ helpers

    static final LegacyComponentSerializer AMP = LegacyComponentSerializer.legacyAmpersand();

    static Component c(String s) { return AMP.deserialize(s).decoration(TextDecoration.ITALIC, false); }

    static String plain(String s) { return s.replaceAll("&[0-9a-fk-or]", ""); }

    static void send(CommandSender s, String msg) { s.sendMessage(c(msg)); }

    static int build(String version) {
        var m = java.util.regex.Pattern.compile("(\\d+)$").matcher(version == null ? "" : version);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    /** a plugin's jar file */
    static File fileOf(Plugin p) {
        try {
            var m = JavaPlugin.class.getDeclaredMethod("getFile");
            m.setAccessible(true);
            return (File) m.invoke(p);
        } catch (Exception e) {
            return null;
        }
    }

    void command(String name, List<String> aliases, java.util.function.BiConsumer<CommandSender, String[]> run,
                 java.util.function.BiFunction<CommandSender, String[], Collection<String>> tab) {
        registerCommand(name, "Nexus", aliases, new BasicCommand() {
            @Override public void execute(CommandSourceStack src, String[] args) {
                CommandSender s = src.getExecutor() instanceof Player p ? p : src.getSender();
                if (!(src.getSender().isOp() || !(src.getSender() instanceof Player))) { send(src.getSender(), "&cOnly operators can use Nexus."); return; }
                try { run.accept(s, args); } catch (Throwable t) { getLogger().log(java.util.logging.Level.WARNING, "error in /" + name, t); }
            }
            @Override public Collection<String> suggest(CommandSourceStack src, String[] args) {
                if (!src.getSender().isOp() && src.getSender() instanceof Player) return List.of();
                return tab.apply(src.getSender(), args);
            }
        });
    }

    void onCommand(CommandSender s, String[] a) {
        String sub = a.length == 0 ? "" : a[0].toLowerCase();
        switch (sub) {
            case "" -> {
                if (s instanceof Player p) Menu.open(p);
                else send(s, "&7/nexus update | install <module> | uninstall <module> | wipe <module|all> confirm | list");
            }
            case "update" -> async(s, Updates::run);
            case "list" -> {
                send(s, "&bNexus &7build " + build(getPluginMeta().getVersion()) + " &8· &7modules:");
                for (Module m : MODULES.values()) {
                    if (m.id.equals("nexus")) continue;
                    send(s, " &f" + m.name + " &8(" + m.id + ") &7build " + build(m.plugin.getPluginMeta().getVersion()));
                }
            }
            case "install" -> { if (a.length < 2) send(s, "&c/nexus install <module>"); else async(s, () -> Catalog.install(a[1])); }
            case "uninstall" -> { if (a.length < 2) send(s, "&c/nexus uninstall <module>"); else send(s, Catalog.uninstall(a[1])); }
            case "wipe" -> {
                if (a.length < 2) { send(s, "&c/nexus wipe <module|all> confirm &7(deletes that module's data when the server next stops)"); return; }
                if (a.length < 3 || !a[2].equalsIgnoreCase("confirm")) {
                    send(s, "&eThis deletes &f" + (a[1].equalsIgnoreCase("all") ? "every module's" : a[1] + "'s") + " &edata (settings, saved progress) when the server stops.");
                    send(s, "&7Type &f/nexus wipe " + a[1] + " confirm &7to do it.");
                    return;
                }
                send(s, Wipe.schedule(a[1]));
            }
            case "unwipe" -> { Wipe.cancel(); send(s, "&aNo data will be wiped."); }
            default -> send(s, "&7/nexus &8(menu) &7| update | install <module> | uninstall <module> | wipe <module|all> confirm | unwipe | list");
        }
    }

    Collection<String> tab(CommandSender s, String[] a) {
        if (a.length <= 1) return opts(a.length == 0 ? "" : a[0], "update", "install", "uninstall", "wipe", "unwipe", "list");
        if (a.length == 2 && (a[0].equalsIgnoreCase("install") || a[0].equalsIgnoreCase("uninstall") || a[0].equalsIgnoreCase("wipe"))) {
            List<String> ids = new ArrayList<>();
            for (Catalog.Entry e : Catalog.cached()) ids.add(e.id());
            for (String id : MODULES.keySet()) if (!id.equals("nexus") && !ids.contains(id)) ids.add(id);
            if (a[0].equalsIgnoreCase("wipe")) ids.add("all");
            return opts(a[1], ids.toArray(new String[0]));
        }
        if (a.length == 3 && a[0].equalsIgnoreCase("wipe")) return opts(a[2], "confirm");
        return List.of();
    }

    static List<String> opts(String typed, String... o) {
        List<String> out = new ArrayList<>();
        for (String x : o) if (x.toLowerCase().startsWith(typed.toLowerCase())) out.add(x);
        return out;
    }

    void async(CommandSender s, Supplier<String> job) {
        send(s, "&7Working on it...");
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            String r = job.get();
            Bukkit.getScheduler().runTask(this, () -> send(s, r));
        });
    }

    static void deleteTree(File f) throws Exception {
        if (!f.exists()) return;
        try (var w = Files.walk(f.toPath())) {
            for (var q : w.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(q);
        }
    }
}
