package oc.wastelands.commands;

import java.util.List;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;

import oc.wastelands.augments.AugmentRegistry;
import oc.wastelands.augments.AugmentStorage;
import oc.wastelands.factions.FactionStorage;
import oc.wastelands.factions.FactionSpawns;
import oc.wastelands.lives.PlayerLivesState;
import oc.wastelands.species.SpeciesRegistry;
import oc.wastelands.species.SpeciesStorage;

public class adminCmd
{
    public static void attach(LiteralArgumentBuilder<ServerCommandSource> root)
    {
        var factionSpawnSet = CommandManager.literal("factionSpawnSet");
        var factionSpawnTeleport = CommandManager.literal("factionSpawnTeleport");
        var factionSpawnRemove = CommandManager.literal("factionSpawnRemove");
        for (String faction : new String[] { "Zephyr", "Terra" })
        {
            String name = faction.toLowerCase(java.util.Locale.ROOT);
            factionSpawnSet.then(CommandManager.literal(name).executes(ctx -> {
                var source = ctx.getSource();
                var position = source.getPosition();
                var rotation = source.getRotation();
                var blockPos = BlockPos.ofFloored(position);
                var spawn = new FactionSpawns.Spawn(source.getWorld().getRegistryKey().getValue().toString(),
                    blockPos.getX(), blockPos.getY(), blockPos.getZ(), rotation.y, rotation.x);
                FactionSpawns.get(source.getServer()).set(faction, spawn);
                source.sendFeedback(() -> Text.literal("Set " + faction + " faction spawn at "
                    + blockPos.toShortString() + " in " + spawn.dimension()), true);
                return 1;
            }));
            factionSpawnTeleport.then(CommandManager.literal(name).executes(ctx -> {
                var source = ctx.getSource();
                if (!(source.getEntity() instanceof ServerPlayerEntity player))
                {
                    source.sendError(Text.literal("This command must be run by a player"));
                    return 0;
                }
                if (!FactionSpawns.teleport(player, faction))
                {
                    source.sendError(Text.literal("Could not teleport to " + faction
                        + " spawn"));
                    return 0;
                }
                source.sendFeedback(() -> Text.literal("Teleported to " + faction + " faction spawn"), false);
                return 1;
            }));
            factionSpawnRemove.then(CommandManager.literal(name).executes(ctx -> {
                var source = ctx.getSource();
                if (!FactionSpawns.get(source.getServer()).remove(faction))
                {
                    source.sendError(Text.literal(faction + " faction spawn is not set"));
                    return 0;
                }
                source.sendFeedback(() -> Text.literal("Removed " + faction + " faction spawn"), true);
                return 1;
            }));
        }

        var speciesTarget = CommandManager.argument("player", EntityArgumentType.player());
        for (String speciesName : SpeciesRegistry.SPECIES.keySet().stream().sorted().toList())
        {
            speciesTarget.then(CommandManager.literal(speciesName).executes(ctx -> {
                ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                SpeciesStorage.get(ctx.getSource().getServer()).speciesSet(target.getUuid(), speciesName);
                SpeciesStorage.abilities(target);
                ctx.getSource().sendFeedback(
                    () -> Text.literal("Set " + target.getName().getString() + "'s species to " + speciesName), true);
                return 1;
            }));
        }

        var augmentTarget = CommandManager.argument("player", EntityArgumentType.player());
        for (String augmentName : AugmentRegistry.AUGMENT.keySet().stream().sorted().toList())
        {
            augmentTarget.then(CommandManager.literal(augmentName).executes(ctx -> {
                ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                AugmentStorage.get(ctx.getSource().getServer()).augmentSet(target.getUuid(), augmentName);
                AugmentStorage.abilities(target);
                ctx.getSource().sendFeedback(
                    () -> Text.literal("Set " + target.getName().getString() + "'s augment to " + augmentName), true);
                return 1;
            }));
        }

        root.then(CommandManager.literal("admin")
        .requires(CommandManager.requirePermissionLevel(CommandManager.OWNERS_CHECK))
        .then(factionSpawnSet)
        .then(factionSpawnTeleport)
        .then(factionSpawnRemove)
        .then(CommandManager.literal("livesReset")
            .then(CommandManager.argument("player", EntityArgumentType.player()).executes(ctx -> {
                var source = ctx.getSource();
                ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                var lives = PlayerLivesState.get(source.getServer());
                boolean eliminated = lives.isEliminated(target.getUuid());
                lives.reset(target.getUuid());
                if (eliminated && target.isSpectator() && !target.changeGameMode(GameMode.SURVIVAL))
                {
                    source.sendError(Text.literal("Lives were reset, but could not restore "
                        + target.getName().getString() + " to survival mode"));
                    return 0;
                }
                source.sendFeedback(() -> Text.literal("Reset " + target.getName().getString() + "'s lives to 3"), true);
                return 1;
            })))
        .then(CommandManager.literal("livesImmunity")
            .then(CommandManager.argument("enabled", BoolArgumentType.bool())
                .executes(ctx -> setLivesImmunity(ctx.getSource(), ctx.getSource().getPlayerOrThrow(),
                    BoolArgumentType.getBool(ctx, "enabled")))
                .then(CommandManager.argument("player", EntityArgumentType.player())
                    .executes(ctx -> setLivesImmunity(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player"),
                        BoolArgumentType.getBool(ctx, "enabled"))))))
        .then(CommandManager.literal("factionSpawnTpAll").executes(ctx -> {
            var source = ctx.getSource();
            var server = source.getServer();
            var storage = FactionStorage.get(server);
            int teleported = 0;
            int terra = 0;
            int zephyr = 0;
            for (ServerPlayerEntity player : List.copyOf(server.getPlayerManager().getPlayerList()))
            {
                String faction = storage.factionGet(player.getUuid());
                if ("none".equals(faction))
                {
                    continue;
                }
                else if (FactionSpawns.teleport(player, faction))
                {
                    teleported++;
                    if ("Terra".equals(faction))
                    {
                        terra++;
                    }
                    else if ("Zephyr".equals(faction))
                    {
                        zephyr++;
                    }
                }
                else
                {
                    source.sendError(Text.literal("Could not teleport " + player.getName().getString()
                        + " to " + faction + " faction spawn"));
                }
            }
            int terraCount = terra;
            int zephyrCount = zephyr;
            source.sendFeedback(() -> factionSpawnTpAllFeedback(terraCount, zephyrCount), true);
            return teleported;
        }))
        .then(CommandManager.literal("speciesSet").then(speciesTarget))
        .then(CommandManager.literal("augmentSet").then(augmentTarget))
        .then(CommandManager.literal("factionSet")
            .then(CommandManager.argument("player", EntityArgumentType.player())
                .then(CommandManager.literal("zephyr")
                .executes(ctx -> 
                    {
                        ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                        var storage = FactionStorage.get(ctx.getSource().getServer());
                        String currentFaction = storage.factionGet(target.getUuid());

                        if(!"none".equals(currentFaction)) // if the player is already in a faction, send an error
                        {
                            ctx.getSource().sendError(
                                Text.literal(target.getName().getString() + " is already in faction: " + currentFaction)
                            );
                            return 0;
                        }

                        FactionLeave.cancelForFactionChange(target);
                        storage.factionSet(target.getUuid(), "Zephyr");

                        FactionStorage.announceJoin(ctx.getSource().getServer(), target, "Zephyr", Formatting.AQUA);
                        return 1;
                    }
                ))
            .then(CommandManager.literal("terra")
                .executes(ctx ->
                    {
                        ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                        var storage = FactionStorage.get(ctx.getSource().getServer());
                        String currentFaction = storage.factionGet(target.getUuid());

                        if(!"none".equals(currentFaction)) // if the player is already in a faction, send an error
                        {
                            ctx.getSource().sendError(
                                Text.literal(target.getName().getString() + " is already in faction: " + currentFaction)
                            );
                            return 0;
                        }

                        FactionLeave.cancelForFactionChange(target);
                        storage.factionSet(target.getUuid(), "Terra");

                        FactionStorage.announceJoin(ctx.getSource().getServer(), target, "Terra", Formatting.DARK_GREEN);
                        return 1;
                    }
                )))
            )

        .then(CommandManager.literal("factionRemove")
            .then(CommandManager.argument("player", EntityArgumentType.player())
                .executes(ctx -> 
                    {   
                        ServerPlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");

                        var storage = FactionStorage.get(ctx.getSource().getServer());
                        String currentFaction = storage.factionGet(target.getUuid());

                        if("none".equals(currentFaction)) // if the target isn't in a faction send an error
                        {
                            ctx.getSource().sendError(
                                Text.literal(target.getName().getString() + " is not in a faction")
                            );
                            return 0;
                        }

                        FactionLeave.cancelForFactionChange(target);
                        storage.factionRemove(target.getUuid());
                        FactionStorage.syncFaction(target);

                        ctx.getSource().getServer().getPlayerManager().broadcast((Text.literal(target.getName().getString()).formatted(Formatting.AQUA))
                            .append(Text.literal(" has been removed from the faction: ").formatted(Formatting.WHITE))
                            .append(Text.literal(currentFaction).formatted(Formatting.RED, Formatting.UNDERLINE)),
                            false);

                        FactionStorage.refreshPlayerListName(ctx.getSource().getServer(), target);
                        return 1;
                    }
                ))
            )

        );
    }

    private static int setLivesImmunity(ServerCommandSource source, ServerPlayerEntity target, boolean enabled)
    {
        var lives = PlayerLivesState.get(source.getServer());
        boolean wasEliminated = lives.isEliminated(target.getUuid());
        lives.setImmune(target.getUuid(), enabled);
        boolean eliminated = lives.isEliminated(target.getUuid());

        // Revive or re-eliminate players who are out of lives
        if (wasEliminated != eliminated && target.isSpectator() != eliminated
            && !target.changeGameMode(eliminated ? GameMode.SPECTATOR : GameMode.SURVIVAL))
        {
            source.sendError(Text.literal("Immunity was changed, but could not update "
                + target.getName().getString() + "'s game mode"));
            return 0;
        }

        source.sendFeedback(() -> Text.literal((enabled ? "Enabled" : "Disabled") + " lives immunity for "
            + target.getName().getString()), true);
        return 1;
    }

    static Text factionSpawnTpAllFeedback(int terra, int zephyr)
    {
        return Text.literal("Teleported " + terra + " ")
            .append(Text.literal("Terra").formatted(Formatting.DARK_GREEN))
            .append(Text.literal(" and " + zephyr + " "))
            .append(Text.literal("Zephyr").formatted(Formatting.AQUA))
            .append(Text.literal(" players to spawn"));
    }
}