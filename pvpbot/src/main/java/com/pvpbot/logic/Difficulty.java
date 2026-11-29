package com.pvpbot.logic;

/** Skill presets. Reach, reaction and speed can still be fine-tuned with the sliders. */
public enum Difficulty {
    //      label     reach react speed  aim    crit   block  delay turn jumpReset
    EASY("Easy",       27,   10,   90,   0.65,  0.10,  0.20,  6,    12,  0.00),
    NORMAL("Normal",   29,    6,  100,   0.80,  0.30,  0.45,  3,    20,  0.25),
    HARD("Hard",       30,    3,  100,   0.90,  0.55,  0.70,  1,    35,  0.60),
    INSANE("Insane",   30,    1,  110,   0.98,  0.75,  0.85,  0,    60,  0.90);

    public final String label;
    /** Attack reach in tenths of a block (30 = 3.0 blocks). */
    public final int reachTenths;
    public final int reactionTicks;
    public final int speedPercent;
    /** Chance that a swing actually lands. */
    public final double accuracy;
    /** Chance that the bot jumps for a critical hit. */
    public final double critChance;
    /** Chance that the bot raises its shield against a charged attack. */
    public final double blockChance;
    /** Extra ticks the bot waits on top of the weapon cooldown. */
    public final int extraDelay;
    /** How many degrees per tick the bot can turn. */
    public final float turnSpeed;
    public final double jumpResetChance;

    Difficulty(String label, int reachTenths, int reactionTicks, int speedPercent, double accuracy,
               double critChance, double blockChance, int extraDelay, float turnSpeed, double jumpResetChance) {
        this.label = label;
        this.reachTenths = reachTenths;
        this.reactionTicks = reactionTicks;
        this.speedPercent = speedPercent;
        this.accuracy = accuracy;
        this.critChance = critChance;
        this.blockChance = blockChance;
        this.extraDelay = extraDelay;
        this.turnSpeed = turnSpeed;
        this.jumpResetChance = jumpResetChance;
    }

    public Difficulty next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
