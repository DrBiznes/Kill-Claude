package com.killclaude.enemy.boss;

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

/** The Keeper, out of The Tutorial (docs/BOSSES.md §16). Waves, and then walks to where it was going. Nothing hurts it. */
public class KeeperEntity extends PathfinderMob implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), MOVE = RawAnimation.begin().thenLoop("move");
    /** Waves first, and again this often while it has nowhere to go. */
    private static final int SETS_OFF = 40, WAVES_EVERY = 100;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable Vec3 goal;

    public KeeperEntity(EntityType<? extends KeeperEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    /** @param goal in the world, or null to stay */
    public void goTo(@Nullable Vec3 goal) {
        this.goal = goal;
    }

    @Override
    protected void customServerAiStep() {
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
