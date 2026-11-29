package com.pvpbot.logic;

import java.util.List;
import java.util.Locale;

/** Practice statistics for one player, counted from the player's point of view. */
public final class SessionStats {
    private int wins;
    private int losses;
    private int hitsLanded;
    private int hitsTaken;
    private int youBlocked;
    private int botBlocked;
    private int combo;
    private int bestCombo;
    private double damageDealt;
    private double damageTaken;

    public void playerHit(double damage) {
        hitsLanded++;
        damageDealt += damage;
        combo++;
        bestCombo = Math.max(bestCombo, combo);
    }

    public void botHit(double damage) {
        hitsTaken++;
        damageTaken += damage;
        combo = 0;
    }

    public void playerBlocked() {
        youBlocked++;
    }

    public void botBlocked() {
        botBlocked++;
    }

    public void win() {
        wins++;
        combo = 0;
    }

    public void loss() {
        losses++;
        combo = 0;
    }

    public int wins() {
        return wins;
    }

    public int losses() {
        return losses;
    }

    public int hitsLanded() {
        return hitsLanded;
    }

    public int hitsTaken() {
        return hitsTaken;
    }

    public int combo() {
        return combo;
    }

    public int bestCombo() {
        return bestCombo;
    }

    public List<String> summary() {
        return List.of(
                "Rounds: " + wins + " won, " + losses + " lost",
                "Hits: " + hitsLanded + " landed, " + hitsTaken + " taken",
                String.format(Locale.ROOT, "Damage: %.1f dealt, %.1f taken", damageDealt, damageTaken),
                "Blocks: " + youBlocked + " by you, " + botBlocked + " by the bot",
                "Best combo: " + bestCombo);
    }
}
