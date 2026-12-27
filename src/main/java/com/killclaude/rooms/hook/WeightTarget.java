package com.killclaude.rooms.hook;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A boss that something heavy can fall on ({@link Weights}). */
public interface WeightTarget {
    /** @param by who brought it down */
    void onWeight(Vec3 at, @Nullable ServerPlayer by);
}
