package dev.authoritysmp.mod.mixin;

import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Under a shrine trial meadow's sky, the camera sees an overworld day (sky, fog, clouds, sun) instead of the realm's white. */
@Mixin(EnvironmentAttributeProbe.class)
public abstract class EnvironmentProbeMixin {
	@Inject(method = "getValue", at = @At("RETURN"), cancellable = true, require = 0)
	private void authority$trialSky(EnvironmentAttribute<?> attribute, float partial, CallbackInfoReturnable<Object> cir) {
		Object v = cir.getReturnValue();
		Object w = dev.authoritysmp.mod.fx.TrialSky.override(attribute, v);
		if (w != v) cir.setReturnValue(w);
	}
}
