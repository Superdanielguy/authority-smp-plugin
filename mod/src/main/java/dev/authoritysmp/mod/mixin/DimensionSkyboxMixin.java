package dev.authoritysmp.mod.mixin;

import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Under a shrine trial meadow's sky the realm draws a real sky (sun, moon, stars, clouds) like the overworld's. */
@Mixin(DimensionType.class)
public abstract class DimensionSkyboxMixin {
	@Inject(method = "skybox", at = @At("HEAD"), cancellable = true, require = 0)
	private void authority$trialSkybox(CallbackInfoReturnable<DimensionType.Skybox> cir) {
		if (dev.authoritysmp.mod.fx.TrialSky.realSky()) cir.setReturnValue(DimensionType.Skybox.OVERWORLD);
	}
}
