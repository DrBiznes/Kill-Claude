package com.killclaude.combat.keg;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** An enemy that a keg does something special to. Told before it takes the damage. */
public interface KegTarget {
    void onKeg(Vec3 at, @Nullable ServerPlayer by);

    /** A keg that is hit roughly its way flies all the way to it, not just as far as any keg does. */
    default boolean drawsKegs() {
        return false;
    }
}
