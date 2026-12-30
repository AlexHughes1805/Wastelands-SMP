package oc.wastelands.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.serialization.JsonOps;
import net.minecraft.server.command.ServerCommandSource;
import oc.wastelands.augments.AugmentRegistry;
import oc.wastelands.augments.AugmentState;
import org.junit.jupiter.api.Test;

class HumanAugmentCommandTest
{
    @Test
    void registersEveryAugmentAsACommand()
    {
        CommandDispatcher<ServerCommandSource> dispatcher = new CommandDispatcher<>();
        var root = LiteralArgumentBuilder.<ServerCommandSource>literal("oc");
        humanCmd.attach(root);
        dispatcher.register(root);

        for (String augment : AugmentRegistry.AUGMENT.keySet())
        {
            var parsed = dispatcher.parse("oc human setAugment " + augment, (ServerCommandSource) null);
            assertFalse(parsed.getReader().canRead(), augment);
            assertNotNull(parsed.getContext().getCommand(), augment);
        }
    }

    @Test
    void registeredEffectsAndLegacyDamageNameAreCorrect()
    {
        assertTrue(AugmentRegistry.get("nightVision").nightVision);
        assertTrue(AugmentRegistry.get("noFallDamage").noFallDamage);
        assertTrue(AugmentRegistry.get("slowHunger").slowHunger);
        assertEquals(0.75, AugmentRegistry.get("reducedDamage").damageMultiplier);
        assertEquals(0.75, AugmentRegistry.get("reducedDamge").damageMultiplier);
        assertEquals(1.5, AugmentRegistry.get("fast").speedMultiplier);
        assertEquals(1.5, AugmentRegistry.get("highJump").jumpMultiplier);
    }

    @Test
    void selectedAugmentSurvivesSerialization()
    {
        UUID playerId = UUID.randomUUID();
        AugmentState state = new AugmentState();
        state.augmentSet(playerId, "nightVision");

        var saved = AugmentState.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
        AugmentState loaded = AugmentState.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();

        assertEquals("nightVision", loaded.augmentGet(playerId));
        loaded.augmentRemove(playerId);
        assertEquals("none", loaded.augmentGet(playerId));
    }
}