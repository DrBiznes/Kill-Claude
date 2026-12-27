package com.killclaude.world.hub.people;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Somebody who lives in the hub. They appear wherever the level has their label, so a new house brings its Claude by placing one.
 *
 * @param label   the level's label they stand at
 * @param yaw     where they look when nobody is near
 * @param roam    how far they walk from there; 0 stays
 * @param sits    on the ground
 * @param gossips whether they talk about the early Claudes. Only somebody newer than them does
 * @param early   one of the early Claudes: the same in both versions of the hub
 */
public record Resident(String id, String label, float yaw, int roam, boolean sits, boolean gossips, boolean early, Supplier<ItemStack> holds) {
    public static final String POSTMASTER = "postmaster";

    public static final List<Resident> ALL = List.of(
            new Resident("fable", "fire_1", -90, 0, true, true, false, () -> new ItemStack(Items.BOOK)),
            new Resident("sonnet45", "fire_2", 135, 0, false, true, false, () -> new ItemStack(Items.MUSHROOM_STEW)),
            new Resident("haiku45", "fire_3", -135, 1, false, true, false, () -> new ItemStack(Items.STICK)),
            new Resident(POSTMASTER, "postmaster", -90, 0, false, false, false, () -> ItemStack.EMPTY),
            new Resident("greeter", "greeter", 0, 0, false, false, false, () -> new ItemStack(Items.SPYGLASS)),
            new Resident("scorekeeper", "scorekeeper", 90, 0, false, false, false, () -> new ItemStack(Items.WRITABLE_BOOK)));

    /** The skin's name, and with it whether their name is spelled right. */
    String skin(boolean after) {
        return id + (after || early ? "" : "_off");
    }

    String nameKey(boolean after) {
        return Lines.BASE + id + (after || early ? ".name" : ".name_off");
    }
}
