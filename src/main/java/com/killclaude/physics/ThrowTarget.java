package com.killclaude.physics;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Somebody big who has one place that a thrown thing has to land in. Whoever looks at them throws there, not at their middle. */
public interface ThrowTarget {
    /** Where a throw goes for somebody who looks from {@code eye} to {@code end}, or null if they look past it. */
    @Nullable Vec3 thrownAt(Vec3 eye, Vec3 end);

    /** Where a throw goes that is aimed at any part of them. */
    Vec3 throwPoint();
}
