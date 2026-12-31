package com.killclaude.camera;

import com.killclaude.enemy.boss.KeeperEntity;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.miniature.ShownWorld;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

/**
 * The way out of a layer, from the moment the next one stands (docs/CAMERA.md §4d): the Keeper turns to the party and unpacks the next
 * world, the party streams into it ({@link Films#leave}), and then whoever ticks this takes them away. While it is ticked nothing hurts
 * them. {@link #end} has to be called on every way out of it.
 */
public final class Ceremony {
    /** For the Keeper to turn round, before they unpack. */
    public static final int TURN_TICKS = 10;
    /** Nobody of the party this near the Keeper: the world is shown beside the party instead. */
    private static final double WITH_KEEPER = 24;
    /** Those farther off than this don't count for where the middle of the party is. */
    private static final double TOGETHER = 32;

    /** How far from the Keeper the pedestal may stand: its plate is two blocks wide. Best first. */
    private static final double[] FAR = {2, 2.6, 3.3, 4.2};
    /** How far round from the way to the party. They set it down at their own right, so the left is only for where there is no room there. */
    private static final double[][] ROUND = {{90, 65, 115, 40, 140}, {-90, -65, -115, -40, -140, 180}};
    /** The same from a player, round from where they look. */
    private static final double[] FAR_ALONE = {4, 3.2, 5, 2.6}, ROUND_ALONE[] = {{0, 25, -25, 50, -50, 80, -80, 120, -120, 180}};

    /**
     * What has to be free where it stands.
     *
     * @param half   of its width
     * @param foot   how far from the middle there has to be ground
     * @param uneven how much the ground may go up or down there
     * @param apart  from the middle to the nearest player
     */
    private record Room(double half, double high, double foot, double uneven, double apart) {}

    /** What it is wished to have, and what it makes do with. */
    private static final List<Room> ROOMS = List.of(new Room(1.15, 3, 0.8, 0.1, 1.9), new Room(1.15, 3, 0.8, 0.55, 1.2), new Room(0.8, 2.5, 0.5, 0.55, 0));

    private final ServerLevel level;
    private final @Nullable String world;
    private final @Nullable KeeperEntity keeper;
    private @Nullable ShownWorld shown;
    private int age, leavesAt;
    /** When all of them are gone, or -1 while they have not begun to go. */
    private int goneAt = -1;

    /**
     * @param world  the id of the next world, or null where nobody shows it: between two stages of the ending
     * @param keeper who shows it, if they are there
     */
    public Ceremony(ServerLevel level, @Nullable String world, @Nullable KeeperEntity keeper) {
        this.level = level;
        this.world = world;
        this.keeper = keeper;
    }

    /**
     * Once a tick, with whoever is still there.
     *
     * @param watchers see them go, and are not taken
     * @return whether the party is gone from here, and can be taken away
     */
    public boolean tick(Collection<ServerPlayer> party, Collection<ServerPlayer> watchers) {
        Films.guard(party);
        if (age == 0) begin(party);
        if (shown != null && age == TURN_TICKS) {
            // Long before the film, which looks for it: it has the whole unpacking to reach every client.
            level.addFreshEntity(shown);
            if (keeper != null) keeper.unpack();
            level.playSound(null, shown.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.NEUTRAL, 1, 0.8f);
            level.sendParticles(ParticleTypes.POOF, shown.getX(), shown.getY() + 0.2, shown.getZ(), 12, 0.5, 0.1, 0.5, 0.02);
        }
        if (goneAt < 0 && age >= leavesAt) goneAt = age + Films.leave(party, watchers);
        age++;
        return goneAt >= 0 && age > goneAt;
    }

    private void begin(Collection<ServerPlayer> party) {
        if (world == null) return;
        List<ServerPlayer> here = party.stream().filter(p -> p.level() == level && !p.isSpectator()).toList();
        KeeperEntity by = keeper != null && keeper.isAlive() && keeper.level() == level ? keeper : null;
        ServerPlayer near = here.stream().min(Comparator.comparingDouble(p -> by == null ? 0 : p.distanceToSqr(by))).orElse(null);
        if (by != null && (near == null || near.distanceTo(by) < WITH_KEEPER)) {
            Vec3 at = by.position(), faces = near == null ? at.add(Vec3.directionFromRotation(0, by.getYRot())) : middle(here, near);
            by.show(faces);
            shown = place(at, yaw(faces.subtract(at), by.getYRot()), FAR, ROUND, here, faces);
        } else if (near != null) {
            shown = place(near.position(), near.getYRot(), FAR_ALONE, ROUND_ALONE, here, middle(here, near));
        }
        // Without a place for it they go all the same.
        if (shown != null) leavesAt = TURN_TICKS + ShownWorld.UNPACK_TICKS;
    }

    private static Vec3 middle(List<ServerPlayer> party, ServerPlayer near) {
        List<ServerPlayer> together = party.stream().filter(p -> p.distanceTo(near) < TOGETHER).toList();
        Vec3 sum = Vec3.ZERO;
        for (ServerPlayer p : together) sum = sum.add(p.position());
        return sum.scale(1.0 / together.size());
    }

    private static float yaw(Vec3 way, float otherwise) {
        return way.horizontalDistanceSqr() < 0.1 ? otherwise : (float) Math.toDegrees(Mth.atan2(-way.x, way.z));
    }

    /** The next world as it will stand, not in the level yet, or null if there is no room for it anywhere near. */
    private @Nullable ShownWorld place(Vec3 from, float ahead, double[] fars, double[][] sides, List<ServerPlayer> party, Vec3 faces) {
        for (Room room : ROOMS) for (double[] rounds : sides) for (double far : fars) for (double round : rounds) {
            Vec3 at = stands(level, from.add(Vec3.directionFromRotation(0, (float) (ahead + round)).scale(far)), room);
            if (at == null || party.stream().anyMatch(p -> p.position().subtract(at).horizontalDistance() < room.apart && Math.abs(p.getY() - at.y) < 3)) continue;
            // Not on the other side of a wall.
            if (!sees(from.add(0, 0.8, 0), at.add(0, 1.4, 0))) continue;
            ShownWorld found = ShownWorld.TYPE.get().create(level);
            if (found == null) return null;
            found.world(world);
            found.moveTo(at.x, at.y, at.z, yaw(faces.subtract(at), ahead), 0);
            found.addTag(Site.RUN_TAG);
            return found;
        }
        return null;
    }

    private boolean sees(Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getType() == HitResult.Type.MISS;
    }

    /** On the ground at or a little under this place, if there is ground under all of its foot and nothing in the way, or null. */
    private static @Nullable Vec3 stands(ServerLevel level, Vec3 near, Room room) {
        BlockHitResult floor = level.clip(new ClipContext(near.add(0, 1.3, 0), near.subtract(0, 1.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        if (floor.getType() == HitResult.Type.MISS || floor.isInside()) return null;
        Vec3 at = new Vec3(near.x, floor.getLocation().y, near.z);
        AABB body = new AABB(at.x - room.half, at.y + room.uneven, at.z - room.half, at.x + room.half, at.y + room.high, at.z + room.half);
        if (!level.noCollision(null, body) || level.containsAnyLiquid(body.expandTowards(0, -room.uneven, 0))) return null;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            double px = at.x + x * room.foot, pz = at.z + z * room.foot;
            if (level.noCollision(null, new AABB(px - 0.05, at.y - room.uneven, pz - 0.05, px + 0.05, at.y - 0.01, pz + 0.05))) return null;
        }
        return at;
    }

    /** Free ground for a Keeper of the playground, or null. */
    static @Nullable Vec3 keeperStands(ServerLevel level, Vec3 near) {
        return stands(level, near, new Room(0.35, 1.3, 0.2, 0.1, 0));
    }

    /** What is shown, once it is there. */
    public @Nullable ShownWorld shown() {
        return shown != null && shown.isAddedToLevel() ? shown : null;
    }

    /** Whether they have begun to go. */
    public boolean leaving() {
        return goneAt >= 0;
    }

    /** It is over, or called off: nothing of it stays. The Keeper belongs to whoever brought them. */
    public void end() {
        if (shown != null) shown.discard();
        shown = null;
    }
}
