package com.killclaude.rooms.content.frontier.hidden.short_fuse;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A stick of dynamite with its fuse lit (Short Fuse, README §5d). It lies where it was set, a blast can throw it, and it goes off when its fuse is up. Nothing saves it. */
public class FuseStick extends Entity {
    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(FuseStick.class, EntityDataSerializers.INT);
    private UUID owner;

    public FuseStick(EntityType<? extends FuseStick> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FUSE, 60);
    }

    public FuseStick lit(int ticks, ServerPlayer by) {
        entityData.set(FUSE, ticks);
        owner = by == null ? null : by.getUUID();
        return this;
    }

    public int fuse() {
        return entityData.get(FUSE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!isNoGravity()) setDeltaMovement(getDeltaMovement().add(0, -0.04, 0));
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.92));
        if (onGround()) setDeltaMovement(getDeltaMovement().multiply(0.6, -0.4, 0.6));
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 0, 0.02, 0);
            return;
        }
        int left = fuse() - 1;
        entityData.set(FUSE, left);
        // The seconds left, over it: this is how a fuse is learnt.
        setCustomName(Component.literal(Integer.toString((left + 19) / 20)));
        setCustomNameVisible(true);
        if (left > 0) return;
        discard();
        ServerLevel level = (ServerLevel) level();
        Dynamite.blast(level, position().add(0, 0.2, 0), owner == null ? null : level.getServer().getPlayerList().getPlayer(owner));
    }

    /** Thrown by another blast. */
    void thrown(Vec3 push) {
        setDeltaMovement(getDeltaMovement().add(push));
        hurtMarked = true;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
