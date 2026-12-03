package dev.authoritysmp.gen;

import dev.authoritysmp.AuthorityPlugin;
import dev.authoritysmp.gen.ug.UgDecor;
import dev.authoritysmp.gen.ug.UgNoise;
import dev.authoritysmp.gen.ug.UnstableConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.generator.CustomChunkGenerator;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.AsyncStructureSpawnEvent;
import org.bukkit.event.world.WorldInitEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredListener;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.lang.reflect.RecordComponent;
import java.util.Random;

/**
 * Hooks Unstable Generation's chunk passes into the three main dimensions (the mod's generator mixins):
 * when each level is created, its generator is wrapped in Paper's CustomChunkGenerator with {@link Gen}, which runs
 * the mod's post-noise pass, skips caves past the Farlands and skips vanilla decoration where the mod paints its own;
 * a populator then runs the mod's decoration and cleanup. Structures are cleared through AsyncStructureSpawnEvent.
 */
public final class UgHooks implements Listener {
    static AuthorityPlugin pl;

    /** called from onLoad: listen for the worlds being created (before the plugin is enabled, so through a stand-in) */
    public static void preload(AuthorityPlugin plugin) {
        pl = plugin;
        quietReads();
        Plugin standIn = (Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class<?>[]{Plugin.class}, (proxy, m, args) -> switch (m.getName()) {
            case "isEnabled" -> true;
            case "equals" -> proxy == args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            case "toString" -> "AuthoritySMP (world generation)";
            default -> m.invoke(plugin, args);
        });
        WorldInitEvent.getHandlerList().register(new RegisteredListener(new UgHooks(), (l, e) -> {
            if (e instanceof WorldInitEvent wi) onWorldInit(wi);
        }, EventPriority.LOWEST, standIn, false));
    }

    /**
     * The mod's decoration looks two chunks out (trees and houses reaching over chunk edges), which it was allowed to
     * do on Fabric; Paper logs every such read. They're harmless, so those lines are filtered out of the log.
     */
    static void quietReads() {
        try {
            var root = (org.apache.logging.log4j.core.Logger) org.apache.logging.log4j.LogManager.getRootLogger();
            root.addFilter(new org.apache.logging.log4j.core.filter.AbstractFilter() {
                @Override
                public Result filter(org.apache.logging.log4j.core.LogEvent event) {
                    var m = event.getMessage();
                    return m != null && m.getFormattedMessage() != null && m.getFormattedMessage().startsWith("Detected unsafe terrain read during worldgen") ? Result.DENY : Result.NEUTRAL;
                }
            });
        } catch (Throwable t) {
            pl.getLogger().fine("couldn't filter worldgen read warnings: " + t);
        }
    }

    /** the structure rules (needs the plugin enabled, so registered from onEnable) */
    public static void enable(AuthorityPlugin plugin) {
        org.bukkit.Bukkit.getPluginManager().registerEvents(new UgHooks(), plugin);
        org.bukkit.Bukkit.getScheduler().runTaskTimer(plugin, dev.authoritysmp.gen.ug.UnstableGenerationMod::drain, 1, 1);
    }

    static void onWorldInit(WorldInitEvent e) {
        try {
            ServerLevel level = ((CraftWorld) e.getWorld()).getHandle();
            var key = level.dimension();
            if (key != Level.OVERWORLD && key != Level.NETHER && key != Level.END) return;
            var map = level.getChunkSource().chunkMap;
            Field ctxField = map.getClass().getField("worldGenContext");
            Object ctx = ctxField.get(map);
            RecordComponent[] comps = ctx.getClass().getRecordComponents();
            Object[] args = new Object[comps.length];
            Class<?>[] types = new Class<?>[comps.length];
            for (int i = 0; i < comps.length; i++) {
                types[i] = comps[i].getType();
                args[i] = comps[i].getAccessor().invoke(ctx);
                if (types[i] == ChunkGenerator.class) {
                    ChunkGenerator vanilla = (ChunkGenerator) args[i];
                    if (vanilla instanceof CustomChunkGenerator) { pl.getLogger().warning("Unstable Generation: " + e.getWorld().getName() + " already has a custom generator, leaving it"); return; }
                    args[i] = new CustomChunkGenerator(level, vanilla, new Gen());
                }
            }
            ctxField.setAccessible(true);
            ctxField.set(map, ctx.getClass().getDeclaredConstructor(types).newInstance(args));
            e.getWorld().getPopulators().add(new Decor());
            int far = dev.authoritysmp.gen.ug.FarlandsNoise.apply(level.getChunkSource().randomState());
            if (far > 0) pl.getLogger().info("Unstable Generation: the Farlands are back in " + e.getWorld().getName());
            pl.getLogger().info("Unstable Generation: hooked " + e.getWorld().getName());
        } catch (Throwable t) {
            pl.getLogger().severe("Unstable Generation: couldn't hook " + e.getWorld().getName() + ": " + t);
            t.printStackTrace();
        }
    }

    // ---------------------------------------------------------------- the generator: vanilla everything, plus the mod's passes

    static Method handle(Object o, Class<?> want) {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass())
            for (Method m : c.getDeclaredMethods())
                if (m.getParameterCount() == 0 && want.isAssignableFrom(m.getReturnType())) { m.setAccessible(true); return m; }
        throw new IllegalStateException("no " + want.getSimpleName() + " handle on " + o.getClass());
    }

    static Method chunkHandle, regionHandle;

    static ChunkAccess chunkOf(org.bukkit.generator.ChunkGenerator.ChunkData data) {
        try {
            if (chunkHandle == null) chunkHandle = handle(data, ChunkAccess.class);
            return (ChunkAccess) chunkHandle.invoke(data);
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    static WorldGenLevel regionOf(LimitedRegion region) {
        try {
            if (regionHandle == null) regionHandle = handle(region, WorldGenLevel.class);
            return (WorldGenLevel) regionHandle.invoke(region);
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    /** whether the mod replaces vanilla decoration in this chunk (mirrors its removeFurtherlandsFeatures cancels) */
    public static boolean ownDecoration(int x, int z) {
        boolean hasFlowerfield = z + 15 >= 12552000 && z < 12555000;
        boolean hasWartsfield = z + 15 >= 12556000 && z < 12558000;
        boolean hasWaveylands = z + 15 >= 12558000 && z < 12600000;
        boolean hasRavenger = z + 15 >= 12600000 && z < 12620000;
        boolean hasWarpforest = z + 15 >= 12620000 && z < 12670000;
        if (hasFlowerfield || hasWartsfield || hasWaveylands || hasRavenger || hasWarpforest) return true;
        if (z + 15 < 12552000 || z >= 12670000) {
            return (x >= 12575000 && x < 12580000) || (x >= 12630000 && x < 12650000) || x >= 12800902;
        }
        return true;
    }

    public static final class Gen extends org.bukkit.generator.ChunkGenerator {
        @Override public boolean shouldGenerateNoise() { return true; }
        @Override public boolean shouldGenerateSurface() { return true; }
        @Override public boolean shouldGenerateCaves() { return true; }
        @Override public boolean shouldGenerateDecorations() { return true; }
        @Override public boolean shouldGenerateMobs() { return true; }
        @Override public boolean shouldGenerateStructures() { return true; }

        @Override public boolean shouldGenerateNoise(WorldInfo w, Random r, int cx, int cz) { return true; }
        @Override public boolean shouldGenerateSurface(WorldInfo w, Random r, int cx, int cz) { return true; }
        @Override public boolean shouldGenerateMobs(WorldInfo w, Random r, int cx, int cz) { return true; }
        @Override public boolean shouldGenerateStructures(WorldInfo w, Random r, int cx, int cz) { return true; }

        @Override
        public boolean shouldGenerateCaves(WorldInfo w, Random r, int cx, int cz) {
            return !UgNoise.skipCarvers(cx << 4, cz << 4);
        }

        @Override
        public boolean shouldGenerateDecorations(WorldInfo w, Random r, int cx, int cz) {
            return !ownDecoration(cx << 4, cz << 4);
        }

        @Override
        public void generateNoise(WorldInfo w, Random r, int cx, int cz, ChunkData data) {
            UgNoise.afterNoise(chunkOf(data));
        }
    }

    /** the mod's decoration for its zones, then its cleanup pass (which only ran where vanilla decorated) */
    static final class Decor extends BlockPopulator {
        @Override
        public void populate(WorldInfo w, Random r, int cx, int cz, LimitedRegion region) {
            WorldGenLevel level = regionOf(region);
            ChunkAccess chunk = level.getChunk(cx, cz);
            UgDecor.CI ci = new UgDecor.CI();
            UgDecor.I.removeFurtherlandsFeatures(level, chunk, null, ci);
            if (!ci.cancelled) UgDecor.I.farlandsPostFeatureCleanup(level, chunk, null, ci);
        }
    }

    // ---------------------------------------------------------------- structures

    static boolean wipeChunk(int x, int z) {
        boolean inXDonut = x >= -1000821.0 && x <= -250000.0;
        boolean inZDonut = z >= -350821.0 && z <= 350821.0;
        boolean isXBeach = inXDonut && inZDonut && (x >= -250821.0 || x <= -1000000.0);
        boolean isZBeach = inXDonut && inZDonut && (z <= -350000.0 || z >= 350000.0);
        boolean isRepeatingFarlands = x >= 12580000 && x < 12600000;
        boolean isSpokelands = z + 15 >= 12552000 && z < 12600000;
        boolean isSpokelandsBridges = z + 15 >= 12580000 && z < 12590000;
        return isXBeach || isZBeach || isRepeatingFarlands || isSpokelands && !isSpokelandsBridges;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onStructure(AsyncStructureSpawnEvent e) {
        var env = e.getWorld().getEnvironment();
        String name = e.getWorld().getName();
        if (org.bukkit.Bukkit.getWorlds().isEmpty()) return;
        // only the three main dimensions
        if (!name.equals(org.bukkit.Bukkit.getWorlds().get(0).getName()) && env == org.bukkit.World.Environment.NORMAL) return;
        int x = e.getChunkX() << 4, z = e.getChunkZ() << 4;
        if (wipeChunk(x, z)) { e.setCancelled(true); return; }
        if (z + 15 >= 12580000 && z < 12590000) return; // the Spokelands bridges keep theirs
        UnstableConfig cfg = UnstableConfig.getInstance();
        String id = e.getStructure().getKey().toString();
        if (cfg.removeVillages && id.contains("village")) e.setCancelled(true);
        else if (cfg.removeOminousVaults && id.contains("trial_chamber")) e.setCancelled(true);
    }
}
