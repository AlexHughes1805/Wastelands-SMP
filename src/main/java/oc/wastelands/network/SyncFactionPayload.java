package oc.wastelands.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import oc.wastelands.WastelandsSMP;

public record SyncFactionPayload(String faction) implements CustomPayload
{
    public static final Id<SyncFactionPayload> ID = new Id<>(WastelandsSMP.id("sync_faction"));
    public static final PacketCodec<RegistryByteBuf, SyncFactionPayload> CODEC = PacketCodec.of(
        (value, buf) -> buf.writeString(value.faction()),
        buf -> new SyncFactionPayload(buf.readString())
    );

    @Override
    public Id<? extends CustomPayload> getId()
    {
        return ID;
    }
}
