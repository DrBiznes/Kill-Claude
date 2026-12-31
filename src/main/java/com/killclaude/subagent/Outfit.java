package com.killclaude.subagent;

import org.jetbrains.annotations.Nullable;

/** What one of them wears, and what is on its name tag (empty without one). */
public record Outfit(@Nullable Clothes hat, @Nullable Clothes scarf, @Nullable Clothes back, String name) {
    public static final Outfit NONE = new Outfit(null, null, null, "");
    /** How long a name can be. */
    public static final int LETTERS = 16;

    /** The set all three pieces belong to, or null. */
    public static @Nullable GearSet whole(@Nullable Clothes hat, @Nullable Clothes scarf, @Nullable Clothes back) {
        GearSet set = hat == null ? null : hat.set();
        return set != null && scarf != null && back != null && scarf.set() == set && back.set() == set ? set : null;
    }

    /** What somebody typed, as it goes on the tag. */
    public static String clean(String typed) {
        StringBuilder out = new StringBuilder();
        typed.strip().codePoints().filter(c -> c != '§' && !Character.isISOControl(c)).limit(LETTERS).forEach(out::appendCodePoint);
        return out.toString().strip();
    }
}
