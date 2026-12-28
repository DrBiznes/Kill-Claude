package com.killclaude.ending.arm;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.ending.EndingModule;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The mech's arm, on its own for now (docs/FINALE.md §2, §4). It comes down on a white strip, lies there as a ramp for a while,
 * and lifts again. Its hit box is the clamp at the shoulder, which can only be hurt while the arm lies.
 */
public final class ArmEntity extends Mob {
    /** Along the floor and up. */
    public static final double LENGTH = 24, RISE = 12, WIDTH = 4;
    public static final int WARN = 40, FALL = 6, REST = 180, LIFT = 24, WAIT = 50;
    private static final double STRIP = 5, DAMAGE = 8;
    private static final int CLAMP = 120;

    public enum State { WAITING, WARNING, FALLING, RESTING, LIFTING, BROKEN }

    private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(ArmEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> DATA_WAY = SynchedEntityData.defineId(ArmEntity.class, EntityDataSerializers.FLOAT);

    private final Map<BlockPos, BlockState> laid = new HashMap<>();
    private Vec3 shoulder = Vec3.ZERO;
    private int ticks;
    /** Client: when the state last changed. */
    private int since;
    private float middle, spread = 180;

    public ArmEntity(EntityType<? extends ArmEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, CLAMP).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    /**
     * @param foot   on the floor under its shoulder
     * @param middle the way it mostly looks
     * @param spread how far it turns to either side, in degrees
     */
    public static ArmEntity spawn(ServerLevel level, Vec3 foot, float middle, float spread) {
        ArmEntity arm = new ArmEntity(EndingModule.ARM.get(), level);
        arm.shoulder = foot.add(0, RISE, 0);
        arm.middle = middle;
        arm.spread = spread;
        arm.entityData.set(DATA_WAY, middle);
        arm.setPos(arm.shoulder);
        level.addFreshEntity(arm);
        return arm;
    }

    public State state() {
        return State.values()[Mth.clamp(this.entityData.get(DATA_STATE), 0, State.values().length - 1)];
    }

    /** Where the hand points, as a yaw. */
    public float way() {
        return this.entityData.get(DATA_WAY);
    }

    /** Client: ticks since it began what it is doing. */
    public float since(float partialTick) {
        return this.tickCount - this.since + partialTick;
    }

    /** From the hand on the floor to the shoulder. */
    public FirmRamp ramp() {
        Vec3 up = level().isClientSide ? position() : this.shoulder;
        return new FirmRamp(up.add(Vec3.directionFromRotation(0, way()).scale(LENGTH)).subtract(0, RISE, 0), up, WIDTH);
    }

    /** How far down it is: 0 is raised, 1 lies on the floor. */
    public float down(float partialTick) {
        float t = since(partialTick);
        return switch (state()) {
            case WAITING, BROKEN -> 0;
            // It draws back a little first.
            case WARNING -> -0.12f * Mth.clamp(t / WARN, 0, 1);
            case FALLING -> Mth.lerp(Mth.square(Mth.clamp(t / FALL, 0, 1)), -0.12f, 1);
            case RESTING -> 1;
            case LIFTING -> 1 - Mth.sin(Mth.clamp(t / LIFT, 0, 1) * Mth.HALF_PI);
        };
    }

    private void state(State state) {
        this.ticks = 0;
        this.entityData.set(DATA_STATE, (byte) state.ordinal());
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel level)) return;
        this.ticks++;
        setPos(this.shoulder);
        switch (state()) {
            case WAITING -> {
                if (this.ticks >= WAIT) aim(level);
            }
            case WARNING -> {
                if (this.ticks >= WARN) state(State.FALLING);
            }
            case FALLING -> {
                if (this.ticks >= FALL) land(level);
            }
            case RESTING -> {
                if (this.ticks >= REST) rise(level, State.LIFTING);
            }
            case LIFTING -> {
                if (this.ticks >= LIFT) state(State.WAITING);
            }
            case BROKEN -> {
                if (this.ticks >= LIFT) discard();
            }
        }
    }

    /** At whoever is nearest, and it doesn't follow them afterwards. */
    private void aim(ServerLevel level) {
        ServerPlayer target = null;
        for (ServerPlayer player : level.players()) {
            double far = player.position().distanceTo(this.shoulder);
            if (player.isSpectator() || !player.isAlive() || far > LENGTH * 2) continue;
            if (target == null || far < target.position().distanceTo(this.shoulder)) target = player;
        }
        if (target == null) return;
        Vec3 to = target.position().subtract(this.shoulder);
        float want = (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG);
        this.entityData.set(DATA_WAY, this.middle + Mth.clamp(Mth.wrapDegrees(want - this.middle), -this.spread, this.spread));
        state(State.WARNING);
        sound(ramp().foot(), SoundEvents.PISTON_CONTRACT, 3, 0.5f);
    }

    private void land(ServerLevel level) {
        FirmRamp ramp = ramp();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !under(ramp, player.position()) || player.getY() > ramp.height(player.position()) + 0.5) continue;
            Vec3 way = Vec3.directionFromRotation(0, way()), side = new Vec3(way.z, 0, -way.x);
            // Out to the side they are nearer to. Left of the ramp is the other way round, seen from the hand.
            side = side.scale(ramp.aside(player.position()) > 0 ? -1 : 1);
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("mech_slam"), DamageEvent.Kind.AREA, DAMAGE).noCrit());
            if (ramp.covers(player.position(), 0.5) && ramp.height(player.position()) < player.getY() + 2) {
                // Where the arm is too low to stand under, they are beside it now and not in it.
                double off = WIDTH / 2 + 1.2 - Math.abs(ramp.aside(player.position()));
                Vec3 beside = player.position().add(side.scale(off));
                if (level.noCollision(player, player.getBoundingBox().move(beside.subtract(player.position())))) player.teleportTo(beside.x, beside.y, beside.z);
            }
            player.setDeltaMovement(side.scale(0.8).add(0, 0.35, 0));
            player.hurtMarked = true;
        }
        this.laid.putAll(ramp.lay(level::getBlockState, (at, state) -> level.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)));
        state(State.RESTING);
        sound(ramp.foot(), SoundEvents.GENERIC_EXPLODE.value(), 3, 0.6f);
        for (int i = 0; i < 12; i++) {
            Vec3 at = ramp.foot().lerp(new Vec3(ramp.top().x, ramp.foot().y, ramp.top().z), i / 12.0);
            BlockState ground = level.getBlockState(BlockPos.containing(at).below());
            if (!ground.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.2, at.z, 14, 1.8, 0.1, 1.8, 0.2);
        }
    }

    private static boolean under(FirmRamp ramp, Vec3 at) {
        return ramp.covers(at, (STRIP - WIDTH) / 2);
    }

    /** Whoever stands on it is thrown up a little, back the way they came. */
    private void rise(ServerLevel level, State next) {
        FirmRamp ramp = ramp();
        Vec3 back = Vec3.directionFromRotation(0, way()).scale(0.5);
        for (ServerPlayer player : level.players()) {
            if (!ramp.covers(player.position(), 0.5) || Math.abs(player.getY() - ramp.height(player.position())) > 1.5) continue;
            player.setDeltaMovement(back.add(0, 0.6, 0));
            player.hurtMarked = true;
        }
        clear(level);
        state(next);
        sound(ramp.foot(), SoundEvents.PISTON_EXTEND, 3, 0.5f);
    }

    private void clear(ServerLevel level) {
        FirmRamp.lift(this.laid, level::getBlockState, (at, state) -> level.setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (!(level() instanceof ServerLevel level) || state() != State.RESTING) return false;
        if (getHealth() > amount) {
            setHealth(getHealth() - amount);
            this.hurtTime = this.hurtDuration = 6;
            level.broadcastDamageEvent(this, source);
            sound(position(), SoundEvents.ANVIL_LAND, 0.6f, 1.2f);
            return true;
        }
        setHealth(1);
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.5, getZ(), 8, 1.2, 1.2, 1.2, 0);
        sound(position(), SoundEvents.TRIAL_SPAWNER_OMINOUS_ACTIVATE, 2, 0.7f);
        rise(level, State.BROKEN);
        return true;
    }

    private void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        level().playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && level() instanceof ServerLevel level) clear(level);
        super.remove(reason);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STATE.equals(key)) this.since = this.tickCount;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, (byte) 0);
        builder.define(DATA_WAY, 0f);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(LENGTH + 4);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    protected void registerGoals() {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {}

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public @Nullable SoundEvent getAmbientSound() {
        return null;
    }
}
