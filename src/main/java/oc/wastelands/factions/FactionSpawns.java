package oc.wastelands.factions;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Identifier;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import oc.wastelands.WastelandsSMP;

public class FactionSpawns extends PersistentState
{
    public record Spawn(String dimension, int x, int y, int z, float yaw, float pitch)
    {
        public static final Codec<Spawn> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter(Spawn::dimension),
            Codec.INT.fieldOf("x").forGetter(Spawn::x),
            Codec.INT.fieldOf("y").forGetter(Spawn::y),
            Codec.INT.fieldOf("z").forGetter(Spawn::z),
            Codec.FLOAT.fieldOf("yaw").forGetter(Spawn::yaw),
            Codec.FLOAT.fieldOf("pitch").forGetter(Spawn::pitch)
        ).apply(instance, Spawn::new));
    }

    public static final Codec<FactionSpawns> CODEC = Codec.unboundedMap(Codec.STRING, Spawn.CODEC).xmap(
        FactionSpawns::new, state -> Map.copyOf(state.spawns));
    static final PersistentStateType<FactionSpawns> TYPE = new PersistentStateType<>(
        "wastelands_smp_faction_spawns", FactionSpawns::new, CODEC, DataFixTypes.LEVEL);

    private final Map<String, Spawn> spawns;

    public FactionSpawns()
    {
        this.spawns = new HashMap<>();
    }

    private FactionSpawns(Map<String, Spawn> spawns)
    {
        this.spawns = new HashMap<>(spawns);
    }

    public static FactionSpawns get(MinecraftServer server)
    {
        return Objects.requireNonNull(server.getWorld(World.OVERWORLD))
            .getPersistentStateManager().getOrCreate(TYPE);
    }

    public void set(String faction, Spawn spawn)
    {
        spawns.put(faction, spawn);
        markDirty();
    }

    public Spawn get(String faction)
    {
        return spawns.get(faction);
    }

    public boolean remove(String faction)
    {
        if (spawns.remove(faction) == null)
        {
            return false;
        }
        markDirty();
        return true;
    }

    public static boolean useFactionSpawn(boolean death, boolean hasPersonalSpawn,
        boolean missingRespawnBlock, boolean personalDimensionAvailable)
    {
        return death && (!hasPersonalSpawn || missingRespawnBlock || !personalDimensionAvailable);
    }

    public static TeleportTarget target(MinecraftServer server, String faction, boolean missingRespawnBlock,
        TeleportTarget.PostDimensionTransition transition)
    {
        Spawn spawn = get(server).get(faction);
        if (spawn == null)
        {
            return null;
        }
        var dimension = RegistryKey.of(RegistryKeys.WORLD, Identifier.of(spawn.dimension()));
        ServerWorld world = server.getWorld(dimension);
        if (world == null)
        {
            WastelandsSMP.LOGGER.warn("Faction spawn for {} is in unavailable dimension {}", faction, spawn.dimension());
            return null;
        }
        return new TeleportTarget(world, new Vec3d(spawn.x() + 0.5, spawn.y(), spawn.z() + 0.5), Vec3d.ZERO, spawn.yaw(), spawn.pitch(),
            missingRespawnBlock, false, Set.of(), transition);
    }

    public static boolean teleport(ServerPlayerEntity player, String faction)
    {
        TeleportTarget target = target(player.getEntityWorld().getServer(), faction, false, TeleportTarget.NO_OP);
        return target != null && player.teleportTo(target) != null;
    }
}
