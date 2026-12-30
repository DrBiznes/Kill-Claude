package com.killclaude.physics;

import com.killclaude.rooms.block.RoomBlocks;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Keeps things from under a platform that goes straight up and down (ROOM_KIT §5a). A crate pushed into the hole a lift has
 * left, or under it while it is up, is what the lift comes down on: it stays a block too high, and the puzzle is stuck.
 *
 * <p>A platform is a body like any other and bumps into blocks, so nothing can stand where it passes. Instead the space under it
 * is filled with {@link RoomBlocks#PLATFORM_GUARD} from the floor up to just below it, a block more as it rises and a block
 * less ahead of it as it comes down. The platform never meets one; everything else does. For the moment in which the lowest
 * cell is open and the deck is already over it, loose bodies in there are pushed out sideways.
 *
 * <p>Goes by where the body is, not by its path, so a lift that waits for a lever or for crates is guarded the same. Nothing is
 * saved. Server thread only.
 */
public final class PlatformGuard {
    private PlatformGuard() {}

    /** How far under the deck the guard ends: this while it rises or rests, and three ticks of its way more as it comes down. */
    private static final double CLEAR = 0.3, AHEAD = 0.15;
    /** Blocks per second for what is swept out from under a deck. */
    private static final double SWEEP = 4.0;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /**
     * One column of blocks under a platform.
     *
     * @param base the height of the platform's lowest block here, where it was assembled
     * @param from the lowest cell that is guarded
     * @param low  the lowest cell the platform itself ever fills: what is below is guarded always
     * @param to   the highest cell that is guarded, when the platform is at the top
     */
    public record Column(int x, int z, int base, int from, int low, int to) {}

    /**
     * The columns to guard under a platform, or none where it hangs free: with two cells or more open under its lowest stop
     * nothing that lies there can reach it.
     *
     * @param bases the platform's lowest block in every column, where it is assembled
     * @param low   the least its path lifts it, in blocks
     * @param high  the most
     * @param open  whether a cell has nothing in it to bump into
     */
    public static List<Column> columns(Collection<BlockPos> bases, double low, double high, Predicate<BlockPos> open) {
        List<Column> out = new ArrayList<>();
        for (BlockPos base : bases) {
            int lowest = base.getY() + (int) Math.floor(low + 1.0e-3), to = (int) Math.floor(base.getY() + high - 1 - CLEAR);
            if (!open.test(base.atY(lowest - 1))) {
                if (to >= lowest) out.add(new Column(base.getX(), base.getZ(), base.getY(), lowest, lowest, to));
            } else if (!open.test(base.atY(lowest - 2))) {
                // A slot one block high, just right for a crate.
                out.add(new Column(base.getX(), base.getZ(), base.getY(), lowest - 1, lowest, Math.max(to, lowest - 1)));
            }
        }
        return out;
    }

    private static final class Guard {
        final List<Column> columns;
        /** The highest guard block standing in each column. */
        final int[] upTo;
        final Vec3 home;
        final AABB plan;
        /** What is being pushed out from under it, and which way, until the next tick. */
        final Map<UUID, Vec3> swept = new HashMap<>();
        double last;

        Guard(List<Column> columns, Vec3 home) {
            this.columns = columns;
            this.home = home;
            this.upTo = new int[columns.size()];
            double x0 = 1e9, z0 = 1e9, x1 = -1e9, z1 = -1e9;
            for (int i = 0; i < upTo.length; i++) {
                Column c = columns.get(i);
                upTo[i] = c.from() - 1;
                x0 = Math.min(x0, c.x());
                z0 = Math.min(z0, c.z());
                x1 = Math.max(x1, c.x() + 1);
                z1 = Math.max(z1, c.z() + 1);
            }
            this.plan = new AABB(x0, 0, z0, x1, 0, z1);
        }
    }

    private static final Map<ResourceKey<Level>, Map<UUID, Guard>> GUARDS = new HashMap<>();

    public static void register(IEventBus gameBus) {
        gameBus.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) tick(level);
        });
        gameBus.addListener((ServerStoppedEvent event) -> GUARDS.clear());
        // Before every substep, as the mover does, so that whoever pushes the other way loses.
        SableBridge.onPrePhysicsTick((level, seconds) -> {
            Map<UUID, Guard> guards = GUARDS.get(level.dimension());
            if (guards == null) return;
            for (Guard guard : guards.values()) guard.swept.forEach((body, way) -> SableBridge.steer(level, body, way, 1.0, false, 0.3));
        });
    }

    /**
     * Guards these columns under a body from now on. Call it right after the body is assembled, before it has moved.
     * Ends by itself when the body is gone.
     */
    public static void watch(ServerLevel level, UUID body, List<Column> columns) {
        forget(level, body);
        Vec3 home = SableBridge.position(level, body);
        if (home == null || columns.isEmpty()) return;
        // What a server that stopped in the middle of a run left standing is in the platform's way.
        for (Column c : columns) for (int y = c.from(); y <= c.to(); y++) clear(level, new BlockPos(c.x(), y, c.z()));
        GUARDS.computeIfAbsent(level.dimension(), key -> new LinkedHashMap<>()).put(body, new Guard(columns, home));
    }

    /**
     * The same for a flat deck that was assembled from this box of the world, reading what is under it from the world.
     *
     * @param low,high the least and the most its path lifts it
     */
    public static void watch(ServerLevel level, UUID body, BlockPos from, BlockPos to, double low, double high) {
        List<BlockPos> bases = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(from.getX(), from.getY(), from.getZ(), to.getX(), from.getY(), to.getZ())) bases.add(p.immutable());
        watch(level, body, columns(bases, low, high, p -> {
            BlockState state = level.getBlockState(p);
            return state.is(RoomBlocks.PLATFORM_GUARD.get()) || state.getCollisionShape(level, p).isEmpty();
        }));
    }

    /** Takes a body's guard away at once. Before its blocks are put back in the world. */
    public static void forget(ServerLevel level, UUID body) {
        Map<UUID, Guard> guards = GUARDS.get(level.dimension());
        Guard guard = guards == null ? null : guards.remove(body);
        if (guard != null) clear(level, guard);
    }

    /** How many guard blocks stand under a body now. */
    public static int standing(ServerLevel level, UUID body) {
        Map<UUID, Guard> guards = GUARDS.get(level.dimension());
        Guard guard = guards == null ? null : guards.get(body);
        int count = 0;
        if (guard != null) for (int i = 0; i < guard.upTo.length; i++) count += guard.upTo[i] - guard.columns.get(i).from() + 1;
        return count;
    }

    private static void clear(ServerLevel level, Guard guard) {
        for (int i = 0; i < guard.upTo.length; i++) {
            Column c = guard.columns.get(i);
            for (int y = c.from(); y <= guard.upTo[i]; y++) clear(level, new BlockPos(c.x(), y, c.z()));
        }
    }

    private static void clear(ServerLevel level, BlockPos at) {
        if (level.getBlockState(at).is(RoomBlocks.PLATFORM_GUARD.get())) level.setBlock(at, Blocks.AIR.defaultBlockState(), FLAGS);
    }

    private static void tick(ServerLevel level) {
        Map<UUID, Guard> guards = GUARDS.get(level.dimension());
        if (guards == null || guards.isEmpty()) return;
        List<SableBridge.Body> loose = null;
        for (Iterator<Map.Entry<UUID, Guard>> it = guards.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Guard> entry = it.next();
            Guard guard = entry.getValue();
            Vec3 at = SableBridge.position(level, entry.getKey());
            if (at == null) {
                clear(level, guard);
                it.remove();
                continue;
            }
            double lifted = at.y - guard.home.y, speed = (lifted - guard.last) * 20;
            guard.last = lifted;
            guard.swept.clear();
            double clear = CLEAR + (speed < 0 ? -speed * AHEAD : 0);
            // Down first: the deck is on its way there.
            boolean rising = false;
            int lowestOpen = Integer.MAX_VALUE;
            for (int i = 0; i < guard.upTo.length; i++) {
                Column c = guard.columns.get(i);
                int want = Math.clamp((int) Math.floor(c.base() + lifted - 1 - clear), c.low() - 1, c.to());
                for (; guard.upTo[i] > want; guard.upTo[i]--) clear(level, new BlockPos(c.x(), guard.upTo[i], c.z()));
                rising |= guard.upTo[i] < want;
                lowestOpen = Math.min(lowestOpen, guard.upTo[i] + 1);
            }
            Column first = guard.columns.get(0);
            double under = first.base() + lifted;
            int open = lowestOpen;
            if (!rising && under - lowestOpen < 0.2) continue;
            if (loose == null) loose = SableBridge.bodies(level);
            UUID self = entry.getKey();
            List<SableBridge.Body> near = loose.stream().filter(b -> !b.id().equals(self) && !b.pinned() && !KinematicMover.isPlatform(level, b.id())
                    && b.box().intersects(guard.plan.minX, open, guard.plan.minZ, guard.plan.maxX, under + 1, guard.plan.maxZ)).toList();
            if (under - lowestOpen >= 0.2) sweep(level, guard, near, lowestOpen, under);
            // A cell with a body in it stays open: no block is ever put into one.
            if (rising) raise(level, guard, near, lifted - clear);
        }
    }

    /** Puts the blocks that are due, from the bottom up. A cell with something in it waits, and so does what is over it. */
    private static void raise(ServerLevel level, Guard guard, List<SableBridge.Body> near, double lifted) {
        for (int i = 0; i < guard.upTo.length; i++) {
            Column c = guard.columns.get(i);
            int want = Math.clamp((int) Math.floor(c.base() + lifted - 1), c.low() - 1, c.to());
            while (guard.upTo[i] < want) {
                BlockPos at = new BlockPos(c.x(), guard.upTo[i] + 1, c.z());
                AABB cell = new AABB(at).deflate(0.05);
                BlockState there = level.getBlockState(at);
                if (!there.isAir() && !there.is(RoomBlocks.PLATFORM_GUARD.get())) break;
                if (near.stream().anyMatch(b -> b.box().intersects(cell))) break;
                if (!level.getEntities((Entity) null, cell, e -> e instanceof LivingEntity && !e.isSpectator()).isEmpty()) break;
                level.setBlock(at, RoomBlocks.PLATFORM_GUARD.get().defaultBlockState(), FLAGS);
                guard.upTo[i]++;
            }
        }
    }

    /** Pushes loose bodies that are under the deck, over cells that are still open, out by the nearest side that is free. */
    private static void sweep(ServerLevel level, Guard guard, List<SableBridge.Body> near, double from, double to) {
        AABB under = new AABB(guard.plan.minX, from, guard.plan.minZ, guard.plan.maxX, to - 0.05, guard.plan.maxZ);
        for (SableBridge.Body body : near) {
            AABB box = body.box();
            if (!box.intersects(under)) continue;
            Direction out = null;
            double least = Double.MAX_VALUE;
            for (Direction way : Direction.Plane.HORIZONTAL) {
                double far = switch (way) {
                    case EAST -> guard.plan.maxX - box.minX;
                    case WEST -> box.maxX - guard.plan.minX;
                    case SOUTH -> guard.plan.maxZ - box.minZ;
                    default -> box.maxZ - guard.plan.minZ;
                };
                if (far >= least || !free(level, guard, body.position(), way)) continue;
                least = far;
                out = way;
            }
            if (out != null) guard.swept.put(body.id(), new Vec3(out.getStepX() * SWEEP, 0, out.getStepZ() * SWEEP));
        }
    }

    /** Whether there is room for a block just outside the platform's plan on that side, at the height of this point. */
    private static boolean free(ServerLevel level, Guard guard, Vec3 at, Direction way) {
        double x = way == Direction.EAST ? guard.plan.maxX + 0.5 : way == Direction.WEST ? guard.plan.minX - 0.5 : Math.clamp(at.x, guard.plan.minX + 0.5, guard.plan.maxX - 0.5);
        double z = way == Direction.SOUTH ? guard.plan.maxZ + 0.5 : way == Direction.NORTH ? guard.plan.minZ - 0.5 : Math.clamp(at.z, guard.plan.minZ + 0.5, guard.plan.maxZ - 0.5);
        BlockPos out = BlockPos.containing(x, at.y, z);
        return level.getBlockState(out).getCollisionShape(level, out).isEmpty();
    }
}
