package net.unstablegeneration.mixin;

import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({DimensionType.class})
public class MixinDimensionType {
   @Inject(
      method = {"minY"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$minY(CallbackInfoReturnable<Integer> cir) {
      DimensionType type = (DimensionType)this;
      if (type.coordinateScale() == 8.0 && type.hasCeiling()) {
         cir.setReturnValue(-512);
      }
   }

   @Inject(
      method = {"height"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$height(CallbackInfoReturnable<Integer> cir) {
      DimensionType type = (DimensionType)this;
      if (type.coordinateScale() == 8.0 && type.hasCeiling()) {
         cir.setReturnValue(2048);
      }
   }

   @Inject(
      method = {"logicalHeight"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$logicalHeight(CallbackInfoReturnable<Integer> cir) {
      DimensionType type = (DimensionType)this;
      if (type.coordinateScale() == 8.0 && type.hasCeiling()) {
         cir.setReturnValue(2048);
      }
   }
}
