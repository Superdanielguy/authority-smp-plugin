package net.unstablegeneration.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.unstablegeneration.MistConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Options.class})
public class MixinGameOptions {
   @Inject(
      method = {"getEffectiveRenderDistance"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$clampFogHorizonForMist(CallbackInfoReturnable<Integer> cir) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null) {
         double z = client.player.getZ();
         if (z >= -200000.0 && z <= -100000.0) {
            cir.setReturnValue(MistConfig.mistChunks);
         }
      }
   }
}
