package com.pvpbot.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvpbot.PvpBotMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.EntityRenderers;
import org.lwjgl.glfw.GLFW;

public class PvpBotClient implements ClientModInitializer {
    public static KeyMapping openMenuKey;

    @Override
    public void onInitializeClient() {
        EntityRenderers.register(PvpBotMod.BOT, PvpBotRenderer::new);

        KeyMapping.Category category = KeyMapping.Category.register(PvpBotMod.id("main"));
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.pvpbot.open_menu",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_CONTROL,
                category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.consumeClick()) {
                if (client.player != null && client.screen == null) {
                    client.setScreen(new PvpBotScreen());
                }
            }
        });
    }
}
