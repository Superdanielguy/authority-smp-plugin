package dev.authoritysmp.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.nio.ByteBuffer;

/**
 * Frosted Touch freezes the water or lava you right-click with an empty hand. With no block behind the fluid within
 * reach the game sends the server nothing for that click (an empty hand at "air"), so here the mod notices the click,
 * finds the fluid under the crosshair and tells the plugin (act 9 x y z). The plugin checks the rest.
 */
public final class FluidClick {
	private FluidClick() {}

	static boolean wasDown;

	public static void tick(Minecraft mc) {
		boolean down = mc.options.keyUse.isDown();
		boolean pressed = down && !wasDown;
		wasDown = down;
		if (!pressed || mc.player == null || mc.level == null || mc.gui.screen() != null) return;
		if (!mc.player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) return;
		// the game's own click reached a block (or an entity): the server already heard about it
		if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS) return;
		HitResult hit = mc.player.pick(5.0, 1.0f, true);
		if (!(hit instanceof BlockHitResult bh) || hit.getType() != HitResult.Type.BLOCK) return;
		BlockPos pos = bh.getBlockPos();
		if (mc.level.getFluidState(pos).isEmpty()) return;
		ByteBuffer buf = ByteBuffer.allocate(13);
		buf.put((byte) 9).putInt(pos.getX()).putInt(pos.getY()).putInt(pos.getZ());
		try {
			net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new dev.authoritysmp.mod.tree.ActPayload(buf.array()));
		} catch (RuntimeException ignored) {}
	}
}
