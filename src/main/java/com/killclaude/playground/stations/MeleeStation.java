package com.killclaude.playground.stations;

import com.killclaude.items.Tier;
import com.killclaude.playground.PlaygroundStation;
import net.minecraft.world.level.block.Blocks;

/** See {@link BladesStation}. */
@PlaygroundStation
public final class MeleeStation extends BladesStation {
    public MeleeStation() {
        super("melee", "BLADES: COMMON", 40, Blocks.RED_CONCRETE, Tier.COMMON);
    }
}
