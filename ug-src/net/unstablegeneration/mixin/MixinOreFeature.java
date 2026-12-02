package net.unstablegeneration.mixin;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration.TargetBlockState;
import net.unstablegeneration.UnstableConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({OreFeature.class})
public class MixinOreFeature {
   @Inject(
      method = {"place"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$cancelAncientDebris(FeaturePlaceContext<OreConfiguration> context, CallbackInfoReturnable<Boolean> cir) {
      if (!UnstableConfig.getInstance().ancientDebris) {
         for (TargetBlockState target : ((OreConfiguration)context.config()).targetStates) {
            if (target.state.is(Blocks.ANCIENT_DEBRIS)) {
               cir.setReturnValue(false);
               return;
            }
         }
      }
   }
}
