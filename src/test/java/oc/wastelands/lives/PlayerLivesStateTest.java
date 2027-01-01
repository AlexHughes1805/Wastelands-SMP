package oc.wastelands.lives;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.UUID;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.datafixers.DataFixerBuilder;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.GameMode;
import net.minecraft.world.PersistentStateManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlayerLivesStateTest
{
    @Test
    void immunityBlocksLifeLossAndEliminationUntilDisabled()
    {
        var state = new PlayerLivesState();
        UUID player = UUID.randomUUID();
        state.loseLife(player);
        state.loseLife(player);
        state.loseLife(player);

        state.setImmune(player, true);
        assertFalse(state.isEliminated(player));
        assertTrue(state.canChangeGameMode(player, GameMode.SURVIVAL));
        state.reset(player);
        assertEquals(3, state.loseLife(player));

        var saved = PlayerLivesState.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
        assertTrue(PlayerLivesState.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow().isImmune(player));

        state.setImmune(player, false);
        assertEquals(2, state.loseLife(player));
    }

    @Test
    void loadsSavesFromBeforeImmunity()
    {
        UUID player = UUID.randomUUID();
        var legacy = new JsonObject();
        legacy.addProperty(player.toString(), 1);

        var state = PlayerLivesState.CODEC.parse(JsonOps.INSTANCE, legacy).getOrThrow();

        assertEquals(1, state.getLives(player));
        assertFalse(state.isImmune(player));
    }

    @Test
    void loadsCurrentStateWithoutPendingRestoreFieldAndPersistsPendingRestores()
    {
        UUID player = UUID.randomUUID();
        var saved = new JsonObject();
        var savedLives = new JsonObject();
        savedLives.addProperty(player.toString(), 0);
        saved.add("lives", savedLives);
        saved.add("immune", new JsonArray());

        var state = PlayerLivesState.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertFalse(state.hasPendingSurvivalRestore(player));

        state.setPendingSurvivalRestore(player, true);
        var roundTrip = PlayerLivesState.CODEC.parse(JsonOps.INSTANCE,
            PlayerLivesState.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow()).getOrThrow();
        assertTrue(roundTrip.hasPendingSurvivalRestore(player));
        roundTrip.setPendingSurvivalRestore(player, false);
        assertFalse(roundTrip.hasPendingSurvivalRestore(player));
    }

    @Test
    void livesPersistAndOnlyResetPlayerCanLeaveSpectator(@TempDir Path directory)
    {
        SharedConstants.createGameVersion();
        var fixer = new DataFixerBuilder(0).build().fixer();
        var registries = RegistryWrapper.WrapperLookup.of(Stream.empty());
        UUID player = UUID.randomUUID();
        UUID other = UUID.randomUUID();

        try (var manager = new PersistentStateManager(directory, fixer, registries))
        {
            var state = manager.getOrCreate(PlayerLivesState.TYPE);
            assertEquals(3, state.getLives(player));
            assertEquals(2, state.loseLife(player));
            assertEquals(1, state.loseLife(player));
            assertEquals(0, state.loseLife(player));
            assertEquals(0, state.loseLife(player));
            assertEquals(2, state.loseLife(other));
            assertFalse(state.canChangeGameMode(player, GameMode.SURVIVAL));
            assertFalse(state.canChangeGameMode(player, GameMode.CREATIVE));
            assertTrue(state.canChangeGameMode(player, GameMode.SPECTATOR));
        }

        try (var manager = new PersistentStateManager(directory, fixer, registries))
        {
            var state = manager.getOrCreate(PlayerLivesState.TYPE);
            assertEquals(0, state.getLives(player));
            assertEquals(2, state.getLives(other));
            state.reset(player);
            assertEquals(3, state.getLives(player));
            assertTrue(state.canChangeGameMode(player, GameMode.SURVIVAL));
            assertEquals(2, state.getLives(other));
        }

        try (var manager = new PersistentStateManager(directory, fixer, registries))
        {
            var state = manager.getOrCreate(PlayerLivesState.TYPE);
            assertEquals(3, state.getLives(player));
            assertEquals(2, state.getLives(other));
        }
    }
}
