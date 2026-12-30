package oc.wastelands.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import oc.wastelands.augments.AugmentRegistry;
import oc.wastelands.augments.AugmentStorage;
import oc.wastelands.species.SpeciesStorage;

public class humanCmd
{
    public static void attach(LiteralArgumentBuilder<ServerCommandSource> root)
    {
        var setAugment = LiteralArgumentBuilder.<ServerCommandSource>literal("setAugment");

        for (String augmentName : AugmentRegistry.AUGMENT.keySet().stream().sorted().toList())
        {
            setAugment.then(LiteralArgumentBuilder.<ServerCommandSource>literal(augmentName).executes(ctx -> {
                var source = ctx.getSource();
                if (!(source.getEntity() instanceof ServerPlayerEntity player))
                {
                    source.sendError(Text.literal("This command must be run by a player"));
                    return 0;
                }

                if (!"human".equalsIgnoreCase(SpeciesStorage.speciesGet(player)))
                {
                    source.sendError(Text.literal("Only humans can select augments"));
                    return 0;
                }

                var storage = AugmentStorage.get(source.getServer());
                if (!storage.augmentChoose(player.getUuid(), augmentName))
                {
                    source.sendError(Text.literal("You have already chosen an augment, ask an admin to change it"));
                    return 0;
                }

                AugmentStorage.abilities(player);
                player.sendMessage(Text.literal("You have selected the augment: ").formatted(Formatting.WHITE)
                    .append(Text.literal(augmentName).formatted(Formatting.GOLD, Formatting.UNDERLINE)));
                return 1;
            }));
        }

        root.then(LiteralArgumentBuilder.<ServerCommandSource>literal("human").then(setAugment));
    }
}
