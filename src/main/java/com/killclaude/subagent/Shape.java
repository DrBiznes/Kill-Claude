package com.killclaude.subagent;

import org.jetbrains.annotations.Nullable;

/** A thing a Subagent turns into or brings: it has its pet's skin and clothes as one synced number. Only for the eye. */
public interface Shape extends Dressed {
    /** What {@link #lookOf} made of the pet, or 0: plain clay and nothing on. */
    long look();

    /** A skin and three pieces in one number: a byte each, and a piece counts from 1. The {@link ClothesCut} is the upper half. */
    static long lookOf(Dressed pet) {
        int wears = pet.skin().ordinal() | number(pet.hat()) << 8 | number(pet.scarf()) << 16 | number(pet.back()) << 24;
        return Integer.toUnsignedLong(wears) | (long) pet.cut().bits() << 32;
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
        return SubagentSkin.byNumber((int) look() & 255);
    }

    @Override
    default @Nullable Clothes hat() {
        return piece((int) look() >> 8 & 255);
    }

    @Override
    default @Nullable Clothes scarf() {
        return piece((int) look() >> 16 & 255);
    }

    @Override
    default @Nullable Clothes back() {
        return piece((int) look() >>> 24);
    }

    @Override
    default ClothesCut cut() {
        return new ClothesCut((int) (look() >>> 32));
    }
}
