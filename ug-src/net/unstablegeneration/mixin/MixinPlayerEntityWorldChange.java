package net.unstablegeneration.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ServerPlayer.class})
public class MixinPlayerEntityWorldChange {
   @Unique
   private boolean unstableGen$wasInUnderworld = false;

   @Inject(
      method = {"tick"},
      at = {@At("TAIL")}
   )
   private void unstableGen$tickUnderworldGamemode(CallbackInfo ci) {
      ServerPlayer self = (ServerPlayer)this;
      GameType current = self.gameMode.getGameModeForPlayer();
      if (current != GameType.CREATIVE && current != GameType.SPECTATOR) {
         boolean inUnderworld = ((Entity)this).level().dimension() == Level.NETHER && self.getY() < -50.0;
         if (inUnderworld && !this.unstableGen$wasInUnderworld) {
            self.setGameMode(GameType.ADVENTURE);
            this.unstableGen$wasInUnderworld = true;
         } else if (!inUnderworld && (this.unstableGen$wasInUnderworld || current == GameType.ADVENTURE)) {
            self.setGameMode(GameType.SURVIVAL);
            this.unstableGen$wasInUnderworld = false;
         }
      }
   }
}
