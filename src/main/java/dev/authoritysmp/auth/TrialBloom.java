package dev.authoritysmp.auth;

import dev.authoritysmp.AuthorityPlugin;
import dev.authoritysmp.core.Sched;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

/**
 * A Spirit World trial's ground: round the shrine the white floor blooms into a meadow (grass, short grass, flowers)
 * in a wave rolling out from the shrine, and a ring of barrier stands at its edge (the mod draws it as white mist from
 * outside, so the meadow can't be seen). Everything it changes is remembered, on disk too, and put back as it was when
 * the trial ends, or at the next start if the server stopped in the middle.
 */
final class TrialBloom {
    static final String FILE = "trial-bloom.yml";
    static final List<TrialBloom> LIVE = new ArrayList<>();

    final World w;
    final int cx, cy, cz, r;
    /** the ground (the Spirit World's floor) and the height of the wall */
    final int ground, wallTop;
    final Material[] flowers;
    /** what each changed block was, in the order it changed */
    final LinkedHashMap<Block, BlockData> was = new LinkedHashMap<>();
    boolean restoring, done;

    TrialBloom(Location c, int r, boolean rot, boolean eclipse) {
        this.w = c.getWorld();
        this.cx = c.getBlockX();
        this.cz = c.getBlockZ();
        this.cy = c.getBlockY();
        this.r = r;
        this.ground = cy - 1;
        this.wallTop = cy + 48;
        this.flowers = rot ? new Material[]{Material.WITHER_ROSE, Material.DEAD_BUSH, Material.ALLIUM}
                : eclipse ? new Material[]{Material.POPPY, Material.ORANGE_TULIP, Material.RED_TULIP, Material.TORCHFLOWER}
                : new Material[]{Material.DANDELION, Material.POPPY, Material.CORNFLOWER, Material.OXEYE_DAISY, Material.AZURE_BLUET, Material.ALLIUM};
        LIVE.add(this);
    }

    boolean inside(Location l) { return l.getWorld() == w && Math.hypot(l.getX() - cx - 0.5, l.getZ() - cz - 0.5) <= r + 1.5; }

    void set(Block b, BlockData d) {
        if (!was.containsKey(b)) was.put(b, b.getBlockData());
        b.setBlockData(d, false);
    }

    /** the meadow spreads out from the shrine over `ticks`, the wall rising at the edge when the wave gets there */
    void bloom(int ticks) {
        Random rnd = new Random();
        BlockData grass = Material.GRASS_BLOCK.createBlockData(), barrier = Material.BARRIER.createBlockData();
        BlockData shortGrass = Material.SHORT_GRASS.createBlockData();
        BlockData tallLow = Bukkit.createBlockData("minecraft:tall_grass[half=lower]"), tallHigh = Bukkit.createBlockData("minecraft:tall_grass[half=upper]");
        // the columns, nearest first
        List<int[]> cols = new ArrayList<>();
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (x * x + z * z <= r * r) cols.add(new int[]{x, z});
        cols.sort(Comparator.comparingInt(a -> a[0] * a[0] + a[1] * a[1]));
        int per = Math.max(1, cols.size() / Math.max(1, ticks) + 1);
        int[] i = {0};
        Sched.loopWhile(1, () -> {
            if (restoring) return false;
            int n = 0;
            while (i[0] < cols.size() && n++ < per) {
                int[] c = cols.get(i[0]++);
                int x = cx + c[0], z = cz + c[1];
                Block floor = w.getBlockAt(x, ground, z);
                if (floor.getType() == Material.BARRIER || floor.getType().isAir()) set(floor, grass);
                Block top = floor.getRelative(0, 1, 0);
                if (!top.getType().isAir()) continue;
                double d = Math.sqrt(c[0] * c[0] + c[1] * c[1]);
                if (d < 13.5) continue;   // the shrine's own terrace
                double roll = rnd.nextDouble();
                if (roll < 0.24) set(top, shortGrass);
                else if (roll < 0.275 && top.getRelative(0, 1, 0).getType().isAir()) { set(top, tallLow); set(top.getRelative(0, 1, 0), tallHigh); }
                else if (roll < 0.31) set(top, flowers[rnd.nextInt(flowers.length)].createBlockData());
            }
            if (i[0] < cols.size()) return true;
            // the wall: a ring of barrier round the meadow, so nobody walks in or out
            for (int a = 0; a < 360 * 4; a++) {
                double t = Math.toRadians(a / 4.0);
                for (double rr : new double[]{r + 1, r + 2}) {
                    int x = cx + (int) Math.round(Math.cos(t) * rr), z = cz + (int) Math.round(Math.sin(t) * rr);
                    for (int y = ground + 1; y <= wallTop; y++) {
                        Block b = w.getBlockAt(x, y, z);
                        if (b.getType().isAir()) set(b, barrier);
                    }
                }
            }
            save();
            return false;
        });
    }

    /** the meadow fades back into the white, from the edge inwards */
    void restore(int ticks) {
        if (restoring) return;
        restoring = true;
        List<Map.Entry<Block, BlockData>> all = new ArrayList<>(was.entrySet());
        Collections.reverse(all);
        int per = Math.max(1, all.size() / Math.max(1, ticks) + 1);
        int[] i = {0};
        Sched.loopWhile(1, () -> {
            int n = 0;
            while (i[0] < all.size() && n++ < per) {
                var e = all.get(i[0]++);
                e.getKey().setBlockData(e.getValue(), false);
            }
            if (i[0] < all.size()) return true;
            finish();
            return false;
        });
    }

    /** all at once (the server is stopping) */
    void restoreNow() {
        restoring = true;
        List<Map.Entry<Block, BlockData>> all = new ArrayList<>(was.entrySet());
        Collections.reverse(all);
        for (var e : all) e.getKey().setBlockData(e.getValue(), false);
        finish();
    }

    void finish() {
        done = true;
        was.clear();
        LIVE.remove(this);
        save();
    }

    // ------------------------------------------------------------------ on disk, in case the server stops mid-trial

    static File file() { return new File(AuthorityPlugin.get().getDataFolder(), FILE); }

    static void save() {
        YamlConfiguration y = new YamlConfiguration();
        int k = 0;
        for (TrialBloom b : LIVE) {
            List<String> lines = new ArrayList<>();
            for (var e : b.was.entrySet()) {
                Block bl = e.getKey();
                lines.add(bl.getX() + "," + bl.getY() + "," + bl.getZ() + "," + e.getValue().getAsString());
            }
            y.set("b" + k + ".world", b.w.getName());
            y.set("b" + k + ".blocks", lines);
            k++;
        }
        try { y.save(file()); } catch (Exception ignored) {}
    }

    /** at start: anything a trial left changed when the server stopped goes back */
    static void recover() {
        File f = file();
        if (!f.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        int n = 0;
        for (String key : y.getKeys(false)) {
            World w = Bukkit.getWorld(y.getString(key + ".world", ""));
            if (w == null) continue;
            List<String> lines = new ArrayList<>(y.getStringList(key + ".blocks"));
            Collections.reverse(lines);
            for (String l : lines) {
                try {
                    String[] p = l.split(",", 4);
                    w.getBlockAt(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])).setBlockData(Bukkit.createBlockData(p[3]), false);
                    n++;
                } catch (Exception ignored) {}
            }
        }
        f.delete();
        if (n > 0) AuthorityPlugin.get().getLogger().info("Trials: put back " + n + " blocks a trial's meadow had changed.");
    }
}
