package dev.authoritysmp.mod.mixin;

import dev.authoritysmp.mod.Snares;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** dug through a Berry Snare bush: the plugin removes it (it ignores the vanilla break for these) */
@Mixin(MultiPlayerGameMode.class)
public abstract class SnareDestroyMixin {
	@Inject(method = "destroyBlock", at = @At("HEAD"))
	private void authoritysmp$snare(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		if (Snares.is(pos)) Snares.dug(pos.immutable());
	}
}
