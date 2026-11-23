package dev.authoritysmp.mod.map;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * The Re:Zero world map (bindable key, N by default): the whole continent, with everything you haven't been near yet
 * hidden under grey fog, like a battle-royale map. What you've uncovered is remembered per server in
 * config/authoritysmp/.
 */
public final class WorldMap {
    /** the map picture: one pixel per map cell (about 6.8 blocks), the same grid the world was generated from */
    public static final int W = 1914, H = 1088;
    public static final double CELL = 6.800793425899689, OX = 957.25, OZ = 535.75;
    public static final Identifier MAP = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/map/rezero.png");
    public static final Identifier FOG = Identifier.fromNamespaceAndPath("authoritysmp", "worldmap_fog");
    /** how far round you the fog clears, in blocks */
    static final double REVEAL = 96;

    /** places named on the map: name, x, z, kind (1 nation, 0 region, 2 landmark) */
    static final String[][] LABELS = {
		{"Holy Kingdom of Gusteko", "-178", "-2822", "1"},
		{"Kararagi City-States", "-3784", "-585", "1"},
		{"Dragon Kingdom of Lugunica", "3203", "-746", "1"},
		{"Sacred Vollachia Empire", "251", "2196", "1"},
		{"Elior Forest", "3583", "-1706", "0"},
		{"Augria Dunes", "5392", "-588", "0"},
		{"Empty Wasteland", "-2960", "-1681", "0"},
		{"Crumbly Desert", "-3537", "495", "0"},
		{"Crimson Hills", "-3950", "-1892", "0"},
		{"Jimuna Volcano", "-3498", "-2349", "0"},
		{"Zarestia Bed", "-4987", "-533", "0"},
		{"Eder Snowfield", "574", "-2426", "0"},
		{"Virga Peaks", "1812", "-3214", "0"},
		{"Mount Kanai", "2867", "-2647", "0"},
		{"Blacksnake Blight", "325", "-771", "0"},
		{"Redonas Plateau", "65", "-985", "0"},
		{"Lifaus Plains", "2402", "-791", "0"},
		{"Castour Fields", "3679", "-422", "0"},
		{"Fourtour Plains", "978", "-130", "0"},
		{"Hyelara Plateau", "2332", "-12", "0"},
		{"Magolya Plateau", "-2078", "-366", "0"},
		{"Gairahal Tropics", "-357", "641", "0"},
		{"Aihiya Swamp", "2967", "817", "0"},
		{"Shamrock Valley", "3737", "637", "0"},
		{"Buddheim Jungle", "4883", "2052", "0"},
		{"Faradar Savanna", "2104", "2728", "0"},
		{"Crau Crown", "2698", "1571", "0"},
		{"Caged Insects", "781", "2208", "0"},
		{"Southern Riverlands", "-131", "1711", "0"},
		{"Western Plains", "-1978", "1579", "0"},
		{"Gladiator Island", "-4170", "1936", "0"},
		{"Gariu Plateau", "-3041", "1843", "0"},
		{"Banan Grasslands", "-4186", "-326", "0"},
		{"Heartlands", "-605", "-1344", "0"},
		{"Brownlands", "-1789", "-2156", "0"},
		{"Kremaldy Forest", "2788", "-1487", "0"},
		{"Gustekan Highlands", "164", "-1686", "0"},
		{"Scattered Islands", "4848", "-1965", "0"},
		{"Flügel's Tree", "1874", "-1007", "2"}
    };

    static KeyMapping key;
    static byte[] seen;        // 0 = never seen .. 255 = seen
    static NativeImage fogImg;
    static DynamicTexture fogTex;
    static boolean dirty, texDirty;
    static String file;
    static ClientLevel level;
    static int tick;

    private WorldMap() {}

    public static void init() {
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("authoritysmp", "main"));
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.authoritysmp.worldmap", 78, cat));
    }

    public static double px(double x) { return x / CELL + OX; }

    public static double pz(double z) { return z / CELL + OZ; }

    public static double bx(double px) { return (px - OX) * CELL; }

    public static double bz(double pz) { return (pz - OZ) * CELL; }

    /** the map follows you round the overworld (the Re:Zero world is the server's main world) */
    static boolean inRezero() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD;
    }

    public static void tick(Minecraft mc) {
        while (key != null && key.consumeClick()) {
            if (mc.gui.screen() instanceof MapScreen) mc.gui.setScreen(null);
            else if (mc.player != null && mc.gui.screen() == null && inRezero()) mc.gui.setScreen(new MapScreen());
        }
        if (mc.level != level) {
            save();
            level = mc.level;
            seen = null;
        }
        if (mc.level == null || mc.player == null || !inRezero()) return;
        if (seen == null) load(mc);
        tick++;
        if (tick % 10 == 0) reveal(mc.player.getX(), mc.player.getZ());
        if (tick % 1200 == 0) save();
    }

    static void load(Minecraft mc) {
        String server = mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "singleplayer";
        File dir = new File(mc.gameDirectory, "config/authoritysmp");
        dir.mkdirs();
        file = new File(dir, "worldmap-" + server.replaceAll("[^A-Za-z0-9._-]", "_") + ".bin").getPath();
        seen = new byte[W * H];
        File f = new File(file);
        if (f.exists()) {
            try (GZIPInputStream in = new GZIPInputStream(new FileInputStream(f))) {
                in.readNBytes(seen, 0, seen.length);
            } catch (Exception ignored) {}
        }
        texDirty = true;
    }

    static void save() {
        if (seen == null || file == null || !dirty) return;
        try (GZIPOutputStream out = new GZIPOutputStream(new FileOutputStream(file))) {
            out.write(seen);
            dirty = false;
        } catch (Exception ignored) {}
    }

    /** clears the fog round a spot, with a soft edge */
    static void reveal(double x, double z) {
        double cx = px(x), cz = pz(z), r = REVEAL / CELL, soft = 3;
        int x0 = (int) Math.floor(cx - r - soft), x1 = (int) Math.ceil(cx + r + soft), z0 = (int) Math.floor(cz - r - soft), z1 = (int) Math.ceil(cz + r + soft);
        for (int j = Math.max(0, z0); j <= Math.min(H - 1, z1); j++)
            for (int i = Math.max(0, x0); i <= Math.min(W - 1, x1); i++) {
                double d = Math.hypot(i + 0.5 - cx, j + 0.5 - cz);
                int v = d <= r ? 255 : d >= r + soft ? 0 : (int) (255 * (1 - (d - r) / soft));
                int k = j * W + i;
                if (v > (seen[k] & 0xFF)) {
                    seen[k] = (byte) v;
                    dirty = true;
                    texDirty = true;
                }
            }
    }

    /** the fog as a texture: grey cloud where you haven't been */
    static void uploadFog() {
        Minecraft mc = Minecraft.getInstance();
        if (fogImg == null) {
            fogImg = new NativeImage(NativeImage.Format.RGBA, W, H, false);
            fogTex = new DynamicTexture(() -> "authoritysmp worldmap fog", fogImg);
            mc.getTextureManager().register(FOG, fogTex);
            texDirty = true;
        }
        if (!texDirty || seen == null) return;
        for (int j = 0; j < H; j++)
            for (int i = 0; i < W; i++) {
                int s = seen[j * W + i] & 0xFF;
                // a soft, slightly mottled grey over the unknown
                int grain = ((i * 73 ^ j * 151) >> 2 & 7) - 3;
                int g = 0x58 + grain;
                int a = (int) ((255 - s) * 0.9);
                fogImg.setPixel(i, j, (a << 24) | (g << 16) | ((g + 4) << 8) | (g + 10));
            }
        fogTex.upload();
        texDirty = false;
    }

    /** how much of the continent you've uncovered (of the map cells), 0..1 */
    static double explored() {
        if (seen == null) return 0;
        long n = 0;
        for (byte b : seen) if ((b & 0xFF) > 128) n++;
        return n / (double) (W * H);
    }
}
