package oc.wastelands.commands;

import java.net.URI;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import oc.wastelands.factions.FactionStorage;
import oc.wastelands.lives.PlayerLivesState;
import oc.wastelands.species.SpeciesRegistry;
import oc.wastelands.species.SpeciesStorage;

public class playerCmd
{
     static void attachHelp(LiteralArgumentBuilder<ServerCommandSource> root)
     {
        root.then(LiteralArgumentBuilder.<ServerCommandSource>literal("help").executes(ctx -> {
            ctx.getSource().sendFeedback(() -> Text.literal("Press K to open the status menu (default key). Mod documentation: ")
                .append(Text.literal("[here]").formatted(Formatting.AQUA, Formatting.UNDERLINE)
                    .styled(style -> style.withClickEvent(new ClickEvent.OpenUrl(URI.create(
                        "https://docs.google.com/document/d/1v5v6e3Ejp7v9bUfRjpunesNpX_-cMkZUenFiqQHW8Rw/edit?usp=sharing"))))), false);
            return 1;
        }));
     }

     static void attachLives(LiteralArgumentBuilder<ServerCommandSource> root)
     {
        root.then(LiteralArgumentBuilder.<ServerCommandSource>literal("viewLives").executes(ctx -> {
            var source = ctx.getSource();
            if (!(source.getEntity() instanceof ServerPlayerEntity player))
            {
                source.sendError(Text.literal("This command must be run by a player"));
                return 0;
            }

            var state = PlayerLivesState.get(source.getServer());
            int lives = state.getLives(player.getUuid());
            String immunity = state.isImmune(player.getUuid()) ? " (immune)" : "";
            source.sendFeedback(() -> Text.literal("Lives remaining: " + lives + immunity), false);
            return 1;
        }));
     }

     public static void attach(LiteralArgumentBuilder<ServerCommandSource> root)
     {
        attachHelp(root);
        attachLives(root);

        root.then(CommandManager.literal("viewFaction")
            .executes(ctx -> {
                var source = ctx.getSource();
                if (!(source.getEntity() instanceof ServerPlayerEntity player))
                {
                    source.sendError(Text.literal("This command must be run by a player"));
                    return 0;
                }
                return viewFaction(source, player);
            })
            .then(CommandManager.argument("player", EntityArgumentType.player())
                .executes(ctx -> viewFaction(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player")))
            )
        );

        attachFactionJoin(root, "factionJoin");
        attachFactionJoin(root, "joinfaction");

        var speciesSet = CommandManager.literal("speciesSet");
        for (String speciesName : SpeciesRegistry.SPECIES.keySet().stream().sorted().toList())
        {
            speciesSet.then(CommandManager.literal(speciesName).executes(ctx -> {
                var source = ctx.getSource();
                if (!(source.getEntity() instanceof ServerPlayerEntity player))
                {
                    source.sendError(Text.literal("This command must be run by a player"));
                    return 0;
                }

                var storage = SpeciesStorage.get(source.getServer());
                if (!storage.speciesChoose(player.getUuid(), speciesName))
                {
                    source.sendError(Text.literal("You have already chosen a species, ask an admin to change it"));
                    return 0;
                }

                SpeciesStorage.abilities(player);
                Formatting color = switch (speciesName)
                {
                    case "slimekind" -> Formatting.GREEN;
                    case "mammalfolk" -> Formatting.LIGHT_PURPLE;
                    case "skybourne" -> Formatting.AQUA;
                    default -> Formatting.GOLD;
                };
                player.sendMessage(Text.literal("You have selected the species: ").formatted(Formatting.WHITE)
                    .append(Text.literal(speciesName).formatted(Formatting.UNDERLINE, color)));
                return 1;
            }));
        }
        root.then(speciesSet);
     }

    private static void attachFactionJoin(LiteralArgumentBuilder<ServerCommandSource> root, String commandName)
    {
        root.then(CommandManager.literal(commandName)
            .then(CommandManager.literal("zephyr")
                .executes(ctx -> joinFaction(ctx.getSource(), "Zephyr", Formatting.AQUA)))
            .then(CommandManager.literal("terra")
                .executes(ctx -> joinFaction(ctx.getSource(), "Terra", Formatting.DARK_GREEN)))
        );
    }

    private static int joinFaction(ServerCommandSource source, String faction, Formatting color)
    {
        if (!(source.getEntity() instanceof ServerPlayerEntity player))
        {
            source.sendError(Text.literal("This command must be run by a player"));
            return 0;
        }

        var storage = FactionStorage.get(source.getServer());
        String currentFaction = storage.factionGet(player.getUuid());
        if (currentFaction.equalsIgnoreCase(faction))
        {
            source.sendError(Text.literal("You are already in this faction."));
            return 0;
        }

        storage.factionSet(player.getUuid(), faction);
        FactionLeave.cancelForFactionChange(player);
        FactionStorage.announceJoin(source.getServer(), player, faction, color);
        return 1;
    }

    private static int viewFaction(ServerCommandSource source, ServerPlayerEntity target)
    {
        if (!(source.getEntity() instanceof ServerPlayerEntity executor))
        {
            source.sendError(Text.literal("This command must be run by a player"));
            return 0;
        }

        String faction = FactionStorage.get(source.getServer()).factionGet(target.getUuid());
        boolean self = target.getUuid().equals(executor.getUuid());
        if ("none".equals(faction))
        {
            executor.sendMessage(Text.literal(self ? "You are not in a faction" : target.getName().getString() + " is not in a faction"));
            return 1;
        }

        Formatting color = "Zephyr".equalsIgnoreCase(faction) ? Formatting.AQUA : Formatting.DARK_GREEN;
        executor.sendMessage(
            (self ? Text.literal("You are in faction: ").formatted(Formatting.WHITE)
                : Text.literal(target.getName().getString()).formatted(Formatting.GOLD)
                    .append(Text.literal(" is in faction: ").formatted(Formatting.WHITE)))
                .append(Text.literal(faction).formatted(color, Formatting.UNDERLINE)));
        return 1;
    }
}
