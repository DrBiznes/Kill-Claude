package com.killclaude.subagent;

import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * How well what somebody wears is sewn, and what it is dyed with, as the one number that goes to every client: for each {@link Clothes.Slot}
 * two bits of {@link ClothesTier} and five of dye, where 0 is none and 1 the first {@link DyeColor}.
 */
public record ClothesCut(int bits) {
    public static final ClothesCut NONE = new ClothesCut(0);
    private static final int EACH = 7, TIER = 3, DYE = 31;

    private ClothesCut set(Clothes.Slot slot, int tier, int dye) {
        int at = slot.ordinal() * EACH;
        return new ClothesCut(bits & ~((TIER | DYE << 2) << at) | (tier & TIER | (dye & DYE) << 2) << at);
    }

    public ClothesTier tier(Clothes.Slot slot) {
        ClothesTier tier = ClothesTier.byNumber(bits >> slot.ordinal() * EACH & TIER);
        return tier == null ? ClothesTier.PLAIN : tier;
    }

    /** Null while it is as it was sewn. */
    public @Nullable DyeColor dye(Clothes.Slot slot) {
        return dye(dyeNumber(slot));
    }

    private int dyeNumber(Clothes.Slot slot) {
        return bits >> slot.ordinal() * EACH + 2 & DYE;
    }

    static @Nullable DyeColor dye(int number) {
        return number < 1 || number > DyeColor.values().length ? null : DyeColor.byId(number - 1);
    }

    static int number(@Nullable DyeColor dye) {
        return dye == null ? 0 : dye.getId() + 1;
    }

    public ClothesCut with(Clothes.Slot slot, ClothesTier tier) {
        return set(slot, tier.ordinal(), dyeNumber(slot));
    }

    public ClothesCut with(Clothes.Slot slot, @Nullable DyeColor dye) {
        return set(slot, tier(slot).ordinal(), number(dye));
    }

    /** All three places this well sewn. */
    public static ClothesCut all(ClothesTier tier) {
        ClothesCut cut = NONE;
        for (Clothes.Slot slot : Clothes.Slot.values()) cut = cut.with(slot, tier);
        return cut;
    }
}
