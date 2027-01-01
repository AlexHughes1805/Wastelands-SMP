package oc.wastelands.commands;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.minecraft.command.CommandSource;
import net.minecraft.command.EntitySelector;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.PlayerConfigEntry;
import net.minecraft.server.WhitelistEntry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class WhitelistPlayerArgumentType implements ArgumentType<WhitelistPlayerArgumentType.Input>
{
    public static final WhitelistPlayerArgumentType INSTANCE = new WhitelistPlayerArgumentType();

    public record Input(String name, EntitySelector selector) {}

    public record Target(UUID uuid, String name, ServerPlayerEntity onlinePlayer) {}

    private WhitelistPlayerArgumentType() {}

    @Override
    public Input parse(StringReader reader) throws CommandSyntaxException
    {
        if (reader.canRead() && reader.peek() == '@')
        {
            return new Input(null, EntityArgumentType.player().parse(reader));
        }
        return new Input(StringArgumentType.word().parse(reader), null);
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(
        CommandContext<S> context, SuggestionsBuilder builder)
    {
        if (builder.getRemaining().startsWith("@"))
        {
            return EntityArgumentType.player().listSuggestions(context, builder);
        }
        if (context.getSource() instanceof ServerCommandSource source)
        {
            var manager = source.getServer().getPlayerManager();
            List<String> names = Stream.concat(
                Arrays.stream(manager.getPlayerNames()),
                Arrays.stream(manager.getWhitelistedNames())
            ).distinct().sorted().toList();
            return CommandSource.suggestMatching(names, builder);
        }
        return builder.buildFuture();
    }

    @Override
    public List<String> getExamples()
    {
        return List.of("Steve", "@s");
    }

    static Target resolve(ServerCommandSource source, Input input) throws CommandSyntaxException
    {
        if (input.selector() != null)
        {
            ServerPlayerEntity player = input.selector().getPlayer(source);
            return new Target(player.getUuid(), player.getName().getString(), player);
        }

        var manager = source.getServer().getPlayerManager();
        ServerPlayerEntity onlinePlayer = manager.getPlayer(input.name());
        if (onlinePlayer != null)
        {
            return new Target(onlinePlayer.getUuid(), onlinePlayer.getName().getString(), onlinePlayer);
        }

        Optional<PlayerConfigEntry> profile = findWhitelistedProfile(manager.getWhitelist().values(), input.name());
        if (profile.isPresent())
        {
            PlayerConfigEntry entry = profile.get();
            return new Target(entry.id(), entry.name(), null);
        }

        throw new SimpleCommandExceptionType(
            Text.literal("Player " + input.name() + " is not online or on the server whitelist")
        ).create();
    }

    static Optional<PlayerConfigEntry> findWhitelistedProfile(Iterable<WhitelistEntry> entries, String name)
    {
        for (WhitelistEntry entry : entries)
        {
            PlayerConfigEntry profile = entry.getKey();
            if (profile.name().equalsIgnoreCase(name))
            {
                return Optional.of(profile);
            }
        }
        return Optional.empty();
    }
}
