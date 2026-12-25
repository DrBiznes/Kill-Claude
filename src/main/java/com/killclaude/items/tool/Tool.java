package com.killclaude.items.tool;

import com.killclaude.items.ItemModule;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;

/** Tools found in a wing and given to the whole party (COMBAT_AND_ITEMS §2.7). */
public enum Tool {
    HOOKSHOT(() -> ItemModule.HOOKSHOT.get());

    private final Supplier<Item> item;

    Tool(Supplier<Item> item) {
        this.item = item;
    }

    public Item item() {
        return item.get();
    }
}
