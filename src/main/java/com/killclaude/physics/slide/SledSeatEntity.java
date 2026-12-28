package com.killclaude.physics.slide;

import com.killclaude.mixin.JumpKeyAccess;
import com.killclaude.rooms.level.Site;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A taken place on a sled, there only while someone sits in it. It lives in the sled's own block grid. */
public final class SledSeatEntity extends Entity {
    /** Ticks after sitting down in which the jump key isn't looked at: which keys are held only arrives once they sit. */
    private static final int SETTLE = 10;

    private boolean mayHop;

    public SledSeatEntity(EntityType<? extends SledSeatEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static SledSeatEntity spawn(ServerLevel level, Vec3 place) {
        SledSeatEntity made = new SledSeatEntity(SlideModule.SEAT.get(), level);
        made.setPos(place);
        made.addTag(Site.RUN_TAG);
        level.addFreshEntity(made);
        return made;
    }

    /** @return true once for every press of the jump key */
    boolean hops(ServerPlayer rider) {
        if (tickCount < SETTLE) return false;
        boolean jump = ((JumpKeyAccess) rider).killclaude$jumpKey(), hop = jump && mayHop;
        mayHop = !jump;
        return hop;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && !(getFirstPassenger() instanceof ServerPlayer)) discard();
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (passenger instanceof ServerPlayer player) FreeSled.rest(player);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return passenger.position();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
