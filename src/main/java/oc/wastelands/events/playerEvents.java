package oc.wastelands.events;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.world.GameMode;

import oc.wastelands.WastelandsSMP;
import oc.wastelands.augments.Augment;
import oc.wastelands.augments.AugmentStorage;
import oc.wastelands.factions.FactionStorage;
import oc.wastelands.lives.PlayerLivesState;
import oc.wastelands.species.Species;
import oc.wastelands.species.SpeciesStorage;

public class playerEvents {

    public static void register()
    {
        SlimeballDropTimer slimeballTimer = new SlimeballDropTimer();

        ServerTickEvents.END_SERVER_TICK.register(server ->
        {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList())
            {
                boolean slimekind = "slimekind".equalsIgnoreCase(SpeciesStorage.speciesGet(player));
                if (slimeballTimer.tick(player.getUuid(), slimekind, () -> player.getRandom().nextInt(10)))
                {
                    player.dropItem(new ItemStack(Items.SLIME_BALL, player.getRandom().nextInt(3) + 1), false);
                }
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
            slimeballTimer.remove(handler.getPlayer().getUuid()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> slimeballTimer.clear());

        // when player joins the server
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
        {

            ServerPlayerEntity player = handler.getPlayer();

            enforceElimination(player);
            FactionStorage.syncFaction(player);
            FactionStorage.refreshPlayerListName(server, player); // refresh player list to show colours based on the faction
            SpeciesStorage.abilities(handler.player); // apply abilities based on player species
        });

        // reapply abilities when the player respawns
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) ->
        {
            SpeciesStorage.abilities(newPlayer);
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> enforceElimination(newPlayer));

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayerEntity player)
            {
                PlayerLivesState.get(player.getEntityWorld().getServer()).loseLife(player.getUuid());
            }
        });

        // Fall damage immunity
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity player)) return true;

            Species species = SpeciesStorage.getSpeciesObj(player);
            Augment augment = AugmentStorage.getAugmentObj(player);

            if ((species.noFallDamage || augment.noFallDamage) && source.isIn(DamageTypeTags.IS_FALL))
            {
                return false;
            }

            return true;
        });

    }

    private static void enforceElimination(ServerPlayerEntity player)
    {
        var lives = PlayerLivesState.get(player.getEntityWorld().getServer());
        if (lives.isEliminated(player.getUuid()))
        {
            lives.setPendingSurvivalRestore(player.getUuid(), false);
            if (!player.isSpectator() && !player.changeGameMode(GameMode.SPECTATOR))
            {
                WastelandsSMP.LOGGER.error("Could not put eliminated player {} into spectator mode", player.getUuid());
                player.sendMessage(Text.literal("Could not enter spectator mode; contact an admin."));
            }
        }
        else if (lives.hasPendingSurvivalRestore(player.getUuid()))
        {
            if (!player.isSpectator() || player.changeGameMode(GameMode.SURVIVAL))
            {
                lives.setPendingSurvivalRestore(player.getUuid(), false);
            }
            else
            {
                WastelandsSMP.LOGGER.error("Could not restore player {} to survival mode after an offline lives update",
                    player.getUuid());
                player.sendMessage(Text.literal("Could not enter survival mode; contact an admin."));
            }
        }
    }
}
