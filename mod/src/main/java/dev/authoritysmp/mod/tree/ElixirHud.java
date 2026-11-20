package dev.authoritysmp.mod.tree;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

import static dev.authoritysmp.mod.tree.SkillScreen.argb;
import static dev.authoritysmp.mod.tree.SkillScreen.mix;

/**
 * The elixir bar, drawn by the mod instead of the boss bar: a silver frame with swept horns and a gem at each end, a
 * segmented glowing fill, a pale trail where elixir was just spent, a flash when it refills, a shimmer running along
 * it, and its colour by state (elixir blue, lucky green, Lifeblood crimson, Frozen Serum ice, Seraph gold).
 */
public final class ElixirHud {
	private ElixirHud() {}

	static final Identifier FRAME = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/tree/elixir_frame.png");
	/** where the fill shows through the frame, and the gems, as fractions of the frame */
	static final double WX0 = 0.135, WX1 = 0.865, WY0 = 0.40, WY1 = 0.64, GEM_X = 0.1008, GEM_Y = 0.52;
	static final int CELLS = 20;

	static final String[] LABEL = {"ELIXIR", "ELIXIR", "LIFEBLOOD", "FROZEN SERUM", "SERAPH"};
	static final int[] COLOUR = {0x2BBBE0, 0x5CFF6A, 0xFF1F48, 0xBFEFFF, 0xFFE08A};

	/** what the server last said */
	static float target, cur, max = 100;
	static int mode, idle = 999;
	/** what's drawn: the fill easing to the target, the spent trail behind it, a refill flash, the colour */
	static double shown, prevShown, trail, flash, fade, prevFade;
	static int trailWait, colour = COLOUR[0], age;

	static SkillScreen font2;

	/** packet 60 */
	public static void receive(float progress, float c, float m, int md) {
		progress = Math.max(0, Math.min(1, progress));
		if (idle > 60) {
			// first one (or after a long gap): start where it is, no animation from zero
			shown = prevShown = trail = progress;
		}
		if (progress > target + 0.02) flash = 1;
		if (progress < target - 0.001) trailWait = 10;
		target = progress;
		cur = c;
		max = m;
		mode = Math.max(0, Math.min(4, md));
		idle = 0;
	}

	public static void tick() {
		age++;
		idle++;
		prevShown = shown;
		prevFade = fade;
		fade += ((idle < 60 ? 1 : 0) - fade) * 0.2;
		shown += (target - shown) * 0.35;
		if (Math.abs(target - shown) < 0.0005) shown = target;
		// the spent trail waits a moment, then drains down to the bar
		if (trailWait > 0) trailWait--;
		else trail += (shown - trail) * 0.12;
		if (trail < shown) trail = shown;
		flash *= 0.85;
		colour = mix(colour, COLOUR[mode], 0.2);
	}

	/** how tall the bar is right now (the boss bars move down by this) */
	public static int height(int guiWidth) {
		if (fade < 0.02) return 0;
		return (int) (size(guiWidth) / 8.0 + 6);
	}

	static double size(int gw) { return Math.min(270, gw * 0.55); }

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		float pt = delta.getGameTimeDeltaPartialTick(false);
		double a = prevFade + (fade - prevFade) * pt;
		if (a < 0.02) return;
		int gw = g.guiWidth();
		double W = size(gw), H = W / 8, x = (gw - W) / 2.0, y = 4;
		double t = age + pt;
		double fill = prevShown + (shown - prevShown) * pt;
		int c = colour;
		double low = target < 0.15 ? 0.5 + 0.5 * Math.sin(t * 0.35) : 0;

		double wx0 = x + WX0 * W, wx1 = x + WX1 * W, wy0 = y + WY0 * H, wy1 = y + WY1 * H;
		double ww = wx1 - wx0, cw = ww / CELLS;

		// a soft glow of the bar's colour behind it all
		lit(g, "bloom", x + W / 2, (wy0 + wy1) / 2, W * 0.75, argb(c, (0.10 + 0.08 * flash) * a));

		// the slot
		g.fill((int) wx0, (int) wy0, (int) Math.ceil(wx1), (int) Math.ceil(wy1), argb(0x070910, 0.92 * a));

		// the spent trail (pale), then the cells
		for (int i = 0; i < CELLS; i++) {
			double c0 = wx0 + i * cw + 0.5, c1 = wx0 + (i + 1) * cw - 0.5;
			double cellStart = (double) i / CELLS, cellEnd = (double) (i + 1) / CELLS;
			double fillHere = Math.max(0, Math.min(1, (fill - cellStart) * CELLS));
			double trailHere = Math.max(0, Math.min(1, (trail - cellStart) * CELLS));
			if (trailHere > fillHere) {
				int tx0 = (int) (c0 + (c1 - c0) * fillHere), tx1 = (int) Math.ceil(c0 + (c1 - c0) * trailHere);
				g.fill(tx0, (int) wy0 + 1, tx1, (int) Math.ceil(wy1) - 1, argb(mix(c, 0xFFFFFF, 0.75), 0.75 * a));
			}
			if (fillHere <= 0) continue;
			int x0 = (int) Math.round(c0), x1 = (int) Math.round(c0 + (c1 - c0) * fillHere);
			if (x1 <= x0) x1 = x0 + 1;
			int top = (int) wy0 + 1, bot = (int) Math.ceil(wy1) - 1;
			int hi = mix(c, 0xFFFFFF, 0.35 + 0.25 * low), lo = mix(c, 0x000000, 0.4);
			g.fillGradient(x0, top, x1, bot, argb(hi, a), argb(lo, a));
			// glossy top line
			g.fill(x0, top, x1, top + 1, argb(0xFFFFFF, 0.45 * a));
			if (flash > 0.02) g.fill(x0, top, x1, bot, argb(0xFFFFFF, 0.45 * flash * a));
		}

		// light running along the fill, and a spark at its leading edge
		double fx = wx0 + ww * fill, my = (wy0 + wy1) / 2;
		if (fill > 0.005) {
			double sweep = (t * 0.012) % 1.4 - 0.2;
			if (sweep > 0 && sweep < fill) lit(g, "bloom", wx0 + ww * sweep, my, H * 0.9, argb(0xFFFFFF, 0.35 * a));
			lit(g, "bloom", fx, my, H * 1.3, argb(c, 0.9 * a));
			lit(g, "bloom", fx, my, H * 0.55, argb(0xFFFFFF, 0.8 * a));
			litRot(g, "sparkle", fx, my, H * 1.2, t * 0.05, argb(mix(c, 0xFFFFFF, 0.6), 0.7 * a));
		}

		// the frame
		g.blit(RenderPipelines.GUI_TEXTURED, FRAME, (int) Math.round(x), (int) Math.round(y), 0f, 0f, (int) Math.round(W), (int) Math.round(H),
				1024, 128, 1024, 128, argb(0xFFFFFF, a));

		// the gems glowing through the frame
		double pulse = 0.75 + 0.25 * Math.sin(t * 0.08) + low * 0.5;
		for (int s = 0; s < 2; s++) {
			double gx = x + (s == 0 ? GEM_X : 1 - GEM_X) * W, gy = y + GEM_Y * H;
			lit(g, "bloom", gx, gy, H * 1.2 * pulse, argb(c, 0.9 * a));
			lit(g, "bloom", gx, gy, H * 0.45, argb(mix(c, 0xFFFFFF, 0.5), a));
			lit(g, "bloom", gx - H * 0.06, gy - H * 0.07, H * 0.16, argb(0xFFFFFF, a));
		}

		// label and numbers above the bar, either side of the crest
		if (font2 == null) font2 = new SkillScreen();
		font2.width = gw;
		font2.height = g.guiHeight();
		double ty = y + H * 0.2;
		font2.fancyText(g, LABEL[mode], x + W * 0.33, ty, 8, mix(c, 0xFFFFFF, 0.2), a, 0.18, 0.9, t, true);
		String num = Math.round(cur) + " / " + Math.round(max);
		var mc = Minecraft.getInstance();
		int tw = mc.font.width(num);
		g.text(mc.font, num, (int) (x + W * 0.67 - tw / 2.0), (int) (ty - 4), argb(mix(c, 0xFFFFFF, 0.55), a), true);
	}

	static void lit(GuiGraphicsExtractor g, String name, double cx, double cy, double size, int color) { img(g, name, cx, cy, size, 0, color); }

	static void litRot(GuiGraphicsExtractor g, String name, double cx, double cy, double size, double rot, int color) { img(g, name, cx, cy, size, rot, color); }

	static void img(GuiGraphicsExtractor g, String name, double cx, double cy, double size, double rot, int color) {
		if ((color >>> 24) < 2 || size < 0.6) return;
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate((float) cx, (float) cy);
		if (rot != 0) m.rotate((float) rot);
		m.scale((float) (size / 64.0), (float) (size / 64.0));
		int ts = SkillScreen.texSize(name);
		g.blit(SkillScreen.LIGHT, SkillScreen.tex(name), -32, -32, 0f, 0f, 64, 64, ts, ts, ts, ts, color);
		m.popMatrix();
	}
}
