package oc.wastelands.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SyncMaxFoodPayload(int maxFoodLevel) implements CustomPayload {
	public static final Id<SyncMaxFoodPayload> ID =
		new Id<>(Identifier.of("wastelands-smp", "sync_max_food"));

	public static final PacketCodec<RegistryByteBuf, SyncMaxFoodPayload> CODEC =
		PacketCodec.of(
			(value, buf) -> buf.writeVarInt(value.maxFoodLevel()),
			buf -> new SyncMaxFoodPayload(buf.readVarInt())
		);

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
