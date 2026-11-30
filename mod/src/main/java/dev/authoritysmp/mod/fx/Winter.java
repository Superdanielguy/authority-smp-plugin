package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Absolute Zero's eternal winter, as this player sees it (78 from the server: its centre, how far it has spread, how
 * deep it is, kept up while it lasts; ticks 0 = it's over; 79: the moment it hits absolute zero).
 *
 * As the frost front rolls past you a wall of blowing snow goes by; behind it the land round you is buried in snow
 * (snow laid on the ground, here in your game only: nothing in the world changes), grass and leaves go white
 * (BiomeColorsMixin), real snow falls harder and harder (WeatherMixin), the fog closes in to a white wall
 * (FogRendererMixin) and frost creeps in at the edges of your sight. When it's over the snow melts away again.
 */
public final class Winter {
	private Winter() {}

	static double cx, cz;
	static float radius, depth, level, flash, whiteout;
	static boolean wasInside;
	static int age;
	static int left;
	static boolean on;

	/** snow this game laid, and what was there before */
	static final Map<Long, BlockState> LAID = new HashMap<>();
	static final Set<Long> DONE = new HashSet<>();
	static final List<int[]> RING = new ArrayList<>();
	static int cursor, ox, oz, thawing;
	static final int COVER = 56;

	static {
		for (int x = -COVER; x <= COVER; x++) for (int z = -COVER; z <= COVER; z++) if (x * x + z * z <= COVER * COVER) RING.add(new int[]{x, z});
		RING.sort((a, b) -> Integer.compare(a[0] * a[0] + a[1] * a[1], b[0] * b[0] + b[1] * b[1]));
	}

	public static void set(double x, double z, float r, float d, int ticks) {
		cx = x; cz = z; radius = r; depth = Math.max(0, Math.min(1, d));
		if (ticks <= 0) { end(); return; }
		left = Math.max(left, ticks);
		on = true;
		thawing = 0;
	}

	public static void flash() {
		flash = 1;
		ScreenFx.addShake(1.4f);
	}

	static void end() { on = false; left = 0; depth = 0; thawing = 1; }

	public static boolean inside(double x, double z) {
		if (!on && level <= 0) return false;
		double dx = x - cx, dz = z - cz;
		return dx * dx + dz * dz <= (double) radius * radius;
	}

	/** how white the grass and leaves at x z are (0..1) */
	public static float white(double x, double z) { return on && level > 0.05f && inside(x, z) ? 1f : 0f; }

	/** how heavy the snowfall is where you are (0..1) */
	public static float rain() { return level; }

	/** how far the winter's fog has closed in (0 none .. 1 a white wall a few blocks away) */
	public static float fog() { return level; }

	public static void reset() { LAID.clear(); DONE.clear(); on = false; level = depth = flash = whiteout = 0; left = 0; thawing = 0; wasInside = false; }

	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (left > 0 && --left == 0) end();
		float target = 0;
		if (on && mc.player != null) {
			double dx = mc.player.getX() - cx, dz = mc.player.getZ() - cz, d = Math.sqrt(dx * dx + dz * dz);
			target = depth * (d <= radius ? 1f : (float) Math.max(0, 1 - (d - radius) / 64));
		}
		level += (target - level) * (target > level ? 0.04f : 0.025f);
		if (level < 0.003f) level = 0;
		flash = Math.max(0, flash - 0.025f);
		whiteout = Math.max(0, whiteout - 0.035f);
		ClientLevel w = mc.level;
		if (w == null || mc.player == null) return;
		// the front rolling over you: a whiteout and a shudder
		boolean in = on && inside(mc.player.getX(), mc.player.getZ());
		if (in && !wasInside && radius > 10) { whiteout = 0.85f; ScreenFx.addShake(1.0f); }
		wasInside = in;
		if (thawing > 0) { thaw(w); return; }
		if (level <= 0) return;
		if (mc.isPaused()) return;
		age++;
		front(mc, w);
		cover(mc, w);
		air(mc, w);
		RandomSource r = w.getRandom();
		double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
		// blowing snow close round you, on top of the real snowfall
		int n = (int) (level * level * 40);
		for (int i = 0; i < n; i++) {
			double x = px + (r.nextDouble() - 0.5) * 24, z = pz + (r.nextDouble() - 0.5) * 24, y = py + r.nextDouble() * 6;
			double wind = 0.08 + level * 0.18;
			w.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, wind, -0.03 - r.nextDouble() * 0.06, wind * (r.nextDouble() - 0.5));
		}
	}

	/** the frost front: a towering wall of mist and blowing snow at the winter's edge, rolling outward */
	static void front(Minecraft mc, ClientLevel w) {
		double dx = mc.player.getX() - cx, dz = mc.player.getZ() - cz, d = Math.sqrt(dx * dx + dz * dz);
		if (Math.abs(d - radius) > 140 || radius < 8 || radius >= 511) return;
		RandomSource r = w.getRandom();
		double a0 = Math.atan2(dz, dx), span = 110.0 / Math.max(radius, 1);
		int n = Math.abs(d - radius) < 50 ? 150 : 70;
		for (int i = 0; i < n; i++) {
			double a = a0 + (r.nextDouble() - 0.5) * 2 * span;
			double rr = radius + (r.nextDouble() - 0.7) * 6;
			double x = cx + Math.cos(a) * rr, z = cz + Math.sin(a) * rr;
			int top = w.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
			double ox = Math.cos(a), oz = Math.sin(a);
			int kind = i % 5;
			if (kind == 0) w.addParticle(ParticleTypes.CLOUD, x, top + r.nextDouble() * 22, z, ox * 0.35, 0.01, oz * 0.35);
			else if (kind == 1) w.addParticle(ParticleTypes.WHITE_SMOKE, x, top + r.nextDouble() * 16, z, ox * 0.2, 0.02, oz * 0.2);
			else if (kind == 2) w.addParticle(ParticleTypes.SNOWFLAKE, x, top + 0.2 + r.nextDouble() * 1.2, z, ox * 0.4, 0.0, oz * 0.4); // frost racing over the ground
			else w.addParticle(ParticleTypes.SNOWFLAKE, x, top + r.nextDouble() * 26, z, ox * 0.3, -0.05, oz * 0.3);
		}
	}

	/** the air in the winter: diamond dust glinting, and your breath fogging in front of you */
	static void air(Minecraft mc, ClientLevel w) {
		if (!inside(mc.player.getX(), mc.player.getZ())) return;
		RandomSource r = w.getRandom();
		double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
		int n = (int) (2 + level * 8);
		for (int i = 0; i < n; i++)
			w.addParticle(ParticleTypes.END_ROD, px + (r.nextDouble() - 0.5) * 14, py + r.nextDouble() * 5, pz + (r.nextDouble() - 0.5) * 14,
					(r.nextDouble() - 0.5) * 0.01, -0.005, (r.nextDouble() - 0.5) * 0.01);
		if (level > 0.2f && age % 34 == 0) {
			var look = mc.player.getLookAngle();
			double ex = mc.player.getEyePosition().x + look.x * 0.45, ey = mc.player.getEyePosition().y - 0.12 + look.y * 0.45, ez = mc.player.getEyePosition().z + look.z * 0.45;
			for (int i = 0; i < 3; i++)
				w.addParticle(ParticleTypes.WHITE_SMOKE, ex, ey, ez, look.x * 0.03 + (r.nextDouble() - 0.5) * 0.01, 0.005, look.z * 0.03 + (r.nextDouble() - 0.5) * 0.01);
		}
	}

	/** bury the land round you in snow, a few hundred columns a tick, nearest first */
	static void cover(Minecraft mc, ClientLevel w) {
		if (level < 0.12f) return;
		int px = mc.player.getBlockX(), pz = mc.player.getBlockZ();
		if (Math.abs(px - ox) > 8 || Math.abs(pz - oz) > 8) { ox = px; oz = pz; cursor = 0; }
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		int budget = 500;
		while (budget-- > 0 && cursor < RING.size()) {
			int[] o = RING.get(cursor++);
			int x = ox + o[0], z = oz + o[1];
			if (!inside(x + 0.5, z + 0.5)) continue;
			long col = (((long) x) << 32) ^ (z & 0xffffffffL);
			if (!DONE.add(col)) continue;
			int y = w.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
			m.set(x, y, z);
			BlockState at = w.getBlockState(m);
			BlockState below = w.getBlockState(m.below());
			boolean plant = !at.isAir() && at.canBeReplaced() && at.getFluidState().isEmpty();
			if (!at.isAir() && !plant) continue;
			if (!(below.isFaceSturdy(w, m.below(), Direction.UP) || below.is(BlockTags.LEAVES))) continue;
			if (below.is(Blocks.ICE) || below.is(Blocks.PACKED_ICE) || below.is(Blocks.BLUE_ICE)) continue;
			LAID.put(m.asLong(), at);
			w.setBlock(m.immutable(), Blocks.SNOW.defaultBlockState(), 2 | 16);
		}
	}

	/** the winter's over: the snow melts away, a few hundred blocks a tick */
	static void thaw(ClientLevel w) {
		int budget = 800;
		Iterator<Map.Entry<Long, BlockState>> it = LAID.entrySet().iterator();
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		RandomSource r = w.getRandom();
		while (budget-- > 0 && it.hasNext()) {
			Map.Entry<Long, BlockState> e = it.next();
			it.remove();
			m.set(BlockPos.of(e.getKey()));
			// only if it's still our snow (the server may have put something else there since)
			if (!w.getBlockState(m).is(Blocks.SNOW)) continue;
			w.setBlock(m.immutable(), e.getValue(), 2 | 16);
			if (r.nextInt(12) == 0) w.addParticle(ParticleTypes.FALLING_WATER, m.getX() + r.nextDouble(), m.getY() + 0.1, m.getZ() + r.nextDouble(), 0, 0, 0);
		}
		if (LAID.isEmpty()) {
			// redraw everything the winter touched, so no grass or leaves stay white
			Set<Long> sections = new HashSet<>();
			for (long col : DONE) {
				int x = (int) (col >> 32), z = (int) col;
				int y = w.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
				for (int dy = -1; dy <= 1; dy++) sections.add(BlockPos.asLong(x >> 4, (y >> 4) + dy, z >> 4));
			}
			for (long sc : sections) w.setSectionDirtyWithNeighbors(BlockPos.getX(sc), BlockPos.getY(sc), BlockPos.getZ(sc));
			DONE.clear();
			thawing = 0;
		}
	}
}
