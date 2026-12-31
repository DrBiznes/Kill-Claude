package com.killclaude.subagent;

import static com.killclaude.subagent.Clothes.Slot.BACK;
import static com.killclaude.subagent.Clothes.Slot.HAT;
import static com.killclaude.subagent.Clothes.Slot.SCARF;

import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * What a Subagent can wear (docs/SUBAGENTS.md §5): a hat, a scarf and something on its back. Those without a {@link GearSet} are brought from
 * the shop, the others are made at the tailor's bench from what a world's branches leave. How a piece looks is in {@code client/ClothesArt}.
 * Whoever owns a piece has it for all of theirs. Add new ones at the end: the number goes over the network.
 */
public enum Clothes {
    STRAW(HAT), PARTY(HAT), CROWN(HAT), BEANIE(HAT), PROPELLER(HAT), TOP_HAT(HAT),
    ORANGE(SCARF), STRIPES(SCARF), CHECKS(SCARF), LEAVES(SCARF), LIGHTS(SCARF), TAPE(SCARF),
    FLOWER_CROWN(HAT, GearSet.GARDENER), VINE_SCARF(SCARF, GearSet.GARDENER), LEAF_CAPE(BACK, GearSet.GARDENER),
    BUCKET_HELM(HAT, GearSet.SANDCASTLE), TOWEL(SCARF, GearSet.SANDCASTLE), SHELL_PACK(BACK, GearSet.SANDCASTLE),
    SHERIFF_HAT(HAT, GearSet.DEPUTY), BANDANA(SCARF, GearSet.DEPUTY), BEDROLL(BACK, GearSet.DEPUTY),
    FUR_HOOD(HAT, GearSet.SNOWBOUND), MUFFLER(SCARF, GearSet.SNOWBOUND), ICE_WINGS(BACK, GearSet.SNOWBOUND),
    QUILL_CAP(HAT, GearSet.SCRIBE), RIBBON(SCARF, GearSet.SCRIBE), SCROLL_PACK(BACK, GearSet.SCRIBE);

    public enum Slot { HAT, SCARF, BACK }

    private final Slot slot;
    private final @Nullable GearSet set;

    Clothes(Slot slot) {
        this(slot, null);
    }

    Clothes(Slot slot, @Nullable GearSet set) {
        this.slot = slot;
        this.set = set;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component title() {
        return Component.translatable("killclaude.clothes." + id());
    }

    public Slot slot() {
        return slot;
    }

    /** The outfit it belongs to, or null for a piece from the shop. */
    public @Nullable GearSet set() {
        return set;
    }

    public boolean hat() {
        return slot == HAT;
    }

    /** The shop's hats or scarves, as they lie in the wardrobe from left to right. */
    public static Clothes[] all(boolean hats) {
        return Stream.of(values()).filter(piece -> piece.set == null && piece.hat() == hats).toArray(Clothes[]::new);
    }

    /** Everything the errands can bring. */
    public static Clothes[] shop() {
        return Stream.of(values()).filter(piece -> piece.set == null).toArray(Clothes[]::new);
    }

    /** Null for a piece of another build, and for none. */
    public static @Nullable Clothes byId(String id) {
        for (Clothes piece : values()) if (piece.id().equals(id)) return piece;
        return null;
    }
}
