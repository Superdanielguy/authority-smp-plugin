package net.unstablegeneration;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.ContextProvider;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.DensityFunction.Visitor;

public record CherryFarlandsFunction(DensityFunction input) implements DensityFunction {
   public static final MapCodec<CherryFarlandsFunction> CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").forGetter(CherryFarlandsFunction::input))
         .apply(instance, CherryFarlandsFunction::new)
   );
   public static final KeyDispatchDataCodec<CherryFarlandsFunction> CODEC_HOLDER = KeyDispatchDataCodec.of(CODEC);

   public double compute(FunctionContext pos) {
      int x = pos.blockX();
      int y = pos.blockY();
      int z = pos.blockZ();
      if (x >= 12575000 && x < 12580000) {
         return this.getSpikesDensity(x, y, z);
      } else if (x >= 12600000 && x < 12630000) {
         double height = this.getCherryHeight(x, z);
         return (height - y) * 2.0;
      } else if (x >= 12630000 && x < 12640000) {
         return this.getGrasshillsDensity(x, y, z);
      } else if (x >= 12640000 && x < 12642000) {
         return this.getSandhillsDensity(x, y, z);
      } else if (x >= 12642000 && x < 12645000) {
         return this.input.compute(pos);
      } else if (x >= 12645000 && x < 12650000) {
         return this.getGrasschunksDensity(pos, x, y, z);
      } else if (x >= 12650000 && x < 12800000) {
         return this.getChunklandsDensity(x, y, z);
      } else if (x >= 12800000 && x < 12802100) {
         return this.getDecayFarlandsDensity(x, y, z);
      } else {
         return x >= 12802100 ? -2000.0 : this.input.compute(pos);
      }
   }

   private static long chunkHash(int cx, int cz) {
      long h = cx * 2654435761L ^ cz * 2246822519L;
      h ^= h >>> 17;
      h *= -4658895280553007687L;
      h ^= h >>> 31;
      h *= -7723592293110705685L;
      return h ^ h >>> 33;
   }

   private static double getChunkPillarTop(int cx, int cz) {
      long h = chunkHash(cx, cz);
      double t = (h & 2147483647L) / 2.147483647E9;
      return 200.0 + t * 30.0;
   }

   private double getChunklandsDensity(int x, int y, int z) {
      int cx = Math.floorDiv(x, 16);
      int cz = Math.floorDiv(z, 16);
      double pillarTop = getChunkPillarTop(cx, cz);
      long h = chunkHash(cx, cz);
      double rand1 = (h & 65535L) / 65535.0;
      double rand2 = (h >> 16 & 65535L) / 65535.0;
      double rand3 = (h >> 32 & 65535L) / 65535.0;
      double rand4 = (h >> 48 & 65535L) / 65535.0;
      double f1 = 0.04 + rand1 * 0.06;
      double a1 = 4.0 + rand2 * 15.0;
      double f2 = 0.15 + rand3 * 0.1;
      double a2 = 1.0 + rand4 * 5.0;
      double px1 = rand2 * 100.0;
      double pz1 = rand3 * 100.0;
      double px2 = rand4 * 100.0;
      double pz2 = rand1 * 100.0;
      double noise = a1 * Math.sin((x + px1) * f1) * Math.cos((z + pz1) * f1) + a2 * Math.sin((x + px2) * f2) * Math.cos((z + pz2) * f2);
      int archetype = (int)(rand1 * 5.0);
      switch (archetype) {
         case 0:
            noise *= 0.3;
            break;
         case 1:
            noise *= 2.5;
            noise += 5.0;
            break;
         case 2:
            noise = -Math.abs(noise) * 2.0;
            break;
         case 3:
            noise *= 1.2;
            break;
         case 4:
            double f3 = 0.4 + rand1 * 0.2;
            double a3 = 3.0 + rand2 * 3.0;
            noise += a3 * Math.sin((x + px1) * f3) * Math.cos((z + pz1) * f3);
      }

      return (pillarTop + noise - y) * 2.0;
   }

   private double getCherryHeight(int x, int z) {
      double warp1X = Math.sin(z * 0.07) * 9.0 + Math.cos(z * 0.031) * 5.0;
      double warp1Z = Math.cos(x * 0.07) * 9.0 + Math.sin(x * 0.031) * 5.0;
      double warp2X = Math.sin((z + warp1Z) * 0.19) * 4.5;
      double warp2Z = Math.cos((x + warp1X) * 0.19) * 4.5;
      double dx = x + warp1X + warp2X;
      double dz = z + warp1Z + warp2Z;
      double platformSize = 5.0;
      double cellX = Math.floor(dx / platformSize) * platformSize;
      double cellZ = Math.floor(dz / platformSize) * platformSize;
      double nx = cellX * 0.018;
      double nz = cellZ * 0.018;
      double e = 1.0 * Math.sin(nx * 1.0) * Math.cos(nz * 1.0)
         + 0.6 * Math.sin(nx * 2.3 + 1.7) * Math.cos(nz * 2.3 + 1.7)
         + 0.35 * Math.sin(nx * 5.1 + 0.9) * Math.cos(nz * 5.1 + 0.9)
         + 0.2 * Math.sin(nx * 9.7 + 2.3) * Math.cos(nz * 9.7 + 2.3);
      e /= 2.15;
      double height = 82.0 + e * 45.0;
      double progress = Math.max(0.0, Math.min(1.0, (x - 12600000) / 100000.0));
      height += progress * 130.0;
      int stepSize = 6;
      return Math.floor(height / stepSize) * stepSize;
   }

   private double getGrasshillsDensity(int x, int y, int z) {
      double hills = Math.abs(Math.sin(x * 0.08) * Math.cos(z * 0.08)) * 80.0 + Math.abs(Math.sin(x * 0.15 + 2.0) * Math.cos(z * 0.15 + 1.0)) * 40.0;
      double height = 65.0 + hills;
      return (height - y) * 2.0;
   }

   private double getSandhillsDensity(int x, int y, int z) {
      double hills = Math.abs(Math.sin(x * 0.06) * Math.cos(z * 0.06)) * 70.0 + Math.abs(Math.sin(x * 0.12 + 1.5) * Math.cos(z * 0.12 + 0.5)) * 30.0;
      double height = 65.0 + hills;
      return (height - y) * 2.0;
   }

   private double getGrasschunksDensity(FunctionContext pos, int x, int y, int z) {
      double density = this.input.compute(pos);
      int cx = Math.floorDiv(x, 16);
      int cz = Math.floorDiv(z, 16);
      int lx = x - cx * 16;
      int lz = z - cz * 16;
      long h = chunkHash(cx, cz);
      double r1 = (h & 65535L) / 65535.0;
      double r2 = (h >> 16 & 65535L) / 65535.0;
      int gapX = 4 + (int)(r1 * 3.0);
      int gapZ = 4 + (int)(r2 * 3.0);
      if (r1 > 0.5 && lx >= 16 - gapX) {
         return -2000.0;
      } else {
         return r2 > 0.5 && lz >= 16 - gapZ ? -2000.0 : density;
      }
   }

   private double getSpikesDensity(int x, int y, int z) {
      double floorNoise = Math.sin(x * 0.05) * Math.cos(z * 0.05) * 2.0;
      double floorHeight = 64.0 + floorNoise;
      double spikeNoiseX = Math.sin(x * 0.2);
      double spikeNoiseZ = Math.cos(z * 0.2);
      double spikeIntensity = Math.pow((spikeNoiseX * spikeNoiseZ + 1.0) / 2.0, 15.0);
      double spikeHeight = floorHeight + spikeIntensity * 250.0;
      return (spikeHeight - y) * 2.0;
   }

   private double getDecayFarlandsDensity(int x, int y, int z) {
      int chunkX = 799999;
      int chunkZ = Math.floorDiv(z, 16);
      int localZ = z - chunkZ * 16;
      int patternZ = Math.floorMod(chunkZ, 3);
      int repeatedX = 12799984 + (x & 15);
      double terrainNoise = 8.0 * Math.sin(repeatedX * 0.1) * Math.cos(z * 0.1) + 4.0 * Math.sin(repeatedX * 0.3) * Math.cos(z * 0.3);
      double baseHeight = getChunkPillarTop(chunkX, chunkZ);
      if (patternZ == 0) {
         baseHeight += terrainNoise;
      } else if (patternZ == 1) {
         baseHeight += terrainNoise;
      } else if (patternZ == 2) {
         double slopeDrop = (15 - localZ) * 2.5;
         baseHeight = baseHeight - slopeDrop + terrainNoise;
      }

      double density = (baseHeight - y) * 2.0;
      if (x >= 12800000) {
         density -= 2000.0;
      }

      return density;
   }

   private static double blockHash(int x, int y, int z) {
      long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L;
      h ^= h >>> 16;
      h *= 2246822507L;
      h ^= h >>> 13;
      h *= 3266489909L;
      h ^= h >>> 16;
      return (h & 2147483647L) / 2.147483647E9;
   }

   public void fillArray(double[] densities, ContextProvider applier) {
      applier.fillAllDirectly(densities, this);
   }

   public DensityFunction mapAll(Visitor visitor) {
      return visitor.apply(new CherryFarlandsFunction(this.input.mapAll(visitor)));
   }

   public double minValue() {
      return this.input.minValue();
   }

   public double maxValue() {
      return this.input.maxValue() + 1.5;
   }

   public KeyDispatchDataCodec<? extends DensityFunction> codec() {
      return CODEC_HOLDER;
   }
}
