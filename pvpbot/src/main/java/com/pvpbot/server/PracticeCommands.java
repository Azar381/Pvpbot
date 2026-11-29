package com.pvpbot.server;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.pvpbot.logic.BotSettings;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** The /pvpbot commands. The menu uses them too, and they work without cheats enabled. */
public final class PracticeCommands {
    private PracticeCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("pvpbot")
                        .then(Commands.literal("summon").executes(context -> summon(context.getSource())))
                        .then(Commands.literal("remove").executes(context -> remove(context.getSource())))
                        .then(Commands.literal("reset").executes(context -> reset(context.getSource())))
                        .then(Commands.literal("kit").executes(context -> kit(context.getSource())))
                        .then(Commands.literal("stats")
                                .executes(context -> stats(context.getSource()))
                                .then(Commands.literal("clear").executes(context -> clearStats(context.getSource()))))
                        .then(Commands.literal("config")
                                .then(Commands.argument("settings", StringArgumentType.greedyString())
                                        .executes(context -> configure(context.getSource(),
                                                StringArgumentType.getString(context, "settings")))))));
    }

    private static int summon(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!PracticeManager.summon(player)) {
            source.sendFailure(Component.literal("Could not summon the bot here."));
            return 0;
        }
        return reply(source, "Bot summoned.");
    }

    private static int remove(CommandSourceStack source) throws CommandSyntaxException {
        if (!PracticeManager.remove(source.getPlayerOrException())) {
            return noBot(source);
        }
        return reply(source, "Bot removed.");
    }

    private static int reset(CommandSourceStack source) throws CommandSyntaxException {
        if (!PracticeManager.reset(source.getPlayerOrException())) {
            return noBot(source);
        }
        return reply(source, "Round reset.");
    }

    private static int kit(CommandSourceStack source) throws CommandSyntaxException {
        Component result = PracticeManager.giveKit(source.getPlayerOrException());
        source.sendSuccess(() -> result, false);
        return 1;
    }

    private static int stats(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        reply(source, "--- PvP practice stats ---");
        for (String line : PracticeManager.stats(player.getUUID()).summary()) {
            reply(source, line);
        }
        return 1;
    }

    private static int clearStats(CommandSourceStack source) throws CommandSyntaxException {
        PracticeManager.clearStats(source.getPlayerOrException());
        return reply(source, "Stats cleared.");
    }

    private static int configure(CommandSourceStack source, String text) throws CommandSyntaxException {
        PracticeManager.configure(source.getPlayerOrException(), BotSettings.decode(text));
        return 1;
    }

    private static int noBot(CommandSourceStack source) {
        source.sendFailure(Component.literal("You have no bot. Summon one first."));
        return 0;
    }

    private static int reply(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal(message), false);
        return 1;
    }
}
