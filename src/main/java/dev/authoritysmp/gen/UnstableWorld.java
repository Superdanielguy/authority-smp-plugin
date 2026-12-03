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

    /** whether this server start generates with it (the gameplay rules follow) */
    public static boolean active;

    public static boolean enabled(AuthorityPlugin pl) { return pl.getConfig().getBoolean("unstable-generation.enabled", false); }

    /** onLoad: before the worlds exist */
    public static void preload(AuthorityPlugin pl, boolean apply) {
        try {
            registerTypes();
            if (apply) {
                applyOverworldSettings(pl);
                applyNether(pl);
                UgHooks.preload(pl);
                active = true;
            }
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
            if (!(cur instanceof net.minecraft.world.level.biome.MultiNoiseBiomeSource mn)) throw new IllegalStateException("biomes aren't multi-noise: " + cur);
            bf.set(gen, new UgBiomes(mn));
            return;
        }
        throw new IllegalStateException("no biome source field on ChunkGenerator");
    }

    // ------------------------------------------------------------------ the nether: 2048 tall from y -512, with the Underworld below 0

    static void applyNether(AuthorityPlugin pl) throws Exception {
        MinecraftServer server = MinecraftServer.getServer();
        var access = server.registryAccess();
        // the dimension type (the mod changed minY/height/logicalHeight of the nether's)
        var dims = access.lookupOrThrow(Registries.DIMENSION_TYPE);
        var netherKey = net.minecraft.world.level.dimension.BuiltinDimensionTypes.NETHER;
        Holder.Reference<net.minecraft.world.level.dimension.DimensionType> dimRef = dims.get(netherKey).orElseThrow();
        var old = dimRef.value();
        if (old.minY() != -512) {
            var comps = old.getClass().getRecordComponents();
            Object[] args = new Object[comps.length];
            Class<?>[] types = new Class<?>[comps.length];
            for (int i = 0; i < comps.length; i++) {
                types[i] = comps[i].getType();
                args[i] = comps[i].getAccessor().invoke(old);
                switch (comps[i].getName()) {
                    case "minY" -> args[i] = -512;
                    case "height", "logicalHeight" -> args[i] = 2048;
                    default -> {}
                }
            }
            Object made = old.getClass().getDeclaredConstructor(types).newInstance(args);
            rebind(dims, dimRef, made);
        }
        // the Underworld biome (the mod's datapack biome), made from nether wastes with nothing growing or spawning
        var biomes = access.lookupOrThrow(Registries.BIOME);
        var uwKey = net.minecraft.resources.ResourceKey.create(Registries.BIOME, id("underworld"));
        if (biomes.get(uwKey).isEmpty()) {
            var wastes = biomes.getValueOrThrow(net.minecraft.world.level.biome.Biomes.NETHER_WASTES);
            RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, access);
            com.google.gson.JsonObject j = net.minecraft.world.level.biome.Biome.DIRECT_CODEC.encodeStart(ops, wastes).getOrThrow().getAsJsonObject();
            j.addProperty("has_precipitation", false);
            j.addProperty("temperature", 2.0);
            j.addProperty("downfall", 0.0);
            j.add("carvers", new com.google.gson.JsonArray());
            j.add("features", new com.google.gson.JsonArray());
            com.google.gson.JsonObject spawners = new com.google.gson.JsonObject();
            if (j.has("spawners") && j.get("spawners").isJsonObject())
                for (String k : j.getAsJsonObject("spawners").keySet()) spawners.add(k, new com.google.gson.JsonArray());
            j.add("spawners", spawners);
            j.add("spawn_costs", new com.google.gson.JsonObject());
            recolour(j);
            var biome = net.minecraft.world.level.biome.Biome.DIRECT_CODEC.parse(ops, j).getOrThrow();
            Field frozen = MappedRegistry.class.getDeclaredField("frozen");
            frozen.setAccessible(true);
            frozen.setBoolean(biomes, false);
            try {
                Registry.register((Registry) biomes, uwKey, biome);
                Holder.Reference<net.minecraft.world.level.biome.Biome> ref = biomes.get(uwKey).orElseThrow();
                if (!ref.isBound()) {
                    java.lang.reflect.Method bind = Holder.Reference.class.getDeclaredMethod("bindValue", Object.class);
                    bind.setAccessible(true);
                    bind.invoke(ref, biome);
                }
                Field tags = Holder.Reference.class.getDeclaredField("tags");
                tags.setAccessible(true);
                if (tags.get(ref) == null) tags.set(ref, java.util.Set.of());
            } finally {
                frozen.setBoolean(biomes, true);
            }
        }
        // the nether's biome source picks the Underworld below y -50
        LevelStem stem = access.lookupOrThrow(Registries.LEVEL_STEM).getValue(LevelStem.NETHER);
        if (stem != null) wrapBiomes(stem.generator());
        pl.getLogger().info("Unstable Generation: the nether runs from y -512 to 1535, with the Underworld below.");
    }

    /** the mod's underworld colours: a dark purple fog and sky */
    static void recolour(com.google.gson.JsonElement e) {
        if (e.isJsonObject()) {
            var o = e.getAsJsonObject();
            for (String k : new java.util.ArrayList<>(o.keySet())) {
                var v = o.get(k);
                if ((k.endsWith("fog_color") && !k.contains("water")) || k.endsWith("sky_color")) {
                    if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isString()) o.addProperty(k, "#1a111d");
                    else if (v.isJsonPrimitive()) o.addProperty(k, 1708317);
                } else recolour(v);
            }
        } else if (e.isJsonArray()) for (var x : e.getAsJsonArray()) recolour(x);
    }

    /** give a registry entry a new value, keeping its id (holder value + the registry's by-value maps) */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void rebind(Object registry, Holder.Reference ref, Object made) throws Exception {
        Object old = ref.value();
        Field value = Holder.Reference.class.getDeclaredField("value");
        value.setAccessible(true);
        value.set(ref, made);
        for (Class<?> c = registry.getClass(); c != null && c != Object.class; c = c.getSuperclass())
            for (Field f : c.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) || !java.util.Map.class.isAssignableFrom(f.getType())) continue;
                f.setAccessible(true);
                java.util.Map m = (java.util.Map) f.get(registry);
                if (m != null && m.containsKey(old)) {
                    Object v = m.remove(old);
                    m.put(made, v);
                }
            }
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
