package net.unstablegeneration;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.ContextProvider;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.DensityFunction.Visitor;

public record GreatSeaSwitchFunction(DensityFunction normal) implements DensityFunction {
   public static final MapCodec<GreatSeaSwitchFunction> CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(DensityFunction.HOLDER_HELPER_CODEC.fieldOf("normal").forGetter(GreatSeaSwitchFunction::normal))
         .apply(instance, GreatSeaSwitchFunction::new)
   );
   public static final KeyDispatchDataCodec<GreatSeaSwitchFunction> CODEC_HOLDER = KeyDispatchDataCodec.of(CODEC);

   public double compute(FunctionContext pos) {
      double x = pos.blockX();
      double y = pos.blockY();
      double z = pos.blockZ();
      double val = this.normal.compute(pos);
      if (!GreatSeaTerrain.inGreatSeaZone(x, z)) {
         return val;
      } else {
         boolean inOcean = x < -250821.0 && x > -1000000.0 && z > -350000.0 && z < 350000.0;
         if (inOcean) {
            double floorNoise = GreatSeaTerrain.noise2D(x / 200.0, z / 150.0, 9001L) * 4.0 + GreatSeaTerrain.noise2D(x / 80.0, z / 60.0, 9002L) * 2.0;
            double floorY = 37.0 + floorNoise;
            return (floorY - y) * 0.1;
         } else {
            double targetHeight = GreatSeaTerrain.computeHeight(x, z);
            double beachDensity = (targetHeight - y) * 0.05;
            double blend = GreatSeaTerrain.inlandBlendFactor(x, z);
            return val * (1.0 - blend) + beachDensity * blend;
         }
      }
   }

   public void fillArray(double[] densities, ContextProvider applier) {
      applier.fillAllDirectly(densities, this);
   }

   public DensityFunction mapAll(Visitor visitor) {
      return visitor.apply(new GreatSeaSwitchFunction(this.normal.mapAll(visitor)));
   }

   public double minValue() {
      return -1.0;
   }

   public double maxValue() {
      return 1.0;
   }

   public KeyDispatchDataCodec<? extends DensityFunction> codec() {
      return CODEC_HOLDER;
   }
}
