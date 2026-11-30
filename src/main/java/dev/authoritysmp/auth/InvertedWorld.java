package dev.authoritysmp.auth;

import dev.authoritysmp.core.*;
import org.bukkit.*;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.*;

/**
 * Inverted World: the Path of Deceit's terminal technique. Holding a Laderite Crystal with the terminal charged,
 * right-click: for 15s a field 12 blocks round where you stood turns the world upside down for every enemy inside it. Their
 * mod rolls their view a full half turn (packet 77), so up is down and left is right: they see you on the wrong side,
 * strafe the wrong way and swing at where you aren't. It rights itself a moment after they leave the field.
 */
public final class InvertedWorld implements Listener {
    public static final String SKILL = "corruption.skill.invertedworld";
    static final int COST = 40, DURATION = 300, SKILL_COST = 100;
    static final double RADIUS = 12;
    static final Color LILAC = Color.fromRGB(0xC9B6E8), DUSK = Color.fromRGB(0x6B5A8E), WHITE = Color.fromRGB(0xF4EEFF);
    static final Set<UUID> ACTIVE = new HashSet<>();
    /** when each caster's field ends (ms), for the action bar */
    static final Map<UUID, Long> UNTIL = new HashMap<>();

    /** the action bar while holding a Laderite Crystal (or while the field is open); true if it showed something */
    public static boolean bar(Player p) {
        Long until = UNTIL.get(p.getUniqueId());
        if (until != null && until > System.currentTimeMillis()) {
            Txt.actionbar(p, "<##C9B6E8>&l✦ <##B6AAD4>&lɪɴᴠᴇʀᴛᴇᴅ ᴡᴏʀʟᴅ <##C9B6E8>&l✦ &f" + (int) Math.ceil((until - System.currentTimeMillis()) / 1000.0) + "s");
            return true;
        }
        if (!SkyUlt.laderite(U.tool(p)) || !ready(p)) return false;
        Txt.actionbar(p, "<##8E7AA8>&k&lI <##B6AAD4>&lɪɴᴠᴇʀᴛᴇᴅ ᴡᴏʀʟᴅ <##8E7AA8>&k&lI " + UltCharge.label(p));
        return true;
    }

    public static final String NAME = "<##8E7AA8>&l‹&f※<##8E7AA8>&l› <##6B5A8E>&lɪ<##7A6A9C>&lɴ<##897AAA>&lᴠ<##988AB8>&lᴇ<##A79AC6>&lʀ<##B6AAD4>&lᴛ<##C5BAE2>&lᴇ<##D4CAF0>&lᴅ "
            + "<##E3DAFF>&lᴡ<##D4CAF0>&lᴏ<##B6AAD4>&lʀ<##988AB8>&lʟ<##7A6A9C>&lᴅ";

    public static List<String> lore() {
        return List.of("&8&oThis terminal technique turns the world", "&8&oupside down for all who stand against the user.",
                "&8&oUp is down, left is right, and every", "&8&oblow they throw lands where you are not.", "",
                "&7- &fInverted World &6&lRMB", "&7 For &f" + DURATION / 20 + "s&7, a field opens &f" + (int) RADIUS + "&7 blocks round",
                "&7 where you stand. Every enemy inside it sees", "&7 the world upside down: left is right and",
                "&7 up is down. It rights itself a moment after", "&7 they leave the field.",
                "&7Tool: &bLaderite Crystal", "&8Cost: <##2BBBE0>🧪 " + COST, "",
                "&cWarning: Terminal techniques require Laderite Crystals!");
    }

    static boolean ready(Player p) {
        return D.isAuth(p, 5) && D.skill(p, CorruptionMenu.DECEIT) && D.skill(p, SKILL);
    }

    @EventHandler
    public void cast(PlayerInteractEvent e) {
        if (!Wrath.rightClick(e)) return;
        Player p = e.getPlayer();
        if (!SkyUlt.laderite(U.tool(p)) || !ready(p) || ACTIVE.contains(p.getUniqueId())) return;
        if (!UltCharge.ready(p) || !D.elixirGe(p, COST)) return;
        D.takeElixir(p, COST);
        UltCharge.pop(p);
        e.setCancelled(true);
        start(p);
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) { ACTIVE.remove(e.getPlayer().getUniqueId()); }

    static void start(Player p) {
        UUID id = p.getUniqueId();
        ACTIVE.add(id);
        UNTIL.put(id, System.currentTimeMillis() + DURATION * 50L);
        // the field stays where it was cast
        final Location c0 = p.getLocation().clone();
        Txt.title(p, "&f&l✦ " + NAME + " &f&l✦", "<##C9B6E8>Up is down. Left is right.", 4, 40, 12);
        Fx.sound("entity.illusioner.prepare_mirror", 2, 0.6, c0);
        Fx.sound("block.respawn_anchor.set_spawn", 2, 0.5, c0);
        Fx.sound("entity.enderman.teleport", 1.5, 0.5, c0);
        Fx.sound("block.beacon.power_select", 1.5, 0.6, c0);
        // the field opens: a ring of reversed light rushing out, and light falling upward
        Sched.repeat(12, 1, i -> {
            Location c = c0;
            double r = i * RADIUS / 12.0;
            ring(c, r, 10 + i * 5, i % 2 == 0 ? LILAC : WHITE, 1.6f, 0.15);
            Fx.draw(6, Particle.REVERSE_PORTAL, c.clone().add(0, 0.2, 0), U.vec(r * 0.5, 0.1, r * 0.5), 0.05, false);
            return p.isOnline();
        });
        Map<UUID, Integer> inside = new HashMap<>();
        Sched.repeat(DURATION / 2, 2, i -> {
            if (!p.isOnline() || p.isDead() || !ready(p)) return false;
            Location c = c0;
            // the edge of the field, turning slowly the wrong way round, and light drifting up out of the ground
            if (i % 2 == 0) ring(c, RADIUS, 56, i % 4 == 0 ? LILAC : DUSK, 1.2f, 0.12, -i * 0.04);
            if (i % 3 == 0) Fx.draw(8, Particle.REVERSE_PORTAL, c.clone().add(0, 0.1, 0), U.vec(RADIUS * 0.45, 0.05, RADIUS * 0.45), 0.02, false);
            if (i % 5 == 0) Fx.draw(4, Particle.END_ROD, c.clone().add(0, 0.2, 0), U.vec(RADIUS * 0.4, 0.05, RADIUS * 0.4), 0.0, false);
            if (i % 40 == 0) Fx.sound("block.beacon.ambient", 1.2, 0.5, c);
            for (LivingEntity le : U.nearLiving(c, RADIUS)) {
                if (le == p || !Life.valid(p, le)) continue;
                if (!(le instanceof Player o)) continue;
                boolean first = !inside.containsKey(o.getUniqueId());
                inside.put(o.getUniqueId(), i);
                if (first) {
                    o.playSound(o.getLocation(), Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, SoundCategory.HOSTILE, 1f, 0.5f);
                    o.playSound(o.getLocation(), Sound.BLOCK_PORTAL_TRIGGER, SoundCategory.HOSTILE, 0.35f, 1.8f);
                    Fx.dust(16, LILAC, 1.4, o.getLocation().add(0, 1, 0), U.vec(0.4, 0.8, 0.4), 0, false);
                }
                // kept up while they stand in it; it wears off ~1.5s after they leave
                if (first || i % 5 == 0) {
                    if (ModNet.hasMod(o)) ModNet.invert(o, 30);
                    else {
                        U.potion(o, PotionEffectType.NAUSEA, 1, 80);
                        U.potion(o, PotionEffectType.SLOWNESS, 1, 30);
                    }
                }
            }
            return true;
        }, () -> {
            ACTIVE.remove(id);
            UNTIL.remove(id);
            if (!p.isOnline()) return;
            Location c = c0;
            Fx.sound("entity.illusioner.mirror_move", 2, 0.7, c);
            Fx.sound("block.beacon.deactivate", 1.5, 0.6, c);
            // the field folds back in
            Sched.repeat(8, 1, i -> {
                ring(c0, RADIUS * (1 - i / 9.0), 40, LILAC, 1.4f, 0.12);
                return true;
            });
        });
    }

    static void ring(Location c, double r, int n, Color col, float size, double y) { ring(c, r, n, col, size, y, 0); }

    static void ring(Location c, double r, int n, Color col, float size, double y, double turn) {
        if (c.getWorld() == null || r <= 0.05) return;
        for (int k = 0; k < n; k++) {
            double a = turn + k * Math.PI * 2 / n;
            Location at = c.clone().add(Math.cos(a) * r, y, Math.sin(a) * r);
            at.getWorld().spawnParticle(Particle.DUST, at, 1, 0, 0, 0, 0, new Particle.DustOptions(col, size), true);
        }
    }
}
