package net.unstablegeneration.mixin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheRadiusPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.unstablegeneration.MistConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Player.class})
public class MixinPlayerEntityTick {
   @Unique
   private static final Map<UUID, Float> unstableGen$mistGradient = new HashMap<>();
   @Unique
   private static final float FADE_STEP = 0.02F;
   @Unique
   private static final Map<UUID, Boolean> unstableGen$lastMistState = new HashMap<>();

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")}
   )
   private void unstableGen$onPlayerTick(CallbackInfo ci) {
      Player player = (Player)this;
      if (!player.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
         double z = player.getZ();
         boolean inMist = z >= -200000.0 && z <= -100000.0;
         UUID uuid = player.getUUID();
         boolean lastInMist = unstableGen$lastMistState.getOrDefault(uuid, false);
         if (inMist != lastInMist) {
            unstableGen$lastMistState.put(uuid, inMist);
            int targetDistance = inMist ? MistConfig.mistChunks : serverPlayer.requestedViewDistance();
            serverPlayer.connection.send(new ClientboundSetChunkCacheRadiusPacket(targetDistance));
         }

         float prevGradient = unstableGen$mistGradient.getOrDefault(uuid, 0.0F);
         float targetGradient = inMist ? 1.0F : 0.0F;
         float newGradient;
         if (prevGradient < targetGradient) {
            newGradient = Math.min(prevGradient + 0.02F, targetGradient);
         } else if (prevGradient > targetGradient) {
            newGradient = Math.max(prevGradient - 0.02F, targetGradient);
         } else {
            newGradient = prevGradient;
         }

         unstableGen$mistGradient.put(uuid, newGradient);
         boolean fogActive = newGradient > 0.001F;
         boolean isFading = Math.abs(newGradient - prevGradient) > 1.0E-4F;
         if (fogActive) {
            if (isFading || player.tickCount % 20 == 0) {
               serverPlayer.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.START_RAINING, 0.0F));
               serverPlayer.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, newGradient));
            }
         } else if (isFading) {
            if (player.level() instanceof ServerLevel serverWorld && !serverWorld.isRaining()) {
               serverPlayer.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.STOP_RAINING, 0.0F));
               serverPlayer.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, newGradient));
            }

            if (player.level() instanceof ServerLevel serverWorld && !serverWorld.isRaining()) {
               serverPlayer.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.STOP_RAINING, 0.0F));
               serverPlayer.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, 0.0F));
            }
         }

         if (player.tickCount % 100 == 0 && player.getZ() >= 1.26E7 && player.getZ() < 1.262E7) {
            ServerLevel world = (ServerLevel)player.level();
            if (world.getRandom().nextFloat() < 0.1F) {
               AABB box = new AABB(
                  player.getX() - 96.0, player.getY() - 48.0, player.getZ() - 96.0, player.getX() + 96.0, player.getY() + 48.0, player.getZ() + 96.0
               );
               List<Ravager> ravagers = world.getEntitiesOfClass(Ravager.class, box, entity -> true);
               if (ravagers.size() < 3) {
                  int distanceX = world.getRandom().nextIntBetweenInclusive(32, 72);
                  int distanceZ = world.getRandom().nextIntBetweenInclusive(32, 72);
                  if (world.getRandom().nextBoolean()) {
                     distanceX = -distanceX;
                  }

                  if (world.getRandom().nextBoolean()) {
                     distanceZ = -distanceZ;
                  }

                  int rx = (int)player.getX() + distanceX;
                  int rz = (int)player.getZ() + distanceZ;
                  double targetHeight = unstableGen$getRavengerHeight(rx, rz);
                  int ry = (int)Math.round(targetHeight);
                  BlockPos spawnPos = new BlockPos(rx, ry + 1, rz);
                  if (world.getBlockState(spawnPos).isAir() && world.getBlockState(spawnPos.above()).isAir()) {
                     Ravager ravager = new Ravager(EntityType.RAVAGER, world);
                     if (ravager != null) {
                        ravager.snapTo(rx + 0.5, ry + 1, rz + 0.5, world.getRandom().nextFloat() * 360.0F, 0.0F);
                        ravager.finalizeSpawn(world, world.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.NATURAL, null);
                        world.addFreshEntity(ravager);
                     }
                  }
               }
            }
         }
      }
   }

   private static double unstableGen$getRavengerHeight(int gx, int gz) {
      double largeHills = Math.sin(gx * 0.01) * Math.sin(gz * 0.01) * 22.0;
      double mediumHills = Math.sin(gx * 0.03 + 1.0) * Math.cos(gz * 0.03 + 2.0) * 8.0;
      double smallHills = Math.cos(gx * 0.07) * Math.sin(gz * 0.07) * 2.0;
      return 80.0 + largeHills + mediumHills + smallHills;
   }
}
