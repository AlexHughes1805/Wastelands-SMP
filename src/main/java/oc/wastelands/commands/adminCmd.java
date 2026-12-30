package oc.wastelands.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import oc.wastelands.augments.AugmentRegistry;
import oc.wastelands.augments.AugmentStorage;
import oc.wastelands.factions.FactionStorage;
import oc.wastelands.species.SpeciesRegistry;
import oc.wastelands.species.SpeciesStorage;

public class adminCmd
{
    public static void attach(LiteralArgumentBuilder<ServerCommandSource> root)
    {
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
}