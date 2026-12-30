package oc.wastelands.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import com.mojang.serialization.JsonOps;
import oc.wastelands.factions.FactionState;
import org.junit.jupiter.api.Test;

class FactionJoinTest
{
    @Test
    void playerCanJoinOnlyWhenNotInAFaction()
    {
        UUID player = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        FactionState storage = new FactionState();

        assertTrue(storage.factionJoin(player, "Zephyr"));
        assertFalse(storage.factionJoin(player, "Zephyr"));
        assertFalse(storage.factionJoin(player, "Terra"));
        assertEquals("Zephyr", storage.factionGet(player));
        assertTrue(storage.factionJoin(other, "Terra"));

        storage = FactionState.CODEC.parse(JsonOps.INSTANCE,
            FactionState.CODEC.encodeStart(JsonOps.INSTANCE, storage).getOrThrow()).getOrThrow();
        assertFalse(storage.factionJoin(player, "Terra"));
        FactionLeave.begin(player, "Zephyr");
        assertEquals(FactionLeave.Result.CANCELLED, FactionLeave.respond(player, "n", storage));
        assertFalse(storage.factionJoin(player, "Terra"));
        FactionLeave.begin(player, "Zephyr");
        assertEquals(FactionLeave.Result.LEFT, FactionLeave.respond(player, "y", storage));
        assertTrue(storage.factionJoin(player, "Terra"));
        assertEquals("Terra", storage.factionGet(player));
        assertEquals("Terra", storage.factionGet(other));
    }
}
