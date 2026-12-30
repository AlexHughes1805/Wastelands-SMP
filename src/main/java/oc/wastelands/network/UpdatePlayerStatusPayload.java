package oc.wastelands.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import oc.wastelands.status.PlayerStatus;

public record UpdatePlayerStatusPayload(PlayerStatus status) implements CustomPayload
{
    public static final Id<UpdatePlayerStatusPayload> ID =
        new Id<>(Identifier.of("wastelands-smp", "update_player_status"));

    public static final PacketCodec<RegistryByteBuf, UpdatePlayerStatusPayload> CODEC = PacketCodec.of(
        (value, buf) -> {
            buf.writeVarInt(value.status.availability());
            buf.writeVarInt(value.status.character());
            buf.writeVarInt(value.status.streaming());
        },
        buf -> new UpdatePlayerStatusPayload(new PlayerStatus(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()))
    );

    @Override
    public Id<? extends CustomPayload> getId()
    {
        return ID;
    }
}