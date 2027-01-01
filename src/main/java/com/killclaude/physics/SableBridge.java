package com.killclaude.physics;

import com.killclaude.KillClaude;
import com.killclaude.mixin.SableSectionsAccess;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.LivingEntityMovementExtension;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.block.BlockSubLevelCollisionShape;
import dev.ryanhcode.sable.api.block.BlockWithSubLevelCollisionCallback;
import dev.ryanhcode.sable.api.physics.collider.SableCollisionContext;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.ryanhcode.sable.api.physics.constraint.RotaryConstraintConfiguration;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.api.physics.mass.MassTracker;
import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle;
import dev.ryanhcode.sable.api.physics.object.rope.RopePhysicsObject;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.neoforge.event.ForgeSablePostPhysicsTickEvent;
import dev.ryanhcode.sable.neoforge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.physics.chunk.VoxelNeighborhoodState;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.physics.impl.rapier.Rapier3D;
import dev.ryanhcode.sable.physics.impl.rapier.RapierPhysicsPipeline;
import dev.ryanhcode.sable.physics.impl.rapier.collider.RapierVoxelColliderData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import dev.ryanhcode.sable.util.LevelAccelerator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * The only class that imports {@code dev.ryanhcode.sable.*} (thin-wrapper rule, TECH §5b). Bodies are
 * Sable sub-levels; callers hold them by UUID. Server thread only.
 */
public final class SableBridge {
    private SableBridge() {}

    /** Bodies that hold down no plate, and bodies that hurt nobody just now: the Delivery Subagent's vending machine. Memory only. */
    private static final java.util.Set<UUID> PRESS_NOTHING = new java.util.HashSet<>(), HARMLESS = new java.util.HashSet<>();

    public static void pressNothing(UUID id, boolean so) {
        if (so) PRESS_NOTHING.add(id);
        else PRESS_NOTHING.remove(id);
    }

    public static boolean pressesNothing(UUID id) {
        return PRESS_NOTHING.contains(id);
    }

    public static void harmless(UUID id, boolean so) {
        if (so) HARMLESS.add(id);
        else HARMLESS.remove(id);
    }

    public static boolean harmless(UUID id) {
        return HARMLESS.contains(id);
    }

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
     * The same with exactly these blocks, whatever else stands between them.
     *
     * @param anchor one of them
     */
    public static @Nullable UUID assemble(ServerLevel level, Collection<BlockPos> blocks, BlockPos anchor, @Nullable String name) {
        if (blocks.isEmpty()) return null;
        return assembleBody(level, BoundingBox.encapsulatingPositions(blocks).orElseThrow(), List.copyOf(blocks), anchor, name).getUniqueId();
    }

    /**
     * Like {@link #assemble}, then pins the body to the world with a hinge through the centre of
     * {@code pivot} (a block of the body), free to turn around {@code axis}.
     */
    public static @Nullable UUID assembleHinged(ServerLevel level, BlockPos from, BlockPos to, BlockPos pivot, Vec3 axis, @Nullable String name) {
        return assembleHinged(level, from, to, pivot, Vec3.atCenterOf(pivot), Vec3.ZERO, axis, name);
    }

    /**
     * The same with the hinge through any point, such as the bottom edge a pillar tips over.
     *
     * @param anchor a block of the body, best the one nearest to {@code hinge}
     * @param shift  moves the body off where its blocks stood. A corner that turns against a block next to it jams the hinge:
     *               a twentieth of a block is enough
     */
    public static @Nullable UUID assembleHinged(ServerLevel level, BlockPos from, BlockPos to, BlockPos anchor, Vec3 hinge, Vec3 shift, Vec3 axis, @Nullable String name) {
        ServerSubLevel body = assembleBody(level, from, to, anchor, name);
        if (body == null) return null;
        try {
            // The anchor now sits on the body's centre block.
            BlockPos local = body.getPlot().getCenterBlock();
            Vector3d onBody = new Vector3d(local.getX() + hinge.x - anchor.getX(), local.getY() + hinge.y - anchor.getY(), local.getZ() + hinge.z - anchor.getZ());
            Vector3d inWorld = new Vector3d(hinge.x + shift.x, hinge.y + shift.y, hinge.z + shift.z);
            Vector3d normal = new Vector3d(axis.x, axis.y, axis.z).normalize();
            PhysicsConstraintHandle made = container(level).physicsSystem().getPipeline()
                    .addConstraint(body, null, new RotaryConstraintConfiguration(onBody, inWorld, normal, new Vector3d(normal)));
            if (made == null) KillClaude.LOGGER.warn("Sable returned no hinge for body {}", body.getUniqueId());
            else PINNED.add(body.getUniqueId());
        } catch (RuntimeException e) {
            KillClaude.LOGGER.warn("Could not hinge body {}; leaving it loose", body.getUniqueId(), e);
        }
        return body.getUniqueId();
    }

    private static @Nullable ServerSubLevel assembleBody(ServerLevel level, BlockPos from, BlockPos to, BlockPos anchor, @Nullable String name) {
        BoundingBox box = BoundingBox.fromCorners(from, to);
        List<BlockPos> blocks = BlockPos.betweenClosedStream(box).map(BlockPos::immutable)
                // The room bake's invisible lights are not part of anything (ROOM_KIT §5a).
                .filter(pos -> !level.getBlockState(pos).isAir() && !level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.LIGHT)).toList();
        blocks = withoutWhatGrowsBelow(level, box, blocks);
        return blocks.isEmpty() ? null : assembleBody(level, box, blocks, anchor, name);
    }

    private static ServerSubLevel assembleBody(ServerLevel level, BoundingBox box, List<BlockPos> blocks, BlockPos anchor, @Nullable String name) {
        // One block of margin, as Sable's own area assembly does: entities resting on the blocks ride along.
        BoundingBox3i bounds = new BoundingBox3i(box);
        bounds.set(bounds.minX - 1, bounds.minY - 1, bounds.minZ - 1, bounds.maxX + 1, bounds.maxY + 1, bounds.maxZ + 1);
        ServerSubLevel body = SubLevelAssemblyHelper.assembleBlocks(level, anchor, blocks, bounds);
        if (name != null) body.setName(name);
        return body;
    }

    /**
     * Flowers, grass and saplings in the bottom of the box that stand on the ground under it are not part of the body: they
     * stay. Taken along they have nothing under them, break, and leave their drops lying about (the carousel of layer 1 did).
     * What grows on a block of the body goes with it.
     */
    private static List<BlockPos> withoutWhatGrowsBelow(ServerLevel level, BoundingBox box, List<BlockPos> blocks) {
        java.util.Set<BlockPos> stays = new java.util.HashSet<>();
        for (BlockPos pos : blocks) {
            if (pos.getY() != box.minY() || !(level.getBlockState(pos).getBlock() instanceof net.minecraft.world.level.block.BushBlock)) continue;
            stays.add(pos);
            // The top half of a tall one.
            for (BlockPos up = pos.above(); box.isInside(up) && level.getBlockState(up).getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock; up = up.above()) stays.add(up);
        }
        return stays.isEmpty() ? blocks : blocks.stream().filter(pos -> !stays.contains(pos)).toList();
    }

    /** Removes every body in the level, ours or not. Prefer {@link PhysicsRegistry}, which removes only what an owner made. */
    public static int removeAll(ServerLevel level) {
        return remove(level, body -> true);
    }

    /** Removes the bodies carrying this label. */
    public static int removeNamed(ServerLevel level, String name) {
        return remove(level, body -> name.equals(body.getName()));
    }

    /** Removes the bodies whose label starts with {@code prefix}, except these. */
    public static int removeStrays(ServerLevel level, String prefix, Collection<UUID> keep) {
        return remove(level, body -> body.getName() != null && body.getName().startsWith(prefix) && !keep.contains(body.getUniqueId()));
    }

    /** Removes these bodies; ids that are already gone are skipped. */
    public static int remove(ServerLevel level, Collection<UUID> ids) {
        return ids.isEmpty() ? 0 : remove(level, body -> ids.contains(body.getUniqueId()));
    }

    /**
     * Removes every body whose centre is inside a box, whoever made it. For clearing a place whose
     * bodies may come from an earlier server run: Sable saves bodies with the world, {@link PhysicsRegistry} does not.
     */
    public static int removeInside(ServerLevel level, AABB box) {
        return removeInside(level, box, List.of());
    }

    /** The same, except for these. */
    public static int removeInside(ServerLevel level, AABB box, Collection<UUID> keep) {
        return remove(level, body -> {
            var pos = body.logicalPose().position();
            return box.contains(pos.x(), pos.y(), pos.z()) && !keep.contains(body.getUniqueId());
        });
    }

    private static int remove(ServerLevel level, Predicate<SubLevel> filter) {
        ServerSubLevelContainer container = container(level);
        if (container == null) return 0;
        List<ServerSubLevel> doomed = new ArrayList<>();
        for (ServerSubLevel body : container.getAllSubLevels()) {
            if (!body.isRemoved() && filter.test(body)) doomed.add(body);
        }
        for (ServerSubLevel body : doomed) {
            List<ChunkPos> chunks = body.getPlot().getLoadedChunks().stream().map(holder -> holder.getChunk().getPos()).toList();
            container.removeSubLevel(body, SubLevelRemovalReason.REMOVED);
            forget(container, chunks);
        }
        return doomed.size();
    }

    /**
     * Sable 2.0.6 clears away the colliders of a removed body a while later, and not at all if the next body has got its
     * place in the world by then. That one keeps what stood on the old one as invisible walls, and may get no colliders
     * of its own. So they go at once.
     */
    private static void forget(ServerSubLevelContainer container, List<ChunkPos> chunks) {
        SubLevelPhysicsSystem physics = container.physicsSystem();
        ((SableSectionsAccess) physics.getTicketManager()).killclaude$sections().keySet().removeIf(section -> {
            if (!chunks.contains(section.chunk())) return false;
            physics.getPipeline().handleChunkSectionRemoval(section.x(), section.y(), section.z());
            return true;
        });
    }

    public static int count(ServerLevel level) {
        ServerSubLevelContainer container = container(level);
        return container == null ? 0 : container.getAllSubLevels().size();
    }

    public static boolean exists(ServerLevel level, UUID id) {
        return body(level, id) != null;
    }

    /** World position of a body's centre of mass, or null if it is gone. */
    public static @Nullable Vec3 position(ServerLevel level, UUID id) {
        ServerSubLevel body = body(level, id);
        if (body == null) return null;
        var pos = body.logicalPose().position();
        return new Vec3(pos.x(), pos.y(), pos.z());
    }

    /** Velocity of a body's centre in blocks per second, or null if it is gone. */
    public static @Nullable Vec3 velocity(ServerLevel level, UUID id) {
        ServerSubLevel body = body(level, id);
        RigidBodyHandle handle = body == null ? null : RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) return null;
        Vector3d v = handle.getLinearVelocity(new Vector3d());
        return new Vec3(v.x, v.y, v.z);
    }

    /** How far a body has turned around the world Y axis, in radians (-pi..pi); 0 if it is gone. */
    public static double yaw(ServerLevel level, UUID id) {
        ServerSubLevel body = body(level, id);
        if (body == null) return 0.0;
        Vector3d forward = body.logicalPose().orientation().transform(new Vector3d(0, 0, 1));
        return Math.atan2(forward.x, forward.z);
    }

    /** Which way a body is turned, as a copy, or null if it is gone. */
    public static @Nullable Quaterniond turned(ServerLevel level, UUID id) {
        ServerSubLevel body = body(level, id);
        return body == null ? null : new Quaterniond(body.logicalPose().orientation());
    }

    /** Angle between a body's own up axis and the world up axis, in radians: 0 while it is level. */
    public static double tilt(ServerLevel level, UUID id) {
        ServerSubLevel body = body(level, id);
        if (body == null) return 0.0;
        Vector3d up = body.logicalPose().orientation().transform(new Vector3d(0, 1, 0));
        return Math.acos(Math.max(-1.0, Math.min(1.0, up.y)));
    }

    /**
     * Where a point fixed to a body is now.
     *
     * @param home  the body's {@link #position} right after assembly
     * @param point a world position at that same moment
     */
    public static @Nullable Vec3 carried(ServerLevel level, UUID id, Vec3 home, Vec3 point) {
        ServerSubLevel body = body(level, id);
        if (body == null) return null;
        Vector3d offset = body.logicalPose().orientation().transform(new Vector3d(point.x - home.x, point.y - home.y, point.z - home.z));
        var pos = body.logicalPose().position();
        return new Vec3(pos.x() + offset.x, pos.y() + offset.y, pos.z() + offset.z);
    }

    /** Mass of a body in Sable units (a normal full block is 1, planks 0.5, an iron block 2), or -1 if it is gone. */
    public static double mass(ServerLevel level, UUID id) {
        ServerSubLevel body = body(level, id);
        return body == null ? -1.0 : body.getMassTracker().getMass();
    }

    /**
     * Overrides a body's total mass, keeping its centre of mass and the shape of its inertia: every
     * block is scaled by the same factor. This is how a prop weighs the same in every skin
     * (ROOM_KIT §5a). The override lasts until Sable rebuilds the body's mass from its blocks, which
     * it does only when it recovers a body from a broken physics state or loads it from disk.
     *
     * @return false if the body is gone or has no mass to scale
     */
    public static boolean setMass(ServerLevel level, UUID id, double mass) {
        ServerSubLevel body = body(level, id);
        if (body == null || mass <= 0.0) return false;
        MassTracker tracker = body.getSelfMassTracker();
        double current = tracker.getMass();
        // The body's blocks live in the level, at the plot's own coordinates.
        BoundingBox3ic bounds = body.getPlot().getBoundingBox();
        double natural = 0.0;
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ())) {
            double blockMass = PhysicsBlockPropertyHelper.getMass(level, pos, level.getBlockState(pos));
            if (blockMass <= 0.0) continue;
            natural += blockMass;
            blocks.add(pos.immutable());
        }
        if (current <= 0.0 || natural <= 0.0) return false;
        double perUnit = (mass - current) / natural;
        for (BlockPos pos : blocks) {
            BlockState state = level.getBlockState(pos);
            double blockMass = PhysicsBlockPropertyHelper.getMass(level, pos, state);
            tracker.addBlockMass(level, state, pos, blockMass * perUnit, PhysicsBlockPropertyHelper.getInertia(level, pos, state));
        }
        body.updateMergedMassData(1.0f);
        container(level).physicsSystem().getPipeline().onStatsChanged(body);
        return true;
    }

    /**
     * A point as the world sees it. Raycasts that hit a body (vanilla {@code clip}, which Sable extends)
     * report the hit in the body's plot coordinates, millions of blocks away; this moves it back onto
     * the body where it sits now. Points not inside a plot come back unchanged. Safe on either side.
     */
    public static Vec3 toWorld(net.minecraft.world.level.Level level, Vec3 point) {
        return Sable.HELPER.projectOutOfSubLevel(level, point);
    }

    /**
     * The other way round: a point of the world as it is seen from a block, in the grid of the body that block belongs to. The same
     * point for a block of the world. Safe on either side; on the client smooth between ticks.
     */
    public static Vec3 seenFrom(net.minecraft.world.level.Level level, BlockPos block, Vec3 point, float partial) {
        SubLevel body = Sable.HELPER.getContaining(level, block);
        if (body == null || body.isRemoved()) return point;
        return (body instanceof ClientSubLevelAccess client ? client.renderPose(partial) : body.logicalPose()).transformPositionInverse(point);
    }

    /**
     * A point in the grid of the body a block belongs to, where the world shows it: between ticks too, on the client. The same point
     * for a block of the world.
     */
    public static Vec3 shownAt(net.minecraft.world.level.Level level, BlockPos block, Vec3 point, float partial) {
        SubLevel body = Sable.HELPER.getContaining(level, block);
        if (body == null || body.isRemoved()) return point;
        return (body instanceof ClientSubLevelAccess client ? client.renderPose(partial) : body.logicalPose()).transformPosition(point);
    }

    /** How the body a block belongs to is turned, as a copy: not at all for a block of the world. Safe on either side; on the client smooth between ticks. */
    public static Quaterniond turnedAt(net.minecraft.world.level.Level level, BlockPos block, float partial) {
        SubLevel body = Sable.HELPER.getContaining(level, block);
        if (body == null || body.isRemoved()) return new Quaterniond();
        return new Quaterniond((body instanceof ClientSubLevelAccess client ? client.renderPose(partial) : body.logicalPose()).orientation());
    }

    /** A direction at a plot point (a hit face's normal), turned with the body into world space. Unit length. */
    public static Vec3 toWorldDirection(net.minecraft.world.level.Level level, Vec3 point, Vec3 direction) {
        Vec3 turned = toWorld(level, point.add(direction)).subtract(toWorld(level, point));
        return turned.lengthSqr() < 1e-9 ? direction : turned.normalize();
    }

    /**
     * Vanilla {@code clip} for what stops a shot, but through the bodies that pass: the line goes on behind them. The hit is as {@code clip}
     * reports it, so its place needs {@link #toWorld}. Safe on either side.
     */
    public static net.minecraft.world.phys.BlockHitResult clip(net.minecraft.world.level.Level level, Vec3 from, Vec3 to, @Nullable Entity who, Predicate<UUID> through) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        way = length < 1e-6 ? way : way.scale(1 / length);
        Vec3 start = from;
        net.minecraft.world.phys.BlockHitResult hit = null;
        // A body is left behind in steps: a line that starts inside a block is stopped there at once.
        for (int i = 0; i < 40; i++) {
            hit = level.clip(new net.minecraft.world.level.ClipContext(start, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE,
                    who == null ? net.minecraft.world.phys.shapes.CollisionContext.empty() : net.minecraft.world.phys.shapes.CollisionContext.of(who)));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) return hit;
            UUID body = bodyAt(level, hit.getBlockPos());
            if (body == null || !through.test(body)) return hit;
            double gone = toWorld(level, hit.getLocation()).subtract(from).dot(way) + 0.3;
            if (gone >= length) break;
            start = from.add(way.scale(Math.max(gone, start.subtract(from).dot(way) + 0.3)));
        }
        return net.minecraft.world.phys.BlockHitResult.miss(to, net.minecraft.core.Direction.getNearest(way.x, way.y, way.z), BlockPos.containing(to));
    }

    /** The body that owns a block position a raycast reported (plot coordinates), or null for a world block. */
    public static @Nullable UUID bodyAt(net.minecraft.world.level.Level level, BlockPos pos) {
        SubLevel body = Sable.HELPER.getContaining(level, pos);
        return body == null || body.isRemoved() ? null : body.getUniqueId();
    }

    /** Every block position, in plot coordinates, of the bodies whose world box touches {@code near}, if it passes. Safe on either side. */
    public static List<BlockPos> blocksOfBodies(net.minecraft.world.level.Level level, AABB near, Predicate<BlockState> wanted) {
        List<BlockPos> out = new ArrayList<>();
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return out;
        for (SubLevel body : container.getAllSubLevels()) {
            var box = body.boundingBox();
            if (body.isRemoved() || !near.intersects(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) continue;
            BoundingBox3ic blocks = body.getPlot().getBoundingBox();
            for (BlockPos pos : BlockPos.betweenClosed(blocks.minX(), blocks.minY(), blocks.minZ(), blocks.maxX(), blocks.maxY(), blocks.maxZ())) {
                if (wanted.test(level.getBlockState(pos))) out.add(pos.immutable());
            }
        }
        return out;
    }

    /** The body an entity is standing on or riding, or null. */
    public static @Nullable UUID bodyUnder(Entity entity) {
        SubLevel body = Sable.HELPER.getTrackingSubLevel(entity);
        return body == null || body.isRemoved() ? null : body.getUniqueId();
    }

    /**
     * For an entity that is put somewhere by hand: it no longer stands on any body and keeps none of one's speed. Sable only uses that speed up
     * while the entity moves by itself, so one that is held for a while would be thrown by it when it is let go.
     */
    public static void letGo(Entity entity) {
        if (entity instanceof EntityMovementExtension moved) moved.sable$setTrackingSubLevel(null);
        if (entity instanceof LivingEntityMovementExtension living) living.sable$getInheritedVelocity().zero();
    }

    /** The way up of the body an entity stands on, if it stands on this block of it, or null. Safe on either side. */
    public static @Nullable Vec3 floorUp(Entity entity, net.minecraft.world.level.block.Block floor) {
        SubLevel body = Sable.HELPER.getTrackingSubLevel(entity);
        if (body == null || body.isRemoved()) return null;
        Vec3 own = body.logicalPose().transformPositionInverse(entity.position());
        // The feet's middle may hang over an edge, and a slope lifts them off the block under it.
        for (double down : new double[] {0.3, 0.8}) {
            if (entity.level().getBlockState(BlockPos.containing(own.x, own.y - down, own.z)).is(floor)) return body.logicalPose().transformNormal(new Vec3(0, 1, 0));
        }
        return null;
    }

    /** Called before every physics substep (Sable runs several per game tick) with the substep length in seconds. */
    @FunctionalInterface
    public interface PhysicsTick {
        void tick(ServerLevel level, double seconds);
    }

    /** Registers a listener for Sable's pre-physics event. Call once, at mod setup. */
    public static void onPrePhysicsTick(PhysicsTick listener) {
        NeoForge.EVENT_BUS.addListener(ForgeSablePrePhysicsTickEvent.class,
                event -> listener.tick(event.getPhysicsSystem().getLevel(), event.getTimeStep()));
    }

    /** Registers a listener for Sable's post-physics event, after every substep. Call once, at mod setup. */
    public static void onPostPhysicsTick(PhysicsTick listener) {
        NeoForge.EVENT_BUS.addListener(ForgeSablePostPhysicsTickEvent.class,
                event -> listener.tick(event.getPhysicsSystem().getLevel(), event.getTimeStep()));
    }

    /** How much smaller {@link #slim} makes a platform on each side, in blocks. More than this saves no more. */
    public static final double SLIM = 0.0625;

    /**
     * Makes a body a hair smaller at its sides and below, for the physics only: players, mobs and the eye still get its full
     * blocks, and what lies on it lies where it did. A platform fits its hole or its dock exactly, and Sable works out every
     * touching pair of blocks, several times a tick, for as long as it rests there: 80 times the cost of one that hangs
     * free, against 15 times when it is slim. A knock against the level is also three sounds and some dust for each pair.
     */
    public static void slim(ServerLevel level, UUID id) {
        ServerSubLevel body = body(level, id);
        if (body == null || !(container(level).physicsSystem().getPipeline() instanceof RapierPhysicsPipeline)) return;
        long scene = Rapier3D.getSceneHandle(level);
        BoundingBox3ic b = body.getPlot().getBoundingBox();
        LevelAccelerator around = new LevelAccelerator(level);
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        for (BlockPos at : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) {
            BlockState state = level.getBlockState(at);
            if (state.isAir() || VoxelNeighborhoodState.isLiquid(state)) continue;
            int open = 0;
            for (Direction side : Direction.values()) {
                if (side != Direction.UP && level.getBlockState(next.setWithOffset(at, side)).isAir()) open |= 1 << side.ordinal();
            }
            if (open == 0) continue;
            BlockPos where = at.immutable();
            int sides = open;
            int collider = SLIMMED.computeIfAbsent(new Slimmed(state, open), key -> slimCollider(level, where, state, sides));
            if (collider < 0) continue;
            // The same packing as RapierPhysicsPipeline.packBlockState.
            Rapier3D.changeBlock(scene, at.getX(), at.getY(), at.getZ(), VoxelNeighborhoodState.getState(around, where, null).byteRepresentation() | collider + 1 << 16);
        }
    }

    /** A block with these sides open, as bits by {@link Direction#ordinal}. */
    private record Slimmed(BlockState state, int open) {}

    /** Sable's colliders are never freed and belong to no level, so each is made once. */
    private static final java.util.Map<Slimmed, Integer> SLIMMED = new java.util.HashMap<>();

    /** The collider Sable would make for this block, cut back at its open sides, or -1 if the block has none. */
    private static int slimCollider(ServerLevel level, BlockPos at, BlockState state, int open) {
        VoxelShape shape = state.getBlock() instanceof BlockSubLevelCollisionShape own ? own.getSubLevelCollisionShape(level, state)
                : state.getCollisionShape(level, at, SableCollisionContext.get());
        if (shape.isEmpty()) return -1;
        double x0 = cut(open, Direction.WEST), x1 = 1 - cut(open, Direction.EAST), z0 = cut(open, Direction.NORTH), z1 = 1 - cut(open, Direction.SOUTH), y0 = cut(open, Direction.DOWN);
        RapierVoxelColliderData made = Rapier3D.createVoxelColliderEntry(PhysicsBlockPropertyHelper.getFriction(state), PhysicsBlockPropertyHelper.getVolume(state),
                PhysicsBlockPropertyHelper.getRestitution(state), false, BlockWithSubLevelCollisionCallback.sable$getCallback(state));
        for (AABB box : shape.toAabbs()) {
            Vector3d min = new Vector3d(Math.max(box.minX, x0), Math.max(box.minY, y0), Math.max(box.minZ, z0));
            Vector3d max = new Vector3d(Math.min(box.maxX, x1), Math.min(box.maxY, 1), Math.min(box.maxZ, z1));
            if (min.x < max.x && min.y < max.y && min.z < max.z) made.addBox(min, max);
        }
        return made.handle();
    }

    private static double cut(int open, Direction side) {
        return (open & 1 << side.ordinal()) == 0 ? 0 : SLIM;
    }

    /**
     * Steers a body so that it is at {@code target}, turned {@code targetYaw} around Y and with its z+ end
     * raised by {@code targetPitch} and its x+ side by {@code targetRoll}, when the coming substep ends. Sable has no kinematic bodies for world-space platforms (its
     * {@code KinematicContraption} is a collider carried inside another body), so a platform is a
     * normal body whose velocity we replace every substep: it still carries riders and loose bodies
     * by contact, and nothing that lands on it can push it off its path for longer than a substep.
     *
     * @param own      the point of the body's own grid that goes to {@code target}, or null for its centre of mass
     * @param seconds  length of the coming substep
     * @param maxSpeed cap on the speed used to catch up, blocks per second
     * @param maxSpin  cap on the turn rate used to catch up, radians per second
     * @return false if the body is gone
     */
    public static boolean drive(ServerLevel level, UUID id, @Nullable Vec3 own, Vec3 target, double targetYaw, double targetPitch, double targetRoll, double seconds,
            double maxSpeed, double maxSpin) {
        return drive(level, id, own, target, new Quaterniond().rotateY(targetYaw).rotateX(-targetPitch).rotateZ(targetRoll), seconds, maxSpeed, maxSpin);
    }

    /** The same with the body turned any way at all. */
    public static boolean drive(ServerLevel level, UUID id, @Nullable Vec3 own, Vec3 target, Quaterniond goal, double seconds, double maxSpeed, double maxSpin) {
        ServerSubLevel body = body(level, id);
        RigidBodyHandle handle = body == null ? null : RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) return false;
        var pose = body.logicalPose();

        Vector3d linear = new Vector3d(target.x, target.y, target.z);
        if (own != null) linear.add(goal.transform(new Vector3d(pose.rotationPoint()).sub(own.x, own.y, own.z)));
        linear.sub(pose.position()).div(seconds);
        if (linear.length() > maxSpeed) linear.normalize(maxSpeed);
        // The solver adds gravity to the velocity before it moves the body: take it out first.
        linear.fma(-seconds, DimensionPhysicsData.getGravity(level));

        // World-space rotation that takes the current orientation to the goal, as axis * angle.
        Quaterniond turn = new Quaterniond(goal).mul(pose.orientation().conjugate(new Quaterniond()));
        if (turn.w < 0.0) turn.set(-turn.x, -turn.y, -turn.z, -turn.w);
        Vector3d angular = new Vector3d(turn.x, turn.y, turn.z);
        double sin = angular.length();
        if (sin > 1.0e-9) {
            double angle = 2.0 * Math.atan2(sin, turn.w);
            angular.mul(Math.min(angle / seconds, maxSpin) / sin);
        } else {
            angular.zero();
        }

        handle.addLinearAndAngularVelocity(linear.sub(handle.getLinearVelocity(new Vector3d())),
                angular.sub(handle.getAngularVelocity(new Vector3d())));
        return true;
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
            lines.add(String.format(java.util.Locale.ROOT, "%s at %.2f %.2f %.2f, speed %.2f, mass %.1f",
                    body.getName() == null ? "body" : body.getName(), pos.x(), pos.y(), pos.z(), speed, body.getMassTracker().getMass()));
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

    /** Adds velocity to one body (blocks per second). */
    public static boolean addVelocity(ServerLevel level, UUID id, Vec3 linear) {
        ServerSubLevel body = body(level, id);
        RigidBodyHandle handle = body == null ? null : RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) return false;
        handle.addLinearAndAngularVelocity(new Vector3d(linear.x, linear.y, linear.z), new Vector3d());
        return true;
    }

    /** Pushes one body through its centre with an impulse (mass times blocks per second): heavier bodies gain less speed. */
    public static boolean applyImpulse(ServerLevel level, UUID id, Vec3 impulse) {
        ServerSubLevel body = body(level, id);
        RigidBodyHandle handle = body == null ? null : RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) return false;
        // Sable takes impulses in the body's own frame (its /sable physics impulse command converts the same way).
        handle.applyLinearImpulse(body.logicalPose().orientation().transformInverse(new Vector3d(impulse.x, impulse.y, impulse.z)));
        return true;
    }

    /** Pushes a body at a point of the world with an impulse, so that it turns as well unless that is its middle. {@link Push} is for gameplay. */
    public static boolean push(ServerLevel level, UUID id, Vec3 point, Vec3 impulse) {
        ServerSubLevel body = body(level, id);
        RigidBodyHandle handle = body == null ? null : RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) return false;
        var pose = body.logicalPose();
        // Both in the body's own frame, as for applyImpulse.
        handle.applyImpulseAtPoint(pose.transformPositionInverse(point), pose.transformNormalInverse(impulse));
        return true;
    }

    /** A point of the world in the body's own block grid, where its blocks stand upright. Null if it is gone. */
    public static @Nullable Vec3 toBody(ServerLevel level, UUID id, Vec3 point) {
        ServerSubLevel body = body(level, id);
        return body == null ? null : body.logicalPose().transformPositionInverse(point);
    }

    /** A direction in the body's own block grid, as it points in the world now. */
    public static Vec3 direction(ServerLevel level, UUID id, Vec3 own) {
        ServerSubLevel body = body(level, id);
        return body == null ? own : body.logicalPose().transformNormal(own);
    }

    /** The block a body was assembled around: for a body of one block, that block. Null if it is gone. */
    public static @Nullable BlockState block(ServerLevel level, UUID id) {
        ServerSubLevel body = body(level, id);
        return body == null ? null : level.getBlockState(body.getPlot().getCenterBlock());
    }

    public static Vec3 gravity(ServerLevel level) {
        var g = DimensionPhysicsData.getGravity(level);
        return new Vec3(g.x(), g.y(), g.z());
    }

    /** Puts a body somewhere else at once, turned that way, with nothing in between: {@code own}, a point of its grid, comes to {@code target}. */
    public static void place(ServerLevel level, UUID id, Vec3 own, Vec3 target, double yaw) {
        ServerSubLevel body = body(level, id);
        RigidBodyHandle handle = body == null ? null : RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) return;
        Quaterniond goal = new Quaterniond().rotateY(yaw);
        handle.teleport(goal.transform(new Vector3d(body.logicalPose().rotationPoint()).sub(own.x, own.y, own.z)).add(target.x, target.y, target.z), goal);
    }

    /** Adds to a body's speed and replaces its spin (radians per second round a world axis). */
    public static void roll(ServerLevel level, UUID id, Vec3 more, Vec3 spin) {
        ServerSubLevel body = body(level, id);
        RigidBodyHandle handle = body == null ? null : RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) return;
        handle.addLinearAndAngularVelocity(new Vector3d(more.x, more.y, more.z), new Vector3d(spin.x, spin.y, spin.z).sub(handle.getAngularVelocity(new Vector3d())));
    }

    /** Brings a body's spin round one world axis nearer to {@code wanted} radians per second, by this share of what is missing. */
    public static void turn(ServerLevel level, UUID id, Vec3 axis, double wanted, double share) {
        ServerSubLevel body = body(level, id);
        RigidBodyHandle handle = body == null ? null : RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) return;
        Vector3d spin = handle.getAngularVelocity(new Vector3d()), round = new Vector3d(axis.x, axis.y, axis.z);
        handle.addLinearAndAngularVelocity(new Vector3d(), round.mul((wanted - spin.dot(round)) * share));
    }

    /** Brings a body's level spin (all of it but the turn round Y) nearer to {@code wanted}, by this share of what is missing. */
    public static void righten(ServerLevel level, UUID id, Vec3 wanted, double share) {
        ServerSubLevel body = body(level, id);
        RigidBodyHandle handle = body == null ? null : RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) return;
        Vector3d spin = handle.getAngularVelocity(new Vector3d());
        handle.addLinearAndAngularVelocity(new Vector3d(), new Vector3d((wanted.x - spin.x) * share, 0, (wanted.z - spin.z) * share));
    }

    /** The box around a body's blocks in its own block grid, or null if it is gone. */
    public static @Nullable AABB blocks(ServerLevel level, UUID id) {
        ServerSubLevel body = body(level, id);
        if (body == null) return null;
        BoundingBox3ic b = body.getPlot().getBoundingBox();
        return new AABB(b.minX(), b.minY(), b.minZ(), b.maxX() + 1, b.maxY() + 1, b.maxZ() + 1);
    }

    /** How fast the part of a body at this point of the world moves, blocks per second, or null if it is gone. */
    public static @Nullable Vec3 velocityAt(ServerLevel level, UUID id, Vec3 point) {
        ServerSubLevel body = body(level, id);
        RigidBodyHandle handle = body == null ? null : RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) return null;
        Vector3d arm = new Vector3d(point.x, point.y, point.z).sub(body.logicalPose().position());
        Vector3d v = handle.getAngularVelocity(new Vector3d()).cross(arm).add(handle.getLinearVelocity(new Vector3d()));
        return new Vec3(v.x, v.y, v.z);
    }

    /**
     * A body as gameplay code sees it, for one tick.
     *
     * @param box      world-space box around the body where it is now (loose for a tilted body)
     * @param position centre of mass
     * @param velocity blocks per second
     * @param pinned   held to the world by a hinge
     */
    public record Body(UUID id, AABB box, Vec3 position, Vec3 velocity, double mass, boolean pinned) {}

    /** Every live body in the level. */
    public static List<Body> bodies(ServerLevel level) {
        List<Body> out = new ArrayList<>();
        ServerSubLevelContainer container = container(level);
        if (container == null) return out;
        for (ServerSubLevel body : container.getAllSubLevels()) {
            Body info = body.isRemoved() ? null : info(body);
            if (info != null) out.add(info);
        }
        return out;
    }

    public static @Nullable Body info(ServerLevel level, @Nullable UUID id) {
        ServerSubLevel body = id == null ? null : body(level, id);
        return body == null ? null : info(body);
    }

    private static @Nullable Body info(ServerSubLevel body) {
        RigidBodyHandle handle = RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) return null;
        var box = body.boundingBox();
        var pos = body.logicalPose().position();
        Vector3d v = handle.getLinearVelocity(new Vector3d());
        return new Body(body.getUniqueId(), new AABB(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()),
                new Vec3(pos.x(), pos.y(), pos.z()), new Vec3(v.x, v.y, v.z), body.getMassTracker().getMass(), PINNED.contains(body.getUniqueId()));
    }

    /**
     * Pulls a body's velocity towards {@code wanted}: it gains {@code pull} of the difference (1 takes
     * it there at once). Used once per physics substep by a hold; several callers add up.
     *
     * @param lift false leaves the vertical speed alone: the body is dragged, not carried
     * @param calm share of the body's spin taken away, so a held thing does not tumble
     */
    public static boolean steer(ServerLevel level, UUID id, Vec3 wanted, double pull, boolean lift, double calm) {
        ServerSubLevel body = body(level, id);
        RigidBodyHandle handle = body == null ? null : RigidBodyHandle.of(body);
        if (handle == null || !handle.isValid()) return false;
        Vector3d change = new Vector3d(wanted.x, wanted.y, wanted.z).sub(handle.getLinearVelocity(new Vector3d())).mul(pull);
        if (!lift) change.y = 0.0;
        handle.addLinearAndAngularVelocity(change, handle.getAngularVelocity(new Vector3d()).mul(-calm));
        return true;
    }

    // ---- Ropes -------------------------------------------------------------------------------------------------

    /** A rope in the physics world: a string of balls a block apart, held at both ends. */
    public static final class Rope {
        private final RopePhysicsObject object;

        private Rope(RopePhysicsObject object) {
            this.object = object;
        }

        /** False once its chunks were unloaded or it was removed: it has to be made again. */
        public boolean alive() {
            return object.isActive();
        }
    }

    /**
     * Hangs a rope between two ends. It can't get longer than its points are apart, collides with bodies and blocks, and pulls
     * at a body it is tied to.
     *
     * @param points where it hangs at first, both ends included. Sable makes every piece one block long whatever the points say,
     *               except the first, which may be shorter
     * @param a      the body its first point is tied to, or null for the world
     * @param ownA   where on it: in that body's own block grid, or in the world
     */
    public static @Nullable Rope rope(ServerLevel level, List<Vec3> points, double radius, @Nullable UUID a, Vec3 ownA, @Nullable UUID b, Vec3 ownB) {
        ServerSubLevelContainer container = container(level);
        ServerSubLevel first = a == null ? null : body(level, a), last = b == null ? null : body(level, b);
        if (container == null || a != null && first == null || b != null && last == null) return null;
        RopePhysicsObject object = new RopePhysicsObject(points.stream().map(p -> new Vector3d(p.x, p.y, p.z)).toList(), radius);
        container.physicsSystem().addObject(object);
        if (!object.isActive()) return null;
        object.setAttachment(RopeHandle.AttachmentPoint.START, new Vector3d(ownA.x, ownA.y, ownA.z), first);
        object.setAttachment(RopeHandle.AttachmentPoint.END, new Vector3d(ownB.x, ownB.y, ownB.z), last);
        return new Rope(object);
    }

    public static void remove(ServerLevel level, Rope rope) {
        ServerSubLevelContainer container = container(level);
        if (container != null && rope.alive()) container.physicsSystem().removeObject(rope.object);
    }

    /** A point of a body's own block grid in the world, or null if there is no such body here. Safe on either side; on the client smooth between ticks. */
    public static @Nullable Vec3 onBody(net.minecraft.world.level.Level level, UUID id, Vec3 own, float partial) {
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        SubLevel body = container == null ? null : container.getSubLevel(id);
        if (body == null || body.isRemoved()) return null;
        return (body instanceof ClientSubLevelAccess client ? client.renderPose(partial) : body.logicalPose()).transformPosition(own);
    }

    /** The boxes of the bodies that touch {@code near} and are no bigger than {@code most} blocks. Safe on either side. */
    public static List<AABB> boxes(net.minecraft.world.level.Level level, AABB near, double most) {
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        if (container == null) return List.of();
        List<AABB> out = new ArrayList<>();
        for (SubLevel body : container.getAllSubLevels()) {
            var b = body.boundingBox();
            if (body.isRemoved() || !near.intersects(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) continue;
            AABB box = new AABB(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ());
            if (box.getXsize() <= most && box.getZsize() <= most) out.add(box);
        }
        return out;
    }

    /** Bodies hinged to the world. Memory only, like everything else about bodies; ids of removed bodies are harmless. */
    private static final java.util.Set<UUID> PINNED = new java.util.HashSet<>();

    private static @Nullable ServerSubLevel body(ServerLevel level, UUID id) {
        ServerSubLevelContainer container = container(level);
        SubLevel body = container == null ? null : container.getSubLevel(id);
        return body instanceof ServerSubLevel server && !server.isRemoved() ? server : null;
    }

    private static @Nullable ServerSubLevelContainer container(ServerLevel level) {
        return SubLevelContainer.getContainer(level);
    }
}
