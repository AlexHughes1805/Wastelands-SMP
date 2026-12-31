package oc.wastelands.lives;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.mojang.serialization.Codec;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Uuids;
import net.minecraft.world.GameMode;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import net.minecraft.world.World;

public class PlayerLivesState extends PersistentState
{
    public static final int MAX_LIVES = 3;
    public static final Codec<PlayerLivesState> CODEC =
        Codec.unboundedMap(Uuids.STRING_CODEC, Codec.intRange(0, MAX_LIVES))
            .xmap(PlayerLivesState::new, state -> Map.copyOf(state.lives));
    static final PersistentStateType<PlayerLivesState> TYPE = new PersistentStateType<>(
        "wastelands_smp_player_lives", PlayerLivesState::new, CODEC, DataFixTypes.LEVEL);

    private final Map<UUID, Integer> lives;

    public PlayerLivesState()
    {
        lives = new HashMap<>();
    }

    private PlayerLivesState(Map<UUID, Integer> lives)
    {
        this.lives = new HashMap<>(lives);
    }

    public static PlayerLivesState get(MinecraftServer server)
    {
        return Objects.requireNonNull(server.getWorld(World.OVERWORLD))
            .getPersistentStateManager().getOrCreate(TYPE);
    }

    public int getLives(UUID player)
    {
        return lives.getOrDefault(player, MAX_LIVES);
    }

    public int loseLife(UUID player)
    {
        int remaining = getLives(player);
        if (remaining > 0)
        {
            remaining--;
            lives.put(player, remaining);
            markDirty();
        }
        return remaining;
    }

    public void reset(UUID player)
    {
        if (lives.remove(player) != null)
        {
            markDirty();
        }
    }

    public boolean canChangeGameMode(UUID player, GameMode gameMode)
    {
        return getLives(player) > 0 || gameMode == GameMode.SPECTATOR;
    }
}
