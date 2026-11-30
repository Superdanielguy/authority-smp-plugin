package dev.authoritysmp.mod.mixin;

import dev.authoritysmp.mod.Snares;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Berry Snare bushes dig as slowly as cobwebs (instead of breaking at a touch) */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class SnareProgressMixin {
	@Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
	private void authoritysmp$snare(Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
		if (player != null && player.level().isClientSide() && Snares.is(pos)) cir.setReturnValue(Snares.progress(player));
	}
}
