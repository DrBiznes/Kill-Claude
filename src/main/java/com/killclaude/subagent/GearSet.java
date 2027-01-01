package com.killclaude.subagent;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * An outfit of three pieces, one set for each world (docs/SUBAGENTS.md §5b), sewn in the ranch's sewing room as armour is made in Monster Hunter:
 * a world's branches leave its cloth, and its last boss leaves a crest. Outfits are for show and never change what a Subagent does.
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

    /** Of its world's cloth. */
    public DyeColor colour() {
        return switch (this) {
            case GARDENER -> DyeColor.GREEN;
            case SANDCASTLE -> DyeColor.YELLOW;
            case DEPUTY -> DyeColor.BROWN;
            case SNOWBOUND -> DyeColor.LIGHT_BLUE;
            case SCRIBE -> DyeColor.PURPLE;
        };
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

    /** What this world's wild nodes give for sewing: "Cherry blossom". */
    public Component find() {
        return Component.translatable("killclaude.gear.find." + world);
    }

    /** Hat, scarf, back. */
    public List<Clothes> pieces() {
        return Stream.of(Clothes.values()).filter(piece -> piece.set() == this).toList();
    }

    /** Cloth of any one world for a hat or scarf that belongs to no outfit. */
    public static final int SHOP = 2;

    /**
     * Cloth for this step alone (docs/RANCH.md §5 has the sums): to make it Plain, or to raise it to Fine. A Grand step takes none, and
     * a plain hat or scarf takes {@link #SHOP}.
     */
    public static int cloth(Clothes piece, ClothesTier to) {
        if (piece.set() == null) return SHOP;
        return switch (piece.slot()) {
            case HAT -> to == ClothesTier.PLAIN ? 5 : to == ClothesTier.FINE ? 3 : 0;
            case SCARF -> to == ClothesTier.PLAIN ? 2 : to == ClothesTier.FINE ? 1 : 0;
            case BACK -> to == ClothesTier.PLAIN ? 4 : to == ClothesTier.FINE ? 2 : 0;
        };
    }

    /** What of the world's wild find the step takes: none for Plain. */
    public static int finds(Clothes piece, ClothesTier to) {
        if (piece.set() == null || to == ClothesTier.PLAIN) return 0;
        boolean fine = to == ClothesTier.FINE;
        return switch (piece.slot()) {
            case HAT -> fine ? 3 : 6;
            case SCARF -> fine ? 2 : 4;
            case BACK -> fine ? 3 : 5;
        };
    }

    /** Only the step to Grand takes one. */
    public static int crests(Clothes piece, ClothesTier to) {
        return piece.set() != null && to == ClothesTier.GRAND ? 1 : 0;
    }

    /** The level its owner's sewing room has to have for this step. */
    public static int room(Clothes piece, ClothesTier to) {
        return to == ClothesTier.GRAND ? 3 : to == ClothesTier.FINE || piece.slot() == Clothes.Slot.BACK ? 2 : 1;
    }

    public static @Nullable GearSet of(String world) {
        for (GearSet set : values()) if (set.world.equals(world)) return set;
        return null;
    }
}
