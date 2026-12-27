package com.killclaude.director;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * How one ordinary fight differs from usual (docs/AI_DIRECTOR.md §4): the live director's cards, once the party said yes. Never for a boss.
 *
 * @param budget more or fewer enemies, 1 is as ever
 * @param size   of each of them
 * @param health of each of them
 * @param payday every enemy pays double
 * @param rival  somebody extra in the last wave
 */
public record FightRules(double budget, double size, double health, boolean payday, @Nullable Rival rival) {
    public static final FightRules NONE = new FightRules(1, 1, 1, false, null);
    /** On an enemy that pays double. */
    public static final String DOUBLE = "kc_pays_double";
    /** However many players and whatever the difficulty, rules never make a fight grow beyond this, unless it was there without them. */
    private static final double MOST = 4;

    /** @param enemy the id of its kind. Where the fight has no place for that one, any other takes the name */
    public record Rival(String enemy, Component name) {}

    /** @param grown what the party and the difficulty make of the budget */
    double grow(double grown) {
        return Math.min(grown * budget, Math.max(grown, MOST));
    }
}
