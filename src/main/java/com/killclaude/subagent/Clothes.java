package com.killclaude.subagent;

import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** What a Subagent can wear (docs/SUBAGENTS.md §5): a hat and a scarf each. How a piece looks is in {@code client/ClothesArt}. Whoever owns a piece has it for all of theirs. */
public enum Clothes {
    STRAW, PARTY, CROWN, BEANIE, PROPELLER, TOP_HAT, ORANGE, STRIPES, CHECKS, LEAVES, LIGHTS, TAPE;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("killclaude.clothes." + id());
    }

    /** Otherwise it is a scarf. */
    public boolean hat() {
        return ordinal() < ORANGE.ordinal();
    }

    /** Hats and scarves as they lie in the wardrobe, from left to right. */
    public static Clothes[] all(boolean hats) {
        return Stream.of(values()).filter(piece -> piece.hat() == hats).toArray(Clothes[]::new);
    }

    /** Null for a piece of another build, and for none. */
    public static @Nullable Clothes byId(String id) {
        for (Clothes piece : values()) if (piece.id().equals(id)) return piece;
        return null;
    }
}
