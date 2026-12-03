package dev.authoritysmp.mod.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Unstable Generation's Mist: overworld, z -200,000 to -100,000 (its client mixins drew the world a chunk out there) */
public final class Mist {
	public static final int CHUNKS = 1;

	public static boolean in() {
		Minecraft mc = Minecraft.getInstance();
		Entity e = mc.getCameraEntity();
		if (e == null || mc.level == null || mc.level.dimension() != Level.OVERWORLD) return false;
		double z = e.getZ();
		return z >= -200000.0 && z <= -100000.0;
	}

	private Mist() {}
}
