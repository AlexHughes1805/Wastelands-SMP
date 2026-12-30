package oc.wastelands.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import com.mojang.serialization.JsonOps;
import oc.wastelands.augments.AugmentState;
import oc.wastelands.species.SpeciesState;
import org.junit.jupiter.api.Test;

class SelectionCommandTest
{
    @Test
    void defaultChoicesAreExplicitAndPersistentlyLocked()
    {
        UUID player = UUID.randomUUID();
        SpeciesState species = new SpeciesState();
        AugmentState augment = new AugmentState();

        assertTrue(species.speciesChoose(player, "human"));
        assertTrue(augment.augmentChoose(player, "none"));
        species = SpeciesState.CODEC.parse(JsonOps.INSTANCE,
            SpeciesState.CODEC.encodeStart(JsonOps.INSTANCE, species).getOrThrow()).getOrThrow();
        augment = AugmentState.CODEC.parse(JsonOps.INSTANCE,
            AugmentState.CODEC.encodeStart(JsonOps.INSTANCE, augment).getOrThrow()).getOrThrow();

        assertFalse(species.speciesChoose(player, "slimekind"));
        assertFalse(augment.augmentChoose(player, "fast"));
        assertEquals("human", species.speciesGet(player));
        assertEquals("none", augment.augmentGet(player));
    }

    @Test
    void existingSelectionsAndAdminChangesRemainLocked()
    {
        UUID player = UUID.randomUUID();
        SpeciesState species = new SpeciesState();
        AugmentState augment = new AugmentState();
        species.speciesSet(player, "slimekind");
        augment.augmentSet(player, "fast");
        species = SpeciesState.CODEC.parse(JsonOps.INSTANCE,
            SpeciesState.CODEC.encodeStart(JsonOps.INSTANCE, species).getOrThrow()).getOrThrow();
        augment = AugmentState.CODEC.parse(JsonOps.INSTANCE,
            AugmentState.CODEC.encodeStart(JsonOps.INSTANCE, augment).getOrThrow()).getOrThrow();
        assertFalse(species.speciesChoose(player, "human"));
        assertFalse(augment.augmentChoose(player, "none"));

        species.speciesSet(player, "human");
        augment.augmentSet(player, "none");
        assertFalse(species.speciesChoose(player, "skybourne"));
        assertFalse(augment.augmentChoose(player, "highJump"));
        assertEquals("human", species.speciesGet(player));
        assertEquals("none", augment.augmentGet(player));
    }

}
