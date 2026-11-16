package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.util.function.IntPredicate;

/**
 * Skript's "wait" turned into scheduled tasks.
 * later(t, r)            = wait t ticks, then r
 * repeat(n, every, body) = loop n times: body(i) ... wait every ticks   (body returns false to "exit loop")
 */
public final class Sched {
    private Sched() {}

    public static BukkitTask later(long ticks, Runnable r) {
        return Bukkit.getScheduler().runTaskLater(AuthorityPlugin.get(), safe(r), Math.max(0, ticks));
    }

    public static BukkitTask timer(long delay, long period, Runnable r) {
        return Bukkit.getScheduler().runTaskTimer(AuthorityPlugin.get(), safe(r), delay, Math.max(1, period));
    }

    public static void now(Runnable r) { safe(r).run(); }

    /**
     * loop n times (i = 1..n), running body(i) and waiting "every" ticks between runs.
     * The first run happens right away. When the loop finishes (or body returns false) "then" runs.
     */
    public static void repeat(int n, long every, IntPredicate body, Runnable then) {
        if (n <= 0) { if (then != null) safe(then).run(); return; }
        new Object() {
            int i = 1;
            void step() {
                boolean go;
                try { go = body.test(i); } catch (Throwable t) { error(t); go = false; }
                i++;
                if (go && i <= n) {
                    if (every <= 0) step(); else later(every, this::step);
                } else if (then != null) {
                    if (every <= 0 || !go) safe(then).run(); else later(every, then);
                }
            }
        }.step();
    }

    public static void repeat(int n, long every, IntPredicate body) { repeat(n, every, body, null); }

    /** while cond: body ... wait every ticks */
    public static void loopWhile(long every, java.util.function.BooleanSupplier body) {
        new Object() {
            void step() {
                boolean go;
                try { go = body.getAsBoolean(); } catch (Throwable t) { error(t); go = false; }
                if (go) later(every, this::step);
            }
        }.step();
    }

    /** while body returns true: wait every ticks and run it again; then runs right after the round that returned false */
    public static void loopWhile(long every, java.util.function.BooleanSupplier body, Runnable then) {
        new Object() {
            void step() {
                boolean go;
                try { go = body.getAsBoolean(); } catch (Throwable t) { error(t); go = false; }
                if (go) later(every, this::step);
                else if (then != null) safe(then).run();
            }
        }.step();
    }

    static Runnable safe(Runnable r) {
        return () -> {
            try { r.run(); } catch (Throwable t) { error(t); }
        };
    }

    static void error(Throwable t) {
        AuthorityPlugin.get().getLogger().log(java.util.logging.Level.WARNING, "error in a scheduled step", t);
    }
}
