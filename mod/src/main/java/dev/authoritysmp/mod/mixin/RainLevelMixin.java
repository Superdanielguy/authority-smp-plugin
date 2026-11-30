package dev.authoritysmp.mod.mixin;

import dev.authoritysmp.mod.fx.Winter;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Absolute Zero: the sky is heavy with snow while you're in the winter (the client's level only) */
@Mixin(Level.class)
public abstract class RainLevelMixin {
	@Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true, require = 0)
	private void authority$rain(float partial, CallbackInfoReturnable<Float> cir) {
		if (!((Object) this instanceof net.minecraft.client.multiplayer.ClientLevel)) return;
		float k = Winter.rain();
		if (k > cir.getReturnValue()) cir.setReturnValue(k);
	}
}
