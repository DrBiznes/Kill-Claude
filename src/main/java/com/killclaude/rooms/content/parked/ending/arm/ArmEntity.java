package com.killclaude.rooms.content.parked.ending.arm;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.parked.ending.EndingModule;
import com.killclaude.rooms.content.parked.ending.boss.ActorEntity;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity.Falls;
import com.killclaude.rooms.content.parked.ending.boss.HazardEntity.Kind;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * One of the mech's arms (docs/FINALE.md §2, §4). It comes down on a white strip, lies there as a ramp for a while, and lifts
 * again. Its hit box is the lock at the shoulder, which can only be hurt while the arm lies.
 */
public final class ArmEntity extends ActorEntity {
    /** Along the floor and up. */
    public static final double LENGTH = 24, RISE = 12, WIDTH = 4;
    public static final int WARN = 40, FALL = 5, REST = 210, LIFT = 20, WAIT = 50, FIST = 22;
    private static final int SHAKE_AT = 70, SHAKE = 13;
    private static final double STRIP = 5, DAMAGE = 7, FIST_DAMAGE = 6, FIST_WIDE = 3.2;
    private static final float BELOW = 0.35f;

    public enum State { WAITING, WARNING, FALLING, RESTING, LIFTING }

    private final Map<BlockPos, BlockState> laid = new HashMap<>();
    /** How it changes a block: in a run the level has to know. */
    private @Nullable BiConsumer<BlockPos, BlockState> set;
    private Vec3 shoulder = Vec3.ZERO;
    private State state = State.WAITING;
    private int ticks;
    private float middle, spread = 180;
    private float lock, lockFull;
    private boolean locked = true, shakes;
    /** Slams by itself, for the playground. */
    private boolean alone;
    private @Nullable Runnable broken;

    public ArmEntity(EntityType<? extends ArmEntity> type, Level level) {
        super(type, level);
    }

    /**
     * @param foot   on the floor under its shoulder
     * @param middle the way it mostly looks
     * @param spread how far it turns to either side, in degrees
     */
    public static ArmEntity spawn(ServerLevel level, Vec3 foot, float middle, float spread, float lock) {
        ArmEntity arm = new ArmEntity(EndingModule.ARM.get(), level);
        arm.shoulder = foot.add(0, RISE, 0);
        arm.middle = middle;
        arm.spread = spread;
        arm.cast("mecha_grok_arm", 2, 4.4f, 3, arm.shoulder, middle);
        arm.lock(lock);
        level.addFreshEntity(arm);
        return arm;
    }

    public ArmEntity alone() {
        this.alone = true;
        return this;
    }

    public ArmEntity blocks(BiConsumer<BlockPos, BlockState> set) {
        this.set = set;
        return this;
    }

    /** A new lock on it, that takes so much. */
    public void lock(float strength) {
        this.lock = this.lockFull = strength;
        this.locked = true;
        over("");
        show("lock");
    }

    public boolean isLocked() {
        return this.locked;
    }

    /** 1 is whole. */
    public float lockLeft() {
        return this.locked ? this.lock / this.lockFull : 0;
    }

    public void onBroken(Runnable broken) {
        this.broken = broken;
    }

    /** It shakes once while it lies there, and whoever stands on it then falls off: jump. */
    public void shakes(boolean shakes) {
        this.shakes = shakes;
    }

    public State state() {
        return this.state;
    }

    public boolean isFree() {
        return this.state == State.WAITING;
    }

    /** From the hand on the floor to the shoulder. */
    public FirmRamp ramp() {
        return new FirmRamp(this.shoulder.add(Vec3.directionFromRotation(0, getYRot()).scale(LENGTH)).subtract(0, RISE, 0), this.shoulder, WIDTH);
    }

    public boolean carries(ServerPlayer player) {
        FirmRamp ramp = ramp();
        return this.state == State.RESTING && ramp.covers(player.position(), 0.6) && player.getY() > ramp.height(player.position()) - 1;
    }

    // ---------------------------------------------------------------- what it does

    private void aim(Vec3 at) {
        Vec3 to = at.subtract(this.shoulder);
        float want = (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG);
        face(this.middle + Mth.clamp(Mth.wrapDegrees(want - this.middle), -this.spread, this.spread));
    }

    /** Down on somebody. It doesn't follow them once it has begun. */
    public void slam(Vec3 at) {
        if (!isFree()) return;
        aim(at);
        state(State.WARNING);
        play("raise");
        HazardEntity.spawn(this, Kind.STRIP, this.shoulder.subtract(0, RISE, 0), getYRot(), new Vector3f((float) LENGTH, (float) STRIP, WARN + FALL), new Vector3f(), "mech_slam", 0);
        sound(ramp().foot(), SoundEvents.PISTON_CONTRACT, 3, 0.5f);
    }

    /** A blow with the closed hand, no further out than it reaches. */
    public void fist(Vec3 at) {
        if (!isFree()) return;
        aim(at);
        play("telegraph_fist", FIST - 2, "attack_fist");
        Vec3 floor = this.shoulder.subtract(0, RISE, 0), to = at.subtract(floor).multiply(1, 0, 1);
        Vec3 spot = floor.add(to.scale(Math.min(1, LENGTH / Math.max(1, to.length()))));
        HazardEntity.spawn(this, Kind.DISC, spot, 0, new Vector3f((float) FIST_WIDE, FIST, Falls.FIST.ordinal()), new Vector3f(), "mech_fist", FIST_DAMAGE).then(() -> {
            sound(spot, SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 0.8f);
            dust((ServerLevel) level(), spot, 30);
        });
        sound(SoundEvents.PISTON_CONTRACT, 2, 0.8f);
    }

    /** Lets go of whatever it does, at once. */
    public void drop() {
        if (level() instanceof ServerLevel level) {
            if (this.state == State.RESTING) rise(level);
            else clear(level);
        }
    }

    private void state(State state) {
        this.state = state;
        this.ticks = 0;
        boolean open = state == State.RESTING && this.locked;
        open(open);
        onHit(open ? this::hitLock : null);
        solid(open);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        this.ticks++;
        setPos(this.shoulder);
        switch (this.state) {
            case WAITING -> {
                if (!this.alone || this.ticks < WAIT || !this.locked) return;
                ServerPlayer near = level.players().stream().filter(p -> !p.isSpectator() && p.isAlive() && p.position().distanceTo(this.shoulder) < LENGTH * 2)
                        .min(java.util.Comparator.comparingDouble(p -> p.position().distanceTo(this.shoulder))).orElse(null);
                if (near != null) slam(near.position());
            }
            case WARNING -> {
                if (this.ticks < WARN) return;
                state(State.FALLING);
                play("slam");
            }
            case FALLING -> {
                if (this.ticks >= FALL) land(level);
            }
            case RESTING -> {
                if (this.shakes && this.ticks == SHAKE_AT) {
                    play("shake", 16, "rest");
                    sound(ramp().foot().lerp(this.shoulder, 0.5), SoundEvents.CHAIN_BREAK, 3, 0.6f);
                }
                if (this.shakes && this.ticks == SHAKE_AT + SHAKE) shake(level);
                if (this.ticks >= REST) rise(level);
            }
            case LIFTING -> {
                if (this.ticks < LIFT) return;
                state(State.WAITING);
                play("idle");
            }
        }
    }

    private void land(ServerLevel level) {
        FirmRamp ramp = ramp();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !ramp.covers(player.position(), (STRIP - WIDTH) / 2) || player.getY() > ramp.height(player.position()) + 0.5 || player.getY() < ramp.foot().y - 2) continue;
            Vec3 side = side(ramp, player);
            strike(player, KcIds.id("mech_slam"), DAMAGE, Vec3.ZERO);
            if (ramp.height(player.position()) < player.getY() + 2.2) {
                // Where the arm is too low to stand under, they are beside it now and not in it.
                Vec3 beside = player.position().add(side.scale(WIDTH / 2 + 1.2 - Math.abs(ramp.aside(player.position()))));
                if (level.noCollision(player, player.getBoundingBox().move(beside.subtract(player.position())))) player.teleportTo(beside.x, beside.y, beside.z);
            }
            push(player, side.scale(0.8).add(0, 0.35, 0));
        }
        this.laid.putAll(ramp.lay(level::getBlockState, this::set));
        state(State.RESTING);
        play("rest");
        sound(ramp.foot(), SoundEvents.GENERIC_EXPLODE.value(), 3, 0.6f);
        for (int i = 0; i < 12; i++) dust(level, ramp.foot().lerp(this.shoulder.subtract(0, RISE, 0), i / 12.0), 14);
    }

    /** Out to the side they are nearer to. */
    private static Vec3 side(FirmRamp ramp, ServerPlayer player) {
        Vec3 up = ramp.top().subtract(ramp.foot()).multiply(1, 0, 1).normalize();
        return new Vec3(up.z, 0, -up.x).scale(ramp.aside(player.position()) >= 0 ? 1 : -1);
    }

    private void shake(ServerLevel level) {
        FirmRamp ramp = ramp();
        for (ServerPlayer player : level.players()) {
            if (carries(player) && player.onGround() && !player.isSpectator()) push(player, side(ramp, player).scale(0.9).add(0, 0.45, 0));
        }
    }

    /** Whoever stands on it is thrown up a little, back the way they came. */
    private void rise(ServerLevel level) {
        Vec3 back = Vec3.directionFromRotation(0, getYRot()).scale(0.5);
        for (ServerPlayer player : level.players()) if (carries(player) && !player.isSpectator()) push(player, back.add(0, 0.6, 0));
        clear(level);
        state(State.LIFTING);
        play("lift");
        sound(ramp().foot(), SoundEvents.PISTON_EXTEND, 3, 0.5f);
    }

    private static void push(ServerPlayer player, Vec3 way) {
        player.setDeltaMovement(way);
        player.hurtMarked = true;
    }

    private float hitLock(DamageSource source, float amount) {
        if (!this.locked) return 0;
        // It can be shot from the yard, but whoever runs up does three times as much.
        if (source.getEntity() != null && source.getEntity().getY() < getY() - RISE * 0.6) amount *= BELOW;
        this.lock -= amount;
        if (this.lock > 0) return amount;
        this.locked = false;
        over("clamp_open");
        hide("lock");
        ((ServerLevel) level()).sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1, getZ(), 6, 1.2, 0.8, 1.2, 0);
        sound(SoundEvents.TRIAL_SPAWNER_OMINOUS_ACTIVATE, 2, 0.7f);
        // It stays down for a moment longer, so that nobody falls at the very moment they win.
        state(State.RESTING);
        this.ticks = REST - 30;
        if (this.broken != null) this.broken.run();
        return amount;
    }

    // ---------------------------------------------------------------- blocks and dust

    private void set(BlockPos at, BlockState state) {
        if (this.set != null) this.set.accept(at, state);
        else level().setBlock(at, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private void clear(ServerLevel level) {
        FirmRamp.lift(this.laid, level::getBlockState, this::set);
    }

    private static void dust(ServerLevel level, Vec3 at, int count) {
        BlockState ground = level.getBlockState(BlockPos.containing(at).below());
        if (!ground.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.2, at.z, count, 1.8, 0.1, 1.8, 0.2);
    }

    private void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        level().playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && level() instanceof ServerLevel level) clear(level);
        super.remove(reason);
    }
}
