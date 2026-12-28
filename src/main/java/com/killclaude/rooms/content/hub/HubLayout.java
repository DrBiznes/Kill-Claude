package com.killclaude.rooms.content.hub;

import com.killclaude.KcIds;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Where the life of a hub takes place (docs/HUB.md §8): what {@code world/hub/Hub}, the lobby and the training ground need
 * to know of a plan. All positions are level coordinates.
 *
 * @param before   level id of the version before the first win
 * @param after    level id of the version after it
 * @param origin   where (0, 0, 0) stands in the world, the same in both versions
 * @param teachers where each class is taught, in the order of {@code StartingSet}
 * @param gate     the opening that the light of the next run fills
 * @param wide     the opening's width, for the light in it
 * @param back     the playground's button home
 * @param row      the middle of the row a party waits in
 */
public record HubLayout(String before, String after, BlockPos origin, List<Spot> teachers, List<Dummy> dummies,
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

    public static final HubLayout LAND = new HubLayout("homestead_before", "homestead", Homestead.ORIGIN, IntStream.range(0, HubClassHall.CLASSES).mapToObj(i -> new Spot(HubClassHall.teacher(i), HubClassHall.teacherYaw(i))).toList(),
            HubRange.DUMMIES, HubGate.THROUGH, HubGate.MIDDLE, HubGate.WIDE, HubGate.TALL, HubLanding.DEV_RETURN, HubLanding.ROW);

    /** The world it stands in. */
    public ResourceKey<Level> dimension(boolean isAfter) {
        return isAfter ? KcIds.HOMESTEAD : KcIds.HOMESTEAD_BEFORE;
    }

    /** The hub, in both its versions, or null for a world that is none. */
    public static @Nullable HubLayout of(@Nullable Level level) {
        return level != null && (level.dimension() == LAND.dimension(false) || level.dimension() == LAND.dimension(true)) ? LAND : null;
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

    public net.minecraft.world.level.levelgen.structure.BoundingBox world(net.minecraft.world.level.levelgen.structure.BoundingBox box) {
        return box.moved(origin.getX(), origin.getY(), origin.getZ());
    }

    public BlockPos world(BlockPos at) {
        return at.offset(origin);
    }
}
