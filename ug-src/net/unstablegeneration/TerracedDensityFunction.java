package net.unstablegeneration;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.ContextProvider;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.DensityFunction.Visitor;

public record TerracedDensityFunction(DensityFunction input) implements DensityFunction {
   public static final MapCodec<TerracedDensityFunction> CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").forGetter(TerracedDensityFunction::input))
         .apply(instance, TerracedDensityFunction::new)
   );
   public static final KeyDispatchDataCodec<TerracedDensityFunction> CODEC_HOLDER = KeyDispatchDataCodec.of(CODEC);

   public double compute(FunctionContext pos) {
      double val = this.input.compute(pos);
      double regionNoise = Math.sin(pos.blockX() / 600.0) * Math.cos(pos.blockZ() / 600.0);
      if (regionNoise > 0.3) {
         double stepSize = 0.08;
         double stepped = Math.floor(val / stepSize) * stepSize;
         double intensity = Math.min(1.0, (regionNoise - 0.3) * 2.5);
         return val * (1.0 - intensity) + stepped * intensity;
      } else {
         return val;
      }
   }

   public void fillArray(double[] densities, ContextProvider applier) {
      applier.fillAllDirectly(densities, this);
   }

   public DensityFunction mapAll(Visitor visitor) {
      return visitor.apply(new TerracedDensityFunction(this.input.mapAll(visitor)));
   }

   public double minValue() {
      return this.input.minValue();
   }

   public double maxValue() {
      return this.input.maxValue();
   }

   public KeyDispatchDataCodec<? extends DensityFunction> codec() {
      return CODEC_HOLDER;
   }
}
