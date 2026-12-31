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

    /** Hat, scarf, back. */
    public List<Clothes> pieces() {
        return Stream.of(Clothes.values()).filter(piece -> piece.set() == this).toList();
    }

    /** Cloth of any one world for a hat or scarf that belongs to no outfit. */
    public static final int SHOP = 2;

    /** Cloth for this step alone: to make it Plain, or to raise it by one (docs/RANCH.md §5 has the sums). */
    public static int cloth(Clothes piece, ClothesTier to) {
        if (piece.set() == null) return SHOP;
        boolean fine = to == ClothesTier.FINE;
        return switch (piece.slot()) {
            case HAT -> fine ? 3 : 5;
            case SCARF -> fine ? 1 : 2;
            case BACK -> fine ? 2 : 4;
        };
    }

    /** Raising a piece takes one, making it takes none. */
    public static int crests(Clothes piece, ClothesTier to) {
        return piece.set() == null || to == ClothesTier.PLAIN ? 0 : 1;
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
