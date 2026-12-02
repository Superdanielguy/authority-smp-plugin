package net.unstablegeneration.mixin;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.portal.PortalShape;
import net.unstablegeneration.UnstableConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PortalShape.class})
public class MixinNetherPortal {
   @Inject(
      method = {"findEmptyPortalShape"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void unstableGen$preventChunklandsPortals(LevelAccessor world, BlockPos pos, Axis axis, CallbackInfoReturnable<Optional<PortalShape>> cir) {
      if (!UnstableConfig.getInstance().netherportalFarlands && pos.getZ() >= 12650000 && pos.getZ() < 12700000) {
         cir.setReturnValue(Optional.empty());
      }
   }
}
