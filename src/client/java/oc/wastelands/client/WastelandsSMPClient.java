package oc.wastelands.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.HungerManager;
import net.minecraft.util.Identifier;
import oc.wastelands.WastelandsSMP;
import oc.wastelands.network.SyncFactionPayload;
import oc.wastelands.network.SyncMaxFoodPayload;
import oc.wastelands.network.SyncPlayerStatusPayload;
import oc.wastelands.species.HungerCapacity;
import org.lwjgl.glfw.GLFW;

public class WastelandsSMPClient implements ClientModInitializer
{
	private static final Identifier EXTRA_FOOD_BAR = WastelandsSMP.id("extra_food_bar");
	private static final Identifier EMPTY_FOOD = Identifier.ofVanilla("hud/food_empty");
	private static final Identifier FULL_EXTRA_FOOD = WastelandsSMP.id("hud/extra_food_full");
	private static final Identifier HALF_EXTRA_FOOD = WastelandsSMP.id("hud/extra_food_half");
	private static volatile int maxFoodLevel = 20;

	@Override
	public void onInitializeClient()
	{
		KeyBinding statusKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.wastelands-smp.player_status", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K,
			KeyBinding.Category.MULTIPLAYER
		));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (statusKey.wasPressed()) {
				if (client.player != null && client.currentScreen == null) {
					client.setScreen(new StatusScreen());
				}
			}
		});

		ClientPlayNetworking.registerGlobalReceiver(SyncMaxFoodPayload.ID, (payload, context) -> {
			context.client().execute(() -> {
				maxFoodLevel = payload.maxFoodLevel();
				ClientPlayerEntity player = context.client().player;
				if (player != null) {
					HungerManager hunger = player.getHungerManager();
					if (hunger instanceof HungerCapacity capacity) {
						capacity.setMaxFoodLevel(payload.maxFoodLevel());
					}
				}
			});
		});

		ClientPlayNetworking.registerGlobalReceiver(SyncPlayerStatusPayload.ID, (payload, context) -> {
			context.client().execute(() -> {
				ClientPlayerStatuses.set(payload.playerId(), payload.status());
				if (context.client().player != null
					&& payload.playerId().equals(context.client().player.getUuid())
					&& context.client().currentScreen instanceof StatusScreen screen) {
					screen.refreshStatus();
				}
			});
		});

		ClientPlayNetworking.registerGlobalReceiver(SyncFactionPayload.ID, (payload, context) ->
			context.client().execute(() -> ClientFactionInventory.setFaction(payload.faction())));

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			maxFoodLevel = 20;
			ClientPlayerStatuses.clear();
			ClientFactionInventory.setFaction("none");
		});

		HudElementRegistry.attachElementAfter(
			VanillaHudElements.FOOD_BAR,
			EXTRA_FOOD_BAR,
			WastelandsSMPClient::renderExtraFood
		);
	}

	private static void renderExtraFood(DrawContext context, RenderTickCounter tickCounter)
	{
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || player.isCreative() || player.isSpectator()) {
			return;
		}

		HungerManager hunger = player.getHungerManager();
		int foodLevel = hunger.getFoodLevel();
		int capacity = hunger instanceof HungerCapacity hungerCapacity
			? Math.max(maxFoodLevel, hungerCapacity.getMaxFoodLevel())
			: maxFoodLevel;
		int extraIconCount = Math.max(0, (capacity - 20 + 1) / 2);
		if (extraIconCount == 0) {
			return;
		}

		int right = context.getScaledWindowWidth() / 2 + 91;
		int baseY = context.getScaledWindowHeight() - 39;
		int rowY = baseY - (player.getAir() < player.getMaxAir() ? 20 : 10);

		for (int index = 0; index < extraIconCount; index++) {
			int x = right - index * 8 - 9;
			context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, EMPTY_FOOD, x, rowY, 9, 9);

			int pointsInIcon = Math.max(0, Math.min(2, foodLevel - 20 - index * 2));
			if (pointsInIcon == 2) {
				context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, FULL_EXTRA_FOOD, x, rowY, 9, 9);
			} else if (pointsInIcon == 1) {
				context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, HALF_EXTRA_FOOD, x, rowY, 9, 9);
			}
		}
	}
}