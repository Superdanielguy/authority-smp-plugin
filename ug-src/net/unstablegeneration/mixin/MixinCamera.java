package net.unstablegeneration.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Camera.class})
public class MixinCamera {
   @Inject(
      method = {"getFluidInCamera"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$overrideSubmersion(CallbackInfoReturnable<FogType> cir) {
      Camera camera = (Camera)this;
      Entity entity = camera.getEntity();
      if (entity != null) {
         double z = entity.getZ();
         if (z >= -200000.0 && z <= -100000.0) {
            cir.setReturnValue(FogType.NONE);
         }
      }
   }
}
