package com.killclaude.director;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What a layer's canteen sells (docs/LOOT.md). Always there, always the same price, as often as you like. */
public enum Meal {
    BREAD(Items.BREAD, 4, Economy.BREAD_PRICE),
    STEAK(Items.COOKED_BEEF, 3, Economy.STEAK_PRICE),
    CARROTS(Items.GOLDEN_CARROT, 3, Economy.CARROT_PRICE);

    private final Item item;
    private final int count;
    public final int price;

    Meal(Item item, int count, int price) {
        this.item = item;
        this.count = count;
        this.price = price;
    }

    public ItemStack stack() {
        return new ItemStack(item, count);
    }
}
