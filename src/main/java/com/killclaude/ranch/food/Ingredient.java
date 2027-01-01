package com.killclaude.ranch.food;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** What the ranch grows. */
public enum Ingredient {
    WHEAT(Items.WHEAT), CARROT(Items.CARROT), APPLE(Items.APPLE), FISH(Items.COD), DYE_FLOWER(Items.CORNFLOWER);

    private final Item icon;

    Ingredient(Item icon) {
        this.icon = icon;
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
