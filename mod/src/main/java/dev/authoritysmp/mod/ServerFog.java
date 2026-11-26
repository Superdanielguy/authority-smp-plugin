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

	static void init() {
		ClientPlayConnectionEvents.JOIN.register((h, s, mc) -> seen = false);
		ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> seen = false);
	}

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
