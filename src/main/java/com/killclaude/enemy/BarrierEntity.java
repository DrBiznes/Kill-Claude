package com.killclaude.enemy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The low wall a Guardrail raises. First only an outline, then nobody walks through it and no enemy shot flies through it: it is cover.
 * Your own shots do pass. It lies along one of the two axes, because that is all Minecraft can bump into.
 */
public class BarrierEntity extends Entity {
    public static final float HEIGHT = 1.45f, THICK = 0.4f;
    public static final int STANDS = 120;
    /** It says so before it goes. */
    public static final int FADES = 20;

    private static final EntityDataAccessor<Float> DATA_LENGTH = SynchedEntityData.defineId(BarrierEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_ALONG_X = SynchedEntityData.defineId(BarrierEntity.class, EntityDataSerializers.BOOLEAN);

    private @Nullable LivingEntity owner;

    public BarrierEntity(EntityType<? extends BarrierEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    static @Nullable BarrierEntity place(ServerLevel level, LivingEntity owner, Vec3 middle, float length, boolean alongX) {
        BarrierEntity barrier = new BarrierEntity(EnemyEntities.BARRIER.get(), level);
        barrier.owner = owner;
        barrier.entityData.set(DATA_LENGTH, length);
        barrier.entityData.set(DATA_ALONG_X, alongX);
        barrier.setPos(middle);
        return level.addFreshEntity(barrier) ? barrier : null;
    }

    /** The space it takes up, standing there. */
    static AABB space(Vec3 middle, float length, boolean alongX) {
        double x = (alongX ? length : THICK) * 0.5, z = (alongX ? THICK : length) * 0.5;
        return new AABB(middle.x - x, middle.y, middle.z - z, middle.x + x, middle.y + HEIGHT, middle.z + z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_LENGTH, 4f);
        builder.define(DATA_ALONG_X, true);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key.equals(DATA_LENGTH) || key.equals(DATA_ALONG_X)) setBoundingBox(makeBoundingBox());
    }

    @Override
    protected AABB makeBoundingBox() {
        return space(position(), length(), isAlongX());
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(THICK, HEIGHT);
    }

    public float length() {
        return this.entityData.get(DATA_LENGTH);
    }

    public boolean isAlongX() {
        return this.entityData.get(DATA_ALONG_X);
    }

    public boolean stands() {
        return this.tickCount >= EnemyTimings.GUARDRAIL_RAISE_TELEGRAPH && !isRemoved();
    }

    /** 0 to 1 through the warning. */
    public float warning(float partialTick) {
        return Math.min(1, (this.tickCount + partialTick) / EnemyTimings.GUARDRAIL_RAISE_TELEGRAPH);
    }

    /** Ticks until it goes. */
    public float left(float partialTick) {
        return EnemyTimings.GUARDRAIL_RAISE_TELEGRAPH + STANDS - this.tickCount - partialTick;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (!stands()) {
            // Killed in time, it raises nothing.
            if (this.owner == null || !this.owner.isAlive()) discard();
            return;
        }
        if (this.tickCount == EnemyTimings.GUARDRAIL_RAISE_TELEGRAPH) rise(server);
        if (left(0) <= 0) {
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.HOSTILE, 0.8f, 0.7f);
            discard();
        }
    }

    /** Whoever stands in it is put beside it, on the side they were nearer to. */
    private void rise(ServerLevel server) {
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 0.5f, 1.4f);
        for (LivingEntity in : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox())) {
            double off = isAlongX() ? in.getZ() - getZ() : in.getX() - getX();
            double to = (off < 0 ? -1 : 1) * (THICK * 0.5 + in.getBbWidth() * 0.5 + 0.02) - off;
            Vec3 at = in.position().add(isAlongX() ? 0 : to, 0, isAlongX() ? to : 0);
            if (server.noBlockCollision(in, in.getDimensions(in.getPose()).makeBoundingBox(at))) in.teleportTo(at.x, at.y, at.z);
        }
    }

    /** Whether this flight is stopped by one that stands. Both sides ask. */
    static boolean stops(Level level, Vec3 from, Vec3 to) {
        for (BarrierEntity barrier : level.getEntitiesOfClass(BarrierEntity.class, new AABB(from, to).inflate(0.2))) {
            if (barrier.stands() && (barrier.getBoundingBox().contains(to) || barrier.getBoundingBox().clip(from, to).isPresent())) return true;
        }
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return stands();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
