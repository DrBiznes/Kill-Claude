package com.killclaude.playground.stations;

import com.killclaude.items.Tier;
import com.killclaude.playground.PlaygroundStation;
import net.minecraft.world.level.block.Blocks;

/** See {@link BladesStation}. */
@PlaygroundStation
public final class MeleeRareStation extends BladesStation {
    public MeleeRareStation() {
        super("melee_rare", "BLADES: RARE", 43, Blocks.LIGHT_BLUE_CONCRETE, Tier.RARE);
    }
}
