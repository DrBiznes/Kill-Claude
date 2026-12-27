package com.killclaude.physics.toys;

import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Swings for two. Jump onto the seat and you sit. Forward swings higher, back slows down, a jump lets go with all the
 * speed there is, sneaking drops you.
 */
final class Swings {
    private Swings() {}

    /** Blocks a second that one rider holding forward adds each tick, and the speed past which it adds nothing. */
    private static final double PUMP = 0.2, TOP = 8.5;
    /** Past this many radians out nobody can swing any higher. */
    private static final double HIGHEST = 0.95;
    private static final double BRAKE = 0.94;
    /** Ticks before the seat takes someone again who has just got off. */
    private static final int REST = 25;

    /** @param seat where riders sit, in the body's own block grid, by place */
    private record Swing(ResourceKey<Level> level, Vec3[] seat, SwingSeatEntity[] taken) {}

    private static final Map<UUID, Swing> SWINGS = new HashMap<>();
    private static final Map<UUID, Long> RESTING = new HashMap<>();

    static void add(ServerLevel level, UUID id, BlockPos seat, Direction side, Vec3 hinge) {
        Vec3 top = Vec3.atBottomCenterOf(seat).add(0, 1, 0), across = Vec3.atLowerCornerOf(side.getNormal()).scale(0.55);
        // Still hanging where it was built, so the world's points are the body's.
        Vec3 a = SableBridge.toBody(level, id, top.subtract(across)), b = SableBridge.toBody(level, id, top.add(across));
        if (a != null && b != null) SWINGS.put(id, new Swing(level.dimension(), new Vec3[] {a, b}, new SwingSeatEntity[2]));
    }

    static void clear() {
        SWINGS.clear();
        RESTING.clear();
    }

    static void tick(ServerLevel level) {
        if (SWINGS.isEmpty()) return;
        SWINGS.entrySet().removeIf(e -> {
            if (e.getValue().level != level.dimension() || SableBridge.exists(level, e.getKey())) return false;
            for (SwingSeatEntity seat : e.getValue().taken) if (seat != null) seat.discard();
            return true;
        });
        long now = level.getGameTime();
        if (now % 200 == 0) RESTING.values().removeIf(until -> until < now);
        SWINGS.forEach((id, swing) -> {
            if (swing.level != level.dimension()) return;
            for (int i = 0; i < 2; i++) {
                SwingSeatEntity seat = swing.taken[i];
                if (seat != null && seat.isRemoved()) swing.taken[i] = seat = null;
                if (seat != null && seat.getFirstPassenger() instanceof ServerPlayer rider) ride(level, id, swing.seat[i], seat, rider);
            }
            for (ServerPlayer player : level.players()) board(level, id, swing, player, now);
        });
    }

    private static void board(ServerLevel level, UUID id, Swing swing, ServerPlayer player, long now) {
        if (player.isSpectator() || player.isPassenger() || !player.isAlive() || player.isShiftKeyDown() || player.getAbilities().flying
                || RESTING.getOrDefault(player.getUUID(), 0L) > now) return;
        Vec3 middle = swing.seat[0].lerp(swing.seat[1], 0.5);
        Vec3 at = SableBridge.toBody(level, id, player.position());
        // Onto the seat, or into it from the side: from a bit below it to just above.
        if (at == null || Math.abs(at.x - middle.x) > 1.6 || Math.abs(at.z - middle.z) > 1.6 || at.y < middle.y - 1.3 || at.y > middle.y + 0.6) return;
        Vec3 across = swing.seat[1].subtract(middle).normalize();
        Vec3 off = at.subtract(middle);
        double along = Math.abs(off.x * across.z) + Math.abs(off.z * across.x);
        // In the air you can reach for it.
        if (along > (player.onGround() ? 0.75 : 1.1)) return;
        int first = off.dot(across) < 0 ? 0 : 1;
        for (int place : new int[] {first, 1 - first}) {
            if (swing.taken[place] != null) continue;
            Vec3 speed = player.getKnownMovement().scale(20);
            SwingSeatEntity seat = SwingSeatEntity.spawn(level, swing.seat[place]);
            if (!player.startRiding(seat, true)) {
                seat.discard();
                return;
            }
            swing.taken[place] = seat;
            // Whoever jumps on brings their speed along.
            Vec3 world = SableBridge.toWorld(level, swing.seat[place]);
            Push.at(level, id, world, speed.multiply(1, 0, 1).scale(Toys.SWING_MASS * 0.5), player);
            level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8f, 0.8f);
            return;
        }
    }

    private static void ride(ServerLevel level, UUID id, Vec3 place, SwingSeatEntity seat, ServerPlayer rider) {
        rider.resetFallDistance();
        Vec3 world = SableBridge.toWorld(level, place), speed = SableBridge.velocityAt(level, id, world);
        if (speed == null) return;
        if (seat.wantsOff(rider)) {
            seat.letGo(rider, world, speed);
            return;
        }
        double fast = speed.length();
        if (rider.zza > 0.1 && fast < TOP && SableBridge.tilt(level, id) < HIGHEST) {
            Vec3 way = fast > 0.4 ? speed.scale(1 / fast) : level(rider.getLookAngle());
            // Against the end of a swing it would only hold it up there.
            if (fast > 0.4 && speed.y > 0 && fast < 1.5) return;
            Push.at(level, id, world, way.scale(PUMP * Toys.SWING_MASS), rider);
        } else if (rider.zza < -0.1) {
            SableBridge.steer(level, id, SableBridge.info(level, id).velocity().scale(BRAKE), 1, true, 1 - BRAKE);
        }
        if (seat.tickCount % 14 == 0 && fast > 3) level.playSound(null, rider.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.4f, 0.6f);
    }

    private static Vec3 level(Vec3 look) {
        Vec3 flat = look.multiply(1, 0, 1);
        return flat.lengthSqr() < 1.0e-4 ? new Vec3(0, 0, 1) : flat.normalize();
    }

    static void rest(ServerPlayer player) {
        RESTING.put(player.getUUID(), player.level().getGameTime() + REST);
    }

    /** For tests: the entity a place holds, or null. */
    static @Nullable SwingSeatEntity taken(UUID id, int place) {
        Swing swing = SWINGS.get(id);
        return swing == null ? null : swing.taken[place];
    }
}
