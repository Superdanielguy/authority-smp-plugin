package dev.authoritysmp.mod.mixin;

import dev.authoritysmp.mod.fx.WrathSky;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Red fog and horizon while a Wrath terminal is going off (optional: if this can't hook in, nothing breaks). */
@Mixin(AtmosphericFogEnvironment.class)
public abstract class FogColorMixin {
	@Inject(method = "getBaseColor", at = @At("RETURN"), cancellable = true, require = 0)
	private void authoritysmp$wrathFog(ClientLevel level, Camera camera, int renderDistance, float partialTick, CallbackInfoReturnable<Integer> cir) {
		if (WrathSky.level > 0.01f) cir.setReturnValue(WrathSky.fog(cir.getReturnValue()));
	}
}
