package com.killclaude.physics.rope;

import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What one end of a rope is tied to.
 *
 * @param body  the Sable body, or null for a fixed point
 * @param world where the knot is in the world right now
 */
public record RopeEnd(@Nullable UUID body, Vec3 world) {
    public static RopeEnd at(Vec3 world) {
        return new RopeEnd(null, world);
    }

    public static RopeEnd on(UUID body, Vec3 world) {
        return new RopeEnd(body, world);
    }
}
