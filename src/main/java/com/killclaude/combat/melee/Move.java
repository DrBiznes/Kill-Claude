package com.killclaude.combat.melee;

import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/** What the hands do. The player's own client shows it in first person ({@code arsenal/client/MeleeHandClient}), and everybody sees the body do it. */
public enum Move {
    THRUST(9), LONG_THRUST(12), SKEWER(15),
    /** One sword each, and both at once. */
    CUT_RIGHT(8), CUT_LEFT(8), CUT_BOTH(11), DANCE(0),
    /** Each with its own wind-up. The third is up in the air until it comes down. */
    SLAB_RIGHT(18), SLAB_LEFT(18), SLAB_RAISE(76), SLAB_DOWN(17), LEAP(76), PLUNGE(17),
    /** The halberd in both hands, and its hook thrown out. */
    POLE_RIGHT(13), POLE_LEFT(13), POLE_ROUND(17), HOOK(14),
    /** The hammer swings and falls as the slab does; this one comes from below. */
    BAN(20),
    /** The katana. SHEATHE lasts until the player lets go. */
    DRAW_RIGHT(10), DRAW_LEFT(10), DRAW_DOWN(13), SHEATHE(96), QUICKDRAW(16),
    /** An ordinary sword's three. */
    SWORD_RIGHT(10), SWORD_LEFT(10), SWORD_DOWN(13),
    /** A pair of knives, one knife, and its stabs. */
    DAGGER_RIGHT(8), DAGGER_LEFT(8), DAGGER_BOTH(11), SLASH_RIGHT(10), SLASH_LEFT(10), SLASH_DOWN(13), STAB(9), DEEP_STAB(12),
    /** The rapier. */
    LUNGE(9), LONG_LUNGE(12),
    /** A whip, and a weight on a chain. */
    LASH_RIGHT(8), LASH_LEFT(8), LASH_BOTH(11), LASH_DOWN(13), FLAIL_RIGHT(13), FLAIL_LEFT(13), FLAIL_ROUND(17),
    /** Both fists. */
    PUNCH_BOTH(11),
    /** What is thrown ({@code combat/thrown}). AIM lasts until the player lets go. */
    PICK(7), PICK_BACK(12), AIM(200), JAVELIN(12), VAULT(18),
    /** A punch with one fist or the other. */
    JAB_RIGHT(7), JAB_LEFT(7),
    /** For skills: held up to call the magic, driven down into the floor, and once round with the arms out. */
    CAST(16), PLANT(18), WHIRL(17),
    /** The slab hits the ground: nothing for the hands, but the view shakes. */
    LANDED(0);

    static final Move[] ALL = values();

    private final int drawn;

    Move(int drawn) {
        this.drawn = drawn;
    }

    /** What the body does, in {@code art/motion/player_motions.py}; null if nothing. The dance is one long move, so {@link Dance} plays that itself. */
    public @Nullable String motion() {
        return drawn == 0 ? null : "chain_" + name().toLowerCase(Locale.ROOT);
    }

    /** How long that takes at another attack speed. 0 is as it was drawn. */
    int ticks(double speed) {
        return speed == 1 ? 0 : Math.max(1, (int) Math.round(drawn / speed));
    }
}
