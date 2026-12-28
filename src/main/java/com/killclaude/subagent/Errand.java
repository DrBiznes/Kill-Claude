package com.killclaude.subagent;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Where those at home go while their owner is in a run, and what they can bring from there. */
public enum Errand {
    /** Clothes. */
    SHOPPING(Stream.of(Clothes.values()).map(Clothes::id).toList(), "killclaude.clothes."),
    /** Something for the ranch. */
    DIGGING(Stream.of(Find.values()).map(Find::id).toList(), "killclaude.find."),
    /** A postcard. */
    TRAVELLING(Stream.of(Postcard.values()).map(Postcard::id).toList(), "killclaude.postcard.");

    private final List<String> brings;
    private final String key;

    Errand(List<String> brings, String key) {
        this.brings = brings;
        this.key = key;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The ids of everything there is to bring. */
    public List<String> brings() {
        return brings;
    }

    public Component title(String what) {
        return Component.translatable(key + what);
    }

    /** Null for one of another build. */
    public static @Nullable Errand byId(String id) {
        for (Errand errand : values()) if (errand.id().equals(id)) return errand;
        return null;
    }
}
