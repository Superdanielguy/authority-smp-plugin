package dev.authoritysmp.mod.fx;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Raw bytes from the plugin's "authority:fx" channel. */
public record FxPayload(byte[] data) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<FxPayload> TYPE = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("authority", "fx"));
	public static final StreamCodec<RegistryFriendlyByteBuf, FxPayload> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeBytes(p.data()),
			buf -> {
				byte[] b = new byte[buf.readableBytes()];
				buf.readBytes(b);
				return new FxPayload(b);
			});

	@Override
	public CustomPacketPayload.Type<FxPayload> type() { return TYPE; }
}
