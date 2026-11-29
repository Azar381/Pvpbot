package com.pvpbot.logic;

/**
 * Everything the menu can change. The client sends it to the server as a short
 * text such as "d=HARD k=DIAMOND r=30 ...", so no custom network packets are needed.
 */
public final class BotSettings {
    public static final int MIN_REACH = 20, MAX_REACH = 40;
    public static final int MIN_HEALTH = 10, MAX_HEALTH = 100;
    public static final int MIN_REACTION = 0, MAX_REACTION = 20;
    public static final int MIN_SPEED = 50, MAX_SPEED = 150;

    public Difficulty difficulty = Difficulty.NORMAL;
    public Kit kit = Kit.DIAMOND;

    public int reachTenths = Difficulty.NORMAL.reachTenths;
    public int health = 20;
    public int reactionTicks = Difficulty.NORMAL.reactionTicks;
    public int speedPercent = Difficulty.NORMAL.speedPercent;

    public boolean attack = true;
    public boolean shield = true;
    public boolean strafe = true;
    public boolean crits = true;
    public boolean sprintReset = true;
    public boolean jumpReset = true;
    public boolean goldenApples = true;
    /** Nobody dies: a lethal hit ends the round and both fighters are healed. */
    public boolean safeMode = true;

    public void applyDifficulty(Difficulty value) {
        difficulty = value;
        reachTenths = value.reachTenths;
        reactionTicks = value.reactionTicks;
        speedPercent = value.speedPercent;
    }

    public double reach() {
        return reachTenths / 10.0;
    }

    public String encode() {
        return "d=" + difficulty.name()
                + " k=" + kit.name()
                + " r=" + reachTenths
                + " h=" + health
                + " t=" + reactionTicks
                + " s=" + speedPercent
                + " a=" + bit(attack)
                + " b=" + bit(shield)
                + " st=" + bit(strafe)
                + " c=" + bit(crits)
                + " w=" + bit(sprintReset)
                + " j=" + bit(jumpReset)
                + " g=" + bit(goldenApples)
                + " sm=" + bit(safeMode);
    }

    /** Unknown or broken entries are skipped and numbers are clamped, because players can type this by hand. */
    public static BotSettings decode(String text) {
        BotSettings settings = new BotSettings();
        if (text == null) {
            return settings;
        }
        for (String part : text.trim().split("\\s+")) {
            int split = part.indexOf('=');
            if (split <= 0) {
                continue;
            }
            String key = part.substring(0, split);
            String value = part.substring(split + 1);
            switch (key) {
                case "d" -> {
                    for (Difficulty d : Difficulty.values()) {
                        if (d.name().equalsIgnoreCase(value)) {
                            settings.difficulty = d;
                        }
                    }
                }
                case "k" -> {
                    for (Kit k : Kit.values()) {
                        if (k.name().equalsIgnoreCase(value)) {
                            settings.kit = k;
                        }
                    }
                }
                case "r" -> settings.reachTenths = number(value, settings.reachTenths, MIN_REACH, MAX_REACH);
                case "h" -> settings.health = number(value, settings.health, MIN_HEALTH, MAX_HEALTH);
                case "t" -> settings.reactionTicks = number(value, settings.reactionTicks, MIN_REACTION, MAX_REACTION);
                case "s" -> settings.speedPercent = number(value, settings.speedPercent, MIN_SPEED, MAX_SPEED);
                case "a" -> settings.attack = flag(value, settings.attack);
                case "b" -> settings.shield = flag(value, settings.shield);
                case "st" -> settings.strafe = flag(value, settings.strafe);
                case "c" -> settings.crits = flag(value, settings.crits);
                case "w" -> settings.sprintReset = flag(value, settings.sprintReset);
                case "j" -> settings.jumpReset = flag(value, settings.jumpReset);
                case "g" -> settings.goldenApples = flag(value, settings.goldenApples);
                case "sm" -> settings.safeMode = flag(value, settings.safeMode);
                default -> {
                }
            }
        }
        return settings;
    }

    private static String bit(boolean value) {
        return value ? "1" : "0";
    }

    private static boolean flag(String value, boolean fallback) {
        if (value.equals("1")) {
            return true;
        }
        if (value.equals("0")) {
            return false;
        }
        return fallback;
    }

    private static int number(String value, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(value)));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
