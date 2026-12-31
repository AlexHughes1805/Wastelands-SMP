package oc.wastelands.client;

import java.util.function.Predicate;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import oc.wastelands.WastelandsSMP;

public class ClientFactionInventory
{
    private static final Identifier TERRA = WastelandsSMP.id("textures/gui/faction_inventory/terra.png");
    private static final Identifier ZEPHYR = WastelandsSMP.id("textures/gui/faction_inventory/zephyr.png");
    private static String faction = "none";

    public static void setFaction(String value)
    {
        faction = value;
    }

    public static Identifier texture(Identifier vanilla)
    {
        return texture(faction, vanilla, id -> MinecraftClient.getInstance().getResourceManager().getResource(id).isPresent());
    }

    static Identifier texture(String faction, Identifier vanilla, Predicate<Identifier> exists)
    {
        Identifier custom = switch (faction)
        {
            case "Terra" -> TERRA;
            case "Zephyr" -> ZEPHYR;
            default -> null;
        };
        return custom != null && exists.test(custom) ? custom : vanilla;
    }
}
