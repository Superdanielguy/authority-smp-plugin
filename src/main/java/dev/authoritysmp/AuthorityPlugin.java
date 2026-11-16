package dev.authoritysmp;

import dev.authoritysmp.core.Vars;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class AuthorityPlugin extends JavaPlugin {
    private static AuthorityPlugin instance;

    public static AuthorityPlugin get() { return instance; }

    private File varsFile() { return new File(getDataFolder(), "variables.yml"); }

    @Override
    public void onEnable() {
        instance = this;
        getDataFolder().mkdirs();
        Vars.load(varsFile());
        // save every 5 minutes, like Skript's default
        getServer().getScheduler().runTaskTimer(this, () -> Vars.save(varsFile()), 6000, 6000);
        getLogger().info("AuthoritySMP enabled");
    }

    @Override
    public void onDisable() {
        Vars.save(varsFile());
    }
}
