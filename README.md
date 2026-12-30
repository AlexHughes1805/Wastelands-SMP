# Wormhole SMP

## Setup

For setup instructions, please see the [Fabric Documentation page](https://docs.fabricmc.net/develop/getting-started/creating-a-project#setting-up) related to the IDE that you are using.

## Species and augments

Players can choose a species once with `/oc speciesSet <species>` and, while human, an augment once with `/oc human setAugment <augment>`. Explicitly choosing `human` or `none` also counts as a choice.

Admins with owner-level command permission can change an online player's choices using `/oc admin speciesSet <player> <species>` and `/oc admin augmentSet <player> <augment>`. Augments only take effect while the player is human; an admin can set one for another species for later use.

Existing saved selections remain locked. Players who previously used the default human species without explicitly saving a species, or had no saved augment, have one selection available for that choice.

## Factions

Use `/oc viewFaction` to view your own faction, or `/oc viewFaction <player>` to view another player's.

If you are not already in a faction, use `/oc factionJoin zephyr` or `/oc factionJoin terra` to join one.

Use `/oc factionRemove`, then reply `y` or `n` in chat to confirm or cancel. Other messages are sent normally; the confirmation remains pending until answered, the faction changes, or the player disconnects.

Admins can set faction spawns at their current position and dimension with `/oc admin factionSpawnSet zephyr` or `/oc admin factionSpawnSet terra`. They can visit them with `/oc admin factionSpawnTeleport zephyr` or `/oc admin factionSpawnTeleport terra`.

To remove one, use `/oc admin factionSpawnRemove zephyr` or `/oc admin factionSpawnRemove terra`.

Faction spawns are saved with the server world and persist across restarts. Changes are written during normal world saves, including `/save-all` and a clean server shutdown.

Joining a faction sends the player to its spawn. On death, the faction spawn is used when the player has no usable personal respawn point; beds and respawn anchors take priority. If a faction spawn is not configured or its dimension is unavailable, normal Minecraft respawning is used.

## License

This template is available under the CC0 license. Feel free to learn from it and incorporate it in your own projects.
