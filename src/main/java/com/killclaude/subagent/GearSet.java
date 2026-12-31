package com.killclaude.subagent;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * An outfit of three pieces, one set for each world (docs/SUBAGENTS.md §5b), made at the tailor's bench as armour is in Monster Hunter: what a
 * world's branches leave is its scrap, and its last boss leaves a crest. Outfits are for show and never change what a Subagent does.
 */
public enum GearSet {
    GARDENER("terraces"), SANDCASTLE("sandbox"), DEPUTY("frontier"), SNOWBOUND("cold_storage"), SCRIBE("fine_print");

    private final String world;

    GearSet(String world) {
        this.world = world;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The layer id of the world it is made from. */
    public String world() {
        return world;
    }

    public Component title() {
        return Component.translatable("killclaude.gear." + id());
    }

    public Component scrap() {
        return Component.translatable("killclaude.gear.scrap." + world);
    }

    public Component crest() {
        return Component.translatable("killclaude.gear.crest." + world);
    }

    /** Hat, scarf, back. */
    public List<Clothes> pieces() {
        return Stream.of(Clothes.values()).filter(piece -> piece.set() == this).toList();
    }

    public static int scraps(Clothes piece) {
        return switch (piece.slot()) {
            case HAT -> 5;
            case SCARF -> 2;
            case BACK -> 4;
        };
    }

    /** Only the hat takes a crest, so the last boss of a world is what finishes a set. */
    public static int crests(Clothes piece) {
        return piece.slot() == Clothes.Slot.HAT ? 1 : 0;
    }

    public static @Nullable GearSet of(String world) {
        for (GearSet set : values()) if (set.world.equals(world)) return set;
        return null;
    }
}
