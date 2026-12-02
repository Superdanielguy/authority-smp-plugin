package net.unstablegeneration.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Ravager;
import net.unstablegeneration.UnstableConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Entity.class})
public class MixinMobEntity {
   @Inject(
      method = {"tick"},
      at = {@At("HEAD")}
   )
   private void unstableGen$cancelFarlandsSpawns(CallbackInfo ci) {
      Entity entity = (Entity)this;
      if (!entity.level().isClientSide()
         && !UnstableConfig.getInstance().mobsSpawnFarlands
         && entity instanceof Mob mob
         && (Math.abs(mob.getX()) >= 1.255E7 || Math.abs(mob.getZ()) >= 1.255E7)) {
         boolean isTamed = mob instanceof TamableAnimal && ((TamableAnimal)mob).isTame();
         if (!mob.hasCustomName() && !isTamed && !mob.isLeashed() && (!(mob instanceof Ravager) || !(Math.abs(mob.getZ()) >= 1.26E7))) {
            mob.discard();
         }
      }
   }
}
