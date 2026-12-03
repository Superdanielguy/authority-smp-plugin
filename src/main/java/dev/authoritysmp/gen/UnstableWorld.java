package dev.authoritysmp.gen;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import dev.authoritysmp.AuthorityPlugin;
import dev.authoritysmp.gen.ug.*;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;

/**
 * Unstable Generation (by Tsunddere, CC0), ported from its Fabric mod into the Authority plugin: the overworld's
 * terrain far out (the amplified band, the Great Sea, the Spokelands, the Cherry Farlands and the rest).
 *
 * The mod plugged its own density functions into the overworld's noise router. Here, as the plugin loads (after the
 * server has read its registries, before any world is built), the same function types are added to the registry, the
 * mod's overworld noise settings are read with them, and the overworld's generator is handed those settings, so the
 * world is built from them exactly as the mod's was.
 */
public final class UnstableWorld {
    private UnstableWorld() {}

    public static boolean enabled(AuthorityPlugin pl) { return pl.getConfig().getBoolean("unstable-generation.enabled", false); }

    /** onLoad: before the worlds exist */
    public static void preload(AuthorityPlugin pl, boolean apply) {
        try {
            registerTypes();
            if (apply) applyOverworldSettings(pl);
        } catch (Throwable t) {
            pl.getLogger().log(java.util.logging.Level.SEVERE, "Unstable Generation couldn't be set up, the world generates as vanilla", t);
        }
    }

    // ------------------------------------------------------------------ the mod's density function types

    static boolean registered;

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void registerTypes() throws Exception {
        if (registered) return;
        Registry reg = BuiltInRegistries.DENSITY_FUNCTION_TYPE;
        if (reg.containsKey(id("radius_check"))) { registered = true; return; }
        Field frozen = MappedRegistry.class.getDeclaredField("frozen");
        frozen.setAccessible(true);
        frozen.setBoolean(reg, false);
        try {
            type(reg, "radius_check", RadiusCheck.AXIS_VALUE_CODEC);
            type(reg, "terraced", TerracedDensityFunction.CODEC_HOLDER.codec());
            type(reg, "amplified_switch", AmplifiedSwitchFunction.CODEC_HOLDER.codec());
            type(reg, "great_sea_switch", GreatSeaSwitchFunction.CODEC_HOLDER.codec());
            type(reg, "great_sea_surface_switch", GreatSeaSurfaceFunction.CODEC_HOLDER.codec());
            type(reg, "beyond_farlands_check", BeyondFarlandsCheck.CODEC_HOLDER.codec());
            type(reg, "smugglers_past_function", SmugglersPastFunction.CODEC_HOLDER.codec());
            type(reg, "furtherlands_function", FurtherlandsFunction.CODEC_HOLDER.codec());
            type(reg, "cherry_farlands_function", CherryFarlandsFunction.CODEC_HOLDER.codec());
            type(reg, "cherry_farlands_surface_function", CherryFarlandsSurfaceFunction.CODEC_HOLDER.codec());
            type(reg, "spokelands_function", SpokelandsFunction.CODEC_HOLDER.codec());
            type(reg, "spokelands_surface_function", SpokelandsSurfaceFunction.CODEC_HOLDER.codec());
        } finally {
            // (freeze() would rebuild the tags, which are already bound: just lock it again)
            frozen.setBoolean(reg, true);
        }
        Registry bs = BuiltInRegistries.BIOME_SOURCE;
        frozen.setBoolean(bs, false);
        try {
            type(bs, "wrapped_biomes", UgBiomes.CODEC);
        } finally {
            frozen.setBoolean(bs, true);
        }
        registered = true;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void type(Registry reg, String name, MapCodec<?> codec) throws Exception {
        Registry.register(reg, id(name), codec);
        // a registry binds its values when it's frozen; this one was frozen long ago, so bind this one by hand
        java.util.Optional<?> ref = reg.get(id(name));
        if (ref.isPresent()) {
            Object h = ref.get();
            java.lang.reflect.Method bind = net.minecraft.core.Holder.Reference.class.getDeclaredMethod("bindValue", Object.class);
            bind.setAccessible(true);
            if (!((net.minecraft.core.Holder<?>) h).isBound()) bind.invoke(h, codec);
        }
    }

    /** the biome overrides: swap the generator's biome source for the wrapper */
    static void wrapBiomes(ChunkGenerator gen) throws Exception {
        for (Field bf : ChunkGenerator.class.getDeclaredFields()) {
            if (bf.getType() != net.minecraft.world.level.biome.BiomeSource.class) continue;
            bf.setAccessible(true);
            Object cur = bf.get(gen);
            if (cur instanceof UgBiomes) return;
            if (!(cur instanceof net.minecraft.world.level.biome.MultiNoiseBiomeSource mn)) throw new IllegalStateException("overworld biomes aren't multi-noise: " + cur);
            bf.set(gen, new UgBiomes(mn));
            return;
        }
        throw new IllegalStateException("no biome source field on ChunkGenerator");
    }

    static Identifier id(String path) { return Identifier.fromNamespaceAndPath("unstablegeneration", path); }

    // ------------------------------------------------------------------ the overworld's noise settings

    static void applyOverworldSettings(AuthorityPlugin pl) throws Exception {
        MinecraftServer server = MinecraftServer.getServer();
        JsonElement json;
        try (var in = UnstableWorld.class.getResourceAsStream("/ug/noise_settings_overworld.json")) {
            if (in == null) throw new IllegalStateException("noise settings missing from the jar");
            json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        NoiseGeneratorSettings settings = NoiseGeneratorSettings.DIRECT_CODEC.parse(ops, json).getOrThrow();
        LevelStem stem = server.registryAccess().lookupOrThrow(Registries.LEVEL_STEM).getValue(LevelStem.OVERWORLD);
        if (stem == null) throw new IllegalStateException("no overworld level stem");
        ChunkGenerator gen = stem.generator();
        if (!(gen instanceof NoiseBasedChunkGenerator noise)) {
            pl.getLogger().warning("Unstable Generation: the overworld isn't a noise world (" + gen.getClass().getSimpleName() + "), left alone");
            return;
        }
        Field f = NoiseBasedChunkGenerator.class.getDeclaredField("settings");
        f.setAccessible(true);
        f.set(noise, Holder.direct(settings));
        wrapBiomes(gen);
        pl.getLogger().info("Unstable Generation: the overworld now generates with Unstable SMP's terrain.");
    }
}
