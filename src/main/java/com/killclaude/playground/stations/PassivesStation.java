package com.killclaude.playground.stations;

import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.Hands;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Every Common and Uncommon item by itself; the better ones are next to them ({@link RareItemsStation}). Fills itself: a new {@link Passive} is here without a line of code. */
@PlaygroundStation
public final class PassivesStation extends BasicStation {
    public PassivesStation() {
        super("passives", "ONE ITEM", District.LOOT, 5, Blocks.PURPLE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return oneEach(false);
    }

    static List<StationButton> oneEach(boolean rare) {
        List<StationButton> out = new ArrayList<>();
        for (Passive passive : Passive.values()) {
            // The board of the locals has what only they sell.
            if (passive.tier.compareTo(Tier.RARE) >= 0 != rare || passive.shopOnly()) continue;
            ItemStack item = new ItemStack(ItemModule.item(passive));
            out.add(StationButton.action(passive.name().toLowerCase(Locale.ROOT), item.getHoverName().getString(), "",
                    player -> Hands.giveAll(player, List.of(new ItemStack(ItemModule.item(passive))))).with(() -> new ItemStack(ItemModule.item(passive))));
        }
        return out;
    }
}
