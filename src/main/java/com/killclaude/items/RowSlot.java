package com.killclaude.items;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** One slot of the row Swap Space opens ({@link PackRules}), under the hotbar. Not there at all until then. */
public final class RowSlot extends Slot {
    /** Below the hotbar, in the inventory screen's own pixels. */
    public static final int TOP = 164;

    private final Inventory inventory;

    public RowSlot(Inventory inventory, int index) {
        super(inventory, PackRules.ROW_FROM + index, 8 + index * 18, TOP);
        this.inventory = inventory;
    }

    /** The creative screen has no place for it. */
    @Override
    public boolean isActive() {
        return !inventory.player.isCreative() && (hasItem() || PackRules.rowOpen(inventory));
    }
}
