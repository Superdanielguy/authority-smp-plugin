package dev.authoritysmp.mod;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

/**
 * On the Authority SMP server, fog and brightness can't be changed past vanilla: Sodium Extra's fog settings (atmospheric fog, water/lava/
 * blindness fog) are treated as vanilla there. On any other server, or in singleplayer, they work as normal.
 */
public final class ServerFog {
	/** got a packet from the AuthoritySMP plugin since joining */
	static volatile boolean seen;
	private static Object vanilla;
	private static boolean triedVanilla;

	/** what the server's admins switched on (74): fog can't be thinned, no fullbright; both on until told otherwise */
	static volatile boolean fogLock = true, brightLock = true;
	/** bumped when the locks change, so cached settings are rebuilt */
	public static volatile int version;

	static void init() {
		ClientPlayConnectionEvents.JOIN.register((h, s, mc) -> { seen = false; fogLock = true; brightLock = true; version++; });
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { dev.authoritysmp.mod.Snares.clear(); dev.authoritysmp.mod.fx.Invert.reset(); dev.authoritysmp.mod.fx.Winter.reset(); dev.authoritysmp.mod.fx.SlowTime.reset(); });
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { seen = false; fogLock = true; brightLock = true; version++; });
	}

	public static void locks(int flags) {
		fogLock = (flags & 1) != 0;
		brightLock = (flags & 2) != 0;
		version++;
	}

	/** on the Authority server with the fog lock on */
	public static boolean fogLocked() { return fogLock && forced(); }

	/** on the Authority server with the fullbright lock on */
	public static boolean brightLocked() { return brightLock && forced(); }

	/** an Authority packet arrived: this is the server */
	public static void sawServer() { seen = true; }

	/** true while connected to the Authority SMP server */
	public static boolean forced() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getConnection() == null || mc.level == null) return false;
		if (seen) return true;
		try {
			return ClientPlayNetworking.canSend(dev.authoritysmp.mod.tree.ActPayload.TYPE);
		} catch (Throwable t) {
			return false;
		}
	}

	/** Sodium Extra's settings object with everything at vanilla (its own defaults), or null without Sodium Extra */
	public static Object vanilla() {
		if (!triedVanilla) {
			triedVanilla = true;
			try {
				vanilla = Class.forName("me.flashyreese.mods.sodiumextra.client.config.SodiumExtraGameOptions$AtmosphericFogSettings")
						.getConstructor().newInstance();
			} catch (Throwable t) {
				vanilla = null;
			}
		}
		return vanilla;
	}
}
