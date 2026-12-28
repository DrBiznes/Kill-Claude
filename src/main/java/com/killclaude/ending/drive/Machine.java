package com.killclaude.ending.drive;

import com.killclaude.KcIds;
import net.minecraft.resources.ResourceLocation;

/** What a driven machine looks like. Each model has the same {@code drive_} animations. */
public enum Machine {
    TUTORIAL("tutorial"),
    CASTLE_KING("castle_king"),
    /** What the real Claude made out of scaffolding, for whoever has no freed boss to sit in. */
    ROUGH_DRAFT("rough_draft");

    /** Whose model it is. */
    public final ResourceLocation boss;

    Machine(String boss) {
        this.boss = KcIds.id(boss);
    }

    /** The one that goes with a run's final boss. For a boss without a seat it is the Rough Draft. */
    public static Machine of(ResourceLocation boss) {
        for (Machine machine : values()) if (machine.boss.equals(boss)) return machine;
        return ROUGH_DRAFT;
    }
}
