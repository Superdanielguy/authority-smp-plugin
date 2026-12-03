package dev.authoritysmp.gen;

import dev.authoritysmp.AuthorityPlugin;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.World;
import org.bukkit.block.Block;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Test mode for the build system (-Dauthority.ugtest=1): generates a patch of the overworld at a few places, draws a
 * top-down map of each (block colours, shaded by height) to plugins/AuthoritySMP/ugtest/, and shuts the server down.
 */
public final class UgTest {
    private UgTest() {}

    public static boolean on() { return System.getProperty("authority.ugtest") != null; }

    /** name, centre x, centre z */
    static final Object[][] SPOTS = {
            {"spawn", 0, 0}, {"amplified_70k", 70000, 0}, {"great_sea_beach_-250k", -250600, 0}, {"great_sea_-400k", -400000, 0},
            {"flowerfield", 0, 12553000}, {"wartsfield", 0, 12557000}, {"waveylands", 0, 12570000}, {"spokelands_bridges", 0, 12585000},
            {"spikes", 12577000, 0}, {"cherry", 12610000, 0}, {"grasshills", 12635000, 0}, {"chunklands", 12700000, 0},
            {"decay_farlands", 12801000, 0}, {"warped_band", 0, 12630000}, {"badlands_band", 0, 12610000}, {"furtherlands", 0, -17560000}};

    public static void run(AuthorityPlugin pl) {
        File dir = new File(pl.getDataFolder(), "ugtest");
        dir.mkdirs();
        World w = Bukkit.getWorlds().get(0);
        int half = Integer.getInteger("authority.ugtest.size", 96) / 2;
        List<CompletableFuture<?>> all = new ArrayList<>();
        new Object() {
            int i = 0;
            void next() {
                if (i >= SPOTS.length) {
                    pl.getLogger().info("UGTEST done");
                    Bukkit.shutdown();
                    return;
                }
                Object[] s = SPOTS[i++];
                String name = (String) s[0];
                int cx = (Integer) s[1], cz = (Integer) s[2];
                List<CompletableFuture<?>> fs = new ArrayList<>();
                for (int x = (cx - half) >> 4; x <= (cx + half) >> 4; x++)
                    for (int z = (cz - half) >> 4; z <= (cz + half) >> 4; z++) fs.add(w.getChunkAtAsync(x, z, true));
                long t0 = System.currentTimeMillis();
                CompletableFuture.allOf(fs.toArray(new CompletableFuture[0])).whenComplete((v, err) -> Bukkit.getScheduler().runTask(pl, () -> {
                    if (err != null) pl.getLogger().warning("UGTEST " + name + " failed: " + err);
                    try { draw(w, name, cx, cz, half, dir); } catch (Throwable t) { pl.getLogger().warning("UGTEST draw " + name + ": " + t); }
                    pl.getLogger().info("UGTEST " + name + " " + (System.currentTimeMillis() - t0) + "ms");
                    next();
                }));
            }
        }.next();
    }

    static void draw(World w, String name, int cx, int cz, int half, File dir) throws Exception {
        int n = half * 2;
        BufferedImage img = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
        int[][] h = new int[n][n];
        StringBuilder log = new StringBuilder();
        for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) h[x][z] = w.getHighestBlockYAt(cx - half + x, cz - half + z, HeightMap.WORLD_SURFACE);
        for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) {
            Block b = w.getBlockAt(cx - half + x, h[x][z], cz - half + z);
            int rgb = b.getBlockData().getMapColor().asRGB();
            int dh = z > 0 ? h[x][z] - h[x][z - 1] : 0;
            float shade = Math.max(0.55f, Math.min(1.25f, 1f + dh * 0.08f));
            int r = Math.min(255, (int) (((rgb >> 16) & 255) * shade)), g = Math.min(255, (int) (((rgb >> 8) & 255) * shade)), bl = Math.min(255, (int) ((rgb & 255) * shade));
            img.setRGB(x, z, (r << 16) | (g << 8) | bl);
        }
        ImageIO.write(img, "png", new File(dir, name + ".png"));
        int min = 9999, max = -9999;
        for (int[] row : h) for (int v : row) { min = Math.min(min, v); max = Math.max(max, v); }
        log.append(name).append(" heights ").append(min).append("..").append(max).append(" centre block ")
                .append(w.getBlockAt(cx, h[half][half], cz).getType()).append(" biome ").append(w.getBiome(cx, h[half][half], cz).getKey()).append('\n');
        java.nio.file.Files.writeString(new File(dir, "summary.txt").toPath(), log, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
    }
}
