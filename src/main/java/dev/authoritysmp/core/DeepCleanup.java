package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import org.bukkit.Bukkit;

import java.io.File;

/**
 * Removes what the deep caves update installed (it was taken out again): the datapack in the save's datapacks folder,
 * the AuthorityDeep generator plugin, and its line in bukkit.yml. Does nothing once they're gone.
 */
public final class DeepCleanup {
    private DeepCleanup() {}

    public static void run(AuthorityPlugin pl) {
        boolean changed = false;
        try {
            File f = Bukkit.getWorlds().get(0).getWorldFolder().getAbsoluteFile();
            File root = f;
            for (File d = f; d != null; d = d.getParentFile()) if (new File(d, "level.dat").exists()) { root = d; break; }
            for (File dir : new File[] {new File(root, "datapacks/authority_depths"), new File(f, "datapacks/authority_depths")})
                if (dir.exists()) { delete(dir); changed = true; }
            File plugins = pl.getDataFolder().getParentFile();
            for (File jar : new File[] {new File(plugins, "AuthorityDeep.jar"), new File(Bukkit.getUpdateFolderFile(), "AuthorityDeep.jar")})
                if (jar.exists()) { if (!jar.delete()) jar.deleteOnExit(); changed = true; }
            File yml = new File("bukkit.yml");
            if (yml.exists()) {
                var cfg = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(yml);
                String key = "worlds." + Bukkit.getWorlds().get(0).getName() + ".generator";
                if ("AuthorityDeep".equals(cfg.getString(key))) {
                    cfg.set(key, null);
                    if (cfg.getConfigurationSection("worlds." + Bukkit.getWorlds().get(0).getName()) != null
                            && cfg.getConfigurationSection("worlds." + Bukkit.getWorlds().get(0).getName()).getKeys(false).isEmpty())
                        cfg.set("worlds." + Bukkit.getWorlds().get(0).getName(), null);
                    cfg.save(yml);
                    changed = true;
                }
            }
        } catch (Exception ex) {
            pl.getLogger().warning("couldn't remove the deep caves files: " + ex);
        }
        if (changed) pl.getLogger().warning("Removed the deep caves (datapack, AuthorityDeep, bukkit.yml generator): restart the server once more.");
    }

    static void delete(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) delete(k);
        f.delete();
    }
}
