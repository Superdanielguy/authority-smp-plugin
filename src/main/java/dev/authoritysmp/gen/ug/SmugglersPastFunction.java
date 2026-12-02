package dev.authoritysmp.gen.ug;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.DensityFunction.SimpleFunction;

public record SmugglersPastFunction() implements SimpleFunction {
   public static final MapCodec<SmugglersPastFunction> AXIS_VALUE_CODEC = MapCodec.unit(new SmugglersPastFunction());
   public static final KeyDispatchDataCodec<SmugglersPastFunction> CODEC_HOLDER = KeyDispatchDataCodec.of(AXIS_VALUE_CODEC);

   public double compute(FunctionContext pos) {
      int x = pos.blockX();
      int y = pos.blockY();
      int z = pos.blockZ();
      return 0.0;
   }

   public KeyDispatchDataCodec<? extends DensityFunction> codec() {
      return CODEC_HOLDER;
   }

   public double minValue() {
      return 0.0;
   }

   public double maxValue() {
      return 1000.0;
   }
}
