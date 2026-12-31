package oc.wastelands.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import org.junit.jupiter.api.Test;

class PlayerLivesCommandTest
{
    @Test
    void viewLivesRequiresAPlayer() throws Exception
    {
        List<Text> messages = new ArrayList<>();
        CommandOutput output = new CommandOutput() {
            @Override
            public void sendMessage(Text message) { messages.add(message); }
            @Override
            public boolean shouldReceiveFeedback() { return true; }
            @Override
            public boolean shouldTrackOutput() { return true; }
            @Override
            public boolean shouldBroadcastConsoleToOps() { return false; }
        };
        var source = new ServerCommandSource(output, null, null, null, null, "console",
            Text.literal("console"), null, null);
        CommandDispatcher<ServerCommandSource> dispatcher = new CommandDispatcher<>();
        var root = LiteralArgumentBuilder.<ServerCommandSource>literal("oc");
        playerCmd.attachLives(root);
        dispatcher.register(root);

        assertEquals(0, dispatcher.execute("oc viewLives", source));
        assertEquals("This command must be run by a player", messages.getFirst().getString());
    }
}
