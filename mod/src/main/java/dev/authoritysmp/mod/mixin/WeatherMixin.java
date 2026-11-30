package dev.authoritysmp.mod.mixin;

import dev.authoritysmp.mod.fx.Winter;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Absolute Zero: real snow falls inside the winter, heavier and heavier, whatever the weather or the biome */
@Mixin(ClientLevel.class)
public abstract class WeatherMixin {
	@Inject(method = "getPrecipitationAt", at = @At("RETURN"), cancellable = true, require = 0)
	private void authority$snow(BlockPos pos, CallbackInfoReturnable<Biome.Precipitation> cir) {
		if (Winter.rain() > 0 && Winter.inside(pos.getX() + 0.5, pos.getZ() + 0.5)) cir.setReturnValue(Biome.Precipitation.SNOW);
	}
}
