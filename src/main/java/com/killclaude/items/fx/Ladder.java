package com.killclaude.items.fx;

import com.killclaude.items.Tier;

/**
 * How big an item's effect is, by its tier (docs/COMBAT_AND_ITEMS.md §3d, "The ladder"). A radius that the game itself has (a
 * blast's reach) is drawn as it is; {@code size} is for shapes that have none.
 *
 * @param size   how far a shape of this step reaches, in blocks
 * @param ticks  how long it stays
 * @param pieces the most loose particles it throws at once
 * @param light  half the width of its glow, in blocks (0: none)
 * @param volume of the sound that is its own
 */
public record Ladder(double size, int ticks, int pieces, double light, float volume) {
    private static final Ladder COMMON = new Ladder(0.6, 6, 8, 0, 0.4f), UNCOMMON = new Ladder(1.2, 12, 16, 0.4, 0.6f),
            RARE = new Ladder(2.0, 18, 32, 1.0, 0.8f), LEGENDARY = new Ladder(3.2, 32, 64, 2.0, 1.1f);

    public static Ladder of(Tier tier) {
        return switch (tier) {
            case COMMON -> COMMON;
            case UNCOMMON -> UNCOMMON;
            case RARE -> RARE;
            case LEGENDARY -> LEGENDARY;
        };
    }
}
