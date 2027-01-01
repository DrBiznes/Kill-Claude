package com.killclaude.rooms.content.parked.ending.boss;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.rooms.level.Site;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Somebody on the stage of the last fight: a model that plays what it is told. It decides nothing. {@link LastFight} says where it
 * stands, which animation plays, whether it can be hit now and what a hit does.
 */
public class ActorEntity extends Mob implements GeoEntity, KcEnemy {
    /** What a hit does. */
    @FunctionalInterface
    public interface Hit {
        /** @return how much of it counts. 0 bounces off */
        float take(DamageSource source, float amount);
    }

    private static final EntityDataAccessor<String> DATA_MODEL = SynchedEntityData.defineId(ActorEntity.class, EntityDataSerializers.STRING);
    /** Its name, and a number that changes when the same one starts again. */
    private static final EntityDataAccessor<String> DATA_ANIM = SynchedEntityData.defineId(ActorEntity.class, EntityDataSerializers.STRING);
    /** On a controller of its own, over the other. */
    private static final EntityDataAccessor<String> DATA_OVER = SynchedEntityData.defineId(ActorEntity.class, EntityDataSerializers.STRING);
    /** Bones nobody sees any more, between commas. */
    private static final EntityDataAccessor<String> DATA_HIDDEN = SynchedEntityData.defineId(ActorEntity.class, EntityDataSerializers.STRING);
    /** How wide and high the box is, and how big the model. */
    private static final EntityDataAccessor<Vector3f> DATA_SIZE = SynchedEntityData.defineId(ActorEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> DATA_OPEN = SynchedEntityData.defineId(ActorEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private @Nullable Hit hit;
    private int serial, clinkAt;
    /** What plays when the one that runs now is over, and when. */
    private @Nullable String next;
    private int nextAt;
    private boolean solid;

    public ActorEntity(EntityType<? extends ActorEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 1000).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    /** Before it goes into the world. @param size how big the model is, 1 as it was drawn */
    public ActorEntity cast(String model, float size, float wide, float high, Vec3 at, float yaw) {
        this.entityData.set(DATA_MODEL, model);
        this.entityData.set(DATA_SIZE, new Vector3f(wide, high, size));
        refreshDimensions();
        setPos(at);
        face(yaw);
        this.yBodyRotO = this.yHeadRotO = this.yRotO = yaw;
        addTag(Site.RUN_TAG);
        return this;
    }

    // ---------------------------------------------------------------- what it is told

    public void play(String animation) {
        this.next = null;
        this.entityData.set(DATA_ANIM, animation + "#" + ++this.serial);
    }

    /** Plays one for so many ticks and then another. */
    public void play(String animation, int ticks, String then) {
        play(animation);
        this.next = then;
        this.nextAt = this.tickCount + ticks;
    }

    /** Over whatever else plays; empty for nothing. */
    public void over(String animation) {
        this.entityData.set(DATA_OVER, animation);
    }

    public void hide(String bone) {
        this.entityData.set(DATA_HIDDEN, this.entityData.get(DATA_HIDDEN) + "," + bone);
    }

    public void show(String bone) {
        this.entityData.set(DATA_HIDDEN, this.entityData.get(DATA_HIDDEN).replace("," + bone, ""));
    }

    public void face(float yaw) {
        setYRot(yaw);
        this.yBodyRot = this.yHeadRot = yaw;
    }

    /** What hits do to it from now on, or null if nothing does. */
    public void onHit(@Nullable Hit hit) {
        this.hit = hit;
    }

    /** Whether to show that hitting it is the thing to do now. */
    public void open(boolean open) {
        this.entityData.set(DATA_OPEN, open);
    }

    public boolean isOpen() {
        return this.entityData.get(DATA_OPEN);
    }

    /** Nobody walks through it. */
    public void solid(boolean solid) {
        this.solid = solid;
    }

    public void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(0.5), getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    /** Hurts somebody in its name. */
    public void strike(ServerPlayer player, ResourceLocation what, double amount, Vec3 push) {
        Combat.api().damage(DamageEvent.of(this, player, what, DamageEvent.Kind.AREA, amount).knockback(push).noCrit());
    }

    // ---------------------------------------------------------------- what it is asked

    public String model() {
        return this.entityData.get(DATA_MODEL);
    }

    public float size() {
        return this.entityData.get(DATA_SIZE).z;
    }

    public boolean hides(String bone) {
        return ("," + this.entityData.get(DATA_HIDDEN) + ",").contains("," + bone + ",");
    }

    /** Nothing aims at it while hits do nothing. */
    @Override
    public boolean isSpent() {
        return level().isClientSide ? !isOpen() : this.hit == null;
    }

    // ---------------------------------------------------------------- being an entity

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (!level().isClientSide && this.next != null && this.tickCount >= this.nextAt) play(this.next);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (!(level() instanceof ServerLevel level) || this.hit == null) return false;
        float counts = this.hit.take(source, amount);
        if (counts <= 0) {
            if (this.tickCount >= this.clinkAt) {
                this.clinkAt = this.tickCount + 4;
                sound(SoundEvents.SHIELD_BLOCK, 0.6f, 1.7f);
                level.sendParticles(ParticleTypes.CRIT, getX(), getY(0.5), getZ(), 5, getBbWidth() * 0.4, getBbHeight() * 0.3, getBbWidth() * 0.4, 0.1);
            }
            return false;
        }
        this.hurtTime = this.hurtDuration = 6;
        level.broadcastDamageEvent(this, source);
        sound(SoundEvents.IRON_GOLEM_HURT, 0.8f, 1.3f);
        return true;
    }

    @Override
    protected void registerGoals() {}

    @Override
    public void travel(Vec3 way) {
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
    public boolean canBeCollidedWith() {
        return this.solid;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        Vector3f size = this.entityData.get(DATA_SIZE);
        return EntityDimensions.fixed(size.x, size.y);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SIZE.equals(key)) refreshDimensions();
    }

    /** The models are far bigger than what can be hit of them. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(size() > 1 ? 30 : 4);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 200 * 200;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MODEL, "grok_core");
        builder.define(DATA_ANIM, "idle#0");
        builder.define(DATA_OVER, "");
        builder.define(DATA_HIDDEN, "");
        builder.define(DATA_SIZE, new Vector3f(1, 1, 1));
        builder.define(DATA_OPEN, false);
    }

    // ---------------------------------------------------------------- how it moves

    private String played = "";

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, state -> {
            String now = this.entityData.get(DATA_ANIM);
            if (!now.equals(this.played)) {
                this.played = now;
                state.getController().forceAnimationReset();
            }
            return state.setAndContinue(named(now.substring(0, now.indexOf('#'))));
        }));
        controllers.add(new AnimationController<>(this, "over", 2, state -> {
            String now = this.entityData.get(DATA_OVER);
            return now.isEmpty() ? PlayState.STOP : state.setAndContinue(named(now));
        }));
    }

    /** Whether it goes round, stops or holds its last picture is written in the animation. */
    private static RawAnimation named(String animation) {
        return RawAnimation.begin().then(animation, Animation.LoopType.DEFAULT);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
