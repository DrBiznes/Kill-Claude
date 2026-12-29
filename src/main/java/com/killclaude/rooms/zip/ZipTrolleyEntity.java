package com.killclaude.rooms.zip;

import com.killclaude.physics.rope.RopeCurve;
import com.killclaude.rooms.level.Site;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The trolley of a zipline. It waits at the top with its bar in reach; whoever clicks it, or the yellow block on the post, hangs
 * on and rides down. It starts slowly, gets faster the steeper the line is, and brakes before the far post. Sneaking lets go, with
 * the speed it had.
 *
 * <p>Both sides work out where it is from the line and the ticks since it left, so its position is never sent and the ride is
 * smooth. A trolley that has left doesn't come back: the level hangs up a new one.
 */
public final class ZipTrolleyEntity extends Entity {
    /** The line it runs on, and whether it has left. */
    private static final EntityDataAccessor<CompoundTag> LINE = SynchedEntityData.defineId(ZipTrolleyEntity.class, EntityDataSerializers.COMPOUND_TAG);
    /** From the cable down to the rider's feet, and down to where the entity itself is, so that its box is round the bar. */
    public static final double HANG = 2.85, BELOW = 1.0;
    /** Blocks a tick. */
    private static final double START = 0.25, SLOWEST = 0.3;

    private @Nullable Vec3 a, b;
    private double sag, t0, t1;
    private boolean riding;
    private double dist, speed = START;
    /** Server: the ride ended at the post, so letting go adds nothing. */
    private boolean arrived;

    public ZipTrolleyEntity(EntityType<? extends ZipTrolleyEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
        setNoGravity(true);
    }

    /** One that waits. All in the world's coordinates; {@code t0} and {@code t1} are where on the cable a ride starts and ends, 0 to 1. */
    public static ZipTrolleyEntity hang(ServerLevel level, Vec3 a, Vec3 b, double sag, double t0, double t1) {
        ZipTrolleyEntity made = new ZipTrolleyEntity(ZipModule.TROLLEY.get(), level);
        CompoundTag tag = new CompoundTag();
        tag.putDouble("ax", a.x);
        tag.putDouble("ay", a.y);
        tag.putDouble("az", a.z);
        tag.putDouble("bx", b.x);
        tag.putDouble("by", b.y);
        tag.putDouble("bz", b.z);
        tag.putDouble("sag", sag);
        tag.putDouble("t0", t0);
        tag.putDouble("t1", t1);
        made.entityData.set(LINE, tag);
        made.read();
        made.place();
        made.addTag(Site.RUN_TAG);
        level.addFreshEntity(made);
        return made;
    }

    private void read() {
        CompoundTag tag = entityData.get(LINE);
        if (!tag.contains("sag")) return;
        a = new Vec3(tag.getDouble("ax"), tag.getDouble("ay"), tag.getDouble("az"));
        b = new Vec3(tag.getDouble("bx"), tag.getDouble("by"), tag.getDouble("bz"));
        sag = tag.getDouble("sag");
        t0 = tag.getDouble("t0");
        t1 = tag.getDouble("t1");
        boolean left = tag.getBoolean("riding");
        if (left && !riding) {
            dist = 0;
            speed = START;
        }
        riding = left;
        setYRot((float) Math.toDegrees(Math.atan2(-(b.x - a.x), b.z - a.z)));
    }

    public boolean riding() {
        return riding;
    }

    /** Where along the cable it is, 0 to 1. */
    private double along() {
        return a == null ? 0 : Math.min(t1, t0 + dist / a.distanceTo(b));
    }

    /** The point of the cable it hangs on. Null on a client that has not been told yet. */
    public @Nullable Vec3 onCable(float partialTick) {
        if (a == null) return null;
        double back = riding ? speed * (1 - partialTick) / a.distanceTo(b) : 0;
        return RopeCurve.at(a, b, sag, Math.max(t0, along() - back));
    }

    /** Which way the cable goes, as a length of one. */
    public Vec3 way() {
        return a == null ? new Vec3(0, 0, 1) : b.subtract(a).normalize();
    }

    private void place() {
        Vec3 at = onCable(1);
        if (at != null) setPos(at.x, at.y - BELOW, at.z);
    }

    /** Faster the steeper it is, and slow again for the last few blocks. The same on both sides, tick for tick. */
    private void advance() {
        double far = a.distanceTo(b), slope = Math.max(0, (a.y - b.y) / far);
        speed = Math.min(Math.min(1.5, 0.75 + 0.9 * slope), speed + 0.012 + 0.05 * slope);
        double left = (t1 - t0) * far - dist;
        speed = Math.min(speed, Math.max(SLOWEST, left * 0.14));
        dist += speed;
    }

    /** Takes somebody along. */
    public void ride(ServerPlayer player) {
        if (riding || a == null || player.isPassenger()) return;
        CompoundTag tag = entityData.get(LINE).copy();
        tag.putBoolean("riding", true);
        entityData.set(LINE, tag);
        read();
        if (!player.startRiding(this, true)) {
            discard();
            return;
        }
        level().playSound(null, blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1f, 0.7f);
        level().playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_ELYTRA.value(), SoundSource.PLAYERS, 1f, 0.8f);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (riding) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) ride(server);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isPickable() {
        return !riding;
    }

    @Override
    public void tick() {
        super.tick();
        if (a == null) read();
        if (a == null) return;
        if (!riding) {
            place();
            return;
        }
        advance();
        place();
        if (level().isClientSide) return;
        if (!(getFirstPassenger() instanceof ServerPlayer rider)) {
            discard();
            return;
        }
        rider.resetFallDistance();
        Vec3 at = position().add(0, BELOW, 0);
        ServerLevel level = (ServerLevel) level();
        if (speed > 0.6 && tickCount % 2 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 2, 0.05, 0.05, 0.05, 0.4);
        if (tickCount % 5 == 0) level.playSound(null, at.x, at.y, at.z, SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.5f, (float) (0.9 + speed * 0.7));
        if (tickCount % 12 == 0) level.playSound(null, at.x, at.y, at.z, SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, (float) Math.min(0.5, speed * 0.25), (float) (0.8 + speed * 0.5));
        if (along() >= t1) arrive(rider);
    }

    /** At the far post: put down under the cable, with a step's worth of the way they came. */
    private void arrive(ServerPlayer rider) {
        arrived = true;
        Vec3 at = position().add(0, BELOW - HANG, 0), on = way().scale(0.25);
        rider.stopRiding();
        // Before the push below: a client that still thinks it rides throws the speed away.
        rider.connection.send(new ClientboundSetPassengersPacket(this));
        rider.teleportTo(at.x, at.y, at.z);
        rider.setDeltaMovement(on.x, 0, on.z);
        rider.hurtMarked = true;
        rider.resetFallDistance();
        level().playSound(null, rider.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.8f, 1.1f);
        discard();
    }

    /** They let go on the way: they fly on as fast as they hung. */
    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (level().isClientSide || arrived || !riding || !(passenger instanceof ServerPlayer rider)) return;
        Vec3 on = way().scale(speed);
        rider.connection.send(new ClientboundSetPassengersPacket(this));
        rider.setDeltaMovement(on.x, Math.max(on.y, -0.2), on.z);
        rider.hurtMarked = true;
        rider.resetFallDistance();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        // A player is held 0.6 above the feet.
        return new Vec3(0, BELOW - HANG + 0.6, 0);
    }

    /** They hang, and don't sit. */
    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return passenger.position();
    }

    /** Whatever the server says about the position is older than what we work out here. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {}

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LINE, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (LINE.equals(key)) read();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
