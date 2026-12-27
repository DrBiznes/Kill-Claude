package com.killclaude.director;

import com.killclaude.items.Hotfix;
import com.killclaude.items.ItemModule;
import java.util.function.Supplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What a layer's canteen sells (docs/LOOT.md). Always there, always the same price, as often as you like. */
public enum Meal {
    BREAD(() -> Items.BREAD, 4, Economy.BREAD_PRICE),
    STEAK(() -> Items.COOKED_BEEF, 3, Economy.STEAK_PRICE),
    /** A charge for the Hotfix ({@link Hotfix}). */
    PATCH(ItemModule.PATCH, 1, Economy.PATCH_PRICE);

    private final Supplier<? extends Item> item;
    private final int count;
    /** On layer 1 ({@link Economy#mealPrice}). */
    public final int price;

    Meal(Supplier<? extends Item> item, int count, int price) {
        this.item = item;
        this.count = count;
        this.price = price;
    }

    public ItemStack stack() {
        return new ItemStack(item.get(), count);
    }

    /** Whether it would do this player any good. Food always does: it keeps. */
    public boolean useful(Player player) {
        return this != PATCH || Hotfix.needsPatch(player);
    }
}
