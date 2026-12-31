package oc.wastelands.lives;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.UUID;
import java.util.stream.Stream;

import com.mojang.datafixers.DataFixerBuilder;
import net.minecraft.SharedConstants;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.GameMode;
import net.minecraft.world.PersistentStateManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlayerLivesStateTest
{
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
