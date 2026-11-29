package com.pvpbot.entity;

import com.pvpbot.PvpBotMod;
import com.pvpbot.logic.BotBrain;
import com.pvpbot.logic.BotSettings;
import com.pvpbot.logic.Kit;
import com.pvpbot.logic.SessionStats;
import com.pvpbot.server.PracticeManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.Random;
import java.util.UUID;

/** The sparring partner. It only ever fights the player who summoned it. */
public class PvpBotEntity extends PathfinderMob {
    public static final int COUNTDOWN_TICKS = 60;

    /** Ground speeds of a player, used so the bot moves at a familiar pace. */
    private static final float WALK_SPEED = 0.10f;
    private static final float SPRINT_SPEED = 0.13f;
    private static final float PLAYER_INPUT = 0.98f;
    private static final double BASE_PATH_SPEED = 0.32;
    private static final double LEASH_DISTANCE = 48.0;

    private static final EquipmentSlot[] GEAR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };

    private final BotMoveControl botMove;
    private final BotBrain brain = new BotBrain(new Random());

    private UUID ownerId;
    private BotSettings settings = new BotSettings();
    private ItemStack sword = ItemStack.EMPTY;
    private ItemStack axe = ItemStack.EMPTY;
    private int countdown;
    private int fightTicks;
    private boolean tookHit;

    public PvpBotEntity(EntityType<? extends PvpBotEntity> type, Level level) {
        super(type, level);
        botMove = new BotMoveControl(this);
        moveControl = botMove;
    }

    public static AttributeSupplier.Builder createBotAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, BASE_PATH_SPEED)
                .add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.ATTACK_SPEED, 4.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    public UUID ownerId() {
        return ownerId;
    }

    /** Set up a freshly summoned bot. */
    public void setup(ServerPlayer owner, BotSettings initial) {
        ownerId = owner.getUUID();
        settings = initial;
        applyStats();
        equip(owner);
        startRound();
    }

    /** Apply menu changes to a bot that is already fighting. */
    public void applySettings(ServerPlayer owner, BotSettings updated) {
        boolean kitChanged = updated.kit != settings.kit;
        boolean healthChanged = updated.health != settings.health;
        settings = updated;
        applyStats();
        if (healthChanged) {
            setHealth(getMaxHealth());
        }
        if (kitChanged) {
            stopUsingItem();
            equip(owner);
        }
        updateNameTag();
    }

    /** Heal, re-arm and count down before the next round. */
    public void resetRound(ServerPlayer owner) {
        equip(owner);
        startRound();
    }

    private void startRound() {
        stopUsingItem();
        setHealth(getMaxHealth());
        clearFire();
        brain.reset();
        tookHit = false;
        fightTicks = 0;
        countdown = COUNTDOWN_TICKS;
        updateNameTag();
    }

    private void applyStats() {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(settings.health);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(BASE_PATH_SPEED * settings.speedPercent / 100.0);
        if (getHealth() > getMaxHealth()) {
            setHealth(getMaxHealth());
        }
    }

    private void equip(ServerPlayer owner) {
        BotLoadout loadout = BotLoadout.of(settings.kit, owner);
        sword = loadout.weapon();
        axe = loadout.axe();
        setItemSlot(EquipmentSlot.HEAD, loadout.head());
        setItemSlot(EquipmentSlot.CHEST, loadout.chest());
        setItemSlot(EquipmentSlot.LEGS, loadout.legs());
        setItemSlot(EquipmentSlot.FEET, loadout.feet());
        setItemSlot(EquipmentSlot.MAINHAND, sword.copy());
        setItemSlot(EquipmentSlot.OFFHAND, loadout.offhand());
        for (EquipmentSlot slot : GEAR_SLOTS) {
            setDropChance(slot, 0.0f);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        // No free hits while the countdown is running.
        if (countdown > 0 && source.getEntity() != null) {
            return false;
        }
        boolean wasBlocking = isBlocking();
        boolean hurt = super.hurtServer(level, source, amount);
        if (wasBlocking && source.getEntity() instanceof LivingEntity attacker
                && attacker.getMainHandItem().is(ItemTags.AXES)) {
            stopUsingItem();
            brain.disableShield();
        }
        if (hurt) {
            tookHit = true;
            updateNameTag();
        }
        return hurt;
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);

        ServerPlayer owner = ownerId == null ? null : level.getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null || owner.level() != level || owner.isSpectator()) {
            discard();
            return;
        }
        if (!owner.isAlive()) {
            standStill();
            return;
        }
        if (distanceToSqr(owner) > LEASH_DISTANCE * LEASH_DISTANCE) {
            snapTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), 0.0f);
            getNavigation().stop();
        }
        getLookControl().setLookAt(owner, 60.0f, 60.0f);

        if (countdown > 0) {
            standStill();
            faceTowards(owner);
            showCountdown(level, owner);
            return;
        }
        if (owner.isCreative()) {
            standStill();
            if (tickCount % 20 == 0) {
                owner.displayClientMessage(Component.literal("Switch to Survival mode to fight the bot"), true);
            }
            return;
        }

        BotBrain.Action action = brain.tick(sense(owner), settings);
        tookHit = false;
        perform(level, owner, action);

        // Wait a second so "FIGHT!" stays readable before the live scores replace it.
        if (++fightTicks > 20 && tickCount % 5 == 0) {
            showHud(owner);
            updateNameTag();
        }
    }

    private BotBrain.Senses sense(ServerPlayer target) {
        BotBrain.Senses senses = new BotBrain.Senses();
        senses.distance = reachDistance(target);
        senses.canSee = hasLineOfSight(target);
        senses.onGround = onGround();
        senses.falling = !onGround() && getDeltaMovement().y < 0.0;
        senses.healthFraction = getHealth() / getMaxHealth();

        Vec3 toBot = getEyePosition().subtract(target.getEyePosition()).normalize();
        senses.targetFacingBot = target.getViewVector(1.0f).dot(toBot) > 0.8;
        senses.targetCharged = target.getAttackStrengthScale(0.5f) > 0.85f;
        senses.targetBlocking = target.isBlocking();
        senses.targetInvulnerable = target.invulnerableTime > 10;

        senses.justHurt = tookHit;
        senses.hasShield = getOffhandItem().is(Items.SHIELD);
        senses.hasAxe = !axe.isEmpty();
        double attackSpeed = Math.max(0.5, getAttributeValue(Attributes.ATTACK_SPEED));
        // Targets ignore hits for 10 ticks after being hurt, so never swing faster than that.
        senses.weaponCooldown = Math.max(10, (int) Math.ceil(20.0 / attackSpeed));
        return senses;
    }

    /** Distance from the bot's eyes to the closest point of the target's hitbox, like vanilla reach. */
    private double reachDistance(LivingEntity target) {
        Vec3 eye = getEyePosition();
        AABB box = target.getBoundingBox();
        double dx = Math.max(Math.max(box.minX - eye.x, 0.0), eye.x - box.maxX);
        double dy = Math.max(Math.max(box.minY - eye.y, 0.0), eye.y - box.maxY);
        double dz = Math.max(Math.max(box.minZ - eye.z, 0.0), eye.z - box.maxZ);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private void perform(ServerLevel level, ServerPlayer owner, BotBrain.Action action) {
        handleItems(action);

        float speedScale = settings.speedPercent / 100.0f;
        setSprinting(action.sprint);

        if (action.chase) {
            botMove.release();
            if (tickCount % 5 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(owner, 1.15);
            }
        } else {
            getNavigation().stop();
            faceTowards(owner);
            float forward = action.forward * PLAYER_INPUT;
            float sideways = action.strafe * PLAYER_INPUT;
            if (onGround() && isDropAhead(forward, sideways)) {
                sideways = -sideways;
                if (isDropAhead(forward, sideways)) {
                    forward = 0.0f;
                    sideways = 0.0f;
                }
            }
            float speed = (action.sprint ? SPRINT_SPEED : WALK_SPEED) * speedScale;
            botMove.drive(forward, sideways, speed);
            if (horizontalCollision && onGround() && forward > 0.0f) {
                getJumpControl().jump();
            }
        }

        if (action.jump && onGround()) {
            getJumpControl().jump();
        }
        if (action.swing) {
            strike(level, owner, action);
        }
    }

    /** Keeps the right thing in each hand: apple while eating, otherwise sword or axe, shield when blocking. */
    private void handleItems(BotBrain.Action action) {
        if (action.eating) {
            if (!getMainHandItem().is(Items.GOLDEN_APPLE)) {
                // Only start once per apple. After it is eaten the hand stays empty until the brain is done.
                if (!getMainHandItem().isEmpty()) {
                    stopUsingItem();
                    setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_APPLE));
                    startUsingItem(InteractionHand.MAIN_HAND);
                }
            }
            return;
        }

        ItemStack wanted = action.useAxe && !axe.isEmpty() ? axe : sword;
        if (!ItemStack.isSameItem(getMainHandItem(), wanted)) {
            if (isUsingItem() && getUsedItemHand() == InteractionHand.MAIN_HAND) {
                stopUsingItem();
            }
            setItemSlot(EquipmentSlot.MAINHAND, wanted.copy());
        }

        boolean blocking = isUsingItem() && getUsedItemHand() == InteractionHand.OFF_HAND;
        if (action.block && !isUsingItem()) {
            startUsingItem(InteractionHand.OFF_HAND);
        } else if (!action.block && blocking) {
            stopUsingItem();
        }
    }

    private void strike(ServerLevel level, ServerPlayer target, BotBrain.Action action) {
        swing(InteractionHand.MAIN_HAND);
        if (!action.hit) {
            return;
        }
        // A custom damage type that is not scaled by world difficulty, so hits feel like PvP.
        DamageSource source = new DamageSource(
                level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(PvpBotMod.BOT_ATTACK),
                this);
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        damage = EnchantmentHelper.modifyDamage(level, getMainHandItem(), target, source, damage);
        boolean critical = settings.crits && !onGround() && getDeltaMovement().y < 0.0;
        if (critical) {
            damage *= 1.5f;
        }
        boolean shielded = target.isBlocking();
        // A running countdown here means that hit was lethal and a new round has already started.
        if (!target.hurtServer(level, source, damage) || countdown > 0) {
            return;
        }
        if (action.sprintHit && !critical && !shielded) {
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            target.knockback(0.5, Mth.sin(yaw), -Mth.cos(yaw));
            target.hurtMarked = true;
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK,
                    SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        if (critical) {
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(),
                    12, 0.3, 0.4, 0.3, 0.2);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_CRIT,
                    SoundSource.PLAYERS, 1.0f, 1.0f);
        } else {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_STRONG,
                    SoundSource.PLAYERS, 1.0f, 1.0f);
        }
    }

    private void faceTowards(LivingEntity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        float wanted = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0f;
        float limit = settings.difficulty.turnSpeed;
        float turn = Mth.clamp(Mth.wrapDegrees(wanted - getYRot()), -limit, limit);
        float yaw = getYRot() + turn;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    /** True if moving this way would step off a ledge more than three blocks high. */
    private boolean isDropAhead(float forward, float sideways) {
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        double dx = sideways * Mth.cos(yaw) - forward * Mth.sin(yaw);
        double dz = forward * Mth.cos(yaw) + sideways * Mth.sin(yaw);
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.1) {
            return false;
        }
        BlockPos ahead = BlockPos.containing(getX() + dx / length * 0.8, getY() - 0.5, getZ() + dz / length * 0.8);
        for (int depth = 0; depth <= 3; depth++) {
            BlockPos pos = ahead.below(depth);
            if (!level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private void standStill() {
        getNavigation().stop();
        setSprinting(false);
        botMove.drive(0.0f, 0.0f, 0.0f);
        if (isUsingItem()) {
            stopUsingItem();
        }
    }

    private void showCountdown(ServerLevel level, ServerPlayer owner) {
        if (countdown % 20 == 0) {
            owner.displayClientMessage(Component.literal("Fight starts in " + (countdown / 20) + "...")
                    .withStyle(ChatFormatting.YELLOW), true);
            level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.6f, 0.8f);
        }
        countdown--;
        if (countdown == 0) {
            owner.displayClientMessage(Component.literal("FIGHT!").withStyle(ChatFormatting.GREEN), true);
            level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.6f, 1.4f);
        }
    }

    private void showHud(ServerPlayer owner) {
        SessionStats stats = PracticeManager.stats(owner.getUUID());
        String text = String.format(Locale.ROOT, "Bot %.1f HP  |  Combo %d (best %d)  |  Hits %d : %d  |  Rounds %d : %d",
                getHealth(), stats.combo(), stats.bestCombo(), stats.hitsLanded(), stats.hitsTaken(),
                stats.wins(), stats.losses());
        owner.displayClientMessage(Component.literal(text), true);
    }

    private void updateNameTag() {
        String health = String.format(Locale.ROOT, "%.1f", getHealth());
        String suffix = settings.kit == Kit.MIRROR ? " (mirror)" : "";
        setCustomName(Component.literal(settings.difficulty.label + " Bot" + suffix + "  ❤ " + health)
                .withStyle(ChatFormatting.RED));
        setCustomNameVisible(true);
    }
}
