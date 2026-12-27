package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Every accessory by itself. Fills itself, as {@link PassivesStation} does. */
@PlaygroundStation
public final class AccessoriesStation extends BasicStation {
    public AccessoriesStation() {
        super("accessories", "ONE ACCESSORY", District.LOOT, 6, Blocks.PURPLE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return PassivesStation.oneEach(true);
    }
}
