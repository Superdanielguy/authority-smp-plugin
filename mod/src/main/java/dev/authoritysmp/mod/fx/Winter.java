package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;

/**
 * Absolute Zero's winter round you (78 from the server: how deep, 0..1, for a while; sent again while it lasts;
 * 79: the moment it hits absolute zero). Snow comes down round you heavier and heavier, the fog closes in until the
 * world is a white wall a few blocks off (FogRendererMixin reads {@link #fog}), and frost creeps in at the edges of
 * your sight. At absolute zero everything flashes white.
 */
public final class Winter {
	private Winter() {}

	static float level, target;
	static int left;
	static float flash;

	public static void set(float depth, int ticks) {
		target = Math.max(0, Math.min(1, depth));
		left = Math.max(left, ticks);
	}

	public static void flash() {
		flash = 1;
		ScreenFx.addShake(1.2f);
	}

	/** how far the winter's fog has closed in (0 none .. 1 a white wall a few blocks away) */
	public static float fog() { return level; }

	public static void reset() { level = target = flash = 0; left = 0; }

	public static void tick() {
		if (left > 0) left--;
		else target = 0;
		level += (target - level) * (target > level ? 0.05f : 0.03f);
		if (level < 0.003f) level = 0;
		flash = Math.max(0, flash - 0.04f);
		if (flash > 0) ScreenFx.holdVignette(0.9f * flash, 0xEAF8FF);
		if (level <= 0) return;
		ScreenFx.holdVignette(0.15f + 0.3f * level, 0xBFE8FF);
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || mc.isPaused()) return;
		RandomSource r = mc.level.getRandom();
		double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
		// the snowfall: a little at first, a blizzard at the end
		int n = (int) (6 + level * level * 70);
		for (int i = 0; i < n; i++) {
			double x = px + (r.nextDouble() - 0.5) * 28, z = pz + (r.nextDouble() - 0.5) * 28, y = py + 2 + r.nextDouble() * 12;
			double wind = 0.05 + level * 0.12;
			mc.level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, wind * (r.nextDouble() - 0.3), -0.08 - r.nextDouble() * 0.1, wind * (r.nextDouble() - 0.5));
		}
		if (level > 0.4) {
			int m = (int) ((level - 0.4) * 30);
			for (int i = 0; i < m; i++) {
				double x = px + (r.nextDouble() - 0.5) * 16, z = pz + (r.nextDouble() - 0.5) * 16, y = py + r.nextDouble() * 4;
				mc.level.addParticle(ParticleTypes.WHITE_ASH, x, y, z, 0.2 * (r.nextDouble() - 0.5), 0, 0.2 * (r.nextDouble() - 0.5));
			}
		}
	}
}
