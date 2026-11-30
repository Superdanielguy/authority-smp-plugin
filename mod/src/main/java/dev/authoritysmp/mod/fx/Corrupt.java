package dev.authoritysmp.mod.fx;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Abyssal Gaze: having the eye on your screen (47 from the server, how deep it has you, 0..1, every couple of ticks
 * while you can see it). Your sight closes into the shape of an eye, veined lids with a glowing violet rim, veins
 * crawling in, and a vast iris round a black pupil in the middle of your vision (the corrupt shader), with a slow
 * heartbeat tremble. It lets go once the eye is out of sight.
 */
public final class Corrupt {
	static float level, target;

	static void gaze(float k) { target = Math.max(target, Math.max(0, Math.min(1, k))); }

	public static void tick() {
		// it takes hold smoothly and lets go a little slower
		level += (target - level) * (target > level ? 0.25f : 0.12f);
		target = Math.max(0, target - 0.08f);
		if (level < 0.01f) { level = 0; return; }
		ScreenFx.addShake(0.25f * level * level);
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
