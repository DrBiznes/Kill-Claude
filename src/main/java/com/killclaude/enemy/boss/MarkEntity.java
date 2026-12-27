package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Tutorial's exclamation mark. It floats at one player, and any hit sends it back to where it came from. It is a
 * creature and not a shot, so that every weapon finds it by itself.
 */
public class MarkEntity extends Mob implements GeoEntity {
    private static final EntityDataAccessor<Boolean> DATA_BACK = SynchedEntityData.defineId(MarkEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double SPEED = 0.26, BACK_SPEED = 0.9;
    private static final float DAMAGE = 4;
    private static final int LIFE = 100;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable TutorialEntity from;
    private Vec3 way = Vec3.ZERO;

    public MarkEntity(EntityType<? extends MarkEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    void send(TutorialEntity from, Vec3 at, Player to) {
        this.from = from;
        setPos(at.x, at.y, at.z);
        this.way = to.position().add(0, 0.6, 0).subtract(at).normalize().scale(SPEED);
    }

    /** On its way back. Works on both sides. */
    public boolean isGoingBack() {
        return this.entityData.get(DATA_BACK);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (this.from == null || !this.from.isAlive() || tickCount > LIFE) {
            discard();
            return;
        }
        if (isGoingBack()) {
            Vec3 left = this.from.position().add(0, 2.5, 0).subtract(position());
            if (left.length() < 1.8) {
                this.from.answered();
                discard();
                return;
            }
            this.way = left.normalize().scale(BACK_SPEED);
            server.sendParticles(ParticleTypes.CRIT, getX(), getY(0.5), getZ(), 2, 0.2, 0.2, 0.2, 0);
        }
        Vec3 next = position().add(this.way);
        setPos(next.x, next.y, next.z);
        if (isGoingBack()) return;
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.1), p -> p.isAlive() && !p.isSpectator())) {
            Combat.api().damage(DamageEvent.of(this.from, player, KcIds.ATK_TUTORIAL_MARK, DamageEvent.Kind.RANGED, DAMAGE).knockback(this.way.normalize().scale(0.5).add(0, 0.2, 0)));
            discard();
            return;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isGoingBack() || !(source.getEntity() instanceof Player)) return false;
        this.entityData.set(DATA_BACK, true);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.4f, 1.5f);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.6f, 1.6f);
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BACK, false);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(RawAnimation.begin().thenLoop(isGoingBack() ? "back" : "idle"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    protected void registerGoals() {}

    @Override
    public void travel(Vec3 by) {
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public void push(Entity entity) {}

    @Override
    public void knockback(double strength, double x, double z) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
