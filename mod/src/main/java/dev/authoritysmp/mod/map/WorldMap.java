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
 * The Six-Faced World map (bindable key, N by default): the whole continent, with everything you haven't been near yet
 * hidden under grey fog, like a battle-royale map. What you've uncovered is remembered per server in
 * config/authoritysmp/.
 */
public final class WorldMap {
    /** the map picture: one pixel per map cell (about 5.9 blocks), the same grid the world was generated from */
    public static final int W = 2048, H = 1420;
    public static final double CELL = 5.86, OX = 1024.0, OZ = 710.0;
    public static final Identifier MAP = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/map/world.png");
    public static final Identifier FOG = Identifier.fromNamespaceAndPath("authoritysmp", "worldmap_fog");
    /** how far round you the fog clears, in blocks */
    static final double REVEAL = 96;

    /** places named on the map: name, x, z, kind (1 nation, 0 region, 2 landmark) */
    static final String[][] LABELS = {
		{"Central Continent", "-961", "-645", "1"},
		{"Demon Continent", "2203", "-1231", "1"},
		{"Milis Continent", "1500", "1758", "1"},
		{"Begaritt Continent", "-3071", "1934", "1"},
		{"Heaven Continent", "1172", "-3106", "1"},
		{"Asura Kingdom", "-3950", "-762", "0"},
		{"Fittoa Region", "-3774", "-1641", "0"},
		{"Strife Zone", "-2133", "-645", "0"},
		{"Northern Territories", "-2485", "-2696", "0"},
		{"Holy Land of the Sword", "-5122", "-3047", "0"},
		{"Ranoa Kingdom", "-3832", "-2754", "0"},
		{"Neris Kingdom", "-4008", "-2989", "0"},
		{"Basherant Dukedom", "-3399", "-2989", "0"},
		{"Biheiril Kingdom", "-469", "-2321", "0"},
		{"Red Dragon Mountain Range", "-1254", "-1406", "0"},
		{"Dense Forest", "-2309", "1348", "0"},
		{"Shirone Kingdom", "-1406", "199", "0"},
		{"Kikka Kingdom", "-1313", "703", "0"},
		{"Sanakia Kingdom", "-1137", "1195", "0"},
		{"Dragon King Mountain Range", "-961", "1875", "0"},
		{"Dragon King Kingdom", "-164", "2696", "0"},
		{"Labyrinth Town Rapan", "-2485", "3047", "0"},
		{"Town of Rikaris", "4372", "-2578", "0"},
		{"Town of Kurasuma", "2262", "-2871", "0"},
		{"Wind Port", "4313", "129", "0"},
		{"Zanto Port", "4055", "586", "0"},
		{"Great Forest", "4079", "1348", "0"},
		{"Holy Milis Kingdom", "2731", "2754", "0"},
		{"Blue Dragon Mountain Range", "3375", "1817", "0"},
		{"Orge Island", "94", "-2168", "0"},
		{"East Port", "328", "2871", "0"},
		{"West Port", "1090", "2871", "0"},
		{"Capital Arusu", "-4360", "-1207", "2"},
		{"Capital Milishion", "3727", "2262", "2"},
		{"Dragon God's Hole", "-2074", "-1676", "2"}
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

    /** the map follows you round the overworld (the Six-Faced World is the server's main world) */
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
