package com.arstan.costumefishing.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public class CostumeFishingAutoClient implements ClientModInitializer {
	private static final FishingController CONTROLLER = new FishingController();

	public static FishingController controller() {
		return CONTROLLER;
	}

	@Override
	public void onInitializeClient() {
		CONTROLLER.loadConfig();

		KeyMapping toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.costume-fishing-auto.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, KeyMapping.Category.MISC));
		KeyMapping debug = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.costume-fishing-auto.debug", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_L, KeyMapping.Category.MISC));

		// Untuk HP/launcher tanpa tombol K: ketik /cfa (ON/OFF) atau /cfa debug.
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
				dispatcher.register(ClientCommandManager.literal("cfa")
						.executes(context -> {
							CONTROLLER.toggle(Minecraft.getInstance());
							return 1;
						})
						.then(ClientCommandManager.literal("debug").executes(context -> {
							CONTROLLER.toggleDebug(Minecraft.getInstance());
							return 1;
						}))));

		ClientReceiveMessageEvents.GAME.register((message, overlay) ->
				CONTROLLER.onText(overlay ? "actionbar" : "chat", message));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggle.consumeClick()) CONTROLLER.toggle(client);
			while (debug.consumeClick()) CONTROLLER.toggleDebug(client);
			CONTROLLER.tick(client);
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> CONTROLLER.stop(client));
	}
}
