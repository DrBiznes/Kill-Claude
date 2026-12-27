package com.killclaude.rooms.lift;

import com.killclaude.mixin.JumpKeyAccess;
import com.killclaude.rooms.level.Site;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A taken seat on a chair. It is there only while someone sits in it. Riders are put down at the next station;
 * a jump throws them off with the chair's speed, sneaking lets them drop.
 */
public final class LiftSeatEntity extends Entity {
    private static final EntityDataAccessor<Integer> LIFT = SynchedEntityData.defineId(LiftSeatEntity.class, EntityDataSerializers.INT);
    /** chair * 2 + seat */
    private static final EntityDataAccessor<Integer> PLACE = SynchedEntityData.defineId(LiftSeatEntity.class, EntityDataSerializers.INT);
    private static final double HOP = 0.5;

    /** The jump key has been up since they sat down: whoever hops onto a chair is still holding it. */
    private boolean mayHop;

    public LiftSeatEntity(EntityType<? extends LiftSeatEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static LiftSeatEntity spawn(ServerLevel level, ChairliftEntity lift, int chair, int seat) {
        LiftSeatEntity made = new LiftSeatEntity(LiftModule.SEAT.get(), level);
        made.entityData.set(LIFT, lift.getId());
        made.entityData.set(PLACE, chair * 2 + seat);
        made.addTag(Site.RUN_TAG);
        made.follow(lift);
        level.addFreshEntity(made);
        return made;
    }

    private @Nullable ChairliftEntity lift() {
        return level().getEntity(entityData.get(LIFT)) instanceof ChairliftEntity lift && lift.path() != null ? lift : null;
    }

    private void follow(ChairliftEntity lift) {
        int place = entityData.get(PLACE);
        setPos(ChairliftEntity.seatOf(lift.path(), place / 2, place % 2, lift.time()));
    }

    @Override
    public void tick() {
        super.tick();
        ChairliftEntity lift = lift();
        if (lift != null) follow(lift);
        if (level().isClientSide) return;
        if (lift == null || !(getFirstPassenger() instanceof ServerPlayer rider)) {
            ejectPassengers();
            discard();
            return;
        }
        rider.resetFallDistance();
        LiftPath path = lift.path();
        int chair = entityData.get(PLACE) / 2;
        double now = path.chairAt(chair, lift.time()), before = path.chairAt(chair, lift.time() - 1);
        if (path.leaves(before, now)) {
            Vec3 down = path.landing(path.goesUp(before));
            rider.stopRiding();
            rider.teleportTo(down.x, down.y, down.z);
            level().playSound(null, rider.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.6f, 0.9f);
            return;
        }
        boolean jump = ((JumpKeyAccess) rider).killclaude$jumpKey();
        if (jump && mayHop) {
            Vec3 speed = path.at(now).subtract(path.at(before));
            rider.stopRiding();
            rider.setDeltaMovement(speed.x, Math.max(0, speed.y) + HOP, speed.z);
            rider.hurtMarked = true;
            return;
        }
        mayHop |= !jump;
        if (tickCount % 9 == 0) level().playSound(null, rider.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.25f, 0.7f);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        ChairliftEntity lift = level().isClientSide ? null : lift();
        if (lift != null && passenger instanceof ServerPlayer player) lift.gotOff(player);
    }

    /** Off the chair, not on top of it. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return passenger.position();
    }

    /** Whatever the server says about the position is older than what we work out here. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {}

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LIFT, 0).define(PLACE, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
