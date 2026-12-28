package com.killclaude.ending.drive;

import com.killclaude.KcIds;
import net.minecraft.resources.ResourceLocation;

/** What a driven machine looks like: the model of a final boss, and which of its animations go with what the driver does. */
public enum Machine {
    TUTORIAL("tutorial", "attack_stamp", "attack_charge"),
    CASTLE_KING("castle_king", "attack_leap", "attack_bucket");

    /** The boss, whose files the machine borrows. */
    public final ResourceLocation boss;
    /** Played once for a punch, and over and over in a charge. */
    public final String punch, charge;

    Machine(String boss, String punch, String charge) {
        this.boss = KcIds.id(boss);
        this.punch = punch;
        this.charge = charge;
    }

    /** The one that goes with a run's final boss. Bosses without a model of their own borrow the first. */
    public static Machine of(ResourceLocation boss) {
        for (Machine machine : values()) if (machine.boss.equals(boss)) return machine;
        return TUTORIAL;
    }
}
