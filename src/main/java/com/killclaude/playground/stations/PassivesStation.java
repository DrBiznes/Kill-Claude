package com.killclaude.playground.stations;

import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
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

/** Every passive and accessory by itself. Fills itself: a new {@link Passive} is here without a line of code. */
@PlaygroundStation
public final class PassivesStation extends BasicStation {
    public PassivesStation() {
        super("passives", "ONE ITEM", District.LOOT, 30, Blocks.PURPLE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        for (Passive passive : Passive.values()) {
            ItemStack item = new ItemStack(ItemModule.item(passive));
            out.add(StationButton.action(passive.name().toLowerCase(Locale.ROOT), item.getHoverName().getString(), passive.accessory ? "accessory" : "",
                    player -> Hands.giveAll(player, List.of(new ItemStack(ItemModule.item(passive))))));
        }
        return out;
    }
}
