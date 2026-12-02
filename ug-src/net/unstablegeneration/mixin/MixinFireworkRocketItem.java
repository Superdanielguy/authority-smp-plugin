package net.unstablegeneration.mixin;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.unstablegeneration.UnstableConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FireworkRocketItem.class})
public class MixinFireworkRocketItem {
   @Inject(
      method = {"use"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$cancelFireworkUse(Level world, Player user, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      if (!UnstableConfig.getInstance().fireworkFarlands && (Math.abs(user.getX()) >= 1.2550821E7 || Math.abs(user.getZ()) >= 1.2550821E7)) {
         cir.setReturnValue(InteractionResult.PASS);
      }
   }

   @Inject(
      method = {"useOn"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$cancelFireworkUseOnBlock(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
      if (!UnstableConfig.getInstance().fireworkFarlands) {
         Player user = context.getPlayer();
         if (user != null && (Math.abs(user.getX()) >= 1.2550821E7 || Math.abs(user.getZ()) >= 1.2550821E7)) {
            cir.setReturnValue(InteractionResult.PASS);
         }
      }
   }
}
