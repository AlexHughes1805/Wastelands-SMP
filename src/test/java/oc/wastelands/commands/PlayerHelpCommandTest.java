package oc.wastelands.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import org.junit.jupiter.api.Test;

class PlayerHelpCommandTest
{
    @Test
    void ocHelpShowsStatusTipAndLinkWithoutChangingExistingHelp() throws Exception
    {
        List<Text> messages = new ArrayList<>();
        CommandOutput output = new CommandOutput() {
            public void sendMessage(Text message) { messages.add(message); }
            public boolean shouldReceiveFeedback() { return true; }
            public boolean shouldTrackOutput() { return false; }
            public boolean shouldBroadcastConsoleToOps() { return false; }
        };
        ServerCommandSource source = new ServerCommandSource(output, null, null, null, null, "test",
            Text.literal("test"), null, null);
        CommandDispatcher<ServerCommandSource> dispatcher = new CommandDispatcher<>();
        dispatcher.register(LiteralArgumentBuilder.<ServerCommandSource>literal("help")
            .executes(ctx -> {
                ctx.getSource().sendFeedback(() -> Text.literal("Existing help"), false);
                return 2;
            })
            .then(LiteralArgumentBuilder.<ServerCommandSource>literal("example").executes(ctx -> 3)));

        var root = LiteralArgumentBuilder.<ServerCommandSource>literal("oc");
        playerCmd.attachHelp(root);
        dispatcher.register(root);

        assertEquals(2, dispatcher.execute("help", source));
        assertEquals("Existing help", messages.get(0).getString());
        assertEquals(1, messages.size());
        assertEquals(1, dispatcher.execute("oc help", source));
        Text help = messages.get(1);
        assertEquals("Press K to open the status menu (default key). Mod documentation: [here]", help.getString());
        assertEquals(new ClickEvent.OpenUrl(URI.create(
            "https://docs.google.com/document/d/1v5v6e3Ejp7v9bUfRjpunesNpX_-cMkZUenFiqQHW8Rw/edit?usp=sharing")),
            help.getSiblings().getFirst().getStyle().getClickEvent());
        assertEquals(3, dispatcher.execute("help example", source));
    }
}
