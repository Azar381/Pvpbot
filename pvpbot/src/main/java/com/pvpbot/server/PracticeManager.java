package com.pvpbot.server;

import com.pvpbot.PvpBotMod;
import com.pvpbot.entity.BotLoadout;
import com.pvpbot.entity.PvpBotEntity;
import com.pvpbot.logic.BotSettings;
import com.pvpbot.logic.Kit;
import com.pvpbot.logic.SessionStats;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Keeps one practice session (settings, statistics and bot) per player. */
public final class PracticeManager {
    /** A death shortly after a bot hit (a knockback fall, for example) still counts as part of the fight. */
    private static final int RECENT_HIT_TICKS = 100;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private static final class Session {
        BotSettings settings = new BotSettings();
        SessionStats stats = new SessionStats();
        PvpBotEntity bot;
        int lastBotHit = -RECENT_HIT_TICKS - 1;
    }

    private PracticeManager() {
    }

    public static void registerEvents() {
        ServerLivingEntityEvents.ALLOW_DEATH.register(PracticeManager::allowDeath);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(
                (entity, source, baseDamage, damage, blocked) -> afterDamage(entity, source, damage, blocked));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> afterDeath(entity));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> remove(handler.getPlayer()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SESSIONS.clear());
    }

    private static Session session(UUID player) {
        return SESSIONS.computeIfAbsent(player, id -> new Session());
    }

    private static PvpBotEntity activeBot(Session session) {
        if (session.bot != null && session.bot.isRemoved()) {
            session.bot = null;
        }
        return session.bot;
    }

    public static SessionStats stats(UUID player) {
        return session(player).stats;
    }

    public static void configure(ServerPlayer player, BotSettings settings) {
        Session session = session(player.getUUID());
        session.settings = settings;
        PvpBotEntity bot = activeBot(session);
        if (bot != null) {
            bot.applySettings(player, settings);
        }
    }

    public static boolean summon(ServerPlayer player) {
        remove(player);
        Session session = session(player.getUUID());
        ServerLevel level = player.level();
        PvpBotEntity bot = new PvpBotEntity(PvpBotMod.BOT, level);
        placeNear(level, bot, player);
        bot.setup(player, session.settings);
        if (!level.addFreshEntity(bot)) {
            return false;
        }
        session.bot = bot;
        return true;
    }

    public static boolean remove(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || activeBot(session) == null) {
            return false;
        }
        session.bot.discard();
        session.bot = null;
        return true;
    }

    /** Heals both fighters and restarts the countdown. */
    public static boolean reset(ServerPlayer player) {
        Session session = session(player.getUUID());
        PvpBotEntity bot = activeBot(session);
        if (bot == null) {
            return false;
        }
        healPlayer(player);
        placeNear(player.level(), bot, player);
        bot.resetRound(player);
        session.lastBotHit = -RECENT_HIT_TICKS - 1;
        return true;
    }

    public static void clearStats(ServerPlayer player) {
        session(player.getUUID()).stats = new SessionStats();
    }

    /** Hands the player the same gear as the selected kit. */
    public static Component giveKit(ServerPlayer player) {
        // On a dedicated server free gear would break survival, so it is limited to creative players there.
        if (player.level().getServer().isDedicatedServer() && !player.isCreative()) {
            return Component.literal("On a dedicated server, kits are only given in Creative mode.");
        }
        Kit kit = session(player.getUUID()).settings.kit;
        if (kit == Kit.MIRROR) {
            return Component.literal("\"Copy My Gear\" uses your own items. Pick another kit first.");
        }
        BotLoadout loadout = BotLoadout.of(kit, player);
        giveArmor(player, EquipmentSlot.HEAD, loadout.head());
        giveArmor(player, EquipmentSlot.CHEST, loadout.chest());
        giveArmor(player, EquipmentSlot.LEGS, loadout.legs());
        giveArmor(player, EquipmentSlot.FEET, loadout.feet());
        give(player, loadout.weapon());
        give(player, loadout.axe());
        give(player, loadout.offhand());
        give(player, new ItemStack(Items.GOLDEN_APPLE, 8));
        return Component.literal("You received the " + kit.label + " kit.");
    }

    private static void giveArmor(ServerPlayer player, EquipmentSlot slot, ItemStack stack) {
        if (!stack.isEmpty() && player.getItemBySlot(slot).isEmpty()) {
            player.setItemSlot(slot, stack);
        } else {
            give(player, stack);
        }
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static void healPlayer(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.getFoodData().setFoodLevel(20);
        player.clearFire();
        player.fallDistance = 0.0;
    }

    private static void placeNear(ServerLevel level, PvpBotEntity bot, ServerPlayer player) {
        double yaw = Math.toRadians(player.getYRot());
        float facing = player.getYRot() + 180.0f;
        int[] heights = {0, 1, -1, 2, -2, 3, -3};
        for (int distance = 5; distance >= 2; distance--) {
            double x = player.getX() - Math.sin(yaw) * distance;
            double z = player.getZ() + Math.cos(yaw) * distance;
            for (int height : heights) {
                double y = Math.floor(player.getY()) + height;
                bot.snapTo(x, y, z, facing, 0.0f);
                BlockPos below = BlockPos.containing(x, y - 0.5, z);
                boolean solidGround = !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
                if (solidGround && level.noCollision(bot)) {
                    return;
                }
            }
        }
        bot.snapTo(player.getX(), player.getY(), player.getZ(), facing, 0.0f);
    }

    private static boolean allowDeath(LivingEntity entity, DamageSource source, float amount) {
        // Never block /kill or the void.
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return true;
        }
        if (entity instanceof PvpBotEntity bot) {
            Session session = SESSIONS.get(bot.ownerId());
            if (session == null || session.bot != bot || !session.settings.safeMode) {
                return true;
            }
            ServerPlayer owner = ownerOf(bot);
            if (owner == null) {
                return true;
            }
            session.stats.win();
            announce(owner, "You won the round!", ChatFormatting.GREEN);
            reset(owner);
            return false;
        }
        if (entity instanceof ServerPlayer player) {
            Session session = SESSIONS.get(player.getUUID());
            if (session == null || activeBot(session) == null || !session.settings.safeMode) {
                return true;
            }
            int now = player.level().getServer().getTickCount();
            if (source.getEntity() != session.bot && now - session.lastBotHit > RECENT_HIT_TICKS) {
                return true;
            }
            session.stats.loss();
            announce(player, "The bot won the round.", ChatFormatting.RED);
            reset(player);
            return false;
        }
        return true;
    }

    private static void afterDamage(LivingEntity entity, DamageSource source, float damage, boolean blocked) {
        if (entity instanceof PvpBotEntity bot) {
            Session session = SESSIONS.get(bot.ownerId());
            if (session != null && source.getEntity() instanceof ServerPlayer attacker
                    && attacker.getUUID().equals(bot.ownerId())) {
                if (blocked) {
                    session.stats.botBlocked();
                } else {
                    session.stats.playerHit(damage);
                }
            }
        } else if (entity instanceof ServerPlayer player) {
            Session session = SESSIONS.get(player.getUUID());
            if (session != null && session.bot != null && source.getEntity() == session.bot) {
                session.lastBotHit = player.level().getServer().getTickCount();
                if (blocked) {
                    session.stats.playerBlocked();
                } else {
                    session.stats.botHit(damage);
                }
            }
        }
    }

    /** Only reached when safe mode did not prevent the death. */
    private static void afterDeath(LivingEntity entity) {
        if (entity instanceof PvpBotEntity bot) {
            Session session = SESSIONS.get(bot.ownerId());
            if (session != null && session.bot == bot) {
                session.stats.win();
                session.bot = null;
                ServerPlayer owner = ownerOf(bot);
                if (owner != null) {
                    announce(owner, "You defeated the bot!", ChatFormatting.GREEN);
                }
            }
        } else if (entity instanceof ServerPlayer player) {
            Session session = SESSIONS.get(player.getUUID());
            if (session != null && activeBot(session) != null) {
                session.stats.loss();
                remove(player);
                announce(player, "The bot defeated you.", ChatFormatting.RED);
            }
        }
    }

    private static ServerPlayer ownerOf(PvpBotEntity bot) {
        return bot.level() instanceof ServerLevel level
                ? level.getServer().getPlayerList().getPlayer(bot.ownerId())
                : null;
    }

    private static void announce(ServerPlayer player, String message, ChatFormatting color) {
        player.displayClientMessage(Component.literal(message).withStyle(color), false);
    }
}
