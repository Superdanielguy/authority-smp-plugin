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
        // first start after leaving Skript: read the export of migration/authorityExport.sk
        if (dev.authoritysmp.core.Migrate.run(null) > 0) Vars.save(varsFile());
        // save every 5 minutes, like Skript's default
        getServer().getScheduler().runTaskTimer(this, () -> Vars.save(varsFile()), 6000, 6000);
        dev.authoritysmp.core.ModNet.enable(this);
        dev.authoritysmp.core.SkillTree.enable(this);
        Core.enable(this);
        dev.authoritysmp.core.DeepCleanup.run(this);
        dev.authoritysmp.auth.Scythe.init();
        dev.authoritysmp.auth.Shrine.enable();
        dev.authoritysmp.auth.TrialCleanup.enable();
        dev.authoritysmp.auth.Heat.enable();
        dev.authoritysmp.auth.Corruption.enable();
        var pm = getServer().getPluginManager();
        pm.registerEvents(new Core(), this);
        for (org.bukkit.event.Listener l : new org.bukkit.event.Listener[]{
                new dev.authoritysmp.auth.Wrath(), new dev.authoritysmp.auth.WrathUlt(), new dev.authoritysmp.auth.Heat(),
                new dev.authoritysmp.auth.Sky(), new dev.authoritysmp.auth.Life(), new dev.authoritysmp.auth.Corruption(),
                new dev.authoritysmp.auth.Scythe(), new dev.authoritysmp.auth.Shrine(), new dev.authoritysmp.auth.WrathMenu(), new dev.authoritysmp.auth.HeatMenu(),
                new dev.authoritysmp.auth.SkyUlt(), new dev.authoritysmp.auth.SkyMenu(),
                new dev.authoritysmp.auth.LifeBriar(), new dev.authoritysmp.auth.LifeMenu(),
                new dev.authoritysmp.auth.CorruptionMenu(), new dev.authoritysmp.auth.CorruptionPaths(), new dev.authoritysmp.auth.LifeSnare(), new dev.authoritysmp.core.UltCharge(), new Recipes(), new Admin(), new dev.authoritysmp.auth.ShrineAdmin(), new dev.authoritysmp.auth.InvertedWorld(), new dev.authoritysmp.auth.AbsoluteZero(), new dev.authoritysmp.auth.TrialCleanup()}) pm.registerEvents(l, this);
        dev.authoritysmp.auth.CorruptionPaths.enable();
        dev.authoritysmp.auth.LifeSnare.enable();
        dev.authoritysmp.core.UltCharge.start();
        dev.authoritysmp.core.Updater.enable(this);
        dev.authoritysmp.core.WorldRestore.enable(this);
        dev.authoritysmp.core.RealmCleanup.enable(this);
        getLogger().info("AuthoritySMP enabled");
        if (dev.authoritysmp.gen.UnstableWorld.active) {
            dev.authoritysmp.gen.UgHooks.enable(this);
            dev.authoritysmp.gen.UgGameplay.enable(this);
        }
        if (dev.authoritysmp.gen.UgTest.on()) getServer().getScheduler().runTaskLater(this, () -> dev.authoritysmp.gen.UgTest.run(this), 40);
    }

    @Override
    public void onLoad() {
        saveDefaultConfig();
        // the types are always registered, so a world made with Unstable Generation still loads with it switched off
        dev.authoritysmp.gen.UnstableWorld.preload(this, dev.authoritysmp.gen.UgTest.on() || dev.authoritysmp.gen.UnstableWorld.enabled(this));
        dev.authoritysmp.core.RealmCleanup.preload(this);
    }

    @Override
    public void onDisable() {
        Core.disable();
        dev.authoritysmp.auth.Wrath.unload();
        dev.authoritysmp.auth.Corruption.disable();
        dev.authoritysmp.auth.CorruptionPaths.disable();
        Vars.save(varsFile());
    }

    /** this plugin's jar (the updater drops new builds into the update folder under the same name) */
    public java.io.File jarFile() { return getFile(); }
}
