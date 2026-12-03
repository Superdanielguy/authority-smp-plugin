package dev.authoritysmp.mod.mixin;

import dev.authoritysmp.mod.ServerFog;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * On the Authority server, fog can't be removed. Right before the fog values go to the GPU (after every other mod has
 * had its turn), the world fog is put back to at least the vanilla amount: never thinner than the dimension's own fog,
 * and render-distance fog that a mod switched off comes back. Stronger fog (rain, water, a boss) is left alone.
 */
@Mixin(value = FogRenderer.class, priority = 2000)
public abstract class FogRendererMixin {
	@Shadow private static boolean fogEnabled;

	private static Camera authority$camera;
	private static float authority$partial;
	private static int authority$chunks;

	@Inject(method = "setupFog", at = @At("HEAD"))
	private void authority$capture(Camera camera, int chunks, DeltaTracker delta, float darken, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
		authority$camera = camera;
		authority$partial = delta.getGameTimeDeltaPartialTick(false);
		authority$chunks = chunks;
	}

	/** as setupFog hands its result out (after the other mods' changes, so anything that reads it sees the fog) */
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void authority$forceFogOut(Camera camera, int chunks, DeltaTracker delta, float darken, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
		authority$force(cir.getReturnValue());
	}

	/** and once more right before it goes to the GPU */
	@Inject(method = "updateBuffer(Lnet/minecraft/client/renderer/fog/FogData;)V", at = @At("HEAD"))
	private void authority$forceFog(FogData fog, CallbackInfo ci) {
		authority$force(fog);
	}

	/** Absolute Zero: the fog closes in to a white wall a few blocks off */
	private static void authority$winter(FogData fog) {
		float k = dev.authoritysmp.mod.fx.Winter.fog();
		if (k <= 0) return;
		float e = k * k * (3 - 2 * k);
		float end = 64f + (7f - 64f) * e, start = -4f + (-8f + 4f) * e;
		fog.environmentalStart = Math.min(fog.environmentalStart, Math.max(start, fog.environmentalStart - (fog.environmentalStart - start) * e));
		fog.environmentalEnd = Math.min(fog.environmentalEnd, fog.environmentalEnd + (end - fog.environmentalEnd) * e);
		fog.skyEnd = Math.min(fog.skyEnd, fog.skyEnd + (end - fog.skyEnd) * e);
		fog.cloudEnd = Math.min(fog.cloudEnd, fog.cloudEnd + (end - fog.cloudEnd) * e);
		fog.renderDistanceEnd = Math.min(fog.renderDistanceEnd, fog.renderDistanceEnd + (end + 8f - fog.renderDistanceEnd) * e);
		fog.renderDistanceStart = Math.min(fog.renderDistanceStart, fog.renderDistanceStart + (start - fog.renderDistanceStart) * e);
		// an icy white, as bright as the light allows (a blizzard at night is grey-blue, not glowing)
		if (fog.color != null) {
			float lum = 0.3f * fog.color.x + 0.59f * fog.color.y + 0.11f * fog.color.z;
			float b = Math.max(0.28f, Math.min(1f, lum * 1.5f + 0.25f));
			float t = 0.8f * e;
			fog.color.x += (0.84f * b - fog.color.x) * t;
			fog.color.y += (0.92f * b - fog.color.y) * t;
			fog.color.z += (1.00f * b - fog.color.z) * t;
		}
	}

	private static void authority$force(FogData fog) {
		if (fog == null) return;
		if (!ServerFog.fogLocked()) { authority$winter(fog); authority$mist(fog); return; }
		fogEnabled = true;
		Camera cam = authority$camera;
		if (cam == null) return;
		try {
			var probe = cam.attributeProbe();
			float start = (Float) probe.getValue(EnvironmentAttributes.FOG_START_DISTANCE, authority$partial);
			float end = (Float) probe.getValue(EnvironmentAttributes.FOG_END_DISTANCE, authority$partial);
			float sky = (Float) probe.getValue(EnvironmentAttributes.SKY_FOG_END_DISTANCE, authority$partial);
			float cloud = (Float) probe.getValue(EnvironmentAttributes.CLOUD_FOG_END_DISTANCE, authority$partial);
			fog.environmentalStart = Math.min(fog.environmentalStart, start);
			fog.environmentalEnd = Math.min(fog.environmentalEnd, end);
			fog.skyEnd = Math.min(fog.skyEnd, sky);
			fog.cloudEnd = Math.min(fog.cloudEnd, cloud);
		} catch (RuntimeException ignored) {}
		// render-distance fog: only if something switched it off (LOD mods that push it further out keep working)
		if (fog.renderDistanceEnd > 1.0e6f || fog.renderDistanceStart > 1.0e6f) {
			float rd = authority$chunks * 16f;
			fog.renderDistanceEnd = rd;
			fog.renderDistanceStart = rd - Math.max(4f, Math.min(64f, rd / 10f));
		}
		authority$winter(fog);
		authority$mist(fog);
	}

	/** Unstable Generation's Mist (overworld, z -200,000 to -100,000): the world ends a chunk away, like a 1-chunk render distance */
	private static void authority$mist(FogData fog) {
		var mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.level.dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
		double z = mc.player.getZ();
		if (z < -200000.0 || z > -100000.0) return;
		float rd = 16f;
		fog.renderDistanceEnd = Math.min(fog.renderDistanceEnd, rd);
		fog.renderDistanceStart = Math.min(fog.renderDistanceStart, rd - 4f);
		fog.skyEnd = Math.min(fog.skyEnd, rd);
		fog.cloudEnd = Math.min(fog.cloudEnd, rd);
	}
}
