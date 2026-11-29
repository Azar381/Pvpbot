package com.pvpbot.logic;

import java.util.Random;

/**
 * The fighting decisions, kept free of Minecraft code. Once per tick the entity
 * describes what it sees ({@link Senses}) and receives what to do ({@link Action}).
 */
public final class BotBrain {
    public static final int APPLES_PER_ROUND = 3;
    /** Slightly longer than the 32 ticks Minecraft needs to eat an apple. */
    public static final int EAT_TICKS = 34;
    public static final int SHIELD_DISABLE_TICKS = 100;

    private static final double CHASE_DISTANCE = 6.0;
    private static final double LOW_HEALTH = 0.45;
    private static final int MIN_BLOCK_TICKS = 8;

    /** What the bot can observe this tick. */
    public static final class Senses {
        public double distance;
        public boolean canSee = true;
        public boolean onGround = true;
        public boolean falling;
        public double healthFraction = 1.0;
        public boolean targetFacingBot;
        public boolean targetCharged;
        public boolean targetBlocking;
        public boolean targetInvulnerable;
        public boolean justHurt;
        public boolean hasShield;
        public boolean hasAxe;
        public int weaponCooldown = 13;
    }

    /** What the bot wants to do this tick. Movement values run from -1 to 1. */
    public static final class Action {
        public float forward;
        public float strafe;
        public boolean sprint;
        public boolean jump;
        /** Swing the weapon this tick. */
        public boolean swing;
        /** Whether that swing is aimed well enough to land. */
        public boolean hit;
        /** The hit carries extra sprint knockback. */
        public boolean sprintHit;
        public boolean block;
        public boolean eating;
        public boolean useAxe;
        /** Too far away: walk there with pathfinding instead of fighting movement. */
        public boolean chase;
    }

    private final Random random;

    private int attackCooldown;
    private int inRangeTicks;
    private int readyTicks;
    private boolean critPlanned;
    private boolean critDecided;

    private int threatTicks;
    private boolean threatRolled;
    private int blockTicks;
    private int blockHeld;
    private int blockRest;
    private int shieldDisabled;

    private int eatTicks;
    private int eatRest;
    private int lowHealthTicks;
    private int applesLeft = APPLES_PER_ROUND;

    private int strafeTicks;
    private int strafeDirection = 1;

    private int sprintPause;
    private boolean sprintCharged = true;
    private boolean usingAxe;
    private int shieldSeenTicks;

    public BotBrain(Random random) {
        this.random = random;
    }

    /** Forget everything about the current round. */
    public void reset() {
        attackCooldown = 0;
        inRangeTicks = 0;
        readyTicks = 0;
        critPlanned = false;
        critDecided = false;
        threatTicks = 0;
        threatRolled = false;
        blockTicks = 0;
        blockHeld = 0;
        blockRest = 0;
        shieldDisabled = 0;
        eatTicks = 0;
        eatRest = 0;
        lowHealthTicks = 0;
        applesLeft = APPLES_PER_ROUND;
        strafeTicks = 0;
        sprintPause = 0;
        sprintCharged = true;
        usingAxe = false;
        shieldSeenTicks = 0;
    }

    /** Called when an axe hits the raised shield. */
    public void disableShield() {
        shieldDisabled = SHIELD_DISABLE_TICKS;
        blockTicks = 0;
    }

    public int applesLeft() {
        return applesLeft;
    }

    public boolean isShieldDisabled() {
        return shieldDisabled > 0;
    }

    public Action tick(Senses senses, BotSettings settings) {
        Action action = new Action();
        Difficulty skill = settings.difficulty;
        countDown();

        if (senses.justHurt && settings.jumpReset && senses.onGround
                && random.nextDouble() < skill.jumpResetChance) {
            action.jump = true;
        }

        updateEating(senses, settings);
        if (eatTicks > 0) {
            eatTicks--;
            action.eating = true;
            // Eating slows a fighter down, so only back away slowly.
            action.forward = -0.35f;
            action.useAxe = usingAxe;
            return action;
        }

        updateShield(senses, settings);
        action.block = blockTicks > 0;

        updateWeapon(senses, settings);
        action.useAxe = usingAxe;

        move(senses, settings, action);
        if (settings.attack && !action.block && !action.chase) {
            fight(senses, settings, action);
        }
        return action;
    }

    private void countDown() {
        if (attackCooldown > 0) {
            attackCooldown--;
        }
        if (blockRest > 0) {
            blockRest--;
        }
        if (shieldDisabled > 0) {
            shieldDisabled--;
        }
        if (eatRest > 0) {
            eatRest--;
        }
        if (sprintPause > 0 && --sprintPause == 0) {
            sprintCharged = true;
        }
    }

    private void updateEating(Senses senses, BotSettings settings) {
        if (eatTicks > 0 || !settings.goldenApples || applesLeft <= 0) {
            return;
        }
        if (senses.healthFraction >= LOW_HEALTH) {
            lowHealthTicks = 0;
            return;
        }
        lowHealthTicks++;
        // Prefer to eat with some space; after a second of being chased, eat anyway.
        boolean hasSpace = senses.distance > 3.5;
        if (eatRest == 0 && (hasSpace || lowHealthTicks > 20)) {
            applesLeft--;
            eatTicks = EAT_TICKS;
            eatRest = EAT_TICKS + 100;
            lowHealthTicks = 0;
            blockTicks = 0;
            critPlanned = false;
            critDecided = false;
        }
    }

    private void updateShield(Senses senses, BotSettings settings) {
        if (!settings.shield || !senses.hasShield || shieldDisabled > 0) {
            blockTicks = 0;
            threatTicks = 0;
            threatRolled = false;
            return;
        }
        if (blockTicks > 0) {
            blockTicks--;
            blockHeld++;
            boolean canPunish = settings.attack && attackCooldown == 0
                    && senses.distance <= settings.reach() && !senses.targetCharged;
            if (canPunish && blockHeld >= MIN_BLOCK_TICKS) {
                blockTicks = 0;
            }
            if (blockTicks == 0) {
                blockRest = 15;
            }
            return;
        }
        boolean threat = senses.distance <= 4.0 && senses.targetFacingBot && senses.targetCharged;
        if (!threat) {
            threatTicks = 0;
            threatRolled = false;
            return;
        }
        threatTicks++;
        // One decision per incoming attack, made after the reaction delay.
        if (!threatRolled && blockRest == 0 && threatTicks > settings.reactionTicks) {
            threatRolled = true;
            if (random.nextDouble() < settings.difficulty.blockChance) {
                blockTicks = 14 + random.nextInt(12);
                blockHeld = 0;
                critPlanned = false;
                critDecided = false;
            }
        }
    }

    private void updateWeapon(Senses senses, BotSettings settings) {
        shieldSeenTicks = senses.targetBlocking ? shieldSeenTicks + 1 : 0;
        boolean wantAxe = senses.hasAxe && shieldSeenTicks > settings.reactionTicks;
        if (wantAxe != usingAxe) {
            usingAxe = wantAxe;
            // Changing weapons takes a moment before the next swing.
            attackCooldown = Math.max(attackCooldown, 3);
        }
    }

    private void move(Senses senses, BotSettings settings, Action action) {
        if (senses.distance > CHASE_DISTANCE || (!senses.canSee && senses.distance > 2.0)) {
            action.chase = true;
            action.sprint = true;
            sprintCharged = true;
            return;
        }

        double reach = settings.reach();
        boolean retreating = settings.goldenApples && applesLeft > 0 && eatRest == 0
                && senses.healthFraction < LOW_HEALTH;

        if (!settings.attack) {
            // Training dummy: stay near the player without pressing in.
            if (settings.strafe && senses.distance > 3.5) {
                action.forward = 0.6f;
            }
        } else if (retreating) {
            action.forward = -1.0f;
        } else if (senses.distance > reach - 0.4) {
            action.forward = 1.0f;
            action.sprint = true;
        } else if (senses.distance < 1.6) {
            action.forward = -0.5f;
        } else {
            action.forward = 0.35f;
        }

        if (sprintPause > 0) {
            action.forward = 0.0f;
            action.sprint = false;
        }

        if (settings.strafe && senses.distance < 5.0) {
            if (--strafeTicks <= 0) {
                strafeDirection = random.nextBoolean() ? 1 : -1;
                strafeTicks = 8 + random.nextInt(22);
            }
            action.strafe = 0.9f * strafeDirection;
        }

        if (action.block) {
            action.forward *= 0.2f;
            action.strafe *= 0.2f;
            action.sprint = false;
        }
    }

    private void fight(Senses senses, BotSettings settings, Action action) {
        Difficulty skill = settings.difficulty;
        boolean inRange = senses.canSee && senses.distance <= settings.reach();
        inRangeTicks = inRange ? inRangeTicks + 1 : 0;

        boolean nearlyReady = attackCooldown <= 7 && senses.distance <= settings.reach() + 0.8;
        if (settings.crits && !critDecided && nearlyReady) {
            critDecided = true;
            critPlanned = random.nextDouble() < skill.critChance;
        }
        if (critPlanned && senses.onGround && nearlyReady) {
            action.jump = true;
            action.sprint = false;
        }

        if (attackCooldown > 0 || !inRange || inRangeTicks <= settings.reactionTicks / 2
                || senses.targetInvulnerable) {
            readyTicks = 0;
            return;
        }
        readyTicks++;
        // Wait for the fall that makes a crit, but never longer than a jump takes.
        if (critPlanned && !senses.falling && readyTicks < 14) {
            return;
        }

        action.swing = true;
        action.hit = random.nextDouble() < skill.accuracy;
        action.sprintHit = action.hit && sprintCharged && !senses.falling;
        if (action.sprintHit) {
            sprintCharged = false;
        }
        if (settings.sprintReset && action.hit) {
            sprintPause = 4;
        }
        attackCooldown = senses.weaponCooldown + skill.extraDelay;
        critPlanned = false;
        critDecided = false;
        readyTicks = 0;
    }
}
