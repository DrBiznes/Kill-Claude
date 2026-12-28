package com.killclaude.playground.stations;

import com.killclaude.items.Tier;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import java.util.Set;
import net.minecraft.world.level.block.Blocks;

/** The Rare and Legendary guns. */
@PlaygroundStation
public final class RareGunsStation extends BasicStation {
    public RareGunsStation() {
        super("rare_guns", "RARE GUNS", District.WEAPONS, 11, Blocks.YELLOW_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return GunsStation.guns(Set.of(Tier.RARE, Tier.LEGENDARY));
    }
}
