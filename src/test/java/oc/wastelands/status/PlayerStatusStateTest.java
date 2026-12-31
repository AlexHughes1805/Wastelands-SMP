package oc.wastelands.status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import oc.wastelands.network.SyncPlayerStatusPayload;
import oc.wastelands.network.SyncFactionPayload;
import oc.wastelands.network.UpdatePlayerStatusPayload;
import org.junit.jupiter.api.Test;

class PlayerStatusStateTest
{
    @Test
    void statusesSurviveSerialization()
    {
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();
        PlayerStatusState state = new PlayerStatusState();
        state.setStatus(firstPlayer, new PlayerStatus(1, 1, 2));
        state.setStatus(secondPlayer, new PlayerStatus(0, 0, 1));

        var saved = PlayerStatusState.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
        PlayerStatusState loaded = PlayerStatusState.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();

        assertEquals(new PlayerStatus(1, 1, 2), loaded.getStatus(firstPlayer));
        assertEquals(new PlayerStatus(0, 0, 1), loaded.getStatus(secondPlayer));
        assertEquals(PlayerStatus.DEFAULT, loaded.getStatus(UUID.randomUUID()));
    }

    @Test
    void invalidStatusValuesAreRejected()
    {
        assertTrue(PlayerStatus.DEFAULT.isValid());
        assertTrue(new PlayerStatus(1, 1, 2).isValid());
        assertFalse(new PlayerStatus(-1, 0, 0).isValid());
        assertFalse(new PlayerStatus(0, 2, 0).isValid());
        assertFalse(new PlayerStatus(0, 0, 3).isValid());
        assertTrue(PlayerStatus.CODEC.encodeStart(JsonOps.INSTANCE, new PlayerStatus(0, 0, 3)).error().isPresent());
    }

    @Test
    void statusPacketsSurviveSerialization()
    {
        PlayerStatus status = new PlayerStatus(1, 1, 2);
        UpdatePlayerStatusPayload update = new UpdatePlayerStatusPayload(status);
        SyncPlayerStatusPayload sync = new SyncPlayerStatusPayload(UUID.randomUUID(), status);
        RegistryByteBuf buffer = new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
        try
        {
            UpdatePlayerStatusPayload.CODEC.encode(buffer, update);
            assertEquals(update, UpdatePlayerStatusPayload.CODEC.decode(buffer));

            buffer.clear();
            SyncPlayerStatusPayload.CODEC.encode(buffer, sync);
            assertEquals(sync, SyncPlayerStatusPayload.CODEC.decode(buffer));
        }
        finally
        {
            buffer.release();
        }
    }

    @Test
    void factionPacketsSurviveSerialization()
    {
        RegistryByteBuf buffer = new RegistryByteBuf(Unpooled.buffer(), DynamicRegistryManager.EMPTY);
        try
        {
            for (String faction : new String[] { "Terra", "Zephyr", "none" })
            {
                buffer.clear();
                var payload = new SyncFactionPayload(faction);
                SyncFactionPayload.CODEC.encode(buffer, payload);
                assertEquals(payload, SyncFactionPayload.CODEC.decode(buffer));
            }
        }
        finally
        {
            buffer.release();
        }
    }
}