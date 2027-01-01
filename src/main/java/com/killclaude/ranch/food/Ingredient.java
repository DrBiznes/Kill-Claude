package com.killclaude.ranch.food;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** What the ranch grows, and what only a world's wild nodes give (docs/RANCH.md §2b). */
public enum Ingredient {
    WHEAT(Items.WHEAT), CARROT(Items.CARROT), APPLE(Items.APPLE), FISH(Items.COD), DYE_FLOWER(Items.CORNFLOWER),
    HONEYCOMB(Items.HONEYCOMB, "terraces"), COCONUT(Items.BOWL, "sandbox"), PRICKLY_PEAR(Items.CACTUS, "frontier"),
    COCOA(Items.COCOA_BEANS, "cold_storage"), MULBERRY(Items.SWEET_BERRIES, "fine_print");

    private final Item icon;
    private final @Nullable String world;

    Ingredient(Item icon) {
        this(icon, null);
    }

    Ingredient(Item icon, @Nullable String world) {
        this.icon = icon;
        this.world = world;
    }

    /** The world whose wild nodes give it, or null for what the garden grows. */
    public @Nullable String world() {
        return world;
    }

    public boolean wild() {
        return world != null;
    }

    /** What has a bed at the ranch. */
    public static List<Ingredient> grown() {
        return Stream.of(values()).filter(one -> !one.wild()).toList();
    }

    /** What that world's nodes give, or null. */
    public static @Nullable Ingredient of(String world) {
        return Stream.of(values()).filter(one -> world.equals(one.world)).findFirst().orElse(null);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** What stands for it on a screen. Nobody ever holds one. */
    public Item icon() {
        return icon;
    }

    public Component title() {
        return Component.translatable("killclaude.ranch.food." + id());
    }
}
