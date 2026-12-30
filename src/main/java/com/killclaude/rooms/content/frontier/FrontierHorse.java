package com.killclaude.rooms.content.frontier;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * The Frontier's horse (README §3): Minecraft's own riding with every horse alike. It gallops whenever it is ridden, and the
 * sprint key feeds it a carrot for a burst (james, 2026-12-29: the carrot was an item in a slot, and in the way). It carries
 * six carrots and one grows back every five seconds. It can't be hurt, needs no taming, and horses pass through each other, so four fit through one gate.
 *
 * <p>The rider's own game moves it, as with every horse, so the numbers here are read on both sides.
 */
public class FrontierHorse extends Horse {
    /** Blocks a second are about 43 times these. The two together are its gallop, three times a walk. */
    public static final double TROT = 0.2, GALLOP = 0.075, BURST = 0.1;
    /** How long one carrot lasts, in ticks. */
    public static final int BURST_TICKS = 30;
    /** Clears a fence two high from a full press. */
    private static final double JUMP = 0.72;

    private static final EntityDataAccessor<Integer> BURSTING = SynchedEntityData.defineId(FrontierHorse.class, EntityDataSerializers.INT);
    /** 100 is its own pace. A countdown holds it at 0, and something it ran into slows it. */
    private static final EntityDataAccessor<Integer> PACE = SynchedEntityData.defineId(FrontierHorse.class, EntityDataSerializers.INT);

    /** How many carrots it has left, of {@link #MOST_CARROTS}. */
    private static final EntityDataAccessor<Integer> CARROTS = SynchedEntityData.defineId(FrontierHorse.class, EntityDataSerializers.INT);
    public static final int MOST_CARROTS = 6, REGROW_TICKS = 100;

    /** Ticks since somebody got off ({@link Posts}). */
    int alone;

    public FrontierHorse(EntityType<? extends Horse> type, Level level) {
        super(type, level);
        setTamed(true);
        setInvulnerable(true);
        setPersistenceRequired();
        if (!level.isClientSide) equipSaddle(new ItemStack(Items.SADDLE), null);
    }

    public static AttributeSupplier.Builder attributes() {
        return AbstractHorse.createBaseHorseAttributes().add(Attributes.MOVEMENT_SPEED, TROT).add(Attributes.JUMP_STRENGTH, JUMP).add(Attributes.MAX_HEALTH, 30).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BURSTING, 0);
        builder.define(PACE, 100);
        builder.define(CARROTS, MOST_CARROTS);
    }

    public int carrots() {
        return entityData.get(CARROTS);
    }

    /** @param more or fewer, between none and {@link #MOST_CARROTS} */
    public void carrots(int more) {
        entityData.set(CARROTS, Math.max(0, Math.min(MOST_CARROTS, carrots() + more)));
    }

    /** The rider's sprint key: a carrot, if there is one and the last is eaten. On the server. */
    public boolean spur() {
        if (level().isClientSide || bursting() || carrots() <= 0 || entityData.get(PACE) == 0) return false;
        carrots(-1);
        burst();
        level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.HORSE_EAT, net.minecraft.sounds.SoundSource.NEUTRAL, 1, 1.2f);
        level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.HORSE_GALLOP, net.minecraft.sounds.SoundSource.NEUTRAL, 1, 1.4f);
        return true;
    }

    /** Every horse is the same horse. */
    @Override
    protected void randomizeAttributes(RandomSource random) {}

    /** It stands where it is left. */
    @Override
    protected void registerGoals() {}

    /** A carrot's worth of speed, from now. */
    public void burst() {
        entityData.set(BURSTING, BURST_TICKS);
    }

    public boolean bursting() {
        return entityData.get(BURSTING) > 0;
    }

    /** @param percent of its own pace, until it is set again */
    public void pace(int percent) {
        entityData.set(PACE, percent);
    }

    @Override
    public void tick() {
        super.tick();
        int left = entityData.get(BURSTING);
        if (left > 0 && !level().isClientSide) entityData.set(BURSTING, left - 1);
        // None grows at a start line, where the count holds the horse.
        if (!level().isClientSide && tickCount % REGROW_TICKS == 0 && entityData.get(PACE) > 0) carrots(1);
    }

    @Override
    public boolean canSprint() {
        return true;
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        double speed = TROT + GALLOP + (bursting() ? BURST : 0);
        return (float) (speed * entityData.get(PACE) / 100.0);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isVehicle()) return InteractionResult.PASS;
        if (!level().isClientSide) doPlayerRide(player);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypes.GENERIC_KILL) && !source.is(DamageTypes.FELL_OUT_OF_WORLD);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public boolean canCollideWith(Entity other) {
        return false;
    }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal other) {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
