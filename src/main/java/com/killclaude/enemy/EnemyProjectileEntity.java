package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.physics.SableBridge;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The one enemy projectile: no gravity, constant velocity, a colour from the colour language.
 * Spawn only through {@link EnemyProjectiles#spawn} (it owns the per-player cap).
 *
 * Hits players only (hitbox overlap, half-extent {@value #HIT_HALF_EXTENT}), never enemies, and dies on
 * the first block it touches. Both sides simulate the straight flight, so the client needs no
 * position corrections and the render is smooth.
 */
public class EnemyProjectileEntity extends Entity implements KcEnemyProjectile {
    /** Entity box edge, also the rendered core size. */
    public static final float SIZE = 0.35f;
    /** Player-hit half-extent around the centre (SIZE / 2 + 0.1). */
    public static final double HIT_HALF_EXTENT = 0.275;
    /** A ground wave only hits players whose feet are within this height of the floor it rides. */
    private static final double GROUND_WAVE_HIT_HEIGHT = 0.5;

    private static final EntityDataAccessor<Byte> DATA_COLOR = SynchedEntityData.defineId(EnemyProjectileEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_GROUND_WAVE = SynchedEntityData.defineId(EnemyProjectileEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> DATA_QUESTION = SynchedEntityData.defineId(EnemyProjectileEntity.class, EntityDataSerializers.BOOLEAN);

    private @Nullable UUID ownerId;
    private @Nullable LivingEntity owner;
    private float damage;
    private ResourceLocation sourceId = KcIds.ENEMY_PROJECTILE;
    private int lifetime = 60;
    private int age;
    private boolean stopped;
    private boolean pushes = true;

    public EnemyProjectileEntity(EntityType<? extends EnemyProjectileEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    /** Server-side setup, called by the spawner before the entity is added to the level. */
    void configure(@Nullable LivingEntity owner, Vec3 center, Vec3 velocityPerTick, ProjectileColor color,
                   float damage, ResourceLocation sourceId, int lifetimeTicks, boolean groundWave) {
        this.owner = owner;
        this.ownerId = owner == null ? null : owner.getUUID();
        this.damage = damage;
        this.sourceId = sourceId;
        this.lifetime = lifetimeTicks;
        this.entityData.set(DATA_COLOR, (byte) color.ordinal());
        this.entityData.set(DATA_GROUND_WAVE, groundWave);
        setPos(center.x, center.y - SIZE * 0.5, center.z);
        setDeltaMovement(groundWave ? new Vec3(velocityPerTick.x, 0, velocityPerTick.z) : velocityPerTick);
        setOldPosAndRot();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_COLOR, (byte) ProjectileColor.ORANGE.ordinal());
        builder.define(DATA_GROUND_WAVE, false);
        builder.define(DATA_QUESTION, false);
    }

    @Override
    public ProjectileColor color() {
        ProjectileColor[] values = ProjectileColor.values();
        int id = this.entityData.get(DATA_COLOR);
        return id >= 0 && id < values.length ? values[id] : ProjectileColor.ORANGE;
    }

    /** Drawn as a question mark. It hits the same. */
    public void asQuestion() {
        this.entityData.set(DATA_QUESTION, true);
    }

    public boolean isQuestion() {
        return this.entityData.get(DATA_QUESTION);
    }

    /** It hurts and leaves whoever it hits where they are: for places where being moved is worse than the hit. */
    public void withoutPush() {
        this.pushes = false;
    }

    /** BLUE ground wave: hugs the floor and is dodged by jumping. */
    public boolean isGroundWave() {
        return this.entityData.get(DATA_GROUND_WAVE);
    }

    public ResourceLocation sourceId() {
        return this.sourceId;
    }

    @Override
    public @Nullable LivingEntity owner() {
        if (this.owner != null && !this.owner.isRemoved()) return this.owner;
        if (this.ownerId != null && level() instanceof ServerLevel server && server.getEntity(this.ownerId) instanceof LivingEntity living) {
            this.owner = living;
            return living;
        }
        return null;
    }

    public Vec3 center() {
        return new Vec3(getX(), getY() + SIZE * 0.5, getZ());
    }

    @Override
    public void tick() {
        super.tick();
        boolean server = !level().isClientSide;
        if (this.stopped) return;

        Vec3 velocity = getDeltaMovement();
        Vec3 from = center();
        Vec3 to = from.add(velocity);
        BlockHitResult blockHit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS || BarrierEntity.stops(level(), from, to)) {
            if (server) {
                pop(SableBridge.toWorld(level(), blockHit.getLocation()));
                discard();
            } else {
                // Wait at the wall for the server's removal instead of flying through it.
                this.stopped = true;
            }
            return;
        }

        double y = to.y - SIZE * 0.5;
        if (isGroundWave()) {
            BlockHitResult floor = level().clip(new ClipContext(new Vec3(to.x, to.y + 1.0, to.z), new Vec3(to.x, to.y - 2.0, to.z),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (floor.getType() != HitResult.Type.MISS) y = SableBridge.toWorld(level(), floor.getLocation()).y + 0.02;
        }
        setPos(to.x, y, to.z);

        if (!server) return;
        if (++this.age >= this.lifetime) {
            discard();
            return;
        }
        hitPlayers(velocity);
    }

    private void hitPlayers(Vec3 velocity) {
        boolean wave = isGroundWave();
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(HIT_HALF_EXTENT - SIZE * 0.5))) {
            if (!player.isAlive() || player.isSpectator()) continue;
            if (wave && player.getY() > getY() + GROUND_WAVE_HIT_HEIGHT) continue;
            Vec3 flat = new Vec3(velocity.x, 0, velocity.z);
            Vec3 push = this.pushes && flat.lengthSqr() > 1.0e-6 ? flat.normalize().scale(0.3).add(0, 0.08, 0) : Vec3.ZERO;
            Combat.api().damage(DamageEvent.of(owner(), player, this.sourceId, DamageEvent.Kind.RANGED, this.damage)
                    .direct(this).knockback(push));
            pop(center());
            discard();
            return;
        }
    }

    private void pop(Vec3 at) {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 4, 0.05, 0.05, 0.05, 0.15);
        }
    }

    /** The base Entity spawn handling ignores the packet's velocity; the client needs it to simulate the flight. */
    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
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
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
