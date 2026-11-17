package dev.authoritysmp.mod.tree;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Raw bytes to the plugin's "authority:act" channel (skill tree clicks). */
public record ActPayload(byte[] data) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ActPayload> TYPE = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("authority", "act"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ActPayload> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeBytes(p.data()),
			buf -> {
				byte[] b = new byte[buf.readableBytes()];
				buf.readBytes(b);
				return new ActPayload(b);
			});

	@Override
	public CustomPacketPayload.Type<ActPayload> type() { return TYPE; }
}
