package com.killclaude.physics;

import com.killclaude.KillClaude;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.ryanhcode.sable.api.physics.constraint.RotaryConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

/**
 * The only class that imports {@code dev.ryanhcode.sable.*} (thin-wrapper rule, TECH §5b). Bodies are
 * Sable sub-levels; callers hold them by UUID. Server thread only.
 */
public final class SableBridge {
    private SableBridge() {}

    /**
     * Turns the non-air blocks in a box into one loose body. The blocks leave the world.
     *
     * @param anchor a block inside the box; it becomes the centre of the body's own block grid
     * @param name   optional label, used by {@link #removeNamed}
     * @return the body id, or null if the box held no blocks
     */
    public static @Nullable UUID assemble(ServerLevel level, BlockPos from, BlockPos to, BlockPos anchor, @Nullable String name) {
        ServerSubLevel body = assembleBody(level, from, to, anchor, name);
        return body == null ? null : body.getUniqueId();
    }

    /**
     * Like {@link #assemble}, then pins the body to the world with a hinge through the centre of
     * {@code pivot} (a block of the body), free to turn around {@code axis}.
     */
    public static @Nullable UUID assembleHinged(ServerLevel level, BlockPos from, BlockPos to, BlockPos pivot, Vec3 axis, @Nullable String name) {
        ServerSubLevel body = assembleBody(level, from, to, pivot, name);
        if (body == null) return null;
        try {
            // The pivot block was the assembly anchor, so it now sits on the body's centre block.
            BlockPos local = body.getPlot().getCenterBlock();
            Vector3d onBody = new Vector3d(local.getX() + 0.5, local.getY() + 0.5, local.getZ() + 0.5);
            Vector3d inWorld = new Vector3d(pivot.getX() + 0.5, pivot.getY() + 0.5, pivot.getZ() + 0.5);
            Vector3d normal = new Vector3d(axis.x, axis.y, axis.z).normalize();
            PhysicsConstraintHandle hinge = container(level).physicsSystem().getPipeline()
                    .addConstraint(body, null, new RotaryConstraintConfiguration(onBody, inWorld, normal, new Vector3d(normal)));
            if (hinge == null) KillClaude.LOGGER.warn("Sable returned no hinge for body {}", body.getUniqueId());
        } catch (RuntimeException e) {
            KillClaude.LOGGER.warn("Could not hinge body {}; leaving it loose", body.getUniqueId(), e);
        }
        return body.getUniqueId();
    }

    private static @Nullable ServerSubLevel assembleBody(ServerLevel level, BlockPos from, BlockPos to, BlockPos anchor, @Nullable String name) {
        BoundingBox box = BoundingBox.fromCorners(from, to);
        List<BlockPos> blocks = BlockPos.betweenClosedStream(box).map(BlockPos::immutable)
                .filter(pos -> !level.getBlockState(pos).isAir()).toList();
        if (blocks.isEmpty()) return null;
        // One block of margin, as Sable's own area assembly does: entities resting on the blocks ride along.
        BoundingBox3i bounds = new BoundingBox3i(box);
        bounds.set(bounds.minX - 1, bounds.minY - 1, bounds.minZ - 1, bounds.maxX + 1, bounds.maxY + 1, bounds.maxZ + 1);
        ServerSubLevel body = SubLevelAssemblyHelper.assembleBlocks(level, anchor, blocks, bounds);
        if (name != null) body.setName(name);
        return body;
    }

    /** Removes every body in the level. */
    public static int removeAll(ServerLevel level) {
        return remove(level, body -> true);
    }

    /** Removes the bodies carrying this label. */
    public static int removeNamed(ServerLevel level, String name) {
        return remove(level, body -> name.equals(body.getName()));
    }

    private static int remove(ServerLevel level, Predicate<SubLevel> filter) {
        ServerSubLevelContainer container = container(level);
        if (container == null) return 0;
        List<ServerSubLevel> doomed = new ArrayList<>();
        for (ServerSubLevel body : container.getAllSubLevels()) {
            if (!body.isRemoved() && filter.test(body)) doomed.add(body);
        }
        for (ServerSubLevel body : doomed) container.removeSubLevel(body, SubLevelRemovalReason.REMOVED);
        return doomed.size();
    }

    public static int count(ServerLevel level) {
        ServerSubLevelContainer container = container(level);
        return container == null ? 0 : container.getAllSubLevels().size();
    }

    /** World position of a body's centre, or null if it is gone. */
    public static @Nullable Vec3 position(ServerLevel level, UUID id) {
        ServerSubLevelContainer container = container(level);
        SubLevel body = container == null ? null : container.getSubLevel(id);
        if (body == null || body.isRemoved()) return null;
        var pos = body.logicalPose().position();
        return new Vec3(pos.x(), pos.y(), pos.z());
    }

    /** One line per body (label, position, speed), for dev output. */
    public static List<String> describe(ServerLevel level) {
        List<String> lines = new ArrayList<>();
        ServerSubLevelContainer container = container(level);
        if (container == null) return lines;
        for (ServerSubLevel body : container.getAllSubLevels()) {
            if (body.isRemoved()) continue;
            var pos = body.logicalPose().position();
            RigidBodyHandle handle = RigidBodyHandle.of(body);
            double speed = handle != null && handle.isValid() ? handle.getLinearVelocity(new Vector3d()).length() : 0.0;
            lines.add(String.format(java.util.Locale.ROOT, "%s at %.2f %.2f %.2f, speed %.2f",
                    body.getName() == null ? "body" : body.getName(), pos.x(), pos.y(), pos.z(), speed));
        }
        return lines;
    }

    /** Adds velocity to every body in the level (blocks per second, radians per second). */
    public static int addVelocityToAll(ServerLevel level, Vec3 linear, Vec3 angular) {
        ServerSubLevelContainer container = container(level);
        if (container == null) return 0;
        int moved = 0;
        for (ServerSubLevel body : container.getAllSubLevels()) {
            RigidBodyHandle handle = body.isRemoved() ? null : RigidBodyHandle.of(body);
            if (handle == null || !handle.isValid()) continue;
            handle.addLinearAndAngularVelocity(new Vector3d(linear.x, linear.y, linear.z), new Vector3d(angular.x, angular.y, angular.z));
            moved++;
        }
        return moved;
    }

    private static @Nullable ServerSubLevelContainer container(ServerLevel level) {
        return SubLevelContainer.getContainer(level);
    }
}
