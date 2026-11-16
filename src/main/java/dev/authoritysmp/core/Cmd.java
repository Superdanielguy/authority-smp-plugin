package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;

/** Commands like the scripts' "command /x <args>:" blocks. */
public final class Cmd {
    private Cmd() {}

    public static void register(String name, List<String> aliases, boolean opOnly,
                                BiConsumer<CommandSender, String[]> run,
                                BiFunction<CommandSender, String[], Collection<String>> tab) {
        AuthorityPlugin.get().registerCommand(name, "Authority SMP", aliases, new BasicCommand() {
            @Override
            public void execute(CommandSourceStack src, String[] args) {
                CommandSender s = src.getExecutor() instanceof Player p ? p : src.getSender();
                if (opOnly && !allowed(src.getSender())) {
                    Txt.send(src.getSender(), "&cI'm sorry, but you do not have permission to perform this command.");
                    return;
                }
                try { run.accept(s, args); } catch (Throwable t) {
                    AuthorityPlugin.get().getLogger().log(java.util.logging.Level.WARNING, "error in /" + name, t);
                }
            }

            @Override
            public Collection<String> suggest(CommandSourceStack src, String[] args) {
                if (tab == null) return List.of();
                if (opOnly && !allowed(src.getSender())) return List.of();
                Collection<String> c = tab.apply(src.getSender(), args);
                return c == null ? List.of() : c;
            }

            @Override
            public boolean canUse(CommandSender sender) { return !opOnly || allowed(sender); }
        });
    }

    static boolean allowed(CommandSender s) { return s.isOp() || s.hasPermission("op") || !(s instanceof Player); }

    public static Player player(String name) {
        return name == null ? null : org.bukkit.Bukkit.getPlayerExact(name);
    }

    public static Integer integer(String s) {
        try { return Integer.parseInt(s); } catch (Exception e) { return null; }
    }

    public static Double number(String s) {
        try { return Double.parseDouble(s); } catch (Exception e) { return null; }
    }

    /** online player names starting with what was typed */
    public static List<String> players(String typed) {
        String t = typed == null ? "" : typed.toLowerCase();
        return org.bukkit.Bukkit.getOnlinePlayers().stream().map(Player::getName)
                .filter(n -> n.toLowerCase().startsWith(t)).toList();
    }

    public static List<String> opts(String typed, String... options) {
        String t = typed == null ? "" : typed.toLowerCase();
        return java.util.Arrays.stream(options).filter(o -> o.toLowerCase().startsWith(t)).toList();
    }
}
