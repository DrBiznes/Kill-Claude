package com.killclaude.enemy;

/** What an enemy is like, so that a fight can ask for a kind instead of a name (docs/ENEMIES.md §2). */
public enum Tag {
    // Which spawn markers fit it. Every enemy has one.
    GROUND(Row.PLACE), FLYING(Row.PLACE), FIXED(Row.PLACE),
    // How many come, and how much of the budget they take. Every enemy has one.
    FODDER(Row.WEIGHT), NORMAL(Row.WEIGHT), HEAVY(Row.WEIGHT),
    // What the player has to do about it.
    SWARMER(Row.PLAY), SHOOTER(Row.PLAY), CHARGER(Row.PLAY), LOBBER(Row.PLAY), BURSTER(Row.PLAY), BULLET_HELL(Row.PLAY), AMBUSHER(Row.PLAY), BLOCKER(Row.PLAY),
    SUPPORT(Row.PLAY), PUZZLE(Row.PLAY),
    TELEPORTS(Row.EXTRA), SHIELDED(Row.EXTRA), LAUNCHABLE(Row.EXTRA), SPLITS(Row.EXTRA), NO_MODIFIER(Row.EXTRA);

    /** Most important first: when no enemy has all the tags a fight asks for, the last row is dropped first. */
    public enum Row { PLACE, WEIGHT, PLAY, EXTRA }

    private final Row row;

    Tag(Row row) {
        this.row = row;
    }

    public Row row() {
        return row;
    }
}
