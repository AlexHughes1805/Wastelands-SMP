package oc.wastelands.lives;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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
    private static final Codec<Map<UUID, Integer>> LIVES_CODEC =
        Codec.unboundedMap(Uuids.STRING_CODEC, Codec.intRange(0, MAX_LIVES));
    private static final Codec<PlayerLivesState> CURRENT_CODEC = RecordCodecBuilder.create(instance -> instance.group(
        LIVES_CODEC.fieldOf("lives").forGetter(state -> Map.copyOf(state.lives)),
        Uuids.STRING_CODEC.listOf().fieldOf("immune").forGetter(state -> List.copyOf(state.immune)),
        Uuids.STRING_CODEC.listOf().optionalFieldOf("pending_survival_restores", List.of())
            .forGetter(state -> List.copyOf(state.pendingSurvivalRestores))
    ).apply(instance, PlayerLivesState::new));
    // Older saves contain only the UUID-to-lives map
    public static final Codec<PlayerLivesState> CODEC = Codec.withAlternative(CURRENT_CODEC,
        LIVES_CODEC.xmap(lives -> new PlayerLivesState(lives, List.of(), List.of()),
            state -> Map.copyOf(state.lives)));
    static final PersistentStateType<PlayerLivesState> TYPE = new PersistentStateType<>(
        "wastelands_smp_player_lives", PlayerLivesState::new, CODEC, DataFixTypes.LEVEL);

    private final Map<UUID, Integer> lives;
    private final Set<UUID> immune;
    private final Set<UUID> pendingSurvivalRestores;

    public PlayerLivesState()
    {
        this(Map.of(), List.of(), List.of());
    }

    private PlayerLivesState(Map<UUID, Integer> lives, List<UUID> immune, List<UUID> pendingSurvivalRestores)
    {
        this.lives = new HashMap<>(lives);
        this.immune = new HashSet<>(immune);
        this.pendingSurvivalRestores = new HashSet<>(pendingSurvivalRestores);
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
        if (remaining > 0 && !isImmune(player))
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
        return !isEliminated(player) || gameMode == GameMode.SPECTATOR;
    }

    public boolean isEliminated(UUID player)
    {
        return getLives(player) == 0 && !isImmune(player);
    }

    public boolean isImmune(UUID player)
    {
        return immune.contains(player);
    }

    public void setImmune(UUID player, boolean enabled)
    {
        if (enabled ? immune.add(player) : immune.remove(player))
        {
            markDirty();
        }
    }

    public boolean hasPendingSurvivalRestore(UUID player)
    {
        return pendingSurvivalRestores.contains(player);
    }

    public void setPendingSurvivalRestore(UUID player, boolean pending)
    {
        if (pending ? pendingSurvivalRestores.add(player) : pendingSurvivalRestores.remove(player))
        {
            markDirty();
        }
    }
}
