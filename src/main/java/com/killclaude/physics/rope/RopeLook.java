package com.killclaude.physics.rope;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** What a rope is made of. The order is saved in levels: add at the end. */
public enum RopeLook {
    /** Twisted hemp. */
    ROPE("rope", 0.13, false),
    /** As thick as Minecraft's own. */
    CHAIN("chain", 0.2, true),
    /** A ship's: links as big as your head. */
    HEAVY_CHAIN("heavy_chain", 0.55, true),
    /** Dark steel wire, for whatever has to be tight. */
    CABLE("cable", 0.09, false);

    public final String id;
    /** How wide it is, in blocks. */
    public final double width;
    public final boolean links;

    RopeLook(String id, double width, boolean links) {
        this.id = id;
        this.width = width;
        this.links = links;
    }

    public SoundEvent touched() {
        return links ? SoundEvents.CHAIN_STEP : SoundEvents.WOOL_STEP;
    }

    static RopeLook byId(int i) {
        return i < 0 || i >= values().length ? ROPE : values()[i];
    }
}
