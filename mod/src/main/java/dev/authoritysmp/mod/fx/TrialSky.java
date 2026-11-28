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

	static int kind() { return TrialHud.skyShown == 0 ? 1 : TrialHud.skyShown; }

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
			if (a == EnvironmentAttributes.FOG_START_DISTANCE && v instanceof Float f) return f + (120f - f) * k;
			if (a == EnvironmentAttributes.FOG_END_DISTANCE && v instanceof Float f) return f + (420f - f) * k;
			if (a == EnvironmentAttributes.SKY_FOG_END_DISTANCE && v instanceof Float f) return f + (640f - f) * k;
			if (a == EnvironmentAttributes.CLOUD_FOG_END_DISTANCE && v instanceof Float f) return f + (640f - f) * k;
		} catch (RuntimeException ignored) {}
		return v;
	}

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

	static final int RING = 72;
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

	static void place(net.minecraft.client.multiplayer.ClientLevel level, BlockPos p, BlockState s) {
		if (!WAS.containsKey(p)) WAS.put(p, level.getBlockState(p));
		MINE.put(p, s);
		level.setBlock(p, s, 2);
	}

	public static void tick(Minecraft mc) {
		var level = mc.level;
		if (level == null) { WAS.clear(); MINE.clear(); built = false; todo = null; return; }
		age++;
		boolean want = TrialHud.skyK > 0.3f && TrialHud.center != null && TrialHud.sky > 0;
		if (want && todo == null && !built) {
			// the columns from the wall outwards
			int cx = (int) Math.floor(TrialHud.center.x), cz = (int) Math.floor(TrialHud.center.z);
			int r0 = (int) TrialHud.radius + 1, r1 = r0 + RING;
			todo = new ArrayList<>();
			for (int x = -r1; x <= r1; x++) for (int z = -r1; z <= r1; z++) {
				int d2 = x * x + z * z;
				if (d2 >= r0 * r0 && d2 <= r1 * r1) todo.add(new int[]{cx + x, cz + z});
			}
			todo.sort((a, b) -> Integer.compare((a[0] - cx) * (a[0] - cx) + (a[1] - cz) * (a[1] - cz), (b[0] - cx) * (b[0] - cx) + (b[1] - cz) * (b[1] - cz)));
			at = 0;
		}
		if (want && todo != null) {
			int floor = (int) Math.floor(TrialHud.center.y) - 1;
			int k = kind();
			BlockState[] flowers = k == 3 ? new BlockState[]{Blocks.WITHER_ROSE.defaultBlockState(), Blocks.DEAD_BUSH.defaultBlockState(), Blocks.ALLIUM.defaultBlockState()}
					: k == 4 ? new BlockState[]{Blocks.POPPY.defaultBlockState(), Blocks.ORANGE_TULIP.defaultBlockState(), Blocks.RED_TULIP.defaultBlockState()}
					: new BlockState[]{Blocks.DANDELION.defaultBlockState(), Blocks.POPPY.defaultBlockState(), Blocks.CORNFLOWER.defaultBlockState(),
					Blocks.OXEYE_DAISY.defaultBlockState(), Blocks.AZURE_BLUET.defaultBlockState()};
			int n = 0;
			while (at < todo.size() && n++ < 1200) {
				int[] c = todo.get(at++);
				BlockPos fp = new BlockPos(c[0], floor, c[1]);
				BlockState f = level.getBlockState(fp);
				if (f.isAir() || f.is(Blocks.BARRIER)) place(level, fp, Blocks.GRASS_BLOCK.defaultBlockState());
				BlockPos tp = fp.above();
				if (!level.getBlockState(tp).isAir()) continue;
				long h = hash(c[0], c[1]);
				int roll = (int) Math.floorMod(h, 1000);
				if (roll < 240) place(level, tp, Blocks.SHORT_GRASS.defaultBlockState());
				else if (roll < 275 && level.getBlockState(tp.above()).isAir()) {
					place(level, tp, Blocks.TALL_GRASS.defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
					place(level, tp.above(), Blocks.TALL_GRASS.defaultBlockState().setValue(net.minecraft.world.level.block.DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
				} else if (roll < 305) place(level, tp, flowers[(int) Math.floorMod(h >>> 20, flowers.length)]);
			}
			if (at >= todo.size()) { todo = null; built = true; }
		}
		// the server sent a chunk again: put the plains back on it
		if (want && built && age % 60 == 0 && !MINE.isEmpty()) {
			int checked = 0;
			for (var e : MINE.entrySet()) {
				if (checked++ > 60) break;
				if (level.getBlockState(e.getKey()) != e.getValue()) { built = false; break; }
			}
			if (!built) { for (var e : MINE.entrySet()) level.setBlock(e.getKey(), e.getValue(), 2); built = true; }
		}
		// it's over: the white comes back
		if (!want && (built || todo != null || !WAS.isEmpty())) {
			int n = 0;
			var it = WAS.entrySet().iterator();
			while (it.hasNext() && n++ < 1500) {
				var e = it.next();
				if (level.getBlockState(e.getKey()) == MINE.get(e.getKey())) level.setBlock(e.getKey(), e.getValue(), 2);
				it.remove();
			}
			if (WAS.isEmpty()) { MINE.clear(); built = false; todo = null; }
		}
	}
}
