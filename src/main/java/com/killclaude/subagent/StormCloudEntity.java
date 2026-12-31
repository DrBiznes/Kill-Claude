package com.killclaude.subagent;

import com.killclaude.combat.PlayerAlly;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** The thundercloud a Storm turns into. Only a thing to look at: {@link StormBolt} moves it and drops the bolt. Never saved. */
public class StormCloudEntity extends Entity implements GeoEntity, PlayerAlly, Shape {
    /** The tick of its age when the bolt fell, or 0 before. */
    private static final EntityDataAccessor<Integer> STRUCK = SynchedEntityData.defineId(StormCloudEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(StormCloudEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable SubagentEntity pet;

    public StormCloudEntity(EntityType<? extends StormCloudEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    void of(SubagentEntity pet) {
        this.pet = pet;
        entityData.set(LOOK, Shape.lookOf(pet));
    }

    void strike() {
        entityData.set(STRUCK, Math.max(1, tickCount));
    }

    /** How old it was when the bolt fell, or 0 while it has not. */
    public int struck() {
        return entityData.get(STRUCK);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (pet == null || pet.isRemoved() || tickCount > StormBolt.SQUEEZE + StormBolt.RAIN + 10)) discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STRUCK, 0);
        builder.define(LOOK, 0);
    }

    @Override
    public int look() {
        return entityData.get(LOOK);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle", 0, state -> state.setAndContinue(RawAnimation.begin().thenLoop("idle"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
