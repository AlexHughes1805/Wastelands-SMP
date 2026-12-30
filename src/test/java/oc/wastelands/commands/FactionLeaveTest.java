package oc.wastelands.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;

import oc.wastelands.factions.FactionState;
import org.junit.jupiter.api.Test;

class FactionLeaveTest
{
    @Test
    void confirmationRemovesOnlyTheRequestingPlayersFaction()
    {
        UUID player = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        FactionState storage = new FactionState();
        storage.factionSet(player, "Zephyr");
        storage.factionSet(other, "Terra");

        assertEquals(FactionLeave.Result.IGNORED, FactionLeave.respond(player, "y", storage));
        FactionLeave.begin(player, "Zephyr");
        assertEquals(FactionLeave.Result.IGNORED, FactionLeave.respond(other, "y", storage));
        assertEquals(FactionLeave.Result.IGNORED, FactionLeave.respond(player, "hello", storage));
        assertEquals("Zephyr", storage.factionGet(player));
        assertEquals(FactionLeave.Result.LEFT, FactionLeave.respond(player, "Y", storage));
        assertEquals("none", storage.factionGet(player));
        assertEquals("Terra", storage.factionGet(other));
        assertEquals(FactionLeave.Result.IGNORED, FactionLeave.respond(player, "y", storage));
    }

    @Test
    void cancellationAndChangedFactionDoNotRemoveMembership()
    {
        UUID player = UUID.randomUUID();
        FactionState storage = new FactionState();
        storage.factionSet(player, "Zephyr");
        FactionLeave.begin(player, "Zephyr");
        assertEquals(FactionLeave.Result.CANCELLED, FactionLeave.respond(player, "n", storage));
        assertEquals(FactionLeave.Result.IGNORED, FactionLeave.respond(player, "y", storage));
        assertEquals("Zephyr", storage.factionGet(player));

        FactionLeave.begin(player, "Zephyr");
        storage.factionSet(player, "Terra");
        assertEquals(FactionLeave.Result.CHANGED, FactionLeave.respond(player, "y", storage));
        assertEquals("Terra", storage.factionGet(player));
        assertEquals(FactionLeave.Result.IGNORED, FactionLeave.respond(player, "y", storage));
    }
}
