package com.killclaude.talk;

import net.minecraft.network.chat.Component;

/** Somebody who can say a line in a box over their head. In a scene, say it through {@link Talk#say}. */
public interface Speaker {
    /** @param ticks how long the box stays */
    void say(Component line, int ticks);

    /** Stops at once, in the middle of a line. Not for handing over to the next speaker: a line that was said may be read to its end. */
    void hush();

    /** Empty while they are quiet. */
    Component says();

    /** Client side: ticks since the line began. */
    int saysFor();

    default boolean talking() {
        return !says().getString().isEmpty();
    }

    /** Client side: whether it is still their turn. The box stays longer than that, and whoever only waits for an answer doesn't go on gesturing. */
    default boolean speaking() {
        return talking() && saysFor() < Talk.takes(says());
    }
}
