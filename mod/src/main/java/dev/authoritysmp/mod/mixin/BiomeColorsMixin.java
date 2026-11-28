package dev.authoritysmp.mod.mixin;

import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A shrine trial's meadow is green like the plains, not the Spirit World's white (only for those inside it). */
@Mixin(BiomeColors.class)
public abstract class BiomeColorsMixin {
	@Inject(method = "getAverageGrassColor", at = @At("HEAD"), cancellable = true, require = 0)
	private static void authority$grass(BlockAndTintGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
		int c = dev.authoritysmp.mod.fx.TrialSky.grass(pos);
		if (c != 0) cir.setReturnValue(c);
	}

	@Inject(method = "getAverageFoliageColor", at = @At("HEAD"), cancellable = true, require = 0)
	private static void authority$foliage(BlockAndTintGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
		int c = dev.authoritysmp.mod.fx.TrialSky.foliage(pos);
		if (c != 0) cir.setReturnValue(c);
	}

	@Inject(method = "getAverageWaterColor", at = @At("HEAD"), cancellable = true, require = 0)
	private static void authority$water(BlockAndTintGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
		if (dev.authoritysmp.mod.fx.TrialSky.grass(pos) != 0) cir.setReturnValue(0x3F76E4);
	}
}
