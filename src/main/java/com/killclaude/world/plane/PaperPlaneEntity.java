package com.killclaude.world.plane;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A paper plane that carries one. It waits on its pad until somebody clicks it. They lift it over their head and hang from its fold,
 * it is thrown straight off the deck, and then it goes where its rider looks ({@link PlaneFlight}). In the air its place is its rider's
 * feet, and it is as tall as the two of them, so that the rider's legs meet the ground and not only the paper. It moves on the rider's own client, as a boat does, so that steering is not a
 * tick behind. Where it touches anything it is paper again and its rider stands there. Nothing can hurt it.
 */
public final class PaperPlaneEntity extends Entity {
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(PaperPlaneEntity.class, EntityDataSerializers.BOOLEAN);
    /** From its rider's feet up to the plane, which they hold over their head. */
    public static final float HANG = 1.78f;
    private static final EntityDimensions CARRYING = EntityDimensions.scalable(1.3f, HANG + 0.6f);
    /** Ticks after the throw in which touching the deck ends nothing, and in which it goes straight whatever its rider looks at. */
    private static final int GRACE = 12, STRAIGHT = 16, STILL = 8;
    /** While it waits it is as wide as it looks, so that a click on a wing counts. */
    private static final EntityDimensions WAITING = EntityDimensions.scalable(2.6f, 0.8f);

    private double speed = PlaneFlight.LAUNCH;
    /** Ticks it has been steered, on the side that steers it. */
    private int age;
    /** Server: ticks since it was thrown. */
    private int aloft;
    private int steps;
    private double toX, toY, toZ;
    private float toYaw, toPitch;
    /** Client: how far it leans into a turn, now and a tick ago. */
    public float roll, rollO;
    /** Client: how far it has been lifted over its rider's head, now and a tick ago. */
    public float lift, liftO;
    /** Where it waited. Whoever leaves the game in the air wakes up there. */
    private @Nullable Vec3 from;
    private boolean over;
    /** Server: where it was a few ticks ago, and whether it has hardly moved since. */
    private @Nullable Vec3 was;
    private boolean stuck;

    public PaperPlaneEntity(EntityType<? extends PaperPlaneEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        blocksBuilding = true;
    }

    /** A plane that waits on a pad. */
    public static PaperPlaneEntity park(ServerLevel level, Planes.Pad pad) {
        PaperPlaneEntity plane = new PaperPlaneEntity(PlaneModule.PLANE.get(), level);
        plane.moveTo(pad.at().x, pad.at().y, pad.at().z, pad.yaw(), 0);
        plane.refreshDimensions();
        level.addFreshEntity(plane);
        return plane;
    }

    public boolean isFlying() {
        return entityData.get(FLYING);
    }

    public double speed() {
        return speed;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (isFlying() || player.isSecondaryUseActive()) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        return player instanceof ServerPlayer rider && board(rider) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    /** Sits them in it and throws it. @return whether they are on their way */
    public boolean board(ServerPlayer rider) {
        if (isFlying() || rider.isSpectator() || rider.getVehicle() == this) return false;
        rider.stopRiding();
        from = position();
        if (!rider.startRiding(this, true)) return false;
        entityData.set(FLYING, true);
        refreshDimensions();
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.7f, 1.3f);
        ((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 10, 0.5, 0.1, 0.5, 0.04);
        return true;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return isFlying() && getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    public void tick() {
        super.tick();
        rollO = roll;
        liftO = lift;
        if (isFlying() && getFirstPassenger() instanceof Player rider && isControlledByLocalInstance()) {
            steps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
            // Against something it keeps pressing on, until the server says that the flight is over.
            fly(rider.getYRot(), rider.getXRot());
        } else if (steps > 0) {
            double part = 1.0 / steps--;
            setPos(Mth.lerp(part, getX(), toX), Mth.lerp(part, getY(), toY), Mth.lerp(part, getZ(), toZ));
            setRot(getYRot() + Mth.wrapDegrees(toYaw - getYRot()) * (float) part, Mth.lerp((float) part, getXRot(), toPitch));
        }
        if (level().isClientSide) {
            roll += (Mth.clamp(Mth.wrapDegrees(getYRot() - yRotO) * 8, -38, 38) - roll) * 0.2f;
            lift = isFlying() ? Math.min(HANG, lift + HANG / 4) : 0;
            return;
        }
        if (!isFlying()) return;
        if (!(getFirstPassenger() instanceof LivingEntity rider)) {
            crumple();
            return;
        }
        aloft++;
        rider.resetFallDistance();
        // Over the game's own hint, which only says that sneaking lets you out.
        if (aloft == 5 && rider instanceof ServerPlayer player) player.displayClientMessage(Component.translatable("killclaude.plane.keys", Component.keybind("key.sneak")), true);
        if (aloft % 14 == 0) level().playSound(null, blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.12f, 1.8f);
        // In the air it is never this slow: it has come to rest on something, whatever each side thinks it touches.
        if (aloft % STILL == 0) {
            stuck = aloft > GRACE && was != null && was.distanceToSqr(position()) < 0.25;
            was = position();
        }
        if (aloft > GRACE && (stuck || touching())) land(rider);
    }

    /** One tick of flight towards where somebody looks. Called on the side that steers: the rider's client, or a test. */
    public void fly(float wantYaw, float wantPitch) {
        Planes.Field field = Planes.field(level());
        if (age < STRAIGHT) {
            wantYaw = getYRot();
            wantPitch = 0;
        } else if (field != null && Math.hypot(getX() - field.middle().x, getZ() - field.middle().z) > field.reach()) {
            // Out over the sea the wind brings it round, towards home.
            wantYaw = (float) Math.toDegrees(Mth.atan2(field.middle().z - getZ(), field.middle().x - getX())) - 90;
        }
        PlaneFlight.Step step = PlaneFlight.step(getYRot(), getXRot(), speed, wantYaw, wantPitch, age++);
        setRot(step.yaw(), step.pitch());
        speed = step.speed();
        setDeltaMovement(step.move());
        move(MoverType.SELF, step.move());
    }

    private boolean touching() {
        return isInWater() || onGround() || horizontalCollision || !level().noCollision(this, getBoundingBox().inflate(0.2, 0.1, 0.2));
    }

    private void land(LivingEntity rider) {
        com.killclaude.KillClaude.LOGGER.debug("[plane] down at {} after {} ticks: water {}, ground {}, wall {}, still {}", position(), aloft, isInWater(), onGround(), horizontalCollision, stuck);
        over = true;
        rider.stopRiding();
        rider.resetFallDistance();
        // Against a cliff there is still a way down.
        if (level().noCollision(rider, rider.getBoundingBox().move(0, -2, 0))) soften(rider);
        crumple();
    }

    private static void soften(LivingEntity rider) {
        rider.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, false, false));
    }

    /** Paper again. */
    private void crumple() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.PAPER)), getX(), getY() + (isFlying() ? HANG : 0) + 0.4, getZ(), 24, 0.7, 0.3, 0.7, 0.08);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.2f, 0.7f);
        }
        discard();
    }

    /** They leave the game in the air: they will wake up where the plane waited. */
    void abandon(ServerPlayer rider) {
        over = true;
        rider.stopRiding();
        if (from != null) rider.setPos(from.x, from.y, from.z);
        rider.setDeltaMovement(Vec3.ZERO);
        rider.resetFallDistance();
        discard();
    }

    /** Letting go in the air: they come down slowly, as if they still held a sheet of it. */
    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide && isFlying() && !over && passenger instanceof LivingEntity rider) soften(rider);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        // Feet where its own are: they hang under it by their hands.
        callback.accept(passenger, getX(), getY(), getZ());
        if (passenger instanceof LivingEntity rider) rider.setYBodyRot(getYRot());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return position();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        toX = x;
        toY = y;
        toZ = z;
        toYaw = yaw;
        toPitch = pitch;
        this.steps = Math.max(steps, 3);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return isFlying() ? CARRYING : WAITING;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (FLYING.equals(key)) refreshDimensions();
    }

    /** The wings reach further out than what it can bump into. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.6, 0.4, 1.6);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved() && !isFlying();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FLYING, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
