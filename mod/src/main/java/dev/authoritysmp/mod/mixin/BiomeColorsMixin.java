package dev.authoritysmp.mod.mixin;

import dev.authoritysmp.mod.fx.Winter;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Absolute Zero: inside the winter, grass and leaves go frost-white and water a pale, icy blue */
@Mixin(BiomeColors.class)
public abstract class BiomeColorsMixin {
	private static int authority$mix(int c, int to, float k) {
		int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
		int tr = (to >> 16) & 255, tg = (to >> 8) & 255, tb = to & 255;
		return (c & 0xFF000000) | ((int) (r + (tr - r) * k) << 16) | ((int) (g + (tg - g) * k) << 8) | (int) (b + (tb - b) * k);
	}

	@Inject(method = "getAverageGrassColor", at = @At("RETURN"), cancellable = true, require = 0)
	private static void authority$grass(BlockAndTintGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
		float k = Winter.white(pos.getX() + 0.5, pos.getZ() + 0.5);
		if (k > 0) cir.setReturnValue(authority$mix(cir.getReturnValue(), 0xEEF6FF, 0.88f * k));
	}

	@Inject(method = "getAverageFoliageColor", at = @At("RETURN"), cancellable = true, require = 0)
	private static void authority$foliage(BlockAndTintGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
		float k = Winter.white(pos.getX() + 0.5, pos.getZ() + 0.5);
		if (k > 0) cir.setReturnValue(authority$mix(cir.getReturnValue(), 0xE6F2FF, 0.85f * k));
	}

	@Inject(method = "getAverageWaterColor", at = @At("RETURN"), cancellable = true, require = 0)
	private static void authority$water(BlockAndTintGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
		float k = Winter.white(pos.getX() + 0.5, pos.getZ() + 0.5);
		if (k > 0) cir.setReturnValue(authority$mix(cir.getReturnValue(), 0xA9DDF5, 0.8f * k));
	}
}
