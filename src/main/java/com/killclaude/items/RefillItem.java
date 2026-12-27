package com.killclaude.items;

/** A Patch or an Update: used up as it arrives, for the {@link Hotfix}. */
public final class RefillItem extends DescribedItem implements ItemKind.Kinded {
    public RefillItem(Properties properties) {
        super(properties.stacksTo(ItemTuning.SUPPLY_STACK));
    }

    @Override
    public ItemKind kind() {
        return ItemKind.CONSUMABLE;
    }
}
