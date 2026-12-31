package com.killclaude.camera.client;

import com.killclaude.client.hud.KeyCaps;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** A few seconds in which the camera is ours. It starts wherever the camera was and ends in the player's own view, so there is never a cut. */
public abstract class Film {
    /** In seconds. */
    abstract double length();

    /** False until everything it needs is there. */
    boolean ready(Minecraft mc) {
        return true;
    }

    /** Whether it goes on although its time is up. */
    boolean holds(Minecraft mc) {
        return false;
    }

    /** Whether the player has to wait for it. */
    boolean locks() {
        return true;
    }

    /** The bars above and below. */
    boolean bars() {
        return true;
    }

    boolean skippable() {
        return true;
    }

    /** Jump was pressed. False if the film goes on: one that a party watches ends only when all of them say so. */
    boolean skip(Minecraft mc) {
        return true;
    }

    /** What stands in the corner about skipping. */
    Component hint(Minecraft mc) {
        return Component.translatable("killclaude.camera.skip", KeyCaps.of(mc.options.keyJump));
    }

    /** It is over, to its end or not. */
    void ended(Minecraft mc) {}

    /**
     * @param t    seconds since it began
     * @param from where the camera was then
     * @param live where the player's own view is now
     */
    abstract View shoot(double t, View from, View live, float partialTick);
}
