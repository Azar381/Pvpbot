package com.pvpbot.logic;

/** The gear the bot fights with. The items themselves are defined in BotLoadout. */
public enum Kit {
    IRON("Iron"),
    DIAMOND("Diamond Sword"),
    AXE_SHIELD("Axe + Shield"),
    NETHERITE("Netherite"),
    NO_ARMOR("No Armor"),
    MIRROR("Copy My Gear");

    public final String label;

    Kit(String label) {
        this.label = label;
    }

    public Kit next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
