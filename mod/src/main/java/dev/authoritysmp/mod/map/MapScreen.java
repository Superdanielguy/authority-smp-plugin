package dev.authoritysmp.mod.map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

/**
 * The world map screen: the continent with fog over the places you haven't been, your position as a pulsing arrow,
 * nation and region names, and the coordinates under the cursor. Scroll to zoom, drag to pan, Space to recentre,
 * the map key or Esc to close.
 */
public final class MapScreen extends Screen {
    double zoom, tZoom, cx, cz, tcx, tcz;   // screen pixels per map pixel; map pixel at the centre of the screen
    double pressX, pressY;
    boolean dragging, pressed;
    int age;

    public MapScreen() { super(Component.literal("World Map")); }

    @Override
    protected void init() {
        WorldMap.uploadFog();
        Minecraft mc = Minecraft.getInstance();
        if (zoom == 0) {
            double fit = Math.min(width / (double) WorldMap.W, height / (double) WorldMap.H) * 0.92;
            zoom = fit * 0.2;
            tZoom = Math.max(fit * 2.2, 0.6);
            cx = tcx = mc.player != null ? WorldMap.px(mc.player.getX()) : WorldMap.W / 2.0;
            cz = tcz = mc.player != null ? WorldMap.pz(mc.player.getZ()) : WorldMap.H / 2.0;
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void tick() {
        age++;
        if (age % 20 == 0) WorldMap.uploadFog();
    }

    double fit() { return Math.min(width / (double) WorldMap.W, height / (double) WorldMap.H) * 0.92; }

    double sx(double mapX) { return width / 2.0 + (mapX - cx) * zoom; }

    double sy(double mapZ) { return height / 2.0 + (mapZ - cz) * zoom; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {}

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        // ease the zoom and pan
        zoom += (tZoom - zoom) * 0.25;
        cx += (tcx - cx) * 0.3;
        cz += (tcz - cz) * 0.3;
        g.fillGradient(0, 0, width, height, 0xFF0A0C16, 0xFF05060C);
        Matrix3x2fStack m = g.pose();
        m.pushMatrix();
        m.translate((float) sx(0), (float) sy(0));
        m.scale((float) zoom, (float) zoom);
        g.blit(RenderPipelines.GUI_TEXTURED, WorldMap.MAP, 0, 0, 0f, 0f, WorldMap.W, WorldMap.H, WorldMap.W, WorldMap.H, WorldMap.W, WorldMap.H, 0xFFFFFFFF);
        g.blit(RenderPipelines.GUI_TEXTURED, WorldMap.FOG, 0, 0, 0f, 0f, WorldMap.W, WorldMap.H, WorldMap.W, WorldMap.H, WorldMap.W, WorldMap.H, 0xFFFFFFFF);
        m.popMatrix();
        // names: nations always, regions once you zoom in a little, only over land you've seen
        double f = fit();
        for (String[] l : WorldMap.LABELS) {
            double x = WorldMap.px(Double.parseDouble(l[1])), z = WorldMap.pz(Double.parseDouble(l[2]));
            int kind = Integer.parseInt(l[3]);
            int px = (int) sx(x), py = (int) sy(z);
            if (px < -100 || py < -20 || px > width + 100 || py > height + 20) continue;
            boolean known = seenAt(x, z);
            if (kind == 1) {
                if (zoom > f * 3.5) continue;
                m.pushMatrix();
                m.translate(px, py);
                m.scale(1.4f, 1.4f);
                g.centeredText(font, l[0].toUpperCase(), 0, 0, 0xCCF4E6C8);
                m.popMatrix();
            } else if (zoom > f * 1.6 && (known || kind == 2)) {
                g.centeredText(font, (kind == 2 ? "✦ " : "") + l[0], px, py, kind == 2 ? 0xFFFFE08A : 0xFFE8E2D0);
            }
        }
        // you: a pulsing ring and an arrow pointing where you face
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            double ppx = sx(WorldMap.px(mc.player.getX())), ppy = sy(WorldMap.pz(mc.player.getZ()));
            double pulse = (Math.sin((age + pt) * 0.18) + 1) / 2;
            int ring = (int) (6 + pulse * 5);
            int a = (int) (160 * (1 - pulse)) << 24;
            g.fill((int) ppx - ring, (int) ppy - 1, (int) ppx + ring, (int) ppy + 1, a | 0x7FE0FF);
            g.fill((int) ppx - 1, (int) ppy - ring, (int) ppx + 1, (int) ppy + ring, a | 0x7FE0FF);
            m.pushMatrix();
            m.translate((float) ppx, (float) ppy);
            m.rotate((float) Math.toRadians(mc.player.getYRot() + 180));
            // the arrow: a stack of shrinking bars
            for (int i = 0; i < 7; i++) {
                int w = 7 - i;
                g.fill(-w, -6 + i * 2 - 1, w, -6 + i * 2 + 1, 0xFF101418);
            }
            for (int i = 0; i < 6; i++) {
                int w = 6 - i;
                g.fill(-w + 1, -5 + i * 2 - 1, w - 1, -5 + i * 2 + 1, 0xFFFFFFFF);
            }
            g.fill(-1, -9, 1, -5, 0xFFFF5A3C);
            m.popMatrix();
        }
        // the cursor's coordinates and the legend
        double hx = WorldMap.bx(cx + (mx - width / 2.0) / zoom), hz = WorldMap.bz(cz + (my - height / 2.0) / zoom);
        g.fill(6, 6, 220, 46, 0xAA000000);
        g.text(font, "§6§lRe:Zero §7— The Four Great Nations", 12, 11, 0xFFFFFFFF, true);
        g.text(font, String.format("§7Explored: §f%.1f%%", WorldMap.explored() * 100), 12, 23, 0xFFFFFFFF, true);
        g.text(font, "§7Cursor: §f" + (int) hx + ", " + (int) hz, 12, 34, 0xFFFFFFFF, true);
        g.centeredText(font, "§8Scroll to zoom · drag to move · Space to find yourself", width / 2, height - 14, 0xFFFFFFFF);
    }

    boolean seenAt(double x, double z) {
        int i = (int) x, j = (int) z;
        if (WorldMap.seen == null || i < 0 || j < 0 || i >= WorldMap.W || j >= WorldMap.H) return false;
        return (WorldMap.seen[j * WorldMap.W + i] & 0xFF) > 128;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        pressX = e.x();
        pressY = e.y();
        pressed = true;
        dragging = false;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (!pressed) return false;
        if (!dragging && Math.hypot(e.x() - pressX, e.y() - pressY) > 3) dragging = true;
        if (dragging) {
            tcx -= dx / zoom;
            tcz -= dy / zoom;
            cx = tcx;
            cz = tcz;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        pressed = false;
        dragging = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sxAmt, double syAmt) {
        double f = fit();
        double z0 = tZoom, z1 = Math.max(f * 0.9, Math.min(f * 40, tZoom * Math.pow(1.18, syAmt)));
        // zoom round the cursor
        double wx = tcx + (mx - width / 2.0) / z0, wz = tcz + (my - height / 2.0) / z0;
        tZoom = z1;
        tcx = wx - (mx - width / 2.0) / z1;
        tcz = wz - (my - height / 2.0) / z1;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == 32) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                tcx = WorldMap.px(mc.player.getX());
                tcz = WorldMap.pz(mc.player.getZ());
            }
            return true;
        }
        if (WorldMap.key != null && WorldMap.key.matches(e)) {
            onClose();
            return true;
        }
        return super.keyPressed(e);
    }
}
