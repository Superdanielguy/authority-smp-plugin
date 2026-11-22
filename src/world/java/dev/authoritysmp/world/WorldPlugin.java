package dev.authoritysmp.world;

import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * AuthorityWorld: the world generator for the Re:Zero continent (set in bukkit.yml by AuthoritySMP's /rezeroworld).
 * It has to load before the worlds do, so it's its own small plugin.
 */
public final class WorldPlugin extends JavaPlugin {
    RzMap map;

    @Override
    public void onLoad() {
        try {
            map = new RzMap();
            getLogger().info("Re:Zero map loaded: " + map.w + "x" + map.h + " cells of " + String.format("%.2f", map.cell) + " blocks");
        } catch (Exception e) {
            getLogger().severe("couldn't load the Re:Zero map: " + e);
        }
    }

    @Override
    public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
        if (map == null) onLoad();
        return map == null ? null : new RzGenerator(map);
    }
}
