package dev.authoritysmp.gen.ug;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.JigsawReplacementProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public final class SpokelandsBridgesTerrain {
   private SpokelandsBridgesTerrain() {
   }

   private static int hash(int x, int z, long seed) {
      long h = seed ^ x * -7046029254386353131L;
      h ^= z * 7809847782465536322L;
      h = (h ^ h >>> 30) * -4658895280553007687L;
      h = (h ^ h >>> 27) * -7723592293110705685L;
      return (int)(h ^ h >>> 31);
   }

   private static double fade(double t) {
      return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
   }

   private static double grad2D(int hash, double x, double z) {
      int h = hash & 7;
      double u = h < 4 ? x : z;
      double v = h < 4 ? z : x;
      return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
   }

   public static double noise2D(double x, double z, long seed) {
      int xi = (int)Math.floor(x);
      int zi = (int)Math.floor(z);
      double xf = x - xi;
      double zf = z - zi;
      double u = fade(xf);
      double v = fade(zf);
      double n00 = grad2D(hash(xi, zi, seed), xf, zf);
      double n10 = grad2D(hash(xi + 1, zi, seed), xf - 1.0, zf);
      double n01 = grad2D(hash(xi, zi + 1, seed), xf, zf - 1.0);
      double n11 = grad2D(hash(xi + 1, zi + 1, seed), xf - 1.0, zf - 1.0);
      double x1 = Mth.lerp(u, n00, n10);
      double x2 = Mth.lerp(u, n01, n11);
      return Mth.lerp(v, x1, x2);
   }

   public static void generateHouses(WorldGenLevel world, ChunkAccess chunk) {
      int chunkX = chunk.getPos().x();
      int chunkZ = chunk.getPos().z();
      int[][] slots = new int[][]{{2, 2}, {9, 2}, {2, 9}, {9, 9}};
      boolean[] hasHouse = new boolean[slots.length];

      for (int i = 0; i < slots.length; i++) {
         int localX = slots[i][0];
         int localZ = slots[i][1];
         int startX = chunk.getPos().getMinBlockX() + localX;
         int startZ = chunk.getPos().getMinBlockZ() + localZ;
         double cellSize = 80.0;
         SpokelandsBridgesTerrain.VoronoiResult v = getVoronoi(startX, startZ, cellSize, 999L);
         double pDx = startX - v.cx;
         double pDz = startZ - v.cz;
         if (pDx * pDx + pDz * pDz >= 196.0) {
            int slotHash = hash(chunkX, chunkZ, 888L + i * 555L);
            int floorY = getFloorY(startX, startZ);
            BlockPos placementPos = new BlockPos(startX, floorY + 1, startZ);
            ServerLevel serverWorld = world.getLevel();
            StructureTemplateManager templateManager = serverWorld.getStructureManager();
            String[] templates = new String[]{
               "village/plains/houses/plains_small_house_1",
               "village/plains/houses/plains_small_house_3",
               "village/plains/houses/plains_hut_1",
               "village/plains/houses/plains_hut_2",
               "village/plains/houses/plains_tool_smith_1",
               "village/plains/houses/plains_fletcher_house_1"
            };
            int templateIdx = Math.abs(slotHash) % templates.length;
            String templatePath = templates[templateIdx];
            Optional<StructureTemplate> templateOpt = templateManager.get(Identifier.fromNamespaceAndPath("minecraft", templatePath));
            if (templateOpt.isPresent()) {
               StructureTemplate template = templateOpt.get();
               Rotation rot = Rotation.getRandom(world.getRandom());
               StructurePlaceSettings placementData = new StructurePlaceSettings()
                  .setMirror(Mirror.NONE)
                  .setRotation(rot)
                  .setIgnoreEntities(true)
                  .setKnownShape(true);
               placementData.addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
               placementData.addProcessor(JigsawReplacementProcessor.INSTANCE);
               template.placeInWorld(world, placementPos, placementPos, placementData, world.getRandom(), 2);
               hasHouse[i] = true;
               Vec3i size = template.getSize();
               int w = size.getX();
               int hBox = size.getY();
               int d = size.getZ();
               MutableBlockPos mutablePos = new MutableBlockPos();

               for (int dx = -2; dx <= w + 2; dx++) {
                  for (int dz = -2; dz <= d + 2; dz++) {
                     int targetX = startX + dx;
                     int targetZ = startZ + dz;
                     int localGroundY = getFloorY(targetX, targetZ);
                     if (dx >= 0 && dx < w && dz >= 0 && dz < d) {
                        for (int yOffset = floorY; yOffset > localGroundY; yOffset--) {
                           mutablePos.set(targetX, yOffset, targetZ);
                           world.setBlock(mutablePos, Blocks.COBBLESTONE.defaultBlockState(), 3);
                        }
                     }

                     for (int dy = -2; dy <= hBox + 2; dy++) {
                        int targetY = floorY + 1 + dy;
                        mutablePos.set(targetX, targetY, targetZ);
                        BlockState state = world.getBlockState(mutablePos);
                        if (state.is(Blocks.JIGSAW) || state.is(Blocks.STRUCTURE_BLOCK)) {
                           world.setBlock(mutablePos, Blocks.AIR.defaultBlockState(), 3);
                        }
                     }
                  }
               }
            }
         }
      }

      new MutableBlockPos();

      for (int lx = 0; lx < 16; lx++) {
         for (int lz = 0; lz < 16; lz++) {
            int gx = chunk.getPos().getMinBlockX() + lx;
            int gz = chunk.getPos().getMinBlockZ() + lz;
            boolean occupied = false;
            if (hasHouse[0] && lx >= 2 && lx <= 8 && lz >= 2 && lz <= 8) {
               occupied = true;
            }

            if (hasHouse[1] && lx >= 9 && lx <= 15 && lz >= 2 && lz <= 8) {
               occupied = true;
            }

            if (hasHouse[2] && lx >= 2 && lx <= 8 && lz >= 9 && lz <= 15) {
               occupied = true;
            }

            if (hasHouse[3] && lx >= 9 && lx <= 15 && lz >= 9 && lz <= 15) {
               occupied = true;
            }

            if (!occupied) {
               int dripHash = hash(gx, gz, 9999L);
               if (Math.abs(dripHash) % 100 < 15) {
                  int localGroundY = getFloorY(gx, gz);
                  int dripHeight = 1 + Math.abs(dripHash / 100) % 7;
                  BlockPos spawnPos = new BlockPos(gx, localGroundY + 1, gz);
                  boolean canPlace = true;

                  for (int dyx = 0; dyx < dripHeight; dyx++) {
                     if (!world.getBlockState(spawnPos.above(dyx)).isAir()) {
                        canPlace = false;
                        break;
                     }
                  }

                  if (canPlace) {
                     placeStalagmite(world, spawnPos, dripHeight);
                  }
               }
            }
         }
      }
   }

   private static void placeStalagmite(WorldGenLevel world, BlockPos pos, int height) {
      for (int i = 0; i < height; i++) {
         BlockPos currentPos = pos.above(i);
         BlockState state = (BlockState)Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.VERTICAL_DIRECTION, Direction.UP);
         SpeleothemThickness thickness;
         if (i == height - 1) {
            thickness = SpeleothemThickness.TIP;
         } else if (i == height - 2) {
            thickness = SpeleothemThickness.FRUSTUM;
         } else if (i == 0) {
            thickness = SpeleothemThickness.BASE;
         } else {
            thickness = SpeleothemThickness.MIDDLE;
         }

         state = (BlockState)state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.SPELEOTHEM_THICKNESS, thickness);
         world.setBlock(currentPos, state, 3);
      }
   }

   public static int getFloorY(int gx, int gz) {
      double smoothBulge = noise2D(gx * 0.025, gz * 0.025, 11111L) * 5.0;
      double stepNoise = noise2D(gx * 0.05, gz * 0.05, 22222L);
      int step = (int)Math.floor(stepNoise * 2.5) * 3;
      return -50 + (int)Math.round(smoothBulge) + step;
   }

   public static SpokelandsBridgesTerrain.VoronoiResult getVoronoi(double x, double z, double cellSize, long seed) {
      double cellX = x / cellSize;
      double cellZ = z / cellSize;
      int xi = (int)Math.floor(cellX);
      int zi = (int)Math.floor(cellZ);
      double d1 = Double.MAX_VALUE;
      int hash1 = 0;
      double cxBest = 0.0;
      double czBest = 0.0;

      for (int xOffset = -1; xOffset <= 1; xOffset++) {
         for (int zOffset = -1; zOffset <= 1; zOffset++) {
            int cx = xi + xOffset;
            int cz = zi + zOffset;
            int h = hash(cx, cz, seed);
            double rx = Math.abs(h) % 1000 / 1000.0;
            double rz = Math.abs(hash(cx, cz, seed ^ 74565L)) % 1000 / 1000.0;
            double centerRealX = (cx + rx) * cellSize;
            double centerRealZ = (cz + rz) * cellSize;
            double dx = centerRealX - x;
            double dz = centerRealZ - z;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist < d1) {
               d1 = dist;
               hash1 = h;
               cxBest = centerRealX;
               czBest = centerRealZ;
            }
         }
      }

      SpokelandsBridgesTerrain.VoronoiResult result = new SpokelandsBridgesTerrain.VoronoiResult();
      result.d1 = d1;
      result.closestHash = hash1;
      result.cx = cxBest;
      result.cz = czBest;
      return result;
   }

   private static boolean isInsideRoundedRect(double gx, double gz, double cx, double cz, double width, double depth, double cornerRadius) {
      double blockCenterX = Math.floor(gx) + 0.5;
      double blockCenterZ = Math.floor(gz) + 0.5;
      double dx = Math.abs(blockCenterX - cx);
      double dz = Math.abs(blockCenterZ - cz);
      if (!(dx >= width) && !(dz >= depth)) {
         double innerW = Math.max(0.0, width - cornerRadius);
         double innerD = Math.max(0.0, depth - cornerRadius);
         if (dx > innerW && dz > innerD) {
            double cdx = dx - innerW;
            double cdz = dz - innerD;
            return cdx * cdx + cdz * cdz <= cornerRadius * cornerRadius;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   private static double getPillarHeight(int seedHash) {
      return Math.abs(seedHash) % 100 < 35 ? 120.0 : 80.0 + Math.abs(seedHash / 10) % 25;
   }

   private static SpokelandsBridgesTerrain.PillarCheck checkPillar(double gx, double y, double gz, SpokelandsBridgesTerrain.VoronoiResult v, int floorY) {
      SpokelandsBridgesTerrain.PillarCheck result = new SpokelandsBridgesTerrain.PillarCheck();
      result.inPillar = false;
      result.topHeight = -9999.0;
      int seedHash = v.closestHash;
      double cx = Math.floor(v.cx) + 0.5;
      double cz = Math.floor(v.cz) + 0.5;
      double mainHeight = getPillarHeight(seedHash);
      double coreWidth = 5.0 + Math.abs(hash(seedHash, 1, 111L)) % 3;
      double coreDepth = 5.0 + Math.abs(hash(seedHash, 2, 222L)) % 3;
      double coreCorner = Math.min(coreWidth, coreDepth) * 0.6;
      if (y > mainHeight - 15.0) {
         double bulgeProgress = (y - (mainHeight - 15.0)) / 15.0;
         coreWidth += bulgeProgress * 3.5;
         coreDepth += bulgeProgress * 3.5;
         coreCorner = Math.min(coreWidth, coreDepth);
      }

      if (isInsideRoundedRect(gx, gz, cx, cz, coreWidth, coreDepth, coreCorner) && y >= floorY && y <= mainHeight) {
         result.inPillar = true;
         result.topHeight = Math.max(result.topHeight, mainHeight);
      }

      int numBundles = 50 + Math.abs(seedHash) % 30;

      for (int b = 0; b < numBundles; b++) {
         int bHash = hash(seedHash, b, 333L);
         double angle = Math.abs(bHash) % 360 / 360.0 * Math.PI * 2.0;
         double dist = Math.max(coreWidth, coreDepth) * 0.5 + Math.abs(hash(bHash, 1, 444L)) % 3;
         double bCX = Math.floor(cx + Math.cos(angle) * dist) + 0.5;
         double bCZ = Math.floor(cz + Math.sin(angle) * dist) + 0.5;
         double bWidth = 2.5 + Math.abs(hash(bHash, 2, 555L)) % 4;
         double bDepth = 2.5 + Math.abs(hash(bHash, 3, 666L)) % 4;
         double bCorner = Math.min(bWidth, bDepth) * 0.5;
         double bBot = floorY;
         if (Math.abs(hash(bHash, 4, 777L)) % 100 < 80) {
            bBot = floorY + 10 + Math.abs(hash(bHash, 5, 888L)) % 150;
         }

         double bTop = bBot + 5.0 + Math.abs(hash(bHash, 6, 999L)) % 30;
         if (bTop > mainHeight - 2.0) {
            bTop = mainHeight - 2.0;
         }

         if (y >= bBot && y <= bTop) {
            double currentW = bWidth;
            double currentD = bDepth;
            double drop = y - bBot;
            if (drop < 5.0) {
               double shrink = (5.0 - drop) * 0.7;
               currentW = Math.max(0.5, bWidth - shrink);
               currentD = Math.max(0.5, bDepth - shrink);
               bCorner = Math.min(currentW, currentD) * 0.5;
            }

            if (isInsideRoundedRect(gx, gz, bCX, bCZ, currentW, currentD, bCorner)) {
               result.inPillar = true;
               result.topHeight = Math.max(result.topHeight, bTop);
            }
         }
      }

      return result;
   }

   private static SpokelandsBridgesTerrain.BridgeResult getBridge(double gx, double gz, double cellSize, long seed) {
      SpokelandsBridgesTerrain.BridgeResult result = new SpokelandsBridgesTerrain.BridgeResult();
      result.onBridge = false;
      result.distToEdge = Double.MAX_VALUE;
      double cellX = gx / cellSize;
      double cellZ = gz / cellSize;
      int xi = (int)Math.floor(cellX);
      int zi = (int)Math.floor(cellZ);
      double[] cx = new double[9];
      double[] cz = new double[9];
      int[] ch = new int[9];
      int[] cXi = new int[9];
      int[] cZi = new int[9];
      int count = 0;

      for (int xOffset = -1; xOffset <= 1; xOffset++) {
         for (int zOffset = -1; zOffset <= 1; zOffset++) {
            int cxInt = xi + xOffset;
            int czInt = zi + zOffset;
            int h = hash(cxInt, czInt, seed);
            double rx = Math.abs(h) % 1000 / 1000.0;
            double rz = Math.abs(hash(cxInt, czInt, seed ^ 74565L)) % 1000 / 1000.0;
            cx[count] = (cxInt + rx) * cellSize;
            cz[count] = (czInt + rz) * cellSize;
            ch[count] = h;
            cXi[count] = cxInt;
            cZi[count] = czInt;
            count++;
         }
      }

      double bridgeWidth = 4.0;

      for (int i = 0; i < count; i++) {
         for (int j = i + 1; j < count; j++) {
            int dxGrid = Math.abs(cXi[i] - cXi[j]);
            int dzGrid = Math.abs(cZi[i] - cZi[j]);
            if (dxGrid + dzGrid == 1) {
               double dx = cx[j] - cx[i];
               double dz = cz[j] - cz[i];
               double lengthSq = dx * dx + dz * dz;
               double length = Math.sqrt(lengthSq);
               double h1 = getPillarHeight(ch[i]);
               double h2 = getPillarHeight(ch[j]);
               double R = 8.0;
               double effectiveLength = length - 2.0 * R;
               if (!(effectiveLength <= 4.0)) {
                  double dh = Math.abs(h1 - h2);
                  if (!(1.5 * dh > effectiveLength * 0.8)) {
                     double perpX = -dz / length;
                     double perpZ = dx / length;
                     double t = ((gx - cx[i]) * dx + (gz - cz[i]) * dz) / lengthSq;
                     t = Math.max(0.0, Math.min(1.0, t));
                     double bendAmt = Math.sin(t * Math.PI) * 4.0;
                     double projX = cx[i] + t * dx - perpX * bendAmt;
                     double projZ = cz[i] + t * dz - perpZ * bendAmt;
                     double distToLine = Math.sqrt((gx - projX) * (gx - projX) + (gz - projZ) * (gz - projZ));
                     if (distToLine < bridgeWidth) {
                        result.onBridge = true;
                        if (distToLine < result.distToEdge) {
                           result.distToEdge = distToLine;
                           double distFromStart = t * length;
                           double effT = 0.0;
                           if (distFromStart > R) {
                              effT = (distFromStart - R) / effectiveLength;
                              effT = Math.max(0.0, Math.min(1.0, effT));
                           }

                           double smoothT = effT * effT * (3.0 - 2.0 * effT);
                           double maxSafeSag = (effectiveLength - 1.5 * dh) / 3.15;
                           double actualSag = Math.min(10.0, Math.max(0.0, maxSafeSag));
                           double sag = Math.sin(effT * Math.PI) * actualSag;
                           double interpHeight = h1 + smoothT * (h2 - h1) - sag;
                           result.bridgeYTop = (int)Math.round(interpHeight);
                        }
                     }
                  }
               }
            }
         }
      }

      return result;
   }

   public static void generateBlock(ChunkAccess chunk, MutableBlockPos pos, int gx, int y, int gz, int botY, int topY) {
      int floorY = getFloorY(gx, gz);
      if (y < floorY) {
         chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
      } else if (y == floorY) {
         chunk.setBlockState(pos, Blocks.STONE.defaultBlockState(), 0);
      } else {
         double cellSize = 45.0;
         SpokelandsBridgesTerrain.VoronoiResult v = getVoronoi(gx, gz, cellSize, 999L);
         SpokelandsBridgesTerrain.PillarCheck current = checkPillar(gx, y, gz, v, floorY);
         if (current.inPillar) {
            SpokelandsBridgesTerrain.PillarCheck above = checkPillar(gx, y + 1, gz, v, floorY);
            if (!above.inPillar) {
               chunk.setBlockState(pos, Blocks.MOSS_BLOCK.defaultBlockState(), 0);
            } else {
               int mossDrip = 1;
               if (Math.abs(hash(gx, gz, 111L)) % 100 < 60) {
                  mossDrip += Math.abs(hash(gx, gz, 222L)) % 4;
               }

               int strippedDrip = mossDrip;
               if (Math.abs(hash(gx, gz, 333L)) % 100 < 70) {
                  strippedDrip = mossDrip + Math.abs(hash(gx, gz, 444L)) % 6;
               }

               double distFromTop = current.topHeight - y;
               if (distFromTop < mossDrip) {
                  chunk.setBlockState(pos, Blocks.MOSS_BLOCK.defaultBlockState(), 0);
               } else if (distFromTop < strippedDrip) {
                  chunk.setBlockState(pos, Blocks.STRIPPED_JUNGLE_WOOD.defaultBlockState(), 0);
               } else if (Math.abs(hash(gx, gz, 555L + (long)(y / 4.0))) % 100 < 15) {
                  chunk.setBlockState(pos, Blocks.STRIPPED_JUNGLE_WOOD.defaultBlockState(), 0);
               } else {
                  chunk.setBlockState(pos, Blocks.JUNGLE_PLANKS.defaultBlockState(), 0);
               }
            }
         } else {
            SpokelandsBridgesTerrain.BridgeResult bridge = getBridge(gx, gz, cellSize, 999L);
            if (bridge.onBridge && y >= bridge.bridgeYTop - 1 && y <= bridge.bridgeYTop) {
               if (y == bridge.bridgeYTop) {
                  chunk.setBlockState(pos, Blocks.SPRUCE_PLANKS.defaultBlockState(), 0);
               } else if (y == bridge.bridgeYTop - 1 && bridge.distToEdge <= 2.5) {
                  chunk.setBlockState(pos, Blocks.SPRUCE_PLANKS.defaultBlockState(), 0);
               }
            } else {
               chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), 0);
            }
         }
      }
   }

   public static class BridgeResult {
      public boolean onBridge;
      public int bridgeYTop;
      public double distToEdge;
   }

   public static class PillarCheck {
      public boolean inPillar;
      public double topHeight;
   }

   public static class VoronoiResult {
      public double d1;
      public int closestHash;
      public double cx;
      public double cz;
   }
}
