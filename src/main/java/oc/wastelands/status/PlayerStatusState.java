package oc.wastelands.status;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import net.minecraft.world.World;
import oc.wastelands.network.SyncPlayerStatusPayload;
import oc.wastelands.network.UpdatePlayerStatusPayload;

public class PlayerStatusState extends PersistentState
{
    static final Codec<PlayerStatusState> CODEC = Codec.unboundedMap(Codec.STRING, PlayerStatus.CODEC).xmap(
        PlayerStatusState::fromMap, PlayerStatusState::toMap
    );

    private static final PersistentStateType<PlayerStatusState> TYPE = new PersistentStateType<>(
        "wastelands_smp_player_status", PlayerStatusState::new, CODEC, DataFixTypes.LEVEL
    );

    private final Map<UUID, PlayerStatus> statuses = new HashMap<>();

    public static PlayerStatusState get(MinecraftServer server)
    {
        return Objects.requireNonNull(server.getWorld(World.OVERWORLD))
            .getPersistentStateManager().getOrCreate(TYPE);
    }

    public PlayerStatus getStatus(UUID playerId)
    {
        return statuses.getOrDefault(playerId, PlayerStatus.DEFAULT);
    }

    public void setStatus(UUID playerId, PlayerStatus status)
    {
        statuses.put(playerId, status);
        markDirty();
    }

    public static void register()
    {
        ServerPlayNetworking.registerGlobalReceiver(UpdatePlayerStatusPayload.ID, (payload, context) -> {
            if (!payload.status().isValid())
            {
                return;
            }
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                PlayerStatusState.get(context.server()).setStatus(player.getUuid(), payload.status());
                SyncPlayerStatusPayload update = new SyncPlayerStatusPayload(player.getUuid(), payload.status());
                for (ServerPlayerEntity online : context.server().getPlayerManager().getPlayerList())
                {
                    if (ServerPlayNetworking.canSend(online, SyncPlayerStatusPayload.ID))
                    {
                        ServerPlayNetworking.send(online, update);
                    }
                }
            });
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity joining = handler.player;
            PlayerStatusState state = get(server);
            SyncPlayerStatusPayload joiningStatus = new SyncPlayerStatusPayload(joining.getUuid(), state.getStatus(joining.getUuid()));
            boolean joiningCanReceive = ServerPlayNetworking.canSend(joining, SyncPlayerStatusPayload.ID);
            if (joiningCanReceive)
            {
                ServerPlayNetworking.send(joining, joiningStatus);
            }
            for (ServerPlayerEntity online : server.getPlayerManager().getPlayerList())
            {
                if (online.getUuid().equals(joining.getUuid()))
                {
                    continue;
                }
                if (joiningCanReceive)
                {
                    ServerPlayNetworking.send(joining, new SyncPlayerStatusPayload(online.getUuid(), state.getStatus(online.getUuid())));
                }
                if (ServerPlayNetworking.canSend(online, SyncPlayerStatusPayload.ID))
                {
                    ServerPlayNetworking.send(online, joiningStatus);
                }
            }
        });
    }

    private static PlayerStatusState fromMap(Map<String, PlayerStatus> map)
    {
        PlayerStatusState state = new PlayerStatusState();
        map.forEach((key, value) -> state.statuses.put(UUID.fromString(key), value));
        return state;
    }

    private Map<String, PlayerStatus> toMap()
    {
        return statuses.entrySet().stream().collect(Collectors.toMap(
            entry -> entry.getKey().toString(), Map.Entry::getValue
        ));
    }
}