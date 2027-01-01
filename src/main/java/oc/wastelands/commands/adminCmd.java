package oc.wastelands.commands;

import java.util.List;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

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

        var speciesTarget = CommandManager.argument("player", WhitelistPlayerArgumentType.INSTANCE);
        for (String speciesName : SpeciesRegistry.SPECIES.keySet().stream().sorted().toList())
        {
            speciesTarget.then(CommandManager.literal(speciesName).executes(ctx -> {
                var source = ctx.getSource();
                var target = WhitelistPlayerArgumentType.resolve(source,
                    ctx.getArgument("player", WhitelistPlayerArgumentType.Input.class));
                SpeciesStorage.get(source.getServer()).speciesSet(target.uuid(), speciesName);
                if (target.onlinePlayer() != null)
                {
                    SpeciesStorage.abilities(target.onlinePlayer());
                }
                ctx.getSource().sendFeedback(
                    () -> Text.literal("Set " + target.name() + "'s species to " + speciesName), true);
                return 1;
            }));
        }

        var augmentTarget = CommandManager.argument("player", WhitelistPlayerArgumentType.INSTANCE);
        for (String augmentName : AugmentRegistry.AUGMENT.keySet().stream().sorted().toList())
        {
            augmentTarget.then(CommandManager.literal(augmentName).executes(ctx -> {
                var source = ctx.getSource();
                var target = WhitelistPlayerArgumentType.resolve(source,
                    ctx.getArgument("player", WhitelistPlayerArgumentType.Input.class));
                AugmentStorage.get(source.getServer()).augmentSet(target.uuid(), augmentName);
                if (target.onlinePlayer() != null)
                {
                    AugmentStorage.abilities(target.onlinePlayer());
                }
                ctx.getSource().sendFeedback(
                    () -> Text.literal("Set " + target.name() + "'s augment to " + augmentName), true);
                return 1;
            }));
        }

        root.then(CommandManager.literal("admin")
        .requires(CommandManager.requirePermissionLevel(CommandManager.OWNERS_CHECK))
        .then(factionSpawnSet)
        .then(factionSpawnTeleport)
        .then(factionSpawnRemove)
        .then(CommandManager.literal("livesReset")
            .then(CommandManager.argument("player", WhitelistPlayerArgumentType.INSTANCE).executes(ctx -> {
                var source = ctx.getSource();
                var target = WhitelistPlayerArgumentType.resolve(source,
                    ctx.getArgument("player", WhitelistPlayerArgumentType.Input.class));
                var lives = PlayerLivesState.get(source.getServer());
                boolean eliminated = lives.isEliminated(target.uuid());
                lives.reset(target.uuid());
                if (eliminated && target.onlinePlayer() == null)
                {
                    lives.setPendingSurvivalRestore(target.uuid(), true);
                }
                else if (target.onlinePlayer() != null)
                {
                    lives.setPendingSurvivalRestore(target.uuid(), false);
                    if (eliminated && target.onlinePlayer().isSpectator()
                        && !target.onlinePlayer().changeGameMode(GameMode.SURVIVAL))
                    {
                        source.sendError(Text.literal("Lives were reset, but could not restore "
                            + target.name() + " to survival mode"));
                        return 0;
                    }
                }
                source.sendFeedback(() -> Text.literal("Reset " + target.name() + "'s lives to 3"), true);
                return 1;
            })))
        .then(CommandManager.literal("livesImmunity")
            .then(CommandManager.argument("enabled", BoolArgumentType.bool())
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                    var target = new WhitelistPlayerArgumentType.Target(player.getUuid(),
                        player.getName().getString(), player);
                    return setLivesImmunity(ctx.getSource(), target,
                        BoolArgumentType.getBool(ctx, "enabled"));
                })
                .then(CommandManager.argument("player", WhitelistPlayerArgumentType.INSTANCE)
                    .executes(ctx -> {
                        var target = WhitelistPlayerArgumentType.resolve(ctx.getSource(),
                            ctx.getArgument("player", WhitelistPlayerArgumentType.Input.class));
                        return setLivesImmunity(ctx.getSource(), target, BoolArgumentType.getBool(ctx, "enabled"));
                    }))))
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
            .then(CommandManager.argument("player", WhitelistPlayerArgumentType.INSTANCE)
                .then(CommandManager.literal("zephyr")
                    .executes(ctx -> setFaction(ctx.getSource(),
                        WhitelistPlayerArgumentType.resolve(ctx.getSource(),
                            ctx.getArgument("player", WhitelistPlayerArgumentType.Input.class)),
                        "Zephyr", Formatting.AQUA)))
                .then(CommandManager.literal("terra")
                    .executes(ctx -> setFaction(ctx.getSource(),
                        WhitelistPlayerArgumentType.resolve(ctx.getSource(),
                            ctx.getArgument("player", WhitelistPlayerArgumentType.Input.class)),
                        "Terra", Formatting.DARK_GREEN)))))
        .then(CommandManager.literal("factionRemove")
            .then(CommandManager.argument("player", WhitelistPlayerArgumentType.INSTANCE)
                .executes(ctx -> removeFaction(ctx.getSource(),
                    WhitelistPlayerArgumentType.resolve(ctx.getSource(),
                        ctx.getArgument("player", WhitelistPlayerArgumentType.Input.class))))))
        );
    }

    private static int setLivesImmunity(ServerCommandSource source, WhitelistPlayerArgumentType.Target target,
        boolean enabled)
    {
        var lives = PlayerLivesState.get(source.getServer());
        boolean wasEliminated = lives.isEliminated(target.uuid());
        lives.setImmune(target.uuid(), enabled);
        boolean eliminated = lives.isEliminated(target.uuid());

        // Revive or re-eliminate players who are out of lives
        ServerPlayerEntity onlinePlayer = target.onlinePlayer();
        if (wasEliminated != eliminated && onlinePlayer == null)
        {
            lives.setPendingSurvivalRestore(target.uuid(), !eliminated);
        }
        else if (onlinePlayer != null)
        {
            lives.setPendingSurvivalRestore(target.uuid(), false);
            if (wasEliminated != eliminated && onlinePlayer.isSpectator() != eliminated
                && !onlinePlayer.changeGameMode(eliminated ? GameMode.SPECTATOR : GameMode.SURVIVAL))
            {
                source.sendError(Text.literal("Immunity was changed, but could not update "
                    + target.name() + "'s game mode"));
                return 0;
            }
        }

        source.sendFeedback(() -> Text.literal((enabled ? "Enabled" : "Disabled") + " lives immunity for "
            + target.name()), true);
        return 1;
    }

    private static int setFaction(ServerCommandSource source, WhitelistPlayerArgumentType.Target target,
        String faction, Formatting color)
    {
        var server = source.getServer();
        var storage = FactionStorage.get(server);
        String currentFaction = storage.factionGet(target.uuid());
        if (!"none".equals(currentFaction))
        {
            source.sendError(Text.literal(target.name() + " is already in faction: " + currentFaction));
            return 0;
        }

        ServerPlayerEntity onlinePlayer = target.onlinePlayer();
        if (onlinePlayer != null)
        {
            FactionLeave.cancelForFactionChange(onlinePlayer);
        }
        storage.factionSet(target.uuid(), faction);
        if (onlinePlayer != null)
        {
            FactionStorage.announceJoin(server, onlinePlayer, faction, color);
        }
        source.sendFeedback(() -> Text.literal("Set " + target.name() + "'s faction to " + faction), true);
        return 1;
    }

    private static int removeFaction(ServerCommandSource source, WhitelistPlayerArgumentType.Target target)
    {
        var server = source.getServer();
        var storage = FactionStorage.get(server);
        String currentFaction = storage.factionGet(target.uuid());
        if ("none".equals(currentFaction))
        {
            source.sendError(Text.literal(target.name() + " is not in a faction"));
            return 0;
        }

        ServerPlayerEntity onlinePlayer = target.onlinePlayer();
        if (onlinePlayer != null)
        {
            FactionLeave.cancelForFactionChange(onlinePlayer);
        }
        storage.factionRemove(target.uuid());
        if (onlinePlayer != null)
        {
            FactionStorage.syncFaction(onlinePlayer);
            server.getPlayerManager().broadcast(
                Text.literal(target.name()).formatted(Formatting.AQUA)
                    .append(Text.literal(" has been removed from the faction: ").formatted(Formatting.WHITE))
                    .append(Text.literal(currentFaction).formatted(Formatting.RED, Formatting.UNDERLINE)),
                false);
            FactionStorage.refreshPlayerListName(server, onlinePlayer);
        }
        source.sendFeedback(() -> Text.literal("Removed " + target.name() + " from faction " + currentFaction), true);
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