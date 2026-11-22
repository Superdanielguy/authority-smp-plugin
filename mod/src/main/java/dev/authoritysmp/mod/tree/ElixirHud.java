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
 * scrollwork at both ends holds two tracks: a thin gold one for your terminal's charge (it fills as you deal damage,
 * drains when you stop fighting, and blazes when it's ready to pop) and the main one, a row of glass capsules of elixir. Spent elixir leaves a pale trail that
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
	/** terminal charge (0..1) and its state: -1 old server (cooldown track), 0 no terminal, 1 charging, 2 draining, 3 ready, 4 locked */
	static float charge;
	static int cstate = -1;
	/** drawn charge: the fill, the pale trail it leaves when it drains or pops, the gain flash, the ready burst */
	static double cShown, cPrev, cTrail, cGain, burst, prevBurst, popWave, prevPop, readyGlow, prevReady;
	/** what's drawn */
	static double shown, prevShown, trail, flash, fade, prevFade, gold, prevGold;
	static int trailWait, colour = COLOUR[0], age;

	static SkillScreen font2;

	/** packet 60 */
	public static void receive(float progress, float c, float m, int md, int au, int cd, float ch, int cs) {
		if (cs >= 0) {
			ch = Math.max(0, Math.min(1, ch));
			if (ch > charge + 0.001) cGain = 1;
			if (cs == 3 && cstate != 3 && cstate >= 0) burst = 1;
			if (charge > 0.95 && ch < 0.05 && cstate >= 0) popWave = 1;
			charge = ch;
		}
		cstate = cs;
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
		cPrev = cShown;
		prevBurst = burst;
		prevPop = popWave;
		prevReady = readyGlow;
		cShown += (charge - cShown) * 0.3;
		if (Math.abs(charge - cShown) < 0.0005) cShown = charge;
		cTrail += (cShown - cTrail) * (cTrail > cShown ? 0.06 : 1);
		cGain *= 0.82;
		burst = Math.max(0, burst - 0.025);
		popWave = Math.max(0, popWave - 0.035);
		readyGlow += ((cstate == 3 ? 1 : 0) - readyGlow) * 0.12;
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

		// ---- the thin gold track: the terminal's charge
		double tx0 = x + (full ? STX0 : TX0) * W, tx1 = x + (full ? STX1 : TX1) * W;
		double ty0 = y + (full ? STY0 : TY0) * H, ty1 = y + (full ? STY1 : TY1) * H;
		if (cstate < 0) {
			// an older server: the track is the cooldown, as before
			if (liquid != null && a > 0.5) {
				blitShader(g, liquid, tx0, ty0, tx1 - tx0, ty1 - ty0, packed(Math.min(1, gl), Math.min(1, gl), ultCd <= 0 ? 0.15 + 0.15 * Math.sin(t * 0.15) : 0, 5, 0));
			} else if (gl > 0.002) {
				int gx1 = (int) Math.round(tx0 + (tx1 - tx0) * Math.min(1, gl));
				g.fillGradient((int) Math.round(tx0), (int) Math.round(ty0), gx1, (int) Math.round(ty1), argb(0xFFE69A, a), argb(0xC88A20, a));
			}
			if (ultCd <= 0) lit(g, "bloom", tx1, (ty0 + ty1) / 2, (ty1 - ty0) * 5, argb(0xFFD070, (0.35 + 0.25 * Math.sin(t * 0.12)) * a));
		} else chargeTrack(g, liquid, a, t, pt, tx0, ty0, tx1, ty1, W, H, y);

		// above the bar: how much elixir there is, and beside it (sliding in) the terminal's "ready" tag
		String num = Math.round(cur) + " / " + Math.round(max);
		int tw = mc.font.width(num);
		double ts = 0.75, icon = 9;
		double rg = cstate < 0 ? 0 : prevReady + (readyGlow - prevReady) * pt;
		String tag = "✦ TERMINAL READY ✦";
		double rs = 0.6, gap = 6, tagW = mc.font.width(tag) * rs;
		double total = tw * ts + (gap + tagW) * rg;
		double ix = x + W / 2 - total / 2, iy = y + (full ? 0.29 : 0.285) * H - icon - 1;
		double ty = iy + icon / 2 - 3;
		Matrix3x2fStack tm = g.pose();
		tm.pushMatrix();
		tm.translate((float) ix, (float) ty);
		tm.scale((float) ts, (float) ts);
		g.text(mc.font, num, 0, 0, argb(mix(c, 0xFFFFFF, 0.7), a), true);
		tm.popMatrix();
		if (rg > 0.02) {
			double tx = ix + tw * ts + gap * rg;
			tm.pushMatrix();
			tm.translate((float) tx, (float) (ty + (9 * ts - 9 * rs) / 2));
			tm.scale((float) rs, (float) rs);
			g.text(mc.font, tag, 0, 0, argb(mix(0xFFC040, 0xFFFFFF, 0.3 + 0.3 * Math.sin(t * 0.2)), rg * a), true);
			tm.popMatrix();
		}
	}

	/** the terminal charge track: gold liquid that fills as you hit things, a pale trail where it drained, embers off the
	 *  edge while it's filling, a slow red throb while it drains, a blaze of light and orbiting sparks when it's ready,
	 *  grey and dim while an enemy's terminal has it locked, and a shockwave when you pop it */
	static void chargeTrack(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline liquid, double a, double t, float pt,
			double tx0, double ty0, double tx1, double ty1, double W, double H, double y) {
		double f = cPrev + (cShown - cPrev) * pt, tr = Math.max(f, cTrail);
		double rg = prevReady + (readyGlow - prevReady) * pt, bu = prevBurst + (burst - prevBurst) * pt, pw = prevPop + (popWave - prevPop) * pt;
		double th = ty1 - ty0, tw = tx1 - tx0, cy = (ty0 + ty1) / 2;
		boolean draining = cstate == 2, locked = cstate == 4, ready = cstate == 3, none = cstate == 0;
		if (none) {
			// no terminal yet: just the empty groove
			rect(g, (int) Math.round(tx0), (int) Math.round(ty0), (int) Math.round(tx1), (int) Math.round(ty1), argb(0x1A1208, 0.35 * a));
			return;
		}
		// behind it: a warm halo that grows with the charge (and blazes when ready)
		if (f > 0.02) lit(g, "bloom", tx0 + tw * f / 2, cy, tw * (0.25 + 0.5 * f), argb(locked ? 0x8A8A8A : 0xFFB030, (0.05 + 0.10 * f + 0.25 * rg) * a));
		double shimmer = ready ? 0.25 + 0.25 * Math.sin(t * 0.25) : 0.6 * cGain;
		double throb = draining ? 0.5 + 0.5 * Math.sin(t * 0.22) : 0;
		if (liquid != null && a > 0.5) {
			blitShader(g, liquid, tx0, ty0, tw, th, packed(f, tr, Math.min(1, shimmer), 5, throb));
		} else {
			if (tr > f) rect(g, (int) Math.round(tx0 + tw * f), (int) Math.round(ty0), (int) Math.round(tx0 + tw * tr), (int) Math.round(ty1), argb(0xFFF0C8, 0.55 * a));
			if (f > 0.002) g.fillGradient((int) Math.round(tx0), (int) Math.round(ty0), (int) Math.round(tx0 + tw * f), (int) Math.round(ty1), argb(0xFFE69A, a), argb(0xC88A20, a));
		}
		// locked by an enemy terminal: greyed over, with a slow dim pulse
		if (locked) rect(g, (int) Math.round(tx0), (int) Math.round(ty0), (int) Math.round(tx1), (int) Math.round(ty1), argb(0x2A2A30, (0.55 + 0.1 * Math.sin(t * 0.1)) * a));
		// tick marks every quarter, so you can read it at a glance
		for (int q = 1; q < 4; q++) {
			int qx = (int) Math.round(tx0 + tw * q / 4.0);
			rect(g, qx, (int) Math.round(ty0), qx + 1, (int) Math.round(ty1), argb(f >= q / 4.0 ? 0xFFF4D0 : 0x000000, (f >= q / 4.0 ? 0.35 : 0.3) * a));
		}
		double ex = tx0 + tw * f;
		if (!ready && f > 0.003 && f < 0.999) {
			// the leading edge: hot while filling, red and guttering while draining
			int ec = draining ? mix(0xFF5020, 0xFF2010, throb) : 0xFFE080;
			lit(g, "bloom", ex, cy, th * (4 + 3 * cGain), argb(ec, (0.45 + 0.4 * cGain) * a * (locked ? 0.3 : 1)));
			lit(g, "bloom", ex, cy, th * 1.6, argb(0xFFFFFF, (0.35 + 0.5 * cGain) * a * (locked ? 0.3 : 1)));
			if (!locked) {
				// embers lifting off the edge while it's filling, sinking while it drains
				for (int k = 0; k < 3; k++) {
					double ph = ((t * 0.03) + k / 3.0) % 1;
					double ey = draining ? cy + ph * th * 3 : cy - ph * th * 4;
					double exx = ex - th * (0.5 + 1.5 * Math.sin(k * 2.1 + t * 0.05));
					lit(g, "mote", exx, ey, th * 0.9 * (1 - ph), argb(draining ? 0xFF4A20 : 0xFFD27A, (1 - ph) * 0.8 * a));
				}
			}
		}
		if (rg > 0.01) {
			// ready: the track blazes, light sweeps along it, sparks orbit its ends and the frame catches the glow
			double sweep = (t * 0.022) % 1.3 - 0.15;
			if (sweep > 0 && sweep < 1) lit(g, "bloom", tx0 + tw * sweep, cy, th * 5, argb(0xFFFFFF, 0.5 * rg * a));
			for (int s = 0; s < 2; s++) {
				double end = s == 0 ? tx0 : tx1;
				lit(g, "bloom", end, cy, th * (6 + 2 * Math.sin(t * 0.15 + s)), argb(0xFFC040, 0.55 * rg * a));
				for (int k = 0; k < 3; k++) {
					double ang = t * 0.09 * (s == 0 ? 1 : -1) + k * Math.PI * 2 / 3;
					double r = th * 2.2;
					litRot(g, "sparkle", end + Math.cos(ang) * r, cy + Math.sin(ang) * r * 0.6, th * 2.2, t * 0.05 + k, argb(0xFFF0B0, 0.75 * rg * a));
				}
			}
			lit(g, "bloom", tx0 + tw / 2, cy, tw * 0.9, argb(0xFFB030, 0.12 * rg * (0.7 + 0.3 * Math.sin(t * 0.12)) * a));
		}
		// the moment it fills: a flash that rolls out from the track
		if (bu > 0.01) {
			double k = 1 - bu;
			lit(g, "bloom", tx0 + tw / 2, cy, tw * (0.6 + 1.2 * k), argb(0xFFD070, 0.6 * bu * a));
			lit(g, "halo", tx0 + tw / 2, cy, tw * (0.3 + 1.0 * k), argb(0xFFF0C0, 0.5 * bu * a));
		}
		// popping it: a crimson-gold shockwave out of the track
		if (pw > 0.01) {
			double k = 1 - pw;
			lit(g, "halo", tx0 + tw / 2, cy, tw * (0.4 + 1.6 * k), argb(0xFF5030, 0.6 * pw * a));
			lit(g, "bloom", tx0 + tw / 2, cy, tw * (0.5 + 0.8 * k), argb(0xFFE0A0, 0.45 * pw * a));
		}
	}

	static void rect(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int c) {
		if (x1 > x0 && y1 > y0) g.fillGradient(x0, y0, x1, y1, c, c);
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
