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
	@Inject(method = "render", at = @At("HEAD"))
	private void authority$noFullbright(LightmapRenderState state, CallbackInfo ci) {
		// a shrine trial colours the world for those sealed in it
		float k = dev.authoritysmp.mod.fx.TrialHud.tintK;
		if (k > 0) {
			float r = 1 + (dev.authoritysmp.mod.fx.TrialHud.tr - 1) * k, g = 1 + (dev.authoritysmp.mod.fx.TrialHud.tg - 1) * k, b = 1 + (dev.authoritysmp.mod.fx.TrialHud.tb - 1) * k;
			if (state.skyLightColor != null) state.skyLightColor = new org.joml.Vector3f(state.skyLightColor).mul(r, g, b);
			if (state.blockLightTint != null) state.blockLightTint = new org.joml.Vector3f(state.blockLightTint).mul(r, g, b);
			if (state.ambientColor != null) state.ambientColor = new org.joml.Vector3f(state.ambientColor).mul(r, g, b);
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
