package oc.wastelands.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

class ClientFactionInventoryTest
{
    @Test
    void selectsFactionTexturesOnlyWhenAvailable()
    {
        Identifier vanilla = Identifier.ofVanilla("textures/gui/container/inventory.png");

        assertEquals(Identifier.of("wastelands-smp", "textures/gui/faction_inventory/terra.png"),
            ClientFactionInventory.texture("Terra", vanilla, id -> true));
        assertEquals(Identifier.of("wastelands-smp", "textures/gui/faction_inventory/zephyr.png"),
            ClientFactionInventory.texture("Zephyr", vanilla, id -> true));
        assertEquals(vanilla, ClientFactionInventory.texture("Terra", vanilla, id -> false));
        assertEquals(vanilla, ClientFactionInventory.texture("Zephyr", vanilla, id -> false));
        assertEquals(vanilla, ClientFactionInventory.texture("none", vanilla, id -> true));
    }
}
