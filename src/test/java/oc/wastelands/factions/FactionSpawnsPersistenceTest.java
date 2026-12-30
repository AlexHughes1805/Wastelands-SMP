package oc.wastelands.factions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import com.mojang.datafixers.DataFixerBuilder;
import net.minecraft.SharedConstants;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.PersistentStateManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FactionSpawnsPersistenceTest
{
    @Test
    void savesAndReloadsChangesAcrossServerStateManagers(@TempDir Path directory)
    {
        SharedConstants.createGameVersion();
        var fixer = new DataFixerBuilder(0).build().fixer();
        var registries = RegistryWrapper.WrapperLookup.of(Stream.empty());
        var zephyr = new FactionSpawns.Spawn("minecraft:overworld", 10, 70, -5, 90, 10);
        var movedZephyr = new FactionSpawns.Spawn("minecraft:overworld", 20, 75, 4, 0, 0);
        var terra = new FactionSpawns.Spawn("minecraft:the_nether", -20, 64, 12, -30, -5);

        try (var manager = new PersistentStateManager(directory, fixer, registries))
        {
            var state = manager.getOrCreate(FactionSpawns.TYPE);
            state.set("Zephyr", zephyr);
            state.set("Terra", terra);
            manager.save();
            assertFalse(state.isDirty());
            assertTrue(Files.exists(directory.resolve("wastelands_smp_faction_spawns.dat")));
            state.set("Zephyr", movedZephyr);
            assertTrue(state.isDirty());
        }

        try (var manager = new PersistentStateManager(directory, fixer, registries))
        {
            var state = manager.getOrCreate(FactionSpawns.TYPE);
            assertEquals(movedZephyr, state.get("Zephyr"));
            assertEquals(terra, state.get("Terra"));
            assertTrue(state.remove("Zephyr"));
            assertTrue(state.isDirty());
        }

        try (var manager = new PersistentStateManager(directory, fixer, registries))
        {
            var state = manager.getOrCreate(FactionSpawns.TYPE);
            assertNull(state.get("Zephyr"));
            assertEquals(terra, state.get("Terra"));
        }
    }
}
