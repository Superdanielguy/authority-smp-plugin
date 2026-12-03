package dev.authoritysmp.gen.ug;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

import java.lang.reflect.Field;

/**
 * The Farlands. Vanilla wraps the old terrain noise's coordinates so it never runs out of precision; the mod turned
 * that wrap off (MixinOctavePerlinNoiseSampler), which brings back the broken wall of terrain from x/z 12,550,821.
 * Here each level's 3D terrain noise is swapped for this copy of it with the wrap left out (same seeds, same maths).
 */
public final class FarlandsNoise implements DensityFunction.SimpleFunction {
    private final BlendedNoise vanilla;
    private final PerlinNoise minLimitNoise, maxLimitNoise, mainNoise;
    private final double xzMultiplier, yMultiplier, xzFactor, yFactor, smearScaleMultiplier;

    FarlandsNoise(BlendedNoise vanilla) throws ReflectiveOperationException {
        this.vanilla = vanilla;
        this.minLimitNoise = (PerlinNoise) get(vanilla, "minLimitNoise");
        this.maxLimitNoise = (PerlinNoise) get(vanilla, "maxLimitNoise");
        this.mainNoise = (PerlinNoise) get(vanilla, "mainNoise");
        this.xzMultiplier = (double) get(vanilla, "xzMultiplier");
        this.yMultiplier = (double) get(vanilla, "yMultiplier");
        this.xzFactor = (double) get(vanilla, "xzFactor");
        this.yFactor = (double) get(vanilla, "yFactor");
        this.smearScaleMultiplier = (double) get(vanilla, "smearScaleMultiplier");
    }

    static Object get(Object o, String name) throws ReflectiveOperationException {
        Field f = o.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(o);
    }

    /** the mod's wrap: the value as it is (only flipped once it's past the int range) */
    static double wrap(double v) {
        return v < -2.147483647E9 ? -v : v;
    }

    @Override
    public double compute(FunctionContext ctx) {
        double d = ctx.blockX() * xzMultiplier;
        double e = ctx.blockY() * yMultiplier;
        double f = ctx.blockZ() * xzMultiplier;
        double g = d / xzFactor, h = e / yFactor, i = f / xzFactor;
        double j = yMultiplier * smearScaleMultiplier;
        double k = j / yFactor;
        double l = 0, m = 0, n = 0, o = 1;
        for (int p = 0; p < 8; p++) {
            ImprovedNoise noise = mainNoise.getOctaveNoise(p);
            if (noise != null) n += noise.noise(wrap(g * o), wrap(h * o), wrap(i * o), k * o, h * o) / o;
            o /= 2.0;
        }
        double q = (n / 10.0 + 1.0) / 2.0;
        boolean top = q >= 1.0, bottom = q <= 0.0;
        o = 1;
        for (int r = 0; r < 16; r++) {
            double s = wrap(d * o), t = wrap(e * o), u = wrap(f * o), v = j * o;
            if (!top) {
                ImprovedNoise noise = minLimitNoise.getOctaveNoise(r);
                if (noise != null) l += noise.noise(s, t, u, v, e * o) / o;
            }
            if (!bottom) {
                ImprovedNoise noise = maxLimitNoise.getOctaveNoise(r);
                if (noise != null) m += noise.noise(s, t, u, v, e * o) / o;
            }
            o /= 2.0;
        }
        return Mth.clampedLerp(q, l / 512.0, m / 512.0) / 128.0;
    }

    @Override public double minValue() { return vanilla.minValue(); }
    @Override public double maxValue() { return vanilla.maxValue(); }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return vanilla.codec(); }

    /** swap the 3D terrain noise in a level's (already seeded) noise router */
    public static int apply(RandomState state) throws ReflectiveOperationException {
        int[] swapped = {0};
        NoiseRouter router = state.router().mapAll(new DensityFunction.Visitor() {
            @Override
            public DensityFunction apply(DensityFunction f) {
                if (f instanceof BlendedNoise b) {
                    try { swapped[0]++; return new FarlandsNoise(b); } catch (ReflectiveOperationException ex) { throw new IllegalStateException(ex); }
                }
                return f;
            }
        });
        if (swapped[0] > 0) {
            Field rf = RandomState.class.getDeclaredField("router");
            rf.setAccessible(true);
            rf.set(state, router);
        }
        return swapped[0];
    }
}
