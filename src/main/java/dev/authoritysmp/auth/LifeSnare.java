package dev.authoritysmp.auth;

import dev.authoritysmp.core.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.*;

/**
 * Berry Snare (Path of Verdancy, an extension of Vine Grasp): sweet berries a Verdancy player plants grow into full
 * bushes at once that hold enemies like cobwebs and poison them while they're stuck. They wither after 30s.
 *
 * They're as tough as cobwebs: breaking one takes holding the attack for a while (the mod slows the digging and says
 * when it's done, packet 8; the server checks the time). Shears don't help, and the berries can't be picked off.
 */
public final class LifeSnare implements Listener {
    /** snare block -> [owner uuid, time it withers (ms)] */
    static final Map<Block, Object[]> SNARES = new HashMap<>();

    @EventHandler(ignoreCancelled = true)
    public void plant(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        Block b = e.getBlockPlaced();
        if (b.getType() != Material.SWEET_BERRY_BUSH) return;
        if (!D.isAuth(p, 4) || !D.skill(p, "life.skill.berrysnare") || !D.enabled(p, "life.berrysnare")) return;
        if (!D.elixirGt(p, 4)) return;
        D.takeElixir(p, 5);
        Sched.later(1, () -> {
            if (b.getType() != Material.SWEET_BERRY_BUSH) return;
            if (b.getBlockData() instanceof Ageable ag) {
                ag.setAge(ag.getMaximumAge());
                b.setBlockData(ag);
            }
            SNARES.put(b, new Object[]{p.getUniqueId(), System.currentTimeMillis() + 30000});
            ModNet.snare(b, true);
            Location c = b.getLocation().add(0.5, 0.5, 0.5);
            Fx.sound("block.sweet_berry_bush.place", 1, 0.7, c);
            Fx.sound("block.roots.place", 1, 0.8, c);
            Fx.draw(12, Particle.BLOCK, c, U.vec(0.3, 0.3, 0.3), 0, Material.SWEET_BERRY_BUSH.createBlockData(), false);
            Fx.dust(8, Fx.rgb(180, 30, 50), 1, c, U.vec(0.3, 0.3, 0.3), 0, false);
        });
    }

    static void tick() {
        if (SNARES.isEmpty()) return;
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<Block, Object[]>> it = SNARES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Block, Object[]> en = it.next();
            Block b = en.getKey();
            if (b.getType() != Material.SWEET_BERRY_BUSH) { it.remove(); ModNet.snare(b, false); continue; }
            if (now > (Long) en.getValue()[1]) {
                it.remove();
                ModNet.snare(b, false);
                Location c = b.getLocation().add(0.5, 0.4, 0.5);
                b.setType(Material.AIR);
                Fx.draw(10, Particle.BLOCK, c, U.vec(0.3, 0.3, 0.3), 0, Material.SWEET_BERRY_BUSH.createBlockData(), false);
                Fx.sound("block.sweet_berry_bush.break", 0.8, 0.7, c);
                continue;
            }
            Player owner = Bukkit.getPlayer((UUID) en.getValue()[0]);
            BoundingBox box = BoundingBox.of(b);
            for (Entity e : b.getWorld().getNearbyEntities(box)) {
                if (!(e instanceof LivingEntity) || e == owner || (owner != null && !Life.valid(owner, e))) continue;
                // stuck like a cobweb: barely moves sideways, barely falls
                Vector v = e.getVelocity();
                e.setVelocity(new Vector(v.getX() * 0.25, Math.min(v.getY(), 0) * 0.05, v.getZ() * 0.25));
                e.setFallDistance(0);
                U.potion(e, PotionEffectType.POISON, 1, 40);
                U.potion(e, PotionEffectType.SLOWNESS, 4, 10);
                if (now % 1000 < 50) Fx.dust(3, Fx.rgb(160, 20, 40), 1, e.getLocation().add(0, 0.5, 0), U.vec(0.25, 0.3, 0.25), 0, false);
            }
        }
    }

    // ------------------------------------------------------------------ tough as a cobweb

    /** how long breaking one takes (ticks): a sword cuts through faster, anything else (shears too) is slow */
    static int digTicks(Player p) {
        String m = p.getInventory().getItemInMainHand().getType().name();
        return m.endsWith("_SWORD") ? 30 : 60;
    }

    /** who started digging which snare, and when (ms) */
    static final Map<UUID, Object[]> DIG = new HashMap<>();

    @EventHandler
    public void startDig(org.bukkit.event.block.BlockDamageEvent e) {
        if (!SNARES.containsKey(e.getBlock())) return;
        DIG.put(e.getPlayer().getUniqueId(), new Object[]{e.getBlock(), System.currentTimeMillis()});
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.LOW, ignoreCancelled = true)
    public void breakSnare(org.bukkit.event.block.BlockBreakEvent e) {
        if (!SNARES.containsKey(e.getBlock()) || e.getPlayer().getGameMode() == GameMode.CREATIVE) return;
        // not like this: the bush comes off only once the mod says the digging is done
        e.setCancelled(true);
    }

    /** packet 8: this player finished digging the snare at x y z */
    public static void dug(Player p, int x, int y, int z) {
        Block b = p.getWorld().getBlockAt(x, y, z);
        if (!SNARES.containsKey(b) || b.getType() != Material.SWEET_BERRY_BUSH) return;
        if (p.getLocation().distanceSquared(b.getLocation().add(0.5, 0.5, 0.5)) > 49) return;
        if (p.getGameMode() != GameMode.CREATIVE) {
            Object[] d = DIG.get(p.getUniqueId());
            if (d == null || !b.equals(d[0])) return;
            long held = System.currentTimeMillis() - (Long) d[1];
            if (held < digTicks(p) * 50L * 0.7) return;
        }
        DIG.remove(p.getUniqueId());
        SNARES.remove(b);
        ModNet.snare(b, false);
        Location c = b.getLocation().add(0.5, 0.4, 0.5);
        b.setType(Material.AIR);
        Fx.draw(14, Particle.BLOCK, c, U.vec(0.3, 0.3, 0.3), 0, Material.SWEET_BERRY_BUSH.createBlockData(), false);
        Fx.sound("block.sweet_berry_bush.break", 1, 0.6, c);
    }

    /** the berries can't be picked off a snare */
    @EventHandler(ignoreCancelled = true)
    public void harvest(org.bukkit.event.player.PlayerHarvestBlockEvent e) {
        if (SNARES.containsKey(e.getHarvestedBlock())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void pick(org.bukkit.event.player.PlayerInteractEvent e) {
        if (e.getClickedBlock() != null && e.getAction() == org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK && SNARES.containsKey(e.getClickedBlock())
                && e.getClickedBlock().getBlockData() instanceof Ageable) e.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);
    }

    /** someone coming into range or joining sees the snares as tough too */
    @EventHandler
    public void join(org.bukkit.event.player.PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Sched.later(40, () -> { if (p.isOnline()) for (Block b : SNARES.keySet()) if (b.getWorld() == p.getWorld()) ModNet.snareTo(p, b); });
    }

    @EventHandler
    public void world(org.bukkit.event.player.PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        Sched.later(10, () -> { if (p.isOnline()) for (Block b : SNARES.keySet()) if (b.getWorld() == p.getWorld()) ModNet.snareTo(p, b); });
    }

    public static void enable() {
        Sched.timer(1, 1, LifeSnare::tick);
    }
}
