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
 * Infernal Body's thermometer: sits right on top of your hunger bar while the form is on (and moves up out of the way
 * of your air bubbles, like armour moves up for absorption). Same family as the elixir bar: a dark iron casing with a
 * brass rim, and a shader column of molten fire that climbs towards the cap as you heat up. It boils and steams in
 * water, flares when you throw a fire blast, throbs red when you're about to burn out, and shows the seconds you have
 * left. When the form ends it flashes and cools away.
 */
public final class ThermoHud {
	private ThermoHud() {}

	static final double ASPECT = 8.4;

	/** what the server last said, and when (client ticks) */
	static double target, lastHeat = -1;
	static int lastAt, age;
	static boolean active;
	/** what's drawn */
	static double shown, prevShown, fade, prevFade, flare, endFlash, rate;

	/** the local player's heat (0..1), or below 0 when the form ended */
	public static void receive(float heat) {
		if (heat < 0) {
			if (active) endFlash = 1;
			active = false;
			return;
		}
		if (!active) {
			active = true;
			shown = prevShown = heat;
			lastHeat = heat;
			lastAt = age;
			rate = 0.0083;
		}
		int dt = Math.max(1, age - lastAt);
		double d = heat - lastHeat;
		if (d > 0.025) flare = 1;
		if (d >= 0) rate += (d / dt - rate) * 0.25;
		lastHeat = heat;
		lastAt = age;
		target = Math.max(0, Math.min(1, heat));
	}

	public static void tick() {
		age++;
		prevShown = shown;
		prevFade = fade;
		if (active && age - lastAt > 60) active = false; // updates stopped
		fade += ((active ? 1 : 0) - fade) * (active ? 0.25 : 0.12);
		shown += (target - shown) * 0.45;
		flare *= 0.82;
		endFlash *= 0.88;
	}

	static com.mojang.blaze3d.pipeline.RenderPipeline pipe;
	static boolean tried;

	static com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
		if (tried) return pipe;
		tried = true;
		try {
			pipe = com.mojang.blaze3d.pipeline.RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
					.withLocation(Identifier.fromNamespaceAndPath("authoritysmp", "pipeline/thermo"))
					.withFragmentShader(Identifier.fromNamespaceAndPath("authoritysmp", "core/thermo"))
					.build();
			if (!com.mojang.blaze3d.systems.RenderSystem.getDevice().precompilePipeline(pipe).isValid()) {
				System.out.println("[AuthoritySMP] thermometer shader didn't compile on this graphics card, using a plain bar");
				pipe = null;
			}
		} catch (Throwable e) {
			System.out.println("[AuthoritySMP] thermometer shader unavailable, using a plain bar: " + e);
			pipe = null;
		}
		return pipe;
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		float pt = delta.getGameTimeDeltaPartialTick(false);
		double a = prevFade + (fade - prevFade) * pt;
		if (a < 0.02 && endFlash < 0.02) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		int gw = g.guiWidth(), gh = g.guiHeight();
		double W = 81, H = W / ASPECT;
		double x = gw / 2.0 + 10, y = gh - 40 - H;
		// like armour over absorption: lift it above the air bubbles while they show
		boolean bubbles = mc.player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER) || mc.player.getAirSupply() < mc.player.getMaxAirSupply();
		if (bubbles) y -= 10;
		boolean water = mc.player.isInWater();
		double t = age + pt;
		double heat = prevShown + (shown - prevShown) * pt;
		double danger = Math.max(0, (heat - 0.75) / 0.25);
		double cx = x + H / 2, cy = y + H / 2;
		double tipX = x + (0.95 + (ASPECT - 1.4) * heat) / ASPECT * W;

		// a warm glow behind it that grows with the heat (red when it's about to burn out)
		int warm = mix(0xFF8A20, 0xFF2010, danger);
		ElixirHud.lit(g, "bloom", cx, cy, H * (3 + 2 * heat), argb(warm, (0.18 + 0.25 * heat + 0.2 * danger * (0.5 + 0.5 * Math.sin(t * 0.7))) * a));
		ElixirHud.lit(g, "bloom", x + W / 2, cy, W * 0.9, argb(warm, (0.04 + 0.06 * heat) * a));

		var p = pipeline();
		if (p != null && a > 0.3) {
			int r = (int) Math.round(Math.max(0, Math.min(1, heat)) * 255);
			int gg = (int) Math.round(Math.max(0, Math.min(1, danger)) * 255);
			int b = (int) Math.round(Math.max(0, Math.min(1, flare + endFlash)) * 255);
			int al = 64 + (int) Math.round((water ? 1 : 0) * 191);
			ElixirHud.blitShader(g, p, x, y, W, H, (al << 24) | (r << 16) | (gg << 8) | b);
		} else {
			// plain fallback: a dark bar with an orange fill
			int x0 = (int) Math.round(x), y0 = (int) Math.round(y + H * 0.3), y1 = (int) Math.round(y + H * 0.7);
			g.fillGradient(x0, y0, (int) Math.round(x + W), y1, argb(0x1A120C, 0.85 * a), argb(0x1A120C, 0.85 * a));
			g.fillGradient(x0, y0, (int) Math.round(tipX), y1, argb(mix(0xFFB040, 0xFF3010, danger), a), argb(mix(0xC85010, 0x901008, danger), a));
		}

		// the top of the column: a hot point of light, flaring on a fire blast
		ElixirHud.lit(g, "bloom", tipX, cy, H * (1.6 + 2.5 * flare), argb(mix(0xFFD080, 0xFF4020, danger), (0.55 + 0.4 * flare) * a));
		ElixirHud.lit(g, "bloom", tipX, cy, H * 0.7, argb(0xFFFFFF, (0.35 + 0.4 * flare) * a));
		// embers lifting off the tube (they come off faster the hotter it is)
		for (int k = 0; k < 4; k++) {
			double ph = ((t * (0.012 + 0.02 * heat)) + k * 0.25) % 1;
			double ex = x + H + (tipX - x - H) * ((k * 0.37 + 0.13) % 1) + Math.sin(t * 0.05 + k * 2) * 2;
			ElixirHud.lit(g, "mote", ex, y - ph * H * 1.6, H * 0.45 * (1 - ph), argb(mix(0xFFC060, 0xFF4020, danger), (1 - ph) * 0.8 * a * Math.min(1, heat * 3)));
		}
		// boiling over in water: puffs of steam rising off it
		if (water) {
			for (int k = 0; k < 3; k++) {
				double ph = ((t * 0.02) + k / 3.0) % 1;
				double sx = x + W * (0.2 + 0.3 * k) + Math.sin(t * 0.04 + k) * 3;
				ElixirHud.lit(g, "bloom", sx, y - ph * H * 2.2, H * (1 + 1.8 * ph), argb(0xE8EEF2, (1 - ph) * 0.3 * a));
			}
		}
		// burning out: the whole thing flashes white-hot as it ends
		if (endFlash > 0.02) {
			ElixirHud.lit(g, "bloom", x + W / 2, cy, W * (0.8 + 0.5 * (1 - endFlash)), argb(0xFFB060, 0.5 * endFlash));
			ElixirHud.lit(g, "bloom", cx, cy, H * 4, argb(0xFFFFFF, 0.5 * endFlash));
		}

		// the seconds left, small, just above the cap end
		if (a > 0.3 && rate > 0.0005) {
			double secs = Math.max(0, (1 - heat) / rate / 20.0);
			String s = String.format(java.util.Locale.ROOT, "%.1fs", secs);
			double ts = 0.55;
			int tw = mc.font.width(s);
			Matrix3x2fStack m = g.pose();
			m.pushMatrix();
			m.translate((float) (x + W - tw * ts - 1), (float) (y - 9 * ts + 0.5));
			m.scale((float) ts, (float) ts);
			int c = danger > 0 ? mix(0xFFB060, 0xFF3020, 0.5 + 0.5 * Math.sin(t * 0.7)) : 0xFFC27A;
			g.text(mc.font, s, 0, 0, argb(c, a), true);
			m.popMatrix();
		}
	}
}
