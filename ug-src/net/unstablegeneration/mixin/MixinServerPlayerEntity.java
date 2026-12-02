package net.unstablegeneration.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.unstablegeneration.MistConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ServerPlayer.class})
public class MixinServerPlayerEntity {
   @Shadow
   private int requestedViewDistance;

   @Inject(
      method = {"requestedViewDistance"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$overrideViewDistanceInMist(CallbackInfoReturnable<Integer> cir) {
      ServerPlayer player = (ServerPlayer)this;
      double z = player.getZ();
      if (z >= -200000.0 && z <= -100000.0) {
         cir.setReturnValue(MistConfig.mistChunks);
      }
   }
}
