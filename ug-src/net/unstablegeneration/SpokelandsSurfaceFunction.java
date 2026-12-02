package net.unstablegeneration;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.ContextProvider;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.DensityFunction.Visitor;

public record SpokelandsSurfaceFunction(DensityFunction input) implements DensityFunction {
   public static final MapCodec<SpokelandsSurfaceFunction> CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").forGetter(SpokelandsSurfaceFunction::input))
         .apply(instance, SpokelandsSurfaceFunction::new)
   );
   public static final KeyDispatchDataCodec<SpokelandsSurfaceFunction> CODEC_HOLDER = KeyDispatchDataCodec.of(CODEC);

   public double compute(FunctionContext pos) {
      int x = pos.blockX();
      int y = pos.blockY();
      int z = pos.blockZ();
      if (z >= 12552000 && z < 12555000) {
         return this.getFlowerfieldSurface(x, z);
      } else if (z >= 12555000 && z < 12556000) {
         return this.input.compute(pos);
      } else if (z >= 12556000 && z < 12558000) {
         if (z >= 12557800) {
            double blend = (z - 12557800) / 200.0;
            double wartsHeight = getWartsfieldSurfaceHeight(x, z);
            double waveHeight = getWaveylandsEntranceHeight(x, z);
            return wartsHeight * (1.0 - blend) + waveHeight * blend;
         } else {
            return getWartsfieldSurfaceHeight(x, z);
         }
      } else if (z < 12558000 || z >= 12600000) {
         return this.input.compute(pos);
      } else {
         return z < 12558200 ? getWaveylandsEntranceHeight(x, z) : 62.0;
      }
   }

   public static double getFlowerfieldBaseHeight(int x, int z) {
      double bulkyHills1 = Math.sin(x * 0.01) * Math.sin(z * 0.01) * 16.0;
      double bulkyHills2 = Math.cos(x * 0.02) * Math.cos(z * 0.02) * 8.0;
      double mediumHills = Math.sin(x * 0.035 + 1.0) * Math.cos(z * 0.035 + 2.0) * 5.0;
      double smallHills = Math.cos(x * 0.07) * Math.sin(z * 0.07) * 2.0;
      double ridges = Math.sin(x * 0.1) * Math.cos(z * 0.1) * 0.5;
      double baseHeight = 75.0 + bulkyHills1 + bulkyHills2 + mediumHills + smallHills + ridges;
      double blendZ = (z - 12552000) / 200.0;
      if (blendZ < 1.0) {
         blendZ = Math.max(0.0, blendZ);
         baseHeight = 65.0 * (1.0 - blendZ) + baseHeight * blendZ;
      }

      return baseHeight;
   }

   public static double getFlowerfieldSurfaceHeight(int x, int z) {
      double baseHeight = getFlowerfieldBaseHeight(x, z);
      double mountainHeight = 0.0;
      double absX = Math.abs(x);
      if (absX > 150.0) {
         double dist = absX - 220.0;
         double mountainNoise = Math.sin(x * 0.03) * Math.cos(z * 0.03) * 25.0 + Math.cos(x * 0.07) * Math.sin(z * 0.07) * 10.0;
         double shape = Math.exp(-Math.pow(dist / 35.0, 2.0));
         mountainHeight = shape * 110.0 + mountainNoise * shape;
         mountainHeight = Math.max(0.0, mountainHeight);
      }

      return baseHeight + mountainHeight;
   }

   private double getFlowerfieldSurface(int x, int z) {
      return getFlowerfieldSurfaceHeight(x, z);
   }

   public static double getWartsfieldSurfaceHeight(int x, int z) {
      double largeHills = Math.sin(x * 0.01) * Math.sin(z * 0.01) * 20.0;
      double mediumHills = Math.sin(x * 0.03 + 1.0) * Math.cos(z * 0.03 + 2.0) * 10.0;
      double smallHills = Math.cos(x * 0.06) * Math.sin(z * 0.06) * 5.0;
      double ridges = Math.sin(x * 0.1) * Math.cos(z * 0.1) * 2.0;
      double targetHeight = 75.0 + largeHills + mediumHills + smallHills + ridges;
      double blend = (z - 12556000) / 200.0;
      if (blend < 1.0) {
         blend = Math.max(0.0, blend);
         double farlandsEdgeHeight = 100.0;
         targetHeight = farlandsEdgeHeight * (1.0 - blend) + targetHeight * blend;
      }

      return targetHeight;
   }

   public static double getWaveylandsEntranceHeight(int x, int z) {
      double largeHills = Math.sin(x * 0.015) * Math.sin(z * 0.015) * 8.0;
      double mediumHills = Math.sin(x * 0.04) * Math.cos(z * 0.04) * 4.0;
      double smallHills = Math.cos(x * 0.08) * Math.sin(z * 0.08) * 1.5;
      double progress = (z - 12558000) / 200.0;
      double targetHeight;
      if (progress < 1.0) {
         progress = Math.max(0.0, progress);
         double base = 65.0 * (1.0 - progress) + 62.0 * progress;
         double amp = Math.sin(progress * Math.PI);
         targetHeight = base + (largeHills + mediumHills + smallHills) * amp;
      } else {
         targetHeight = 62.0;
      }

      return targetHeight;
   }

   public static boolean isWaveylandsRibbon(int x, int y, int z) {
      if (y >= 60 && y <= 300) {
         double Sy = 32.0;
         double Sz = 48.0;
         double Sx = 48.0;
         double closestY_A = Math.round(y / Sy) * Sy;
         double closestZ_A = Math.round(z / Sz) * Sz;
         double closestX_A = Math.round(x / Sx) * Sx;
         double waveY_EW_A = closestY_A + Math.sin(x * 0.05) * 12.0;
         double waveY_NS_A = closestY_A + Math.sin(z * 0.05) * 12.0;
         boolean inEW_A = Math.abs(z - closestZ_A) <= 7.0 && y == Math.round(waveY_EW_A);
         boolean inNS_A = Math.abs(x - closestX_A) <= 7.0 && y == Math.round(waveY_NS_A);
         boolean inA = inEW_A || inNS_A;
         double closestY_B = Math.round((y - 16) / Sy) * Sy + 16.0;
         double closestZ_B = Math.round((z - 24) / Sz) * Sz + 24.0;
         double closestX_B = Math.round((x - 24) / Sx) * Sx + 24.0;
         double waveY_EW_B = closestY_B + Math.sin(x * 0.05 + Math.PI) * 12.0;
         double waveY_NS_B = closestY_B + Math.sin(z * 0.05 + Math.PI) * 12.0;
         boolean inEW_B = Math.abs(z - closestZ_B) <= 7.0 && y == Math.round(waveY_EW_B);
         boolean inNS_B = Math.abs(x - closestX_B) <= 7.0 && y == Math.round(waveY_NS_B);
         boolean inB = inEW_B || inNS_B;
         return inA || inB;
      } else {
         return false;
      }
   }

   public static double getWaveylandsDensity(int x, int y, int z) {
      if (y <= 62) {
         return (62 - y) * 2.0;
      } else if (y > 300) {
         return -2.0;
      } else {
         return isWaveylandsRibbon(x, y, z) ? 2.0 : -2.0;
      }
   }

   public void fillArray(double[] densities, ContextProvider applier) {
      applier.fillAllDirectly(densities, this);
   }

   public DensityFunction mapAll(Visitor visitor) {
      return visitor.apply(new SpokelandsSurfaceFunction(this.input.mapAll(visitor)));
   }

   public double minValue() {
      return -2000.0;
   }

   public double maxValue() {
      return this.input.maxValue() + 2000.0;
   }

   public KeyDispatchDataCodec<? extends DensityFunction> codec() {
      return CODEC_HOLDER;
   }
}
