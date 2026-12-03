package dev.authoritysmp.gen.ug;

import net.minecraft.server.MinecraftServer;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** what the ported generation code used from the mod's main class: the server, a logger, and main-thread tasks */
public final class UnstableGenerationMod {
    public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("UnstableGeneration");
    public static final Queue<Runnable> SERVER_TASKS = new ConcurrentLinkedQueue<>();
    public static MinecraftServer CACHED_SERVER = null;

    /** run queued tasks on the main thread (called every tick) */
    public static void drain() {
        if (CACHED_SERVER == null) CACHED_SERVER = MinecraftServer.getServer();
        Runnable r;
        while ((r = SERVER_TASKS.poll()) != null) {
            try { r.run(); } catch (Throwable t) { LOGGER.warn("Unstable Generation task failed", t); }
        }
    }

    private UnstableGenerationMod() {}
}
