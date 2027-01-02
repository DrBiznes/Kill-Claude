package com.killclaude.enemy.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * What The Party Popper's shell looks like: the ring where it lands, the shell falling into it and the confetti after.
 * A picture only. The Popper counts the ticks and does the harm.
 */
public class PopperShellEntity extends Entity implements GeoEntity {
    /** As long as the model's fall, in ticks. A shell that takes longer plays it slower. */
    private static final int FALL = 28, BURST = 12;

    private static final EntityDataAccessor<Boolean> DATA_DUD = SynchedEntityData.defineId(PopperShellEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BURST = SynchedEntityData.defineId(PopperShellEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_FLIGHT = SynchedEntityData.defineId(PopperShellEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable Entity owner;
    private int burstAt = -1;

    public PopperShellEntity(EntityType<? extends PopperShellEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    static PopperShellEntity mark(EntityType<PopperShellEntity> type, ServerLevel level, Entity owner, Vec3 at, int flight, boolean dud) {
        PopperShellEntity shell = new PopperShellEntity(type, level);
        shell.owner = owner;
        shell.entityData.set(DATA_DUD, dud);
        shell.entityData.set(DATA_FLIGHT, flight);
        shell.setPos(at.x, at.y, at.z);
        level.addFreshEntity(shell);
        return shell;
    }

    public boolean isDud() {
        return entityData.get(DATA_DUD);
    }

    /** It has landed. A dud doesn't go off: its keg is there instead. */
    void land() {
        if (isDud()) {
            discard();
            return;
        }
        burstAt = tickCount;
        entityData.set(DATA_BURST, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (owner == null || !owner.isAlive() || burstAt >= 0 && tickCount - burstAt > BURST) discard();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0,
                state -> state.setAndContinue(RawAnimation.begin().thenPlayAndHold(entityData.get(DATA_BURST) ? "burst" : "fall")))
                .setAnimationSpeedHandler(shell -> entityData.get(DATA_BURST) ? 1.0 : (double) FALL / Math.max(1, entityData.get(DATA_FLIGHT))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    /** The shell starts high above it, and the confetti goes wider than the ring. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1, 0, 1).expandTowards(0, 12, 0);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_DUD, false);
        builder.define(DATA_BURST, false);
        builder.define(DATA_FLIGHT, FALL);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
