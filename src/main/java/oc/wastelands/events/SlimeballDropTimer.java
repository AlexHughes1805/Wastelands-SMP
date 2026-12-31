package oc.wastelands.events;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntSupplier;

final class SlimeballDropTimer
{
    private static final int INTERVAL_TICKS = 10 * 60 * 20;
    private final Map<UUID, Integer> elapsedTicks = new HashMap<>();

    boolean tick(UUID player, boolean slimekind, IntSupplier roll)
    {
        if (!slimekind)
        {
            elapsedTicks.remove(player);
            return false;
        }

        int elapsed = elapsedTicks.getOrDefault(player, 0) + 1;
        if (elapsed < INTERVAL_TICKS)
        {
            elapsedTicks.put(player, elapsed);
            return false;
        }

        elapsedTicks.remove(player);
        return roll.getAsInt() == 0;
    }

    void remove(UUID player)
    {
        elapsedTicks.remove(player);
    }

    void clear()
    {
        elapsedTicks.clear();
    }
}
