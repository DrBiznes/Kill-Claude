package com.killclaude.combat.melee.kit;

/**
 * The drawing of a Common weapon's swing: white pixels like the game's own sweep attack, one shape for each kind of weapon, with no magic
 * in it. The order is the order of the rows of {@code textures/fx/swipe.png} ({@code art/fx/swipe_atlas.py}). RING is any of them taken all
 * the way round.
 */
public enum Swipe {
    SWORD, SABRE, GREAT, BLUNT, POLE, RING, SPEAR, DAGGER, FIST;

    /** Drawn along a line, not as an arc. */
    public boolean thrust() {
        return this == SPEAR || this == DAGGER || this == FIST;
    }

    /** The drawing of a family's weapons; one that wants another says so ({@link MeleeWeapon#swipe}). */
    public static Swipe of(Family family) {
        return switch (family) {
            case SWORDS, WHIPS -> SWORD;
            case HEAVY -> BLUNT;
            case SPEARS -> SPEAR;
            case POLEARMS -> POLE;
            case DAGGERS -> DAGGER;
            case FISTS -> FIST;
        };
    }
}
