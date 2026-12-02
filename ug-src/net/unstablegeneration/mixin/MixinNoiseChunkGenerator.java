package net.unstablegeneration.mixin;

import java.util.Random;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.unstablegeneration.GreatSeaTerrain;
import net.unstablegeneration.UnstableGenerationMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({NoiseBasedChunkGenerator.class})
public class MixinNoiseChunkGenerator {
   private static long chunkHashDecay(int cx, int cz) {
      long h = cx * 2654435761L ^ cz * 2246822519L;
      h ^= h >>> 17;
      h *= -4658895280553007687L;
      h ^= h >>> 31;
      h *= -7723592293110705685L;
      return h ^ h >>> 33;
   }

   private static double decayPillarTop(int cx, int cz) {
      long h = chunkHashDecay(cx, cz);
      double t = (h & 2147483647L) / 2.147483647E9;
      return 200.0 + t * 30.0;
   }

   @Unique
   private static double unstableGen$grad3D(int hash, double x, double y, double z) {
      int h = hash & 15;
      double u = h < 8 ? x : y;
      double v = h < 4 ? y : (h != 12 && h != 14 ? z : x);
      return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
   }

   @Unique
   private static double unstableGen$fade(double t) {
      return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
   }

   @Unique
   private static double unstableGen$lerp(double t, double a, double b) {
      return a + t * (b - a);
   }

   @Unique
   private static int unstableGen$hashCoord3D(int x, int y, int z, long seed) {
      long h = seed ^ x * -7046029254386353131L;
      h ^= y * 4547033064716201615L;
      h ^= z * 7809847782465536322L;
      h = (h ^ h >>> 30) * -4658895280553007687L;
      h = (h ^ h >>> 27) * -7723592293110705685L;
      return (int)(h ^ h >>> 31);
   }

   @Unique
   private static double unstableGen$noise3D(double x, double y, double z, long seed) {
      int xi = (int)Math.floor(x);
      int yi = (int)Math.floor(y);
      int zi = (int)Math.floor(z);
      double xf = x - xi;
      double yf = y - yi;
      double zf = z - zi;
      double u = unstableGen$fade(xf);
      double v = unstableGen$fade(yf);
      double w = unstableGen$fade(zf);
      double n000 = unstableGen$grad3D(unstableGen$hashCoord3D(xi, yi, zi, seed), xf, yf, zf);
      double n100 = unstableGen$grad3D(unstableGen$hashCoord3D(xi + 1, yi, zi, seed), xf - 1.0, yf, zf);
      double n010 = unstableGen$grad3D(unstableGen$hashCoord3D(xi, yi + 1, zi, seed), xf, yf - 1.0, zf);
      double n110 = unstableGen$grad3D(unstableGen$hashCoord3D(xi + 1, yi + 1, zi, seed), xf - 1.0, yf - 1.0, zf);
      double n001 = unstableGen$grad3D(unstableGen$hashCoord3D(xi, yi, zi + 1, seed), xf, yf, zf - 1.0);
      double n101 = unstableGen$grad3D(unstableGen$hashCoord3D(xi + 1, yi, zi + 1, seed), xf - 1.0, yf, zf - 1.0);
      double n011 = unstableGen$grad3D(unstableGen$hashCoord3D(xi, yi + 1, zi + 1, seed), xf, yf - 1.0, zf - 1.0);
      double n111 = unstableGen$grad3D(unstableGen$hashCoord3D(xi + 1, yi + 1, zi + 1, seed), xf - 1.0, yf - 1.0, zf - 1.0);
      double x00 = unstableGen$lerp(u, n000, n100);
      double x10 = unstableGen$lerp(u, n010, n110);
      double x01 = unstableGen$lerp(u, n001, n101);
      double x11 = unstableGen$lerp(u, n011, n111);
      double r0 = unstableGen$lerp(v, x00, x10);
      double r1 = unstableGen$lerp(v, x01, x11);
      return unstableGen$lerp(w, r0, r1);
   }

   @Unique
   private static void unstableGen$drawSpikeStep(ChunkAccess c, int botY, int topY, int startX, int startZ, double x, double y, double z, double coreR) {
      MutableBlockPos pos = new MutableBlockPos();
      if (!(coreR < 0.0)) {
         double effectiveCoreR = Math.max(0.75, coreR);
         double outerR = effectiveCoreR + 1.0;
         int minX = (int)Math.floor(x - outerR);
         int maxX = (int)Math.ceil(x + outerR);
         int minY = (int)Math.floor(y - outerR);
         int maxY = (int)Math.ceil(y + outerR);
         int minZ = (int)Math.floor(z - outerR);
         int maxZ = (int)Math.ceil(z + outerR);

         for (int by = minY; by <= maxY; by++) {
            if (by >= botY && by <= topY) {
               for (int bx = minX; bx <= maxX; bx++) {
                  int localX = bx - startX;
                  if (localX >= 0 && localX < 16) {
                     for (int bz = minZ; bz <= maxZ; bz++) {
                        int localZ = bz - startZ;
                        if (localZ >= 0 && localZ < 16) {
                           double dx = bx - x;
                           double dy = by - y;
                           double dz = bz - z;
                           double dist = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                           if (dist <= effectiveCoreR) {
                              pos.set(localX, by, localZ);
                              c.setBlockState(pos, Blocks.VERDANT_FROGLIGHT.defaultBlockState(), 0);
                           } else if (dist <= outerR) {
                              pos.set(localX, by, localZ);
                              BlockState current = c.getBlockState(pos);
                              if (current.isAir() || current.is(Blocks.GREEN_STAINED_GLASS) || current.is(Blocks.WATER) || current.is(Blocks.LAVA)) {
                                 c.setBlockState(pos, Blocks.GREEN_STAINED_GLASS.defaultBlockState(), 0);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Unique
   private static void unstableGen$traceSpike(
      ChunkAccess c,
      int botY,
      int topY,
      int startX,
      int startZ,
      double startX_g,
      double startY_g,
      double startZ_g,
      double startVx,
      double startVy,
      double startVz,
      double length,
      double baseRadius,
      double bendFactor,
      double theta,
      double[][] branchPositions,
      int branchCount,
      Random rand
   ) {
      double x = startX_g;
      double y = startY_g;
      double z = startZ_g;
      double startVH = Math.sqrt(startVx * startVx + startVz * startVz);
      double pitch = Math.atan2(startVy, startVH);
      double yaw = theta;
      double ds = 0.25;
      int numSteps = (int)(length / ds);

      for (int step = 0; step <= numSteps; step++) {
         double s = step * ds;
         double pct = s / length;
         pitch -= bendFactor * ds;
         double vH = Math.cos(pitch);
         double vy = Math.sin(pitch);
         double vx = Math.cos(yaw) * vH;
         double vz = Math.sin(yaw) * vH;
         x += vx * ds + (rand.nextDouble() - 0.5) * 0.15;
         y += vy * ds;
         z += vz * ds + (rand.nextDouble() - 0.5) * 0.15;
         double wobbleR = (rand.nextDouble() - 0.5) * 0.5;
         double coreR;
         if (pct < 0.8) {
            coreR = baseRadius + wobbleR;
         } else {
            double taperPct = (pct - 0.8) / 0.2;
            coreR = baseRadius * (1.0 - taperPct) + wobbleR;
         }

         unstableGen$drawSpikeStep(c, botY, topY, startX, startZ, x, y, z, coreR);
         if (branchPositions != null && branchCount > 0) {
            for (int b = 0; b < branchCount; b++) {
               double targetPct = 0.15 + b * 0.15;
               int targetStep = (int)(targetPct * length / ds);
               if (step == targetStep) {
                  branchPositions[b][0] = x;
                  branchPositions[b][1] = y;
                  branchPositions[b][2] = z;
               }
            }
         }
      }
   }

   @Inject(
      method = {"applyCarvers"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$suppressFarlandsCarvers(
      WorldGenRegion world,
      long seed,
      RandomState noiseConfig,
      BiomeManager biomeAccess,
      StructureManager structureAccessor,
      ChunkAccess chunk,
      CallbackInfo ci
   ) {
      int startX = chunk.getPos().getMinBlockX();
      int startZ = chunk.getPos().getMinBlockZ();
      if (Math.max(Math.abs(startX), Math.abs(startZ)) >= 12550000) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"fillFromNoise"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void unstableGen$populateNoise(
      Blender blender,
      RandomState noiseConfig,
      StructureManager structureAccessor,
      ChunkAccess chunk,
      CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir
   ) {
      int bottomY = chunk.getMinY();
      cir.setReturnValue(
         ((CompletableFuture)cir.getReturnValue())
            .thenApply(
               c -> {
                  int botY = c.getMinY();
                  int topY = botY + c.getHeight() - 1;
                  if (botY <= -100) {
                     MutableBlockPos pos = new MutableBlockPos();

                     for (int x = 0; x < 16; x++) {
                        for (int z = 0; z < 16; z++) {
                           int gx = c.getPos().getMinBlockX() + x;
                           int gz = c.getPos().getMinBlockZ() + z;
                           double noise = GreatSeaTerrain.noise2D(gx / 120.0, gz / 120.0, 1111L) * 15.0
                              + GreatSeaTerrain.noise2D(gx / 60.0, gz / 60.0, 2222L) * 5.0
                              + GreatSeaTerrain.noise2D(gx / 20.0, gz / 20.0, 3333L) * 2.0;
                           int surfY = -150 + (int)noise;
                           int s1 = Math.max(botY, -512);
                           int e1 = Math.min(topY, -1);

                           for (int y = s1; y <= e1; y++) {
                              pos.set(x, y, z);
                              if (!c.getBlockState(pos).isAir()) {
                                 c.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                              }
                           }

                           double hugeSoulNoise = GreatSeaTerrain.noise2D(gx / 800.0, gz / 800.0, 5555L);
                           boolean isHugeSoulLand = hugeSoulNoise > 0.65;
                           double patchNoise1 = GreatSeaTerrain.noise2D(gx / 60.0, gz / 60.0, 4444L);
                           double patchNoise2 = GreatSeaTerrain.noise2D(gx / 15.0, gz / 15.0, 4445L);
                           double combinedPatchNoise = patchNoise1 * 0.7 + patchNoise2 * 0.3;
                           boolean isLocalPatch = combinedPatchNoise > 0.35;
                           double mycNoise = GreatSeaTerrain.noise2D(gx / 40.0, gz / 40.0, 9999L);
                           boolean isMycelium = mycNoise > 0.75;
                           boolean soul = isHugeSoulLand || isLocalPatch;
                           BlockState base;
                           if (isMycelium) {
                              base = Blocks.MYCELIUM.defaultBlockState();
                           } else if (soul) {
                              base = Blocks.SOUL_SAND.defaultBlockState();
                           } else {
                              base = Blocks.MUD.defaultBlockState();
                           }

                           int s2 = Math.max(botY, -512);
                           int e2 = Math.min(topY, surfY);

                           for (int yx = s2; yx <= e2; yx++) {
                              pos.set(x, yx, z);
                              if (yx <= -508) {
                                 c.setBlockState(pos, Blocks.BEDROCK.defaultBlockState(), 0);
                              } else {
                                 boolean isCave = false;
                                 if (yx > -480) {
                                    boolean isSpaghetti = false;
                                    boolean isCheese = false;
                                    if (yx < surfY - 8) {
                                       double t1 = unstableGen$noise3D(gx / 30.0, yx / 25.0, gz / 30.0, 7777L);
                                       double t2 = unstableGen$noise3D(gx / 30.0, yx / 25.0, gz / 30.0, 8888L);
                                       isSpaghetti = Math.abs(t1) + Math.abs(t2) < 0.12;
                                       double cheese = unstableGen$noise3D(gx / 60.0, yx / 40.0, gz / 60.0, 9999L);
                                       isCheese = cheese > 0.65;
                                    }

                                    double ravineNoise = GreatSeaTerrain.noise2D(gx / 120.0, gz / 120.0, 1234L);
                                    double ravineMask = Math.abs(ravineNoise);
                                    double rCenterY = -280.0 + GreatSeaTerrain.noise2D(gx / 150.0, gz / 150.0, 2345L) * 120.0;
                                    double rHeight = 50.0 + GreatSeaTerrain.noise2D(gx / 80.0, gz / 80.0, 3456L) * 30.0;
                                    double yDist = Math.abs(yx - rCenterY) / rHeight;
                                    boolean isRavine = false;
                                    if (yDist < 1.0) {
                                       double rWidth = 0.04 * (1.0 - yDist * yDist);
                                       double rWiggle = unstableGen$noise3D(gx / 20.0, yx / 20.0, gz / 20.0, 4567L) * 0.015;
                                       if (ravineMask + rWiggle < rWidth) {
                                          isRavine = true;
                                       }
                                    }

                                    isCave = isSpaghetti || isCheese || isRavine;
                                 }

                                 if (isCave) {
                                    c.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                                 } else {
                                    c.setBlockState(pos, base, 0);
                                 }
                              }
                           }

                           if (isMycelium && surfY >= botY && surfY < topY) {
                              pos.set(x, surfY, z);
                              if (c.getBlockState(pos).is(Blocks.MYCELIUM)) {
                                 pos.set(x, surfY + 1, z);
                                 if (c.getBlockState(pos).isAir()) {
                                    long flowerHash = gx * 567891L ^ gz * 987654L;
                                    Random fRand = new Random(flowerHash);
                                    if (fRand.nextDouble() < 0.15) {
                                       BlockState flower = fRand.nextBoolean() ? Blocks.DANDELION.defaultBlockState() : Blocks.POPPY.defaultBlockState();
                                       c.setBlockState(pos, flower, 0);
                                    }
                                 }
                              }
                           }

                           double oakNoise = GreatSeaTerrain.noise2D(gx / 300.0, gz / 300.0, 9999L);
                           boolean isUnderworldOak = oakNoise > 0.65;
                           if (isUnderworldOak && surfY >= botY && surfY < topY) {
                              long treeHash = gx * 81985529216486895L ^ gz * 1147797409030816545L;
                              treeHash ^= treeHash >>> 15;
                              if (Math.abs(treeHash) % 100L < 12L) {
                                 int trunkHeight = 4 + (int)(Math.abs(treeHash >> 3) % 4L);

                                 for (int ty = 1; ty <= trunkHeight; ty++) {
                                    int treeY = surfY + ty;
                                    if (treeY <= topY) {
                                       pos.set(x, treeY, z);
                                       c.setBlockState(pos, Blocks.OAK_LOG.defaultBlockState(), 0);
                                    }
                                 }
                              }
                           }
                        }
                     }

                     int startX = c.getPos().getMinBlockX();
                     int startZ = c.getPos().getMinBlockZ();
                     long worldSeed = UnstableGenerationMod.CACHED_SERVER != null ? UnstableGenerationMod.CACHED_SERVER.overworld().getSeed() : 0L;
                     int cx = Math.floorDiv(startX, 16);
                     int cz = Math.floorDiv(startZ, 16);

                     for (int dcx = -4; dcx <= 4; dcx++) {
                        for (int dcz = -4; dcz <= 4; dcz++) {
                           int ncx = cx + dcx;
                           int ncz = cz + dcz;
                           long chunkSeed = worldSeed ^ ncx * 31298711L ^ ncz * 116129781L ^ 8888L;
                           Random rand = new Random(chunkSeed);
                           if (rand.nextDouble() < 0.005) {
                              int tcX = ncx * 16 + 2 + rand.nextInt(12);
                              int tcZ = ncz * 16 + 2 + rand.nextInt(12);
                              double noiseVal = GreatSeaTerrain.noise2D(tcX / 120.0, tcZ / 120.0, 1111L) * 15.0
                                 + GreatSeaTerrain.noise2D(tcX / 60.0, tcZ / 60.0, 2222L) * 5.0
                                 + GreatSeaTerrain.noise2D(tcX / 20.0, tcZ / 20.0, 3333L) * 2.0;
                              int tcY = -150 + (int)noiseVal;
                              double mainL = 36.0 + rand.nextDouble() * 24.0;
                              double mainRadius = 3.5 + rand.nextDouble() * 2.0;
                              double mainBend = 0.01 + rand.nextDouble() * 0.01;
                              double mainTheta = rand.nextDouble() * 2.0 * Math.PI;
                              double startVx = Math.cos(mainTheta) * (0.1 + rand.nextDouble() * 0.1);
                              double startVy = 0.9 + rand.nextDouble() * 0.1;
                              double startVz = Math.sin(mainTheta) * (0.1 + rand.nextDouble() * 0.1);
                              double vLen = Math.sqrt(startVx * startVx + startVy * startVy + startVz * startVz);
                              startVx /= vLen;
                              startVy /= vLen;
                              startVz /= vLen;
                              unstableGen$traceSpike(
                                 c,
                                 botY,
                                 topY,
                                 startX,
                                 startZ,
                                 tcX,
                                 tcY - 3,
                                 tcZ,
                                 startVx,
                                 startVy,
                                 startVz,
                                 mainL,
                                 mainRadius,
                                 mainBend,
                                 mainTheta,
                                 null,
                                 0,
                                 rand
                              );
                              int branchCount = 3 + rand.nextInt(4);

                              for (int b = 0; b < branchCount; b++) {
                                 double bX = tcX + (rand.nextDouble() - 0.5) * 8.0;
                                 double bY = tcY - 4 + (rand.nextDouble() - 0.5) * 3.0;
                                 double bZ = tcZ + (rand.nextDouble() - 0.5) * 8.0;
                                 double bL = mainL * (0.3 + rand.nextDouble() * 0.3);
                                 double bR = mainRadius * (0.4 + rand.nextDouble() * 0.3);
                                 double bBend = 0.01 + rand.nextDouble() * 0.02;
                                 double bTheta = rand.nextDouble() * 2.0 * Math.PI;
                                 double bVx = Math.cos(bTheta) * (0.5 + rand.nextDouble() * 0.4);
                                 double bVy = 0.4 + rand.nextDouble() * 0.3;
                                 double bVz = Math.sin(bTheta) * (0.5 + rand.nextDouble() * 0.4);
                                 double bLenSq = Math.sqrt(bVx * bVx + bVy * bVy + bVz * bVz);
                                 bVx /= bLenSq;
                                 bVy /= bLenSq;
                                 bVz /= bLenSq;
                                 unstableGen$traceSpike(c, botY, topY, startX, startZ, bX, bY, bZ, bVx, bVy, bVz, bL, bR, bBend, bTheta, null, 0, rand);
                              }
                           }
                        }
                     }
                  }

                  int sX = c.getPos().getMinBlockX();
                  int sZ = c.getPos().getMinBlockZ();
                  if (Math.max(Math.abs(sX), Math.abs(sZ)) >= 12550000) {
                     MutableBlockPos clrPos = new MutableBlockPos();

                     for (int x = 0; x < 16; x++) {
                        for (int z = 0; z < 16; z++) {
                           int gx = sX + x;
                           int gz = sZ + z;
                           if (Math.max(Math.abs(gx), Math.abs(gz)) >= 12550821 && (gx < 12801940 || gx >= 12802100) && (gx < 12900000 || gx > 12950000)) {
                              for (int yxx = botY; yxx <= topY; yxx++) {
                                 clrPos.set(x, yxx, z);
                                 BlockState bs = c.getBlockState(clrPos);
                                 if (bs.is(Blocks.WATER) || bs.is(Blocks.LAVA)) {
                                    c.setBlockState(clrPos, Blocks.AIR.defaultBlockState(), 0);
                                 }
                              }
                           }
                        }
                     }
                  }

                  int startX = c.getPos().getMinBlockX();
                  int startZ = c.getPos().getMinBlockZ();
                  int endX = c.getPos().getMaxBlockX();
                  int endZ = c.getPos().getMaxBlockZ();
                  if (startX >= 12802100 || startZ >= 17550821 || endX >= 12802100 || endZ >= 17550821) {
                     MutableBlockPos pos = new MutableBlockPos();
                     int modStartX = (startX % 512 + 512) % 512;
                     int modStartZ = (startZ % 512 + 512) % 512;

                     for (int x = 0; x < 16; x++) {
                        for (int zx = 0; zx < 16; zx++) {
                           int gx = startX + x;
                           int gz = startZ + zx;
                           if (gx < 12900000 || gx > 12950000) {
                              if (gx < 13302100 && gz < 22550821) {
                                 if (gx >= 12802100 || gz >= 17550821) {
                                    int dx = gx - 12802100;
                                    int dz = gz - 17550821;
                                    int maxDist = Math.max(Math.max(0, dx), Math.max(0, dz));
                                    int zoneIndex = maxDist / 250;
                                    double cellSizeD = 6.0 * Math.pow(1.5, zoneIndex);
                                    int spacing = (int)Math.min(cellSizeD, 1000000.0);
                                    int mx = (dx % 6 + 6) % 6;
                                    int mz = (dz % spacing + spacing) % spacing;

                                    for (int yxxx = botY; yxxx <= topY; yxxx++) {
                                       pos.set(x, yxxx, zx);
                                       int my = ((yxxx - 102) % spacing + spacing) % spacing;
                                       if (mx == 0 && my == 0 && mz == 0) {
                                          c.setBlockState(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                                       } else if (!c.getBlockState(pos).isAir()) {
                                          c.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                                       }
                                    }
                                 }
                              } else {
                                 int cx = (gx % 512 + 512) % 512;
                                 int cz = (gz % 512 + 512) % 512;
                                 if (cx < 128 && cz < 128) {
                                    int mx = (gx % 6 + 6) % 6;
                                    int mz = (gz % 6 + 6) % 6;

                                    for (int yxxxx = botY; yxxxx <= topY; yxxxx++) {
                                       pos.set(x, yxxxx, zx);
                                       if (yxxxx <= 252) {
                                          int my = (yxxxx % 6 + 6) % 6;
                                          if (mx == 0 && my == 0 && mz == 0) {
                                             c.setBlockState(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                                          } else if (!c.getBlockState(pos).isAir()) {
                                             c.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                                          }
                                       } else if (!c.getBlockState(pos).isAir()) {
                                          c.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                                       }
                                    }
                                 } else {
                                    for (int yxxxxx = botY; yxxxxx <= topY; yxxxxx++) {
                                       pos.set(x, yxxxxx, zx);
                                       if (!c.getBlockState(pos).isAir()) {
                                          c.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }

                     if (Math.max(Math.abs(startX), Math.abs(startZ)) >= 22550821 && modStartX == 64 && modStartZ == 64) {
                        long clusterX = startX >= 0 ? startX / 512 : (startX - 511) / 512;
                        long clusterZ = startZ >= 0 ? startZ / 512 : (startZ - 511) / 512;
                        Random rnd = new Random(clusterX * 31298711L ^ clusterZ * 116129781L);
                        if (rnd.nextFloat() < 0.05F) {
                           int px = startX + 8;
                           int pz = startZ + 8;
                           UnstableGenerationMod.SERVER_TASKS.offer(() -> {
                              MinecraftServer server = UnstableGenerationMod.CACHED_SERVER;
                              if (server != null) {
                                 ServerLevel w = server.getLevel(Level.OVERWORLD);
                                 if (w != null) {
                                    String cmd = String.format("place structure minecraft:desert_pyramid %d 253 %d", px, pz);

                                    try {
                                       server.getCommands().getDispatcher().execute(cmd, server.createCommandSourceStack().withLevel(w).withSuppressedOutput());
                                    } catch (Exception var6x) {
                                       UnstableGenerationMod.LOGGER.error("Failed to place pyramid", var6x);
                                    }
                                 }
                              }
                           });
                        }
                     }
                  }

                  if (startX >= 12630000 && startX < 12640000) {
                     MutableBlockPos pos2 = new MutableBlockPos();

                     for (int x = 0; x < 16; x++) {
                        for (int zxx = 0; zxx < 16; zxx++) {
                           int gx = startX + x;
                           int gz = startZ + zxx;

                           for (int yxxxxxx = topY; yxxxxxx >= botY; yxxxxxx--) {
                              pos2.set(x, yxxxxxx, zxx);
                              BlockState bs = c.getBlockState(pos2);
                              if (!bs.isAir() && !bs.is(Blocks.WATER) && !bs.is(Blocks.LAVA)) {
                                 pos2.set(x, yxxxxxx + 1, zxx);
                                 BlockState above = yxxxxxx == topY ? Blocks.AIR.defaultBlockState() : c.getBlockState(pos2);
                                 boolean isExposed = above.isAir();
                                 pos2.set(x, yxxxxxx, zxx);
                                 if (isExposed && bs.is(Blocks.STONE)) {
                                    c.setBlockState(pos2, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                                    long h = gx * 73856093L ^ yxxxxxx * 19349663L ^ gz * 83492791L;
                                    double rand = (h & 2147483647L) / 2.147483647E9;
                                    if (rand < 0.02) {
                                       pos2.set(x, yxxxxxx + 1, zxx);
                                       c.setBlockState(pos2, rand < 0.01 ? Blocks.DANDELION.defaultBlockState() : Blocks.POPPY.defaultBlockState(), 0);
                                    }

                                    for (int dy = 1; dy <= 3; dy++) {
                                       if (yxxxxxx - dy >= botY) {
                                          pos2.set(x, yxxxxxx - dy, zxx);
                                          if (c.getBlockState(pos2).is(Blocks.STONE)) {
                                             c.setBlockState(pos2, Blocks.DIRT.defaultBlockState(), 0);
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }

                  if (startX >= 12640000 && startX < 12642000) {
                     MutableBlockPos pos2 = new MutableBlockPos();

                     for (int x = 0; x < 16; x++) {
                        for (int zxx = 0; zxx < 16; zxx++) {
                           int gx = startX + x;
                           int gz = startZ + zxx;
                           double n1 = GreatSeaTerrain.noise2D(gx / 70.0, gz / 70.0, 1234L);
                           double n2 = GreatSeaTerrain.noise2D(gx / 35.0, gz / 35.0, 5678L);
                           double n3 = GreatSeaTerrain.noise2D(gx / 15.0, gz / 15.0, 9012L);
                           double ridge1 = 1.0 - Math.abs(n1);
                           double ridge2 = 1.0 - Math.abs(n2);
                           double ridge3 = 1.0 - Math.abs(n3);
                           double ridgeCombined = Math.pow(ridge1, 1.5) * 65.0 + Math.pow(ridge2, 1.5) * 20.0 + ridge3 * 8.0;
                           int surfY = 64 + (int)ridgeCombined;

                           for (int yxxxxxxx = topY; yxxxxxxx >= botY; yxxxxxxx--) {
                              pos2.set(x, yxxxxxxx, zxx);
                              if (yxxxxxxx <= surfY) {
                                 if (yxxxxxxx == surfY) {
                                    c.setBlockState(pos2, Blocks.SAND.defaultBlockState(), 0);
                                 } else if (yxxxxxxx >= surfY - 4) {
                                    c.setBlockState(pos2, Blocks.SANDSTONE.defaultBlockState(), 0);
                                 } else {
                                    c.setBlockState(pos2, Blocks.STONE.defaultBlockState(), 0);
                                 }
                              } else if (!c.getBlockState(pos2).isAir() && !c.getBlockState(pos2).is(Blocks.WATER)) {
                                 c.setBlockState(pos2, Blocks.AIR.defaultBlockState(), 0);
                              }
                           }
                        }
                     }
                  }

                  if (startX >= 12642000 && startX < 12645000) {
                     MutableBlockPos pos2 = new MutableBlockPos();

                     for (int x = 0; x < 16; x++) {
                        for (int zxx = 0; zxx < 16; zxx++) {
                           for (int yxxxxxxxx = topY; yxxxxxxxx >= botY; yxxxxxxxx--) {
                              pos2.set(x, yxxxxxxxx, zxx);
                              BlockState bs = c.getBlockState(pos2);
                              if (bs.is(Blocks.STONE)) {
                                 pos2.set(x, yxxxxxxxx + 1, zxx);
                                 BlockState above = yxxxxxxxx == topY ? Blocks.AIR.defaultBlockState() : c.getBlockState(pos2);
                                 pos2.set(x, yxxxxxxxx, zxx);
                                 if (above.isAir()) {
                                    c.setBlockState(pos2, Blocks.SAND.defaultBlockState(), 0);
                                 } else {
                                    c.setBlockState(pos2, Blocks.SANDSTONE.defaultBlockState(), 0);
                                 }
                              } else if (bs.is(Blocks.GRASS_BLOCK) || bs.is(Blocks.DIRT)) {
                                 pos2.set(x, yxxxxxxxx + 1, zxx);
                                 BlockState above = yxxxxxxxx == topY ? Blocks.AIR.defaultBlockState() : c.getBlockState(pos2);
                                 pos2.set(x, yxxxxxxxx, zxx);
                                 if (above.isAir()) {
                                    c.setBlockState(pos2, Blocks.SAND.defaultBlockState(), 0);
                                 } else {
                                    c.setBlockState(pos2, Blocks.SANDSTONE.defaultBlockState(), 0);
                                 }
                              }
                           }
                        }
                     }
                  }

                  if (startX >= 12650000 && startX < 12800500) {
                     MutableBlockPos pos2 = new MutableBlockPos();

                     for (int x = 0; x < 16; x++) {
                        for (int zxx = 0; zxx < 16; zxx++) {
                           int gx = startX + x;
                           int gz = startZ + zxx;
                           int cx = Math.floorDiv(gx, 16);
                           int cz = Math.floorDiv(gz, 16);
                           long h = cx * 2654435761L ^ cz * 2246822519L;
                           h ^= h >>> 17;
                           h *= -4658895280553007687L;
                           h ^= h >>> 31;
                           h *= -7723592293110705685L;
                           h ^= h >>> 33;
                           int biomeIdx = (int)(Math.abs(h) % 20L);
                           BlockState topBlock = Blocks.GRASS_BLOCK.defaultBlockState();
                           BlockState underBlock = Blocks.DIRT.defaultBlockState();
                           if (biomeIdx == 8) {
                              topBlock = Blocks.SAND.defaultBlockState();
                              underBlock = Blocks.SANDSTONE.defaultBlockState();
                           } else if (biomeIdx == 9 || biomeIdx == 19) {
                              topBlock = Blocks.RED_SAND.defaultBlockState();
                              underBlock = Blocks.TERRACOTTA.defaultBlockState();
                           } else if (biomeIdx == 5 || biomeIdx == 6) {
                              topBlock = Blocks.SNOW_BLOCK.defaultBlockState();
                              underBlock = Blocks.DIRT.defaultBlockState();
                           } else if (biomeIdx == 17) {
                              topBlock = Blocks.MYCELIUM.defaultBlockState();
                              underBlock = Blocks.DIRT.defaultBlockState();
                           }

                           for (int yxxxxxxxxx = topY; yxxxxxxxxx >= botY; yxxxxxxxxx--) {
                              pos2.set(x, yxxxxxxxxx, zxx);
                              BlockState bs = c.getBlockState(pos2);
                              if (!bs.isAir() && !bs.is(Blocks.WATER)) {
                                 pos2.set(x, yxxxxxxxxx + 1, zxx);
                                 BlockState above = yxxxxxxxxx == topY ? Blocks.AIR.defaultBlockState() : c.getBlockState(pos2);
                                 boolean isExposed = above.isAir() || above.is(Blocks.WATER);
                                 pos2.set(x, yxxxxxxxxx, zxx);
                                 if (isExposed && bs.is(Blocks.STONE)) {
                                    c.setBlockState(pos2, topBlock, 0);

                                    for (int dyx = 1; dyx <= 2; dyx++) {
                                       if (yxxxxxxxxx - dyx >= botY) {
                                          pos2.set(x, yxxxxxxxxx - dyx, zxx);
                                          if (c.getBlockState(pos2).is(Blocks.STONE)) {
                                             c.setBlockState(pos2, underBlock, 0);
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }

                  if (startX >= 12800000) {
                     MutableBlockPos pos2 = new MutableBlockPos();

                     for (int x = 0; x < 16; x++) {
                        for (int zxx = 0; zxx < 16; zxx++) {
                           int gx = startX + x;
                           int gz = startZ + zxx;
                           if (gx >= 12801940 && gx < 12802100) {
                              for (int yxxxxxxxxxx = topY; yxxxxxxxxxx >= botY; yxxxxxxxxxx--) {
                                 pos2.set(x, yxxxxxxxxxx, zxx);
                                 if (yxxxxxxxxxx >= 60 && yxxxxxxxxxx <= 62) {
                                    c.setBlockState(pos2, Blocks.WATER.defaultBlockState(), 0);
                                 } else {
                                    BlockState bs = c.getBlockState(pos2);
                                    if (!bs.isAir()) {
                                       c.setBlockState(pos2, Blocks.AIR.defaultBlockState(), 0);
                                    }
                                 }
                              }
                           } else if (gx < 12802100) {
                              double fadeAlpha = (gx - 1.28008E7) / 1200.0;
                              fadeAlpha = Math.max(0.0, Math.min(1.0, fadeAlpha));
                              double cellSizeD = Math.pow(32.0, fadeAlpha);
                              int cellSize = Math.max(1, (int)cellSizeD);
                              int cxDecay = 799999;
                              int czDecay = Math.floorDiv(gz, 16);
                              long hd = cxDecay * 2654435761L ^ czDecay * 2246822519L;
                              hd ^= hd >>> 17;
                              hd *= -4658895280553007687L;
                              hd ^= hd >>> 31;
                              hd *= -7723592293110705685L;
                              hd ^= hd >>> 33;
                              int biomeIdx = (int)(Math.abs(hd) % 20L);
                              BlockState topBlock = Blocks.GRASS_BLOCK.defaultBlockState();
                              BlockState fillBlock = Blocks.STONE.defaultBlockState();
                              if (biomeIdx == 8) {
                                 topBlock = Blocks.SAND.defaultBlockState();
                                 fillBlock = Blocks.SANDSTONE.defaultBlockState();
                              } else if (biomeIdx == 9 || biomeIdx == 19) {
                                 topBlock = Blocks.RED_SAND.defaultBlockState();
                                 fillBlock = Blocks.TERRACOTTA.defaultBlockState();
                              } else if (biomeIdx == 5 || biomeIdx == 6) {
                                 topBlock = Blocks.SNOW_BLOCK.defaultBlockState();
                              } else if (biomeIdx == 17) {
                                 topBlock = Blocks.MYCELIUM.defaultBlockState();
                              }

                              int repeatedX = 12799984 + (gx & 15);
                              double tH = (hd & 2147483647L) / 2.147483647E9;
                              double pillarTop = 200.0 + tH * 30.0;
                              double rand1 = (hd & 65535L) / 65535.0;
                              double rand2 = (hd >> 16 & 65535L) / 65535.0;
                              double rand3 = (hd >> 32 & 65535L) / 65535.0;
                              double rand4 = (hd >> 48 & 65535L) / 65535.0;
                              double f1 = 0.04 + rand1 * 0.06;
                              double a1 = 4.0 + rand2 * 15.0;
                              double f2 = 0.15 + rand3 * 0.1;
                              double a2 = 1.0 + rand4 * 5.0;
                              double px1 = rand2 * 100.0;
                              double pz1 = rand3 * 100.0;
                              double px2 = rand4 * 100.0;
                              double pz2 = rand1 * 100.0;
                              double tNoise = a1 * Math.sin((repeatedX + px1) * f1) * Math.cos((gz + pz1) * f1)
                                 + a2 * Math.sin((repeatedX + px2) * f2) * Math.cos((gz + pz2) * f2);
                              int archetype = (int)(rand1 * 5.0);
                              if (archetype == 0) {
                                 tNoise *= 0.3;
                              } else if (archetype == 1) {
                                 tNoise = tNoise * 2.5 + 5.0;
                              } else if (archetype == 2) {
                                 tNoise = -Math.abs(tNoise) * 2.0;
                              } else if (archetype == 3) {
                                 tNoise *= 1.2;
                              } else {
                                 double f3 = 0.4 + rand1 * 0.2;
                                 double a3 = 3.0 + rand2 * 3.0;
                                 tNoise += a3 * Math.sin((repeatedX + px1) * f3) * Math.cos((gz + pz1) * f3);
                              }

                              double terrainHeight = pillarTop + tNoise;
                              int localZ = gz - czDecay * 16;
                              int patternZ = Math.floorMod(czDecay, 3);
                              if (patternZ == 2) {
                                 terrainHeight -= (15 - localZ) * 2.5;
                              }

                              double steepness = fadeAlpha * fadeAlpha * 2.5;
                              boolean prevWasTop = false;

                              for (int yxxxxxxxxxxx = topY; yxxxxxxxxxxx >= botY; yxxxxxxxxxxx--) {
                                 pos2.set(x, yxxxxxxxxxxx, zxx);
                                 BlockState bs = c.getBlockState(pos2);
                                 if (bs.is(Blocks.LAVA)) {
                                    c.setBlockState(pos2, Blocks.AIR.defaultBlockState(), 0);
                                    prevWasTop = false;
                                 } else {
                                    boolean inTerrain = yxxxxxxxxxxx <= (int)terrainHeight;
                                    if (!inTerrain) {
                                       if (!bs.isAir()) {
                                          c.setBlockState(pos2, Blocks.AIR.defaultBlockState(), 0);
                                       }

                                       prevWasTop = false;
                                    } else {
                                       int modX = Math.floorMod(gx, cellSize);
                                       int modZ = Math.floorMod(gz, cellSize);
                                       int modY = Math.floorMod(yxxxxxxxxxxx, cellSize);
                                       int distX = Math.min(modX, cellSize - modX);
                                       int distZ = Math.min(modZ, cellSize - modZ);
                                       int distY = Math.min(modY, cellSize - modY);
                                       int chebDist = Math.max(distX, Math.max(distY, distZ));
                                       double survivalProb = Math.max(0.0, 1.0 - chebDist * steepness);
                                       long bh = gx * 73856093L ^ yxxxxxxxxxxx * 19349663L ^ gz * 83492791L;
                                       bh ^= bh >>> 16;
                                       bh *= 2246822507L;
                                       bh ^= bh >>> 13;
                                       bh *= 3266489909L;
                                       bh ^= bh >>> 16;
                                       double rand = (bh & 2147483647L) / 2.147483647E9;
                                       if (rand >= survivalProb) {
                                          c.setBlockState(pos2, Blocks.AIR.defaultBlockState(), 0);
                                          prevWasTop = false;
                                       } else if (!prevWasTop) {
                                          c.setBlockState(pos2, topBlock, 0);
                                          prevWasTop = true;
                                       } else {
                                          c.setBlockState(pos2, fillBlock, 0);
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }

                  int flStartZ = c.getPos().getMinBlockZ();
                  int flEndZ = c.getPos().getMaxBlockZ();
                  if (flEndZ <= -17550000) {
                     MutableBlockPos pos2 = new MutableBlockPos();

                     for (int x = 0; x < 16; x++) {
                        for (int zxxx = 0; zxxx < 16; zxxx++) {
                           int topSolid = Integer.MIN_VALUE;

                           for (int yxxxxxxxxxxxx = topY; yxxxxxxxxxxxx >= botY; yxxxxxxxxxxxx--) {
                              pos2.set(x, yxxxxxxxxxxxx, zxxx);
                              BlockState bs = c.getBlockState(pos2);
                              if (!bs.isAir() && !bs.is(Blocks.WATER) && !bs.is(Blocks.LAVA)) {
                                 topSolid = yxxxxxxxxxxxx;
                                 break;
                              }
                           }

                           if (topSolid != Integer.MIN_VALUE) {
                              pos2.set(x, topSolid, zxxx);
                              c.setBlockState(pos2, Blocks.SNOW_BLOCK.defaultBlockState(), 0);

                              for (int yxxxxxxxxxxxxx = topSolid + 1; yxxxxxxxxxxxxx <= topY; yxxxxxxxxxxxxx++) {
                                 pos2.set(x, yxxxxxxxxxxxxx, zxxx);
                                 BlockState bs = c.getBlockState(pos2);
                                 if (bs.is(Blocks.SNOW)
                                    || bs.is(Blocks.SNOW_BLOCK)
                                    || bs.is(Blocks.ICE)
                                    || bs.is(Blocks.PACKED_ICE)
                                    || bs.is(Blocks.BLUE_ICE)
                                    || !bs.isAir()) {
                                    c.setBlockState(pos2, Blocks.AIR.defaultBlockState(), 0);
                                 }
                              }
                           }
                        }
                     }
                  }

                  if (startZ >= 12552000 && startZ < 12600000) {
                     MutableBlockPos pos2 = new MutableBlockPos();

                     for (int x = 0; x < 16; x++) {
                        for (int zxxx = 0; zxxx < 16; zxxx++) {
                           int gx = c.getPos().getMinBlockX() + x;
                           int gz = startZ + zxxx;
                           if (gz >= 12552000 && gz < 12555000) {
                              for (int yxxxxxxxxxxxxxx = topY; yxxxxxxxxxxxxxx >= botY; yxxxxxxxxxxxxxx--) {
                                 pos2.set(x, yxxxxxxxxxxxxxx, zxxx);
                                 BlockState bs = c.getBlockState(pos2);
                                 if (bs.is(Blocks.WATER)) {
                                    c.setBlockState(pos2, Blocks.STONE.defaultBlockState(), 0);
                                    bs = Blocks.STONE.defaultBlockState();
                                 }

                                 if (!bs.isAir()) {
                                    pos2.set(x, yxxxxxxxxxxxxxx + 1, zxxx);
                                    BlockState above = yxxxxxxxxxxxxxx == topY ? Blocks.AIR.defaultBlockState() : c.getBlockState(pos2);
                                    boolean isExposed = above.isAir();
                                    pos2.set(x, yxxxxxxxxxxxxxx, zxxx);
                                    if (isExposed && bs.is(Blocks.STONE)) {
                                       c.setBlockState(pos2, Blocks.MOSS_BLOCK.defaultBlockState(), 0);
                                       if (c.getBlockState(pos2).is(Blocks.MOSS_BLOCK)) {
                                          long fh = gx * 31298711L ^ gz * 116129781L;
                                          double frand = Math.abs(fh) % 100L / 100.0;
                                          if (frand < 0.6) {
                                             pos2.set(x, yxxxxxxxxxxxxxx + 1, zxxx);
                                             BlockState flower;
                                             if (frand < 0.2) {
                                                flower = Blocks.OXEYE_DAISY.defaultBlockState();
                                             } else if (frand < 0.4) {
                                                flower = Blocks.ALLIUM.defaultBlockState();
                                             } else {
                                                flower = Blocks.DANDELION.defaultBlockState();
                                             }

                                             c.setBlockState(pos2, flower, 0);
                                          }
                                       }

                                       for (int dyxx = 1; dyxx <= 3; dyxx++) {
                                          if (yxxxxxxxxxxxxxx - dyxx >= botY) {
                                             pos2.set(x, yxxxxxxxxxxxxxx - dyxx, zxxx);
                                             if (c.getBlockState(pos2).is(Blocks.STONE)) {
                                                c.setBlockState(pos2, Blocks.DIRT.defaultBlockState(), 0);
                                             }
                                          }
                                       }
                                    }
                                 }
                              }
                           }

                           if (gz >= 12556000 && gz < 12558000) {
                              for (int yxxxxxxxxxxxxxx = topY; yxxxxxxxxxxxxxx >= botY; yxxxxxxxxxxxxxx--) {
                                 pos2.set(x, yxxxxxxxxxxxxxx, zxxx);
                                 BlockState bsx = c.getBlockState(pos2);
                                 if (bsx.is(Blocks.WATER)) {
                                    c.setBlockState(pos2, Blocks.STONE.defaultBlockState(), 0);
                                    bsx = Blocks.STONE.defaultBlockState();
                                 }

                                 if (!bsx.isAir()) {
                                    pos2.set(x, yxxxxxxxxxxxxxx + 1, zxxx);
                                    BlockState above = yxxxxxxxxxxxxxx == topY ? Blocks.AIR.defaultBlockState() : c.getBlockState(pos2);
                                    boolean isExposed = above.isAir();
                                    pos2.set(x, yxxxxxxxxxxxxxx, zxxx);
                                    if (isExposed && bsx.is(Blocks.STONE)) {
                                       double netherrackNoise = Math.sin(gx * 0.1) * Math.sin(gz * 0.1);
                                       if (netherrackNoise > 0.4) {
                                          c.setBlockState(pos2, Blocks.NETHERRACK.defaultBlockState(), 0);
                                       } else {
                                          c.setBlockState(pos2, Blocks.CRIMSON_NYLIUM.defaultBlockState(), 0);
                                          pos2.set(x, yxxxxxxxxxxxxxx + 1, zxxx);
                                          long rh = gx * 31298711L ^ gz * 116129781L;
                                          double rrand = Math.abs(rh) % 100L / 100.0;
                                          if (rrand < 0.6) {
                                             c.setBlockState(pos2, Blocks.CRIMSON_ROOTS.defaultBlockState(), 0);
                                          }

                                          pos2.set(x, yxxxxxxxxxxxxxx, zxxx);
                                       }

                                       for (int dyxxx = 1; dyxxx <= 3; dyxxx++) {
                                          if (yxxxxxxxxxxxxxx - dyxxx >= botY) {
                                             pos2.set(x, yxxxxxxxxxxxxxx - dyxxx, zxxx);
                                             if (c.getBlockState(pos2).is(Blocks.STONE)) {
                                                c.setBlockState(pos2, Blocks.NETHERRACK.defaultBlockState(), 0);
                                             }
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }

                  if (startX >= 12580000 && startX < 12600000) {
                     MutableBlockPos pos2 = new MutableBlockPos();
                     int cz = Math.floorDiv(startZ, 16);
                     long hz = cz * 2654435761L;
                     hz ^= hz >>> 17;
                     hz *= -4658895280553007687L;
                     hz ^= hz >>> 31;
                     hz *= -7723592293110705685L;
                     hz ^= hz >>> 33;
                     int biomeSlot = (int)(Math.abs(hz) % 5L);

                     for (int x = 0; x < 16; x++) {
                        for (int zxxx = 0; zxxx < 16; zxxx++) {
                           int gzx = startZ + zxxx;
                           boolean inValley = Math.abs(gzx) < 64;
                           int surfY = inValley ? 246 : 256;

                           for (int yxxxxxxxxxxxxxx = botY; yxxxxxxxxxxxxxx <= topY; yxxxxxxxxxxxxxx++) {
                              pos2.set(x, yxxxxxxxxxxxxxx, zxxx);
                              if (!c.getBlockState(pos2).isAir()) {
                                 c.setBlockState(pos2, Blocks.AIR.defaultBlockState(), 0);
                              }
                           }

                           for (int yxxxxxxxxxxxxxxx = botY; yxxxxxxxxxxxxxxx <= surfY; yxxxxxxxxxxxxxxx++) {
                              pos2.set(x, yxxxxxxxxxxxxxxx, zxxx);
                              int depth = surfY - yxxxxxxxxxxxxxxx;
                              int cycle = depth % 20;
                              if (cycle == 0) {
                                 c.setBlockState(pos2, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                              } else if (cycle == 1 || cycle == 2) {
                                 c.setBlockState(pos2, Blocks.DIRT.defaultBlockState(), 0);
                              } else if (cycle == 3 || cycle == 4) {
                                 c.setBlockState(pos2, Blocks.STONE.defaultBlockState(), 0);
                              }
                           }

                           if (!inValley && biomeSlot == 4) {
                              pos2.set(x, surfY + 1, zxxx);
                              c.setBlockState(pos2, Blocks.SNOW.defaultBlockState(), 0);
                           }
                        }
                     }

                     boolean chunkInValley = Math.abs(startZ + 8) < 64;
                     if (!chunkInValley) {
                        int treeX = 8;
                        int treeZ = 8;
                        int baseSurfY = 256;

                        for (int layerSurfY = baseSurfY; layerSurfY >= botY + 20; layerSurfY -= 20) {
                           int treeSurfY = layerSurfY + 1;
                           int trunkHeight;
                           BlockState logBlock;
                           BlockState leafBlock;
                           if (layerSurfY == baseSurfY) {
                              switch (biomeSlot) {
                                 case 0:
                                    trunkHeight = 6;
                                    logBlock = Blocks.BIRCH_LOG.defaultBlockState();
                                    leafBlock = Blocks.BIRCH_LEAVES.defaultBlockState();
                                    break;
                                 case 1:
                                    trunkHeight = 5;
                                    logBlock = Blocks.CHERRY_LOG.defaultBlockState();
                                    leafBlock = Blocks.CHERRY_LEAVES.defaultBlockState();
                                    break;
                                 case 2:
                                    trunkHeight = 5;
                                    logBlock = Blocks.DARK_OAK_LOG.defaultBlockState();
                                    leafBlock = Blocks.DARK_OAK_LEAVES.defaultBlockState();
                                    break;
                                 case 3:
                                    trunkHeight = 5;
                                    logBlock = Blocks.OAK_LOG.defaultBlockState();
                                    leafBlock = Blocks.OAK_LEAVES.defaultBlockState();
                                    break;
                                 default:
                                    trunkHeight = 7;
                                    logBlock = Blocks.SPRUCE_LOG.defaultBlockState();
                                    leafBlock = Blocks.SPRUCE_LEAVES.defaultBlockState();
                              }
                           } else {
                              trunkHeight = 5;
                              logBlock = Blocks.OAK_LOG.defaultBlockState();
                              leafBlock = Blocks.OAK_LEAVES.defaultBlockState();
                           }

                           for (int tyx = 0; tyx < trunkHeight; tyx++) {
                              if (treeSurfY + tyx <= topY) {
                                 pos2.set(treeX, treeSurfY + tyx, treeZ);
                                 c.setBlockState(pos2, logBlock, 0);
                              }
                           }

                           int topTrunk = treeSurfY + trunkHeight;

                           for (int lx = -2; lx <= 2; lx++) {
                              for (int lz = -2; lz <= 2; lz++) {
                                 for (int ly = -2; ly <= 1; ly++) {
                                    int bx = treeX + lx;
                                    int bz = treeZ + lz;
                                    int by = topTrunk + ly;
                                    if (bx >= 0 && bx < 16 && bz >= 0 && bz < 16 && by <= topY && by >= botY && (lx != 0 || lz != 0 || ly >= 0)) {
                                       int dist = Math.abs(lx) + Math.abs(ly) + Math.abs(lz);
                                       if (dist <= 4) {
                                          pos2.set(bx, by, bz);
                                          if (c.getBlockState(pos2).isAir()) {
                                             c.setBlockState(pos2, leafBlock, 0);
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }

                  if (startX >= 12570000 && startX < 12573000) {
                     long worldSeed = UnstableGenerationMod.CACHED_SERVER != null ? UnstableGenerationMod.CACHED_SERVER.overworld().getSeed() : 0L;
                     MutableBlockPos pos2 = new MutableBlockPos();

                     for (int x = 0; x < 16; x++) {
                        int gxx = startX + x;

                        for (int zxxx = 0; zxxx < 16; zxxx++) {
                           int gzx = startZ + zxxx;
                           double n1 = GreatSeaTerrain.noise2D(gxx * 0.004, gzx * 0.004, 9999L ^ worldSeed);
                           double n2 = GreatSeaTerrain.noise2D(gxx * 0.015, gzx * 0.015, 8888L ^ worldSeed);
                           double h = 80.0 + n1 * 60.0 + n2 * 15.0;
                           boolean wasAir = true;

                           for (int yxxxxxxxxxxxxxxxx = topY; yxxxxxxxxxxxxxxxx >= botY; yxxxxxxxxxxxxxxxx--) {
                              pos2.set(x, yxxxxxxxxxxxxxxxx, zxxx);
                              if (yxxxxxxxxxxxxxxxx <= -50) {
                                 if (!c.getBlockState(pos2).isAir()) {
                                    c.setBlockState(pos2, Blocks.AIR.defaultBlockState(), 0);
                                 }

                                 wasAir = true;
                              } else {
                                 double m1 = GreatSeaTerrain.noise2D(gxx * 0.01, gzx * 0.01, 7777L ^ worldSeed);
                                 double m2 = GreatSeaTerrain.noise2D(gxx * 0.02, yxxxxxxxxxxxxxxxx * 0.05, 6666L ^ worldSeed);
                                 double m3 = GreatSeaTerrain.noise2D(gzx * 0.02, yxxxxxxxxxxxxxxxx * 0.05, 5555L ^ worldSeed);
                                 double mask = m1 + m2 + m3;
                                 if (yxxxxxxxxxxxxxxxx <= h && mask > 0.4) {
                                    if (yxxxxxxxxxxxxxxxx > -45) {
                                       if (wasAir) {
                                          c.setBlockState(pos2, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                                       } else {
                                          double m1_u = GreatSeaTerrain.noise2D(gxx * 0.01, gzx * 0.01, 7777L ^ worldSeed);
                                          double m2_u = GreatSeaTerrain.noise2D(gxx * 0.02, (yxxxxxxxxxxxxxxxx + 3) * 0.05, 6666L ^ worldSeed);
                                          double m3_u = GreatSeaTerrain.noise2D(gzx * 0.02, (yxxxxxxxxxxxxxxxx + 3) * 0.05, 5555L ^ worldSeed);
                                          boolean wasTopRecent = yxxxxxxxxxxxxxxxx + 3 > h || m1_u + m2_u + m3_u <= 0.4;
                                          if (wasTopRecent) {
                                             c.setBlockState(pos2, Blocks.DIRT.defaultBlockState(), 0);
                                          } else {
                                             c.setBlockState(pos2, Blocks.STONE.defaultBlockState(), 0);
                                          }
                                       }
                                    } else {
                                       c.setBlockState(pos2, Blocks.STONE.defaultBlockState(), 0);
                                    }

                                    wasAir = false;
                                 } else {
                                    if (!c.getBlockState(pos2).isAir()) {
                                       c.setBlockState(pos2, Blocks.AIR.defaultBlockState(), 0);
                                    }

                                    wasAir = true;
                                 }
                              }
                           }
                        }
                     }
                  }

                  if (startX >= 12900000 && startX <= 12950000) {
                     MutableBlockPos pos2 = new MutableBlockPos();

                     for (int x = 0; x < 16; x++) {
                        for (int zxxx = 0; zxxx < 16; zxxx++) {
                           int gxx = startX + x;
                           if (gxx >= 12900000 && gxx <= 12950000) {
                              for (int yxxxxxxxxxxxxxxxxx = botY; yxxxxxxxxxxxxxxxxx < -50; yxxxxxxxxxxxxxxxxx++) {
                                 pos2.set(x, yxxxxxxxxxxxxxxxxx, zxxx);
                                 if (!c.getBlockState(pos2).isAir()) {
                                    c.setBlockState(pos2, Blocks.AIR.defaultBlockState(), 0);
                                 }
                              }
                           }
                        }
                     }
                  }

                  return (ChunkAccess)c;
               }
            )
      );
   }
}
