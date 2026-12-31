package com.killclaude.playground.stations;

import com.killclaude.items.Tier;
import com.killclaude.playground.PlaygroundStation;
import net.minecraft.world.level.block.Blocks;

/** See {@link BladesStation}. */
@PlaygroundStation
public final class MeleeLegendaryStation extends BladesStation {
    public MeleeLegendaryStation() {
        super("melee_legendary", "BLADES: LEGENDARY", 44, Blocks.PURPLE_CONCRETE, Tier.LEGENDARY);
    }
}
