package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A Spirit World trial's meadow, as those sealed in it see it: a real overworld sky over it (the camera's environment
 * values swapped for a day's: sky, fog, clouds, sun), plains-green grass instead of the realm's white, and the plains
 * running on past the wall to the horizon (client-side grass only these players see; the server's meadow ends at the
 * wall, and it's all put back when the trial ends).
 */
public final class TrialSky {
	private TrialSky() {}

	/** every meadow is a clear overworld day (the darker skies didn't look like Minecraft) */
	static int kind() { return 1; }

	public static boolean realSky() { return TrialHud.skyK > 0.12f; }

	static int lerp(int a, int b, float k) {
		int aa = (a >>> 24) & 255, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
		int ba = (b >>> 24) & 255, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
		return ((int) (aa + (ba - aa) * k) << 24) | ((int) (ar + (br - ar) * k) << 16) | ((int) (ag + (bg - ag) * k) << 8) | (int) (ab + (bb - ab) * k);
	}

	static int sky(int k) { return k == 3 ? 0xFF1A0A2A : k == 4 ? 0xFF4A1E10 : 0xFF78A7FF; }
	static int fog(int k) { return k == 3 ? 0xFF2E1640 : k == 4 ? 0xFFB4541E : 0xFFC0D8FF; }
	static int cloud(int k) { return k == 3 ? 0x8846305A : k == 4 ? 0xAA60301A : 0xCCFFFFFF; }
	static float sun(int k) { return k == 3 ? 180f : k == 4 ? 82f : 20f; }

	/** the camera's environment values while under the meadow's sky */
	public static Object override(EnvironmentAttribute<?> a, Object v) {
		float k = TrialHud.skyK;
		if (k <= 0 || v == null) return v;
		int kd = kind();
		try {
			if (a == EnvironmentAttributes.SKY_COLOR && v instanceof Integer i) return lerp(i | 0xFF000000, sky(kd), k) & 0xFFFFFF | (i & 0xFF000000);
			if (a == EnvironmentAttributes.FOG_COLOR && v instanceof Integer i) return lerp(i | 0xFF000000, fog(kd), k) & 0xFFFFFF | (i & 0xFF000000);
			if (a == EnvironmentAttributes.CLOUD_COLOR && v instanceof Integer i) return lerp(i, cloud(kd), k);
			if (a == EnvironmentAttributes.SKY_LIGHT_COLOR && v instanceof Integer i) return lerp(i | 0xFF000000, kd == 3 ? 0xFF9A88C8 : kd == 4 ? 0xFFFFC890 : 0xFFFFFFFF, k) & 0xFFFFFF | (i & 0xFF000000);
			if (a == EnvironmentAttributes.SUNRISE_SUNSET_COLOR && v instanceof Integer i) return kd == 4 ? lerp(i, 0xCCFF6A20, k) : lerp(i, 0x00000000, k);
			if (a == EnvironmentAttributes.STAR_BRIGHTNESS && v instanceof Float f) return f + ((kd == 1 ? 0f : 0.9f) - f) * k;
			if (k > 0.5f) {
				if (a == EnvironmentAttributes.SUN_ANGLE && v instanceof Float) return sun(kd);
				if (a == EnvironmentAttributes.MOON_ANGLE && v instanceof Float) return sun(kd) + 180f;
				if (a == EnvironmentAttributes.STAR_ANGLE && v instanceof Float) return sun(kd);
			}
			if (a == EnvironmentAttributes.FOG_START_DISTANCE && v instanceof Float f) return f + (fogStart() - f) * k;
			if (a == EnvironmentAttributes.FOG_END_DISTANCE && v instanceof Float f) return f + (fogEnd() - f) * k;
			if (a == EnvironmentAttributes.SKY_FOG_END_DISTANCE && v instanceof Float f) return f + (640f - f) * k;
			if (a == EnvironmentAttributes.CLOUD_FOG_END_DISTANCE && v instanceof Float f) return f + (640f - f) * k;
		} catch (RuntimeException ignored) {}
		return v;
	}

	/** overworld-like fog that has fully swallowed the land before its far edge, so it runs on to the horizon */
	public static float fogStart() { return (float) Math.max(30, (TrialHud.radius + RING) * 0.35); }
	public static float fogEnd() { return (float) (TrialHud.radius + RING - 10); }

	static boolean near(BlockPos pos) {
		if (TrialHud.skyK <= 0 || TrialHud.center == null) return false;
		double dx = pos.getX() + 0.5 - TrialHud.center.x, dz = pos.getZ() + 0.5 - TrialHud.center.z;
		double r = TrialHud.radius + RING + 8;
		return dx * dx + dz * dz <= r * r;
	}

	public static int grass(BlockPos pos) {
		if (!near(pos)) return 0;
		int k = kind();
		return k == 3 ? 0x6E5E7C : k == 4 ? 0xA8A048 : 0x91BD59;
	}

	public static int foliage(BlockPos pos) {
		if (!near(pos)) return 0;
		int k = kind();
		return k == 3 ? 0x5A4A68 : k == 4 ? 0x8A8A30 : 0x77AB2F;
	}

	// ------------------------------------------------------------------ the plains past the wall (only on this client)

	static final int RING = 96;
	static final Map<BlockPos, BlockState> WAS = new HashMap<>();
	static final Map<BlockPos, BlockState> MINE = new HashMap<>();
	static List<int[]> todo;
	static int at, age;
	static boolean built;

	static long hash(int x, int z) {
		long h = x * 73856093L ^ z * 19349663L;
		h ^= h >>> 13;
		h *= 0x5DEECE66DL;
		return h ^ (h >>> 17);
	}

	/** every position we've put something at, in order, so they can all be checked again and again */
	static final List<BlockPos> LIST = new ArrayList<>();
	static int verify;

	/** puts a block on this client only (now if its chunk is here, otherwise as soon as the chunk arrives) */
	static void place(net.minecraft.client.multiplayer.ClientLevel level, BlockPos p, BlockState s) {
		if (MINE.put(p, s) == null) LIST.add(p);
		if (!level.hasChunkAt(p)) return;
		if (!WAS.containsKey(p)) WAS.put(p, level.getBlockState(p));
		level.setBlock(p, s, 2);
	}

	/** a few thousand at a time: anything missing (its chunk arrived late, or was sent again) goes back */
	static void verify(net.minecraft.client.multiplayer.ClientLevel level) {
		if (LIST.isEmpty()) return;
		for (int n = 0; n < 2500; n++) {
			if (verify >= LIST.size()) verify = 0;
			BlockPos p = LIST.get(verify++);
			if (!level.hasChunkAt(p)) continue;
			BlockState want = MINE.get(p), now = level.getBlockState(p);
			if (want == null || now == want) continue;
			if (!WAS.containsKey(p)) WAS.put(p, now);
			level.setBlock(p, want, 2);
		}
	}

	static BlockState lower(net.minecraft.world.level.block.Block b) {
		return b.defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER);
	}

	static BlockState upper(net.minecraft.world.level.block.Block b) {
		return b.defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
	}

	static void tall(net.minecraft.client.multiplayer.ClientLevel level, BlockPos p, net.minecraft.world.level.block.Block b) {
		place(level, p, lower(b));
		place(level, p.above(), upper(b));
	}

	/** a pond's middle in each 34-block cell (or none), and how wide it is */
	static double[] pond(int x, int z) {
		int gx = Math.floorDiv(x, 34), gz = Math.floorDiv(z, 34);
		double best = 99, br = 0;
		for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
			long h = hash(gx + ox + 7001, gz + oz - 3001);
			if (Math.floorMod(h, 100) > 34) continue;
			double px = (gx + ox) * 34 + 6 + Math.floorMod(h >>> 8, 22), pz = (gz + oz) * 34 + 6 + Math.floorMod(h >>> 16, 22);
			double r = 2.5 + Math.floorMod(h >>> 24, 20) / 10.0;
			double wob = 1 + (noise(x / 3.0 + ox * 9, z / 3.0 + oz * 9) - 0.5) * 0.5;
			double d = Math.hypot(x - px, z - pz) / wob;
			if (d - r < best - br) { best = d; br = r; }
		}
		return new double[]{best, br};
	}

	/** smooth value noise, 0..1 */
	static double noise(double x, double z) {
		int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
		double fx = x - x0, fz = z - z0;
		fx = fx * fx * (3 - 2 * fx);
		fz = fz * fz * (3 - 2 * fz);
		double a = (hash(x0, z0) & 1023) / 1023.0, b = (hash(x0 + 1, z0) & 1023) / 1023.0;
		double c = (hash(x0, z0 + 1) & 1023) / 1023.0, d = (hash(x0 + 1, z0 + 1) & 1023) / 1023.0;
		return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fz;
	}

	static double fbm(double x, double z) { return noise(x / 28, z / 28) * 0.6 + noise(x / 11 + 31, z / 11 - 17) * 0.3 + noise(x / 5 - 9, z / 5 + 3) * 0.1; }

	/** how high the land rises at a column past the wall: flat by the wall, gentle rolling hills further out */
	static int hill(int x, int z, double d, double r) {
		double rise = Math.max(0, Math.min(1, (d - r - 5) / 24));
		rise = rise * rise * (3 - 2 * rise);
		return (int) Math.round(rise * (1.5 + fbm(x, z) * 7));
	}

	static BlockState leaves(boolean birch) {
		BlockState s = (birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES).defaultBlockState();
		try { s = s.setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true); } catch (RuntimeException ignored) {}
		return s;
	}

	static void tree(net.minecraft.client.multiplayer.ClientLevel level, BlockPos base, long h) {
		boolean birch = (h >>> 7) % 5 == 0;
		int tall = 4 + (int) Math.floorMod(h >>> 11, 3);
		BlockState log = (birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG).defaultBlockState(), leaf = leaves(birch);
		for (int y = 0; y < tall; y++) place(level, base.above(y), log);
		int top = tall;
		for (int dy = -2; dy <= 1; dy++) {
			int rr = dy <= -1 ? 2 : 1;
			for (int dx = -rr; dx <= rr; dx++) for (int dz = -rr; dz <= rr; dz++) {
				if (Math.abs(dx) == rr && Math.abs(dz) == rr && (rr == 1 || ((h >>> (dx + 3 + dz * 5 + 20)) & 1) == 0)) continue;
				BlockPos p = base.above(top + dy).offset(dx, 0, dz);
				if (dx == 0 && dz == 0 && dy < 0) continue;
				if (level.getBlockState(p).isAir()) place(level, p, leaf);
			}
		}
	}

	public static void tick(Minecraft mc) {
		var level = mc.level;
		if (level == null) { WAS.clear(); MINE.clear(); LIST.clear(); built = false; todo = null; return; }
		age++;
		boolean want = TrialHud.skyK > 0.3f && TrialHud.center != null && TrialHud.sky > 0;
		double cxd = TrialHud.center == null ? 0 : TrialHud.center.x, czd = TrialHud.center == null ? 0 : TrialHud.center.z;
		if (want && todo == null && !built) {
			// every column past the meadow's own (the server's), from the wall outwards
			int cx = (int) Math.floor(cxd), cz = (int) Math.floor(czd);
			int r0 = (int) TrialHud.radius, r1 = r0 + RING;
			todo = new ArrayList<>();
			for (int x = -r1; x <= r1; x++) for (int z = -r1; z <= r1; z++) {
				int d2 = x * x + z * z;
				if (d2 > r0 * r0 && d2 <= r1 * r1) todo.add(new int[]{cx + x, cz + z});
			}
			todo.sort((a, b) -> Integer.compare((a[0] - cx) * (a[0] - cx) + (a[1] - cz) * (a[1] - cz), (b[0] - cx) * (b[0] - cx) + (b[1] - cz) * (b[1] - cz)));
			at = 0;
		}
		if (want && todo != null) {
			int floor = (int) Math.floor(TrialHud.center.y) - 1;
			BlockState[] flowers = {Blocks.DANDELION.defaultBlockState(), Blocks.POPPY.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState(),
					Blocks.OXEYE_DAISY.defaultBlockState(), Blocks.AZURE_BLUET.defaultBlockState()};
			BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState(), dirt = Blocks.DIRT.defaultBlockState();
			int n = 0;
			while (at < todo.size() && n++ < 700) {
				int[] c = todo.get(at++);
				double d = Math.hypot(c[0] + 0.5 - cxd, c[1] + 0.5 - czd);
				int hgt = hill(c[0], c[1], d, TrialHud.radius);
				BlockPos fp = new BlockPos(c[0], floor, c[1]);
				// the ground, rising into the hills
				boolean blocked = false;
				for (int y = 0; y <= hgt; y++) {
					BlockPos p = fp.above(y);
					BlockState was = level.getBlockState(p);
					if (!(was.isAir() || was.is(Blocks.BARRIER))) { blocked = true; break; }
					if (y > 0 && was.is(Blocks.BARRIER)) { blocked = true; break; }   // the wall
					place(level, p, y == hgt ? grass : dirt);
				}
				if (blocked) continue;
				BlockPos tp = fp.above(hgt + 1);
				if (!level.getBlockState(tp).isAir()) continue;
				long h = hash(c[0], c[1]);
				int roll = (int) Math.floorMod(h, 1000);
				boolean open = d > TrialHud.radius + 10;
				// ponds: water in a hollow, a ring of sand, sugar cane and lily pads
				double[] pd = open ? pond(c[0], c[1]) : new double[]{99, 0};
				if (pd[0] < pd[1]) {
					BlockPos sp = fp.above(hgt);
					place(level, sp, Blocks.WATER.defaultBlockState());
					if (pd[0] < pd[1] - 1.5) place(level, sp.below(), Blocks.WATER.defaultBlockState());
					if (roll < 70) place(level, sp.above(), Blocks.LILY_PAD.defaultBlockState());
					continue;
				}
				if (pd[0] < pd[1] + 1.3) {
					place(level, fp.above(hgt), roll < 600 ? Blocks.SAND.defaultBlockState() : grass);
					if (roll < 140) { place(level, tp, Blocks.SUGAR_CANE.defaultBlockState()); place(level, tp.above(), Blocks.SUGAR_CANE.defaultBlockState()); if (roll < 60) place(level, tp.above(2), Blocks.SUGAR_CANE.defaultBlockState()); }
					else if (roll < 300) place(level, tp, Blocks.SHORT_GRASS.defaultBlockState());
					continue;
				}
				// trees, now and then, in loose groves
				double grove = noise(c[0] / 18.0 + 300, c[1] / 18.0 - 140);
				if (open && roll < (grove > 0.6 ? 16 : 4)) { tree(level, tp, h); continue; }
				// mossy boulders
				if (open && roll >= 990 && roll < 993) {
					BlockState st = ((h >>> 5) & 1) == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
					place(level, tp, st);
					if (((h >>> 6) & 1) == 0) place(level, tp.east(), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
					if (((h >>> 7) & 1) == 0) place(level, tp.north(), st);
					if (((h >>> 8) & 3) == 0) place(level, tp.above(), Blocks.MOSSY_COBBLESTONE.defaultBlockState());
					continue;
				}
				// little bushes
				if (open && roll >= 980 && roll < 990) { place(level, tp, leaves((h >>> 9 & 3) == 0)); continue; }
				// flowers grow in patches (tall ones too), tall grass in clumps
				double patch = noise(c[0] / 7.0 + 50, c[1] / 7.0 - 20), clump = noise(c[0] / 4.0 - 70, c[1] / 4.0 + 11);
				boolean room = level.getBlockState(tp.above()).isAir();
				if (patch > 0.78 && roll < 160 && room) {
					net.minecraft.world.level.block.Block[] big = {Blocks.SUNFLOWER, Blocks.LILAC, Blocks.ROSE_BUSH, Blocks.PEONY};
					tall(level, tp, big[(int) Math.floorMod(Math.round(patch * 30) + c[1] / 11, big.length)]);
				} else if (patch > 0.7 && roll < 450) place(level, tp, flowers[(int) Math.floorMod(Math.round(patch * 40) + (c[0] / 9), flowers.length)]);
				else if (clump > 0.66 && roll < 620 && room) tall(level, tp, Blocks.TALL_GRASS);
				else if (roll < 420) place(level, tp, Blocks.SHORT_GRASS.defaultBlockState());
				else if (roll < 434) place(level, tp, flowers[(int) Math.floorMod(h >>> 20, flowers.length)]);
				else if (roll < 440) place(level, tp, Blocks.FERN.defaultBlockState());
			}
			if (at >= todo.size()) { todo = null; built = true; }
		}
		// anything missing goes back (chunks that arrived late, or were sent again)
		if (want && !LIST.isEmpty()) verify(level);
		if (want) butterflies(mc);
		// it's over: the white comes back
		if (!want && (built || todo != null || !WAS.isEmpty())) {
			int n = 0;
			var it = WAS.entrySet().iterator();
			while (it.hasNext() && n++ < 1500) {
				var e = it.next();
				if (level.getBlockState(e.getKey()) == MINE.get(e.getKey())) level.setBlock(e.getKey(), e.getValue(), 2);
				it.remove();
			}
			if (WAS.isEmpty()) { MINE.clear(); LIST.clear(); verify = 0; built = false; todo = null; }
		}
	}

	/** butterflies over the flowers round you, and the odd seed drifting on the air */
	static void butterflies(Minecraft mc) {
		if (mc.player == null || age % 3 != 0) return;
		var me = mc.player.position();
		int[] wings = {0xFFB43A, 0xF4F4FF, 0x7AB8FF, 0xFFE24A, 0xE05AA0};
		for (int i = 0; i < 2; i++) {
			var at = me.add(Effects.r(-18, 18), Effects.r(0.3, 2.5), Effects.r(-18, 18));
			int c = wings[(int) Effects.r(0, wings.length)];
			FxParticle q = Effects.p("drop", at, new net.minecraft.world.phys.Vec3(Effects.r(-0.06, 0.06), Effects.r(-0.02, 0.05), Effects.r(-0.06, 0.06)));
			if (q != null) q.color(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f).size(0.07f, 0.07f).fade(1f, 0.8f).life((int) Effects.r(12, 24));
		}
		if (age % 6 == 0) {
			var at = me.add(Effects.r(-14, 14), Effects.r(1, 6), Effects.r(-14, 14));
			FxParticle q = Effects.p("glow", at, new net.minecraft.world.phys.Vec3(Effects.r(0.01, 0.04), Effects.r(-0.005, 0.01), Effects.r(-0.01, 0.01)));
			if (q != null) q.color(1f, 1f, 0.92f).size(0.04f, 0.03f).fade(0.8f, 0f).life((int) Effects.r(60, 100)).unlit();
		}
	}
}
