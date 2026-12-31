package com.killclaude.subagent;

import org.jetbrains.annotations.Nullable;

/** A thing a Subagent turns into or brings: it has its pet's skin and clothes as one synced number. Only for the eye. */
public interface Shape extends Dressed {
    /** What {@link #lookOf} made of the pet, or 0: plain clay and nothing on. */
    int look();

    /** A skin and three pieces in one number: a byte each, and a piece counts from 1. */
    static int lookOf(Dressed pet) {
        return pet.skin().ordinal() | number(pet.hat()) << 8 | number(pet.scarf()) << 16 | number(pet.back()) << 24;
    }

    private static int number(@Nullable Clothes piece) {
        return piece == null ? 0 : piece.ordinal() + 1;
    }

    /** Null for none, and for a number of another build. */
    private static @Nullable Clothes piece(int number) {
        return number < 1 || number > Clothes.values().length ? null : Clothes.values()[number - 1];
    }

    @Override
    default SubagentSkin skin() {
        return SubagentSkin.byNumber(look() & 255);
    }

    @Override
    default @Nullable Clothes hat() {
        return piece(look() >> 8 & 255);
    }

    @Override
    default @Nullable Clothes scarf() {
        return piece(look() >> 16 & 255);
    }

    @Override
    default @Nullable Clothes back() {
        return piece(look() >>> 24);
    }
}
