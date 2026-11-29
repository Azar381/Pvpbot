package com.pvpbot.client;

import com.pvpbot.logic.BotSettings;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Remembers the menu choices between game sessions (config/pvpbot.txt). */
public final class ClientSettings {
    private static BotSettings current;

    private ClientSettings() {
    }

    public static BotSettings get() {
        if (current == null) {
            current = load();
        }
        return current;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("pvpbot.txt");
    }

    private static BotSettings load() {
        try {
            if (Files.exists(file())) {
                return BotSettings.decode(Files.readString(file(), StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            System.err.println("[pvpbot] Could not read settings: " + e.getMessage());
        }
        return new BotSettings();
    }

    public static void save() {
        try {
            Files.writeString(file(), get().encode(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[pvpbot] Could not save settings: " + e.getMessage());
        }
    }
}
