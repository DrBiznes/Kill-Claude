package com.killclaude.physics;

import com.killclaude.rooms.block.RoomBlocks;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A floor plate catches a crate (docs/GAME_DESIGN.md §1b): a crate is as slippery as ice and would glide over it. One that comes
 * onto a plate is stopped there once, and a walking player does not nudge it for {@link PhysicsTuning#CATCH_TICKS}, so whoever
 * pushed it on has the time to stop behind it. After that it is loose like any other, and shots and throws move it at once.
 * Server thread only.
 */
public final class PlateCatch {
    private PlateCatch() {}

    private static final Map<UUID, Long> CAUGHT = new HashMap<>();

    static void clear() {
        CAUGHT.clear();
    }

    /**
     * Once per game tick for each plate.
     *
     * @param on     where a crate's middle counts as on the plate, in the world; its floor is the plate's
     * @param lying  the crates that were on it a tick ago, brought up to date here
     */
    public static void tick(ServerLevel level, AABB on, List<SableBridge.Body> bodies, Set<UUID> lying) {
        Set<UUID> now = new HashSet<>();
        for (SableBridge.Body body : bodies) {
            Vec3 at = body.position();
            if (at.x < on.minX || at.x > on.maxX || at.z < on.minZ || at.z > on.maxZ || Math.abs(body.box().minY - on.minY) > 0.4) continue;
            BlockState state = SableBridge.block(level, body.id());
            if (body.pinned() || state == null || !state.is(RoomBlocks.PUSH_CRATE.get()) || GrabController.isHeld(body.id())) continue;
            now.add(body.id());
            if (!lying.contains(body.id())) {
                SableBridge.steer(level, body.id(), Vec3.ZERO, 1.0, false, 1.0);
                CAUGHT.put(body.id(), level.getGameTime() + PhysicsTuning.CATCH_TICKS);
            }
        }
        lying.clear();
        lying.addAll(now);
    }

    /** Whether a plate has only just caught this body: a walking player leaves it be. */
    static boolean caught(ServerLevel level, UUID body) {
        Long until = CAUGHT.get(body);
        return until != null && level.getGameTime() < until;
    }
}
