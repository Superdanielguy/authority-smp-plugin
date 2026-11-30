package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;

/**
 * Absolute Zero slows time for whoever is caught in it (80 from the server: how fast time runs for you, 1 normal ..
 * 0.05 all but stopped, kept up while it lasts). The game on this player's side runs at that speed: they move, swing,
 * fall and see the world go by slower and slower, until at absolute zero everything all but stands still. The caster
 * and anyone outside keep normal time. When it lets go, time comes back to whatever the server runs at.
 */
public final class SlowTime {
	private SlowTime() {}

	static float rate = 1, applied = 1;
	static int left;
	/** the server's own tick rate, from before the slowing started */
	static float base = -1;

	public static void set(float r, int ticks) {
		rate = Math.max(0.05f, Math.min(1f, r));
		left = Math.max(left, ticks);
	}

	public static void reset() { rate = 1; applied = 1; left = 0; base = -1; }

	/** called every client tick (in slowed time those come slower, so the count runs in slowed ticks: fine) */
	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		var trm = mc.level.tickRateManager();
		if (left > 0 && --left == 0) rate = 1;
		if (rate >= 0.999f && applied >= 0.999f) {
			if (base > 0) { trm.setTickRate(base); base = -1; }
			return;
		}
		if (base < 0) base = trm.tickrate();
		// ease toward the target so it never jumps
		applied += (rate - applied) * 0.35f;
		if (Math.abs(applied - 1) < 0.01f && rate >= 0.999f) applied = 1;
		trm.setTickRate(Math.max(1f, base * applied));
	}
}
