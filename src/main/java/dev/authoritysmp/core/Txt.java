package dev.authoritysmp.core;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Text in the scripts' format: "&" colour codes plus Skript's "<##RRGGBB>" hex tags. */
public final class Txt {
    private Txt() {}

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&').hexColors().build();
    private static final Pattern HEX = Pattern.compile("<##([0-9A-Fa-f]{6})>");

    /** Text -> component. Not italic unless the text asks for it (&o), like Skript item names and lore. */
    public static Component c(String s) {
        if (s == null) return Component.empty();
        String t = HEX.matcher(s).replaceAll("&#$1");
        return LEGACY.deserialize(t).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static List<Component> lines(String... lines) {
        List<Component> out = new ArrayList<>(lines.length);
        for (String l : lines) out.add(c(l));
        return out;
    }

    public static String plain(Component c) {
        return c == null ? "" : PlainTextComponentSerializer.plainText().serialize(c);
    }

    public static void send(CommandSender to, String msg) {
        if (to != null) to.sendMessage(c(msg));
    }

    public static void send(Entity to, String msg) {
        if (to instanceof Player p) p.sendMessage(c(msg));
    }

    public static void actionbar(Entity to, String msg) {
        if (to instanceof Player p) p.sendActionBar(c(msg));
    }

    /** send title ... for x with fade in y with fade out z (all in ticks). */
    public static void title(Entity to, String title, String sub, int fadeIn, int stay, int fadeOut) {
        if (!(to instanceof Player p)) return;
        p.showTitle(Title.title(c(title), c(sub), Title.Times.times(
                Duration.ofMillis(fadeIn * 50L), Duration.ofMillis(stay * 50L), Duration.ofMillis(fadeOut * 50L))));
    }

    /** Skript's way of printing a number: whole numbers without ".0", otherwise up to 2 decimals. */
    public static String n(double d) {
        if (Double.isNaN(d)) return "NaN";
        if (Math.abs(d - Math.rint(d)) < 1e-9 && Math.abs(d) < 1e15) return String.valueOf((long) Math.rint(d));
        String s = String.format(java.util.Locale.ROOT, "%.2f", d);
        while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
        if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        return s;
    }

    /** "%x%" of any value the way Skript would print it ("<none>" when unset). */
    public static String of(Object o) {
        if (o == null) return "<none>";
        if (o instanceof Number num) return n(num.doubleValue());
        if (o instanceof Player p) return p.getName();
        if (o instanceof org.bukkit.OfflinePlayer op) return op.getName() == null ? "<none>" : op.getName();
        if (o instanceof Entity e) return Txt.plain(e.name());
        return String.valueOf(o);
    }

    public static BossBar.Color barColor(String name) {
        try { return BossBar.Color.valueOf(name.toUpperCase()); } catch (Exception e) { return BossBar.Color.WHITE; }
    }
}
