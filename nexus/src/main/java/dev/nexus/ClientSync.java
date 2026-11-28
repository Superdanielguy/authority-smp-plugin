package dev.nexus;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.*;
import java.util.*;

/**
 * Keeps every player's client mods in step with the server's modules ("nexus:sync").
 *
 * When someone joins, their Nexus mod says hello with the client modules it has (id, build, source version). The
 * server answers, for each of its modules that has a client half, with what it needs; anything missing or out of
 * date is sent over in parts and saved by the mod (swapped in when the game closes), and the player is told to
 * relaunch. Without the Nexus mod (no hello) they're kicked with a link to it.
 *
 * Client → server: 1 hello (count, then id / build / src each), 2 status (id, 0 fine, 1 send it, 2 already waiting, 3 saved)
 * Server → client: 10 need (id, build, size, src, file name), 11 part (id, build, index, parts, total, length, bytes)
 */
final class ClientSync implements Listener, PluginMessageListener {
    static final String CHANNEL = "nexus:sync";
    static final int CHUNK = 200_000;

    /** per player: modules still being sorted out (id -> waiting for a status / being sent) */
    static final Map<UUID, Set<String>> OPEN = new HashMap<>();
    static final Set<UUID> HELLO = new HashSet<>(), UPDATED = new HashSet<>();

    static void enable(Nexus n) {
        ClientSync s = new ClientSync();
        Bukkit.getMessenger().registerOutgoingPluginChannel(n, CHANNEL);
        Bukkit.getMessenger().registerIncomingPluginChannel(n, CHANNEL, s);
        Bukkit.getPluginManager().registerEvents(s, n);
    }

    static boolean hasMod(Player p) { return p.getListeningPluginChannels().contains(CHANNEL); }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        var cfg = Nexus.get().getConfig();
        long delay = Math.max(2, cfg.getLong("mod-check-delay", 6)) * 20;
        Bukkit.getScheduler().runTaskLater(Nexus.get(), () -> {
            if (!p.isOnline() || HELLO.contains(p.getUniqueId())) return;
            if (!cfg.getBoolean("require-mod", true) || p.hasPermission("nexus.bypassmod")) return;
            String link = cfg.getString("mod-link", "");
            p.kick(Nexus.c("&cYou need the &bNexus mod &cto play on this server.\n&7It downloads everything else this server uses by itself."
                    + (link == null || link.isBlank() ? "" : "\n\n&7Get it here: &f" + link)));
        }, delay);
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        UUID u = e.getPlayer().getUniqueId();
        OPEN.remove(u);
        HELLO.remove(u);
        UPDATED.remove(u);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player p, byte[] data) {
        if (!CHANNEL.equals(channel)) return;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int id = in.readByte();
            if (id == 1) hello(p, in);
            else if (id == 2) status(p, in.readUTF(), in.readByte());
        } catch (IOException ignored) {}
    }

    static byte[] bytes(int id, Writer w) {
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream o = new DataOutputStream(b);
            o.writeByte(id);
            w.write(o);
            return b.toByteArray();
        } catch (IOException e) { return new byte[0]; }
    }

    interface Writer { void write(DataOutputStream o) throws IOException; }

    static void send(Player p, byte[] b) { p.sendPluginMessage(Nexus.get(), CHANNEL, b); }

    void hello(Player p, DataInputStream in) throws IOException {
        UUID u = p.getUniqueId();
        HELLO.add(u);
        int n = in.readInt();
        Map<String, Integer> builds = new HashMap<>();
        Map<String, String> srcs = new HashMap<>();
        for (int i = 0; i < n; i++) {
            String id = in.readUTF();
            builds.put(id, in.readInt());
            srcs.put(id, in.readUTF());
        }
        Set<String> open = new HashSet<>();
        for (Nexus.Module m : Nexus.MODULES.values()) {
            Nexus.ClientJar cj = m.client() == null ? null : m.client().get();
            if (cj == null || cj.build() <= 0 || cj.jar().length < 1000) continue;
            Integer have = builds.get(m.id());
            String src = srcs.getOrDefault(m.id(), "");
            if (have != null && (have >= cj.build() || (!cj.src().isEmpty() && cj.src().equals(src)))) continue;
            open.add(m.id());
            send(p, bytes(10, o -> { o.writeUTF(m.id()); o.writeInt(cj.build()); o.writeInt(cj.jar().length); o.writeUTF(cj.src()); o.writeUTF(cj.fileName()); }));
        }
        if (open.isEmpty()) return;
        OPEN.put(u, open);
        // anything that never answers (or never finishes): try again next time
        Bukkit.getScheduler().runTaskLater(Nexus.get(), () -> {
            Set<String> left = OPEN.get(u);
            if (!p.isOnline() || left == null || left.isEmpty()) return;
            OPEN.remove(u);
            p.kick(Nexus.c("&cUpdating your mods didn't finish &7(" + String.join(", ", left) + ")&c.\n&7Rejoin to try again."));
        }, 20 * 90);
    }

    void status(Player p, String id, int st) {
        UUID u = p.getUniqueId();
        Set<String> open = OPEN.get(u);
        if (open == null || !open.contains(id)) return;
        Nexus.Module m = Nexus.MODULES.get(id);
        Nexus.ClientJar cj = m == null || m.client() == null ? null : m.client().get();
        switch (st) {
            case 0 -> open.remove(id);
            case 1 -> {
                if (cj == null) { open.remove(id); break; }
                p.sendActionBar(Nexus.c("&bDownloading " + m.name() + " to your mods..."));
                byte[] jar = cj.jar();
                int parts = (jar.length + CHUNK - 1) / CHUNK;
                for (int i = 0; i < parts; i++) {
                    int from = i * CHUNK, len = Math.min(CHUNK, jar.length - from), idx = i;
                    Bukkit.getScheduler().runTaskLater(Nexus.get(), () -> {
                        if (!p.isOnline()) return;
                        send(p, bytes(11, o -> {
                            o.writeUTF(id); o.writeInt(cj.build()); o.writeInt(idx); o.writeInt(parts); o.writeInt(jar.length);
                            o.writeInt(len); o.write(jar, from, len);
                        }));
                    }, 1 + i);
                }
            }
            case 2, 3 -> { open.remove(id); UPDATED.add(u); }
            default -> open.remove(id);
        }
        if (open.isEmpty()) {
            OPEN.remove(u);
            if (UPDATED.remove(u)) p.kick(Nexus.c("&aYour mods were updated for this server!\n\n&fClose Minecraft fully and launch it again&7,\n&7then rejoin."));
        }
    }
}
