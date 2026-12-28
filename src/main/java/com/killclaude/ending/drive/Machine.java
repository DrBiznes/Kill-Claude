package com.killclaude.ending.drive;

import com.killclaude.KcIds;
import net.minecraft.resources.ResourceLocation;

/** What a driven machine looks like: the model of a final boss, and which of its animations go with what the driver does. */
public enum Machine {
    TUTORIAL("tutorial", "attack_stamp", "attack_charge", "stunned"),
    CASTLE_KING("castle_king", "attack_leap", "attack_bucket", "stunned"),
    /** Claude's first try at a Guardian. */
    ROUGH_DRAFT("rough_draft", "drive_punch", "drive_charge", "collapse");

    /** The boss, whose files the machine borrows. */
    public final ResourceLocation boss;
    /** Played once for a punch, and over and over in a charge. */
    public final String punch, charge;
    /** How it falls apart, and lies there. */
    public final String end;

    Machine(String boss, String punch, String charge, String end) {
        this.boss = KcIds.id(boss);
        this.punch = punch;
        this.charge = charge;
        this.end = end;
    }

    /** The one that goes with a run's final boss. Bosses without a model of their own borrow the first. */
    public static Machine of(ResourceLocation boss) {
        for (Machine machine : values()) if (machine.boss.equals(boss)) return machine;
        return TUTORIAL;
    }
}
