package dev.authoritysmp.mod.tree;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.Random;

import static dev.authoritysmp.mod.tree.SkillScreen.argb;
import static dev.authoritysmp.mod.tree.SkillScreen.hash;
import static dev.authoritysmp.mod.tree.SkillScreen.mix;
import static dev.authoritysmp.mod.tree.SkillScreen.tex;

/**
 * Choosing your patron (/patron): the five authorities as big glowing emblems in deep space, in the skill tree's style.
 * Clicking one plays its own full-screen animation (Wrath's blood and heartbeat, Heat's fire and frost, Sky's
 * lightning and wind, Life's growing vines, Corruption's creeping void) that collapses into a white flash and opens
 * straight into the skill tree.
 */
public final class PatronScreen extends Screen {
	/** the five authorities: name, colour, emblem texture, what it does */
	record Patron(int id, String name, int rgb, String emblem, String line1, String line2) {}

	static final Patron[] PATRONS = {
			new Patron(1, "WRATH", 0xFF3030, "emblem_wrath", "Manipulate rage and cause", "bursts of adrenaline."),
			new Patron(2, "HEAT", 0xFFA42B, "emblem_heat", "Control the temperature, creating", "effects either hot or cold."),
			new Patron(3, "SKY", 0x9FDCFF, "emblem_sky", "Quick movement and agility, while", "keeping distance and damage."),
			new Patron(4, "LIFE", 0x6BFF6B, "emblem_life", "Tilt the balance of life and", "control nature."),
			new Patron(5, "CORRUPTION", 0xB060FF, "emblem_corruption", "Spread numerous disorienting", "and deadly effects."),
	};

	static final int INTRO = 34, CHOOSE = 72, HOLD_MAX = 160;

	TreeData data;
	/** the tree the server sends back after the choice (opened once the animation is over) */
	TreeData chosenTree;
	int age, hovered = -1, lastHovered = -1;
	/** which card was picked (-1: none yet) and ticks since */
	int chosen = -1, chooseAge;
	boolean handedOff;
	final double[][] stars = new double[220][4];
	final double[] hoverAmt = new double[5];

	public PatronScreen(TreeData d) {
		super(Component.literal("Choose your Authority"));
		this.data = d;
		Random r = new Random(4242);
		for (double[] s : stars) {
			s[0] = r.nextDouble();
			s[1] = r.nextDouble();
			s[2] = 0.3 + r.nextDouble() * 0.7;
			s[3] = r.nextDouble() * 100;
		}
	}

	/** tree data from the server while this is open: once an authority is set, keep it for the hand-off */
	void update(TreeData d) {
		if (d.mine != 0) chosenTree = d;
		else data = d;
	}

	// ------------------------------------------------------------------ lifecycle

	@Override
	protected void init() {
		if (age > 0) return;
		TreeSounds.muteWorld();
		TreeSounds.play("block.respawn_anchor.charge", 0.5f, 1.3f);
		TreeSounds.play("block.amethyst_block.resonate", 0.8f, 0.7f);
		TreeSounds.play("item.trident.riptide_1", 0.35f, 1.1f);
	}

	@Override
	public void removed() {
		if (handedOff) return;
		TreeSounds.restoreWorld();
		SkillScreen.send(new byte[]{2});
	}

	@Override
	public boolean isPauseScreen() { return false; }

	@Override
	public boolean shouldCloseOnEsc() { return chosen < 0; }

	@Override
	public void tick() {
		age++;
		for (int i = 0; i < 5; i++) hoverAmt[i] += ((i == hovered && chosen < 0 ? 1 : 0) - hoverAmt[i]) * 0.3;
		if (chosen < 0) {
			if (age > INTRO) TreeSounds.ambience(age);
			if (age >= 6 && age <= 6 + 4 * 4 && (age - 6) % 4 == 0) TreeSounds.play("block.amethyst_block.chime", 0.6f, 0.8f + (age - 6) * 0.03f);
			if (hovered != lastHovered) {
				if (hovered >= 0) TreeSounds.play("block.amethyst_block.hit", 0.45f, 1.2f + hovered * 0.1f);
				lastHovered = hovered;
			}
			return;
		}
		chooseAge++;
		sounds(PATRONS[chosen].id(), chooseAge);
		if (chooseAge >= CHOOSE) {
			if (chosenTree != null) {
				handedOff = true;
				Minecraft.getInstance().gui.setScreen(new SkillScreen(chosenTree, true));
			} else if (chooseAge > HOLD_MAX) {
				handedOff = false;
				onClose();
			}
		}
	}

	/** each authority's sound as its animation plays */
	static void sounds(int id, int t) {
		if (t == 60) {
			TreeSounds.play("block.beacon.activate", 0.8f, 1.2f);
			TreeSounds.play("block.amethyst_cluster.break", 0.9f, 0.7f);
			TreeSounds.play("item.trident.thunder", 0.35f, 1.6f);
		}
		switch (id) {
			case 1 -> {
				if (t == 1) TreeSounds.play("entity.warden.sonic_charge", 0.6f, 0.8f);
				for (int b : BEATS) if (t == b) TreeSounds.play("entity.warden.heartbeat", 1f, 0.7f + t * 0.006f);
				if (t == 20) TreeSounds.play("entity.elder_guardian.curse", 0.35f, 1.4f);
			}
			case 2 -> {
				if (t == 1) TreeSounds.play("item.firecharge.use", 0.8f, 0.7f);
				if (t == 14) TreeSounds.play("entity.blaze.shoot", 0.7f, 0.6f);
				if (t == 26) TreeSounds.play("block.glass.break", 0.6f, 1.4f);
				if (t == 38) TreeSounds.play("entity.ghast.shoot", 0.5f, 0.6f);
				if (t % 10 == 5 && t < 55) TreeSounds.play("block.fire.ambient", 0.8f, 0.8f);
			}
			case 3 -> {
				if (t == 1) TreeSounds.play("item.elytra.flying", 0.35f, 1.4f);
				for (int b : BOLTS) if (t == b) TreeSounds.play("entity.lightning_bolt.thunder", 0.22f, 1.4f + (b % 3) * 0.15f);
				if (t == 12) TreeSounds.play("entity.lightning_bolt.impact", 0.6f, 1f);
			}
			case 4 -> {
				if (t == 1) TreeSounds.play("block.cherry_leaves.place", 1f, 0.7f);
				if (t % 6 == 3 && t < 50) TreeSounds.play("block.azalea_leaves.place", 0.8f, 0.6f + t * 0.012f);
				if (t == 30) TreeSounds.play("block.amethyst_block.resonate", 0.8f, 1.6f);
				if (t == 44) TreeSounds.play("entity.player.levelup", 0.4f, 1.5f);
			}
			case 5 -> {
				if (t == 1) TreeSounds.play("entity.warden.emerge", 0.4f, 0.6f);
				if (t == 16) TreeSounds.play("block.sculk_shrieker.shriek", 0.4f, 0.6f);
				if (t % 9 == 4 && t < 55) TreeSounds.play("block.sculk.spread", 0.9f, 0.5f);
				if (t == 40) TreeSounds.play("entity.enderman.stare", 0.4f, 0.5f);
			}
			default -> { }
		}
	}

	static final int[] BEATS = {14, 26, 36, 44, 51};
	static final int[] BOLTS = {10, 16, 21, 26, 30, 34, 38, 41, 44, 47, 50, 53};

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		if (chosen >= 0 || age < INTRO - 6) return true;
		int i = pick(e.x(), e.y());
		if (i < 0) return true;
		chosen = i;
		chooseAge = 0;
		SkillScreen.send(new byte[]{4, (byte) PATRONS[i].id()});
		TreeSounds.play("block.beacon.power_select", 0.9f, 1.1f);
		TreeSounds.play("block.amethyst_cluster.break", 0.9f, 0.9f);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (chosen >= 0) return true;
		return super.keyPressed(e);
	}

	/** where card i sits (centre x, y) and its size, before any choosing */
	double cardSize() { return Math.max(48, Math.min((width - 16 * 6) / 5.0, height * 0.46)); }

	double cardX(int i) {
		double s = cardSize(), gap = Math.min(22, (width - s * 5) / 6);
		return width / 2.0 + (i - 2) * (s + gap);
	}

	double cardY() { return height * 0.47; }

	int pick(double mx, double my) {
		double s = cardSize();
		for (int i = 0; i < 5; i++) {
			if (Math.abs(mx - cardX(i)) < s * 0.5 && Math.abs(my - cardY()) < s * 0.62) return i;
		}
		return -1;
	}

	// ------------------------------------------------------------------ drawing helpers

	void img(GuiGraphicsExtractor g, com.mojang.blaze3d.pipeline.RenderPipeline pipe, String name, double cx, double cy, double size, double rot, int color) {
		if ((color >>> 24) < 2 || size < 0.6) return;
		if (cx + size < 0 || cy + size < 0 || cx - size > width || cy - size > height) return;
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate((float) cx, (float) cy);
		if (rot != 0) m.rotate((float) rot);
		m.scale((float) (size / 64.0), (float) (size / 64.0));
		int ts = SkillScreen.texSize(name);
		g.blit(pipe, tex(name), -32, -32, 0f, 0f, 64, 64, ts, ts, ts, ts, color);
		m.popMatrix();
	}

	void lit(GuiGraphicsExtractor g, String name, double cx, double cy, double size, int color) { img(g, SkillScreen.LIGHT, name, cx, cy, size, 0, color); }

	void litRot(GuiGraphicsExtractor g, String name, double cx, double cy, double size, double rot, int color) { img(g, SkillScreen.LIGHT, name, cx, cy, size, rot, color); }

	void beam(GuiGraphicsExtractor g, double x1, double y1, double x2, double y2, double th, int color) {
		double dx = x2 - x1, dy = y2 - y1, len = Math.hypot(dx, dy);
		if (len < 0.5 || th < 0.3 || (color >>> 24) < 2) return;
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate((float) x1, (float) y1);
		m.rotate((float) Math.atan2(dy, dx));
		m.scale((float) (len / 64.0), (float) (th / 32.0));
		g.blit(SkillScreen.LIGHT, tex("beam"), 0, -16, 0f, 0f, 64, 32, 64, 32, 64, 32, color);
		m.popMatrix();
	}

	/** a dark (normally blended) stroke: blood, void */
	void stroke(GuiGraphicsExtractor g, double x1, double y1, double x2, double y2, double th, int color) {
		double dx = x2 - x1, dy = y2 - y1, len = Math.hypot(dx, dy);
		if (len < 0.5 || th < 0.3 || (color >>> 24) < 2) return;
		Matrix3x2fStack m = g.pose();
		m.pushMatrix();
		m.translate((float) x1, (float) y1);
		m.rotate((float) Math.atan2(dy, dx));
		m.scale((float) (len / 64.0), (float) (th / 32.0));
		g.blit(RenderPipelines.GUI_TEXTURED, tex("beam"), 0, -16, 0f, 0f, 64, 32, 64, 32, 64, 32, color);
		m.popMatrix();
	}

	/** big text in the tree's title font, through a throwaway skill screen's renderer */
	void title(GuiGraphicsExtractor g, String text, double cx, double cy, double em, int rgb, double a, double t) {
		if (font2 == null) font2 = new SkillScreen();
		font2.width = width;
		font2.height = height;
		font2.fancyText(g, text, cx, cy, em, rgb, a, 0.2, 1, t, true);
	}

	SkillScreen font2;

	static double ease(double x) {
		x = Math.max(0, Math.min(1, x));
		return x * x * (3 - 2 * x);
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		double t = age + pt;
		double intro = Math.min(1, t / 12.0);
		double ct = chosen < 0 ? -1 : chooseAge + pt;
		Patron cp = chosen < 0 ? null : PATRONS[chosen];
		int theme = cp == null ? 0x6F9FFF : cp.rgb();

		// screen shake (heartbeats, lightning, collapse)
		double shake = cp == null ? 0 : shakeAt(cp.id(), ct);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		if (shake > 0.05) pose.translate((float) ((hash(ct * 3.1) - 0.5) * shake * 2), (float) ((hash(ct * 5.7 + 9) - 0.5) * shake * 2));

		// deep space, sinking in from the world; tinted towards the chosen authority
		double tint = cp == null ? 0 : ease(ct / 16);
		int top = mix(0x0B1631, mix(theme, 0x000000, 0.75), tint), bot = mix(0x050913, mix(theme, 0x000000, 0.9), tint);
		g.fillGradient(-20, -20, width + 20, height + 20, argb(top, intro * 0.97), argb(bot, intro * 0.97));
		double diag = Math.hypot(width, height);
		for (int i = 0; i < 6; i++) {
			double px = width * (0.5 + 0.45 * Math.cos(i * 2.1 + t * 0.0015)), py = height * (0.5 + 0.4 * Math.sin(i * 1.7 + t * 0.001));
			int c = cp != null ? theme : i % 2 == 0 ? 0x3C6FE0 : 0x7A4FD0;
			lit(g, "bloom", px, py, diag * 0.6, argb(c, 0.09 * intro));
		}
		for (double[] s : stars) {
			double px = s[0] * width, py = s[1] * height;
			if (cp != null) {
				// stars stream out from the middle as the choice takes hold
				double k = 1 + ease(ct / 40) * 0.8 * s[2];
				px = width / 2.0 + (px - width / 2.0) * k;
				py = height / 2.0 + (py - height / 2.0) * k;
			}
			double tw = 0.45 + 0.55 * Math.sin(t * 0.05 + s[3]);
			lit(g, "twinkle", px, py, 2 + s[2] * 4, argb(cp == null ? 0xCFE0FF : mix(theme, 0xFFFFFF, 0.5), (0.2 + 0.6 * tw * s[2]) * intro));
		}

		// light rays from the middle
		for (int i = 0; i < 8; i++) {
			double ang = i * Math.PI / 4 + t * 0.002;
			beam(g, width / 2.0, height / 2.0, width / 2.0 + Math.cos(ang) * diag, height / 2.0 + Math.sin(ang) * diag, 40, argb(theme, 0.04 * intro));
		}

		if (cp != null) theme(g, cp, ct, t);

		// the cards
		for (int i = 0; i < 5; i++) drawCard(g, i, t, ct, mx, my);

		if (cp != null) collapse(g, cp, ct, t);

		// title and hint
		double ta = intro * (cp == null ? 1 : Math.max(0, 1 - ct / 10));
		if (ta > 0.01) {
			title(g, "Choose your Authority", width / 2.0, height * 0.1, 17, 0x8FC0FF, ta, t);
			g.centeredText(font, "Pick the power you will wield. You can switch later in the skill tree.", width / 2, (int) (height * 0.1 + 16), argb(0x8FA3C0, ta));
		}
		// dark edges
		g.blit(RenderPipelines.GUI_TEXTURED, SkillScreen.VIGNETTE, -20, -20, 0f, 0f, width + 40, height + 40, width + 40, height + 40, argb(0x000000, 0.75 * intro));

		// the white flash at the end that opens into the skill tree
		if (cp != null && ct > 56) g.fill(-20, -20, width + 20, height + 20, argb(0xFFFFFF, Math.min(0.97, Math.pow((ct - 56) / 12, 1.6))));
		pose.popMatrix();
	}

	static double shakeAt(int id, double ct) {
		double s = 0;
		if (ct > 54) s += Math.min(6, (ct - 54) * 0.9);
		if (id == 1) for (int b : BEATS) if (ct >= b) s += 5 * Math.exp(-(ct - b) * 0.4);
		if (id == 3) for (int b : BOLTS) if (ct >= b) s += 3 * Math.exp(-(ct - b) * 0.6);
		if (id == 5 && ct > 20) s += 0.8 + 0.6 * Math.sin(ct * 0.9);
		if (id == 2 && ct > 10) s += 0.6;
		return s;
	}

	/** one authority card: a dark panel in its colour, the emblem glowing in it, its name and what it does */
	void drawCard(GuiGraphicsExtractor g, int i, double t, double ct, int mx, int my) {
		Patron p = PATRONS[i];
		double s = cardSize(), x = cardX(i), y = cardY();
		// coming in: one after another, dropping into place with a flash
		double in = ease((t - 6 - i * 4) / 10.0);
		if (in <= 0) return;
		double a = in, scale = 0.7 + 0.3 * in;
		y += (1 - in) * 30;
		boolean me = chosen == i;
		if (chosen < 0) {
			y += Math.sin(t * 0.05 + i * 1.3) * 2.5;
			if (age >= INTRO - 6) hovered = pick(mx, my);
			scale *= 1 + 0.07 * hoverAmt[i];
			y -= 6 * hoverAmt[i];
		} else if (!me) {
			// the others are flung away and fade
			double f = ease(ct / 14);
			double dir = i < chosen ? -1 : 1;
			x += dir * f * width * 0.5;
			y += (hash(i * 3.3) - 0.3) * f * 60;
			a *= 1 - f;
			scale *= 1 - 0.3 * f;
			if (a < 0.02) return;
		} else {
			// the chosen one rises to the middle and grows; the card falls away and the emblem is left
			double f = ease(ct / 18);
			x += (width / 2.0 - x) * f;
			y += (height * 0.5 - y) * f;
			scale *= 1 + 1.1 * f;
		}
		double w = s * scale, h = s * 1.22 * scale, hv = me ? 1 : hoverAmt[i];
		double panel = me ? Math.max(0, 1 - ct / 12) : 1;
		int c = p.rgb();
		// the panel
		if (panel > 0.01) {
			int x0 = (int) (x - w / 2), y0 = (int) (y - h / 2), x1 = (int) (x + w / 2), y1 = (int) (y + h / 2);
			lit(g, "bloom", x, y, w * (2.2 + hv * 0.6), argb(c, (0.18 + 0.2 * hv) * a * panel));
			g.fillGradient(x0, y0, x1, y1, argb(mix(c, 0x050913, 0.82), 0.92 * a * panel), argb(mix(c, 0x02030A, 0.94), 0.95 * a * panel));
			int edge = argb(mix(c, 0xFFFFFF, 0.25 + 0.4 * hv), (0.55 + 0.45 * hv) * a * panel);
			g.fill(x0, y0, x1, y0 + 1, edge);
			g.fill(x0, y1 - 1, x1, y1, edge);
			g.fill(x0, y0, x0 + 1, y1, edge);
			g.fill(x1 - 1, y0, x1, y1, edge);
			// corner glints
			for (int k = 0; k < 4; k++) {
				double cx2 = k % 2 == 0 ? x0 : x1, cy2 = k < 2 ? y0 : y1;
				litRot(g, "sparkle", cx2, cy2, 10 + 8 * hv, t * 0.02, argb(mix(c, 0xFFFFFF, 0.6), (0.5 + 0.5 * hv) * a * panel));
			}
		}
		// behind the emblem: a turning ornate ring and a flare, stronger on hover
		double ey = y - h * 0.1 * (me ? panel : 1), es = w * 0.82;
		litRot(g, "ornate", x, ey, es * 1.25, t * 0.006 + i, argb(c, (0.18 + 0.35 * hv) * a));
		litRot(g, "flare", x, ey, es * (1.3 + 0.4 * hv), -t * 0.004, argb(mix(c, 0xFFFFFF, 0.3), (0.12 + 0.35 * hv) * a));
		lit(g, "bloom", x, ey, es * 1.1, argb(c, (0.3 + 0.3 * hv) * a));
		// the emblem itself, and a brighter copy over it that breathes
		double breathe = 0.5 + 0.5 * Math.sin(t * 0.07 + i);
		img(g, RenderPipelines.GUI_TEXTURED, p.emblem(), x, ey, es, Math.sin(t * 0.02 + i) * 0.03, argb(0xFFFFFF, a));
		img(g, SkillScreen.LIGHT, p.emblem(), x, ey, es, Math.sin(t * 0.02 + i) * 0.03, argb(0xFFFFFF, (0.15 + 0.2 * breathe + 0.35 * hv + (me ? 0.4 * ease(ct / 30) : 0)) * a));
		// name and what it does
		double ta = a * (me ? panel : 1);
		if (ta > 0.02) {
			title(g, p.name(), x, y + h * 0.33, Math.max(8, Math.min(14, w * 0.11)), c, ta, t);
			if (w > 70) {
				int col = argb(mix(c, 0xFFFFFF, 0.55), ta * (0.65 + 0.35 * hv));
				g.centeredText(font, p.line1(), (int) x, (int) (y + h / 2 + 6), col);
				g.centeredText(font, p.line2(), (int) x, (int) (y + h / 2 + 16), col);
			}
		}
		if (chosen < 0 && hv > 0.05) {
			g.centeredText(font, "Click to choose", (int) x, (int) (y + h / 2 + 30), argb(0xFFFFFF, hv * (0.6 + 0.4 * Math.sin(t * 0.25))));
		}
	}

	/** the chosen authority's own screen animation, behind its emblem */
	void theme(GuiGraphicsExtractor g, Patron p, double ct, double t) {
		double cx = width / 2.0, cy = height / 2.0, diag = Math.hypot(width, height);
		double grow = ease(ct / 40);
		switch (p.id()) {
			case 1 -> {
				// WRATH: the screen floods with blood. Veins crawl in from the edges, blood runs down from the top,
				// and every heartbeat throbs red through everything
				double beat = 0;
				for (int b : BEATS) if (ct >= b) beat = Math.max(beat, Math.exp(-(ct - b) * 0.35));
				g.fill(-20, -20, width + 20, height + 20, argb(0x5A0000, 0.25 * grow + 0.3 * beat));
				for (int v = 0; v < 16; v++) {
					double ang = v * Math.PI * 2 / 16 + hash(v) * 0.3, prog = ease((ct - 4 - hash(v * 2.3) * 10) / 34);
					double px = cx + Math.cos(ang) * diag * 0.6, py = cy + Math.sin(ang) * diag * 0.6;
					int segs = 14;
					for (int k = 0; k < segs * prog; k++) {
						double f0 = (double) k / segs, f1 = (double) (k + 1) / segs;
						double r0 = diag * 0.6 * (1 - f0 * 0.75), r1 = diag * 0.6 * (1 - f1 * 0.75);
						double j0 = (hash(v * 10 + k) - 0.5) * 0.25, j1 = (hash(v * 10 + k + 1) - 0.5) * 0.25;
						double x0 = cx + Math.cos(ang + j0) * r0, y0 = cy + Math.sin(ang + j0) * r0;
						double x1 = cx + Math.cos(ang + j1) * r1, y1 = cy + Math.sin(ang + j1) * r1;
						double th = (9 - k * 0.45) * (1 + beat * 0.6);
						stroke(g, x0, y0, x1, y1, th * 1.8, argb(0x2A0000, 0.8));
						beam(g, x0, y0, x1, y1, th, argb(0xD01010, 0.85));
						beam(g, x0, y0, x1, y1, th * 0.35, argb(0xFF8070, 0.5 + 0.5 * beat));
						if (k % 4 == 2) {
							// a branch off the vein
							double ba = ang + j1 + (hash(v * 7 + k) > 0.5 ? 0.6 : -0.6);
							beam(g, x1, y1, x1 + Math.cos(ba) * r1 * 0.12, y1 + Math.sin(ba) * r1 * 0.12, th * 0.6, argb(0xB00808, 0.8));
						}
					}
				}
				for (int d = 0; d < 34; d++) {
					double x = hash(d * 1.7) * width, len = height * 0.55 * ease((ct - hash(d) * 18) / 30) * (0.4 + hash(d * 9.1));
					stroke(g, x, -4, x, len, 4 + hash(d * 3) * 5, argb(0x3A0000, 0.85));
					beam(g, x, -4, x, len, 2 + hash(d * 3) * 3, argb(0xC00A0A, 0.9));
					lit(g, "bloom", x, len, 10, argb(0xFF2020, 0.6));
				}
				lit(g, "bloom", cx, cy, diag * (0.4 + beat * 0.3), argb(0xFF0000, 0.25 + 0.4 * beat));
				for (int q = 0; q < 3; q++) {
					double f = (ct * 0.03 + q / 3.0) % 1;
					lit(g, "ringline", cx, cy, 60 + diag * f, argb(0xFF2020, 0.5 * (1 - f) * grow));
				}
			}
			case 2 -> {
				// HEAT: fire roars up from below and frost falls from above; rings of flame break off the emblem
				g.fillGradient(-20, (int) (height * (1 - 0.7 * grow)), width + 20, height + 20, argb(0xFF5A00, 0), argb(0xFF6A10, 0.45 * grow));
				g.fillGradient(-20, -20, width + 20, (int) (height * 0.35 * grow), argb(0x6FC8FF, 0.25 * grow), argb(0x6FC8FF, 0));
				for (int e = 0; e < 140; e++) {
					double h1 = hash(e * 1.31), h2 = hash(e * 2.77), cyc = 30 + 30 * h2;
					double f = ((ct + h1 * cyc) % cyc) / cyc;
					if (ct < h1 * 20) continue;
					double x = h1 * width + Math.sin(ct * 0.15 + e) * 18 * f, y = height + 10 - f * height * (0.6 + 0.6 * h2);
					int col = e % 3 == 0 ? 0xFFE080 : e % 3 == 1 ? 0xFF8A20 : 0xFF4A10;
					lit(g, "mote", x, y, 3 + 5 * h2 * (1 - f), argb(col, (1 - f) * 0.95));
					if (e % 5 == 0) lit(g, "bloom", x, y, 18 * (1 - f), argb(0xFF6A10, 0.5 * (1 - f)));
				}
				for (int s = 0; s < 46; s++) {
					double h1 = hash(s * 4.1 + 3), cyc = 60;
					double f = ((ct + h1 * cyc) % cyc) / cyc;
					double x = h1 * width + Math.sin(ct * 0.05 + s) * 10, y = -10 + f * height * 0.55;
					litRot(g, "sparkle", x, y, 6 + 6 * hash(s), ct * 0.05 + s, argb(0xBFE8FF, (1 - f) * 0.8 * grow));
				}
				for (int q = 0; q < 4; q++) {
					double f = ((ct - 8) * 0.025 + q / 4.0) % 1;
					if (ct < 8) continue;
					lit(g, "ringline", cx, cy, 80 + diag * 0.9 * f, argb(q % 2 == 0 ? 0xFF8A20 : 0x8FD8FF, 0.6 * (1 - f)));
				}
				litRot(g, "flare", cx, cy, diag * 0.6 * grow, ct * 0.02, argb(0xFFB040, 0.5 * grow));
				litRot(g, "flare", cx, cy, diag * 0.45 * grow, -ct * 0.03, argb(0x9FDCFF, 0.35 * grow));
			}
			case 3 -> {
				// SKY: the wind tears across the screen and lightning strikes all around
				for (int w = 0; w < 60; w++) {
					double h1 = hash(w * 1.9), sp = 0.04 + 0.05 * hash(w * 3.7);
					double f = (h1 + ct * sp) % 1, y = hash(w * 7.3) * height, x = -width * 0.3 + f * width * 1.6;
					beam(g, x, y, x + 40 + 120 * hash(w), y + 6, 1 + 2 * hash(w * 2), argb(0xCFEFFF, 0.35 * grow * Math.sin(Math.PI * f)));
				}
				for (int k = 0; k < 40; k++) {
					// feathers of light drifting down
					double h1 = hash(k * 5.3), cyc = 70;
					double f = ((ct + h1 * cyc) % cyc) / cyc;
					double x = h1 * width + Math.sin(ct * 0.08 + k) * 25, y = -10 + f * (height + 20);
					litRot(g, "sparkle", x, y, 5 + 4 * hash(k), Math.sin(ct * 0.1 + k), argb(0xFFFFFF, 0.7 * grow));
				}
				for (int b = 0; b < BOLTS.length; b++) {
					double age2 = ct - BOLTS[b];
					if (age2 < 0 || age2 > 5) continue;
					double fade = 1 - age2 / 5;
					g.fill(-20, -20, width + 20, height + 20, argb(0xDDF2FF, 0.25 * fade * fade));
					double sx = hash(b * 2.3) * width, ex = b % 3 == 0 ? cx : hash(b * 6.1) * width, ey = b % 3 == 0 ? cy : height * (0.6 + 0.4 * hash(b));
					double px = sx, py = -10;
					int n = 12;
					for (int k = 1; k <= n; k++) {
						double f = (double) k / n;
						double nx = sx + (ex - sx) * f + (k == n ? 0 : (hash(b * 31 + k) - 0.5) * 70);
						double ny = -10 + (ey + 10) * f;
						beam(g, px, py, nx, ny, 16, argb(0x6FB8FF, 0.6 * fade));
						beam(g, px, py, nx, ny, 4, argb(0xFFFFFF, fade));
						if (k % 4 == 2) beam(g, nx, ny, nx + (hash(b + k) - 0.5) * 120, ny + 50, 2, argb(0xBFE0FF, 0.8 * fade));
						px = nx;
						py = ny;
					}
					lit(g, "bloom", ex, ey, 140, argb(0x9FD8FF, fade));
				}
				lit(g, "bloom", cx, cy, diag * 0.5 * grow, argb(0x8FD0FF, 0.3 * grow));
			}
			case 4 -> {
				// LIFE: vines grow in from every side, curling towards the emblem and blooming, petals drift in
				lit(g, "bloom", cx, cy, diag * 0.7 * grow, argb(0x30FF60, 0.3 * grow));
				for (int v = 0; v < 12; v++) {
					double ang = v * Math.PI * 2 / 12 + 0.2, prog = ease((ct - 2 - hash(v) * 8) / 36);
					int segs = 40;
					double px = cx + Math.cos(ang) * diag * 0.62, py = cy + Math.sin(ang) * diag * 0.62;
					for (int k = 1; k <= segs * prog; k++) {
						double f = (double) k / segs;
						double r = diag * 0.62 * (1 - f * 0.8), a2 = ang + Math.sin(f * 7 + v) * 0.25 * (1 - f) + f * 0.8;
						double nx = cx + Math.cos(a2) * r, ny = cy + Math.sin(a2) * r;
						double th = 7 * (1 - f * 0.6);
						stroke(g, px, py, nx, ny, th * 1.6, argb(0x0A2A0A, 0.7));
						beam(g, px, py, nx, ny, th, argb(0x40D040, 0.9));
						if (k % 5 == 0) {
							double la = a2 + (k % 10 == 0 ? 1.4 : -1.4);
							beam(g, nx, ny, nx + Math.cos(la) * 14, ny + Math.sin(la) * 14, 5, argb(0x7CFF7C, 0.9));
							lit(g, "bloom", nx, ny, 12, argb(0x9CFF9C, 0.5));
						}
						px = nx;
						py = ny;
					}
					if (prog > 0.95) litRot(g, "sparkle", px, py, 24, ct * 0.05, argb(0xEFFFEF, 0.9));
				}
				for (int k = 0; k < 70; k++) {
					double h1 = hash(k * 3.9), cyc = 50 + 30 * h1;
					double f = ((ct + h1 * cyc) % cyc) / cyc;
					double ang = h1 * Math.PI * 2 + f * 2.2, r = diag * 0.55 * (1 - f);
					lit(g, "mote", cx + Math.cos(ang) * r, cy + Math.sin(ang) * r, 3 + 4 * hash(k), argb(k % 3 == 0 ? 0xFFD0F0 : 0xA8FFA8, Math.sin(Math.PI * f) * grow));
				}
			}
			case 5 -> {
				// CORRUPTION: the void creeps in. Darkness swallows the screen, tendrils writhe towards the eye,
				// the picture glitches and rings of violet are dragged inward
				g.fill(-20, -20, width + 20, height + 20, argb(0x05000A, 0.7 * grow));
				for (int v = 0; v < 20; v++) {
					double ang = v * Math.PI * 2 / 20 + hash(v) * 0.2, prog = ease((ct - hash(v * 1.7) * 12) / 34);
					int segs = 22;
					double px = cx + Math.cos(ang) * diag * 0.62, py = cy + Math.sin(ang) * diag * 0.62;
					for (int k = 1; k <= segs * prog; k++) {
						double f = (double) k / segs;
						double r = diag * 0.62 * (1 - f * 0.78), a2 = ang + Math.sin(f * 9 + ct * 0.15 + v) * 0.18;
						double nx = cx + Math.cos(a2) * r, ny = cy + Math.sin(a2) * r;
						double th = 12 * (1 - f * 0.7);
						stroke(g, px, py, nx, ny, th * 1.7, argb(0x000000, 0.9));
						beam(g, px, py, nx, ny, th * 0.5, argb(0x8A30FF, 0.7));
						px = nx;
						py = ny;
					}
					lit(g, "bloom", px, py, 16, argb(0xC070FF, 0.6 * prog));
				}
				for (int q = 0; q < 3; q++) {
					double f = 1 - ((ct * 0.03 + q / 3.0) % 1);
					lit(g, "ringline", cx, cy, 60 + diag * f, argb(0xA050FF, 0.55 * (1 - f) * grow));
				}
				// glitch: torn bars of the screen
				if (ct > 14 && hash(Math.floor(ct * 0.5) * 1.3) > 0.55) {
					for (int k = 0; k < 6; k++) {
						double y = hash(Math.floor(ct) * 7 + k) * height, hh = 2 + hash(k * 3 + Math.floor(ct)) * 10;
						g.fill(-20, (int) y, width + 20, (int) (y + hh), argb(k % 2 == 0 ? 0x2A0050 : 0xC050FF, 0.5));
					}
				}
			}
			default -> { }
		}
	}

	/** the end: everything is pulled into the emblem, which swells blinding white */
	void collapse(GuiGraphicsExtractor g, Patron p, double ct, double t) {
		double cx = width / 2.0, cy = height / 2.0, diag = Math.hypot(width, height);
		if (ct < 46) return;
		double f = ease((ct - 46) / 16);
		for (int i = 0; i < 70; i++) {
			double h = hash(i * 3.17), ang = h * Math.PI * 2;
			double r = diag * 0.7 * (1 - ((ct - 46) * 0.06 + hash(i * 7.7)) % 1);
			beam(g, cx + Math.cos(ang) * r, cy + Math.sin(ang) * r, cx + Math.cos(ang) * r * 0.7, cy + Math.sin(ang) * r * 0.7, 2 + 3 * h, argb(i % 2 == 0 ? 0xFFFFFF : mix(p.rgb(), 0xFFFFFF, 0.4), 0.8 * f));
		}
		lit(g, "bloom", cx, cy, 80 + diag * 1.2 * f * f, argb(p.rgb(), 0.9 * f));
		lit(g, "bloom", cx, cy, 40 + diag * 0.7 * f * f, argb(0xFFFFFF, f));
		litRot(g, "flare", cx, cy, 120 + diag * 1.3 * f, ct * 0.04, argb(0xFFFFFF, f));
		litRot(g, "sparkle", cx, cy, 160 + diag * f, Math.PI / 4 - ct * 0.02, argb(mix(p.rgb(), 0xFFFFFF, 0.5), f));
		lit(g, "ringline", cx, cy, diag * 1.4 * (1 - f) + 30, argb(0xFFFFFF, f));
	}
}
