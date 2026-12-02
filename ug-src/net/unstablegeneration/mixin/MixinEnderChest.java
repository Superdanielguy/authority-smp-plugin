package net.unstablegeneration.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.unstablegeneration.UnstableConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Player.class})
public class MixinEnderChest {
   @Inject(
      method = {"getEnderChestInventory"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$overrideEnderChest(CallbackInfoReturnable<PlayerEnderChestContainer> cir) {
      if (UnstableConfig.getInstance().enderchestWipe) {
         Player player = (Player)this;
         if (Math.abs(player.getX()) >= 1.2550821E7 || Math.abs(player.getZ()) >= 1.2550821E7) {
            cir.setReturnValue(new PlayerEnderChestContainer());
         }
      }
   }
}
