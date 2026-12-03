package dev.authoritysmp.gen.ug;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.DensityFunction.SimpleFunction;

public record FurtherlandsFunction() implements SimpleFunction {
   public static final MapCodec<FurtherlandsFunction> AXIS_VALUE_CODEC = MapCodec.unit(new FurtherlandsFunction());
   public static final KeyDispatchDataCodec<FurtherlandsFunction> CODEC_HOLDER = KeyDispatchDataCodec.of(AXIS_VALUE_CODEC);

   public double compute(FunctionContext pos) {
      int x = pos.blockX();
      int y = pos.blockY();
      int z = pos.blockZ();
      if (z > -17550000) {
         return 0.0;
      } else {
         double floorDensity = (65.0 - y) * 100000.0;
         double stepHash = Math.sin(x * 0.08) + Math.cos(z * 0.08) + Math.sin((x + z) * 0.05);
         if (stepHash > 1.5) {
            floorDensity += 100000.0;
         } else if (stepHash > 0.5) {
            floorDensity += 50000.0;
         }

         if (y < 60) {
            return 100000.0;
         } else {
            int cellWidth = 22;
            int cellX = Math.floorDiv(x, cellWidth);
            int cellZ = Math.floorDiv(z, cellWidth);
            double maxNoise = -10.0;
            double globalWarp = Math.sin(x * 0.12) + Math.cos(z * 0.14) + Math.sin((x + z) * 0.05);

            for (int cx = -1; cx <= 1; cx++) {
               for (int cz = -1; cz <= 1; cz++) {
                  int nX = cellX + cx;
                  int nZ = cellZ + cz;
                  long cellSeed = nX * 341873128712L ^ nZ * 132897987541L;
                  cellSeed = cellSeed * cellSeed * 682348342L + cellSeed * 11L;
                  long terrainSeed = cellSeed ^ 512398L;
                  int targetX = nX * cellWidth + Math.abs((int)(cellSeed % (cellWidth - 4))) + 2;
                  int targetZ = nZ * cellWidth + Math.abs((int)((cellSeed >> 16) % (cellWidth - 4))) + 2;
                  double distance = Math.sqrt((x - targetX) * (x - targetX) + (z - targetZ) * (z - targetZ));
                  double targetHash = Math.abs(terrainSeed % 10000L / 10000.0);
                  double steepness = 0.35 + targetHash * 0.25;
                  double bulk = 3.5 + targetHash * 2.0;
                  double noise = bulk - distance * steepness + globalWarp * 0.7;
                  if (noise > maxNoise) {
                     maxNoise = noise;
                  }
               }
            }

            double threshold = 0.0 + (Math.max((double)y, 65.0) - 65.0) / 25.0;
            if (maxNoise > threshold) {
               return 100000.0;
            } else {
               return floorDensity < 0.0 ? -100000.0 : floorDensity;
            }
         }
      }
   }

   public KeyDispatchDataCodec<? extends DensityFunction> codec() {
      return CODEC_HOLDER;
   }

   public double minValue() {
      return -10000.0;
   }

   public double maxValue() {
      return 10000.0;
   }
}
