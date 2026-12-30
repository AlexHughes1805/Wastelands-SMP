package oc.wastelands.augments;

import java.util.Objects;


import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import oc.wastelands.species.SpeciesStorage;



public class AugmentStorage
{

    public static AugmentState get(MinecraftServer server)
    {
        return Objects.requireNonNull(server.getWorld(World.OVERWORLD)).getPersistentStateManager().getOrCreate(
            AugmentStateType.TYPE
        );

    }

    // setter function
    public static void setFaction(ServerPlayerEntity player, String faction)
    {
        MinecraftServer server = player.getCommandSource().getServer();
        AugmentState state = get(server);
        state.augmentSet(player.getUuid(), faction);
    }

    // remove function
    public static void factionRemove(ServerPlayerEntity player)
    {
        MinecraftServer server = player.getCommandSource().getServer();
        AugmentState state = get(server);
        state.augmentRemove(player.getUuid());
    }

    // getter function, returns the players faction as a string
    public static String augmentGet(ServerPlayerEntity player)
    {
        MinecraftServer server = player.getCommandSource().getServer();
        AugmentState state = get(server);
        return state.augmentGet(player.getUuid());
    }

    public static Augment getAugmentObj(ServerPlayerEntity player)
    {
        if (!"human".equalsIgnoreCase(SpeciesStorage.speciesGet(player)))
        {
            return AugmentRegistry.get("none");
        }
        String augmentName = augmentGet(player);
        return AugmentRegistry.get(augmentName);
    }

    public static void abilities(ServerPlayerEntity player)
    {
        SpeciesStorage.abilities(player);
    }
}
