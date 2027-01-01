package com.killclaude.enemy;

import com.killclaude.combat.CombatZones;
import com.killclaude.enemy.mod.Modifier;
import com.killclaude.enemy.mod.Modifiers;
import com.killclaude.physics.BodyNavigation;
import com.killclaude.physics.SableBridge;
import com.killclaude.sound.KcSounds;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Shared base of every M1 enemy: an explicit state machine instead of vanilla goals, so each attack
 * is a fixed TELEGRAPH -> ATTACK -> RECOVER sequence with tick counts from {@link EnemyTimings}.
 *
 * All timing uses {@link #stateTicks}, advanced once per executed AI tick. The combat core's hit-stop
 * cancels whole entity ticks; a skipped tick simply does not advance the counter, so telegraphs are
 * never shortened by it.
 *
 * Animation: three GeckoLib controllers.
 *   base   - loops idle / move.
 *   action - spawn and death follow the synced state (so late trackers see them); telegraph_<attack>,
 *            attack_<attack> and death are triggered from the server with triggerAnim.
 *   hurt   - triggered "hurt", on its own controller so a hit never cancels a telegraph animation.
 */
public abstract class KcEnemyEntity extends Mob implements KcEnemy, GeoEntity {
    public static final String CTRL_BASE = "base";
    public static final String CTRL_ACTION = "action";
    public static final String CTRL_HURT = "hurt";

    /** What the client draws on the floor while this enemy is in TELEGRAPH. */
    public enum TelegraphShape { NONE, LINE, RING, FAN }

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_MOVE = RawAnimation.begin().thenLoop("move");
    private static final RawAnimation ANIM_SPAWN = RawAnimation.begin().thenPlayAndHold("spawn");
    private static final RawAnimation ANIM_DEATH = RawAnimation.begin().thenPlayAndHold("death");
    private static final RawAnimation ANIM_HURT = RawAnimation.begin().thenPlay("hurt");

    private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(KcEnemyEntity.class, EntityDataSerializers.BYTE);
    /** Elapsed ticks of the current TELEGRAPH (0 in other states). */
    private static final EntityDataAccessor<Integer> DATA_STATE_TICKS = SynchedEntityData.defineId(KcEnemyEntity.class, EntityDataSerializers.INT);
    /** Aim direction locked at telegraph start, as a Minecraft yaw in degrees. */
    private static final EntityDataAccessor<Float> DATA_AIM_YAW = SynchedEntityData.defineId(KcEnemyEntity.class, EntityDataSerializers.FLOAT);
    /** Length of a LINE telegraph in blocks (already cut at the first wall). */
    private static final EntityDataAccessor<Float> DATA_TELEGRAPH_LENGTH = SynchedEntityData.defineId(KcEnemyEntity.class, EntityDataSerializers.FLOAT);
    /** World Y of the floor surface the telegraph is painted on. */
    private static final EntityDataAccessor<Float> DATA_FLOOR_Y = SynchedEntityData.defineId(KcEnemyEntity.class, EntityDataSerializers.FLOAT);
    /** The id of its modifier, or nothing: clients draw the crown. */
    private static final EntityDataAccessor<String> DATA_MODIFIER = SynchedEntityData.defineId(KcEnemyEntity.class, EntityDataSerializers.STRING);

    protected static final double TARGET_RANGE = 48;
    /** Shot by a player, an enemy sees this far for a while, so nobody clears an open layer from out of its sight. */
    protected static final double PROVOKED_RANGE = 96;
    protected static final int PROVOKED_TICKS = 200;
    private @Nullable Modifier modifier;
    private int provokedUntil;
    private static final int RETARGET_INTERVAL = 10;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    /** Server: ticks spent in the current state. */
    protected int stateTicks;
    protected @Nullable Player target;
    private int retargetIn;
    private float lastKnownHealth = Float.NaN;
    private int deathTicks;
    /** What it looks at instead of the players, and for how long. */
    private @Nullable Entity lure;
    private int lured;
    /** A stand-in for a player that it hunts instead of them, and for how long. */
    private @Nullable Player bait;
    private int baited;

    // Client-only telegraph clock (smooth between synced values).
    private EnemyState clientLastState = EnemyState.SPAWNING;
    private int clientStateTicks;

    protected KcEnemyEntity(EntityType<? extends KcEnemyEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        this.xpReward = 0;
    }

    // ---------------------------------------------------------------- per-enemy hooks

    /** Who goes on for it once it is dead: the fight waits for them too. */
    public List<LivingEntity> heirs() {
        return List.of();
    }

    /** The attack name used in {@code telegraph_<attack>} / {@code attack_<attack>}. */
    protected abstract String attackName();

    /** True if {@code attack_<attack>} loops until the server stops it. */
    protected boolean attackAnimLoops() {
        return false;
    }

    /** The same for one attack of several. */
    protected boolean attackAnimLoops(String attack) {
        return attackAnimLoops();
    }

    /** True if the base controller should switch to {@code move} while the entity is moving. */
    protected boolean usesMoveAnim() {
        return false;
    }

    /** What the base controller loops while it isn't moving. */
    protected RawAnimation restAnimation() {
        return ANIM_IDLE;
    }

    /** Server, once per executed AI tick, in every state except SPAWNING and DYING. */
    protected abstract void tickState(EnemyState state, int ticks);

    /** Every attack with its own {@code telegraph_} and {@code attack_} animation. */
    protected List<String> attackNames() {
        return List.of(attackName());
    }

    protected int spawnDuration() {
        return EnemyTimings.SPAWN_ANIMATION;
    }

    /** Server, every tick before it has begun to spawn: true keeps it from beginning. */
    protected boolean holdsSpawn() {
        return false;
    }

    /** What the action controller holds for as long as this state lasts, or null for nothing. */
    protected @Nullable RawAnimation stateAnimation(EnemyState state) {
        return switch (state) {
            case SPAWNING -> ANIM_SPAWN;
            case DYING -> ANIM_DEATH;
            default -> null;
        };
    }

    public TelegraphShape telegraphShape() {
        return TelegraphShape.NONE;
    }

    /** Half the width of a LINE in blocks, or half the angle of a FAN in degrees. A FAN reaches {@link #telegraphLength}. */
    public float telegraphHalfWidth() {
        return 0.25f;
    }

    /** Client: where the telegraph starts. Its height is {@link #telegraphFloorY}. */
    public Vec3 telegraphOrigin(float partialTick) {
        return getPosition(partialTick);
    }

    /** Length of this enemy's telegraph in ticks. */
    public abstract int telegraphDuration();

    // ---------------------------------------------------------------- synced state

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, (byte) EnemyState.SPAWNING.ordinal());
        builder.define(DATA_STATE_TICKS, 0);
        builder.define(DATA_AIM_YAW, 0f);
        builder.define(DATA_TELEGRAPH_LENGTH, 0f);
        builder.define(DATA_FLOOR_Y, 0f);
        builder.define(DATA_MODIFIER, "");
    }

    public EnemyState getEnemyState() {
        return EnemyState.byId(this.entityData.get(DATA_STATE));
    }

    protected void setEnemyState(EnemyState state) {
        this.stateTicks = 0;
        this.entityData.set(DATA_STATE, (byte) state.ordinal());
        this.entityData.set(DATA_STATE_TICKS, 0);
        if (state == EnemyState.ATTACK && this.modifier != null) this.modifier.onAttack(this);
    }

    /** For a figure on a player's own screen that is in no world, such as in the hub's museum. */
    public void pose(EnemyState state) {
        setEnemyState(state);
    }

    /** Server only. Put one on with {@link Modifiers#put}. */
    public @Nullable Modifier modifier() {
        return this.modifier;
    }

    public void setModifier(@Nullable Modifier modifier) {
        this.modifier = modifier;
        this.entityData.set(DATA_MODIFIER, modifier == null ? "" : modifier.id());
    }

    /** On both sides. Empty without one. */
    public String modifierId() {
        return this.entityData.get(DATA_MODIFIER);
    }

    public float aimYaw() {
        return this.entityData.get(DATA_AIM_YAW);
    }

    public float telegraphLength() {
        return this.entityData.get(DATA_TELEGRAPH_LENGTH);
    }

    public float telegraphFloorY() {
        return this.entityData.get(DATA_FLOOR_Y);
    }

    /** Server: lock aim and publish what clients need to draw the telegraph. Never called again until the next attack. */
    protected void lockTelegraph(float aimYaw, float length, double floorY) {
        this.entityData.set(DATA_AIM_YAW, aimYaw);
        this.entityData.set(DATA_TELEGRAPH_LENGTH, length);
        this.entityData.set(DATA_FLOOR_Y, (float) floorY);
    }

    /** Client: 0..1 through the telegraph, smooth across frames. */
    public float telegraphProgress(float partialTick) {
        return Mth.clamp((this.clientStateTicks + partialTick) / Math.max(1, telegraphDuration()), 0f, 1f);
    }

    /** Client: ticks into the current telegraph (for end-of-telegraph flashing). */
    public float clientTelegraphTicks(float partialTick) {
        return this.clientStateTicks + partialTick;
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            EnemyState state = getEnemyState();
            int synced = this.entityData.get(DATA_STATE_TICKS);
            if (state != this.clientLastState) {
                this.clientLastState = state;
                this.clientStateTicks = synced;
            } else {
                this.clientStateTicks = Math.max(this.clientStateTicks + 1, synced);
            }
        }
    }

    @Override
    protected final void customServerAiStep() {
        EnemyState state = getEnemyState();
        if (state == EnemyState.SPAWNING && holdsSpawn()) return;
        this.stateTicks++;
        if (state == EnemyState.TELEGRAPH) {
            this.entityData.set(DATA_STATE_TICKS, this.stateTicks);
        }
        checkHealthDrop();
        if (state == EnemyState.DYING) return;
        if (state == EnemyState.SPAWNING) {
            if (this.stateTicks >= spawnDuration()) setEnemyState(EnemyState.IDLE);
            return;
        }
        updateTarget();
        if (this.lured > 0 && (state == EnemyState.IDLE || state == EnemyState.MOVE)) {
            stare();
        } else {
            tickState(state, this.stateTicks);
        }
        if (this.modifier != null) this.modifier.onTick(this);
    }

    // ---------------------------------------------------------------- targeting

    protected boolean isValidTarget(@Nullable Player player) {
        return player != null && player.isAlive() && !player.isSpectator() && player.level() == level()
                && CombatZones.isCombatZone(player);
    }

    /** The player it is after, or null. Server only. */
    public @Nullable Player huntedPlayer() {
        return this.target;
    }

    /** Nearest living non-spectator player, re-evaluated every 10 ticks; sticky unless another is clearly closer. */
    private void updateTarget() {
        if (!isValidTarget(this.target)) this.target = null;
        if (this.bait != null) {
            if (--this.baited > 0 && isValidTarget(this.bait)) {
                this.target = this.bait;
                return;
            }
            // Over: straight back to the players.
            if (this.target == this.bait) this.target = null;
            this.bait = null;
        }
        if (this.target != null && --this.retargetIn > 0) return;
        this.retargetIn = RETARGET_INTERVAL;
        if (!CombatZones.isCombatZone(level())) {
            this.target = null;
            return;
        }
        Player best = null;
        double range = tickCount < this.provokedUntil ? PROVOKED_RANGE : TARGET_RANGE;
        double bestSqr = range * range;
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            double d = distanceToSqr(player);
            if (d < bestSqr) {
                bestSqr = d;
                best = player;
            }
        }
        if (this.target != null && best != this.target) {
            double current = distanceToSqr(this.target);
            // Keep the current target unless the other one is at least 25% closer.
            if (current <= range * range && bestSqr > current * 0.5625) best = this.target;
        }
        this.target = best;
    }

    // ---------------------------------------------------------------- bait

    /**
     * For that long it hunts this stand-in as it would a player: walks at it and aims at it. The stand-in is in no world, so
     * nothing hits it. Bosses don't fall for it. It ends early once the stand-in is removed.
     *
     * @return whether it did
     */
    public boolean bait(Player standIn, int ticks) {
        if (this instanceof com.killclaude.enemy.boss.BossEntity || getEnemyState() == EnemyState.DYING) return false;
        this.bait = standIn;
        this.baited = ticks;
        return true;
    }

    // ---------------------------------------------------------------- distraction

    /**
     * For that long it only looks at the lure. Whoever is already attacking, or has something else going on, doesn't fall for it.
     *
     * @return whether it did
     */
    public boolean distract(Entity lure, int ticks) {
        if (getEnemyState() != EnemyState.IDLE && getEnemyState() != EnemyState.MOVE) return false;
        this.lure = lure;
        this.lured = ticks;
        return true;
    }

    protected boolean isDistracted() {
        return this.lured > 0;
    }

    /** Stands and looks. Its own clock stands still, so it takes up afterwards where it was. */
    private void stare() {
        this.stateTicks--;
        this.lured--;
        getNavigation().stop();
        setDeltaMovement(getDeltaMovement().multiply(0.5, 1, 0.5));
        if (this.lure == null || this.lure.isRemoved()) this.lured = 0;
        else faceYaw(yawOf(this.lure.getX() - getX(), this.lure.getZ() - getZ()));
        if (this.lured == 0) this.lure = null;
    }

    // ---------------------------------------------------------------- helpers

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new BodyNavigation(this, level);
    }

    /**
     * The body is drawn the way it faces. Minecraft's own lets the body of a mob that turns on the spot trail far behind,
     * and then the back a player sees isn't the back that counts.
     */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = getYRot();
            }
        };
    }

    protected void faceYaw(float yaw) {
        setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    /** Minecraft yaw (degrees) of the horizontal direction (dx, dz). */
    public static float yawOf(double dx, double dz) {
        return (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
    }

    /** Horizontal unit vector for a Minecraft yaw. */
    public static Vec3 dirOfYaw(float yaw) {
        float rad = yaw * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(rad), 0, Mth.cos(rad));
    }

    /** Top of the first collidable block at or below (x, y, z), or NaN if none within {@code depth}. */
    protected double findFloorY(double x, double y, double z, double depth) {
        BlockHitResult hit = level().clip(new ClipContext(new Vec3(x, y, z), new Vec3(x, y - depth, z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS ? Double.NaN : SableBridge.toWorld(level(), hit.getLocation()).y;
    }

    /** Floor under this entity, falling back to its own feet if nothing is found. */
    protected double floorBelow() {
        double y = findFloorY(getX(), getY() + 0.5, getZ(), 8);
        return Double.isNaN(y) ? getY() : y;
    }

    protected void triggerAction(String animName) {
        triggerAnim(CTRL_ACTION, animName);
    }

    protected void playEnemySound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, getSoundSource(), volume, pitch);
    }

    // ---------------------------------------------------------------- damage, death

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean applied = super.hurt(source, amount);
        if (applied && !level().isClientSide) {
            onDamaged();
            if (this.modifier != null && isAlive()) this.modifier.onHurt(this, source, amount);
            if (source.getEntity() instanceof Player) this.provokedUntil = tickCount + PROVOKED_TICKS;
        }
        return applied;
    }

    /** Fallback for damage applied without hurt() (direct setHealth). */
    private void checkHealthDrop() {
        float health = getHealth();
        if (!Float.isNaN(this.lastKnownHealth) && health < this.lastKnownHealth - 0.01f) onDamaged();
        this.lastKnownHealth = health;
    }

    private void onDamaged() {
        this.lastKnownHealth = getHealth();
        if (isAlive() && flinches()) triggerAnim(CTRL_HURT, "hurt");
    }

    /** Whether a hit plays {@code hurt} now. That animation moves the whole body, so it is left out where a state holds a pose. */
    protected boolean flinches() {
        return true;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        enterDying();
    }

    private void enterDying() {
        if (!level().isClientSide && getEnemyState() != EnemyState.DYING) {
            setEnemyState(EnemyState.DYING);
            getNavigation().stop();
            triggerAction("death");
            playEnemySound(KcSounds.ENEMY_OFF.value(), 0.5f, 0.9f + getRandom().nextFloat() * 0.2f);
            if (this.modifier != null) this.modifier.onDeath(this);
        }
    }

    /** Replaces the vanilla 20-tick topple-and-poof: play {@code death}, then pop. */
    @Override
    protected void tickDeath() {
        // Also covers health zeroed without die() being called.
        enterDying();
        this.deathTicks++;
        if (!level().isClientSide && this.deathTicks >= EnemyTimings.DEATH_ANIMATION && !isRemoved()) {
            if (level() instanceof ServerLevel server) {
                double cy = getY() + getBbHeight() * 0.5;
                float spread = getBbWidth() * 0.35f;
                server.sendParticles(ParticleTypes.POOF, getX(), cy, getZ(), 8, spread, spread, spread, 0.03);
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), cy, getZ(), 10, spread, spread, spread, 0.25);
            }
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void checkDespawn() {
        // Never despawns: the room / arena owns enemy lifetime.
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    private EnemyVoice voice() {
        return EnemyVoice.of(BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath());
    }

    /** The bigger, the deeper. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * Mth.clamp(1.25f - 0.2f * getBbWidth(), 0.7f, 1.15f);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return voice().hurt();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return voice().death();
    }

    // ---------------------------------------------------------------- save

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("KcSpawned", getEnemyState() != EnemyState.SPAWNING);
        if (this.modifier != null) tag.putString("KcModifier", this.modifier.id());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // Mid-attack state is not saved: a reloaded enemy starts over from IDLE.
        if (tag.getBoolean("KcSpawned")) setEnemyState(EnemyState.IDLE);
        setModifier(Modifiers.get(tag.getString("KcModifier")));
    }

    // ---------------------------------------------------------------- GeckoLib

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, CTRL_BASE, 3, this::baseAnimation));
        // No transition blend on the action controller: the telegraph animation must start on the tick it is triggered.
        AnimationController<KcEnemyEntity> action = new AnimationController<>(this, CTRL_ACTION, 0, this::actionAnimation);
        for (String name : attackNames()) {
            String telegraph = "telegraph_" + name, attack = "attack_" + name;
            action.triggerableAnim(telegraph, RawAnimation.begin().thenPlayAndHold(telegraph));
            action.triggerableAnim(attack, attackAnimLoops(name) ? RawAnimation.begin().thenLoop(attack) : RawAnimation.begin().thenPlay(attack));
        }
        controllers.add(action.triggerableAnim("death", ANIM_DEATH));
        controllers.add(new AnimationController<KcEnemyEntity>(this, CTRL_HURT, 0, state -> PlayState.STOP)
                .triggerableAnim("hurt", ANIM_HURT));
    }

    private PlayState baseAnimation(AnimationState<KcEnemyEntity> state) {
        return state.setAndContinue(usesMoveAnim() && state.isMoving() ? ANIM_MOVE : restAnimation());
    }

    private PlayState actionAnimation(AnimationState<KcEnemyEntity> state) {
        RawAnimation held = stateAnimation(getEnemyState());
        return held == null ? PlayState.STOP : state.setAndContinue(held);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public boolean isLaunchable() {
        Enemy<?> entry = EnemyEntities.of(getType());
        return entry != null && entry.has(Tag.LAUNCHABLE);
    }
}
