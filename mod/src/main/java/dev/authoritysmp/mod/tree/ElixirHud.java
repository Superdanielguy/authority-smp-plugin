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
 * The elixir bar (VV style), drawn by the mod instead of the boss bar. A sculpted antique-metal frame with baroque
 * scrollwork at both ends holds two tracks: a thin gold one for your terminal (it fills as the cooldown runs down and
 * shimmers when it's ready) and the main one, a row of glass capsules of elixir. Spent elixir leaves a pale trail that
 * drains away, refills flash, light runs along the fill, and it's coloured by state (elixir blue, lucky green,
 * Lifeblood crimson, Frozen Serum ice, Seraph gold). Your authority and the bar's name sit above it.
 */
public final class ElixirHud {
	private ElixirHud() {}

	static final Identifier FRAME = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/tree/elixir_frame.png");
	static final Identifier CELL = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/tree/elixir_cell.png");
	static final Identifier BOTTLE_GLASS = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/tree/bottle_glass.png");
	static final Identifier BOTTLE_LIQUID = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/tree/bottle_liquid.png");
	static final Identifier OVER = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/tree/elixir_over.png");
	static final Identifier RIB = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/tree/elixir_rib.png");
	/** the gems set in each end (fractions of the frame) */
	static final double GEM_X = 0.8703, GEM_Y = 0.595, GEM_R = 0.075;
	/** the frame's windows as fractions of it (from the texture generator) */
	static final double MX0 = 0.175, MX1 = 0.825, MY0 = 0.47, MY1 = 0.75;
	static final double TX0 = 0.235, TX1 = 0.765, TY0 = 0.335, TY1 = 0.405;
	// the shader bar's layout (elixir_bar.fsh, 6.4 : 1)
	static final double SMX0 = 0.1445, SMX1 = 0.8555, SMY0 = 0.49, SMY1 = 0.70;
	static final double STX0 = 1.65 / 6.4, STX1 = 4.75 / 6.4, STY0 = 0.395, STY1 = 0.455;
	static final int CELLS = 14, TEX_W = 1024, TEX_H = 160;

	static final String[] NAME = {"Elixir", "Elixir", "Lifeblood", "Frozen Serum", "Seraph"};
	static final int[] COLOUR = {0x5CC8FF, 0x6CFF7C, 0xFF2A4A, 0xCFEFFF, 0xFFE6A0};
	static final String[] AUTH = {"", "Authority of Wrath", "Authority of Heat", "Authority of Sky", "Authority of Life", "Authority of Corruption"};
	static final int[] AUTH_RGB = {0xC8C8C8, 0xFF5A5A, 0xFFB45A, 0xBFE6FF, 0x8CFF8C, 0xC890FF};

	/** what the server last said */
	static float target, cur, max = 100;
	static int mode, auth, ultCd, ultMax, idle = 999;
	/** what's drawn */
	static double shown, prevShown, trail, flash, fade, prevFade, gold, prevGold;
	static int trailWait, colour = COLOUR[0], age;

	static SkillScreen font2;

	/** packet 60 */
	public static void receive(float progress, float c, float m, int md, int au, int cd) {
		progress = Math.max(0, Math.min(1, progress));
		if (idle > 60) shown = prevShown = trail = progress;
		if (progress > target + 0.02) flash = 1;
		if (progress < target - 0.001) trailWait = 5;
		target = progress;
		cur = c;
		max = m;
		mode = Math.max(0, Math.min(4, md));
		auth = Math.max(0, Math.min(5, au));
		if (cd > ultMax || ultCd == 0 && cd > 0) ultMax = cd;
		ultCd = Math.max(0, cd);
		idle = 0;
	}

	public static void tick() {
		age++;
		idle++;
		prevShown = shown;
		prevFade = fade;
		prevGold = gold;
		fade += ((idle < 60 ? 1 : 0) - fade) * 0.2;
		shown += (target - shown) * 0.55;
		if (Math.abs(target - shown) < 0.0005) shown = target;
		if (trailWait > 0) trailWait--;
		else trail += (shown - trail) * 0.25;
		if (trail < shown) trail = shown;
		flash *= 0.85;
		colour = mix(colour, COLOUR[mode], 0.2);
		double g = ultCd <= 0 ? 1 : ultMax <= 0 ? 0 : 1 - (double) ultCd / ultMax;
		gold += (g - gold) * 0.25;
	}

	static double size(int gw) { return Math.min(310, gw * 0.6); }

	/** how far the boss bars move down while this shows */
	public static int height(int guiWidth) {
		if (fade < 0.02) return 0;
		return (int) (TOP + size(guiWidth) * TEX_H / TEX_W);
	}

	/** room above the frame for the names */
	static final int TOP = 3;

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		float pt = delta.getGameTimeDeltaPartialTick(false);
		double a = prevFade + (fade - prevFade) * pt;
		if (a < 0.02) return;
		Minecraft mc = Minecraft.getInstance();
		int gw = g.guiWidth();
		double W = size(gw), H = W * TEX_H / TEX_W, x = (gw - W) / 2.0, y = TOP;
		double t = age + pt;
		double fill = prevShown + (shown - prevShown) * pt, gl = prevGold + (gold - prevGold) * pt;
		int c = colour;
		double low = target < 0.15 ? 0.5 + 0.5 * Math.sin(t * 0.35) : 0;

		// a faint glow of the elixir's colour behind the bar
		lit(g, "bloom", x + W / 2, y + H * 0.6, W * 0.7, argb(c, (0.07 + 0.08 * flash + 0.06 * low) * a));

		// the whole bar drawn live by one shader (frame, gems, glass and elixir); the picture frame and cells below are
		// only used if that shader can't run
		var barPipe = barPipeline();
		boolean full = barPipe != null && a > 0.5;
		double mx0 = x + (full ? SMX0 : MX0) * W, mx1 = x + (full ? SMX1 : MX1) * W;
		double my0 = y + (full ? SMY0 : MY0) * H, my1 = y + (full ? SMY1 : MY1) * H;
		double cw = (mx1 - mx0) / CELLS;
		int ch = (int) Math.round(my1 - my0);
		var liquid = pipeline();
		if (full) blitShader(g, barPipe, x, y, W, H, packed(fill, trail, flash, mode, low));
		else {
		g.blit(RenderPipelines.GUI_TEXTURED, FRAME, (int) Math.round(x), (int) Math.round(y), 0f, 0f, (int) Math.round(W), (int) Math.round(H),
				TEX_W, TEX_H, TEX_W, TEX_H, argb(0xFFFFFF, a));

		// ---- the main track: flowing liquid (shader), or glass capsules if the shader isn't available
		if (liquid != null && a > 0.5) {
			int data = packed(fill, trail, flash, mode, low);
			blitShader(g, liquid, mx0, my0, mx1 - mx0, my1 - my0, data);
		} else {
			for (int i = 0; i < CELLS; i++) {
				double c0 = mx0 + i * cw + 0.6;
				int w = (int) Math.round(cw - 1.2), cx = (int) Math.round(c0), cy = (int) Math.round(my0);
				double s0 = (double) i / CELLS;
				double fillHere = Math.max(0, Math.min(1, (fill - s0) * CELLS));
				double trailHere = Math.max(0, Math.min(1, (trail - s0) * CELLS));
				cell(g, cx, cy, w, ch, 1, argb(0x3A4458, 0.55 * a));
				if (trailHere > fillHere) cell(g, cx, cy, w, ch, trailHere, argb(mix(c, 0xFFFFFF, 0.75), 0.7 * a));
				if (fillHere <= 0) continue;
				cell(g, cx, cy, w, ch, fillHere, argb(mix(c, 0xFFFFFF, 0.08 + 0.25 * low + 0.6 * flash), a));
			}
		}
		// the glass reflection and inner rim over the track
		g.blit(RenderPipelines.GUI_TEXTURED, OVER, (int) Math.round(x), (int) Math.round(y), 0f, 0f, (int) Math.round(W), (int) Math.round(H),
				TEX_W, TEX_H, TEX_W, TEX_H, argb(0xFFFFFF, a));

		// the gems at the ends, glowing in the elixir's colour
		double pulse = 0.8 + 0.2 * Math.sin(t * 0.08) + low * 0.6;
		for (int s = 0; s < 2; s++) {
			double gx = x + (s == 0 ? 1 - GEM_X : GEM_X) * W, gy = y + GEM_Y * H;
			double r = H * GEM_R;
			lit(g, "bloom", gx, gy, r * 5 * pulse, argb(c, 0.55 * a));
			lit(g, "sphere", gx, gy, r * 2.1, argb(mix(c, 0xFFFFFF, 0.15), a));
			lit(g, "bloom", gx - r * 0.3, gy - r * 0.35, r * 1.1, argb(0xFFFFFF, 0.9 * a));
		}
		}

		// light running along the fill, and a bright edge where it ends
		double fx = mx0 + (mx1 - mx0) * fill, fy = (my0 + my1) / 2;
		if (fill > 0.003) {
			double sweep = (t * 0.01) % 1.5 - 0.25;
			if (sweep > 0 && sweep < fill) {
				double sx = mx0 + (mx1 - mx0) * sweep;
				if (!full) lit(g, "bloom", sx, fy, ch * 2.4, argb(0xFFFFFF, 0.28 * a));
			}
			double k = full ? 0.45 : 1;
			lit(g, "bloom", fx, fy, ch * 2.6 * (full ? 0.7 : 1), argb(c, 0.75 * k * a));
			lit(g, "bloom", fx, fy, ch * 1.1, argb(0xFFFFFF, 0.6 * k * a));
			if (!full) litRot(g, "sparkle", fx, fy, ch * 2.2, t * 0.04, argb(mix(c, 0xFFFFFF, 0.6), 0.55 * a));
		}

		// ---- the thin gold track: the terminal (fills as the cooldown runs down; full and shimmering when ready)
		double tx0 = x + (full ? STX0 : TX0) * W, tx1 = x + (full ? STX1 : TX1) * W;
		double ty0 = y + (full ? STY0 : TY0) * H, ty1 = y + (full ? STY1 : TY1) * H;
		if (liquid != null && a > 0.5) {
			blitShader(g, liquid, tx0, ty0, tx1 - tx0, ty1 - ty0, packed(Math.min(1, gl), Math.min(1, gl), ultCd <= 0 ? 0.15 + 0.15 * Math.sin(t * 0.15) : 0, 5, 0));
		} else if (gl > 0.002) {
			int gx1 = (int) Math.round(tx0 + (tx1 - tx0) * Math.min(1, gl));
			g.fillGradient((int) Math.round(tx0), (int) Math.round(ty0), gx1, (int) Math.round(ty1), argb(0xFFE69A, a), argb(0xC88A20, a));
		}
		if (ultCd <= 0) lit(g, "bloom", tx1, (ty0 + ty1) / 2, (ty1 - ty0) * 5, argb(0xFFD070, (0.35 + 0.25 * Math.sin(t * 0.12)) * a));

		// above the bar: a little bottle of elixir in its colour, and how much there is
		String num = Math.round(cur) + " / " + Math.round(max);
		int tw = mc.font.width(num);
		double ts = 0.75, icon = 9, gap = 2, total = icon + gap + tw * ts;
		double ix = x + W / 2 - total / 2, iy = y + (full ? 0.29 : 0.285) * H - icon - 1;
		lit(g, "bloom", ix + icon / 2, iy + icon * 0.62, icon * 2.2, argb(c, (0.35 + 0.25 * flash) * a));
		Matrix3x2fStack bm = g.pose();
		bm.pushMatrix();
		bm.translate((float) ix, (float) iy);
		bm.scale((float) (icon / 64.0), (float) (icon / 64.0));
		g.blit(RenderPipelines.GUI_TEXTURED, BOTTLE_LIQUID, 0, 0, 0f, 0f, 64, 64, 64, 64, 64, 64, argb(mix(c, 0xFFFFFF, 0.1 + 0.4 * flash), a));
		g.blit(RenderPipelines.GUI_TEXTURED, BOTTLE_GLASS, 0, 0, 0f, 0f, 64, 64, 64, 64, 64, 64, argb(0xFFFFFF, a));
		bm.popMatrix();
		Matrix3x2fStack tm = g.pose();
		tm.pushMatrix();
		tm.translate((float) (ix + icon + gap), (float) (iy + icon / 2 - 3));
		tm.scale((float) ts, (float) ts);
		g.text(mc.font, num, 0, 0, argb(mix(c, 0xFFFFFF, 0.7), a), true);
		tm.popMatrix();
	}

	static final Identifier WHITE = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/white.png");
	static com.mojang.blaze3d.pipeline.RenderPipeline liquidPipe;
	static boolean triedPipe;

	/** the liquid shader (built the first time it's needed; not registered, so a problem with it can't stop the game) */
	static com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
		if (triedPipe) return liquidPipe;
		triedPipe = true;
		try {
			liquidPipe = com.mojang.blaze3d.pipeline.RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
					.withLocation(Identifier.fromNamespaceAndPath("authoritysmp", "pipeline/elixir"))
					.withFragmentShader(Identifier.fromNamespaceAndPath("authoritysmp", "core/elixir"))
					.build();
			// compile it now and check: if the graphics driver rejects it, fall back to the plain cells
			if (!com.mojang.blaze3d.systems.RenderSystem.getDevice().precompilePipeline(liquidPipe).isValid()) {
				System.out.println("[AuthoritySMP] elixir shader didn't compile on this graphics card, using plain cells");
				liquidPipe = null;
			}
		} catch (Throwable e) {
			System.out.println("[AuthoritySMP] elixir shader unavailable, using plain cells: " + e);
			liquidPipe = null;
		}
		return liquidPipe;
	}

	static com.mojang.blaze3d.pipeline.RenderPipeline barPipe;
	static boolean triedBar;

	/** the whole-bar shader (frame and all); null if it can't run, then the picture frame is used */
	static com.mojang.blaze3d.pipeline.RenderPipeline barPipeline() {
		if (triedBar) return barPipe;
		triedBar = true;
		try {
			barPipe = com.mojang.blaze3d.pipeline.RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
					.withLocation(Identifier.fromNamespaceAndPath("authoritysmp", "pipeline/elixir_bar"))
					.withFragmentShader(Identifier.fromNamespaceAndPath("authoritysmp", "core/elixir_bar"))
					.build();
			if (!com.mojang.blaze3d.systems.RenderSystem.getDevice().precompilePipeline(barPipe).isValid()) {
				System.out.println("[AuthoritySMP] elixir bar shader didn't compile on this graphics card, using the picture frame");
				barPipe = null;
			}
		} catch (Throwable e) {
			System.out.println("[AuthoritySMP] elixir bar shader unavailable, using the picture frame: " + e);
			barPipe = null;
		}
		return barPipe;
	}

	/** the shader's data in a vertex colour: fill, trail, flash, and the mode with the low pulse */
	static int packed(double fill, double trail, double flash, int mode, double low) {
		int r = (int) Math.round(Math.max(0, Math.min(1, fill)) * 255), gg = (int) Math.round(Math.max(0, Math.min(1, trail)) * 255);
		int b = (int) Math.round(Math.max(0, Math.min(1, flash)) * 255);
		int al = 64 + mode * 32 + (int) Math.round(Math.max(0, Math.min(1, low)) * 31);
		return (al << 24) | (r << 16) | (gg << 8) | b;
	}

	static void blitShader(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline pipe, double x, double y, double w, double h, int data) {
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate((float) x, (float) y);
		m.scale((float) (w / 64.0), (float) (h / 64.0));
		try {
			g.blit(pipe, WHITE, 0, 0, 0f, 0f, 64, 64, 4, 4, 4, 4, data);
		} catch (Throwable e) {
			liquidPipe = null;
		}
		m.popMatrix();
	}

	/** one glass capsule, `frac` of it filled from the left */
	static void cell(GuiGraphicsExtractor g, int x, int y, int w, int h, double frac, int color) {
		if (frac <= 0 || w <= 0 || h <= 0) return;
		int pw = Math.max(1, (int) Math.round(w * frac));
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate(x, y);
		m.scale(w / 128f, h / 48f);
		int rw = Math.max(1, (int) Math.round(128 * frac));
		g.blit(RenderPipelines.GUI_TEXTURED, CELL, 0, 0, 0f, 0f, rw, 48, rw, 48, 128, 48, color);
		m.popMatrix();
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
