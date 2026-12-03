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
            {"decay_farlands", 12801000, 0}, {"warped_band", 0, 12630000}, {"badlands_band", 0, 12610000}, {"furtherlands", 0, -17560000}, {"nether_underworld", 0, 0, "nether"}, {"spokelands_flowerfield", 0, 12553000}, {"chunklands_decor", 12660000, 0}, {"farlands_edge", 12550821, 0}, {"farlands_negative", -12550821, 0}};

    public static void run(AuthorityPlugin pl) {
        File dir = new File(pl.getDataFolder(), "ugtest");
        dir.mkdirs();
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
                World w = s.length > 3 ? Bukkit.getWorlds().stream().filter(x -> x.getEnvironment() == World.Environment.NETHER).findFirst().orElse(null) : Bukkit.getWorlds().get(0);
                if (w == null) { pl.getLogger().warning("UGTEST no world for " + name); next(); return; }
                int cx = (Integer) s[1], cz = (Integer) s[2];
                List<CompletableFuture<?>> fs = new ArrayList<>();
                for (int x = (cx - half) >> 4; x <= (cx + half) >> 4; x++)
                    for (int z = (cz - half) >> 4; z <= (cz + half) >> 4; z++) fs.add(w.getChunkAtAsync(x, z, true));
                long t0 = System.currentTimeMillis();
                CompletableFuture.allOf(fs.toArray(new CompletableFuture[0])).whenComplete((v, err) -> Bukkit.getScheduler().runTask(pl, () -> {
                    if (err != null) pl.getLogger().warning("UGTEST " + name + " failed: " + err);
                    try { if (w.getEnvironment() == World.Environment.NETHER) slice(w, name, cx, cz, half, dir); else draw(w, name, cx, cz, half, dir); } catch (Throwable t) { pl.getLogger().warning("UGTEST draw " + name + ": " + t); }
                    pl.getLogger().info("UGTEST " + name + " " + (System.currentTimeMillis() - t0) + "ms");
                    next();
                }));
            }
        }.next();
    }

    /** a side view (x across, y down from 200 to the bottom) for the nether */
    static void slice(World w, String name, int cx, int cz, int half, File dir) throws Exception {
        int n = half * 2, top = 200, bot = w.getMinHeight();
        BufferedImage img = new BufferedImage(n, top - bot, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < n; x++) for (int y = bot; y < top; y++) {
            Block b = w.getBlockAt(cx - half + x, y, cz);
            int rgb = b.getType().isAir() ? 0x101018 : b.getBlockData().getMapColor().asRGB();
            img.setRGB(x, top - 1 - y, rgb);
        }
        ImageIO.write(img, "png", new File(dir, name + ".png"));
        StringBuilder log = new StringBuilder(name).append(" world ").append(w.getMinHeight()).append("..").append(w.getMaxHeight());
        for (int y : new int[]{-510, -400, -300, -200, -150, -100, -60, 10, 64, 120}) log.append(" y").append(y).append("=").append(w.getBlockAt(cx, y, cz).getType());
        log.append(" biome-100 ").append(w.getBiome(cx, -100, cz).getKey()).append(" biome64 ").append(w.getBiome(cx, 64, cz).getKey()).append('\n');
        java.nio.file.Files.writeString(new File(dir, "summary.txt").toPath(), log, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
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
