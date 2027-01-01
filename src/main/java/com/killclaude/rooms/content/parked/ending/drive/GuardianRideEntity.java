package com.killclaude.rooms.content.parked.ending.drive;

import com.killclaude.KcIds;
import com.killclaude.combat.PlayerAlly;
import com.killclaude.mixin.JumpKeyAccess;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A Guardian with a player at the controls (docs/FINALE.md §3). It moves on the driver's own client, as a horse does. What it
 * breaks and whom it hits, the server decides. Nothing can hurt it or whoever sits in it.
 */
public final class GuardianRideEntity extends Mob implements GeoEntity, PlayerAlly {
    /** Blocks a tick on level ground. Walking takes this much of the speed setting to get there. */
    public static final double WALK = 0.42, CHARGE = 0.95;
    private static final double SPEED_FOR_PACE = 1 - 0.6 * 0.91;
    private static final double HOP = 0.95, HOP_AHEAD = 0.35;
    public static final int CHARGE_TICKS = 24;
    private static final int PUNCH_WINDUP = 3, PUNCH_EVERY = 11, CHARGE_EVERY = 60, HOP_EVERY = 8;
    private static final double REACH = 5, HALF_WIDE = 2, HIGH = 5;
    private static final double PUNCH_DAMAGE = 30, CHARGE_DAMAGE = 30, LAND_DAMAGE = 20;
    /** Falls of less than this are a step, not a landing. */
    private static final double STOMP_FROM = 1.2;

    private static final EntityDataAccessor<Byte> DATA_MACHINE = SynchedEntityData.defineId(GuardianRideEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_CHARGING = SynchedEntityData.defineId(GuardianRideEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(GuardianRideEntity.class, EntityDataSerializers.BYTE);
    /** Somebody sits in it, it stands open and waits, or it has come to its end and lies there. */
    private static final byte DRIVEN = 0, PARKED = 1, WRECK = 2;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("drive_idle"), WALKS = RawAnimation.begin().thenLoop("drive_walk"), CHARGES = RawAnimation.begin().thenLoop("drive_charge");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int punchIn = -1, punchAgain, chargeLeft, chargeAgain, hopAgain;
    private int blows;
    private double top;
    private boolean landed = true;
    private double stride;
    private final Set<UUID> run = new HashSet<>();
    /** Sneaking lets the driver out. Not on the way home: there is no way out before the end. */
    private boolean open;

    public GuardianRideEntity(EntityType<? extends GuardianRideEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.STEP_HEIGHT, 2).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.GRAVITY, 0.1);
    }

    /** Puts a player into a machine of their own. @param open whether sneaking lets them out again */
    public static @Nullable GuardianRideEntity mount(ServerPlayer player, Machine machine, Vec3 at, float yaw, boolean open) {
        GuardianRideEntity ride = park(player.serverLevel(), machine, at, yaw);
        ride.open = open;
        player.setYRot(yaw);
        if (ride.board(player)) return ride;
        ride.discard();
        return null;
    }

    /** An empty machine that waits for somebody to {@link #board} it. Until then it only stands there. */
    public static GuardianRideEntity park(ServerLevel level, Machine machine, Vec3 at, float yaw) {
        GuardianRideEntity ride = new GuardianRideEntity(com.killclaude.rooms.content.parked.ending.EndingModule.RIDE.get(), level);
        ride.entityData.set(DATA_MACHINE, (byte) machine.ordinal());
        ride.entityData.set(DATA_STATE, PARKED);
        ride.moveTo(at.x, at.y, at.z, yaw, 0);
        ride.setYBodyRot(yaw);
        ride.setYHeadRot(yaw);
        ride.top = at.y;
        level.addFreshEntity(ride);
        return ride;
    }

    /** @return whether they sit in it now */
    public boolean board(ServerPlayer player) {
        if (!isParked()) return false;
        player.stopRiding();
        if (!player.startRiding(this, true)) return false;
        this.entityData.set(DATA_STATE, DRIVEN);
        this.tickCount = 0;
        return true;
    }

    public boolean isParked() {
        return this.entityData.get(DATA_STATE) == PARKED;
    }

    /** It falls apart where it is, lets its driver out, and stays there. */
    public void wreck() {
        this.entityData.set(DATA_STATE, WRECK);
        this.entityData.set(DATA_CHARGING, false);
        ejectPassengers();
        setDeltaMovement(Vec3.ZERO);
        setNoAi(true);
        sound(SoundEvents.ANVIL_DESTROY, 1.2f, 0.5f);
        if (level() instanceof ServerLevel level) dust(level, 80, 1.8);
    }

    /** How often it has punched or begun a charge so far, for what counts the hits it takes. */
    public int blows() {
        return this.blows;
    }

    /** The end of the ride for everybody: they stand where they were. */
    public static void endAll(ServerLevel level) {
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (!(player.getVehicle() instanceof GuardianRideEntity ride)) continue;
            player.stopRiding();
            ride.discard();
        }
    }

    public static boolean isDriving(@Nullable Entity who) {
        return who != null && who.getVehicle() instanceof GuardianRideEntity;
    }

    public Machine machine() {
        return Machine.values()[Mth.clamp(this.entityData.get(DATA_MACHINE), 0, Machine.values().length - 1)];
    }

    public boolean isCharging() {
        return this.entityData.get(DATA_CHARGING);
    }

    // ---------------------------------------------------------------- moving, on the driver's client

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected void tickRidden(Player driver, Vec3 input) {
        super.tickRidden(driver, input);
        setRot(driver.getYRot(), driver.getXRot() * 0.5f);
        this.yRotO = this.yBodyRot = this.yHeadRot = getYRot();
        if (!isControlledByLocalInstance()) return;
        if (this.hopAgain > 0) this.hopAgain--;
        if (this.hopAgain == 0 && onGround() && ((JumpKeyAccess) driver).killclaude$jumpKey()) {
            this.hopAgain = HOP_EVERY;
            Vec3 now = getDeltaMovement(), ahead = input.horizontalDistanceSqr() > 0.01 ? way().scale(HOP_AHEAD * Math.signum(input.z)) : Vec3.ZERO;
            setDeltaMovement(now.x + ahead.x, HOP, now.z + ahead.z);
            this.hasImpulse = true;
        }
    }

    @Override
    protected Vec3 getRiddenInput(Player driver, Vec3 input) {
        return isCharging() ? new Vec3(driver.xxa * 0.3, 0, 1) : new Vec3(driver.xxa * 0.7, 0, driver.zza < 0 ? driver.zza * 0.6 : driver.zza);
    }

    @Override
    protected float getRiddenSpeed(Player driver) {
        return (float) ((isCharging() ? CHARGE : WALK) * SPEED_FOR_PACE);
    }

    private Vec3 way() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    // ---------------------------------------------------------------- what it does, on the server

    /** A mouse button of whoever sits in one. */
    public static void onInput(DrivePayload payload, ServerPlayer player) {
        if (player.getVehicle() instanceof GuardianRideEntity ride && ride.getFirstPassenger() == player) ride.act(payload.own());
    }

    /** @param own its own move, otherwise a punch */
    public void act(boolean own) {
        if (own && this.chargeAgain <= 0) {
            this.chargeAgain = CHARGE_EVERY;
            this.chargeLeft = CHARGE_TICKS;
            this.blows++;
            this.run.clear();
            this.entityData.set(DATA_CHARGING, true);
            sound(SoundEvents.RAVAGER_ROAR, 1.4f, 0.8f);
        } else if (!own && this.punchAgain <= 0 && this.chargeLeft <= 0) {
            this.punchAgain = PUNCH_EVERY;
            this.punchIn = PUNCH_WINDUP;
            triggerAnim("act", "punch");
            sound(SoundEvents.PISTON_EXTEND, 1, 0.6f);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (this.entityData.get(DATA_STATE) != DRIVEN) return;
        if (!(getFirstPassenger() instanceof ServerPlayer driver)) {
            // Whoever sat in it has left the game or got out.
            if (this.tickCount > 5) discard();
            return;
        }
        driver.resetFallDistance();
        // Taken here, before the game sees it and lets them out.
        if (!this.open) driver.setShiftKeyDown(false);
        // Over the game's own hint, which says that sneaking lets you out.
        if (this.tickCount == 5) driver.displayClientMessage(Component.translatable("killclaude.drive.keys", Component.keybind("key.attack"), Component.keybind("key.use"), Component.keybind("key.jump")), true);
        if (this.punchAgain > 0) this.punchAgain--;
        if (this.chargeAgain > 0) this.chargeAgain--;
        if (this.punchIn >= 0 && this.punchIn-- == 0) punch(level, driver);
        if (this.chargeLeft > 0) charge(level, driver);
        landing(level, driver);
        steps(level);
    }

    /** From its toes to over its head, as far ahead as it reaches. */
    private AABB ahead(double from, double to) {
        Vec3 near = position().add(way().scale(from)), far = position().add(way().scale(to));
        // Not quite down to the floor: the ground it stands on may be Grok's too.
        return new AABB(near, far).inflate(HALF_WIDE - 0.4, 0, HALF_WIDE - 0.4).setMinY(getY() + 0.2).setMaxY(getY() + HIGH);
    }

    private void punch(ServerLevel level, ServerPlayer driver) {
        this.blows++;
        AABB box = ahead(1, REACH - 1);
        int broken = Smash.blocks(level, driver, box);
        boolean hit = !Smash.enemies(level, driver, box, position(), KcIds.id("guardian_punch"), PUNCH_DAMAGE, 1.5).isEmpty();
        if (broken > 0 || hit) sound(SoundEvents.ANVIL_LAND, 0.5f, 0.5f);
        Vec3 fist = position().add(way().scale(REACH - 1.5)).add(0, 2.2, 0);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, fist.x, fist.y, fist.z, 3, 0.8, 0.8, 0.8, 0);
    }

    private void charge(ServerLevel level, ServerPlayer driver) {
        // Far enough ahead that the wall is gone on the driver's screen when they get there.
        Smash.blocks(level, driver, ahead(0, 5));
        AABB box = ahead(0, 2.5);
        for (LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, box, e -> !this.run.contains(e.getUUID()))) {
            this.run.add(enemy.getUUID());
            Smash.enemies(level, driver, enemy.getBoundingBox(), position(), KcIds.id("guardian_charge"), CHARGE_DAMAGE, 1.8);
        }
        if (--this.chargeLeft == 0) this.entityData.set(DATA_CHARGING, false);
    }

    private void landing(ServerLevel level, ServerPlayer driver) {
        if (!onGround()) {
            this.top = this.landed ? getY() : Math.max(this.top, getY());
            if (this.landed && ((JumpKeyAccess) driver).killclaude$jumpKey()) triggerAnim("act", "jump");
            this.landed = false;
            return;
        }
        if (this.landed) return;
        this.landed = true;
        if (this.top - getY() < STOMP_FROM) return;
        // What is under it goes too, so a hop on a roof goes through the roof.
        Smash.blocks(level, driver, getBoundingBox().inflate(1, 0, 1).setMinY(getY() - 1).setMaxY(getY() + 1.5));
        Smash.enemies(level, driver, getBoundingBox().inflate(2.5, 1, 2.5), position(), KcIds.id("guardian_landing"), LAND_DAMAGE, 1.1);
        sound(SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 0.7f);
        dust(level, 60, 1.8);
    }

    private void steps(ServerLevel level) {
        if (!onGround()) return;
        this.stride += Math.hypot(getX() - this.xOld, getZ() - this.zOld);
        if (this.stride < (this.chargeLeft > 0 ? 2 : 2.6)) return;
        this.stride = 0;
        sound(SoundEvents.IRON_GOLEM_STEP, 1.2f, 0.6f);
        dust(level, 8, 0.8);
    }

    private void dust(ServerLevel level, int count, double wide) {
        BlockState ground = level.getBlockState(getOnPos());
        if (!ground.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), count, wide, 0.1, wide, 0.15);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    // ---------------------------------------------------------------- what it isn't

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Only what takes it out of the world altogether.
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void registerGoals() {}

    /** It has none, so no hearts of its own over the driver's. */
    @Override
    public boolean showVehicleHealth() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {}

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return position();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MACHINE, (byte) 0);
        builder.define(DATA_CHARGING, false);
        builder.define(DATA_STATE, DRIVEN);
    }

    // ---------------------------------------------------------------- how it looks

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "legs", 3, state -> state.setAndContinue(
                this.entityData.get(DATA_STATE) == WRECK ? RawAnimation.begin().thenPlayAndHold(machine().end) : isCharging() ? CHARGES : state.isMoving() ? WALKS : IDLE)));
        controllers.add(new AnimationController<>(this, "act", 2, state -> PlayState.STOP)
                .triggerableAnim("punch", RawAnimation.begin().thenPlay("drive_punch")).triggerableAnim("jump", RawAnimation.begin().thenPlay("drive_jump")));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
