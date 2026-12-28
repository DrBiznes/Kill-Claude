package com.killclaude.physics.rope;

import com.killclaude.physics.SableBridge;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Ropes that hold something, tied and cut during a run. Each is a real rope in Sable's world: slack while its ends are near each
 * other, and once it is tight it pulls whatever is tied to it. Between two fixed points it hangs like one built into a level.
 *
 * <p>They belong to an owner like bodies do, and {@link com.killclaude.physics.PhysicsRegistry#remove} cuts them with the bodies of
 * that owner. Memory only: a rope never outlives the server. Server thread only.
 */
public final class Ropes {
    private Ropes() {}

    /** The ball at each joint, for collisions. Next to nothing: with any thickness a light body gets wound up in its own rope and stays so. */
    private static final double RADIUS = 0.001;
    private static final double SHORTEST = 0.5;

    private static final class Tied {
        final ResourceKey<Level> level;
        final String owner;
        final @Nullable UUID bodyA, bodyB;
        /** On its body's own block grid, or in the world. */
        final Vec3 a, b;
        final double length;
        final RopeLook look;
        /** Only drawn: something else sees to it that the ends stay together. */
        boolean loose;
        SableBridge.@Nullable Rope rope;
        @Nullable RopeEntity seen;

        Tied(ResourceKey<Level> level, String owner, @Nullable UUID bodyA, Vec3 a, @Nullable UUID bodyB, Vec3 b, double length, RopeLook look) {
            this.level = level;
            this.owner = owner;
            this.bodyA = bodyA;
            this.a = a;
            this.bodyB = bodyB;
            this.b = b;
            this.length = length;
            this.look = look;
        }

        void drop(ServerLevel in) {
            if (rope != null) SableBridge.remove(in, rope);
            if (seen != null) seen.discard();
        }
    }

    private static final Map<UUID, Tied> ROPES = new LinkedHashMap<>();

    /**
     * Ties a rope between two ends. Bodies tied to each other should be of the same sort of weight: a chest behind a yacht is fine.
     *
     * @param length blocks of rope. Shorter than the ends are apart now, and it is made just long enough
     * @return its id, or null if a body it should be tied to is gone
     */
    public static @Nullable UUID tie(ServerLevel level, String owner, RopeEnd a, RopeEnd b, double length, RopeLook look) {
        return tie(level, owner, a, b, length, look, false);
    }

    /**
     * The same rope to look at, but it pulls nothing: for ends that code keeps together. A real one between a yacht at full speed and
     * what it drags jerks the deck from under its crew.
     */
    public static @Nullable UUID show(ServerLevel level, String owner, RopeEnd a, RopeEnd b, double length, RopeLook look) {
        return tie(level, owner, a, b, length, look, true);
    }

    private static @Nullable UUID tie(ServerLevel level, String owner, RopeEnd a, RopeEnd b, double length, RopeLook look, boolean loose) {
        Vec3 ownA = a.body() == null ? a.world() : SableBridge.toBody(level, a.body(), a.world());
        Vec3 ownB = b.body() == null ? b.world() : SableBridge.toBody(level, b.body(), b.world());
        if (ownA == null || ownB == null) return null;
        double enough = loose ? length : Math.max(SHORTEST, Math.max(length, a.world().distanceTo(b.world())));
        UUID id = UUID.randomUUID();
        Tied tied = new Tied(level.dimension(), owner, a.body(), ownA, b.body(), ownB, enough, look);
        tied.loose = loose;
        ROPES.put(id, tied);
        hold(level, tied, a.world(), b.world());
        return id;
    }

    public static boolean cut(ServerLevel level, UUID id) {
        Tied tied = ROPES.get(id);
        return tied != null && cut(level, one -> one == tied) == 1;
    }

    /** Cuts the ropes of an owner and of every owner under it. */
    public static int cut(ServerLevel level, String owner) {
        return cut(level, one -> one.owner.equals(owner) || one.owner.startsWith(owner + "/"));
    }

    private static int cut(ServerLevel level, Predicate<Tied> which) {
        int before = ROPES.size();
        ROPES.values().removeIf(one -> {
            if (one.level != level.dimension() || !which.test(one)) return false;
            one.drop(level);
            return true;
        });
        return before - ROPES.size();
    }

    public static boolean exists(UUID id) {
        return ROPES.containsKey(id);
    }

    static void clear() {
        ROPES.clear();
    }

    /** Between two fixed points there is nothing to pull, so Sable needn't know. */
    private static void hold(ServerLevel level, Tied tied, Vec3 a, Vec3 b) {
        if (tied.loose || tied.bodyA == null && tied.bodyB == null) return;
        // Every piece but the first is a block long.
        int pieces = Math.max(2, (int) Math.ceil(tied.length));
        double first = Math.max(0.1, tied.length - (pieces - 1));
        double sag = RopeCurve.sag(a, b, tied.length);
        List<Vec3> points = RopeCurve.points(a, b, sag, pieces, first / tied.length);
        // The slack must not start inside the ground, where it would be stuck, or in what it is tied to, which it would be wound
        // round: over it, then, and it falls.
        if (!free(level, points)) points = RopeCurve.points(a, b, -sag, pieces, first / tied.length);
        tied.rope = SableBridge.rope(level, points, RADIUS, tied.bodyA, tied.a, tied.bodyB, tied.b);
    }

    private static boolean free(ServerLevel level, List<Vec3> points) {
        AABB all = new AABB(points.getFirst(), points.getLast());
        for (Vec3 at : points) all = all.minmax(new AABB(at, at));
        List<AABB> bodies = SableBridge.boxes(level, all, 64);
        for (Vec3 at : points.subList(1, points.size() - 1)) {
            BlockPos pos = BlockPos.containing(at.subtract(0, RADIUS, 0));
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() || bodies.stream().anyMatch(box -> box.contains(at))) return false;
        }
        return true;
    }

    static void tick(ServerLevel level) {
        if (ROPES.isEmpty()) return;
        cut(level, one -> one.bodyA != null && !SableBridge.exists(level, one.bodyA) || one.bodyB != null && !SableBridge.exists(level, one.bodyB));
        for (Tied one : ROPES.values()) {
            if (one.level != level.dimension()) continue;
            Vec3 a = one.bodyA == null ? one.a : SableBridge.onBody(level, one.bodyA, one.a, 1), b = one.bodyB == null ? one.b : SableBridge.onBody(level, one.bodyB, one.b, 1);
            if (a == null || b == null || !level.isPositionEntityTicking(BlockPos.containing(a))) continue;
            // Chunks that unloaded for a moment took it with them.
            if (one.rope == null || !one.rope.alive()) hold(level, one, a, b);
            if (one.seen == null || one.seen.isRemoved()) {
                one.seen = new RopeEntity(RopeModule.ENTITY.get(), level);
                one.seen.tied(one.bodyA, one.a, one.bodyB, one.b, one.length, one.look);
                one.seen.setPos(a);
                level.addFreshEntity(one.seen);
            } else one.seen.setPos(a);
        }
    }
}
