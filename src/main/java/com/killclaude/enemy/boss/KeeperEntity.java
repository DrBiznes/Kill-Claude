package com.killclaude.enemy.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.tags.DamageTypeTags;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A layer's Keeper, out of its last boss (docs/BOSSES.md §1a). Waves, walks to where it was going and waits there: talking to them
 * takes the party on to the next layer ({@code Run.askKeeper}). Nothing hurts it.
 */
public class KeeperEntity extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Component> SAYS = SynchedEntityData.defineId(KeeperEntity.class, EntityDataSerializers.COMPONENT);
    private static final EntityDataAccessor<String> WORLD = SynchedEntityData.defineId(KeeperEntity.class, EntityDataSerializers.STRING);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), MOVE = RawAnimation.begin().thenLoop("move");
    /** Waves first, and again this often while it has nowhere to go. */
    private static final int SETS_OFF = 40, WAVES_EVERY = 100;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable Vec3 goal;
    private int quietAt, saysSince;

    public KeeperEntity(EntityType<? extends KeeperEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    /**
     * Whose Keeper this is: the id of its world ({@code Layers}). Each wears one thing from home (docs/HUB.md §4d), and one of no
     * world is the plain one.
     */
    public void world(String world) {
        this.entityData.set(WORLD, world);
    }

    /** Empty for the plain one. */
    public String world() {
        return this.entityData.get(WORLD);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!world().isEmpty()) tag.putString("world", world());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        world(tag.getString("world"));
    }

    /** In a bubble, for as long as it takes to read. */
    public void say(Component line) {
        this.entityData.set(SAYS, line, true);
        this.quietAt = this.tickCount + 60 + line.getString().length();
    }

    /** Empty while they are quiet. */
    public Component says() {
        return this.entityData.get(SAYS);
    }

    /** Client side: ticks since the line began. */
    public int saysFor() {
        return this.tickCount - this.saysSince;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SAYS, Component.empty());
        builder.define(WORLD, "");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SAYS.equals(key)) this.saysSince = this.tickCount;
    }

    /** @param goal in the world, or null to stay */
    public void goTo(@Nullable Vec3 goal) {
        this.goal = goal;
    }

    @Override
    protected void customServerAiStep() {
        if (this.quietAt > 0 && this.tickCount >= this.quietAt) {
            this.quietAt = 0;
            this.entityData.set(SAYS, Component.empty());
        }
        if (this.goal != null && distanceToSqr(this.goal) < 2) this.goal = null;
        if (this.goal != null && this.tickCount > SETS_OFF) {
            if (getNavigation().isDone() && !getNavigation().moveTo(this.goal.x, this.goal.y, this.goal.z, 1)) {
                // No whole way there: straight on, as far as that goes.
                getMoveControl().setWantedPosition(this.goal.x, this.goal.y, this.goal.z, 1);
            }
            return;
        }
        if (this.tickCount % WAVES_EVERY == 5) triggerAnim("action", "wave");
        Player near = level().getNearestPlayer(this, 24);
        if (near != null && this.tickCount > SETS_OFF) getLookControl().setLookAt(near);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<KeeperEntity>(this, "base", 3, state -> state.setAndContinue(state.isMoving() ? MOVE : IDLE)));
        controllers.add(new AnimationController<KeeperEntity>(this, "action", 2, state -> PlayState.STOP)
                .triggerableAnim("wave", RawAnimation.begin().thenPlay("wave")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
