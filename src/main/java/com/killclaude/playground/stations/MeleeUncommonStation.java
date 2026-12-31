package com.killclaude.playground.stations;

import com.killclaude.items.Tier;
import com.killclaude.playground.PlaygroundStation;
import net.minecraft.world.level.block.Blocks;

/** See {@link BladesStation}. */
@PlaygroundStation
public final class MeleeUncommonStation extends BladesStation {
    public MeleeUncommonStation() {
        super("melee_uncommon", "BLADES: UNCOMMON", 42, Blocks.LIME_CONCRETE, Tier.UNCOMMON);
    }
}
