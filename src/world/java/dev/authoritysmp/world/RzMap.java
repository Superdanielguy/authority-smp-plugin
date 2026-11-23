package dev.authoritysmp.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * The Re:Zero continent read from the "Four Great Nations" map: one grid cell per ~9 blocks with mountains, forest,
 * snow, dry ground, red ground, the coast (signed distance), lakes (signed distance), rivers (distance), the nation,
 * the named area and plateaus. Sampled smoothly between cells.
 */
final class RzMap {
    final int w, h;
    /** the map's own scale (cells of about 5.9 blocks: the Six-Faced World is about 12,000 x 8,300 blocks) */
    static final double SCALE = 1.0;
    final double cell, ox, oz, spawnX, spawnZ;
    final String[] areas, nations;
    /** landmarks in block coordinates: name -> {x, z} */
    final java.util.Map<String, double[]> points = new java.util.HashMap<>();
    /** float channels, row-major */
    final float[] mtn, forest, snow, dry, red, sdf, lsdf, rd, plat;
    final byte[] nation, area;

    RzMap() throws Exception {
        JsonObject m = JsonParser.parseReader(new InputStreamReader(res("rz_meta.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        w = m.get("w").getAsInt();
        h = m.get("h").getAsInt();
        cell = m.get("cell").getAsDouble() * SCALE;
        ox = m.get("originX").getAsDouble();
        oz = m.get("originZ").getAsDouble();
        JsonArray sp = m.getAsJsonArray("spawn");
        spawnX = (sp.get(0).getAsDouble() - ox) * cell;
        spawnZ = (sp.get(1).getAsDouble() - oz) * cell;
        areas = strings(m.getAsJsonArray("areas"));
        if (m.has("points")) for (var e : m.getAsJsonObject("points").entrySet()) {
            JsonArray p = e.getValue().getAsJsonArray();
            points.put(e.getKey(), new double[]{(p.get(0).getAsDouble() - ox) * cell, (p.get(1).getAsDouble() - oz) * cell});
        }
        nations = strings(m.getAsJsonArray("nations"));
        int n = w * h;
        mtn = new float[n]; forest = new float[n]; snow = new float[n]; dry = new float[n];
        red = new float[n]; sdf = new float[n]; lsdf = new float[n]; rd = new float[n]; plat = new float[n];
        nation = new byte[n]; area = new byte[n];
        BufferedImage a = ImageIO.read(res("rz_a.png")), b = ImageIO.read(res("rz_b.png")), c = ImageIO.read(res("rz_c.png"));
        int[] pa = a.getRaster().getPixels(0, 0, w, h, (int[]) null);
        int[] pb = b.getRaster().getPixels(0, 0, w, h, (int[]) null);
        int[] pc = c.getRaster().getPixels(0, 0, w, h, (int[]) null);
        for (int i = 0; i < n; i++) {
            int k = i * 4;
            mtn[i] = pa[k] / 255f; forest[i] = pa[k + 1] / 255f; snow[i] = pa[k + 2] / 255f; dry[i] = pa[k + 3] / 255f;
            red[i] = pb[k] / 255f;
            sdf[i] = (float) ((pb[k + 1] - 128) * cell);       // blocks, + on land
            lsdf[i] = (float) ((pb[k + 2] - 128) * cell);      // blocks, + inside a lake
            rd[i] = (float) (pb[k + 3] / 4.0 * cell);          // blocks to the nearest river line
            nation[i] = (byte) pc[k];
            area[i] = (byte) pc[k + 1];
            plat[i] = pc[k + 2] / 255f;
        }
    }

    static String[] strings(JsonArray a) {
        String[] s = new String[a.size()];
        for (int i = 0; i < s.length; i++) s[i] = a.get(i).getAsString();
        return s;
    }

    static InputStream res(String name) {
        InputStream in = RzMap.class.getResourceAsStream("/rezero/" + name);
        if (in == null) throw new IllegalStateException("missing /rezero/" + name);
        return in;
    }

    /** grid position of a block coordinate */
    double gx(double x) { return ox + x / cell; }

    double gz(double z) { return oz + z / cell; }

    /** a smooth sample of a channel at block x, z: cubic B-spline over the 4x4 cells around it (no grid lines or terraces) */
    float sample(float[] ch, double x, double z) {
        double fx = gx(x) - 0.5, fz = gz(z) - 0.5;
        int x0 = (int) Math.floor(fx), z0 = (int) Math.floor(fz);
        double tx = fx - x0, tz = fz - z0;
        double[] wx = bspline(tx), wz = bspline(tz);
        double s = 0;
        for (int j = 0; j < 4; j++) {
            double row = 0;
            for (int i = 0; i < 4; i++) row += wx[i] * at(ch, x0 - 1 + i, z0 - 1 + j);
            s += wz[j] * row;
        }
        return (float) s;
    }

    static double[] bspline(double t) {
        double t2 = t * t, t3 = t2 * t;
        return new double[]{(1 - 3 * t + 3 * t2 - t3) / 6, (4 - 6 * t2 + 3 * t3) / 6, (1 + 3 * t + 3 * t2 - 3 * t3) / 6, t3 / 6};
    }

    float at(float[] ch, int x, int z) {
        if (x < 0) x = 0; else if (x >= w) x = w - 1;
        if (z < 0) z = 0; else if (z >= h) z = h - 1;
        return ch[z * w + x];
    }

    /** the coast distance keeps growing past the map's edge (it's all sea out there) */
    float coast(double x, double z) {
        double gx = gx(x), gz = gz(z);
        float s = sample(sdf, x, z);
        double out = Math.max(Math.max(-gx, gx - (w - 1)), Math.max(-gz, gz - (h - 1)));
        if (out > 0) s -= (float) (out * cell);
        return s;
    }

    int nationAt(double x, double z) { return cellByte(nation, x, z); }

    int areaAt(double x, double z) { return cellByte(area, x, z); }

    int cellByte(byte[] ch, double x, double z) {
        int cx = (int) Math.floor(gx(x)), cz = (int) Math.floor(gz(z));
        if (cx < 0 || cz < 0 || cx >= w || cz >= h) return 0;
        return ch[cz * w + cx] & 0xFF;
    }

    String areaName(int id) { return id <= 0 || id > areas.length ? "" : areas[id - 1]; }
}
