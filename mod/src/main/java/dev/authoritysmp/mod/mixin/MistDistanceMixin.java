package dev.authoritysmp.mod.mixin;

import dev.authoritysmp.mod.fx.Mist;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** in the Mist, the world is drawn only a chunk out (Unstable Generation) */
@Mixin(Options.class)
public abstract class MistDistanceMixin {
	@Inject(method = "getEffectiveRenderDistance", at = @At("HEAD"), cancellable = true)
	private void authority$mistDistance(CallbackInfoReturnable<Integer> cir) {
		if (Minecraft.getInstance().player != null && Mist.in()) cir.setReturnValue(Mist.CHUNKS);
	}
}
