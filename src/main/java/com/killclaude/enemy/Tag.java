package com.killclaude.enemy;

/** What an enemy is like, so that a fight can ask for a kind instead of a name (docs/ENEMIES.md §2). */
public enum Tag {
    // Place: which spawn markers fit it. Every enemy has one.
    GROUND, FLYING, FIXED,
    // Weight: how many come, and how much of the budget they take. Every enemy has one.
    FODDER, NORMAL, HEAVY,
    // Play: what the player has to do about it.
    SWARMER, SHOOTER, CHARGER, LOBBER, BURSTER, BULLET_HELL, AMBUSHER, BLOCKER, SUPPORT, PUZZLE,
    // Extra.
    TELEPORTS, SHIELDED, LAUNCHABLE, SPLITS, NO_MODIFIER
}
