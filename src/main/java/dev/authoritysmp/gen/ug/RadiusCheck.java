package dev.authoritysmp.gen.ug;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.FunctionContext;
import net.minecraft.world.level.levelgen.DensityFunction.SimpleFunction;

public record RadiusCheck(int radius) implements SimpleFunction {
   public static final MapCodec<RadiusCheck> AXIS_VALUE_CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(Codec.INT.fieldOf("radius").forGetter(RadiusCheck::radius)).apply(instance, RadiusCheck::new)
   );
   public static final KeyDispatchDataCodec<RadiusCheck> CODEC_HOLDER = KeyDispatchDataCodec.of(AXIS_VALUE_CODEC);

   public double compute(FunctionContext pos) {
      return Math.max(Math.abs(pos.blockX()), Math.abs(pos.blockZ())) >= this.radius ? 1.0 : 0.0;
   }

   public KeyDispatchDataCodec<? extends DensityFunction> codec() {
      return CODEC_HOLDER;
   }

   public double minValue() {
      return 0.0;
   }

   public double maxValue() {
      return 1.0;
   }
}
