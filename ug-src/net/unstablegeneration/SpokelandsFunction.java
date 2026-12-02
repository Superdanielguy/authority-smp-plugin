package net.unstablegeneration;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.ContextProvider;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.DensityFunction.Visitor;

public record SpokelandsFunction(DensityFunction input) implements DensityFunction {
   public static final MapCodec<SpokelandsFunction> CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").forGetter(SpokelandsFunction::input))
         .apply(instance, SpokelandsFunction::new)
   );
   public static final KeyDispatchDataCodec<SpokelandsFunction> CODEC_HOLDER = KeyDispatchDataCodec.of(CODEC);

   public double compute(FunctionContext pos) {
      int x = pos.blockX();
      int y = pos.blockY();
      int z = pos.blockZ();
      if (z >= 12552000 && z < 12555000) {
         return this.getFlowerfieldDensity(x, y, z);
      } else if (z >= 12555000 && z < 12556000) {
         return this.input.compute(pos);
      } else if (z >= 12556000 && z < 12558000) {
         return this.getWartsfieldDensity(x, y, z);
      } else if (z < 12558000 || z >= 12600000) {
         return this.input.compute(pos);
      } else if (z >= 12559000) {
         double largeHills = Math.sin(x * 0.015) * Math.sin(z * 0.015) * 8.0;
         double mediumHills = Math.sin(x * 0.04) * Math.cos(z * 0.04) * 4.0;
         double smallHills = Math.cos(x * 0.08) * Math.sin(z * 0.08) * 1.5;
         double targetHeight = 62.0 + largeHills + mediumHills + smallHills;
         return (targetHeight - y) * 2.0;
      } else if (z < 12558200) {
         double targetHeight = SpokelandsSurfaceFunction.getWaveylandsEntranceHeight(x, z);
         return (targetHeight - y) * 2.0;
      } else {
         return SpokelandsSurfaceFunction.getWaveylandsDensity(x, y, z);
      }
   }

   private double getFlowerfieldDensity(int x, int y, int z) {
      double targetHeight = SpokelandsSurfaceFunction.getFlowerfieldSurfaceHeight(x, z);
      return (targetHeight - y) * 2.0;
   }

   private double getWartsfieldDensity(int x, int y, int z) {
      double targetHeight = SpokelandsSurfaceFunction.getWartsfieldSurfaceHeight(x, z);
      if (z >= 12557800) {
         double blend = (z - 12557800) / 200.0;
         double waveHeight = SpokelandsSurfaceFunction.getWaveylandsEntranceHeight(x, z);
         targetHeight = targetHeight * (1.0 - blend) + waveHeight * blend;
      }

      return (targetHeight - y) * 2.0;
   }

   public void fillArray(double[] densities, ContextProvider applier) {
      applier.fillAllDirectly(densities, this);
   }

   public DensityFunction mapAll(Visitor visitor) {
      return visitor.apply(new SpokelandsFunction(this.input.mapAll(visitor)));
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
