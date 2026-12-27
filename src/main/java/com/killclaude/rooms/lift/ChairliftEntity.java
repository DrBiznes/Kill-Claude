package com.killclaude.rooms.lift;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One whole chairlift: rope, wheels and every chair, drawn by {@code client/LiftRenderer}. The chairs are not entities.
 * Whoever a chair runs into, or who jumps onto one, gets a {@link LiftSeatEntity} on it. Sneaking keeps you off.
 */
public final class ChairliftEntity extends Entity {
    private static final EntityDataAccessor<CompoundTag> LINE = SynchedEntityData.defineId(ChairliftEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** Ticks after getting off during which no chair takes you. */
    private static final int REST = 30;
    /** Where on a chair its two riders sit, to the side of its middle. */
    static final double SEAT_SIDE = 0.48;

    private @Nullable LiftPath path;
    /** Who got off lately, and when a chair may have them again. */
    private final Map<UUID, Long> resting = new HashMap<>();
    /** Taken seats, by chair * 2 + seat. */
    private final Map<Integer, LiftSeatEntity> taken = new HashMap<>();
    /** Client: the game time, without the jumps it makes when the server corrects it. */
    private double clock, clockO;

    public ChairliftEntity(EntityType<? extends ChairliftEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** @param lift in world coordinates */
    public static ChairliftEntity spawn(ServerLevel level, Lift lift, String tag) {
        ChairliftEntity entity = new ChairliftEntity(LiftModule.CHAIRLIFT.get(), level);
        entity.entityData.set(LINE, lift.save());
        entity.setPos(lift.low().lerp(lift.high(), 0.5));
        entity.addTag(tag);
        level.addFreshEntity(entity);
        return entity;
    }

    /** Null on a client that has not been told yet. */
    public @Nullable LiftPath path() {
        if (path == null && entityData.get(LINE).contains("points")) path = new LiftPath(Lift.load(entityData.get(LINE)));
        return path;
    }

    /** The time the chairs go by. */
    double time() {
        return level().isClientSide ? clock : level().getGameTime();
    }

    /** Client: the same between two ticks. */
    public double time(float partialTick) {
        return Mth.lerp(partialTick, clockO, clock);
    }

    static Vec3 seatOf(LiftPath path, int chair, int seat, double time) {
        double at = path.chairAt(chair, time);
        Vec3 way = path.direction(at).multiply(1, 0, 1).normalize();
        return path.seat(at).add(new Vec3(-way.z, 0, way.x).scale(seat == 0 ? -SEAT_SIDE : SEAT_SIDE));
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel level) {
            pickUp(level);
            return;
        }
        double now = level().getGameTime();
        clockO = clock;
        clock += 1;
        // Over a second off: just arrived, or the server stood still.
        if (Math.abs(now - clock) > 20) clockO = clock = now;
        else clock += Mth.clamp((now - clock) * 0.1, -0.5, 0.5);
    }

    private void pickUp(ServerLevel level) {
        LiftPath path = path();
        if (path == null) return;
        taken.values().removeIf(Entity::isRemoved);
        long now = level.getGameTime();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isPassenger() || !player.isAlive() || player.isShiftKeyDown() || player.getAbilities().flying) continue;
            AABB body = player.getBoundingBox();
            if (!path.bounds.intersects(body)) continue;
            for (int chair = 0; chair < path.chairs; chair++) {
                Vec3 seat = path.seat(path.chairAt(chair, now)), before = path.seat(path.chairAt(chair, now - 1));
                if (!new AABB(seat, before).inflate(0.7, 0, 0.7).expandTowards(0, 0.9, 0).expandTowards(0, -0.5, 0).intersects(body)) continue;
                // Still in the way of the chair you left: it doesn't take you back until you have stepped aside.
                if (resting.getOrDefault(player.getUUID(), 0L) > now) resting.put(player.getUUID(), Math.max(resting.get(player.getUUID()), now + 5));
                else sit(level, path, player, chair, now);
                break;
            }
        }
    }

    private void sit(ServerLevel level, LiftPath path, ServerPlayer player, int chair, long now) {
        int first = player.distanceToSqr(seatOf(path, chair, 0, now)) <= player.distanceToSqr(seatOf(path, chair, 1, now)) ? 0 : 1;
        for (int seat : new int[] {first, 1 - first}) {
            if (taken.containsKey(chair * 2 + seat)) continue;
            LiftSeatEntity made = LiftSeatEntity.spawn(level, this, chair, seat);
            if (!player.startRiding(made, true)) {
                made.discard();
                return;
            }
            taken.put(chair * 2 + seat, made);
            level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8f, 0.8f);
            return;
        }
    }

    void gotOff(ServerPlayer player) {
        resting.put(player.getUUID(), level().getGameTime() + REST);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LINE, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (LINE.equals(key)) path = null;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
