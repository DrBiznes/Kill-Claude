package com.killclaude.combat.melee;

/** What the hands do, told to the client so that it can show it ({@code arsenal/client/MeleeHandClient}). */
public enum Move {
    THRUST, LONG_THRUST, SKEWER,
    /** One sword each, and both at once. */
    CUT_RIGHT, CUT_LEFT, CUT_BOTH, DANCE,
    /** Each with its own wind-up. The third is up in the air until it comes down. */
    SLAB_RIGHT, SLAB_LEFT, SLAB_RAISE, SLAB_DOWN, LEAP, PLUNGE,
    /** The slab hits the ground: nothing for the hands, but the view shakes. */
    LANDED;

    static final Move[] ALL = values();
}
