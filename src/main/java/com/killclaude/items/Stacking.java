package com.killclaude.items;

/**
 * What extra copies of an item are worth, as in Risk of Rain 2 (docs/TIERS.md §5). One copy is always worth exactly
 * one; every item has to name its curve.
 *
 * @param limit how many copies' worth it can never quite reach; infinite for {@link #LINEAR}
 */
public record Stacking(double limit) {
    /** Every copy counts in full, however many there are. For damage and health: more is just more. */
    public static final Stacking LINEAR = new Stacking(Double.POSITIVE_INFINITY);

    public Stacking {
        if (!(limit > 1)) throw new IllegalArgumentException("A second copy must be worth something: " + limit);
    }

    /**
     * Each copy is worth a little less than the one before, and all of them together less than {@code limit} copies.
     * For everything that would break the game at some amount: chances, damage taken, speed, cooldowns.
     */
    public static Stacking upTo(double limit) {
        return new Stacking(limit);
    }

    /** How many first copies {@code copies} are worth. */
    public double of(int copies) {
        if (copies <= 0) return 0;
        return Double.isInfinite(limit) ? copies : limit * copies / (copies + limit - 1);
    }
}
