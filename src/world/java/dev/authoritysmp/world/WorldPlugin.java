package dev.authoritysmp.world;

import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * AuthorityWorld: the world generator for the Six-Faced World (Mushoku Tensei) (set in bukkit.yml by AuthoritySMP's /rezeroworld).
 * It has to load before the worlds do, so it's its own small plugin.
 */
public final class WorldPlugin extends JavaPlugin {
    RzMap map;

    @Override
    public void onLoad() {
        wipeIfAsked();
        try {
            map = new RzMap();
            getLogger().info("Re:Zero map loaded: " + map.w + "x" + map.h + " cells of " + String.format("%.2f", map.cell) + " blocks");
        } catch (Exception e) {
            getLogger().severe("couldn't load the Re:Zero map: " + e);
        }
    }

    /** /rezeroworld reset leaves a note; before the worlds load, the old terrain (every dimension's region, entity and
     *  POI files) is deleted so it all generates fresh. Players, the world's settings and data files are kept. */
    void wipeIfAsked() {
        java.io.File server = getDataFolder().getAbsoluteFile().getParentFile().getParentFile();
        java.io.File world = new java.io.File(server, "rezero_world");
        java.io.File note = new java.io.File(world, "authority_regenerate.txt");
        if (!note.exists()) return;
        int[] n = {0};
        try (java.util.stream.Stream<java.nio.file.Path> walk = java.nio.file.Files.walk(world.toPath())) {
            for (java.nio.file.Path d : walk.filter(java.nio.file.Files::isDirectory)
                    .filter(d -> { String f = d.getFileName().toString(); return f.equals("region") || f.equals("entities") || f.equals("poi"); }).toList()) {
                try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(d)) {
                    for (java.nio.file.Path f : files.sorted(java.util.Comparator.reverseOrder()).toList()) { java.nio.file.Files.deleteIfExists(f); n[0]++; }
                }
            }
            java.nio.file.Files.deleteIfExists(note.toPath());
            getLogger().warning("Re:Zero world reset: deleted " + n[0] + " terrain files, the world will generate fresh");
        } catch (Exception e) {
            getLogger().severe("couldn't reset the Re:Zero world: " + e);
        }
    }

    @Override
    public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
        if (map == null) onLoad();
        return map == null ? null : new RzGenerator(map);
    }
}
