package dev.authoritysmp.core;

import dev.authoritysmp.AuthorityPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * The link to the Authority client mod: the "authority:fx" channel carries visual effects
 * (1 = Crimson Ray wind-up, 2 = beam, 3 = impact, 4 = blood clot, 5 = Crimson Ray charging, 6 = Briar Prison,
 * 7 = caught by briars, 8 = Frost Ring, 9 = Infernal Body, 10 = Infernal Body shot, 11 = Blazing Jets, 12 = chilled by Frost Ring,
 * 13-20 = Sky ultimates: bolt, arc, Zeus form, shock, flash step, storm cloud, seraph wings, feathers,
 * 21-28 = Wrath blood: siphon, drain, bite, scarlet, blink, burst, bloodflow, curse), and players who join
 * without the mod are kicked when require-mod is on.
 */
public final class ModNet implements Listener {
    public static final String CHANNEL = "authority:fx";
    /** how far away players see an effect */
    static final double RANGE = 96;

    public static void enable(AuthorityPlugin pl) {
        pl.saveDefaultConfig();
        Bukkit.getMessenger().registerOutgoingPluginChannel(pl, CHANNEL);
        ModSync.register();
        Bukkit.getPluginManager().registerEvents(new ModNet(), pl);
    }

    /** true when the abilities should use the mod's visuals instead of the old particles */
    public static boolean visuals() { return AuthorityPlugin.get().getConfig().getBoolean("mod-visuals", true); }

    public static boolean hasMod(Player p) { return p.getListeningPluginChannels().contains(CHANNEL); }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        var cfg = AuthorityPlugin.get().getConfig();
        long delay = Math.max(1, cfg.getLong("mod-check-delay", 5)) * 20;
        Sched.later(delay, () -> {
            if (!p.isOnline()) return;
            // has the mod: make sure it's the server's build (an older one updates itself, then they relaunch)
            if (hasMod(p)) { ModSync.ask(p); return; }
            if (!cfg.getBoolean("require-mod", true) || p.hasPermission("authoritysmp.bypassmod")) return;
            String link = cfg.getString("mod-link", "");
            String msg = "&cYou need the &4Authority SMP mod &cto play on this server."
                    + (link == null || link.isBlank() ? "" : "\n&7Download it here: &f" + link);
            p.kick(Txt.c(msg));
        });
    }

    // ------------------------------------------------------------------ packets

    static void send(Location center, byte[] data) {
        if (center == null || center.getWorld() == null) return;
        for (Player p : center.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(center) > RANGE * RANGE || !hasMod(p)) continue;
            p.sendPluginMessage(AuthorityPlugin.get(), CHANNEL, data);
        }
    }

    interface Writer { void write(DataOutputStream o) throws IOException; }

    /**
     * 60: this player's elixir bar, drawn by the mod instead of the boss bar: how full (0..1), the numbers shown,
     * the look (0 elixir, 1 lucky, 2 lifeblood, 3 frozen serum, 4 seraph), their authority (0-5) and the seconds
     * left on their terminal's cooldown (the thin gold track)
     */
    public static void elixir(Player p, float progress, float cur, float max, int mode, int auth, int ultCd, float charge, int chargeState) {
        p.sendPluginMessage(AuthorityPlugin.get(), CHANNEL, bytes(60, o -> {
            o.writeFloat(progress); o.writeFloat(cur); o.writeFloat(max); o.writeByte(mode); o.writeByte(auth); o.writeInt(ultCd);
            o.writeFloat(charge); o.writeByte(chargeState);
        }));
    }

    static byte[] bytes(int id, Writer w) {
        try {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            DataOutputStream o = new DataOutputStream(b);
            o.writeByte(id);
            w.write(o);
            return b.toByteArray();
        } catch (IOException e) {
            return new byte[0];
        }
    }

    static void loc(DataOutputStream o, Location l) throws IOException {
        o.writeDouble(l.getX());
        o.writeDouble(l.getY());
        o.writeDouble(l.getZ());
    }

    /** Crimson Ray wind-up: blood spirals into an orb in front of the caster for `ticks` */
    public static void charge(Player caster, int ticks, float power) {
        send(caster.getLocation(), bytes(1, o -> { o.writeInt(caster.getEntityId()); o.writeInt(ticks); o.writeFloat(power); }));
    }

    /** Crimson Ray while the player keeps clicking: pct = how charged it is (0..1) */
    public static void charging(Player caster, float pct) {
        send(caster.getLocation(), bytes(5, o -> { o.writeInt(caster.getEntityId()); o.writeFloat(pct); }));
    }

    /** the Crimson Ray beam from start to end, lasting `ticks` (it lands with an impact at the end) */
    public static void beam(Location start, Location end, int ticks, float power) {
        send(start, bytes(2, o -> { loc(o, start); loc(o, end); o.writeInt(ticks); o.writeFloat(power); }));
    }

    public static void impact(Location at, float power) {
        send(at, bytes(3, o -> { loc(o, at); o.writeFloat(power); }));
    }

    /** a blood clot flying along the curve from a to b (control point c) in `ticks`, bursting at b */
    public static void clot(Location a, Location b, Location c, int ticks) {
        send(a, bytes(4, o -> { loc(o, a); loc(o, b); loc(o, c); o.writeInt(ticks); }));
    }

    /** Briar Prison: the ring of radius `radius` round c lasts `life` ticks and is fully grown after `grow` */
    public static void briar(Location c, double radius, int life, int grow) {
        send(c, bytes(6, o -> { loc(o, c); o.writeFloat((float) radius); o.writeInt(life); o.writeInt(grow); }));
    }

    /** a Spore Cloud spore appears at l for up to `life` ticks */
    public static void spore(int id, Location l, int life) {
        send(l, bytes(31, o -> { o.writeInt(id); loc(o, l); o.writeInt(life); }));
    }

    /** Path of Decay: the Eye of Decay opens at l for `ticks` */
    public static void eye(Location l, int ticks) { eye(l, ticks, null); }

    /** the Eye of Decay at l for `ticks`; with an owner it hangs behind and above them and follows them */
    public static void eye(Location l, int ticks, org.bukkit.entity.Entity owner) {
        send(l, bytes(46, o -> { loc(o, l); o.writeInt(ticks); o.writeInt(owner == null ? -1 : owner.getEntityId()); }));
    }

    /** this player is staring into the eye, this deep (0..1) */
    public static void gaze(Player p, float k) {
        if (hasMod(p)) p.sendPluginMessage(AuthorityPlugin.get(), CHANNEL, bytes(47, o -> o.writeFloat(k)));
    }

    /** Path of Decay: a cursed flower's smoke cloud at l, in its colour, for `ticks` */
    public static void decay(Location l, int rgb, int ticks) {
        send(l, bytes(45, o -> { loc(o, l); o.writeInt(rgb); o.writeInt(ticks); }));
    }

    /** that spore popped (hit = on someone) */
    public static void sporePop(int id, Location l, boolean hit) {
        send(l, bytes(32, o -> { o.writeInt(id); loc(o, l); o.writeBoolean(hit); }));
    }

    /** briars hold this entity for `ticks` */
    public static void caught(org.bukkit.entity.Entity e, int ticks) {
        send(e.getLocation(), bytes(7, o -> { o.writeInt(e.getEntityId()); o.writeInt(ticks); }));
    }

    /** Frost Ring round c: lasts `total` ticks and thaws at `thaw`; enemies of the caster get the cold screen */
    public static void frost(Player caster, Location c, float radius, int total, int thaw) {
        if (c.getWorld() == null) return;
        for (Player p : c.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(c) > RANGE * RANGE || !hasMod(p)) continue;
            boolean enemy = p != caster && !D.trusted(caster, p);
            p.sendPluginMessage(AuthorityPlugin.get(), CHANNEL, bytes(8, o -> {
                loc(o, c); o.writeFloat(radius); o.writeInt(total); o.writeInt(thaw); o.writeBoolean(enemy);
            }));
        }
    }

    /** 29: one of Frost Ring's ice spikes bursting out at base along dir (unit); it shatters after `life` ticks */
    public static void frostSpike(Location base, org.joml.Vector3f dir, float len, float thick, int life) {
        send(base, bytes(29, o -> {
            loc(o, base); o.writeFloat(dir.x); o.writeFloat(dir.y); o.writeFloat(dir.z);
            o.writeFloat(len); o.writeFloat(thick); o.writeInt(life);
        }));
    }

    /** Infernal Body on this player: heat = how close it is to burning out (0..1); below 0 = it ended */
    public static void infernal(Player p, float heat) {
        send(p.getLocation(), bytes(9, o -> { o.writeInt(p.getEntityId()); o.writeFloat(heat); }));
    }

    /** Infernal Body's left-click fire blast from a to b */
    public static void fireShot(Location a, Location b) {
        send(a, bytes(10, o -> { loc(o, a); loc(o, b); }));
    }

    /** Blazing Jets on this player for up to `ticks` (0 = they stopped) */
    public static void jets(Player p, int ticks) {
        send(p.getLocation(), bytes(11, o -> { o.writeInt(p.getEntityId()); o.writeInt(ticks); }));
    }

    /** frost forming on an entity caught in Frost Ring, for `ticks` */
    public static void chill(org.bukkit.entity.Entity e, int ticks) {
        send(e.getLocation(), bytes(12, o -> { o.writeInt(e.getEntityId()); o.writeInt(ticks); }));
    }

    // ------------------------------------------------------------------ Sky ultimates

    /** a lightning bolt from top to bottom (width 1-3) */
    public static void bolt(Location top, Location bottom, int width) {
        send(bottom, bytes(13, o -> { loc(o, top); loc(o, bottom); o.writeByte(width); }));
    }

    /** a small electric arc from a to b */
    public static void arc(Location a, Location b) {
        send(a, bytes(14, o -> { loc(o, a); loc(o, b); }));
    }

    /** the Zeus form on this player for `ticks` (0 = it ended) */
    public static void zeus(Player p, int ticks) {
        send(p.getLocation(), bytes(15, o -> { o.writeInt(p.getEntityId()); o.writeInt(ticks); }));
    }

    /** a lightning impact on the ground */
    public static void shock(Location g, boolean big) {
        send(g, bytes(16, o -> { loc(o, g); o.writeBoolean(big); }));
    }

    /** a flash step streak from a to b */
    public static void dash(Location a, Location b) {
        send(a, bytes(17, o -> { loc(o, a); loc(o, b); }));
    }

    /** the Judgment Tempest cloud, fixed over c where it was called (ticks = 0 ends it) */
    public static void storm(Player p, Location c, double radius, double height, int windup, int ticks) {
        send(c, bytes(18, o -> { o.writeInt(p.getEntityId()); loc(o, c); o.writeFloat((float) radius); o.writeFloat((float) height); o.writeInt(windup); o.writeInt(ticks); }));
    }

    /** Seraphic Descent wings: 0 = gone, 1 = normal, 2 = gliding, 3 = a flap (jump), 4 = cast */
    public static void seraph(Player p, int state) {
        send(p.getLocation(), bytes(19, o -> { o.writeInt(p.getEntityId()); o.writeByte(state); }));
    }

    /** a burst of feathers: kind 1 = jump, 2 = smash */
    public static void feathers(Location at, int kind) {
        send(at, bytes(20, o -> { loc(o, at); o.writeByte(kind); }));
    }

    // ------------------------------------------------------------------ Wrath blood techniques

    public static void sanguine(Player p, int ticks) {
        send(p.getLocation(), bytes(21, o -> { o.writeInt(p.getEntityId()); o.writeInt(ticks); }));
    }

    /** a stream of blood from `from` into `to` for `ticks` */
    public static void drain(org.bukkit.entity.Entity from, org.bukkit.entity.Entity to, int ticks) {
        send(to.getLocation(), bytes(22, o -> { o.writeInt(from.getEntityId()); o.writeInt(to.getEntityId()); o.writeInt(ticks); }));
    }

    public static void bite(org.bukkit.entity.Entity e) {
        send(e.getLocation(), bytes(23, o -> o.writeInt(e.getEntityId())));
    }

    public static void scarlet(Player p, boolean on) {
        send(p.getLocation(), bytes(24, o -> { o.writeInt(p.getEntityId()); o.writeBoolean(on); }));
    }

    public static void blink(Location a, Location b) {
        send(b, bytes(25, o -> { loc(o, a); loc(o, b); }));
    }

    public static void burst(Location at, float power) {
        send(at, bytes(26, o -> { loc(o, at); o.writeFloat(power); }));
    }

    public static void bloodflow(Location c, double radius, int expand, int hold) {
        send(c, bytes(27, o -> { loc(o, c); o.writeFloat((float) radius); o.writeInt(expand); o.writeInt(hold); }));
    }

    public static void curse(org.bukkit.entity.Entity e, int ticks) {
        send(e.getLocation(), bytes(28, o -> { o.writeInt(e.getEntityId()); o.writeInt(ticks); }));
    }

    // ------------------------------------------------------------------ Wrath skills: Lacerate, Vendetta, Lifeblood

    /** Lacerate dash: blood blades whirl round the caster for `ticks` */
    public static void lacerate(Player p, int ticks, boolean extra) {
        send(p.getLocation(), bytes(31, o -> { o.writeInt(p.getEntityId()); o.writeInt(ticks); o.writeBoolean(extra); }));
    }

    /** a Lacerate cut across someone (from the caster's side) */
    public static void cut(org.bukkit.entity.Entity e, org.bukkit.entity.Entity by, boolean extra) {
        send(e.getLocation(), bytes(32, o -> { o.writeInt(e.getEntityId()); o.writeInt(by.getEntityId()); o.writeBoolean(extra); }));
    }

    /** one bleed tick on someone */
    public static void bleed(org.bukkit.entity.Entity e) {
        send(e.getLocation(), bytes(33, o -> o.writeInt(e.getEntityId())));
    }

    /** Vendetta wind-up round the caster for `ticks` */
    public static void vendetta(Player p, int ticks) {
        send(p.getLocation(), bytes(34, o -> { o.writeInt(p.getEntityId()); o.writeInt(ticks); }));
    }

    /** the Vendetta field at c: grows for `grow` ticks then stays `ticks` */
    public static void vendettaField(Location c, double radius, int grow, int ticks) {
        send(c, bytes(35, o -> { loc(o, c); o.writeFloat((float) radius); o.writeInt(grow); o.writeInt(ticks); }));
    }

    /** someone whose weapon Vendetta just sealed */
    public static void sealed(org.bukkit.entity.Entity e, int ticks) {
        send(e.getLocation(), bytes(36, o -> { o.writeInt(e.getEntityId()); o.writeInt(ticks); }));
    }

    /** Lifeblood on (refreshed every second while it lasts) or off */
    public static void lifeblood(Player p, boolean on) {
        send(p.getLocation(), bytes(37, o -> { o.writeInt(p.getEntityId()); o.writeBoolean(on); }));
    }

    // ------------------------------------------------------------------ the rest of Wrath's techniques (shader effects)

    /** Slashing Rebound: the thrown sword (a display entity) spinning for `ticks` */
    public static void spin(org.bukkit.entity.Entity display, int ticks) {
        send(display.getLocation(), bytes(38, o -> { o.writeInt(display.getEntityId()); o.writeInt(ticks); }));
    }

    /** a red strike (drawRedAttack): mode 0 faces the viewer, 1 fixed by yaw/pitch, 2 horizontal */
    public static void strike(Location at, double size, double yaw, double pitch, int mode) {
        send(at, bytes(39, o -> { loc(o, at); o.writeFloat((float) size); o.writeFloat((float) yaw); o.writeFloat((float) pitch); o.writeByte(mode); }));
    }

    /** Mirror of Misery: its two orbs (display entities) round the owner for `ticks` */
    public static void mirror(Player p, org.bukkit.entity.Entity o1, org.bukkit.entity.Entity o2, int ticks) {
        send(p.getLocation(), bytes(40, o -> { o.writeInt(p.getEntityId()); o.writeInt(o1 == null ? -1 : o1.getEntityId()); o.writeInt(o2 == null ? -1 : o2.getEntityId()); o.writeInt(ticks); }));
    }

    public static void reflect(org.bukkit.entity.Entity victim, org.bukkit.entity.Entity attacker) {
        send(victim.getLocation(), bytes(41, o -> { o.writeInt(victim.getEntityId()); o.writeInt(attacker.getEntityId()); }));
    }

    /** a Crimson Scale placed at `at`, pointing the way `at` faces */
    public static void scale(Player p, Location at) {
        send(at, bytes(42, o -> { o.writeInt(p.getEntityId()); loc(o, at); o.writeFloat(at.getYaw()); o.writeFloat(at.getPitch()); }));
    }

    public static void scaleFire(Player p, Location at) {
        send(at, bytes(43, o -> { o.writeInt(p.getEntityId()); loc(o, at); }));
    }

    public static void scaleClear(Player p) {
        send(p.getLocation(), bytes(44, o -> o.writeInt(p.getEntityId())));
    }

    /** Lethal Spite armed on p */
    public static void spite(Player p, int ticks) {
        send(p.getLocation(), bytes(45, o -> { o.writeInt(p.getEntityId()); o.writeInt(ticks); }));
    }

    /** whoever hit them is marked by their spite */
    public static void spiteMark(org.bukkit.entity.Entity e, int ticks) {
        send(e.getLocation(), bytes(46, o -> { o.writeInt(e.getEntityId()); o.writeInt(ticks); }));
    }

    /** Ichor Conversion's shot along the curve a -> b (control c) */
    public static void ichor(Player p, Location a, Location b, Location c) {
        send(a, bytes(47, o -> { o.writeInt(p.getEntityId()); loc(o, a); loc(o, b); loc(o, c); }));
    }

    public static void ichorMark(org.bukkit.entity.Entity e, int ticks) {
        send(e.getLocation(), bytes(48, o -> { o.writeInt(e.getEntityId()); o.writeInt(ticks); }));
    }

    /** Rivers of Resentment: 1 Styx, 2 Phlegethon, 3 Lethe, 4 Cocytus */
    public static void river(Location c, int which, int ticks) {
        send(c, bytes(49, o -> { loc(o, c); o.writeByte(which); o.writeInt(ticks); }));
    }

    public static void riverMark(org.bukkit.entity.Entity e, int which, int ticks) {
        send(e.getLocation(), bytes(50, o -> { o.writeInt(e.getEntityId()); o.writeByte(which); o.writeInt(ticks); }));
    }

    public static void onslaught(org.bukkit.entity.Entity target) {
        send(target.getLocation(), bytes(51, o -> o.writeInt(target.getEntityId())));
    }

    // ------------------------------------------------------------------ Corruption: Corrosion

    /** where acid ball `shot` is this tick (sent every tick it flies) */
    public static void acid(int shot, Location at) {
        send(at, bytes(52, o -> { o.writeInt(shot); loc(o, at); }));
    }

    /** the acid pool it bursts into: radius in blocks, lasting `ticks` */
    public static void acidPool(Location at, double radius, int ticks) {
        send(at, bytes(53, o -> { loc(o, at); o.writeFloat((float) radius); o.writeInt(ticks); }));
    }

    /** someone caught in the acid */
    public static void corrode(org.bukkit.entity.Entity e, int ticks) {
        send(e.getLocation(), bytes(54, o -> { o.writeInt(e.getEntityId()); o.writeInt(ticks); }));
    }

    // ------------------------------------------------------------------ shrine trials (70-73)

    /** 70: the trial as one player sees it (the HUD, the world's colour, the wall of light); raw bytes from Trial */
    public static void trialState(Player to, byte[] payload) {
        if (!hasMod(to)) return;
        byte[] out = new byte[payload.length + 1];
        out[0] = 70;
        System.arraycopy(payload, 0, out, 1, payload.length);
        to.sendPluginMessage(AuthorityPlugin.get(), CHANNEL, out);
    }

    /** 71: a one-off trial effect at `at` (kind, then its own numbers) */
    public static void trialFx(Location at, int kind, int rgb, float a, float b, float c) {
        send(at, bytes(71, o -> { o.writeByte(kind); loc(o, at); o.writeInt(rgb); o.writeFloat(a); o.writeFloat(b); o.writeFloat(c); }));
    }

    /** 71 with a second point (beams, streaks) */
    public static void trialFx2(Location at, Location to, int kind, int rgb, float a) {
        send(at, bytes(71, o -> { o.writeByte(kind); loc(o, at); o.writeInt(rgb); o.writeFloat(a); o.writeFloat(0); o.writeFloat(0); loc(o, to); }));
    }

    /** 72: what a trial creature looks like round its (invisible) body: type, colour and one extra number */
    public static void trialAura(org.bukkit.entity.Entity e, int type, int rgb, int extra) {
        send(e.getLocation(), bytes(72, o -> { o.writeInt(e.getEntityId()); o.writeByte(type); o.writeInt(rgb); o.writeInt(extra); }));
    }

    /** 72 for one player (someone who came into range late) */
    public static void trialAuraTo(Player to, org.bukkit.entity.Entity e, int type, int rgb, int extra) {
        if (!hasMod(to)) return;
        to.sendPluginMessage(AuthorityPlugin.get(), CHANNEL, bytes(72, o -> { o.writeInt(e.getEntityId()); o.writeByte(type); o.writeInt(rgb); o.writeInt(extra); }));
    }

    /** 73: a trial creature's state: 0 calm, 1 hurt, 2 winding up, 3 enraged, 4 dying */
    public static void trialMobState(org.bukkit.entity.Entity e, int state) {
        send(e.getLocation(), bytes(73, o -> { o.writeInt(e.getEntityId()); o.writeByte(state); }));
    }

    /** 74: which client locks are on (bit 1 fog can't be thinned, bit 2 no fullbright) */
    public static void locks(Player to, boolean fog, boolean bright) {
        if (!hasMod(to)) return;
        to.sendPluginMessage(AuthorityPlugin.get(), CHANNEL, bytes(74, o -> o.writeByte((fog ? 1 : 0) | (bright ? 2 : 0))));
    }

    /** 75: the world dissolving round you (1: it comes apart into light, `ticks` long, ending in a white-out;
     *  2: you arrive somewhere, the light settling back into a world) */
    public static void veil(Player to, int phase, int rgb, int ticks) {
        if (!hasMod(to)) return;
        to.sendPluginMessage(AuthorityPlugin.get(), CHANNEL, bytes(75, o -> { o.writeByte(phase); o.writeInt(rgb); o.writeInt(ticks); }));
    }
}
