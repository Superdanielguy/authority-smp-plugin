package dev.authoritysmp.mod.fx;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Absolute Zero on your screen (the frost shader): ice crystals grow in from the edges of your sight the deeper the
 * winter goes, glinting as they catch the light, and a whiteout when the frost front rolls over you or the world
 * hits absolute zero.
 */
public final class FrostScreen {
	private FrostScreen() {}

	static com.mojang.blaze3d.pipeline.RenderPipeline pipe;
	static boolean tried;

	static com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
		if (tried) return pipe;
		tried = true;
		try {
			pipe = com.mojang.blaze3d.pipeline.RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
					.withLocation(Identifier.fromNamespaceAndPath("authoritysmp", "pipeline/frost"))
					.withFragmentShader(Identifier.fromNamespaceAndPath("authoritysmp", "core/frost"))
					.build();
			if (!com.mojang.blaze3d.systems.RenderSystem.getDevice().precompilePipeline(pipe).isValid()) pipe = null;
		} catch (Throwable e) {
			System.out.println("[AuthoritySMP] frost shader unavailable: " + e);
			pipe = null;
		}
		return pipe;
	}

	static final Identifier WHITE = Identifier.fromNamespaceAndPath("authoritysmp", "textures/gui/white.png");

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		float k = Winter.level, w0 = Math.max(Winter.whiteout, Winter.flash);
		if (k <= 0.01f && w0 <= 0.01f) return;
		int w = g.guiWidth(), h = g.guiHeight();
		var pl = pipeline();
		int data = (0xFF << 24) | (Math.min(255, (int) (k * 255)) << 16) | (Math.min(255, (int) (w0 * 255)) << 8);
		if (pl != null) {
			var m = g.pose();
			m.pushMatrix();
			m.scale(w / 64f, h / 64f);
			try { g.blit(pl, WHITE, 0, 0, 0f, 0f, 64, 64, 4, 4, 4, 4, data); } catch (Throwable e) { pipe = null; }
			m.popMatrix();
		} else if (w0 > 0.01f) {
			g.fill(0, 0, w, h, ((int) (w0 * 220) << 24) | 0xF2FAFF);
		}
	}
}
