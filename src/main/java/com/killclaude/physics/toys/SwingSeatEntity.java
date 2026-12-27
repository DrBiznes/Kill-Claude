package com.killclaude.physics.toys;

import com.killclaude.mixin.JumpKeyAccess;
import com.killclaude.rooms.level.Site;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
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

/** A taken place on a swing, there only while someone sits in it. {@link Swings} moves the swing. */
public final class SwingSeatEntity extends Entity {
    /** Blocks a tick straight up on top of the swing's own speed, and how much of that speed you take along. */
    private static final double HOP = 0.42, KEEP = 1.3;

    /** Ticks after sitting down in which the jump key isn't looked at. */
    private static final int SETTLE = 10;

    /** The jump key has been up since they sat down: whoever jumps onto the seat is still holding it. */
    private boolean mayHop;

    public SwingSeatEntity(EntityType<? extends SwingSeatEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** @param place in the swing's own block grid */
    static SwingSeatEntity spawn(ServerLevel level, Vec3 place) {
        SwingSeatEntity made = new SwingSeatEntity(ToysModule.SWING_SEAT.get(), level);
        made.setPos(place);
        made.addTag(Site.RUN_TAG);
        level.addFreshEntity(made);
        return made;
    }

    boolean wantsOff(ServerPlayer rider) {
        // Which keys are held only arrives once they sit, so for a moment "not held" means nothing.
        if (tickCount < SETTLE) return false;
        boolean jump = ((JumpKeyAccess) rider).killclaude$jumpKey();
        if (jump && mayHop) return true;
        mayHop |= !jump;
        return false;
    }

    /** @param speed of the seat, blocks per second */
    void letGo(ServerPlayer rider, Vec3 at, Vec3 speed) {
        rider.stopRiding();
        // Before the push below: a client that still thinks it sits throws the speed away.
        rider.connection.send(new ClientboundSetPassengersPacket(this));
        rider.teleportTo(at.x, at.y + 0.2, at.z);
        rider.setDeltaMovement(speed.x * KEEP / 20, Math.max(0, speed.y) / 20 + HOP, speed.z * KEEP / 20);
        rider.hurtMarked = true;
        level().playSound(null, rider.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.7f, 1.1f);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && !(getFirstPassenger() instanceof ServerPlayer)) discard();
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (passenger instanceof ServerPlayer player) Swings.rest(player);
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
