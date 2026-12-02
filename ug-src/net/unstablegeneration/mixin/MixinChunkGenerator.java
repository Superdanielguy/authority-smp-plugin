package net.unstablegeneration.mixin;

import java.util.Collections;
import java.util.Random;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.unstablegeneration.GreatSeaTerrain;
import net.unstablegeneration.SpokelandsBridgesTerrain;
import net.unstablegeneration.SpokelandsSurfaceFunction;
import net.unstablegeneration.UnstableConfig;
import net.unstablegeneration.UnstableGenerationMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ChunkGenerator.class})
public class MixinChunkGenerator {
   private static final ConcurrentHashMap<Integer, BlockState[]> unstableGen$decaySourceCache = new ConcurrentHashMap<>();

   private boolean unstableGen$isExposedToAir(WorldGenLevel world, int gx, int gy, int gz, int topY) {
      if (gy >= topY) {
         return true;
      } else {
         MutableBlockPos checkPos = new MutableBlockPos();
         if (world.getBlockState(checkPos.set(gx, gy + 1, gz)).isAir()) {
            return true;
         } else if (world.getBlockState(checkPos.set(gx, gy, gz - 1)).isAir()) {
            return true;
         } else if (world.getBlockState(checkPos.set(gx, gy, gz + 1)).isAir()) {
            return true;
         } else {
            return world.getBlockState(checkPos.set(gx + 1, gy, gz)).isAir() ? true : world.getBlockState(checkPos.set(gx - 1, gy, gz)).isAir();
         }
      }
   }

   @Inject(
      method = {"applyBiomeDecoration"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$removeFurtherlandsFeatures(WorldGenLevel world, ChunkAccess chunk, StructureManager structureAccessor, CallbackInfo ci) {
      int startZ = chunk.getPos().getMinBlockZ();
      long worldSeed = world.getSeed();
      boolean hasFlowerfield = startZ + 15 >= 12552000 && startZ < 12555000;
      boolean hasWartsfield = startZ + 15 >= 12556000 && startZ < 12558000;
      boolean hasWaveylands = startZ + 15 >= 12558000 && startZ < 12600000;
      boolean hasRavenger = startZ + 15 >= 12600000 && startZ < 12620000;
      boolean hasWarpforest = startZ + 15 >= 12620000 && startZ < 12670000;
      if (!hasFlowerfield && !hasWartsfield && !hasWaveylands && !hasRavenger && !hasWarpforest) {
         if (startZ + 15 < 12552000 || startZ >= 12670000 || startZ + 15 >= 12556000 && startZ < 12558000) {
            if (chunk.getPos().getMinBlockX() >= 12575000 && chunk.getPos().getMinBlockX() < 12580000) {
               int botY = chunk.getMinY();
               int topY = botY + chunk.getHeight() - 1;
               MutableBlockPos pos = new MutableBlockPos();

               for (int x = 0; x < 16; x++) {
                  for (int z = 0; z < 16; z++) {
                     boolean isExposed = true;

                     for (int y = topY; y >= botY; y--) {
                        pos.set(x, y, z);
                        BlockState bs = chunk.getBlockState(pos);
                        if (bs.is(Blocks.WATER) || bs.is(Blocks.LAVA)) {
                           chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                           bs = Blocks.AIR.defaultBlockState();
                        }

                        if (!bs.isAir() && !(bs.getBlock() instanceof VegetationBlock)) {
                           if (isExposed) {
                              chunk.setBlockState(pos, Blocks.SNOW_BLOCK.defaultBlockState(), 0);
                              isExposed = false;
                           } else {
                              chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
                           }
                        } else if (!isExposed) {
                           chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
                        } else {
                           isExposed = true;
                           if (!bs.isAir()) {
                              chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                           }
                        }
                     }
                  }
               }

               ci.cancel();
            }

            if (chunk.getPos().getMinBlockX() >= 12630000 && chunk.getPos().getMinBlockX() < 12650000) {
               ci.cancel();
            }

            if (chunk.getPos().getMinBlockX() >= 12800902) {
               int startX = chunk.getPos().getMinBlockX();
               if (startX == 12803488 && startZ == 17550816) {
                  UnstableGenerationMod.SERVER_TASKS.offer(() -> {
                     MinecraftServer server = UnstableGenerationMod.CACHED_SERVER;
                     if (server != null) {
                        ServerLevel w = server.getLevel(Level.OVERWORLD);
                        if (w != null) {
                           String cmd = "place structure minecraft:desert_pyramid 12803498 102 17550821";

                           try {
                              server.getCommands().getDispatcher().execute(cmd, server.createCommandSourceStack().withLevel(w).withSuppressedOutput());
                           } catch (Exception var4) {
                              UnstableGenerationMod.LOGGER.error("Failed to place pyramid at 12803498 102 17550821", var4);
                           }
                        }
                     }
                  });
               }

               if (startX >= 12801940) {
                  int botY = chunk.getMinY();
                  int topY = botY + chunk.getHeight() - 1;
                  MutableBlockPos pos = new MutableBlockPos();

                  for (int x = 0; x < 16; x++) {
                     int gx = startX + x;
                     if (gx >= 12802100) {
                        for (int z = 0; z < 16; z++) {
                           for (int y = botY; y <= topY; y++) {
                              pos.set(x, y, z);
                              BlockState bsx = chunk.getBlockState(pos);
                              if (bsx.is(Blocks.WATER) || bsx.is(Blocks.LAVA)) {
                                 chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                              }
                           }
                        }
                     } else {
                        for (int z = 0; z < 16; z++) {
                           for (int yx = botY; yx <= topY; yx++) {
                              pos.set(x, yx, z);
                              BlockState bsx = chunk.getBlockState(pos);
                              if (yx >= 60 && yx <= 62) {
                                 if (!bsx.is(Blocks.WATER)) {
                                    chunk.setBlockState(pos, Blocks.WATER.defaultBlockState(), 0);
                                 }
                              } else if (!bsx.isAir()) {
                                 chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                              }
                           }
                        }
                     }
                  }
               }

               ci.cancel();
            }
         } else {
            ci.cancel();
         }
      } else {
         int botY = chunk.getMinY();
         int topY = botY + chunk.getHeight() - 1;
         MutableBlockPos pos = new MutableBlockPos();

         for (int xx = 0; xx < 16; xx++) {
            int gx = chunk.getPos().getMinBlockX() + xx;

            for (int z = 0; z < 16; z++) {
               int gz = startZ + z;
               if (gz >= 12552000 && gz < 12555000) {
                  double baseHeight = SpokelandsSurfaceFunction.getFlowerfieldBaseHeight(gx, gz);
                  double targetHeight = SpokelandsSurfaceFunction.getFlowerfieldSurfaceHeight(gx, gz);
                  int groundY = (int)Math.round(targetHeight);
                  boolean isMountain = targetHeight - baseHeight > 3.0;

                  for (int yxx = topY; yxx >= botY; yxx--) {
                     pos.set(xx, yxx, z);
                     if (yxx > groundY) {
                        if (yxx == groundY + 1 && !isMountain) {
                           long flowerHash = gx * 31298711L ^ gz * 116129781L;
                           double frand = Math.abs(flowerHash) % 100L / 100.0;
                           if (frand < 0.75) {
                              BlockState flower;
                              if (frand < 0.25) {
                                 flower = Blocks.OXEYE_DAISY.defaultBlockState();
                              } else if (frand < 0.5) {
                                 flower = Blocks.ALLIUM.defaultBlockState();
                              } else {
                                 flower = Blocks.DANDELION.defaultBlockState();
                              }

                              chunk.setBlockState(pos, flower, 0);
                           } else {
                              chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                           }
                        } else {
                           chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                        }
                     } else if (yxx == groundY) {
                        chunk.setBlockState(pos, Blocks.MOSS_BLOCK.defaultBlockState(), 0);
                     } else if (isMountain) {
                        if (yxx >= groundY - 15) {
                           chunk.setBlockState(pos, Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 0);
                        } else if (yxx >= botY + 5) {
                           chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
                        } else {
                           chunk.setBlockState(pos, Blocks.BEDROCK.defaultBlockState(), 0);
                        }
                     } else if (yxx >= groundY - 3) {
                        chunk.setBlockState(pos, Blocks.DIRT.defaultBlockState(), 0);
                     } else if (yxx >= botY + 5) {
                        chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
                     } else {
                        chunk.setBlockState(pos, Blocks.BEDROCK.defaultBlockState(), 0);
                     }
                  }
               } else if (gz >= 12556000 && gz < 12558000) {
                  for (int yxxx = topY; yxxx >= botY; yxxx--) {
                     pos.set(xx, yxxx, z);
                     BlockState treeState = unstableGen$getWartsfieldTreeBlock(world, worldSeed, gx, yxxx, gz);
                     if (treeState != null) {
                        chunk.setBlockState(pos, treeState, 0);
                     }
                  }
               } else if (gz >= 12558000 && gz < 12600000) {
                  if (gz >= 12580000 && gz < 12590000) {
                     for (int yxxxx = topY; yxxxx >= botY; yxxxx--) {
                        pos.set(xx, yxxxx, z);
                        int dist = 12590000 - gz;
                        if (dist > 0 && dist <= 25) {
                           int wallY = (int)Math.round(unstableGen$getRainbowHeight(gx, 12590000));
                           if (yxxxx <= wallY) {
                              boolean inLedge = false;
                              int cx = Math.floorDiv(gx, 16);
                              int cy = Math.floorDiv(yxxxx, 16);

                              for (int dx = -1; dx <= 1; dx++) {
                                 for (int dy = -1; dy <= 1; dy++) {
                                    int cellX = cx + dx;
                                    int cellY = cy + dy;
                                    long cellHash = cellX * 73856093L ^ cellY * 19349663L ^ 9999L;
                                    Random lr = new Random(cellHash);
                                    int numLedgesInCell = 1 + lr.nextInt(3);

                                    for (int l = 0; l < numLedgesInCell; l++) {
                                       int ledgeX = cellX * 16 + lr.nextInt(16);
                                       int ledgeTopY = cellY * 16 + lr.nextInt(16);
                                       if (ledgeTopY <= wallY) {
                                          double bWidth = 3.0 + lr.nextDouble() * 6.0;
                                          double bDepth = 2.0 + lr.nextDouble() * 6.0;
                                          double bCorner = Math.min(bWidth, bDepth) * 0.5;
                                          double bBot = ledgeTopY - (4.0 + lr.nextDouble() * 8.0);
                                          if (yxxxx >= bBot && yxxxx <= ledgeTopY) {
                                             double currentW = bWidth;
                                             double currentD = bDepth;
                                             double drop = yxxxx - bBot;
                                             if (drop < 5.0) {
                                                double shrink = (5.0 - drop) * 0.7;
                                                currentW = Math.max(0.5, bWidth - shrink);
                                                currentD = Math.max(0.5, bDepth - shrink);
                                                bCorner = Math.min(currentW, currentD) * 0.5;
                                             }

                                             double ledgeCenterZ = 1.259E7;
                                             double dxDist = Math.abs(gx + 0.5 - ledgeX);
                                             double dzDist = Math.abs(gz + 0.5 - ledgeCenterZ);
                                             if (dxDist < currentW && dzDist < currentD) {
                                                double innerW = Math.max(0.0, currentW - bCorner);
                                                double innerD = Math.max(0.0, currentD - bCorner);
                                                if (dxDist > innerW && dzDist > innerD) {
                                                   double cdx2 = dxDist - innerW;
                                                   double cdz2 = dzDist - innerD;
                                                   if (cdx2 * cdx2 + cdz2 * cdz2 <= bCorner * bCorner) {
                                                      inLedge = true;
                                                   }
                                                } else {
                                                   inLedge = true;
                                                }
                                             }
                                          }
                                       }
                                    }
                                 }
                              }

                              double smoothBulge = Math.sin(gx * 0.05) * 3.0 + Math.sin(yxxxx * 0.05) * 3.0 + Math.cos((gx + yxxxx) * 0.03) * 4.0;
                              if (dist <= smoothBulge) {
                                 inLedge = true;
                              }

                              if (inLedge) {
                                 boolean blockAbove = false;
                                 if (yxxxx + 1 <= wallY) {
                                    double sbAbove = Math.sin(gx * 0.05) * 3.0 + Math.sin((yxxxx + 1) * 0.05) * 3.0 + Math.cos((gx + yxxxx + 1) * 0.03) * 4.0;
                                    if (dist <= sbAbove) {
                                       blockAbove = true;
                                    } else {
                                       int cya = Math.floorDiv(yxxxx + 1, 16);

                                       for (int ddx = -1; ddx <= 1; ddx++) {
                                          for (int ddy = -1; ddy <= 1; ddy++) {
                                             int cellX = cx + ddx;
                                             int cellY = cya + ddy;
                                             long cellHash = cellX * 73856093L ^ cellY * 19349663L ^ 9999L;
                                             Random lr = new Random(cellHash);
                                             int numLedgesInCell = 1 + lr.nextInt(3);

                                             for (int lx = 0; lx < numLedgesInCell; lx++) {
                                                int ledgeX = cellX * 16 + lr.nextInt(16);
                                                int ledgeTopY = cellY * 16 + lr.nextInt(16);
                                                if (ledgeTopY <= wallY) {
                                                   double bWidth = 3.0 + lr.nextDouble() * 6.0;
                                                   double bDepth = 2.0 + lr.nextDouble() * 6.0;
                                                   double bCorner = Math.min(bWidth, bDepth) * 0.5;
                                                   double bBot = ledgeTopY - (4.0 + lr.nextDouble() * 8.0);
                                                   if (yxxxx + 1 >= bBot && yxxxx + 1 <= ledgeTopY) {
                                                      double currentWx = bWidth;
                                                      double currentDx = bDepth;
                                                      double dropx = yxxxx + 1 - bBot;
                                                      if (dropx < 5.0) {
                                                         double shrink = (5.0 - dropx) * 0.7;
                                                         currentWx = Math.max(0.5, bWidth - shrink);
                                                         currentDx = Math.max(0.5, bDepth - shrink);
                                                         bCorner = Math.min(currentWx, currentDx) * 0.5;
                                                      }

                                                      double ledgeCenterZ = 1.259E7;
                                                      double dxDist = Math.abs(gx + 0.5 - ledgeX);
                                                      double dzDist = Math.abs(gz + 0.5 - ledgeCenterZ);
                                                      if (dxDist < currentWx && dzDist < currentDx) {
                                                         double innerW = Math.max(0.0, currentWx - bCorner);
                                                         double innerD = Math.max(0.0, currentDx - bCorner);
                                                         if (dxDist > innerW && dzDist > innerD) {
                                                            double cdx2 = dxDist - innerW;
                                                            double cdz2 = dzDist - innerD;
                                                            if (cdx2 * cdx2 + cdz2 * cdz2 <= bCorner * bCorner) {
                                                               blockAbove = true;
                                                            }
                                                         } else {
                                                            blockAbove = true;
                                                         }
                                                      }
                                                   }
                                                }
                                             }
                                          }
                                       }
                                    }
                                 }

                                 if (!blockAbove) {
                                    chunk.setBlockState(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                                    continue;
                                 }

                                 if (yxxxx >= wallY - 3) {
                                    chunk.setBlockState(pos, Blocks.DIRT.defaultBlockState(), 0);
                                    continue;
                                 }

                                 boolean deep = yxxxx < 0;
                                 long oreHash = gx * 31298711L ^ yxxxx * 999983L ^ gz * 116129781L;
                                 long oreVal = Math.abs(oreHash) % 1000L;
                                 BlockState state;
                                 if (oreVal < 15L) {
                                    state = deep ? Blocks.DEEPSLATE_COAL_ORE.defaultBlockState() : Blocks.COAL_ORE.defaultBlockState();
                                 } else if (oreVal < 25L) {
                                    state = deep ? Blocks.DEEPSLATE_IRON_ORE.defaultBlockState() : Blocks.IRON_ORE.defaultBlockState();
                                 } else if (oreVal < 33L) {
                                    state = deep ? Blocks.DEEPSLATE_COPPER_ORE.defaultBlockState() : Blocks.COPPER_ORE.defaultBlockState();
                                 } else if (oreVal < 37L) {
                                    state = deep ? Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState() : Blocks.GOLD_ORE.defaultBlockState();
                                 } else if (oreVal < 42L) {
                                    state = deep ? Blocks.DEEPSLATE_REDSTONE_ORE.defaultBlockState() : Blocks.REDSTONE_ORE.defaultBlockState();
                                 } else if (oreVal < 44L) {
                                    state = deep ? Blocks.DEEPSLATE_LAPIS_ORE.defaultBlockState() : Blocks.LAPIS_ORE.defaultBlockState();
                                 } else if (oreVal < 46L && yxxxx < 16) {
                                    state = deep ? Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState() : Blocks.DIAMOND_ORE.defaultBlockState();
                                 } else {
                                    state = deep ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
                                 }

                                 chunk.setBlockState(pos, state, 0);
                                 continue;
                              }
                           }
                        }

                        SpokelandsBridgesTerrain.generateBlock(chunk, pos, gx, yxxxx, gz, botY, topY);
                     }
                     continue;
                  }

                  if (gz >= 12590000 && gz < 12600000) {
                     double targetHeight = unstableGen$getRainbowHeight(gx, gz);
                     int groundY = (int)Math.round(targetHeight);

                     for (int yxxxx = topY; yxxxx >= botY; yxxxx--) {
                        pos.set(xx, yxxxx, z);
                        BlockState treeState = gz < 12599970 ? unstableGen$getRainbowTreeBlock(gx, yxxxx, gz, topY) : null;
                        if (treeState != null && yxxxx >= groundY) {
                           chunk.setBlockState(pos, treeState, 0);
                        } else if (yxxxx > groundY) {
                           if (yxxxx == groundY + 1) {
                              long flowerHash = gx * 31298711L ^ gz * 116129781L;
                              double frand = Math.abs(flowerHash) % 100L / 100.0;
                              if (frand < 0.65) {
                                 if (frand < 0.4) {
                                    int flowerChoice = (int)(Math.abs(flowerHash) % 6L);
                                    BlockState flower;
                                    if (flowerChoice == 0) {
                                       flower = Blocks.ALLIUM.defaultBlockState();
                                    } else if (flowerChoice == 1) {
                                       flower = Blocks.TORCHFLOWER.defaultBlockState();
                                    } else if (flowerChoice == 2) {
                                       flower = Blocks.DANDELION.defaultBlockState();
                                    } else if (flowerChoice == 3) {
                                       flower = Blocks.POPPY.defaultBlockState();
                                    } else if (flowerChoice == 4) {
                                       flower = Blocks.OXEYE_DAISY.defaultBlockState();
                                    } else {
                                       flower = Blocks.CORNFLOWER.defaultBlockState();
                                    }

                                    chunk.setBlockState(pos, flower, 0);
                                 } else {
                                    chunk.setBlockState(pos, Blocks.SHORT_GRASS.defaultBlockState(), 0);
                                 }
                              } else {
                                 chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                              }
                           } else {
                              chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                           }
                        } else if (yxxxx == groundY) {
                           chunk.setBlockState(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                        } else if (yxxxx >= groundY - 3) {
                           chunk.setBlockState(pos, Blocks.DIRT.defaultBlockState(), 0);
                        } else if (yxxxx >= botY + 5) {
                           boolean deep = yxxxx < 0;
                           long oreHash = gx * 31298711L ^ yxxxx * 999983L ^ gz * 116129781L;
                           long oreVal = Math.abs(oreHash) % 1000L;
                           BlockState state;
                           if (oreVal < 15L) {
                              state = deep ? Blocks.DEEPSLATE_COAL_ORE.defaultBlockState() : Blocks.COAL_ORE.defaultBlockState();
                           } else if (oreVal < 25L) {
                              state = deep ? Blocks.DEEPSLATE_IRON_ORE.defaultBlockState() : Blocks.IRON_ORE.defaultBlockState();
                           } else if (oreVal < 33L) {
                              state = deep ? Blocks.DEEPSLATE_COPPER_ORE.defaultBlockState() : Blocks.COPPER_ORE.defaultBlockState();
                           } else if (oreVal < 37L) {
                              state = deep ? Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState() : Blocks.GOLD_ORE.defaultBlockState();
                           } else if (oreVal < 42L) {
                              state = deep ? Blocks.DEEPSLATE_REDSTONE_ORE.defaultBlockState() : Blocks.REDSTONE_ORE.defaultBlockState();
                           } else if (oreVal < 44L) {
                              state = deep ? Blocks.DEEPSLATE_LAPIS_ORE.defaultBlockState() : Blocks.LAPIS_ORE.defaultBlockState();
                           } else if (oreVal < 46L && yxxxx < 16) {
                              state = deep ? Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState() : Blocks.DIAMOND_ORE.defaultBlockState();
                           } else {
                              state = deep ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
                           }

                           chunk.setBlockState(pos, state, 0);
                        } else {
                           chunk.setBlockState(pos, Blocks.BEDROCK.defaultBlockState(), 0);
                        }
                     }
                     continue;
                  }

                  if (gz < 12558200) {
                     double targetHeight = SpokelandsSurfaceFunction.getWaveylandsEntranceHeight(gx, gz);
                     int groundY = (int)Math.round(targetHeight);

                     for (int yxxxxx = topY; yxxxxx >= botY; yxxxxx--) {
                        pos.set(xx, yxxxxx, z);
                        if (yxxxxx > groundY) {
                           if (yxxxxx == groundY + 1) {
                              long grassHash = gx * 31298711L ^ gz * 116129781L;
                              double grand = Math.abs(grassHash) % 100L / 100.0;
                              if (grand < 0.6) {
                                 if (grand < 0.2) {
                                    chunk.setBlockState(pos, Blocks.SHORT_GRASS.defaultBlockState(), 0);
                                 } else if (yxxxxx + 1 <= topY) {
                                    chunk.setBlockState(
                                       pos, (BlockState)Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER), 0
                                    );
                                    BlockPos above = pos.above();
                                    chunk.setBlockState(
                                       above, (BlockState)Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), 0
                                    );
                                 } else {
                                    chunk.setBlockState(pos, Blocks.SHORT_GRASS.defaultBlockState(), 0);
                                 }
                              } else {
                                 chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                              }
                           } else {
                              chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                           }
                        } else if (yxxxxx == groundY) {
                           chunk.setBlockState(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                        } else if (yxxxxx >= groundY - 15) {
                           chunk.setBlockState(pos, Blocks.DIRT.defaultBlockState(), 0);
                        } else if (yxxxxx >= botY + 5) {
                           chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
                        } else {
                           chunk.setBlockState(pos, Blocks.BEDROCK.defaultBlockState(), 0);
                        }
                     }
                  } else if (gz < 12559000) {
                     for (int yxxxxxx = topY; yxxxxxx >= botY; yxxxxxx--) {
                        pos.set(xx, yxxxxxx, z);
                        if (yxxxxxx <= 62) {
                           if (yxxxxxx == 62) {
                              chunk.setBlockState(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                              long grassHash = gx * 31298711L ^ gz * 116129781L;
                              double grand = Math.abs(grassHash) % 100L / 100.0;
                              if (grand < 0.6) {
                                 BlockPos above = pos.above();
                                 if (grand < 0.2) {
                                    chunk.setBlockState(above, Blocks.SHORT_GRASS.defaultBlockState(), 0);
                                 } else if (above.getY() + 1 <= topY) {
                                    chunk.setBlockState(
                                       above, (BlockState)Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER), 0
                                    );
                                    chunk.setBlockState(
                                       above.above(),
                                       (BlockState)Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER),
                                       0
                                    );
                                 } else {
                                    chunk.setBlockState(above, Blocks.SHORT_GRASS.defaultBlockState(), 0);
                                 }
                              }
                           } else if (yxxxxxx >= 59) {
                              chunk.setBlockState(pos, Blocks.DIRT.defaultBlockState(), 0);
                           } else if (yxxxxxx >= botY + 5) {
                              chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
                           } else {
                              chunk.setBlockState(pos, Blocks.BEDROCK.defaultBlockState(), 0);
                           }
                        } else {
                           boolean inRibbon = SpokelandsSurfaceFunction.isWaveylandsRibbon(gx, yxxxxxx, gz);
                           if (inRibbon) {
                              boolean hasAbove = SpokelandsSurfaceFunction.isWaveylandsRibbon(gx, yxxxxxx + 1, gz);
                              if (!hasAbove) {
                                 double mossNoise = GreatSeaTerrain.noise2D(gx * 0.03, gz * 0.03, 987654L);
                                 if (mossNoise > 0.25) {
                                    chunk.setBlockState(pos, Blocks.MOSS_BLOCK.defaultBlockState(), 0);
                                 } else {
                                    chunk.setBlockState(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                                 }

                                 long grassHash = gx * 31298711L ^ gz * 116129781L ^ yxxxxxx * 987123L;
                                 double grand = Math.abs(grassHash) % 100L / 100.0;
                                 if (grand < 0.6) {
                                    BlockPos above = pos.above();
                                    if (grand < 0.2) {
                                       if (chunk.getBlockState(above).isAir()) {
                                          chunk.setBlockState(above, Blocks.SHORT_GRASS.defaultBlockState(), 0);
                                       }
                                    } else if (above.getY() + 1 <= topY && chunk.getBlockState(above).isAir() && chunk.getBlockState(above.above()).isAir()) {
                                       chunk.setBlockState(
                                          above, (BlockState)Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER), 0
                                       );
                                       chunk.setBlockState(
                                          above.above(),
                                          (BlockState)Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER),
                                          0
                                       );
                                    } else if (chunk.getBlockState(above).isAir()) {
                                       chunk.setBlockState(above, Blocks.SHORT_GRASS.defaultBlockState(), 0);
                                    }
                                 }
                              } else {
                                 boolean hasAbove2 = SpokelandsSurfaceFunction.isWaveylandsRibbon(gx, yxxxxxx + 2, gz);
                                 if (!hasAbove2) {
                                    chunk.setBlockState(pos, Blocks.DIRT.defaultBlockState(), 0);
                                 } else {
                                    chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
                                 }
                              }
                           } else {
                              BlockState bsx = chunk.getBlockState(pos);
                              if (!bsx.is(Blocks.SHORT_GRASS) && !bsx.is(Blocks.TALL_GRASS)) {
                                 chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                              }
                           }
                        }
                     }
                  } else {
                     double largeHills = Math.sin(gx * 0.015) * Math.sin(gz * 0.015) * 8.0;
                     double mediumHills = Math.sin(gx * 0.04) * Math.cos(gz * 0.04) * 4.0;
                     double smallHills = Math.cos(gx * 0.08) * Math.sin(gz * 0.08) * 1.5;
                     double targetHeight = 62.0 + largeHills + mediumHills + smallHills;
                     int groundY = (int)Math.round(targetHeight);
                     double largeEntrance = Math.sin(0.0) * Math.sin(188392.5) * 8.0;
                     double mediumEntrance = Math.sin(0.0) * Math.cos(502380.0) * 4.0;
                     double smallEntrance = Math.cos(0.0) * Math.sin(1004760.0) * 1.5;
                     int entranceY = (int)Math.round(62.0 + largeEntrance + mediumEntrance + smallEntrance);
                     boolean inOuterWall = gx >= -1 && gx <= 3 && gz >= 12559499 && gz <= 12559503;
                     boolean inInterior = gx >= 0 && gx <= 2 && gz >= 12559500 && gz <= 12559502;

                     for (int yxxxxxxx = topY; yxxxxxxx >= botY; yxxxxxxx--) {
                        pos.set(xx, yxxxxxxx, z);
                        if (inOuterWall && yxxxxxxx >= -63 && yxxxxxxx <= topY) {
                           if (yxxxxxxx > entranceY) {
                              chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                           } else if (yxxxxxxx == entranceY) {
                              if (gx == 0 && gz == 12559500) {
                                 chunk.setBlockState(pos, Blocks.PALE_OAK_TRAPDOOR.defaultBlockState(), 0);
                              } else {
                                 chunk.setBlockState(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                              }
                           } else if (yxxxxxxx >= entranceY - 2) {
                              if (inInterior) {
                                 boolean inPillar = gx == 1 && gz == 12559501;
                                 if (inPillar) {
                                    chunk.setBlockState(pos, Blocks.STONE_BRICKS.defaultBlockState(), 0);
                                 } else {
                                    chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                                 }
                              } else {
                                 chunk.setBlockState(pos, Blocks.STONE_BRICKS.defaultBlockState(), 0);
                              }
                           } else if (inInterior) {
                              if (yxxxxxxx == -63) {
                                 chunk.setBlockState(pos, Blocks.STONE_BRICKS.defaultBlockState(), 0);
                              } else {
                                 boolean inPillar = gx == 1 && gz == 12559501;
                                 if (inPillar) {
                                    chunk.setBlockState(pos, Blocks.STONE_BRICKS.defaultBlockState(), 0);
                                 } else {
                                    int i = -1;
                                    Direction dir = null;
                                    if (gz == 12559500) {
                                       if (gx == 0) {
                                          i = 0;
                                          dir = Direction.WEST;
                                       } else if (gx == 1) {
                                          i = 1;
                                          dir = Direction.WEST;
                                       } else if (gx == 2) {
                                          i = 2;
                                          dir = Direction.NORTH;
                                       }
                                    } else if (gx == 2) {
                                       if (gz == 12559501) {
                                          i = 3;
                                          dir = Direction.NORTH;
                                       } else if (gz == 12559502) {
                                          i = 4;
                                          dir = Direction.EAST;
                                       }
                                    } else if (gz == 12559502) {
                                       if (gx == 1) {
                                          i = 5;
                                          dir = Direction.EAST;
                                       } else if (gx == 0) {
                                          i = 6;
                                          dir = Direction.SOUTH;
                                       }
                                    } else if (gx == 0 && gz == 12559501) {
                                       i = 7;
                                       dir = Direction.SOUTH;
                                    }

                                    if (i != -1) {
                                       int stepsFromTop = entranceY - 3 - yxxxxxxx;
                                       int posInLoop = (stepsFromTop % 8 + 8) % 8;
                                       if (posInLoop == i) {
                                          chunk.setBlockState(
                                             pos, (BlockState)Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dir), 0
                                          );
                                       } else if (i % 2 == 1 && posInLoop == (i + 1) % 8) {
                                          chunk.setBlockState(pos, Blocks.STONE_BRICKS.defaultBlockState(), 0);
                                       } else {
                                          chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                                       }
                                    } else {
                                       chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                                    }
                                 }
                              }
                           } else if (gx != 0 || gz != 12559503 || yxxxxxxx != -62 && yxxxxxxx != -61) {
                              chunk.setBlockState(pos, Blocks.STONE_BRICKS.defaultBlockState(), 0);
                           } else {
                              chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                           }
                        } else if (gz >= 12559000 && gz < 12570000 && yxxxxxxx >= -63 && yxxxxxxx <= 40) {
                           double distToDoor = Math.sqrt(Math.pow(gx - 0, 2.0) + Math.pow(gz - 12559503, 2.0));
                           int localFloorY = -63;
                           if (distToDoor > 6.0) {
                              double n1 = GreatSeaTerrain.noise2D(gx * 0.02, gz * 0.02, 12345L);
                              double n2 = GreatSeaTerrain.noise2D(gx * 0.08, gz * 0.08, 54321L);
                              double combined = (n1 + 0.5) * 4.0 + n2 * 1.5;
                              if (combined > 0.0) {
                                 localFloorY = -63 + (int)Math.round(combined);
                              }
                           } else if (distToDoor > 3.0) {
                              double n1 = GreatSeaTerrain.noise2D(gx * 0.02, gz * 0.02, 12345L);
                              double n2 = GreatSeaTerrain.noise2D(gx * 0.08, gz * 0.08, 54321L);
                              double combined = (n1 + 0.5) * 4.0 + n2 * 1.5;
                              if (combined > 0.0) {
                                 double blend = (distToDoor - 3.0) / 3.0;
                                 localFloorY = -63 + (int)Math.round(combined * blend);
                              }
                           }

                           if (yxxxxxxx <= localFloorY) {
                              if (yxxxxxxx == localFloorY) {
                                 double mixNoise = GreatSeaTerrain.noise2D(gx * 0.1, gz * 0.1, 54321L);
                                 if (mixNoise > -0.2) {
                                    chunk.setBlockState(pos, Blocks.MUD.defaultBlockState(), 0);
                                 } else if (mixNoise > -0.5) {
                                    chunk.setBlockState(pos, Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState(), 0);
                                 } else {
                                    chunk.setBlockState(pos, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 0);
                                 }
                              } else {
                                 double mixNoise = GreatSeaTerrain.noise2D(gx * 0.1, gz * 0.1, 12345L);
                                 if (mixNoise > 0.0) {
                                    chunk.setBlockState(pos, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 0);
                                 } else {
                                    chunk.setBlockState(pos, Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState(), 0);
                                 }
                              }
                           } else {
                              double freq = 0.012;
                              double n1 = GreatSeaTerrain.noise3D(gx * freq, yxxxxxxx * freq, gz * freq, 123L);
                              double n2 = GreatSeaTerrain.noise3D(gx * freq, yxxxxxxx * freq, gz * freq, 456L);
                              double distSq1 = n1 * n1 + n2 * n2;
                              double n3 = GreatSeaTerrain.noise3D(gx * freq, yxxxxxxx * freq, gz * freq, 111L);
                              double n4 = GreatSeaTerrain.noise3D(gx * freq, yxxxxxxx * freq, gz * freq, 222L);
                              double distSq2 = n3 * n3 + n4 * n4;
                              double thickNoise = GreatSeaTerrain.noise3D(gx * 0.01, yxxxxxxx * 0.01, gz * 0.01, 789L);
                              double threshold = 0.0069 + thickNoise * 0.0035;
                              if ((distSq1 < threshold || distSq2 < threshold) && distToDoor > 4.0) {
                                 double blockNoise = GreatSeaTerrain.noise3D(gx * 0.1, yxxxxxxx * 0.1, gz * 0.1, 999L);
                                 BlockState nState;
                                 if (blockNoise > 0.4) {
                                    nState = Blocks.MUD.defaultBlockState();
                                 } else if (blockNoise > 0.1) {
                                    nState = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
                                 } else if (blockNoise > -0.2) {
                                    nState = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                                 } else {
                                    nState = Blocks.DEEPSLATE.defaultBlockState();
                                 }

                                 chunk.setBlockState(pos, nState, 0);
                              } else {
                                 chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                              }
                           }
                        } else {
                           BlockState treeState = unstableGen$getDarkforestTreeBlock(world, worldSeed, gx, yxxxxxxx, gz);
                           if (treeState != null && yxxxxxxx >= groundY) {
                              chunk.setBlockState(pos, treeState, 0);
                           } else if (yxxxxxxx > groundY) {
                              if (yxxxxxxx == groundY + 1) {
                                 long grassHash = gx * 31298711L ^ gz * 116129781L;
                                 double grand = Math.abs(grassHash) % 100L / 100.0;
                                 if (grand < 0.6) {
                                    if (grand < 0.2) {
                                       chunk.setBlockState(pos, Blocks.SHORT_GRASS.defaultBlockState(), 0);
                                    } else if (yxxxxxxx + 1 <= topY) {
                                       chunk.setBlockState(
                                          pos, (BlockState)Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER), 0
                                       );
                                       BlockPos above = pos.above();
                                       chunk.setBlockState(
                                          above, (BlockState)Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), 0
                                       );
                                    } else {
                                       chunk.setBlockState(pos, Blocks.SHORT_GRASS.defaultBlockState(), 0);
                                    }
                                 } else {
                                    chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                                 }
                              } else {
                                 chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                              }
                           } else if (yxxxxxxx == groundY) {
                              chunk.setBlockState(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                           } else if (yxxxxxxx >= groundY - 15) {
                              chunk.setBlockState(pos, Blocks.DIRT.defaultBlockState(), 0);
                           } else if (yxxxxxxx >= botY + 5) {
                              chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
                           } else {
                              chunk.setBlockState(pos, Blocks.BEDROCK.defaultBlockState(), 0);
                           }
                        }
                     }
                  }
               }

               if (gz >= 12600000 && gz < 12620000) {
                  double targetHeight = unstableGen$getRavengerHeight(gx, gz);
                  int groundY = (int)Math.round(targetHeight);
                  double mountainTopY = unstableGen$getMountainHeight(gx, gz);

                  for (int yxxxxxxxx = topY; yxxxxxxxx >= botY; yxxxxxxxx--) {
                     pos.set(xx, yxxxxxxxx, z);
                     if (gz >= 12600700 && gz <= 12600900) {
                        double fade = 1.0;
                        if (gz < 12600750) {
                           fade = (gz - 12600700) / 50.0;
                        } else if (gz > 12600850) {
                           fade = (12600900 - gz) / 50.0;
                        }

                        if (fade > 0.0) {
                           double targetRoofY = Math.min(265.0, topY - 15.0);
                           double roofBase = targetRoofY + Math.sin(gx * 0.06) * Math.cos(gz * 0.06) * 10.0 + Math.cos(gx * 0.03) * 6.0;
                           double thickness = (6.0 + Math.sin(gx * 0.04) * 3.0) * fade;
                           int rLow = (int)Math.round(roofBase - thickness / 2.0);
                           int rHigh = (int)Math.round(roofBase + thickness / 2.0);
                           if (yxxxxxxxx >= rLow && yxxxxxxxx <= rHigh) {
                              chunk.setBlockState(pos, Blocks.RED_SANDSTONE.defaultBlockState(), 0);
                              continue;
                           }
                        }
                     }

                     if (mountainTopY > 0.0 && yxxxxxxxx >= groundY && yxxxxxxxx <= mountainTopY) {
                        chunk.setBlockState(pos, unstableGen$getMountainBlock(gx, yxxxxxxxx, gz), 0);
                     } else if (yxxxxxxxx > groundY) {
                        chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                     } else if (yxxxxxxxx == groundY) {
                        long surfaceHash = gx * 739391L ^ gz * 91873111L;
                        if (Math.abs(surfaceHash) % 2L == 0L) {
                           chunk.setBlockState(pos, Blocks.RED_SAND.defaultBlockState(), 0);
                        } else {
                           chunk.setBlockState(pos, Blocks.RED_SANDSTONE.defaultBlockState(), 0);
                        }
                     } else if (yxxxxxxxx >= groundY - 4) {
                        chunk.setBlockState(pos, Blocks.RED_SANDSTONE.defaultBlockState(), 0);
                     } else if (yxxxxxxxx >= botY + 5) {
                        boolean deep = yxxxxxxxx < 0;
                        long oreHash = gx * 31298711L ^ yxxxxxxxx * 999983L ^ gz * 116129781L;
                        long oreVal = Math.abs(oreHash) % 1000L;
                        BlockState state;
                        if (oreVal < 15L) {
                           state = deep ? Blocks.DEEPSLATE_COAL_ORE.defaultBlockState() : Blocks.COAL_ORE.defaultBlockState();
                        } else if (oreVal < 25L) {
                           state = deep ? Blocks.DEEPSLATE_IRON_ORE.defaultBlockState() : Blocks.IRON_ORE.defaultBlockState();
                        } else if (oreVal < 33L) {
                           state = deep ? Blocks.DEEPSLATE_COPPER_ORE.defaultBlockState() : Blocks.COPPER_ORE.defaultBlockState();
                        } else if (oreVal < 37L) {
                           state = deep ? Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState() : Blocks.GOLD_ORE.defaultBlockState();
                        } else if (oreVal < 42L) {
                           state = deep ? Blocks.DEEPSLATE_REDSTONE_ORE.defaultBlockState() : Blocks.REDSTONE_ORE.defaultBlockState();
                        } else if (oreVal < 44L) {
                           state = deep ? Blocks.DEEPSLATE_LAPIS_ORE.defaultBlockState() : Blocks.LAPIS_ORE.defaultBlockState();
                        } else if (oreVal < 46L && yxxxxxxxx < 16) {
                           state = deep ? Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState() : Blocks.DIAMOND_ORE.defaultBlockState();
                        } else {
                           state = deep ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
                        }

                        chunk.setBlockState(pos, state, 0);
                     } else {
                        chunk.setBlockState(pos, Blocks.BEDROCK.defaultBlockState(), 0);
                     }
                  }
               }

               if (gz >= 12620000 && gz < 12670000) {
                  double targetHeight = unstableGen$getWarpforestHeight(gx, gz);
                  int groundY = (int)Math.round(targetHeight);

                  for (int yxxxxxxxx = topY; yxxxxxxxx >= botY; yxxxxxxxx--) {
                     pos.set(xx, yxxxxxxxx, z);
                     BlockState treeState = unstableGen$getWarpforestTreeBlock(worldSeed, gx, yxxxxxxxx, gz);
                     if (treeState != null) {
                        chunk.setBlockState(pos, treeState, 0);
                     } else if (yxxxxxxxx > groundY) {
                        chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                     } else if (yxxxxxxxx == groundY) {
                        BlockState groundDecor = unstableGen$getWarpforestGroundBlock(worldSeed, gx, gz);
                        if (groundDecor != null) {
                           chunk.setBlockState(pos, groundDecor, 0);
                        } else {
                           chunk.setBlockState(pos, Blocks.WARPED_NYLIUM.defaultBlockState(), 0);
                           long plantHash = worldSeed ^ gx * 739391L ^ gz * 91873111L;
                           double prand = Math.abs(plantHash) % 100L / 100.0;
                           if (prand < 0.12 && unstableGen$getWarpforestTreeBlock(worldSeed, gx, yxxxxxxxx + 1, gz) == null) {
                              pos.set(xx, yxxxxxxxx + 1, z);
                              if (prand < 0.08) {
                                 chunk.setBlockState(pos, Blocks.WARPED_ROOTS.defaultBlockState(), 0);
                              } else {
                                 chunk.setBlockState(pos, Blocks.WARPED_FUNGUS.defaultBlockState(), 0);
                              }
                           }
                        }
                     } else if (yxxxxxxxx >= groundY - 4) {
                        chunk.setBlockState(pos, Blocks.NETHERRACK.defaultBlockState(), 0);
                     } else if (yxxxxxxxx >= botY + 5) {
                        chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
                     } else {
                        chunk.setBlockState(pos, Blocks.BEDROCK.defaultBlockState(), 0);
                     }
                  }
               }
            }
         }

         MutableBlockPos pos2 = new MutableBlockPos();

         for (int xx = 0; xx < 16; xx++) {
            int gx = chunk.getPos().getMinBlockX() + xx;

            for (int z = 0; z < 16; z++) {
               int gzx = startZ + z;
               if (gzx >= 12558000 && gzx < 12600000 && (gzx < 12580000 || gzx >= 12600000)) {
                  for (int yxxxxxxxxx = topY; yxxxxxxxxx >= botY; yxxxxxxxxx--) {
                     pos2.set(xx, yxxxxxxxxx, z);
                     BlockState bsx = chunk.getBlockState(pos2);
                     if ((bsx.is(Blocks.DIRT) || bsx.is(Blocks.STONE)) && this.unstableGen$isExposedToAir(world, gx, yxxxxxxxxx, gzx, topY)) {
                        chunk.setBlockState(pos2, Blocks.GRASS_BLOCK.defaultBlockState(), 0);
                     }
                  }
               }
            }
         }

         if (startZ + 15 >= 12580000 && startZ < 12590000) {
            SpokelandsBridgesTerrain.generateHouses(world, chunk);
         }

         ci.cancel();
      }
   }

   @Inject(
      method = {"applyBiomeDecoration"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$removeConfigStructures(WorldGenLevel world, ChunkAccess chunk, StructureManager structureAccessor, CallbackInfo ci) {
      int startZ = chunk.getPos().getMinBlockZ();
      if (startZ + 15 < 12580000 || startZ >= 12590000) {
         UnstableConfig cfg = UnstableConfig.getInstance();
         if (cfg.removeVillages || cfg.removeOminousVaults) {
            boolean shouldWipe = false;

            for (Entry<Structure, StructureStart> entry : chunk.getAllStarts().entrySet()) {
               Structure structure = entry.getKey();
               String id = BuiltInRegistries.STRUCTURE_TYPE.getKey(structure.type()).toString();
               if (cfg.removeVillages && id.contains("village")) {
                  shouldWipe = true;
                  break;
               }

               if (cfg.removeOminousVaults && id.contains("trial_chamber")) {
                  shouldWipe = true;
                  break;
               }
            }

            if (shouldWipe) {
               chunk.setAllStarts(Collections.emptyMap());
               chunk.setAllReferences(Collections.emptyMap());
            }
         }
      }
   }

   @Inject(
      method = {"applyBiomeDecoration"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void unstableGen$beachStructureCleanup(WorldGenLevel world, ChunkAccess chunk, StructureManager structureAccessor, CallbackInfo ci) {
      int startX = chunk.getPos().getMinBlockX();
      int startZ = chunk.getPos().getMinBlockZ();
      boolean inXDonut = startX >= -1000821.0 && startX <= -250000.0;
      boolean inZDonut = startZ >= -350821.0 && startZ <= 350821.0;
      boolean isXBeach = inXDonut && inZDonut && (startX >= -250821.0 || startX <= -1000000.0);
      boolean isZBeach = inXDonut && inZDonut && (startZ <= -350000.0 || startZ >= 350000.0);
      boolean isRepeatingFarlands = startX >= 12580000 && startX < 12600000;
      boolean isSpokelands = startZ + 15 >= 12552000 && startZ < 12600000;
      boolean isSpokelandsBridges = startZ + 15 >= 12580000 && startZ < 12590000;
      if (isXBeach || isZBeach || isRepeatingFarlands || isSpokelands && !isSpokelandsBridges) {
         chunk.setAllStarts(Collections.emptyMap());
         chunk.setAllReferences(Collections.emptyMap());
      }
   }

   @Inject(
      method = {"applyBiomeDecoration"},
      at = {@At("RETURN")}
   )
   private void unstableGen$farlandsPostFeatureCleanup(WorldGenLevel world, ChunkAccess chunk, StructureManager structureAccessor, CallbackInfo ci) {
      int startX = chunk.getPos().getMinBlockX();
      int startZ = chunk.getPos().getMinBlockZ();
      int botY = chunk.getMinY();
      int topY = botY + chunk.getHeight() - 1;
      if (botY <= -100) {
         MutableBlockPos pos = new MutableBlockPos();

         for (int x = 0; x < 16; x++) {
            int gx = startX + x;

            for (int z = 0; z < 16; z++) {
               int gz = startZ + z;
               double soulNoise = GreatSeaTerrain.noise2D(gx / 30.0, gz / 30.0, 4444L);
               boolean soul = soulNoise > 0.65;
               BlockState base = soul ? Blocks.SOUL_SAND.defaultBlockState() : Blocks.MUD.defaultBlockState();

               for (int y = botY; y <= -508; y++) {
                  pos.set(x, y, z);
                  if (!chunk.getBlockState(pos).is(Blocks.BEDROCK)) {
                     chunk.setBlockState(pos, Blocks.BEDROCK.defaultBlockState(), 0);
                  }
               }

               for (int yx = -507; yx <= -480; yx++) {
                  pos.set(x, yx, z);
                  BlockState bs = chunk.getBlockState(pos);
                  if (bs.isAir() || bs.is(Blocks.LAVA) || bs.is(Blocks.WATER)) {
                     chunk.setBlockState(pos, base, 0);
                  }
               }
            }
         }
      }

      if (startX == 12799984) {
         int cz = Math.floorDiv(startZ, 16);
         BlockState[] cache = new BlockState[256 * chunk.getHeight()];
         MutableBlockPos pos = new MutableBlockPos();

         for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
               for (int yxx = botY; yxx <= topY; yxx++) {
                  pos.set(x, yxx, z);
                  int idx = x | z << 4 | yxx - botY << 8;
                  cache[idx] = chunk.getBlockState(pos);
               }
            }
         }

         unstableGen$decaySourceCache.put(cz, cache);
      }

      if (startX >= 12800000 && startX < 12802000) {
         MutableBlockPos pos = new MutableBlockPos();
         int cz = Math.floorDiv(startZ, 16);
         BlockState[] cache = unstableGen$decaySourceCache.get(cz);

         for (int x = 0; x < 16; x++) {
            int gx = startX + x;
            int srcGx = 12799984 + x;

            for (int z = 0; z < 16; z++) {
               int gz = startZ + z;
               double fadeAlpha = (gx - 1.28008E7) / 1200.0;
               fadeAlpha = Math.max(0.0, Math.min(1.0, fadeAlpha));
               double cellSizeD = Math.pow(32.0, fadeAlpha);
               int cellSize = Math.max(1, (int)cellSizeD);
               double steepness = fadeAlpha * fadeAlpha * 2.5;
               int fallbackSurfY = -999;
               BlockState topBlock = Blocks.GRASS_BLOCK.defaultBlockState();
               BlockState fillBlock = Blocks.STONE.defaultBlockState();
               if (cache == null) {
                  int czDecay = Math.floorDiv(gz, 16);
                  long hd = 2123545954364239L ^ czDecay * 2246822519L;
                  hd ^= hd >>> 17;
                  hd *= -4658895280553007687L;
                  hd ^= hd >>> 31;
                  hd *= -7723592293110705685L;
                  hd ^= hd >>> 33;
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
                  double tNoise = a1 * Math.sin((srcGx + px1) * f1) * Math.cos((gz + pz1) * f1) + a2 * Math.sin((srcGx + px2) * f2) * Math.cos((gz + pz2) * f2);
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
                     tNoise += a3 * Math.sin((srcGx + px1) * f3) * Math.cos((gz + pz1) * f3);
                  }

                  double terrainHeight = pillarTop + tNoise;
                  int patternZ = Math.floorMod(czDecay, 3);
                  if (patternZ == 2) {
                     int localZ = gz - czDecay * 16;
                     terrainHeight -= (15 - localZ) * 2.5;
                  }

                  fallbackSurfY = (int)terrainHeight;
                  int biomeIdx = (int)(Math.abs(hd) % 20L);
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
               }

               for (int yxx = botY; yxx <= topY; yxx++) {
                  pos.set(x, yxx, z);
                  BlockState srcBs;
                  if (cache != null) {
                     int idx = x | z << 4 | yxx - botY << 8;
                     srcBs = cache[idx];
                  } else if (yxx <= fallbackSurfY) {
                     if (yxx == fallbackSurfY) {
                        srcBs = topBlock;
                     } else if (yxx >= fallbackSurfY - 4) {
                        srcBs = fillBlock;
                     } else {
                        srcBs = Blocks.STONE.defaultBlockState();
                     }
                  } else {
                     srcBs = Blocks.AIR.defaultBlockState();
                  }

                  if (srcBs == null) {
                     srcBs = Blocks.AIR.defaultBlockState();
                  }

                  if (srcBs.is(Blocks.LAVA)) {
                     chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                  } else if (srcBs.isAir()) {
                     if (!chunk.getBlockState(pos).isAir()) {
                        chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                     }
                  } else {
                     int modX = Math.floorMod(gx, cellSize);
                     int modZ = Math.floorMod(gz, cellSize);
                     int modY = Math.floorMod(yxx, cellSize);
                     int distX = Math.min(modX, cellSize - modX);
                     int distZ = Math.min(modZ, cellSize - modZ);
                     int distY = Math.min(modY, cellSize - modY);
                     int chebDist = Math.max(distX, Math.max(distY, distZ));
                     double survivalProb = Math.max(0.0, 1.0 - chebDist * steepness);
                     long bh = gx * 73856093L ^ yxx * 19349663L ^ gz * 83492791L;
                     bh ^= bh >>> 16;
                     bh *= 2246822507L;
                     bh ^= bh >>> 13;
                     bh *= 3266489909L;
                     bh ^= bh >>> 16;
                     double rand = (bh & 2147483647L) / 2.147483647E9;
                     if (rand >= survivalProb) {
                        chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                     } else {
                        chunk.setBlockState(pos, srcBs, 0);
                     }
                  }
               }
            }
         }
      }

      if (startX >= 12580000 && startX < 12600000) {
         MutableBlockPos pos = new MutableBlockPos();

         for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
               int gz = startZ + z;
               boolean inValley = Math.abs(gz) < 64;
               int surfY = inValley ? 246 : 256;

               for (int yxx = botY; yxx <= surfY; yxx++) {
                  pos.set(x, yxx, z);
                  if (chunk.getBlockState(pos).isAir()) {
                     BlockState fill;
                     if (yxx < surfY - 3) {
                        fill = Blocks.STONE.defaultBlockState();
                     } else if (yxx < surfY) {
                        fill = Blocks.DIRT.defaultBlockState();
                     } else {
                        fill = Blocks.GRASS_BLOCK.defaultBlockState();
                     }

                     chunk.setBlockState(pos, fill, 0);
                  }
               }

               for (int yxxx = surfY + 1; yxxx <= topY; yxxx++) {
                  pos.set(x, yxxx, z);
                  BlockState bs = chunk.getBlockState(pos);
                  if (!bs.isAir()
                     && !bs.is(Blocks.BIRCH_LEAVES)
                     && !bs.is(Blocks.CHERRY_LEAVES)
                     && !bs.is(Blocks.DARK_OAK_LEAVES)
                     && !bs.is(Blocks.OAK_LEAVES)
                     && !bs.is(Blocks.SPRUCE_LEAVES)
                     && !bs.is(Blocks.BIRCH_LOG)
                     && !bs.is(Blocks.CHERRY_LOG)
                     && !bs.is(Blocks.DARK_OAK_LOG)
                     && !bs.is(Blocks.OAK_LOG)
                     && !bs.is(Blocks.SPRUCE_LOG)
                     && !bs.is(Blocks.SNOW)) {
                     chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                  }
               }
            }
         }
      }

      if (startX < -249500.0 && startX >= -1001321.0) {
         MutableBlockPos pos = new MutableBlockPos();

         for (int x = 0; x < 16; x++) {
            int gx = startX + x;

            for (int z = 0; z < 16; z++) {
               int gz = startZ + z;
               boolean inXDonut = gx >= -1000821.0 && gx <= -250000.0;
               boolean inZDonut = gz >= -350821.0 && gz <= 350821.0;
               if (inXDonut && inZDonut) {
                  boolean inOcean = gx < -250821.0 && gx > -1000000.0 && gz > -350000.0 && gz < 350000.0;
                  boolean inXBeach = inZDonut && (gx >= -250821.0 || gx <= -1000000.0);
                  boolean inZBeach = inXDonut && (gz <= -350000.0 || gz >= 350000.0);
                  boolean onBeach = inXBeach || inZBeach;
                  boolean betweenPeaks = gx <= -250335.5 && gx >= -1000485.5 && gz > -350000.0 && gz < 350000.0;
                  boolean betweenNSPeaks = gz >= -350485.5 && gz <= 350485.5 && gx < -250821.0 && gx > -1000000.0;
                  boolean shouldFillWater = (betweenPeaks || betweenNSPeaks) && (inOcean || inZBeach || inXBeach);
                  if (shouldFillWater) {
                     for (int yxxxx = botY; yxxxx <= 125; yxxxx++) {
                        pos.set(x, yxxxx, z);
                        BlockState bs = chunk.getBlockState(pos);
                        if (bs.is(Blocks.GLOW_LICHEN)
                           || bs.is(Blocks.SCULK)
                           || bs.is(Blocks.SCULK_VEIN)
                           || bs.is(Blocks.DRIPSTONE_BLOCK)
                           || bs.is(Blocks.POINTED_DRIPSTONE)
                           || bs.is(Blocks.CAVE_VINES)
                           || bs.is(Blocks.CAVE_VINES_PLANT)
                           || bs.is(Blocks.SPORE_BLOSSOM)
                           || bs.is(Blocks.AMETHYST_CLUSTER)
                           || bs.is(Blocks.SMALL_AMETHYST_BUD)
                           || bs.is(Blocks.MEDIUM_AMETHYST_BUD)
                           || bs.is(Blocks.LARGE_AMETHYST_BUD)
                           || bs.is(Blocks.BUDDING_AMETHYST)
                           || bs.is(Blocks.AMETHYST_BLOCK)
                           || bs.is(Blocks.CALCITE)
                           || bs.is(Blocks.SMOOTH_BASALT)
                           || bs.is(Blocks.SPAWNER)
                           || bs.is(Blocks.BIG_DRIPLEAF)
                           || bs.is(Blocks.SMALL_DRIPLEAF)) {
                           chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                           bs = Blocks.AIR.defaultBlockState();
                        }

                        if (bs.isAir() || bs.is(Blocks.LAVA)) {
                           chunk.setBlockState(pos, Blocks.WATER.defaultBlockState(), 0);
                        }
                     }
                  }

                  for (int yxxxx = botY; yxxxx <= topY; yxxxx++) {
                     pos.set(x, yxxxx, z);
                     BlockState bsx = chunk.getBlockState(pos);
                     if (bsx.is(Blocks.GLOW_LICHEN)
                        || bsx.is(Blocks.SCULK)
                        || bsx.is(Blocks.SCULK_VEIN)
                        || bsx.is(Blocks.DRIPSTONE_BLOCK)
                        || bsx.is(Blocks.POINTED_DRIPSTONE)
                        || bsx.is(Blocks.CAVE_VINES)
                        || bsx.is(Blocks.CAVE_VINES_PLANT)
                        || bsx.is(Blocks.SPORE_BLOSSOM)
                        || bsx.is(Blocks.AMETHYST_CLUSTER)
                        || bsx.is(Blocks.SMALL_AMETHYST_BUD)
                        || bsx.is(Blocks.MEDIUM_AMETHYST_BUD)
                        || bsx.is(Blocks.LARGE_AMETHYST_BUD)
                        || bsx.is(Blocks.BUDDING_AMETHYST)
                        || bsx.is(Blocks.AMETHYST_BLOCK)
                        || bsx.is(Blocks.CALCITE)
                        || bsx.is(Blocks.SMOOTH_BASALT)
                        || bsx.is(Blocks.SPAWNER)
                        || bsx.is(Blocks.BIG_DRIPLEAF)
                        || bsx.is(Blocks.SMALL_DRIPLEAF)) {
                        chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                     }
                  }

                  if (onBeach) {
                     boolean hitSurface = false;

                     for (int yxxxxx = 160; yxxxxx >= botY; yxxxxx--) {
                        pos.set(x, yxxxxx, z);
                        BlockState bsx = chunk.getBlockState(pos);
                        boolean isUnderwater = shouldFillWater && yxxxxx <= 125;
                        BlockState emptyState = isUnderwater ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
                        if (!(bsx.getBlock() instanceof VegetationBlock) && !bsx.is(Blocks.CACTUS) && !bsx.is(Blocks.SUGAR_CANE)) {
                           if (bsx.is(Blocks.GRASS_BLOCK) || bsx.is(Blocks.DIRT) || bsx.is(Blocks.GRAVEL)) {
                              chunk.setBlockState(pos, Blocks.SAND.defaultBlockState(), 0);
                           }

                           if (!bsx.isAir() && !bsx.is(Blocks.WATER) && !(bsx.getBlock() instanceof VegetationBlock)) {
                              hitSurface = true;
                           }

                           if (hitSurface && (bsx.isAir() || bsx.is(Blocks.LAVA) || bsx.is(Blocks.WATER))) {
                              chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
                           }
                        } else if (bsx.is(Blocks.DEAD_BUSH)) {
                           if (shouldFillWater || Math.random() > 0.15) {
                              chunk.setBlockState(pos, emptyState, 0);
                           }
                        } else {
                           chunk.setBlockState(pos, emptyState, 0);
                        }
                     }
                  }
               }
            }
         }
      }

      if (Math.max(Math.abs(startX), Math.abs(startZ)) >= 12550000) {
         MutableBlockPos pos = new MutableBlockPos();

         for (int x = 0; x < 16; x++) {
            for (int zx = 0; zx < 16; zx++) {
               int gx = startX + x;
               int gz = startZ + zx;
               if (Math.max(Math.abs(gx), Math.abs(gz)) >= 12550821 && (gx < 12801940 || gx >= 12802100)) {
                  for (int yxxxxxx = botY; yxxxxxx <= topY; yxxxxxx++) {
                     pos.set(x, yxxxxxx, zx);
                     BlockState bsx = chunk.getBlockState(pos);
                     if (bsx.is(Blocks.WATER) || bsx.is(Blocks.LAVA)) {
                        chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                        bsx = Blocks.AIR.defaultBlockState();
                     }

                     if (bsx.is(Blocks.GLOW_LICHEN)
                        || bsx.is(Blocks.SCULK)
                        || bsx.is(Blocks.SCULK_VEIN)
                        || bsx.is(Blocks.DRIPSTONE_BLOCK)
                        || bsx.is(Blocks.POINTED_DRIPSTONE)
                        || bsx.is(Blocks.CAVE_VINES)
                        || bsx.is(Blocks.CAVE_VINES_PLANT)
                        || bsx.is(Blocks.SPORE_BLOSSOM)
                        || bsx.is(Blocks.AMETHYST_CLUSTER)
                        || bsx.is(Blocks.SMALL_AMETHYST_BUD)
                        || bsx.is(Blocks.MEDIUM_AMETHYST_BUD)
                        || bsx.is(Blocks.LARGE_AMETHYST_BUD)
                        || bsx.is(Blocks.BUDDING_AMETHYST)
                        || bsx.is(Blocks.AMETHYST_BLOCK)
                        || bsx.is(Blocks.CALCITE)
                        || bsx.is(Blocks.SMOOTH_BASALT)
                        || bsx.is(Blocks.SPAWNER)
                        || bsx.is(Blocks.BIG_DRIPLEAF)
                        || bsx.is(Blocks.SMALL_DRIPLEAF)) {
                        chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                     }
                  }
               }
            }
         }
      }

      if (startX >= 12600000 && startX < 12630000) {
         MutableBlockPos pos = new MutableBlockPos();
         MutableBlockPos nPos = new MutableBlockPos();

         for (int x = 0; x < 16; x++) {
            for (int zxx = 0; zxx < 16; zxx++) {
               for (int yxxxxxx = botY; yxxxxxx <= topY; yxxxxxx++) {
                  pos.set(x, yxxxxxx, zxx);
                  BlockState bsxx = chunk.getBlockState(pos);
                  if (bsxx.is(Blocks.DIRT) || bsxx.is(Blocks.GRASS_BLOCK)) {
                     boolean isExposed = false;
                     if (x > 0) {
                        nPos.set(x - 1, yxxxxxx, zxx);
                        if (chunk.getBlockState(nPos).isAir()) {
                           isExposed = true;
                        }
                     } else {
                        isExposed = true;
                     }

                     if (!isExposed && x < 15) {
                        nPos.set(x + 1, yxxxxxx, zxx);
                        if (chunk.getBlockState(nPos).isAir()) {
                           isExposed = true;
                        }
                     } else if (x == 15) {
                        isExposed = true;
                     }

                     if (!isExposed && zxx > 0) {
                        nPos.set(x, yxxxxxx, zxx - 1);
                        if (chunk.getBlockState(nPos).isAir()) {
                           isExposed = true;
                        }
                     } else if (zxx == 0) {
                        isExposed = true;
                     }

                     if (!isExposed && zxx < 15) {
                        nPos.set(x, yxxxxxx, zxx + 1);
                        if (chunk.getBlockState(nPos).isAir()) {
                           isExposed = true;
                        }
                     } else if (zxx == 15) {
                        isExposed = true;
                     }

                     if (isExposed) {
                        chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
                     }
                  }
               }
            }
         }
      }

      if (startX >= 12570000 && startX < 12573000) {
         MutableBlockPos pos = new MutableBlockPos();

         for (int x = 0; x < 16; x++) {
            int gx = startX + x;

            for (int zxx = 0; zxx < 16; zxx++) {
               int gz = startZ + zxx;

               for (int yxxxxxxx = botY; yxxxxxxx <= topY; yxxxxxxx++) {
                  double n1 = GreatSeaTerrain.noise2D(gx * 0.005, gz * 0.005, 9999L);
                  double n2 = GreatSeaTerrain.noise2D(gx * 0.02, gz * 0.02, 8888L);
                  double h = 75.0 + n1 * 40.0 + n2 * 10.0;
                  if (yxxxxxxx <= -50) {
                     pos.set(x, yxxxxxxx, zxx);
                     if (!chunk.getBlockState(pos).isAir()) {
                        chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                     }
                  } else {
                     double m1 = GreatSeaTerrain.noise2D(gx * 0.01, gz * 0.01, 7777L);
                     double m2 = GreatSeaTerrain.noise2D(gx * 0.02, yxxxxxxx * 0.05, 6666L);
                     double m3 = GreatSeaTerrain.noise2D(gz * 0.02, yxxxxxxx * 0.05, 5555L);
                     double mask = m1 + m2 + m3;
                     if (yxxxxxxx > h || mask <= 0.4) {
                        pos.set(x, yxxxxxxx, zxx);
                        BlockState bsxx = chunk.getBlockState(pos);
                        boolean isVegetationOrStructure = bsxx.is(Blocks.GRASS_BLOCK)
                           || bsxx.is(Blocks.DIRT)
                           || bsxx.is(BlockTags.LOGS)
                           || bsxx.is(BlockTags.LEAVES)
                           || bsxx.is(BlockTags.PLANKS)
                           || bsxx.is(BlockTags.WOODEN_FENCES)
                           || bsxx.is(Blocks.RAIL)
                           || bsxx.is(Blocks.COBWEB)
                           || bsxx.is(Blocks.SNOW);
                        if (!bsxx.isAir() && !bsxx.is(Blocks.WATER) && !isVegetationOrStructure) {
                           chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static BlockState unstableGen$getRainbowTreeBlock(int gx, int y, int gz, int topY) {
      int cellX = Math.floorDiv(gx, 13);
      int cellZ = Math.floorDiv(gz, 13);

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            int cx = cellX + dx;
            int cz = cellZ + dz;
            long cellSeed = cx * 73856093L ^ cz * 19349663L ^ 5555L;
            Random rand = new Random(cellSeed);
            if (rand.nextDouble() < 0.95) {
               int tcX = cx * 13 + 2 + rand.nextInt(9);
               int tcZ = cz * 13 + 2 + rand.nextInt(9);
               int tcY = (int)Math.round(unstableGen$getRainbowHeight(tcX, tcZ));
               int treeType = rand.nextInt(7);
               int variant = treeType == 2 ? rand.nextInt(2) : rand.nextInt(3);
               int H = 22 + rand.nextInt(10);
               if (treeType == 0) {
                  H = variant == 0 ? 15 + rand.nextInt(5) : 24 + rand.nextInt(8);
               }

               if (treeType == 1) {
                  H = variant == 1 ? 35 + rand.nextInt(10) : 25 + rand.nextInt(8);
               }

               if (treeType == 2) {
                  H = 25 + rand.nextInt(10);
               }

               if (treeType == 3) {
                  H = variant == 2 ? 15 + rand.nextInt(5) : 20 + rand.nextInt(8);
               }

               if (treeType == 4) {
                  H = variant == 2 ? 35 + rand.nextInt(15) : 30 + rand.nextInt(15);
               }

               if (treeType == 5) {
                  H = variant == 2 ? 45 + rand.nextInt(10) : 32 + rand.nextInt(12);
               }

               if (treeType == 6) {
                  H = variant == 1 ? 28 + rand.nextInt(10) : 20 + rand.nextInt(8);
               }

               if (y >= tcY - 5 && y <= tcY + H + 20) {
                  long treeSeed = tcX * 31298711L ^ tcZ * 116129781L ^ cellSeed;
                  Random tr = new Random(treeSeed);
                  long leafHash = gx * 19349663L ^ y * 83492791L ^ gz * 73856093L;
                  double leafNoise = Math.abs(leafHash) % 100L / 100.0;
                  BlockState state = unstableGen$getDetailedBlock(tr, treeType, variant, tcX, tcY, tcZ, H, gx, y, gz, leafNoise, treeSeed);
                  if (state != null) {
                     return state;
                  }
               }
            }
         }
      }

      return null;
   }

   private static int unstableGen$getTreeCenters(
      int treeType, int variant, int tcX, int tcY, int tcZ, int H, int targetY, Random tr, double[] outX, double[] outZ, double[] outRad
   ) {
      int capOffset = treeType == 4 ? 10 : 3;
      if (targetY > tcY + H - capOffset) {
         return 0;
      } else {
         int count = 0;
         if (treeType == 0) {
            if (variant == 1) {
               for (int b = 0; b < 4; b++) {
                  double angle = b * Math.PI / 2.0;
                  double spread = (targetY - tcY) * 0.25;
                  if (spread < 0.0) {
                     spread = 0.0;
                  }

                  outX[count] = tcX + Math.cos(angle) * spread;
                  outZ[count] = tcZ + Math.sin(angle) * spread;
                  outRad[count] = 0.32;
                  count++;
               }
            } else if (variant == 0) {
               outX[count] = tcX;
               outZ[count] = tcZ;
               outRad[count] = 0.4;
               count++;
            } else {
               int splitY = tcY + 8;
               if (targetY <= splitY) {
                  outX[count] = tcX;
                  outZ[count] = tcZ;
                  outRad[count] = 0.4;
                  count++;
               } else {
                  for (int b = 0; b < 6; b++) {
                     double angle = b * Math.PI / 3.0 + tr.nextDouble() * 0.2;
                     double bHeight = H - 8;
                     double spreadMax = bHeight * 0.8;
                     double progress = (double)(targetY - splitY) / (H - 8);
                     if (progress > 1.0) {
                        progress = 1.0;
                     }

                     if (progress >= 0.0) {
                        outX[count] = tcX + Math.cos(angle) * spreadMax * progress;
                        outZ[count] = tcZ + Math.sin(angle) * spreadMax * progress;
                        outRad[count] = 0.22;
                        count++;
                     }
                  }
               }
            }
         } else if (treeType == 1) {
            double progressx = (double)(targetY - tcY) / H;
            double curveOffset = Math.sin(progressx * Math.PI) * 2.5;
            double slantX = variant == 0 ? -3.0 : (variant == 2 ? 3.0 : 1.5);
            double slantZ = variant == 0 ? 3.0 : (variant == 2 ? -3.0 : -1.5);
            outX[count] = tcX + progressx * slantX + curveOffset;
            outZ[count] = tcZ + progressx * slantZ - curveOffset;
            outRad[count] = 0.32;
            count++;
         } else if (treeType == 2) {
            int numBoughs = variant == 1 ? 2 : (variant == 0 ? 6 : 4);
            double spreadMaxx = H * (variant == 1 ? 0.8 : 0.5);

            for (int b = 0; b < numBoughs; b++) {
               double anglex = b * Math.PI * 2.0 / numBoughs + tr.nextDouble() * 0.1;
               if (variant == 2) {
                  double progressx = (double)(targetY - tcY) / H;
                  double spiralAngle = anglex + (targetY - tcY) * 0.06;
                  double spiralSpread = Math.pow(progressx, 1.2) * spreadMaxx;
                  outX[count] = tcX + Math.cos(spiralAngle) * spiralSpread;
                  outZ[count] = tcZ + Math.sin(spiralAngle) * spiralSpread;
                  outRad[count] = 0.32;
                  count++;
               } else {
                  double progressx = (double)(targetY - tcY) / H;
                  if (progressx >= 0.0) {
                     outX[count] = tcX + Math.cos(anglex) * spreadMaxx * Math.pow(progressx, 0.7);
                     outZ[count] = tcZ + Math.sin(anglex) * spreadMaxx * Math.pow(progressx, 0.7);
                     outRad[count] = 0.3 * (1.0 - progressx * 0.5);
                     count++;
                  }
               }
            }
         } else if (treeType == 3) {
            int splitY = tcY + H / 3;
            double progressx = (double)(targetY - tcY) / H;
            double bendMax = variant == 2 ? 8.0 : 4.0;
            double slantX = tr.nextBoolean() ? 1.0 : -1.0;
            double slantZ = tr.nextBoolean() ? 1.0 : -1.0;
            double progressSplit = (double)(splitY - tcY) / H;
            double splitX = tcX + Math.sin(progressSplit * 2.0 * Math.PI) * bendMax * 0.5 * slantX;
            double splitZ = tcZ + (1.0 - Math.cos(progressSplit * 1.5 * Math.PI)) * bendMax * 0.5 * slantZ;
            if (targetY <= splitY) {
               outX[count] = tcX + Math.sin(progressx * 2.0 * Math.PI) * bendMax * 0.5 * slantX;
               outZ[count] = tcZ + (1.0 - Math.cos(progressx * 1.5 * Math.PI)) * bendMax * 0.5 * slantZ;
               outRad[count] = 0.35;
               count++;
            } else {
               int numBranches = variant == 1 ? 2 : 1;
               double progressAbove = (double)(targetY - splitY) / (H - splitY);

               for (int bx = 0; bx < numBranches; bx++) {
                  double mul = bx == 1 ? -1.0 : 1.0;
                  outX[count] = splitX + Math.sin(progressAbove * 0.5 * Math.PI) * bendMax * 0.8 * slantX * mul;
                  outZ[count] = splitZ + progressAbove * bendMax * 0.8 * slantZ * mul;
                  outRad[count] = 0.26;
                  count++;
               }
            }
         } else if (treeType == 4) {
            int numSpires = variant == 2 ? 2 : 1;

            for (int s = 0; s < numSpires; s++) {
               int btcX = tcX + (s == 1 ? 4 : 0);
               int btcZ = tcZ + (s == 1 ? 4 : 0);
               double progressx = (double)(targetY - tcY) / H;
               double slantX = variant == 1 ? 4.0 : 0.0;
               double slantZ = variant == 1 ? 4.0 : 0.0;
               outX[count] = btcX + slantX * progressx;
               outZ[count] = btcZ + slantZ * progressx;
               outRad[count] = targetY >= tcY + H - 6 ? 0.22 : 0.35;
               count++;
            }
         } else if (treeType == 5) {
            if (variant == 2) {
               double progressx = (double)(targetY - tcY) / H;
               outX[count] = tcX + Math.cos(progressx * Math.PI) * 6.0;
               outZ[count] = tcZ;
               outRad[count] = 0.35;
               count++;
            } else {
               int numCanopies = variant == 1 ? 3 : 1;

               for (int c = 0; c < numCanopies; c++) {
                  double cx = tcX + (variant == 1 ? (c == 0 ? 0 : (c == 1 ? 5 : -5)) : 0);
                  double cz = tcZ + (variant == 1 ? (c == 0 ? -5 : (c == 1 ? 3 : 3)) : 0);
                  outX[count] = cx;
                  outZ[count] = cz;
                  outRad[count] = 0.35;
                  count++;
               }
            }
         } else if (treeType == 6) {
            int splitY = tcY + H / 3;
            if (targetY <= splitY) {
               outX[count] = tcX;
               outZ[count] = tcZ;
               outRad[count] = 0.32;
               count++;
            } else {
               for (int bx = 0; bx < 3; bx++) {
                  int bTopY = tcY + H - bx * 3;
                  if (targetY <= bTopY) {
                     double anglex = variant == 2 ? 0.5 + tr.nextDouble() * 0.3 : bx * (Math.PI * 2.0 / 3.0) + tr.nextDouble() * 0.2;
                     double spreadMaxx = 8.0 + tr.nextDouble() * 2.0;
                     if (variant == 1) {
                        anglex = bx % 2 == 0 ? 0.0 : Math.PI;
                        spreadMaxx = 5.0;
                     }

                     double progressx = (double)(targetY - splitY) / (bTopY - splitY);
                     if (progressx > 1.0) {
                        progressx = 1.0;
                     }

                     outX[count] = tcX + Math.cos(anglex) * spreadMaxx * progressx;
                     outZ[count] = tcZ + Math.sin(anglex) * spreadMaxx * progressx;
                     outRad[count] = 0.22;
                     count++;
                  }
               }
            }
         }

         return count;
      }
   }

   private static boolean unstableGen$isLeafBlock(
      int treeType, int variant, int tcX, int tcY, int tcZ, int H, int gx, int y, int gz, double leafNoise, long treeSeed
   ) {
      Random tr = new Random(treeSeed);
      if (treeType == 0) {
         if (variant == 1) {
            for (int b = 0; b < 4; b++) {
               double angle = b * Math.PI / 2.0;
               double spread = H * 0.25;
               int endX = tcX + (int)Math.round(Math.cos(angle) * spread);
               int endZ = tcZ + (int)Math.round(Math.sin(angle) * spread);
               if (y >= tcY + H - 2 && y <= tcY + H + 2) {
                  double cdx = gx - endX;
                  double cdz = gz - endZ;
                  if (cdx * cdx + cdz * cdz <= 25.0 + leafNoise * 10.0) {
                     return true;
                  }
               }
            }
         } else if (variant == 0) {
            if (y >= tcY + H && y <= tcY + H + 2) {
               double cdx = gx - tcX;
               double cdz = gz - tcZ;
               if (cdx * cdx + cdz * cdz <= 100.0 + leafNoise * 20.0) {
                  return true;
               }
            }
         } else {
            int splitY = tcY + 8;

            for (int bx = 0; bx < 6; bx++) {
               double angle = bx * Math.PI / 3.0 + tr.nextDouble() * 0.5;
               double bHeight = H - 8;
               double spreadMax = bHeight * 0.8;
               int endX = tcX + (int)Math.round(Math.cos(angle) * spreadMax);
               int endZ = tcZ + (int)Math.round(Math.sin(angle) * spreadMax);
               int endY = tcY + H;
               if (y >= endY - 2 && y <= endY + 4) {
                  double cdx = gx - endX;
                  double cdy = y - endY;
                  double cdz = gz - endZ;
                  if (cdx * cdx + cdy * cdy * 1.5 + cdz * cdz <= 35.0 + leafNoise * 10.0) {
                     return true;
                  }
               }
            }

            if (y >= tcY + H - 2 && y <= tcY + H + 6) {
               double cdx = gx - tcX;
               double cdz = gz - tcZ;
               double cdy = y - (tcY + H);
               if (cdx * cdx + cdy * cdy * 2.0 + cdz * cdz <= 50.0 + leafNoise * 15.0) {
                  return true;
               }
            }
         }
      } else if (treeType == 1) {
         double progress = (double)(H - 3) / H;
         double curveOffset = Math.sin(progress * Math.PI) * 2.5;
         double slantX = variant == 0 ? -3.0 : (variant == 2 ? 3.0 : 1.5);
         double slantZ = variant == 0 ? 3.0 : (variant == 2 ? -3.0 : -1.5);
         int endX = (int)Math.round(tcX + progress * slantX + curveOffset);
         int endZ = (int)Math.round(tcZ + progress * slantZ - curveOffset);
         if (y >= tcY + H - 3 && y <= tcY + H + 4) {
            double cdx = gx - endX;
            double cdy = y - (tcY + H);
            double cdz = gz - endZ;
            if (cdx * cdx + cdy * cdy * 1.5 + cdz * cdz <= 35.0 + leafNoise * 15.0) {
               return true;
            }
         }
      } else if (treeType == 2) {
         int numBoughs = variant == 1 ? 2 : (variant == 0 ? 6 : 4);
         double spreadMax = H * (variant == 1 ? 0.8 : 0.5);

         for (int bxx = 0; bxx < numBoughs; bxx++) {
            double angle = bxx * Math.PI * 2.0 / numBoughs + tr.nextDouble() * 0.3;
            int endX = tcX + (int)Math.round(Math.cos(angle) * spreadMax);
            int endZ = tcZ + (int)Math.round(Math.sin(angle) * spreadMax);
            if (variant == 2) {
               double spiralAngle = angle + H * 0.2;
               endX = tcX + (int)Math.round(Math.cos(spiralAngle) * spreadMax);
               endZ = tcZ + (int)Math.round(Math.sin(spiralAngle) * spreadMax);
            }

            if (y >= tcY + H - 2 && y <= tcY + H + 4) {
               double cdx = gx - endX;
               double cdy = y - (tcY + H);
               double cdz = gz - endZ;
               if (cdx * cdx + cdy * cdy * 2.0 + cdz * cdz <= 20.0 + leafNoise * 8.0) {
                  return true;
               }
            }

            if (variant != 2) {
               for (int py = tcY + H / 3; py <= tcY + H - 4; py += 5) {
                  long plateHash = py * 1337L ^ tcX * 73L ^ bxx * 91L;
                  Random pr = new Random(plateHash);
                  if (pr.nextDouble() < 0.8) {
                     double pProg = (double)(py - tcY) / H;
                     int px = tcX + (int)Math.round(Math.cos(angle) * spreadMax * Math.pow(pProg, 0.7));
                     int pz = tcZ + (int)Math.round(Math.sin(angle) * spreadMax * Math.pow(pProg, 0.7));
                     if (y >= py - 1 && y <= py + 1) {
                        double pdx = gx - px;
                        double pdy = y - py;
                        double pdz = gz - pz;
                        if (pdx * pdx + pdy * pdy * 3.0 + pdz * pdz <= 15.0 + pr.nextDouble() * 10.0) {
                           return true;
                        }
                     }
                  }
               }
            }
         }
      } else if (treeType == 3) {
         if (y >= tcY + H / 3 && y <= tcY + H + 4) {
            double[] activeX = new double[12];
            double[] activeZ = new double[12];
            double[] activeRad = new double[12];
            int checkY = Math.min(y, tcY + H - 3);
            int numCenters = unstableGen$getTreeCenters(treeType, variant, tcX, tcY, tcZ, H, checkY, new Random(treeSeed), activeX, activeZ, activeRad);

            for (int i = 0; i < numCenters; i++) {
               double dx = gx - activeX[i];
               double dz = gz - activeZ[i];
               double leafRadius = 4.2 + leafNoise * 3.0;
               if (dx * dx + dz * dz <= leafRadius * leafRadius) {
                  return true;
               }
            }
         }
      } else if (treeType == 4) {
         int numSpires = variant == 2 ? 2 : 1;

         for (int s = 0; s < numSpires; s++) {
            int btcX = tcX + (s == 1 ? 4 : 0);
            int btcZ = tcZ + (s == 1 ? 4 : 0);
            int slantX = variant == 1 ? 4 : 0;
            int slantZ = variant == 1 ? 4 : 0;
            int canopyStart = tcY + H / 3;
            int canopyTop = tcY + H + 4;
            if (y >= canopyStart && y <= canopyTop) {
               double progressC = (double)(y - canopyStart) / (canopyTop - canopyStart);
               double progressT = (double)(y - tcY) / H;
               int curX = btcX + (int)Math.round(slantX * progressT);
               int curZ = btcZ + (int)Math.round(slantZ * progressT);
               double radius = 8.5 * (1.0 - progressC);
               double layerMod = Math.abs(Math.sin((y - tcY) * 1.5)) * 1.5;
               radius -= layerMod;
               if (radius < 0.5) {
                  radius = 0.5;
               }

               double cdx = gx - (curX + 0.5);
               double cdz = gz - (curZ + 0.5);
               if (cdx * cdx + cdz * cdz <= radius * radius) {
                  return true;
               }
            }
         }
      } else if (treeType == 5) {
         if (variant == 2) {
            int curXx = tcX - 10;
            if (y >= tcY + H - 2 && y <= tcY + H + 4) {
               double cdx = gx - curXx;
               double cdy = y - (tcY + H);
               double cdz = gz - tcZ;
               if (cdx * cdx + cdy * cdy * 2.0 + cdz * cdz <= 60.0 + leafNoise * 20.0) {
                  return true;
               }
            }
         } else {
            int numCanopies = variant == 1 ? 3 : 1;

            for (int c = 0; c < numCanopies; c++) {
               int canopyX = tcX + (variant == 1 ? (c == 0 ? 0 : (c == 1 ? 5 : -5)) : 0);
               int canopyZ = tcZ + (variant == 1 ? (c == 0 ? -5 : (c == 1 ? 3 : 3)) : 0);
               if (y >= tcY + H && y <= tcY + H + 8) {
                  double cdx = gx - canopyX;
                  double cdy = y - (tcY + H);
                  double cdz = gz - canopyZ;
                  if (cdx * cdx + cdy * cdy * 2.0 + cdz * cdz <= 60.0 + leafNoise * 20.0) {
                     return true;
                  }
               }
            }
         }
      } else if (treeType == 6) {
         int splitY = tcY + H / 3;

         for (int bxx = 0; bxx < 3; bxx++) {
            int bTopY = tcY + H - bxx * 3;
            double anglex = variant == 2 ? 0.5 + tr.nextDouble() * 0.3 : bxx * (Math.PI * 2.0 / 3.0) + tr.nextDouble() * 0.2;
            double spreadMax = 8.0 + tr.nextDouble() * 2.0;
            if (variant == 1) {
               anglex = bxx % 2 == 0 ? 0.0 : Math.PI;
               spreadMax = 5.0;
            }

            int bEndX = tcX + (int)Math.round(Math.cos(anglex) * spreadMax);
            int bEndZ = tcZ + (int)Math.round(Math.sin(anglex) * spreadMax);
            if (y >= bTopY - 1 && y <= bTopY + 1) {
               double cdx = gx - bEndX;
               double cdz = gz - bEndZ;
               if (cdx * cdx + cdz * cdz <= 25.0 + leafNoise * 10.0) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private static BlockState unstableGen$getDetailedBlock(
      Random tr, int treeType, int variant, int tcX, int tcY, int tcZ, int H, int gx, int y, int gz, double leafNoise, long treeSeed
   ) {
      Random lr = new Random(treeSeed ^ gx * 31298711L ^ y * 999983L ^ gz * 116129781L);
      boolean isLeaf = unstableGen$isLeafBlock(treeType, variant, tcX, tcY, tcZ, H, gx, y, gz, leafNoise, treeSeed);
      double[] activeX = new double[12];
      double[] activeZ = new double[12];
      double[] activeRad = new double[12];
      int numCenters = unstableGen$getTreeCenters(treeType, variant, tcX, tcY, tcZ, H, y, new Random(treeSeed), activeX, activeZ, activeRad);
      boolean inTrunkCore = false;
      boolean inTrunkShell = false;
      boolean inTrunkOuter = false;
      double closestDx = 0.0;
      double closestDz = 0.0;

      for (int i = 0; i < numCenters; i++) {
         double dx = gx - activeX[i];
         double dz = gz - activeZ[i];
         double distSq = dx * dx + dz * dz;
         double rad = activeRad[i];
         if (distSq <= rad * rad) {
            inTrunkCore = true;
            closestDx = dx;
            closestDz = dz;
         } else if (distSq <= (rad + 0.6) * (rad + 0.6)) {
            inTrunkShell = true;
            closestDx = dx;
            closestDz = dz;
         } else if (distSq <= (rad + 1.2) * (rad + 1.2)) {
            inTrunkOuter = true;
            closestDx = dx;
            closestDz = dz;
         }
      }

      Direction dir = Direction.NORTH;
      int dxInt = (int)Math.round(closestDx);
      int dzInt = (int)Math.round(closestDz);
      if (Math.abs(dxInt) > Math.abs(dzInt)) {
         dir = dxInt > 0 ? Direction.EAST : Direction.WEST;
      } else {
         dir = dzInt > 0 ? Direction.SOUTH : Direction.NORTH;
      }

      if (inTrunkCore) {
         double roll = lr.nextDouble();
         if (treeType == 0) {
            if (roll < 0.6) {
               return Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
            } else {
               return roll < 0.85 ? Blocks.DARK_OAK_LOG.defaultBlockState() : Blocks.DARK_OAK_WOOD.defaultBlockState();
            }
         } else if (treeType == 1) {
            if (roll < 0.6) {
               return Blocks.STRIPPED_PALE_OAK_LOG.defaultBlockState();
            } else {
               return roll < 0.85 ? Blocks.PALE_OAK_LOG.defaultBlockState() : Blocks.PALE_OAK_WOOD.defaultBlockState();
            }
         } else if (treeType == 2) {
            if (roll < 0.6) {
               return Blocks.STRIPPED_BIRCH_LOG.defaultBlockState();
            } else {
               return roll < 0.85 ? Blocks.BIRCH_LOG.defaultBlockState() : Blocks.BIRCH_WOOD.defaultBlockState();
            }
         } else if (treeType == 3) {
            if (roll < 0.6) {
               return Blocks.STRIPPED_CHERRY_LOG.defaultBlockState();
            } else {
               return roll < 0.85 ? Blocks.CHERRY_LOG.defaultBlockState() : Blocks.CHERRY_WOOD.defaultBlockState();
            }
         } else if (treeType == 4) {
            if (roll < 0.6) {
               return Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
            } else {
               return roll < 0.85 ? Blocks.SPRUCE_LOG.defaultBlockState() : Blocks.SPRUCE_WOOD.defaultBlockState();
            }
         } else if (treeType == 5) {
            if (roll < 0.6) {
               return Blocks.STRIPPED_JUNGLE_LOG.defaultBlockState();
            } else {
               return roll < 0.85 ? Blocks.JUNGLE_LOG.defaultBlockState() : Blocks.JUNGLE_WOOD.defaultBlockState();
            }
         } else if (roll < 0.6) {
            return Blocks.STRIPPED_ACACIA_LOG.defaultBlockState();
         } else {
            return roll < 0.85 ? Blocks.ACACIA_LOG.defaultBlockState() : Blocks.ACACIA_WOOD.defaultBlockState();
         }
      } else if (inTrunkShell) {
         double roll = lr.nextDouble();
         if (treeType == 0) {
            if (y <= tcY + 2) {
               if (roll < 0.15) {
                  return (BlockState)Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
               } else if (roll < 0.25) {
                  return Blocks.MANGROVE_ROOTS.defaultBlockState();
               } else if (roll < 0.35) {
                  return Blocks.DARK_OAK_SLAB.defaultBlockState();
               } else if (roll < 0.45) {
                  return Blocks.MOSS_BLOCK.defaultBlockState();
               } else {
                  return roll < 0.75 ? Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState() : Blocks.DARK_OAK_LOG.defaultBlockState();
               }
            } else if (roll < 0.04) {
               return (BlockState)Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.08) {
               return Blocks.DARK_OAK_SLAB.defaultBlockState();
            } else if (roll < 0.12) {
               return (BlockState)Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.15) {
               return Blocks.DARK_OAK_BUTTON.defaultBlockState();
            } else if (roll < 0.55) {
               return Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
            } else {
               return roll < 0.85 ? Blocks.DARK_OAK_LOG.defaultBlockState() : Blocks.DARK_OAK_WOOD.defaultBlockState();
            }
         } else if (treeType == 1) {
            if (y <= tcY + 2) {
               if (roll < 0.15) {
                  return (BlockState)Blocks.PALE_OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
               } else if (roll < 0.3) {
                  return Blocks.PALE_OAK_SLAB.defaultBlockState();
               } else {
                  return roll < 0.7 ? Blocks.STRIPPED_PALE_OAK_LOG.defaultBlockState() : Blocks.PALE_OAK_LOG.defaultBlockState();
               }
            } else if (roll < 0.04) {
               return (BlockState)Blocks.PALE_OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.08) {
               return Blocks.PALE_OAK_SLAB.defaultBlockState();
            } else if (roll < 0.12) {
               return (BlockState)Blocks.PALE_OAK_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.15) {
               return Blocks.PALE_OAK_BUTTON.defaultBlockState();
            } else if (roll < 0.55) {
               return Blocks.STRIPPED_PALE_OAK_LOG.defaultBlockState();
            } else {
               return roll < 0.85 ? Blocks.PALE_OAK_LOG.defaultBlockState() : Blocks.PALE_OAK_WOOD.defaultBlockState();
            }
         } else if (treeType == 2) {
            if (y <= tcY + 2) {
               if (roll < 0.15) {
                  return (BlockState)Blocks.BIRCH_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
               } else if (roll < 0.3) {
                  return Blocks.BIRCH_SLAB.defaultBlockState();
               } else {
                  return roll < 0.7 ? Blocks.STRIPPED_BIRCH_LOG.defaultBlockState() : Blocks.BIRCH_LOG.defaultBlockState();
               }
            } else if (roll < 0.04) {
               return (BlockState)Blocks.BIRCH_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.08) {
               return Blocks.BIRCH_SLAB.defaultBlockState();
            } else if (roll < 0.12) {
               return (BlockState)Blocks.BIRCH_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.15) {
               return Blocks.BIRCH_BUTTON.defaultBlockState();
            } else if (roll < 0.55) {
               return Blocks.STRIPPED_BIRCH_LOG.defaultBlockState();
            } else {
               return roll < 0.85 ? Blocks.BIRCH_LOG.defaultBlockState() : Blocks.BIRCH_WOOD.defaultBlockState();
            }
         } else if (treeType == 3) {
            if (y <= tcY + 2) {
               if (roll < 0.15) {
                  return (BlockState)Blocks.CHERRY_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
               } else if (roll < 0.3) {
                  return Blocks.CHERRY_SLAB.defaultBlockState();
               } else {
                  return roll < 0.7 ? Blocks.STRIPPED_CHERRY_LOG.defaultBlockState() : Blocks.CHERRY_LOG.defaultBlockState();
               }
            } else if (roll < 0.04) {
               return (BlockState)Blocks.CHERRY_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.08) {
               return Blocks.CHERRY_SLAB.defaultBlockState();
            } else if (roll < 0.12) {
               return (BlockState)Blocks.CHERRY_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.15) {
               return Blocks.CHERRY_BUTTON.defaultBlockState();
            } else if (roll < 0.55) {
               return Blocks.STRIPPED_CHERRY_LOG.defaultBlockState();
            } else {
               return roll < 0.85 ? Blocks.CHERRY_LOG.defaultBlockState() : Blocks.CHERRY_WOOD.defaultBlockState();
            }
         } else if (treeType == 4) {
            if (y <= tcY + 2) {
               if (roll < 0.15) {
                  return (BlockState)Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
               } else if (roll < 0.25) {
                  return Blocks.MUD.defaultBlockState();
               } else if (roll < 0.35) {
                  return Blocks.SPRUCE_SLAB.defaultBlockState();
               } else {
                  return roll < 0.7 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : Blocks.SPRUCE_LOG.defaultBlockState();
               }
            } else if (roll < 0.04) {
               return (BlockState)Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.08) {
               return Blocks.SPRUCE_SLAB.defaultBlockState();
            } else if (roll < 0.12) {
               return (BlockState)Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.15) {
               return Blocks.SPRUCE_BUTTON.defaultBlockState();
            } else if (roll < 0.55) {
               return Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
            } else {
               return roll < 0.85 ? Blocks.SPRUCE_LOG.defaultBlockState() : Blocks.SPRUCE_WOOD.defaultBlockState();
            }
         } else if (treeType == 5) {
            if (y <= tcY + 2) {
               if (roll < 0.15) {
                  return (BlockState)Blocks.JUNGLE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
               } else if (roll < 0.3) {
                  return Blocks.MANGROVE_ROOTS.defaultBlockState();
               } else {
                  return roll < 0.7 ? Blocks.STRIPPED_JUNGLE_LOG.defaultBlockState() : Blocks.JUNGLE_LOG.defaultBlockState();
               }
            } else if (roll < 0.04) {
               return (BlockState)Blocks.JUNGLE_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.08) {
               return Blocks.JUNGLE_SLAB.defaultBlockState();
            } else if (roll < 0.12) {
               return (BlockState)Blocks.JUNGLE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.15) {
               return Blocks.JUNGLE_BUTTON.defaultBlockState();
            } else if (roll < 0.55) {
               return Blocks.STRIPPED_JUNGLE_LOG.defaultBlockState();
            } else {
               return roll < 0.85 ? Blocks.JUNGLE_LOG.defaultBlockState() : Blocks.JUNGLE_WOOD.defaultBlockState();
            }
         } else if (y <= tcY + 2) {
            if (roll < 0.15) {
               return (BlockState)Blocks.ACACIA_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            } else if (roll < 0.3) {
               return Blocks.ACACIA_SLAB.defaultBlockState();
            } else {
               return roll < 0.7 ? Blocks.STRIPPED_ACACIA_LOG.defaultBlockState() : Blocks.ACACIA_LOG.defaultBlockState();
            }
         } else if (roll < 0.04) {
            return (BlockState)Blocks.ACACIA_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
         } else if (roll < 0.08) {
            return Blocks.ACACIA_SLAB.defaultBlockState();
         } else if (roll < 0.12) {
            return (BlockState)Blocks.ACACIA_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
         } else if (roll < 0.15) {
            return Blocks.ACACIA_BUTTON.defaultBlockState();
         } else if (roll < 0.55) {
            return Blocks.STRIPPED_ACACIA_LOG.defaultBlockState();
         } else {
            return roll < 0.85 ? Blocks.ACACIA_LOG.defaultBlockState() : Blocks.ACACIA_WOOD.defaultBlockState();
         }
      } else if (inTrunkOuter) {
         double roll = lr.nextDouble();
         if (y > tcY + H / 2) {
            if (roll < 0.03) {
               if (treeType == 0) {
                  return Blocks.DARK_OAK_FENCE.defaultBlockState();
               }

               if (treeType == 1) {
                  return Blocks.PALE_OAK_FENCE.defaultBlockState();
               }

               if (treeType == 2) {
                  return Blocks.BIRCH_FENCE.defaultBlockState();
               }

               if (treeType == 3) {
                  return Blocks.CHERRY_FENCE.defaultBlockState();
               }

               if (treeType == 4) {
                  return Blocks.SPRUCE_FENCE.defaultBlockState();
               }

               if (treeType == 5) {
                  return Blocks.JUNGLE_FENCE.defaultBlockState();
               }

               return Blocks.ACACIA_FENCE.defaultBlockState();
            }

            if (roll < 0.05) {
               if (treeType == 0) {
                  return (BlockState)Blocks.DARK_OAK_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
               }

               if (treeType == 1) {
                  return (BlockState)Blocks.PALE_OAK_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
               }

               if (treeType == 2) {
                  return (BlockState)Blocks.BIRCH_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
               }

               if (treeType == 3) {
                  return (BlockState)Blocks.CHERRY_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
               }

               if (treeType == 4) {
                  return (BlockState)Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
               }

               if (treeType == 5) {
                  return (BlockState)Blocks.JUNGLE_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
               }

               return (BlockState)Blocks.ACACIA_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
            }

            if (roll < 0.07) {
               if (treeType == 0) {
                  return Blocks.MUD_BRICK_WALL.defaultBlockState();
               }

               if (treeType == 1) {
                  return Blocks.COBBLESTONE_WALL.defaultBlockState();
               }

               if (treeType == 2) {
                  return Blocks.DIORITE_WALL.defaultBlockState();
               }

               if (treeType == 3) {
                  return Blocks.BLACKSTONE_WALL.defaultBlockState();
               }

               if (treeType == 4) {
                  return Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState();
               }

               if (treeType == 5) {
                  return Blocks.MANGROVE_ROOTS.defaultBlockState();
               }

               return Blocks.GRANITE_WALL.defaultBlockState();
            }

            if (roll < 0.09) {
               if (treeType == 2) {
                  return Blocks.BIRCH_FENCE.defaultBlockState();
               }

               if (treeType == 3) {
                  return Blocks.CHERRY_FENCE.defaultBlockState();
               }
            }

            if (roll < 0.1) {
               return Blocks.CHAIN.defaultBlockState();
            }
         } else if (y <= tcY) {
            if (roll < 0.03) {
               if (treeType == 0) {
                  return Blocks.DARK_OAK_SLAB.defaultBlockState();
               }

               if (treeType == 1) {
                  return Blocks.PALE_OAK_SLAB.defaultBlockState();
               }

               if (treeType == 2) {
                  return Blocks.BIRCH_SLAB.defaultBlockState();
               }

               if (treeType == 3) {
                  return Blocks.CHERRY_SLAB.defaultBlockState();
               }

               if (treeType == 4) {
                  return Blocks.SPRUCE_SLAB.defaultBlockState();
               }

               if (treeType == 5) {
                  return Blocks.JUNGLE_SLAB.defaultBlockState();
               }

               return Blocks.ACACIA_SLAB.defaultBlockState();
            }

            if (roll < 0.05) {
               return Blocks.MOSS_CARPET.defaultBlockState();
            }
         }

         return null;
      } else if (isLeaf) {
         double roll = lr.nextDouble();
         if (treeType == 0) {
            if (roll < 0.6) {
               return (BlockState)Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            } else if (roll < 0.8) {
               return (BlockState)Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            } else {
               return roll < 0.92
                  ? (BlockState)Blocks.AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true)
                  : Blocks.MOSS_BLOCK.defaultBlockState();
            }
         } else if (treeType == 1) {
            if (gz >= 12556000 && gz < 12558000) {
               return (BlockState)Blocks.PALE_OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            } else if (roll < 0.7) {
               return (BlockState)Blocks.PALE_OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            } else {
               return roll < 0.88
                  ? (BlockState)Blocks.BIRCH_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true)
                  : Blocks.MOSS_BLOCK.defaultBlockState();
            }
         } else if (treeType == 2) {
            if (roll < 0.65) {
               return (BlockState)Blocks.BIRCH_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            } else if (roll < 0.8) {
               return (BlockState)Blocks.AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            } else {
               return roll < 0.92
                  ? (BlockState)Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true)
                  : Blocks.MOSS_BLOCK.defaultBlockState();
            }
         } else if (treeType == 3) {
            if (roll < 0.7) {
               return (BlockState)Blocks.CHERRY_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            } else if (roll < 0.85) {
               return (BlockState)Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            } else {
               return roll < 0.95 ? Blocks.PINK_PETALS.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState();
            }
         } else if (treeType == 4) {
            if (roll < 0.7) {
               return (BlockState)Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            } else if (roll < 0.85) {
               return (BlockState)Blocks.AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            } else {
               return roll < 0.95
                  ? (BlockState)Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true)
                  : Blocks.MOSS_BLOCK.defaultBlockState();
            }
         } else if (treeType == 5) {
            if (roll < 0.65) {
               return (BlockState)Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            } else if (roll < 0.8) {
               return (BlockState)Blocks.AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            } else {
               return roll < 0.92
                  ? (BlockState)Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true)
                  : Blocks.MOSS_BLOCK.defaultBlockState();
            }
         } else if (roll < 0.7) {
            return (BlockState)Blocks.ACACIA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
         } else if (roll < 0.85) {
            return (BlockState)Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
         } else {
            return roll < 0.95
               ? (BlockState)Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true)
               : Blocks.MOSS_BLOCK.defaultBlockState();
         }
      } else {
         boolean leafAbove = unstableGen$isLeafBlock(treeType, variant, tcX, tcY, tcZ, H, gx, y + 1, gz, leafNoise, treeSeed);
         if (leafAbove) {
            double roll = lr.nextDouble();
            if (treeType == 0) {
               boolean isDarkforest = gz >= 12558000 && gz < 12580000;
               if (roll < 0.12) {
                  return Blocks.CAVE_VINES.defaultBlockState();
               }

               if (roll < 0.17 && !isDarkforest) {
                  return Blocks.LANTERN.defaultBlockState();
               }

               if (roll < 0.25) {
                  return Blocks.GLOW_LICHEN.defaultBlockState();
               }
            } else if (treeType == 1) {
               if (gz < 12556000 || gz >= 12558000) {
                  if (roll < 0.2) {
                     return Blocks.WEEPING_VINES.defaultBlockState();
                  }

                  if (roll < 0.3) {
                     return Blocks.SPORE_BLOSSOM.defaultBlockState();
                  }
               }
            } else if (treeType == 2) {
               if (roll < 0.18) {
                  return Blocks.VINE.defaultBlockState();
               }

               if (roll < 0.28) {
                  return Blocks.GLOW_LICHEN.defaultBlockState();
               }
            } else if (treeType == 3) {
               if (roll < 0.08) {
                  return Blocks.SPORE_BLOSSOM.defaultBlockState();
               }

               if (roll < 0.22) {
                  return Blocks.PINK_PETALS.defaultBlockState();
               }

               if (roll < 0.3) {
                  return Blocks.HANGING_ROOTS.defaultBlockState();
               }
            } else if (treeType == 4) {
               if (roll < 0.08) {
                  return Blocks.LANTERN.defaultBlockState();
               }

               if (roll < 0.18) {
                  return Blocks.HANGING_ROOTS.defaultBlockState();
               }
            } else if (treeType == 5) {
               if (roll < 0.22) {
                  return Blocks.VINE.defaultBlockState();
               }

               if (roll < 0.3) {
                  return Blocks.HANGING_ROOTS.defaultBlockState();
               }
            } else if (treeType == 6) {
               if (roll < 0.08) {
                  return Blocks.SPORE_BLOSSOM.defaultBlockState();
               }

               if (roll < 0.18) {
                  return Blocks.HANGING_ROOTS.defaultBlockState();
               }
            }
         }

         return null;
      }
   }

   private static double unstableGen$getRainbowHeight(int gx, int gz) {
      double largeHills = Math.sin(gx * 0.01) * Math.sin(gz * 0.01) * 22.0;
      double mediumHills = Math.sin(gx * 0.03 + 1.0) * Math.cos(gz * 0.03 + 2.0) * 8.0;
      double smallHills = Math.cos(gx * 0.07) * Math.sin(gz * 0.07) * 2.0;
      return 80.0 + largeHills + mediumHills + smallHills;
   }

   private static double unstableGen$getRavengerHeight(int gx, int gz) {
      double largeHills = Math.sin(gx * 0.01) * Math.sin(gz * 0.01) * 22.0;
      double mediumHills = Math.sin(gx * 0.03 + 1.0) * Math.cos(gz * 0.03 + 2.0) * 8.0;
      double smallHills = Math.cos(gx * 0.07) * Math.sin(gz * 0.07) * 2.0;
      return 80.0 + largeHills + mediumHills + smallHills;
   }

   private static double unstableGen$getWarpforestHeight(int gx, int gz) {
      double largeHills = Math.sin(gx * 0.015) * Math.sin(gz * 0.015) * 20.0;
      double mediumHills = Math.sin(gx * 0.04 + 1.0) * Math.cos(gz * 0.04 + 2.0) * 10.0;
      double smallHills = Math.cos(gx * 0.08) * Math.sin(gz * 0.08) * 3.0;
      double warpHeight = 90.0 + largeHills + mediumHills + smallHills;
      int transitionStart = 12620000;
      int transitionEnd = 12620100;
      if (gz < transitionEnd) {
         double ravengerHeight = unstableGen$getRavengerHeight(gx, gz);
         double progress = (double)(gz - transitionStart) / (transitionEnd - transitionStart);
         if (progress < 0.0) {
            progress = 0.0;
         }

         return ravengerHeight * (1.0 - progress) + warpHeight * progress;
      } else {
         return warpHeight;
      }
   }

   private static BlockState unstableGen$getWarpforestGroundBlock(long worldSeed, int gx, int gz) {
      int cellX = Math.floorDiv(gx, 85);
      int cellZ = Math.floorDiv(gz - 12620000, 85);

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            int cx = cellX + dx;
            int cz = cellZ + dz;
            long cellSeed = worldSeed ^ cx * 3249871L ^ cz * 91873111L ^ 999988L;
            Random cr = new Random(cellSeed);
            if (cr.nextDouble() < 0.45) {
               int centerX = cx * 85 + 20 + cr.nextInt(45);
               int centerZ = 12620000 + cz * 85 + 20 + cr.nextInt(45);
               double baseRadius = 12.0 + cr.nextDouble() * 12.0;
               double dx2 = gx - centerX;
               double dz2 = gz - centerZ;
               double distH = Math.sqrt(dx2 * dx2 + dz2 * dz2);
               if (distH <= baseRadius + 10.0) {
                  double noise = Math.sin(gx * 0.3) * Math.cos(gz * 0.3);
                  if (distH <= baseRadius + 4.0 + noise * 6.0) {
                     double sculkNoise = Math.sin(gx * 0.6) * Math.cos(gz * 0.6);
                     if (sculkNoise > 0.65) {
                        return Blocks.SCULK.defaultBlockState();
                     }

                     return Blocks.MUD.defaultBlockState();
                  }
               }
            }
         }
      }

      return null;
   }

   private static BlockState unstableGen$getDarkforestTreeBlock(WorldGenLevel world, long worldSeed, int gx, int y, int gz) {
      int cellX = Math.floorDiv(gx, 13);
      int cellZ = Math.floorDiv(gz, 13);

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            int cx = cellX + dx;
            int cz = cellZ + dz;
            long cellSeed = worldSeed ^ cx * 31298711L ^ cz * 116129781L ^ 8888L;
            Random rand = new Random(cellSeed);
            if (rand.nextDouble() < 0.6) {
               int tcX = cx * 13 + 2 + rand.nextInt(9);
               int tcZ = cz * 13 + 2 + rand.nextInt(9);
               if (tcZ >= 12559100) {
                  double largeHills = Math.sin(tcX * 0.015) * Math.sin(tcZ * 0.015) * 8.0;
                  double mediumHills = Math.sin(tcX * 0.04) * Math.cos(tcZ * 0.04) * 4.0;
                  double smallHills = Math.cos(tcX * 0.08) * Math.sin(tcZ * 0.08) * 1.5;
                  double targetHeight = 62.0 + largeHills + mediumHills + smallHills;
                  int tcY = (int)Math.round(targetHeight);
                  if (tcY >= 30) {
                     int treeType = 0;
                     int variant = rand.nextInt(3);
                     int H = variant == 0 ? 15 + rand.nextInt(5) : 24 + rand.nextInt(8);
                     if (y >= tcY - 5 && y <= tcY + H + 20) {
                        long treeSeed = worldSeed ^ tcX * 73856093L ^ tcZ * 19349663L ^ 7777L;
                        Random tr = new Random(treeSeed);
                        long leafHash = worldSeed ^ gx * 19349663L ^ y * 83492791L ^ gz * 73856093L;
                        double leafNoise = Math.abs(leafHash) % 100L / 100.0;
                        BlockState state = unstableGen$getDetailedBlock(tr, treeType, variant, tcX, tcY, tcZ, H, gx, y, gz, leafNoise, treeSeed);
                        if (state != null) {
                           return state;
                        }
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   private static BlockState unstableGen$getWartsfieldTreeBlock(WorldGenLevel world, long worldSeed, int gx, int y, int gz) {
      int cellX = Math.floorDiv(gx, 13);
      int cellZ = Math.floorDiv(gz, 13);

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            int cx = cellX + dx;
            int cz = cellZ + dz;
            long cellSeed = worldSeed ^ cx * 31298711L ^ cz * 116129781L ^ 8888L;
            Random rand = new Random(cellSeed);
            if (rand.nextDouble() < 0.6) {
               int tcX = cx * 13 + 2 + rand.nextInt(9);
               int tcZ = cz * 13 + 2 + rand.nextInt(9);
               int tcY = world.getHeight(Types.WORLD_SURFACE_WG, tcX, tcZ);
               if (tcY >= 30) {
                  int treeType = 1;
                  int variant = rand.nextInt(3);
                  int H = variant == 1 ? 20 + rand.nextInt(5) : 12 + rand.nextInt(8);
                  if (y >= tcY - 5 && y <= tcY + H + 20) {
                     long treeSeed = worldSeed ^ tcX * 73856093L ^ tcZ * 19349663L ^ 7777L;
                     Random tr = new Random(treeSeed);
                     long leafHash = worldSeed ^ gx * 19349663L ^ y * 83492791L ^ gz * 73856093L;
                     double leafNoise = Math.abs(leafHash) % 100L / 100.0;
                     BlockState state = unstableGen$getDetailedBlock(tr, treeType, variant, tcX, tcY, tcZ, H, gx, y, gz, leafNoise, treeSeed);
                     if (state != null) {
                        return state;
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   private static BlockState unstableGen$getWarpforestTreeBlock(long worldSeed, int gx, int y, int gz) {
      int cellX = Math.floorDiv(gx, 85);
      int cellZ = Math.floorDiv(gz - 12620000, 85);

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            int cx = cellX + dx;
            int cz = cellZ + dz;
            long cellSeed = worldSeed ^ cx * 3249871L ^ cz * 91873111L ^ 999988L;
            Random cr = new Random(cellSeed);
            if (cr.nextDouble() < 0.45) {
               int centerX = cx * 85 + 20 + cr.nextInt(45);
               int centerZ = 12620000 + cz * 85 + 20 + cr.nextInt(45);
               double baseRadius = 12.0 + cr.nextDouble() * 12.0;
               int height = 120 + cr.nextInt(40);
               double dx2 = gx - centerX;
               double dz2 = gz - centerZ;
               double distSq = dx2 * dx2 + dz2 * dz2;
               double distH = Math.sqrt(distSq);
               double maxBranchReach = 50.0;
               if (!(distH > baseRadius + maxBranchReach + 10.0)) {
                  double centerGround = unstableGen$getWarpforestHeight(centerX, centerZ);
                  if (!(y < centerGround - 20.0) && !(y > centerGround + height + 110.0)) {
                     double taperRate = 0.1 + new Random(cellSeed + 77L).nextDouble() * 0.08;
                     int numBranches = 6 + cr.nextInt(3);
                     double topRadius = baseRadius * (1.0 - taperRate);
                     double[] branchThetas = new double[numBranches];
                     double[] branchMaxOuts = new double[numBranches];
                     int[] branchLengths = new int[numBranches];

                     for (int i = 0; i < numBranches; i++) {
                        Random br = new Random(cellSeed + 200L + i * 37L);
                        branchThetas[i] = i * 2.0 * Math.PI / numBranches + br.nextDouble() * 0.2;
                        branchMaxOuts[i] = 25.0 + br.nextDouble() * 15.0;
                        branchLengths[i] = 40 + br.nextInt(20);
                     }

                     if (y >= centerGround - 20.0 && y <= centerGround + height) {
                        double progress = (y - centerGround) / height;
                        if (progress < 0.0) {
                           progress = 0.0;
                        }

                        double radius = baseRadius * (1.0 - progress * taperRate);
                        if (radius < 1.0) {
                           radius = 1.0;
                        }

                        double angle = Math.atan2(dz2, dx2);
                        double rootFlare = 0.0;
                        if (progress < 0.25) {
                           double flareStrength = 1.0 - progress / 0.25;
                           rootFlare = (Math.sin(angle * 6.0 + new Random(cellSeed + 99L).nextDouble() * 2.0) * 3.5 + Math.cos(angle * 4.0) * 1.5)
                              * flareStrength;
                        }

                        double effectiveRadius = radius + rootFlare;
                        boolean inTrunk = distH <= effectiveRadius;
                        if (inTrunk && progress >= 0.82) {
                           double splitZone = (progress - 0.82) / 0.18;
                           double minBranchAngleDiff = Math.PI;

                           for (int i = 0; i < numBranches; i++) {
                              double bTheta = branchThetas[i];
                              double diff = Math.abs(Math.atan2(Math.sin(angle - bTheta), Math.cos(angle - bTheta)));
                              if (diff < minBranchAngleDiff) {
                                 minBranchAngleDiff = diff;
                              }
                           }

                           double halfGap = Math.PI / numBranches;
                           double betweenFactor = Math.min(minBranchAngleDiff / halfGap, 1.0);
                           double erosion = splitZone * splitZone * betweenFactor * effectiveRadius * 1.1;
                           if (distH > effectiveRadius - erosion) {
                              inTrunk = false;
                           }
                        }

                        if (progress < 1.0 && inTrunk) {
                           int numBolts = 2 + cr.nextInt(3);
                           boolean isLightning = false;
                           boolean isFroglight = false;

                           for (int j = 0; j < numBolts; j++) {
                              long boltSeed = cellSeed + j * 1000L;
                              Random br = new Random(boltSeed);
                              double boltAngleBase = j * 2.0 * Math.PI / numBolts + br.nextDouble() * 0.8;
                              double wiggleFreq1 = 0.04 + br.nextDouble() * 0.05;
                              double wiggleFreq2 = 0.1 + br.nextDouble() * 0.1;
                              double boltAngle = boltAngleBase + Math.sin(y * wiggleFreq1) * 0.6 + Math.cos(y * wiggleFreq2) * 0.3 + Math.sin(y * 0.015) * 0.9;
                              double angle2 = Math.atan2(dz2, dx2);
                              double angleDiff = Math.abs(Math.atan2(Math.sin(angle2 - boltAngle), Math.cos(angle2 - boltAngle)));
                              double linearDist = angleDiff * effectiveRadius;
                              double boltThickness = 2.0 + Math.sin(y * 0.05) * 0.8;
                              if (linearDist <= boltThickness) {
                                 if (distH > effectiveRadius - 1.4) {
                                    isLightning = true;
                                 } else if (distH > effectiveRadius - 3.2) {
                                    isFroglight = true;
                                 }
                                 break;
                              }

                              if (y > centerGround + height * 0.15 && y < centerGround + height * 0.85) {
                                 double branchStartVal = Math.sin(y * 0.08) * Math.cos(y * 0.12);
                                 if (branchStartVal > 0.84) {
                                    double branchWiggle = Math.sin(y * 0.25) * 0.9 + (y - centerGround) * 0.012;
                                    double branchAngle = boltAngle + branchWiggle;
                                    double branchAngleDiff = Math.abs(Math.atan2(Math.sin(angle2 - branchAngle), Math.cos(angle2 - branchAngle)));
                                    double branchLinearDist = branchAngleDiff * effectiveRadius;
                                    double branchThickness = 1.0 + Math.cos(y * 0.06) * 0.4;
                                    if (branchLinearDist <= branchThickness) {
                                       if (distH > effectiveRadius - 1.4) {
                                          isLightning = true;
                                       } else if (distH > effectiveRadius - 2.8) {
                                          isFroglight = true;
                                       }
                                       break;
                                    }
                                 }
                              }
                           }

                           if (isLightning) {
                              return Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
                           }

                           if (isFroglight) {
                              return Blocks.VERDANT_FROGLIGHT.defaultBlockState();
                           }

                           double angle2x = Math.atan2(dz2, dx2);
                           double spotFreqX = 2.0 + cr.nextDouble() * 2.0;
                           double spotFreqY = 0.04 + cr.nextDouble() * 0.04;
                           double spotVal = Math.sin(angle2x * spotFreqX + y * spotFreqY) * Math.cos(angle2x * 1.5 - y * 0.02) + Math.sin(y * 0.08) * 0.35;
                           if (spotVal > 0.32) {
                              return Blocks.DARK_PRISMARINE.defaultBlockState();
                           }

                           double hyphaeVal = Math.sin(angle2x * 4.0 - y * 0.07) * Math.cos(angle2x * 2.5 + y * 0.05) + Math.sin(y * 0.035) * 0.45;
                           if (!(hyphaeVal > -0.15) && !(spotVal > 0.12)) {
                              if (y <= centerGround + 12.0) {
                                 double sculkTreeNoise = Math.sin(gx * 0.5) * Math.cos(gz * 0.5) * Math.sin(y * 0.5);
                                 if (sculkTreeNoise > 0.45) {
                                    return Blocks.SCULK.defaultBlockState();
                                 }
                              }

                              return Blocks.MUD.defaultBlockState();
                           }

                           return Blocks.WARPED_HYPHAE.defaultBlockState();
                        }
                     }

                     if (y >= centerGround + height - 18.0 && y <= centerGround + height + 100.0) {
                        double maxMaxOut = 0.0;
                        double maxBLength = 0.0;

                        for (int ix = 0; ix < numBranches; ix++) {
                           if (branchMaxOuts[ix] > maxMaxOut) {
                              maxMaxOut = branchMaxOuts[ix];
                           }

                           if (branchLengths[ix] > maxBLength) {
                              maxBLength = branchLengths[ix];
                           }
                        }

                        double canopyRadius = maxMaxOut + 18.0;
                        boolean isLeaf = false;
                        if (distH <= canopyRadius) {
                           double idealY = centerGround + height + maxBLength + 2.0;
                           double droop = 0.0;
                           if (distH < maxMaxOut) {
                              double innerProg = (maxMaxOut - distH) / maxMaxOut;
                              droop = Math.pow(innerProg, 2.0) * 4.0;
                           } else {
                              double outerProg = (distH - maxMaxOut) / 18.0;
                              droop = Math.pow(outerProg, 2.0) * 15.0;
                           }

                           idealY -= droop;
                           double anglex = Math.atan2(dz2, dx2);
                           double layerWave = Math.sin(distH * 0.3) * 2.0 + Math.cos(anglex * numBranches * 2.0) * 1.5;
                           idealY += layerWave;
                           double dyLeaf = y - idealY;
                           double thickness = 3.5;
                           if (dyLeaf >= -thickness && dyLeaf <= 1.0) {
                              double noise = Math.sin(gx * 0.4) * Math.cos(gz * 0.4) * Math.sin(y * 0.5);
                              if (noise > -0.2) {
                                 isLeaf = true;
                              }
                           }

                           double edgeProg = distH / canopyRadius;
                           if (edgeProg > 0.5) {
                              double idealY2 = idealY - 4.0 - Math.sin(distH * 0.4) * 1.5;
                              double dyLeaf2 = y - idealY2;
                              if (!isLeaf && dyLeaf2 >= -2.0 && dyLeaf2 <= 0.0) {
                                 double noise2 = Math.sin(gx * 0.5 + 10.0) * Math.cos(gz * 0.5 - 10.0) * Math.sin(y * 0.6);
                                 if (noise2 > 0.0) {
                                    isLeaf = true;
                                 }
                              }
                           }
                        }

                        boolean inBranch = false;

                        for (int ix = 0; ix < numBranches; ix++) {
                           double theta = branchThetas[ix];
                           double branchStartX = centerX + Math.cos(theta) * topRadius * 0.7;
                           double branchStartZ = centerZ + Math.sin(theta) * topRadius * 0.7;
                           double branchStartY = centerGround + height - 1.0;
                           int bLength = branchLengths[ix];
                           double maxOut = branchMaxOuts[ix];
                           int s = y - (int)Math.round(branchStartY);
                           if (!inBranch && s >= -15 && s <= bLength) {
                              double prog = (double)s / bLength;
                              if (prog < 0.0) {
                                 prog = 0.0;
                              }

                              double horizontalOffset = Math.pow(prog, 1.6) * maxOut;
                              double branchX = branchStartX + Math.cos(theta) * horizontalOffset + Math.sin(prog * 5.0) * 1.5;
                              double branchZ = branchStartZ + Math.sin(theta) * horizontalOffset + Math.cos(prog * 5.0) * 1.5;
                              double branchRadius = 4.5 * (1.0 - prog * 0.72);
                              if (branchRadius < 1.2) {
                                 branchRadius = 1.2;
                              }

                              double dx3 = gx - branchX;
                              double dz3 = gz - branchZ;
                              if (dx3 * dx3 + dz3 * dz3 <= branchRadius * branchRadius) {
                                 inBranch = true;
                              }
                           }
                        }

                        if (inBranch) {
                           double anglexx = Math.atan2(dz2, dx2);
                           double spotValx = Math.sin(anglexx * 3.0 + y * 0.07) * Math.cos(anglexx * 2.0 - y * 0.04) + Math.sin(y * 0.12) * 0.35;
                           if (spotValx > 0.32) {
                              return Blocks.DARK_PRISMARINE.defaultBlockState();
                           }

                           double hyphaeVal = Math.sin(anglexx * 4.0 - y * 0.08) * Math.cos(anglexx * 2.5 + y * 0.06) + Math.sin(y * 0.04) * 0.45;
                           if (!(hyphaeVal > -0.15) && !(spotValx > 0.12)) {
                              return Blocks.MUD.defaultBlockState();
                           }

                           return Blocks.WARPED_HYPHAE.defaultBlockState();
                        }

                        if (isLeaf) {
                           return Blocks.WARPED_WART_BLOCK.defaultBlockState();
                        }
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   private static double unstableGen$getMountainHeight(int gx, int gz) {
      if (gz < 12600200) {
         return 0.0;
      } else {
         int cellX = Math.floorDiv(gx, 110);
         int cellZ = Math.floorDiv(gz - 12600200, 110);
         double maxHeight = 0.0;

         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               int cx = cellX + dx;
               int cz = cellZ + dz;
               if (cz >= 0) {
                  long cHash = cx * 42398471L ^ cz * 91873111L ^ 8888L;
                  Random cr = new Random(cHash);
                  if (cr.nextDouble() < 0.8) {
                     double centerX = cx * 110 + 10 + cr.nextInt(90);
                     double centerZ = 12600200 + cz * 110 + 10 + cr.nextInt(90);
                     double centerGround = unstableGen$getRavengerHeight((int)centerX, (int)centerZ);
                     double butteHeight = 120.0 + cr.nextDouble() * 100.0;
                     if (centerZ >= 1.26007E7 && centerZ <= 1.26009E7) {
                        double targetRoofY = 265.0;
                        double roofBase = targetRoofY + Math.sin(centerX * 0.06) * Math.cos(centerZ * 0.06) * 10.0 + Math.cos(centerX * 0.03) * 6.0;
                        butteHeight = roofBase - centerGround + 3.0;
                     }

                     double baseRadius = 24.0 + cr.nextDouble() * 32.0;
                     double shiftX = cr.nextDouble() * 5.0 - 2.5;
                     double shiftZ = cr.nextDouble() * 5.0 - 2.5;
                     double phase = cr.nextDouble() * Math.PI * 2.0;
                     double peakY = centerGround + butteHeight;
                     double dxDist = gx - centerX;
                     double dzDist = gz - centerZ;
                     double baseDist = Math.sqrt(dxDist * dxDist + dzDist * dzDist);
                     if (!(baseDist > baseRadius * 1.8 + 8.0)) {
                        for (int y = (int)Math.round(peakY); y >= (int)Math.round(centerGround); y--) {
                           double progress = (y - centerGround) / butteHeight;
                           double curCenterX = centerX + Math.sin(progress * Math.PI + phase) * shiftX * 6.0;
                           double curCenterZ = centerZ + Math.cos(progress * Math.PI + phase) * shiftZ * 6.0;
                           double taper = 1.0 - progress;
                           double bulge = 1.0 + 0.22 * Math.sin(progress * 3.5 * Math.PI) + 0.08 * Math.sin(progress * 10.0 * Math.PI);
                           if (progress > 0.85) {
                              double peakTaper = (1.0 - progress) / 0.15;
                              taper *= Math.sqrt(peakTaper);
                           }

                           double angle = Math.atan2(gz - curCenterZ, gx - curCenterX);
                           double radiusMod = 1.0 + 0.35 * Math.sin(angle * 3.0 + phase) + 0.15 * Math.cos(angle * 7.0 - phase);
                           double radius = baseRadius * taper * bulge * radiusMod;
                           double borderNoise = Math.sin(angle * 5.0) * 1.5 + Math.cos(angle * 12.0) * 0.6;
                           double cdx = gx - curCenterX;
                           double cdz = gz - curCenterZ;
                           double dist = Math.sqrt(cdx * cdx + cdz * cdz) + borderNoise;
                           if (dist <= radius) {
                              if (y > maxHeight) {
                                 maxHeight = y;
                              }
                              break;
                           }
                        }
                     }
                  }
               }
            }
         }

         return maxHeight;
      }
   }

   private static BlockState unstableGen$getMountainBlock(int gx, int y, int gz) {
      double bandNoise = Math.sin(gx * 0.05) * Math.cos(gz * 0.05) * 1.5;
      int stratifiedY = (int)Math.round(y + bandNoise);
      int layer = Math.floorMod(stratifiedY, 20);
      switch (layer) {
         case 0:
         case 1:
         case 2:
            return Blocks.ORANGE_TERRACOTTA.defaultBlockState();
         case 3:
            return Blocks.TERRACOTTA.defaultBlockState();
         case 4:
         case 5:
            return Blocks.YELLOW_TERRACOTTA.defaultBlockState();
         case 6:
            return Blocks.WHITE_TERRACOTTA.defaultBlockState();
         case 7:
         case 8:
         case 9:
            return Blocks.RED_TERRACOTTA.defaultBlockState();
         case 10:
            return Blocks.BROWN_TERRACOTTA.defaultBlockState();
         case 11:
         case 12:
         case 13:
         case 14:
            return Blocks.RED_SANDSTONE.defaultBlockState();
         case 15:
         case 16:
            return Blocks.ORANGE_TERRACOTTA.defaultBlockState();
         default:
            return Blocks.TERRACOTTA.defaultBlockState();
      }
   }
}
