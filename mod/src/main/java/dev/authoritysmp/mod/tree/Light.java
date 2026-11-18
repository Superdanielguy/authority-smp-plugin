package dev.authoritysmp.mod.tree;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The skill tree's light: textured GUI quads blended additively, so overlapping glows add up like real light. */
final class Light {
	private Light() {}

	static RenderPipeline pipeline() {
		try {
			return RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
					.withLocation(Identifier.fromNamespaceAndPath("authoritysmp", "pipeline/tree_light"))
					.withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
					.build());
		} catch (Throwable t) {
			// fall back to normal blending rather than breaking the screen
			return RenderPipelines.GUI_TEXTURED;
		}
	}
}
