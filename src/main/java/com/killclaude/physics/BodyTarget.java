package com.killclaude.physics;

import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/** An entity that wants to know which body hit it, and not only how hard. */
public interface BodyTarget {
    /** A player's body hit it: thrown, pushed or swung. Before the damage. */
    void struckBy(UUID body, ServerPlayer by);
}
