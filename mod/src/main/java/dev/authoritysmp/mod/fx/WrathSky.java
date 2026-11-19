package dev.authoritysmp.mod.fx;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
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
					.withColorTargetState(new ColorTargetState(new BlendFunction(SourceFactor.DST_COLOR, DestFactor.ZERO, SourceFactor.ZERO, DestFactor.ONE)))
					.build());
		} catch (Throwable t) {
			System.out.println("[AuthoritySMP] wrath grade unavailable: " + t);
			grade = null;
		}
		return grade;
	}

	/** sets the grade up at launch (it only uses vanilla's GUI shaders, with a different blend) */
	public static void warm() { pipeline(); }

	/** keeps the red going for at least `ticks` more */
	public static void want(int ticks) { hold = Math.max(hold, ticks); }

	/** the terminal packets: Crimson Ray, Clot Bursts, Sanguine Siphoning, Scarlet Undulation, Bloodflow, Rivers */
	static void onPacket(int id, byte[] data) {
		switch (id) {
			case 1 -> want(140);
			case 5 -> want(25);
			case 2 -> want(70);
			case 3 -> want(60);
			case 4 -> want(130);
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

	static void tick() {
		prev = level;
		float target = hold > 0 ? 1f : 0f;
		if (hold > 0) hold--;
		level += (target - level) * (target > level ? 0.08f : 0.05f);
		if (level < 0.005f) level = 0;
		if (level > 0.02f) ScreenFx.holdVignette(0.55f * level, 0x2A0003);
	}

	static void clear() { level = prev = 0; hold = 0; }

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
