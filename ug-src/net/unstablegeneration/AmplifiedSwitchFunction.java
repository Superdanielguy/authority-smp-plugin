package net.unstablegeneration;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.ContextProvider;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.DensityFunction.Visitor;

public record AmplifiedSwitchFunction(DensityFunction normal, DensityFunction amplified) implements DensityFunction {
   public static final MapCodec<AmplifiedSwitchFunction> CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("normal").forGetter(AmplifiedSwitchFunction::normal),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("amplified").forGetter(AmplifiedSwitchFunction::amplified)
         )
         .apply(instance, AmplifiedSwitchFunction::new)
   );
   public static final KeyDispatchDataCodec<AmplifiedSwitchFunction> CODEC_HOLDER = KeyDispatchDataCodec.of(CODEC);

   public double compute(FunctionContext pos) {
      double x = pos.blockX();
      return !(x >= 62000.0) || !(x <= 1000000.0) || x >= 700000.0 && x <= 720000.0 ? this.normal.compute(pos) : this.amplified.compute(pos);
   }

   public void fillArray(double[] densities, ContextProvider applier) {
      applier.fillAllDirectly(densities, this);
   }

   public DensityFunction mapAll(Visitor visitor) {
      return visitor.apply(new AmplifiedSwitchFunction(this.normal.mapAll(visitor), this.amplified.mapAll(visitor)));
   }

   public double minValue() {
      return Math.min(this.normal.minValue(), this.amplified.minValue());
   }

   public double maxValue() {
      return Math.max(this.normal.maxValue(), this.amplified.maxValue());
   }

   public KeyDispatchDataCodec<? extends DensityFunction> codec() {
      return CODEC_HOLDER;
   }
}
