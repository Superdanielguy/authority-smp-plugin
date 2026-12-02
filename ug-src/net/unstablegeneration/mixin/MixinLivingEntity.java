package net.unstablegeneration.mixin;

import java.util.Collections;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.unstablegeneration.UnstableGenerationMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntity.class})
public class MixinLivingEntity {
   @Inject(
      method = {"checkTotemDeathProtection"},
      at = {@At("RETURN")}
   )
   private void unstableGen$onTryUseTotem(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
      if ((Boolean)cir.getReturnValue()) {
         LivingEntity entity = (LivingEntity)this;
         if (entity instanceof ServerPlayer player) {
            UUID uuid = player.getUUID();
            if (UnstableGenerationMod.TOTEM_STASIS_MAP.containsKey(uuid)) {
               UnstableGenerationMod.StasisLocation loc = UnstableGenerationMod.TOTEM_STASIS_MAP.remove(uuid);
               MinecraftServer server = UnstableGenerationMod.CACHED_SERVER;
               ServerLevel originWorld = (ServerLevel)player.level();
               ServerLevel targetWorld = server != null ? server.getLevel(loc.worldKey) : null;
               if (targetWorld != null) {
                  double ox = player.getX();
                  double oy = player.getY();
                  double oz = player.getZ();
                  originWorld.playSound(null, ox, oy, oz, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
                  originWorld.sendParticles(ParticleTypes.PORTAL, ox, oy + player.getRandom().nextDouble() * 2.0, oz, 32, 0.5, 0.5, 0.5, 0.05);
                  player.teleportTo(targetWorld, loc.x, loc.y, loc.z, Collections.emptySet(), loc.yaw, loc.pitch, false);
                  targetWorld.playSound(null, loc.x, loc.y, loc.z, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
                  targetWorld.sendParticles(ParticleTypes.PORTAL, loc.x, loc.y + player.getRandom().nextDouble() * 2.0, loc.z, 32, 0.5, 0.5, 0.5, 0.05);
               }
            }
         }
      }
   }
}
