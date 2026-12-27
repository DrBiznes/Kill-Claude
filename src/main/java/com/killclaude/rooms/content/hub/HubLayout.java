package com.killclaude.rooms.content.hub;

import com.killclaude.KcIds;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Where the life of a hub takes place (docs/HUB.md §8): what {@code world/hub/Hub}, the lobby and the training ground need
 * to know of a plan. There are two while the game moves from the old hub to the new one. All positions are level coordinates.
 *
 * @param before   level id of the version before the first win
 * @param after    level id of the version after it
 * @param origin   where (0, 0, 0) stands in the world, the same in both versions
 * @param teachers where each class is taught, in the order of {@code StartingSet}
 * @param yaws     where somebody looks, for roles that stand differently here than their role says. Who lives here is in the level's labels
 * @param gate     stand in here once the gate is open and you go
 * @param wide     the opening's width, for the light in it
 * @param back     the playground's button home
 * @param row      the middle of the row a party waits in
 */
public record HubLayout(String before, String after, BlockPos origin, List<Spot> teachers, Map<String, Float> yaws, List<Dummy> dummies,
        AABB gate, Vec3 gateMiddle, double wide, double tall, BlockPos back, Vec3 row) {

    public record Spot(Vec3 at, float yaw) {}

    /**
     * A dummy on its post.
     *
     * @param to      the other end of its rail; the same as {@code at} for one that stands still
     * @param seconds from one end to the other
     */
    public record Dummy(Vec3 at, Vec3 to, double seconds, float yaw) {
        static Dummy still(double x, double y, double z, float yaw) {
            return new Dummy(new Vec3(x, y, z), new Vec3(x, y, z), 1, yaw);
        }
    }

    public static final HubLayout OLD = new HubLayout("hub_before", "hub", BlockPos.ZERO, IntStream.range(0, 4).mapToObj(i -> new Spot(HubPlan.teacher(i), 90)).toList(), Map.of(),
            java.util.Arrays.stream(HubPlan.DUMMIES).map(at -> Dummy.still(at.x, at.y, at.z, 180)).toList(), HubPlan.GATE, HubPlan.GATE_CENTRE, HubPlan.GATE_RADIUS * 2, HubPlan.GATE_RADIUS * 2, HubPlan.DEV_RETURN, HubPlan.MEET);

    public static final HubLayout LAND = new HubLayout("homestead_before", "homestead", Homestead.ORIGIN, IntStream.range(0, 4).mapToObj(i -> new Spot(HubClassHall.teacher(i), HubClassHall.teacherYaw(i))).toList(),
            Map.of("fisher", 0f), HubRange.DUMMIES, HubGate.THROUGH, HubGate.MIDDLE, HubGate.WIDE, HubGate.TALL, HubLanding.DEV_RETURN, HubLanding.ROW);

    /** The one the game uses. The other is only reached from the playground. */
    public static final HubLayout GAME = LAND;

    public static final List<HubLayout> ALL = List.of(OLD, LAND);

    /** The world it stands in. */
    public ResourceKey<Level> dimension(boolean isAfter) {
        return this == LAND ? isAfter ? KcIds.HOMESTEAD : KcIds.HOMESTEAD_BEFORE : isAfter ? KcIds.HUB : KcIds.HUB_BEFORE;
    }

    /** Which of them this world is, or null for a world that is no hub. */
    public static @Nullable HubLayout of(@Nullable Level level) {
        if (level != null) for (HubLayout layout : ALL) if (level.dimension() == layout.dimension(false) || level.dimension() == layout.dimension(true)) return layout;
        return null;
    }

    public String id(boolean isAfter) {
        return isAfter ? after : before;
    }

    public Vec3 world(Vec3 at) {
        return at.add(origin.getX(), origin.getY(), origin.getZ());
    }

    public AABB world(AABB box) {
        return box.move(origin);
    }

    public BlockPos world(BlockPos at) {
        return at.offset(origin);
    }
}
