package oc.wastelands.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import oc.wastelands.network.UpdatePlayerStatusPayload;
import oc.wastelands.status.PlayerStatus;

public class ClientPlayerStatuses
{
    private static final Map<UUID, PlayerStatus> STATUSES = new HashMap<>();

    public static PlayerStatus get(UUID playerId)
    {
        return STATUSES.getOrDefault(playerId, PlayerStatus.DEFAULT);
    }

    public static boolean contains(UUID playerId)
    {
        return STATUSES.containsKey(playerId);
    }

    public static boolean canUpdate()
    {
        return MinecraftClient.getInstance().player != null && ClientPlayNetworking.canSend(UpdatePlayerStatusPayload.ID);
    }

    public static void set(UUID playerId, PlayerStatus status)
    {
        if (status.isValid())
        {
            STATUSES.put(playerId, status);
        }
    }

    public static void setLocal(PlayerStatus status)
    {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player != null && status.isValid() && canUpdate())
        {
            set(player.getUuid(), status);
            ClientPlayNetworking.send(new UpdatePlayerStatusPayload(status));
        }
    }

    public static void clear()
    {
        STATUSES.clear();
    }
}