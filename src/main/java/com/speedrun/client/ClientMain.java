package com.speedrun.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import com.speedrun.client.gui.PlayerListScreen;
import com.speedrun.client.tracker.PlayerScanner;

public class ClientMain implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("userfinder");
    private static KeyBinding playerListKey;

    @Override
    public void onInitializeClient() {
        LOGGER.info("User Finder Initialized!");

        playerListKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.userfinder.playerlist",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.userfinder.general"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (playerListKey.wasPressed()) {
                client.setScreen(new PlayerListScreen());
            }
            if (client.world != null) {
                PlayerScanner.updateLoadedPlayers();
            }
        });
    }
}
