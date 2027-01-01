package com.killclaude.utility;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.Hands;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** A full slot of each utility. */
@PlaygroundStation
public final class UtilityStation extends BasicStation {
    public UtilityStation() {
        super("utilities", "UTILITIES", District.LOOT, 35, Blocks.CYAN_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return UtilityModule.all().stream().map(item -> {
            int full = item.getDefaultMaxStackSize();
            return StationButton.action(BuiltInRegistries.ITEM.getKey(item).getPath(), new ItemStack(item).getHoverName().getString(), "x" + full,
                    player -> Hands.give(player, new ItemStack(item, full))).with(() -> new ItemStack(item));
        }).toList();
    }
}
