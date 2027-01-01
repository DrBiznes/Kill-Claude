package com.killclaude.rooms.content.parked.ending.boss;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** One part of {@link LastFight}. */
abstract class Act {
    protected final LastFight fight;
    /** Ticks since it began, and since its last step began. */
    protected int ticks, t;

    Act(LastFight fight) {
        this.fight = fight;
    }

    /** @param fighters whoever stands; never empty */
    abstract boolean play(List<ServerPlayer> fighters);

    /** How much of it is left, 0 to 1. */
    abstract float left();

    final boolean tick(List<ServerPlayer> fighters) {
        boolean over = play(fighters);
        ticks++;
        t++;
        return over;
    }

    /** Which small talk of his fits now, or null where he has to be quiet. */
    @Nullable String chatter() {
        return null;
    }

    /** Takes back what it did to players. Blocks and entities go by themselves. */
    void end() {}

    /** Leaves the stage as it is after it. */
    void skip() {}

    /** For the robot's log. */
    abstract String describe();
}
