package com.killclaude.ranch.play;

import com.killclaude.rooms.content.hub.HubLayout;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The seat somebody goes down the pool's slide on, which nobody sees. Both sides know where it is from the time it started, so its
 * position is never sent. Sneaking gets one off wherever one is.
 */
public final class PoolSlideEntity extends Entity {
    /** How long the whole way takes, in ticks. */
    public static final int TICKS = 32;
    /** How fast one leaves the lower end, in blocks a tick: east over the water and a little up. */
    public static final Vec3 LEAVES = new Vec3(0.6, 0.15, 0);
    /** The seat is this far over the line of {@link PlaySpots#slide}. */
    public static final double LIFT = 0.05;

    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(PoolSlideEntity.class, EntityDataSerializers.LONG);
    /** Client: the game time, without the jumps it makes when the server corrects it. */
    private double clock = -1;

    public PoolSlideEntity(EntityType<? extends PoolSlideEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    void start(long at) {
        entityData.set(START, at);
        setPos(seat(0));
    }

    /** Where the seat is, this far down: 0 at the top, 1 at the lower end. */
    private static Vec3 seat(double share) {
        return HubLayout.LAND.world(PlaySpots.slide(share)).add(0, LIFT, 0);
    }

    /** Slow at first, and ever faster. */
    public static double share(double ticks) {
        double u = Mth.clamp(ticks / TICKS, 0, 1);
        return 0.25 * u + 0.75 * u * u;
    }

    @Override
    public void tick() {
        super.tick();
        double now = level().getGameTime();
        if (level().isClientSide) {
            if (clock < 0 || Math.abs(now - clock - 1) > 20) clock = now;
            else clock += 1 + Mth.clamp((now - clock - 1) * 0.1, -0.5, 0.5);
            setPos(seat(share(clock - entityData.get(START))));
            return;
        }
        if (!(getFirstPassenger() instanceof LivingEntity rider)) {
            ejectPassengers();
            discard();
            return;
        }
        double gone = now - entityData.get(START);
        setPos(seat(share(gone)));
        rider.resetFallDistance();
        ServerLevel level = (ServerLevel) level();
        if (tickCount % 2 == 0) level.sendParticles(ParticleTypes.SPLASH, getX(), getY(), getZ(), 4, 0.2, 0.05, 0.2, 0);
        if (tickCount % 6 == 1) level.playSound(null, getX(), getY(), getZ(), SoundEvents.BOAT_PADDLE_WATER, SoundSource.PLAYERS, 0.5f, 1.1f + (float) share(gone));
        if (gone >= TICKS) letGo(rider);
    }

    private void letGo(LivingEntity rider) {
        Vec3 to = seat(1);
        rider.stopRiding();
        rider.teleportTo(to.x, to.y, to.z);
        rider.setDeltaMovement(LEAVES);
        rider.hurtMarked = true;
        rider.resetFallDistance();
        if (rider instanceof ServerPlayer player) player.connection.resetPosition();
        discard();
    }

    /** Whoever gets off half way stays where the seat was, which is in free air. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return position();
    }

    /** Whatever the server says about the position is older than what is worked out here. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {}

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(START, 0L);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
