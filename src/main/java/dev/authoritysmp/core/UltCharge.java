package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import dev.authoritysmp.Core;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Terminal charge. A terminal (ultimate) can only be popped once its charge is full, and the charge only comes from
 * dealing damage: hits on players count the most, mobs a lot less. Stop dealing damage for 5 seconds and it starts to drain,
 * faster the longer you stay out of combat. Popping the terminal empties it; dying empties it too. The mod draws it as
 * the gold track on top of the elixir bar; without the mod it shows in the action bar while you hold a Laderite Crystal.
 */
public final class UltCharge implements Listener {
    public static final double MAX = 100;
    /** charge per point of damage (half a heart) dealt to a player / to anything else */
    static final double PER_HP_PLAYER = 2.5, PER_HP_MOB = 0.8;
    /** most one hit can give, so a single huge hit can't fill it */
    static final double MAX_PER_HIT = 14;
    /** ticks without dealing damage before it starts draining */
    static final int GRACE = 100;

    static final Map<UUID, Double> CHARGE = new HashMap<>();
    static final Map<UUID, Integer> IDLE = new HashMap<>();
    /** recent gains, for the "+" flicker on the bar */
    static final Map<UUID, Boolean> WAS_FULL = new HashMap<>();

    public static void start() {
        Bukkit.getScheduler().runTaskTimer(AuthorityPlugin.get(), UltCharge::tick, 20, 1);
    }

    /** does this player have a terminal that uses the charge */
    public static boolean hasTerminal(Player p) {
        return D.skill(p, "wrath.skill.bloodmanipulation") || D.skill(p, "wrath.skill.riversofresentment")
                || D.skill(p, "sky.skill.judgmenttempest") || D.skill(p, "sky.skill.seraphicdescent")
                || D.skill(p, dev.authoritysmp.auth.InvertedWorld.SKILL) || D.skill(p, dev.authoritysmp.auth.AbsoluteZero.SKILL);
    }

    public static double get(Player p) { return CHARGE.getOrDefault(p.getUniqueId(), 0.0); }

    public static double fraction(Player p) { return Math.max(0, Math.min(1, get(p) / MAX)); }

    public static boolean full(Player p) { return get(p) >= MAX; }

    /** charged and not locked by a cooldown (enemy terminals can still lock yours for a while) */
    public static boolean ready(Player p) { return full(p) && Vars.le(D.ultCdKey(p), 0); }

    /** 0 no terminal, 1 charging, 2 draining, 3 ready, 4 charged but locked */
    public static int state(Player p) {
        if (!hasTerminal(p)) return 0;
        if (full(p)) return Vars.le(D.ultCdKey(p), 0) ? 3 : 4;
        return IDLE.getOrDefault(p.getUniqueId(), 0) > GRACE && get(p) > 0 ? 2 : 1;
    }

    /** the terminal was popped: empty the charge */
    public static void pop(Player p) {
        CHARGE.put(p.getUniqueId(), 0.0);
        WAS_FULL.put(p.getUniqueId(), false);
        Fx.soundTo("block.beacon.deactivate", 0.6, 1.6, p);
    }

    public static void set(Player p, double v) {
        CHARGE.put(p.getUniqueId(), Math.max(0, Math.min(MAX, v)));
    }

    static void tick() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            int idle = IDLE.merge(id, 1, Integer::sum);
            double c = CHARGE.getOrDefault(id, 0.0);
            if (!hasTerminal(p)) { if (c > 0) CHARGE.remove(id); continue; }
            if (idle > GRACE && c > 0) {
                // drains slowly at first, then faster the longer you're out of combat (0.05 -> 0.25 per tick)
                double rate = Math.min(0.25, 0.05 + (idle - GRACE) / 1200.0);
                c = Math.max(0, c - rate);
                CHARGE.put(id, c);
            }
            boolean full = c >= MAX, was = WAS_FULL.getOrDefault(id, false);
            if (full && !was) ready(p, true);
            WAS_FULL.put(id, full);
        }
    }

    /** the moment the charge fills */
    static void ready(Player p, boolean announce) {
        if (!announce) return;
        // a low surge of power, not a fanfare: the anchor charging, a deep resonance and a rush of air
        Fx.soundTo("block.respawn_anchor.charge", 0.9, 1.25, p);
        Fx.soundTo("block.amethyst_block.resonate", 1, 0.7, p);
        Fx.soundTo("item.trident.return", 0.8, 0.7, p);
        Fx.draw(20, Particle.END_ROD, Vec.above(p.getLocation(), 1), U.vec(0.4, 0.6, 0.4), 0.05, false);
        if (!(ModNet.visuals() && ModNet.hasMod(p))) Txt.title(p, "", "&6&l✦ &e&lᴛᴇʀᴍɪɴᴀʟ ᴄʜᴀʀɢᴇᴅ &6&l✦", 2, 30, 10);
    }

    /** "▮▮▮▮▯▯▯ 57%" for the action bar */
    public static String label(Player p) {
        int st = state(p);
        double f = fraction(p);
        int n = 12, on = (int) Math.floor(f * n);
        StringBuilder b = new StringBuilder(st == 3 ? "&e" : st == 4 ? "&8" : st == 2 ? "&6" : "&6");
        for (int i = 0; i < n; i++) {
            if (i == on) b.append("&8");
            b.append('▮');
        }
        if (st == 3) return b + " &e&lREADY";
        if (st == 4) {
            Integer cd = Vars.integer(D.ultCdKey(p));
            return b + " &7locked &a" + (cd == null ? "" : Shapes.returnTime(cd));
        }
        return b + " &f" + (int) Math.floor(f * 100) + "%" + (st == 2 ? " &c▼" : "");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (!(Core.attacker(e) instanceof Player p)) return;
        Entity v = e.getEntity();
        if (v == p || !(v instanceof LivingEntity le)) return;
        if (le instanceof Player vp && U.creativeOrSpectator(vp)) return;
        if (!hasTerminal(p)) return;
        double dmg = Math.min(e.getFinalDamage(), le.getHealth() + le.getAbsorptionAmount());
        if (dmg <= 0.05) return;
        IDLE.put(p.getUniqueId(), 0);
        double gain = Math.min(MAX_PER_HIT, dmg * (le instanceof Player ? PER_HP_PLAYER : PER_HP_MOB));
        set(p, get(p) + gain);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        CHARGE.remove(e.getPlayer().getUniqueId());
        WAS_FULL.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        CHARGE.remove(id);
        IDLE.remove(id);
        WAS_FULL.remove(id);
    }
}
