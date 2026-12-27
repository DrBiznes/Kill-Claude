package com.killclaude.enemy;

/**
 * Marker for every Kill Claude enemy entity (implemented by LivingEntity subclasses only).
 * Other modules use it for targeting and cleanup without depending on concrete enemy classes.
 */
public interface KcEnemy {
    /** Small enemies are lifted by launch attacks (Blade rising slash). */
    default boolean isLaunchable() {
        return false;
    }

    /** Going along the floor by a rule of its own right now. Whatever else makes enemies slide leaves it alone. */
    default boolean slidesByItself() {
        return false;
    }

    /** Beaten without dying: nothing aims at it any more. */
    default boolean isSpent() {
        return false;
    }
}
