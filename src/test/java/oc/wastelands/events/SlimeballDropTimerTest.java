package oc.wastelands.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class SlimeballDropTimerTest
{
    @Test
    void rollsOnceEveryTenMinutesAndRepeatsAfterFailure()
    {
        SlimeballDropTimer timer = new SlimeballDropTimer();
        UUID player = UUID.randomUUID();
        AtomicInteger rolls = new AtomicInteger();

        for (int tick = 0; tick < 11999; tick++)
        {
            assertFalse(timer.tick(player, true, () -> rolls.incrementAndGet()));
        }
        assertEquals(0, rolls.get());
        assertFalse(timer.tick(player, true, () -> rolls.incrementAndGet()));
        assertEquals(1, rolls.get());

        for (int tick = 0; tick < 11999; tick++)
        {
            assertFalse(timer.tick(player, true, () -> 0));
        }
        assertTrue(timer.tick(player, true, () -> 0));
    }

    @Test
    void rollsSucceedForExactlyOneOfTenOutcomes()
    {
        for (int outcome = 0; outcome < 10; outcome++)
        {
            SlimeballDropTimer timer = new SlimeballDropTimer();
            UUID player = UUID.randomUUID();
            for (int tick = 0; tick < 11999; tick++)
            {
                assertFalse(timer.tick(player, true, () -> 0));
            }
            int roll = outcome;
            assertEquals(outcome == 0, timer.tick(player, true, () -> roll));
        }
    }

    @Test
    void timersAreIndependentAndResetOnDisconnectOrSpeciesChange()
    {
        SlimeballDropTimer timer = new SlimeballDropTimer();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        for (int tick = 0; tick < 11999; tick++)
        {
            assertFalse(timer.tick(first, true, () -> 0));
            assertFalse(timer.tick(second, true, () -> 0));
        }

        timer.remove(first);
        assertTrue(timer.tick(second, true, () -> 0));
        assertFalse(timer.tick(first, true, () -> 0));
        for (int tick = 0; tick < 200; tick++)
        {
            assertFalse(timer.tick(second, true, () -> 0));
        }
        assertFalse(timer.tick(second, false, () -> 0));
        for (int tick = 0; tick < 11998; tick++)
        {
            assertFalse(timer.tick(first, true, () -> 0));
            assertFalse(timer.tick(second, false, () -> 0));
        }
        assertTrue(timer.tick(first, true, () -> 0));
        for (int tick = 0; tick < 11999; tick++)
        {
            assertFalse(timer.tick(second, true, () -> 0));
        }
        assertTrue(timer.tick(second, true, () -> 0));
    }
}
