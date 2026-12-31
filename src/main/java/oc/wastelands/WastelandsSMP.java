package oc.wastelands;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.util.Identifier;
import oc.wastelands.commands.commandRoot;
import oc.wastelands.commands.FactionLeave;
import oc.wastelands.network.SyncFactionPayload;
import oc.wastelands.network.SyncMaxFoodPayload;
import oc.wastelands.network.SyncPlayerStatusPayload;
import oc.wastelands.network.UpdatePlayerStatusPayload;
import oc.wastelands.status.PlayerStatusState;

public class WastelandsSMP implements ModInitializer {
	public static final String MOD_ID = "wastelands-smp";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize()
	{
		PayloadTypeRegistry.playS2C().register(SyncMaxFoodPayload.ID, SyncMaxFoodPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(SyncFactionPayload.ID, SyncFactionPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(SyncPlayerStatusPayload.ID, SyncPlayerStatusPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(UpdatePlayerStatusPayload.ID, UpdatePlayerStatusPayload.CODEC);
		PlayerStatusState.register();
		FactionLeave.registerEvents();

		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		LOGGER.info("Wastelands SMP mod starting");
		

		// initialise commands
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
		{
            commandRoot.register(dispatcher);
        });

		oc.wastelands.events.playerEvents.register(); // refresh when Minecraft is initialised
	}

	public static Identifier id(String path)
	{
		return Identifier.of(MOD_ID, path);
	}
}
