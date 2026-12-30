package oc.wastelands.network;

import java.util.UUID;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import oc.wastelands.status.PlayerStatus;

public record SyncPlayerStatusPayload(UUID playerId, PlayerStatus status) implements CustomPayload
{
    public static final Id<SyncPlayerStatusPayload> ID =
        new Id<>(Identifier.of("wastelands-smp", "sync_player_status"));

    public static final PacketCodec<RegistryByteBuf, SyncPlayerStatusPayload> CODEC = PacketCodec.of(
        (value, buf) -> {
            buf.writeUuid(value.playerId);
            buf.writeVarInt(value.status.availability());
            buf.writeVarInt(value.status.character());
            buf.writeVarInt(value.status.streaming());
        },
        buf -> new SyncPlayerStatusPayload(buf.readUuid(), new PlayerStatus(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()))
    );

    @Override
    public Id<? extends CustomPayload> getId()
    {
        return ID;
    }
}