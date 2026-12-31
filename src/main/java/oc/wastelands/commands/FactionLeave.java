package oc.wastelands.commands;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.message.MessageType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import oc.wastelands.factions.FactionState;
import oc.wastelands.factions.FactionStorage;

public class FactionLeave
{
    private static final Map<UUID, String> pending = new HashMap<>();

    enum Result { IGNORED, CANCELLED, CHANGED, LEFT }

    static void begin(UUID player, String faction)
    {
        pending.put(player, faction);
    }

    static Result respond(UUID player, String message, FactionState storage)
    {
        if (!pending.containsKey(player) || (!"y".equalsIgnoreCase(message) && !"n".equalsIgnoreCase(message)))
        {
            return Result.IGNORED;
        }

        String faction = pending.remove(player);
        if ("n".equalsIgnoreCase(message))
        {
            return Result.CANCELLED;
        }
        if (!faction.equals(storage.factionGet(player)))
        {
            return Result.CHANGED;
        }
        storage.factionRemove(player);
        return Result.LEFT;
    }

    static void cancelForFactionChange(ServerPlayerEntity player)
    {
        if (pending.remove(player.getUuid()) != null)
        {
            player.sendMessage(Text.literal("Faction removal cancelled because your faction changed."));
        }
    }

    public static void attach(LiteralArgumentBuilder<ServerCommandSource> root)
    {
        root.then(CommandManager.literal("factionRemove").executes(ctx -> {
            var source = ctx.getSource();
            if (!(source.getEntity() instanceof ServerPlayerEntity player))
            {
                source.sendError(Text.literal("This command must be run by a player"));
                return 0;
            }

            String faction = FactionStorage.get(source.getServer()).factionGet(player.getUuid());
            if ("none".equals(faction))
            {
                source.sendError(Text.literal("You are not in a faction"));
                return 0;
            }

            begin(player.getUuid(), faction);
            player.sendMessage(Text.literal("Are you sure you want to leave " + faction + "? (y/n)"));
            return 1;
        }));
    }

    public static void registerEvents()
    {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> pending.remove(handler.getPlayer().getUuid()));
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, player, params) -> {
            String reply = message.getSignedContent().trim();
            if (!params.type().matchesKey(MessageType.CHAT) || !pending.containsKey(player.getUuid())
                || (!"y".equalsIgnoreCase(reply) && !"n".equalsIgnoreCase(reply)))
            {
                return true;
            }

            var storage = FactionStorage.get(player.getEntityWorld().getServer());
            String faction = storage.factionGet(player.getUuid());
            Result result = respond(player.getUuid(), reply, storage);
            switch (result)
            {
                case IGNORED -> { return true; }
                case CANCELLED -> player.sendMessage(Text.literal("Faction removal cancelled."));
                case CHANGED -> player.sendMessage(Text.literal("Your faction changed; faction removal cancelled."));
                case LEFT -> {
                    FactionStorage.syncFaction(player);
                    player.getEntityWorld().getServer().getPlayerManager().broadcast(
                        Text.literal(player.getName().getString()).formatted(Formatting.AQUA)
                            .append(Text.literal(" has left the faction: ").formatted(Formatting.WHITE))
                            .append(Text.literal(faction).formatted(Formatting.RED, Formatting.UNDERLINE)), false);
                    FactionStorage.refreshPlayerListName(player.getEntityWorld().getServer(), player);
                }
            }
            return false;
        });
    }
}
