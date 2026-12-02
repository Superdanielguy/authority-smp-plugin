package net.unstablegeneration.mixin;

import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Mth.class})
public class MixinMathHelper {
   @Inject(
      method = {"clamp(DDD)D"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void unclampCoordinateLimits(double value, double min, double max, CallbackInfoReturnable<Double> cir) {
      if (max == 2.9999999E7 || max == 3.0E7 || max == 2.9999999E7 || max == 3.0E7) {
         cir.setReturnValue(value);
      }
   }
}
