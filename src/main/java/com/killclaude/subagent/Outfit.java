package com.killclaude.subagent;

import java.util.List;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/** What one of them wears, what is on its name tag (empty without one), and how what it wears is sewn and dyed. */
public record Outfit(@Nullable Clothes hat, @Nullable Clothes scarf, @Nullable Clothes back, String name, ClothesCut cut) {
    public static final Outfit NONE = new Outfit(null, null, null, "");
    /** How long a name can be. */
    public static final int LETTERS = 16;

    /** As it is first sewn, and in no colour of its own. */
    public Outfit(@Nullable Clothes hat, @Nullable Clothes scarf, @Nullable Clothes back, String name) {
        this(hat, scarf, back, name, ClothesCut.NONE);
    }

    /** All three pieces of a set, this well sewn. */
    public static Outfit of(GearSet set, ClothesTier tier) {
        List<Clothes> pieces = set.pieces();
        return new Outfit(pieces.get(0), pieces.get(1), pieces.get(2), "", ClothesCut.all(tier));
    }

    public @Nullable Clothes piece(Clothes.Slot slot) {
        return switch (slot) {
            case HAT -> hat;
            case SCARF -> scarf;
            case BACK -> back;
        };
    }

    /** With this on instead, or with nothing there. For a look at it before it is anybody's. */
    public Outfit with(Clothes.Slot slot, @Nullable Clothes piece, ClothesTier tier, @Nullable DyeColor dye) {
        return new Outfit(slot == Clothes.Slot.HAT ? piece : hat, slot == Clothes.Slot.SCARF ? piece : scarf, slot == Clothes.Slot.BACK ? piece : back, name,
                cut.with(slot, tier).with(slot, dye));
    }

    /** The set all three pieces belong to, or null. */
    public static @Nullable GearSet whole(@Nullable Clothes hat, @Nullable Clothes scarf, @Nullable Clothes back) {
        GearSet set = hat == null ? null : hat.set();
        return set != null && scarf != null && back != null && scarf.set() == set && back.set() == set ? set : null;
    }

    /** The set it wears the whole of with every piece Grand, or null. Its abilities then look like that set's world, and do nothing else for it. */
    public static @Nullable GearSet grand(Dressed who) {
        for (Clothes.Slot slot : Clothes.Slot.values()) if (who.cut().tier(slot) != ClothesTier.GRAND) return null;
        return whole(who.hat(), who.scarf(), who.back());
    }

    /** What somebody typed, as it goes on the tag. */
    public static String clean(String typed) {
        StringBuilder out = new StringBuilder();
        typed.strip().codePoints().filter(c -> c != '§' && !Character.isISOControl(c)).limit(LETTERS).forEach(out::appendCodePoint);
        return out.toString().strip();
    }
}
