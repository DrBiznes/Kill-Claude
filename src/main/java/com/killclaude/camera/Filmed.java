package com.killclaude.camera;

import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Something that comes in with a film (docs/CAMERA.md §4a): every boss, and the machines of a branch that is a game, which are
 * no bosses in code. The client's film asks only this of it.
 */
public interface Filmed {
    /** Its name in files and texts: its storyboard, and {@code killclaude.boss.<id>.sub} under its name. */
    String filmId();

    Component filmName();

    /** Whether its film still shows the place without it. On both sides. */
    boolean waits();

    /** How long it takes to get up, in ticks. */
    int getUpTicks();

    /** The way from it to where its film is shot from, if it can only be looked at from one side. */
    default @Nullable Vec3 filmedFrom() {
        return null;
    }
}
