package dev.authoritysmp.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * Berry Snare bushes (packet 76): they're as tough as cobwebs. Digging one is slow (a sword is faster, shears don't
 * help), and once it's dug through the plugin is told (act 8), which checks the time and removes it.
 */
public final class Snares {
	private Snares() {}

	/** snare position -> when to forget it (ms), in case its removal was never heard */
	static final Map<Long, Long> AT = new HashMap<>();

	public static void handle(ByteBuffer b) {
		boolean add = b.get() != 0;
		long key = BlockPos.asLong(b.getInt(), b.getInt(), b.getInt());
		if (add) AT.put(key, System.currentTimeMillis() + 35_000);
		else AT.remove(key);
	}

	public static void clear() { AT.clear(); }

	public static boolean is(BlockPos pos) {
		if (AT.isEmpty()) return false;
		Long until = AT.get(pos.asLong());
		if (until == null) return false;
		if (until < System.currentTimeMillis()) { AT.remove(pos.asLong()); return false; }
		return true;
	}

	/** progress per tick: 1.5s with a sword, 3s with anything else (the plugin uses the same times) */
	public static float progress(Player p) {
		ItemStack hand = p.getMainHandItem();
		boolean sword = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(hand.getItem()).getPath().endsWith("_sword");
		return 1f / (sword ? 30f : 60f);
	}

	/** dug through: tell the plugin */
	public static void dug(BlockPos pos) {
		ByteBuffer buf = ByteBuffer.allocate(13);
		buf.put((byte) 8).putInt(pos.getX()).putInt(pos.getY()).putInt(pos.getZ());
		try {
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new dev.authoritysmp.mod.tree.ActPayload(buf.array()));
		} catch (RuntimeException ignored) {}
	}

	static boolean isClientPlayer(Player p) { return p != null && p == Minecraft.getInstance().player; }
}
