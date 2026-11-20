package dev.authoritysmp.mod.fx;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.BlendFactor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * The world turning red while a Wrath terminal is going off nearby (like VowMOD's "shadow sight"): the whole screen is
 * graded towards blood red (greens and blues pushed down, reds kept), the edges sink into dark crimson, and the fog
 * and horizon go red. It eases in and out, so it never snaps.
 */
public final class WrathSky {
	private WrathSky() {}

	static final Identifier WHITE = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/white.png");

	/** how red it is now (0..1), and how many ticks it stays wanted */
	public static float level;
	static float prev;
	static int hold;

	static RenderPipeline grade;
	static boolean tried;

	/** a multiply blend: whatever is on screen times the tint (white leaves it alone) */
	static RenderPipeline pipeline() {
		if (tried) return grade;
		tried = true;
		try {
			grade = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
					.withLocation(Identifier.fromNamespaceAndPath("authoritysmp", "pipeline/wrath_grade"))
					.withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.DST_COLOR, BlendFactor.ZERO, BlendFactor.ZERO, BlendFactor.ONE)))
					.build());
		} catch (Throwable t) {
			System.out.println("[AuthoritySMP] wrath grade unavailable: " + t);
			grade = null;
		}
		return grade;
	}

	/** sets the grade up at launch (it only uses vanilla's GUI shaders, with a different blend) */
	public static void warm() { pipeline(); }

	/**
	 * Crimson Ray on its own: the red builds with the charge (rayCharge counts up to rayTicks, or the held charge's
	 * percent), peaks while the beam fires, then drains away quickly. Never as red as the other terminals.
	 */
	static final float RAY_MAX = 0.5f;
	/** Clot Bursts: a light tint while the clots are out */
	static final float CLOT_MAX = 0.28f;
	static int clotHold;
	static int rayAge, rayTicks, rayIdle = 999, rayBeam;
	static float rayPct = -1;

	static int intAt(byte[] d, int i) { return d.length < i + 4 ? 0 : java.nio.ByteBuffer.wrap(d, i, 4).getInt(); }

	static float floatAt(byte[] d, int i) { return d.length < i + 4 ? 0 : java.nio.ByteBuffer.wrap(d, i, 4).getFloat(); }

	/** keeps the red going for at least `ticks` more */
	public static void want(int ticks) { hold = Math.max(hold, ticks); }

	/** the terminal packets: Crimson Ray, Clot Bursts, Sanguine Siphoning, Scarlet Undulation, Bloodflow, Rivers */
	static void onPacket(int id, byte[] data) {
		switch (id) {
			case 1 -> {
				// a timed charge: caster, ticks, power
				rayAge = 0;
				rayTicks = Math.max(1, intAt(data, 5));
				rayPct = -1;
				rayIdle = 0;
			}
			case 5 -> {
				// a held charge: caster, percent
				rayPct = Math.max(0, Math.min(1, floatAt(data, 5)));
				rayIdle = 0;
			}
			case 2 -> {
				// the beam: three doubles each for start and end, then its ticks
				rayBeam = Math.max(rayBeam, Math.min(60, Math.max(8, intAt(data, 49))));
				rayIdle = 0;
			}
			case 3 -> { }
			case 4 -> clotHold = Math.max(clotHold, 90);
			case 21 -> want(200);
			case 24 -> {
				boolean on = data.length > 5 && data[5] != 0;
				if (on) want(1200);
				else hold = Math.min(hold, 20);
			}
			case 27 -> want(200);
			case 49 -> want(130);
			default -> { }
		}
	}

	static float rayTarget() {
		if (rayBeam > 0) return RAY_MAX;
		if (rayIdle > 6) return 0;
		float f = rayPct >= 0 ? rayPct : Math.min(1f, (float) rayAge / rayTicks);
		// eases in: barely there at the start of the charge, building fast near the end
		return RAY_MAX * f * f;
	}

	static void tick() {
		prev = level;
		float ray = rayTarget();
		rayAge++;
		rayIdle++;
		if (rayBeam > 0) rayBeam--;
		float target = Math.max(hold > 0 ? 1f : 0f, Math.max(ray, clotHold > 0 ? CLOT_MAX : 0f));
		if (clotHold > 0) clotHold--;
		if (hold > 0) hold--;
		// rises quickly to follow the charge; drains fast once only the ray was keeping it
		float down = hold > 0 || level > RAY_MAX + 0.05f ? 0.05f : 0.16f;
		level += (target - level) * (target > level ? 0.25f : down);
		if (level < 0.005f) level = 0;
		if (level > 0.02f) ScreenFx.holdVignette(0.55f * level, 0x2A0003);
	}

	static void clear() { level = prev = 0; hold = 0; rayBeam = 0; clotHold = 0; rayIdle = 999; rayPct = -1; }

	/** drawn under the HUD */
	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		float pt = delta.getGameTimeDeltaPartialTick(false);
		float k = prev + (level - prev) * pt;
		if (k <= 0.01f) return;
		RenderPipeline p = pipeline();
		if (p == null) return;
		// tint: reds stay, greens and blues sink (the sky and grass go crimson)
		int r = 255, gr = (int) (255 - k * (255 - 70)), b = (int) (255 - k * (255 - 62));
		int argb = 0xFF000000 | (r << 16) | (gr << 8) | b;
		g.blit(p, WHITE, 0, 0, 0f, 0f, g.guiWidth(), g.guiHeight(), g.guiWidth(), g.guiHeight(), argb);
	}

	/** the fog / horizon colour pushed towards dark blood red */
	public static int fog(int argb) {
		float k = level * 0.85f;
		if (k <= 0.01f) return argb;
		int a = argb & 0xFF000000, r = (argb >> 16) & 255, gg = (argb >> 8) & 255, b = argb & 255;
		r = (int) (r + (120 - r) * k);
		gg = (int) (gg + (8 - gg) * k);
		b = (int) (b + (10 - b) * k);
		return a | (r << 16) | (gg << 8) | b;
	}
}
