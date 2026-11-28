package dev.nexus.mod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Raw bytes on the "nexus:sync" channel, both ways. */
public record NexusPayload(byte[] data) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<NexusPayload> TYPE = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("nexus", "sync"));
	public static final StreamCodec<RegistryFriendlyByteBuf, NexusPayload> CODEC = StreamCodec.of(
			(buf, p) -> buf.writeBytes(p.data()),
			buf -> {
				byte[] b = new byte[buf.readableBytes()];
				buf.readBytes(b);
				return new NexusPayload(b);
			});

	@Override
	public CustomPacketPayload.Type<NexusPayload> type() { return TYPE; }
}
