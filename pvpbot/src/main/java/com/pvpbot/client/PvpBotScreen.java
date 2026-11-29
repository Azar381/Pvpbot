package com.pvpbot.client;

import com.pvpbot.logic.BotSettings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** The practice menu, opened with Right Ctrl. */
public class PvpBotScreen extends Screen {
    private static final int COLUMN = 150;
    private static final int GAP = 8;
    private static final int ROW = 22;
    private static final int PANEL_WIDTH = COLUMN * 2 + GAP;
    private static final int PANEL_HEIGHT = ROW * 8 + 20;

    private boolean changed = true;
    private int top;

    public PvpBotScreen() {
        super(Component.literal("PvP Practice Bot"));
    }

    @Override
    protected void init() {
        BotSettings settings = ClientSettings.get();
        int left = width / 2 - PANEL_WIDTH / 2;
        int right = left + COLUMN + GAP;
        top = Math.max(20, (height - PANEL_HEIGHT) / 2);

        addButton(left, row(0), COLUMN, "Difficulty: " + settings.difficulty.label, button -> {
            settings.applyDifficulty(settings.difficulty.next());
            changed = true;
            // The sliders follow the preset, so redraw the whole menu.
            rebuildWidgets();
        });
        addButton(right, row(0), COLUMN, "Bot kit: " + settings.kit.label, button -> {
            settings.kit = settings.kit.next();
            changed = true;
            button.setMessage(Component.literal("Bot kit: " + settings.kit.label));
        });

        addSlider(left, row(1), BotSettings.MIN_REACH, BotSettings.MAX_REACH, settings.reachTenths,
                value -> "Reach: " + (value / 10) + "." + (value % 10),
                value -> settings.reachTenths = value);
        addSlider(right, row(1), BotSettings.MIN_HEALTH, BotSettings.MAX_HEALTH, settings.health,
                value -> "Bot health: " + value,
                value -> settings.health = value);
        addSlider(left, row(2), BotSettings.MIN_REACTION, BotSettings.MAX_REACTION, settings.reactionTicks,
                value -> "Reaction: " + (value * 50) + " ms",
                value -> settings.reactionTicks = value);
        addSlider(right, row(2), BotSettings.MIN_SPEED, BotSettings.MAX_SPEED, settings.speedPercent,
                value -> "Move speed: " + value + "%",
                value -> settings.speedPercent = value);

        addToggle(left, row(3), "Attack", () -> settings.attack, value -> settings.attack = value);
        addToggle(right, row(3), "Shield defence", () -> settings.shield, value -> settings.shield = value);
        addToggle(left, row(4), "Strafing", () -> settings.strafe, value -> settings.strafe = value);
        addToggle(right, row(4), "Critical hits", () -> settings.crits, value -> settings.crits = value);
        addToggle(left, row(5), "W-tap", () -> settings.sprintReset, value -> settings.sprintReset = value);
        addToggle(right, row(5), "Jump reset", () -> settings.jumpReset, value -> settings.jumpReset = value);
        addToggle(left, row(6), "Golden apples", () -> settings.goldenApples, value -> settings.goldenApples = value);
        addToggle(right, row(6), "Nobody dies", () -> settings.safeMode, value -> settings.safeMode = value);

        addButton(left, row(7), COLUMN, "Summon bot", button -> runAndClose("pvpbot summon"));
        addButton(right, row(7), COLUMN, "Remove bot", button -> runAndClose("pvpbot remove"));

        int small = (PANEL_WIDTH - 3 * 4) / 4;
        addButton(left, row(8), small, "Reset", button -> runAndClose("pvpbot reset"));
        addButton(left + (small + 4), row(8), small, "Stats", button -> runAndClose("pvpbot stats"));
        addButton(left + (small + 4) * 2, row(8), small, "Get kit", button -> runAndClose("pvpbot kit"));
        addButton(left + (small + 4) * 3, row(8), small, "Done", button -> onClose());
    }

    private int row(int index) {
        return top + index * ROW;
    }

    private void addButton(int x, int y, int buttonWidth, String label, Button.OnPress action) {
        addRenderableWidget(Button.builder(Component.literal(label), action)
                .bounds(x, y, buttonWidth, 20)
                .build());
    }

    private void addToggle(int x, int y, String label, BooleanSupplier getter, Consumer<Boolean> setter) {
        addButton(x, y, COLUMN, toggleText(label, getter.getAsBoolean()), button -> {
            setter.accept(!getter.getAsBoolean());
            changed = true;
            button.setMessage(Component.literal(toggleText(label, getter.getAsBoolean())));
        });
    }

    private static String toggleText(String label, boolean on) {
        return label + ": " + (on ? "ON" : "OFF");
    }

    private void addSlider(int x, int y, int min, int max, int start, IntFunction<String> label, IntConsumer setter) {
        addRenderableWidget(new SettingSlider(x, y, min, max, start, label, value -> {
            setter.accept(value);
            changed = true;
        }));
    }

    private void runAndClose(String command) {
        if (!modOnServer()) {
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(
                        Component.literal("This server does not have the PvP Practice Bot mod installed."), false);
            }
        } else {
            sendSettings();
            minecraft.getConnection().sendCommand(command);
        }
        onClose();
    }

    private boolean modOnServer() {
        ClientPacketListener connection = minecraft.getConnection();
        return connection != null && connection.getCommands().getRoot().getChild("pvpbot") != null;
    }

    private void sendSettings() {
        if (changed && modOnServer()) {
            minecraft.getConnection().sendCommand("pvpbot config " + ClientSettings.get().encode());
            changed = false;
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (PvpBotClient.openMenuKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void removed() {
        ClientSettings.save();
        sendSettings();
        super.removed();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, top - 13, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static final class SettingSlider extends AbstractSliderButton {
        private final int min;
        private final int max;
        private final IntFunction<String> label;
        private final IntConsumer setter;

        SettingSlider(int x, int y, int min, int max, int start, IntFunction<String> label, IntConsumer setter) {
            super(x, y, COLUMN, 20, Component.empty(), (start - min) / (double) (max - min));
            this.min = min;
            this.max = max;
            this.label = label;
            this.setter = setter;
            updateMessage();
        }

        private int current() {
            return min + (int) Math.round(value * (max - min));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(label.apply(current())));
        }

        @Override
        protected void applyValue() {
            setter.accept(current());
        }
    }
}
