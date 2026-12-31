package oc.wastelands.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import net.minecraft.util.Formatting;
import oc.wastelands.factions.FactionSpawns;
import org.junit.jupiter.api.Test;

class FactionSpawnsTest
{
    @Test
    void teleportAllFeedbackShowsFactionCountsAndColors()
    {
        var feedback = adminCmd.factionSpawnTpAllFeedback(2, 3);

        assertEquals("Teleported 2 Terra and 3 Zephyr players to spawn", feedback.getString());
        assertEquals(Formatting.DARK_GREEN.getColorValue(), feedback.getSiblings().get(0).getStyle().getColor().getRgb());
        assertEquals(Formatting.AQUA.getColorValue(), feedback.getSiblings().get(2).getStyle().getColor().getRgb());
    }

    @Test
    void factionSpawnsSurviveSerializationAndRemainSeparate()
    {
        FactionSpawns state = new FactionSpawns();
        var zephyr = new FactionSpawns.Spawn("minecraft:overworld", 10, 70, -5, 90, 10);
        var terra = new FactionSpawns.Spawn("minecraft:the_nether", -20, 64, 12, -30, -5);
        state.set("Zephyr", zephyr);
        state.set("Terra", terra);

        var saved = FactionSpawns.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
        FactionSpawns loaded = FactionSpawns.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(zephyr, loaded.get("Zephyr"));
        assertEquals(terra, loaded.get("Terra"));
        assertNull(loaded.get("none"));
    }

    @Test
    void removingASpawnPersistsWithoutAffectingTheOther()
    {
        FactionSpawns state = new FactionSpawns();
        var zephyr = new FactionSpawns.Spawn("minecraft:overworld", 10, 70, -5, 90, 10);
        var terra = new FactionSpawns.Spawn("minecraft:the_nether", -20, 64, 12, -30, -5);
        state.set("Zephyr", zephyr);
        state.set("Terra", terra);

        assertTrue(state.remove("Zephyr"));
        assertFalse(state.remove("Zephyr"));
        var saved = FactionSpawns.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
        FactionSpawns loaded = FactionSpawns.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertNull(loaded.get("Zephyr"));
        assertEquals(terra, loaded.get("Terra"));
    }

    @Test
    void onlyDeathWithoutAUsablePersonalSpawnUsesFactionSpawn()
    {
        assertTrue(FactionSpawns.useFactionSpawn(true, false, false, false));
        assertTrue(FactionSpawns.useFactionSpawn(true, true, true, true));
        assertTrue(FactionSpawns.useFactionSpawn(true, true, false, false));
        assertFalse(FactionSpawns.useFactionSpawn(true, true, false, true));
        assertFalse(FactionSpawns.useFactionSpawn(false, false, false, false));
    }
}
