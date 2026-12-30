package com.killclaude.combat;

/**
 * What a hit is, besides its {@link DamageEvent.Kind}: whoever makes one says so, and an item asks for it instead of for the
 * name of another item (docs/COMBAT_AND_ITEMS.md §3e). A hit may have several, or none.
 */
public enum HitTag {
    /** An item made it, and not a weapon in somebody's hand. */
    ITEM,
    /** It goes off round a point and hits everyone near. */
    EXPLOSION,
    /** A stroke from one to the next. */
    LIGHTNING,
    /** Something that flies after its enemy by itself. */
    BOLT,
    FIRE,
    COLD,
    BLEED,
    /** One beat of something that goes on: bleeding, burning. */
    OVER_TIME
}
