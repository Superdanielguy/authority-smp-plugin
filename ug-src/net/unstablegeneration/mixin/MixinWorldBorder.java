package net.unstablegeneration.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({WorldBorder.class})
public class MixinWorldBorder {
   @Inject(
      method = {"getDistanceToBorder(DD)D"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void disableBorderDistance(double x, double z, CallbackInfoReturnable<Double> cir) {
      cir.setReturnValue(2.9999999E7);
   }

   @Inject(
      method = {"getDistanceToBorder(Lnet/minecraft/world/entity/Entity;)D"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void disableBorderDistanceEntity(Entity entity, CallbackInfoReturnable<Double> cir) {
      cir.setReturnValue(2.9999999E7);
   }

   @Inject(
      method = {"isWithinBounds(DD)Z"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void disableBorderContains(double x, double z, CallbackInfoReturnable<Boolean> cir) {
      cir.setReturnValue(true);
   }
}
