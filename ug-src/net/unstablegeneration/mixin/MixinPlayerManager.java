package net.unstablegeneration.mixin;

import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.unstablegeneration.UnstableConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerList.class})
public class MixinPlayerManager {
   @Inject(
      method = {"placeNewPlayer"},
      at = {@At("RETURN")}
   )
   private void unstableGen$welcomeMessage(Connection connection, ServerPlayer player, CommonListenerCookie clientData, CallbackInfo ci) {
      String uuid = player.getUUID().toString();
      UnstableConfig config = UnstableConfig.getInstance();
      if (!config.seenPlayers.contains(uuid)) {
         player.displayClientMessage(Component.literal(""), false);
         player.displayClientMessage(Component.literal("  §d✦ §d§lUNSTABLE GENERATION §r§7(v1.0.7) §8| §7by §dTsunddere"), false);
         player.displayClientMessage(Component.literal("  §7  Exploring §f• §dGreat Sea, Farlands, Underworld, Spokelands, The Mist"), false);
         player.displayClientMessage(Component.literal("  §7  Support §f• §d§nyoutube.com/@tsunddere"), false);
         player.displayClientMessage(Component.literal(""), false);
         config.seenPlayers.add(uuid);
         UnstableConfig.save();
      }
   }
}
