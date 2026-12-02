package net.unstablegeneration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class UnstableGenerationMod implements ModInitializer {
   public static final String MOD_ID = "unstablegeneration";
   public static final Logger LOGGER = LoggerFactory.getLogger("unstablegeneration");
   public static Holder<Biome> UNDERWORLD_BIOME = null;
   public static Holder<Biome> UNDERWORLD_OAK_BIOME = null;
   public static Holder<Biome> VOID_BIOME = null;
   public static Holder<Biome> SNOWY_BIOME = null;
   public static Holder<Biome> CHERRY_BIOME = null;
   public static Holder<Biome> PLAINS_BIOME = null;
   public static Holder<Biome> DESERT_BIOME = null;
   public static Holder<Biome> WARPED_FOREST_BIOME = null;
   public static final List<Holder<Biome>> CHUNKLANDS_BIOMES = new ArrayList<>();
   public static MinecraftServer CACHED_SERVER = null;
   public static final Queue<Runnable> SERVER_TASKS = new ConcurrentLinkedQueue<>();
   public static final Map<UUID, UnstableGenerationMod.StasisLocation> TOTEM_STASIS_MAP = new ConcurrentHashMap<>();

   public void onInitialize() {
      LOGGER.info("Unstable Generation Initialized!");
      UnstableConfig.getInstance();
      MemberChecker.check();
      Registry.register(
         BuiltInRegistries.DENSITY_FUNCTION_TYPE, ResourceLocation.fromNamespaceAndPath("unstablegeneration", "radius_check"), RadiusCheck.AXIS_VALUE_CODEC
      );
      Registry.register(
         BuiltInRegistries.DENSITY_FUNCTION_TYPE,
         ResourceLocation.fromNamespaceAndPath("unstablegeneration", "terraced"),
         TerracedDensityFunction.CODEC_HOLDER.codec()
      );
      Registry.register(
         BuiltInRegistries.DENSITY_FUNCTION_TYPE,
         ResourceLocation.fromNamespaceAndPath("unstablegeneration", "amplified_switch"),
         AmplifiedSwitchFunction.CODEC_HOLDER.codec()
      );
      Registry.register(
         BuiltInRegistries.DENSITY_FUNCTION_TYPE,
         ResourceLocation.fromNamespaceAndPath("unstablegeneration", "great_sea_switch"),
         GreatSeaSwitchFunction.CODEC_HOLDER.codec()
      );
      Registry.register(
         BuiltInRegistries.DENSITY_FUNCTION_TYPE,
         ResourceLocation.fromNamespaceAndPath("unstablegeneration", "great_sea_surface_switch"),
         GreatSeaSurfaceFunction.CODEC_HOLDER.codec()
      );
      Registry.register(
         BuiltInRegistries.DENSITY_FUNCTION_TYPE,
         ResourceLocation.fromNamespaceAndPath("unstablegeneration", "beyond_farlands_check"),
         BeyondFarlandsCheck.CODEC_HOLDER.codec()
      );
      Registry.register(
         BuiltInRegistries.DENSITY_FUNCTION_TYPE,
         ResourceLocation.fromNamespaceAndPath("unstablegeneration", "smugglers_past_function"),
         SmugglersPastFunction.CODEC_HOLDER.codec()
      );
      Registry.register(
         BuiltInRegistries.DENSITY_FUNCTION_TYPE,
         ResourceLocation.fromNamespaceAndPath("unstablegeneration", "furtherlands_function"),
         FurtherlandsFunction.CODEC_HOLDER.codec()
      );
      Registry.register(
         BuiltInRegistries.DENSITY_FUNCTION_TYPE,
         ResourceLocation.fromNamespaceAndPath("unstablegeneration", "cherry_farlands_function"),
         CherryFarlandsFunction.CODEC_HOLDER.codec()
      );
      Registry.register(
         BuiltInRegistries.DENSITY_FUNCTION_TYPE,
         ResourceLocation.fromNamespaceAndPath("unstablegeneration", "cherry_farlands_surface_function"),
         CherryFarlandsSurfaceFunction.CODEC_HOLDER.codec()
      );
      Registry.register(
         BuiltInRegistries.DENSITY_FUNCTION_TYPE,
         ResourceLocation.fromNamespaceAndPath("unstablegeneration", "spokelands_function"),
         SpokelandsFunction.CODEC_HOLDER.codec()
      );
      Registry.register(
         BuiltInRegistries.DENSITY_FUNCTION_TYPE,
         ResourceLocation.fromNamespaceAndPath("unstablegeneration", "spokelands_surface_function"),
         SpokelandsSurfaceFunction.CODEC_HOLDER.codec()
      );
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         Runnable task;
         while ((task = SERVER_TASKS.poll()) != null) {
            try {
               task.run();
            } catch (Exception var3) {
               LOGGER.error("Error executing delayed task", var3);
            }
         }
      });
      ServerLifecycleEvents.SERVER_STARTED
         .register(
            (ServerStarted)server -> {
               CACHED_SERVER = server;

               try {
                  UNDERWORLD_BIOME = (Holder<Biome>)server.registryAccess()
                     .lookupOrThrow(Registries.BIOME)
                     .get(ResourceLocation.fromNamespaceAndPath("unstablegeneration", "underworld"))
                     .orElse(null);
                  UNDERWORLD_OAK_BIOME = (Holder<Biome>)server.registryAccess()
                     .lookupOrThrow(Registries.BIOME)
                     .get(ResourceLocation.fromNamespaceAndPath("unstablegeneration", "underworld_oak"))
                     .orElse(null);
                  VOID_BIOME = (Holder<Biome>)server.registryAccess()
                     .lookupOrThrow(Registries.BIOME)
                     .get(ResourceLocation.fromNamespaceAndPath("minecraft", "the_void"))
                     .orElse(null);
                  SNOWY_BIOME = (Holder<Biome>)server.registryAccess()
                     .lookupOrThrow(Registries.BIOME)
                     .get(ResourceLocation.fromNamespaceAndPath("minecraft", "snowy_plains"))
                     .orElseThrow();
                  CHERRY_BIOME = (Holder<Biome>)server.registryAccess()
                     .lookupOrThrow(Registries.BIOME)
                     .get(ResourceLocation.fromNamespaceAndPath("minecraft", "cherry_grove"))
                     .orElseThrow();
                  PLAINS_BIOME = (Holder<Biome>)server.registryAccess()
                     .lookupOrThrow(Registries.BIOME)
                     .get(ResourceLocation.fromNamespaceAndPath("minecraft", "plains"))
                     .orElseThrow();
                  DESERT_BIOME = (Holder<Biome>)server.registryAccess()
                     .lookupOrThrow(Registries.BIOME)
                     .get(ResourceLocation.fromNamespaceAndPath("minecraft", "desert"))
                     .orElseThrow();
                  WARPED_FOREST_BIOME = (Holder<Biome>)server.registryAccess()
                     .lookupOrThrow(Registries.BIOME)
                     .get(ResourceLocation.fromNamespaceAndPath("minecraft", "warped_forest"))
                     .orElseThrow();
                  String[] chunklandsBiomeIds = new String[]{
                     "minecraft:plains",
                     "minecraft:forest",
                     "minecraft:birch_forest",
                     "minecraft:dark_forest",
                     "minecraft:taiga",
                     "minecraft:snowy_taiga",
                     "minecraft:snowy_plains",
                     "minecraft:savanna",
                     "minecraft:desert",
                     "minecraft:badlands",
                     "minecraft:jungle",
                     "minecraft:swamp",
                     "minecraft:cherry_grove",
                     "minecraft:meadow",
                     "minecraft:windswept_hills",
                     "minecraft:grove",
                     "minecraft:flower_forest",
                     "minecraft:mushroom_fields",
                     "minecraft:old_growth_pine_taiga",
                     "minecraft:wooded_badlands"
                  };
                  CHUNKLANDS_BIOMES.clear();
                  Registry<Biome> biomeRegistry = server.registryAccess().lookupOrThrow(Registries.BIOME);

                  for (String id : chunklandsBiomeIds) {
                     biomeRegistry.get(ResourceLocation.parse(id)).ifPresent(CHUNKLANDS_BIOMES::add);
                  }

                  LOGGER.info("Biomes successfully cached.");
               } catch (Exception var7) {
                  LOGGER.error("Failed to load biomes", var7);
               }
            }
         );
   }

   public static class StasisLocation {
      public final ResourceKey<Level> worldKey;
      public final double x;
      public final double y;
      public final double z;
      public final float yaw;
      public final float pitch;

      public StasisLocation(ResourceKey<Level> worldKey, double x, double y, double z, float yaw, float pitch) {
         this.worldKey = worldKey;
         this.x = x;
         this.y = y;
         this.z = z;
         this.yaw = yaw;
         this.pitch = pitch;
      }
   }
}
