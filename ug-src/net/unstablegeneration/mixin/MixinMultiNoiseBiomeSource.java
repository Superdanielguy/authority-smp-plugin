package net.unstablegeneration.mixin;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.Climate.Sampler;
import net.unstablegeneration.GreatSeaTerrain;
import net.unstablegeneration.UnstableGenerationMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({MultiNoiseBiomeSource.class})
public class MixinMultiNoiseBiomeSource {
   private Holder<Biome> unstableGen$oceanBiomeId = null;
   private Holder<Biome> unstableGen$beachBiomeId = null;
   private Holder<Biome> unstableGen$plainsBiomeId = null;
   private Holder<Biome> unstableGen$badlandsBiomeId = null;
   private boolean unstableGen$biomesInited = false;
   private boolean unstableGen$isNether = false;

   private static boolean isOceanOrRiverPath(String path) {
      return path.equals("ocean")
         || path.equals("deep_ocean")
         || path.equals("cold_ocean")
         || path.equals("deep_cold_ocean")
         || path.equals("lukewarm_ocean")
         || path.equals("deep_lukewarm_ocean")
         || path.equals("warm_ocean")
         || path.equals("frozen_ocean")
         || path.equals("deep_frozen_ocean")
         || path.equals("river")
         || path.equals("frozen_river");
   }

   @Inject(
      method = {"getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void unstableGen$overrideBiome(int x, int y, int z, Sampler noise, CallbackInfoReturnable<Holder<Biome>> cir) {
      int realX = x << 2;
      int realZ = z << 2;
      if (realX >= -285000 && !this.unstableGen$biomesInited) {
      }

      if (!this.unstableGen$biomesInited) {
         MultiNoiseBiomeSource source = (MultiNoiseBiomeSource)this;

         for (Holder<Biome> b : source.possibleBiomes()) {
            if (b.unwrapKey().isPresent()) {
               String path = ((ResourceKey)b.unwrapKey().get()).location().getPath();
               if (path.equals("deep_lukewarm_ocean")) {
                  this.unstableGen$oceanBiomeId = b;
               }

               if (path.equals("desert")) {
                  this.unstableGen$beachBiomeId = b;
               }

               if (path.equals("nether_wastes")) {
                  this.unstableGen$isNether = true;
               }

               if (path.equals("plains")) {
                  this.unstableGen$plainsBiomeId = b;
               }

               if (path.equals("badlands")) {
                  this.unstableGen$badlandsBiomeId = b;
               }
            }
         }

         if (this.unstableGen$oceanBiomeId != null && this.unstableGen$beachBiomeId != null) {
            this.unstableGen$biomesInited = true;
         }
      }

      if (this.unstableGen$isNether && y << 2 <= -50) {
         if (UnstableGenerationMod.UNDERWORLD_BIOME != null) {
            double oakNoise = GreatSeaTerrain.noise2D(realX / 300.0, realZ / 300.0, 9999L);
            if (oakNoise > 0.65 && UnstableGenerationMod.UNDERWORLD_OAK_BIOME != null) {
               cir.setReturnValue(UnstableGenerationMod.UNDERWORLD_OAK_BIOME);
            } else {
               cir.setReturnValue(UnstableGenerationMod.UNDERWORLD_BIOME);
            }
         }
      } else if (realZ <= -17550000) {
         if (UnstableGenerationMod.SNOWY_BIOME != null) {
            cir.setReturnValue(UnstableGenerationMod.SNOWY_BIOME);
         }
      } else if (realZ >= 12550000 && realZ < 12600000) {
         if (this.unstableGen$plainsBiomeId != null) {
            cir.setReturnValue(this.unstableGen$plainsBiomeId);
         } else if (UnstableGenerationMod.PLAINS_BIOME != null) {
            cir.setReturnValue(UnstableGenerationMod.PLAINS_BIOME);
         }
      } else {
         if (realZ >= 12600000 && realZ < 12620000) {
            if (this.unstableGen$badlandsBiomeId == null) {
               MultiNoiseBiomeSource source = (MultiNoiseBiomeSource)this;

               for (Holder<Biome> bx : source.possibleBiomes()) {
                  if (bx.unwrapKey().isPresent()) {
                     String pathx = ((ResourceKey)bx.unwrapKey().get()).location().getPath();
                     if (pathx.equals("badlands")) {
                        this.unstableGen$badlandsBiomeId = bx;
                     }
                  }
               }
            }

            if (this.unstableGen$badlandsBiomeId != null) {
               cir.setReturnValue(this.unstableGen$badlandsBiomeId);
               return;
            }
         }

         if (realZ >= 12620000 && realZ < 12670000 && UnstableGenerationMod.WARPED_FOREST_BIOME != null) {
            cir.setReturnValue(UnstableGenerationMod.WARPED_FOREST_BIOME);
         } else if (realX >= 12650000 && realX < 12802100) {
            if (realX >= 12801940) {
               if (this.unstableGen$oceanBiomeId != null) {
                  cir.setReturnValue(this.unstableGen$oceanBiomeId);
               }
            } else {
               List<Holder<Biome>> pool = UnstableGenerationMod.CHUNKLANDS_BIOMES;
               if (!pool.isEmpty()) {
                  int cx = Math.floorDiv(realX, 16);
                  if (realX >= 12800000) {
                     cx = 799999;
                  }

                  int cz = Math.floorDiv(realZ, 16);
                  long h = cx * 2654435761L ^ cz * 2246822519L;
                  h ^= h >>> 17;
                  h *= -4658895280553007687L;
                  h ^= h >>> 31;
                  h *= -7723592293110705685L;
                  h ^= h >>> 33;
                  int idx = (int)(Math.abs(h) % pool.size());
                  cir.setReturnValue(pool.get(idx));
               }
            }
         } else if (realX >= 12600000 && realX < 12650000) {
            if (UnstableGenerationMod.CHERRY_BIOME != null) {
               cir.setReturnValue(UnstableGenerationMod.CHERRY_BIOME);
            }
         } else if (realX >= 12575000 && realX < 12580000) {
            if (UnstableGenerationMod.SNOWY_BIOME != null) {
               cir.setReturnValue(UnstableGenerationMod.SNOWY_BIOME);
            }
         } else if (realX >= 12580000 && realX < 12600000) {
            boolean inValley = Math.abs(realZ) < 64;
            int realY = y << 2;
            if (!inValley && realY >= 250) {
               int cz = Math.floorDiv(realZ, 16);
               long hz = cz * 2654435761L;
               hz ^= hz >>> 17;
               hz *= -4658895280553007687L;
               hz ^= hz >>> 31;
               hz *= -7723592293110705685L;
               hz ^= hz >>> 33;
               int slot = (int)(Math.abs(hz) % 5L);
               Holder<Biome> bm = null;

               bm = switch (slot) {
                  case 0, 2 -> {
                     String target = slot == 0 ? "birch_forest" : "dark_forest";
                     MultiNoiseBiomeSource src = (MultiNoiseBiomeSource)this;

                     for (Holder<Biome> b : src.possibleBiomes()) {
                        if (b.unwrapKey().isPresent() && ((ResourceKey)b.unwrapKey().get()).location().getPath().equals(target)) {
                           yield b;
                        }
                     }
                  }
                  case 1 -> UnstableGenerationMod.CHERRY_BIOME;
                  case 3 -> UnstableGenerationMod.PLAINS_BIOME;
                  default -> UnstableGenerationMod.SNOWY_BIOME;
               };

               if (bm != null) {
                  cir.setReturnValue(bm);
               }
            } else if (UnstableGenerationMod.PLAINS_BIOME != null) {
               cir.setReturnValue(UnstableGenerationMod.PLAINS_BIOME);
            }
         } else {
            if (realX >= 12570000 && realX < 12573000) {
               int bx = Math.floorDiv(realX, 48);
               int bz = Math.floorDiv(realZ, 48);
               long worldSeed = UnstableGenerationMod.CACHED_SERVER != null ? UnstableGenerationMod.CACHED_SERVER.overworld().getSeed() : 0L;
               long h = bx * 3121L ^ bz * 1111L ^ worldSeed;
               int slot = (int)(Math.abs(h) % 8L);

               String target = switch (slot) {
                  case 0 -> "birch_forest";
                  case 1 -> "forest";
                  case 2 -> "taiga";
                  case 3 -> "cherry_grove";
                  case 4 -> "dark_forest";
                  case 5 -> "meadow";
                  case 6 -> "grove";
                  default -> "plains";
               };
               MultiNoiseBiomeSource src = (MultiNoiseBiomeSource)this;

               for (Holder<Biome> bxx : src.possibleBiomes()) {
                  if (bxx.unwrapKey().isPresent() && ((ResourceKey)bxx.unwrapKey().get()).location().getPath().equals(target)) {
                     cir.setReturnValue(bxx);
                     return;
                  }
               }

               if (UnstableGenerationMod.PLAINS_BIOME != null) {
                  cir.setReturnValue(UnstableGenerationMod.PLAINS_BIOME);
                  return;
               }
            }

            if (realX >= 12550821 && realX < 12600000) {
               if (UnstableGenerationMod.PLAINS_BIOME != null) {
                  cir.setReturnValue(UnstableGenerationMod.PLAINS_BIOME);
               }
            } else if (realX < 12802100 && realZ < 17550821) {
               if (realX >= -605000 && realX <= -595000) {
                  if (UnstableGenerationMod.SNOWY_BIOME != null) {
                     cir.setReturnValue(UnstableGenerationMod.SNOWY_BIOME);
                  }
               } else if (realZ >= -200000 && realZ <= -100000) {
                  if (UnstableGenerationMod.SNOWY_BIOME != null) {
                     cir.setReturnValue(UnstableGenerationMod.SNOWY_BIOME);
                  }
               } else {
                  boolean inOcean = realX < -250821.0 && realX > -1000000.0 && realZ > -350000.0 && realZ < 350000.0;
                  if (inOcean) {
                     if (this.unstableGen$oceanBiomeId == null) {
                        MultiNoiseBiomeSource source = (MultiNoiseBiomeSource)this;

                        for (Holder<Biome> bxxx : source.possibleBiomes()) {
                           if (bxxx.unwrapKey().isPresent()) {
                              String pathx = ((ResourceKey)bxxx.unwrapKey().get()).location().getPath();
                              if (pathx.equals("deep_lukewarm_ocean")) {
                                 this.unstableGen$oceanBiomeId = bxxx;
                              }
                           }
                        }
                     }

                     Holder<Biome> o = this.unstableGen$oceanBiomeId;
                     if (o != null) {
                        cir.setReturnValue(o);
                     }
                  } else {
                     boolean inZDonutRange = realZ >= -350821.0 && realZ <= 350821.0;
                     boolean inXDonutRange = realX >= -1000821.0 && realX <= -250000.0;
                     boolean isXBeach = inXDonutRange && inZDonutRange && (realX >= -250821.0 || realX <= -1000000.0);
                     boolean isZBeach = inXDonutRange && inZDonutRange && (realZ <= -350000.0 || realZ >= 350000.0);
                     if (isXBeach || isZBeach) {
                        if (this.unstableGen$beachBiomeId == null) {
                           MultiNoiseBiomeSource source = (MultiNoiseBiomeSource)this;

                           for (Holder<Biome> bxxxx : source.possibleBiomes()) {
                              if (bxxxx.unwrapKey().isPresent()) {
                                 String pathx = ((ResourceKey)bxxxx.unwrapKey().get()).location().getPath();
                                 if (pathx.equals("desert")) {
                                    this.unstableGen$beachBiomeId = bxxxx;
                                 }
                              }
                           }
                        }

                        Holder<Biome> bxxxxx = this.unstableGen$beachBiomeId != null ? this.unstableGen$beachBiomeId : UnstableGenerationMod.DESERT_BIOME;
                        if (bxxxxx != null) {
                           cir.setReturnValue(bxxxxx);
                        }
                     }
                  }
               }
            } else {
               if (UnstableGenerationMod.PLAINS_BIOME != null) {
                  cir.setReturnValue(UnstableGenerationMod.PLAINS_BIOME);
               }
            }
         }
      }
   }
}
