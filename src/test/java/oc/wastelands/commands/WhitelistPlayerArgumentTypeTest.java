package oc.wastelands.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import com.mojang.brigadier.StringReader;
import net.minecraft.server.PlayerConfigEntry;
import net.minecraft.server.WhitelistEntry;
import org.junit.jupiter.api.Test;

class WhitelistPlayerArgumentTypeTest
{
    @Test
    void resolvesOfflineNamesFromWhitelistIgnoringCase()
    {
        UUID playerId = UUID.randomUUID();
        var whitelist = List.of(new WhitelistEntry(new PlayerConfigEntry(playerId, "OfflinePlayer")));

        var profile = WhitelistPlayerArgumentType.findWhitelistedProfile(whitelist, "offlineplayer");

        assertTrue(profile.isPresent());
        assertEquals(playerId, profile.get().id());
        assertTrue(WhitelistPlayerArgumentType.findWhitelistedProfile(whitelist, "NotWhitelisted").isEmpty());
    }

    @Test
    void acceptsPlayerNamesAndKeepsOnlineSelectorSupport() throws Exception
    {
        var name = WhitelistPlayerArgumentType.INSTANCE.parse(new StringReader("OfflinePlayer"));
        var selector = WhitelistPlayerArgumentType.INSTANCE.parse(new StringReader("@s"));

        assertEquals("OfflinePlayer", name.name());
        assertTrue(selector.selector().usesAt());
    }
}
