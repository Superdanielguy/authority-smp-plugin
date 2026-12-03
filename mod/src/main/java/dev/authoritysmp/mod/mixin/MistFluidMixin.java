package dev.authoritysmp.mod.mixin;

import dev.authoritysmp.mod.fx.Mist;
import net.minecraft.client.Camera;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** in the Mist, being under water doesn't switch to water fog (Unstable Generation) */
@Mixin(Camera.class)
public abstract class MistFluidMixin {
	@Inject(method = "getFluidInCamera", at = @At("HEAD"), cancellable = true)
	private void authority$mistFluid(CallbackInfoReturnable<FogType> cir) {
		if (Mist.in()) cir.setReturnValue(FogType.NONE);
	}
}
