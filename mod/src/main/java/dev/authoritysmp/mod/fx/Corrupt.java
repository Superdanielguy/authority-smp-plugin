package dev.authoritysmp.mod.fx;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Corrupted sight: looking into the Eye of Decay (47 from the server, how deep you're staring, 0..1, every couple of
 * ticks while you look). Purple static, tearing bands, black veins and the eye flashing over your whole screen
 * (the corrupt shader), with the camera trembling. It fades once you look away.
 */
public final class Corrupt {
	static float level, target;

	static void gaze(float k) { target = Math.max(target, Math.max(0, Math.min(1, k))); }

	public static void tick() {
		level += (target - level) * 0.35f;
		target = Math.max(0, target - 0.08f);
		if (level < 0.01f) { level = 0; return; }
		ScreenFx.addShake(0.6f * level);
		ScreenFx.holdVignette(0.5f * level, 0x2A0838);
	}

	static com.mojang.blaze3d.pipeline.RenderPipeline pipe;
	static boolean tried;

	static com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
		if (tried) return pipe;
		tried = true;
		try {
			pipe = com.mojang.blaze3d.pipeline.RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
					.withLocation(Identifier.fromNamespaceAndPath("authoritysmp", "pipeline/corrupt"))
					.withFragmentShader(Identifier.fromNamespaceAndPath("authoritysmp", "core/corrupt"))
					.build();
			if (!com.mojang.blaze3d.systems.RenderSystem.getDevice().precompilePipeline(pipe).isValid()) pipe = null;
		} catch (Throwable e) {
			System.out.println("[AuthoritySMP] corrupt shader unavailable: " + e);
			pipe = null;
		}
		return pipe;
	}

	static final Identifier WHITE = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/white.png");

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		if (level <= 0.01f) return;
		var pl = pipeline();
		int w = g.guiWidth(), h = g.guiHeight();
		int data = (0xFF << 24) | (Math.min(255, (int) (level * 255)) << 16);
		if (pl != null) {
			var m = g.pose();
			m.pushMatrix();
			m.scale(w / 64f, h / 64f);
			try { g.blit(pl, WHITE, 0, 0, 0f, 0f, 64, 64, 4, 4, 4, 4, data); } catch (Throwable e) { pipe = null; }
			m.popMatrix();
		} else {
			// no shader: a dark purple wash
			g.fillGradient(0, 0, w, h, ((int) (level * 140) << 24) | 0x1A0526, ((int) (level * 200) << 24) | 0x0A0010);
		}
	}
}
