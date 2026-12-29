package com.killclaude.ending.drive;

import com.killclaude.KcIds;
import net.minecraft.resources.ResourceLocation;

/** What a driven machine looks like. Each model has the same {@code drive_} animations. */
public enum Machine {
    TUTORIAL("tutorial", "stunned"),
    CASTLE_KING("castle_king", "stunned"),
    THERMOSTAT("thermostat", "stunned"),
    COLLECTOR("collector", "stunned"),
    EXPRESS("express", "stunned"),
    /** What the real Claude made out of scaffolding, for whoever has no freed boss to sit in. */
    ROUGH_DRAFT("rough_draft", "collapse");

    /** Whose model it is. */
    public final ResourceLocation boss;
    /** How it gives out at the end of the road, and lies there. */
    public final String end;

    Machine(String boss, String end) {
        this.boss = KcIds.id(boss);
        this.end = end;
    }

    /** The one that goes with a run's final boss. For a boss without a seat it is the Rough Draft. */
    public static Machine of(ResourceLocation boss) {
        for (Machine machine : values()) if (machine.boss.equals(boss)) return machine;
        return ROUGH_DRAFT;
    }
}
