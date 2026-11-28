package dev.authoritysmp.mod.mixin;

import dev.authoritysmp.mod.ServerFog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On the Authority server, no fullbright: right before the lightmap is drawn, brightness is capped at the normal
 * maximum ("Bright"), and night vision only lights things up when you really have Night Vision.
 */
@Mixin(Lightmap.class)
public abstract class LightmapMixin {
	private static org.joml.Vector3fc authority$baseSky, authority$baseBlock, authority$baseAmb;
	private static org.joml.Vector3fc authority$outSky, authority$outBlock, authority$outAmb;

	@Inject(method = "render", at = @At("HEAD"))
	private void authority$noFullbright(LightmapRenderState state, CallbackInfo ci) {
		// a shrine trial colours the world for those sealed in it. The state isn't always rebuilt between frames, so the
		// tint is always worked out from the untinted colours (tinting our own output again made the screen flicker)
		float k = dev.authoritysmp.mod.fx.TrialHud.tintK;
		if (k > 0 || authority$outSky != null) {
			float r = 1 + (dev.authoritysmp.mod.fx.TrialHud.tr - 1) * k, g = 1 + (dev.authoritysmp.mod.fx.TrialHud.tg - 1) * k, b = 1 + (dev.authoritysmp.mod.fx.TrialHud.tb - 1) * k;
			if (state.skyLightColor != authority$outSky) authority$baseSky = state.skyLightColor;
			if (state.blockLightTint != authority$outBlock) authority$baseBlock = state.blockLightTint;
			if (state.ambientColor != authority$outAmb) authority$baseAmb = state.ambientColor;
			if (k <= 0) {
				// back to normal: hand the untinted colours back once
				if (authority$baseSky != null) state.skyLightColor = authority$baseSky;
				if (authority$baseBlock != null) state.blockLightTint = authority$baseBlock;
				if (authority$baseAmb != null) state.ambientColor = authority$baseAmb;
				authority$outSky = authority$outBlock = authority$outAmb = null;
			} else {
				if (authority$baseSky != null) state.skyLightColor = authority$outSky = new org.joml.Vector3f(authority$baseSky).mul(r, g, b);
				if (authority$baseBlock != null) state.blockLightTint = authority$outBlock = new org.joml.Vector3f(authority$baseBlock).mul(r, g, b);
				if (authority$baseAmb != null) state.ambientColor = authority$outAmb = new org.joml.Vector3f(authority$baseAmb).mul(r, g, b);
			}
			state.needsUpdate = true;
		}
		if (!ServerFog.brightLocked()) return;
		if (state.brightness > 1f) { state.brightness = 1f; state.needsUpdate = true; }
		if (state.brightness < 0f) state.brightness = 0f;
		Minecraft mc = Minecraft.getInstance();
		if (state.nightVisionEffectIntensity > 0f && (mc.player == null || !mc.player.hasEffect(MobEffects.NIGHT_VISION))) {
			state.nightVisionEffectIntensity = 0f;
			state.needsUpdate = true;
		}
	}
}
