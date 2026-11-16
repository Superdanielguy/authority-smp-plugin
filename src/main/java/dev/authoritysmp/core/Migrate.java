package dev.authoritysmp.core;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;

/** Reads the file written by migration/authorityExport.sk (plugins/Skript/logs/authority-export.log). */
public final class Migrate {
    private Migrate() {}

    public static File exportFile() {
        return new File(Bukkit.getWorldContainer(), "plugins/Skript/logs/authority-export.log");
    }

    /** imports the export once (it is renamed afterwards); returns how many variables were set, -1 if there is no file */
    public static int run(CommandSender to) {
        File f = exportFile();
        if (!f.exists()) return -1;
        int n = 0;
        try {
            List<String> lines = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
            for (String raw : lines) {
                int b = raw.indexOf("] ");
                String line = b >= 0 && raw.startsWith("[") ? raw.substring(b + 2) : raw;
                String[] p = line.split("\\|");
                if (p.length < 3) continue;
                String name = p[1];
                try {
                    switch (p[0]) {
                        case "n" -> { Vars.set(name, Double.parseDouble(p[2].replace(",", ""))); n++; }
                        case "s" -> { Vars.set(name, line.substring(line.indexOf('|', 2) + 1)); n++; }
                        case "b" -> { Vars.set(name, Boolean.parseBoolean(p[2])); n++; }
                        case "p" -> { Vars.set(name, Bukkit.getOfflinePlayer(UUID.fromString(p[2].trim()))); n++; }
                        case "l" -> {
                            World w = Bukkit.getWorld(p[2]);
                            if (w != null && p.length >= 6) {
                                Vars.set(name, new Location(w, Double.parseDouble(p[3]), Double.parseDouble(p[4]), Double.parseDouble(p[5])));
                                n++;
                            }
                        }
                        default -> {}
                    }
                } catch (Exception ignored) {}
            }
            File done = new File(f.getParentFile(), "authority-export.imported.log");
            if (done.exists()) done.delete();
            if (!f.renameTo(done)) f.delete();
        } catch (Exception e) {
            Bukkit.getLogger().severe("[AuthoritySMP] could not read the Skript export: " + e);
            return 0;
        }
        String msg = "&a[AuthoritySMP] Imported " + n + " variables from the Skript export.";
        if (to != null) Txt.send(to, msg);
        Bukkit.getLogger().info("[AuthoritySMP] Imported " + n + " variables from the Skript export.");
        return n;
    }
}
