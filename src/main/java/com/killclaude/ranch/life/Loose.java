package com.killclaude.ranch.life;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.toys.Toys;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The loose bodies of the ranch: the ball, the swing and a few crates, eight at most. They hurt nobody, they go when the meadow closes, and one that
 * a crash has left in the world goes as soon as somebody comes back.
 */
final class Loose {
    private Loose() {}

    static final String OWNER = "ranch_life", BALL = OWNER + "/ball", SWING = OWNER + "/swing", CRATES = OWNER + "/crates";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** A body of this one block with its middle there, or null if there is no room for it at the moment. */
    static @Nullable UUID make(ServerLevel level, BlockState block, Vec3 middle, double mass, String owner) {
        BlockPos at = BlockPos.containing(middle);
        if (!level.isLoaded(at)) return null;
        // It is a block for a moment, and that must not take the place of another, not even of grass.
        for (int i = 0; i < 6 && !level.isEmptyBlock(at); i++) at = at.above();
        if (!level.isEmptyBlock(at)) return null;
        level.setBlock(at, block, FLAGS);
        UUID id = SableBridge.assemble(level, at, at, at, Toys.name(owner));
        if (id == null) return null;
        SableBridge.setMass(level, id, mass);
        put(level, id, middle, 0);
        return track(level, id, owner);
    }

    static UUID track(ServerLevel level, UUID id, String owner) {
        // The hub has an arena, so whatever flies about there would hurt.
        SableBridge.harmless(id, true);
        return PhysicsRegistry.track(level, owner, id);
    }

    /** There at once, upright and at rest. @param yaw in radians */
    static void put(ServerLevel level, UUID id, Vec3 middle, double yaw) {
        AABB own = SableBridge.blocks(level, id);
        if (own == null) return;
        SableBridge.place(level, id, own.getCenter(), middle, yaw);
        SableBridge.steer(level, id, Vec3.ZERO, 1, true, 1);
    }

    static void remove(ServerLevel level, @Nullable UUID id) {
        if (id == null) return;
        SableBridge.harmless(id, false);
        SableBridge.remove(level, List.of(id));
    }

    static void clear(ServerLevel level) {
        for (UUID id : PhysicsRegistry.bodies(level, OWNER)) SableBridge.harmless(id, false);
        PhysicsRegistry.remove(level, OWNER);
        tidy(level);
    }

    /** Whatever is left from before: bodies are saved with the world, and who made them is not. */
    static void tidy(ServerLevel level) {
        SableBridge.removeStrays(level, Toys.name(OWNER), Set.copyOf(PhysicsRegistry.bodies(level, OWNER)));
    }
}
