package com.killclaude.enemy;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.physics.SableBridge;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * An Uploader's parcel in the air, or a Bucket's ball of wet sand, which hurts less and makes you slow. Its way is settled when it leaves: up, over, and down on the circle after
 * {@value #FLIGHT_TICKS} ticks. Both sides work out where it is from its age, so nothing has to be corrected.
 */
public class ParcelEntity extends Entity implements KcEnemyProjectile {
    public static final float SIZE = 0.5f;
    public static final int FLIGHT_TICKS = 24;
    public static final float RADIUS = 1.7f;
    public static final float DAMAGE = 3f;
    public static final ResourceLocation ATTACK = KcIds.id("uploader_parcel");

    private static final double HIGHEST = 5, LOWEST = 0.6, HEADROOM = 0.6;
    /** Feet higher than this over the circle are clear of it. */
    private static final double TALL = 1.6;

    private static final EntityDataAccessor<Vector3f> DATA_FROM = SynchedEntityData.defineId(ParcelEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_TO = SynchedEntityData.defineId(ParcelEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> DATA_RISE = SynchedEntityData.defineId(ParcelEntity.class, EntityDataSerializers.FLOAT);

    private static final EntityDataAccessor<Boolean> DATA_SAND = SynchedEntityData.defineId(ParcelEntity.class, EntityDataSerializers.BOOLEAN);
    public static final float SAND_DAMAGE = 2.4f;
    private static final double SAND_SLOW = 0.3;
    private static final int SAND_TICKS = 40;

    private @Nullable LivingEntity owner;
    private ResourceLocation attack = ATTACK;

    public ParcelEntity(EntityType<? extends ParcelEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        setNoGravity(true);
    }

    static ParcelEntity lob(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 to) {
        return lob(level, owner, from, to, ATTACK);
    }

    static ParcelEntity sand(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 to) {
        return lob(level, owner, from, to, BucketEntity.ATTACK);
    }

    public static ParcelEntity lob(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 to, ResourceLocation attack) {
        ParcelEntity parcel = new ParcelEntity(EnemyEntities.PARCEL.get(), level);
        parcel.owner = owner;
        parcel.attack = attack;
        parcel.entityData.set(DATA_SAND, attack.equals(BucketEntity.ATTACK));
        parcel.entityData.set(DATA_FROM, from.toVector3f());
        parcel.entityData.set(DATA_TO, to.toVector3f());
        parcel.entityData.set(DATA_RISE, (float) parcel.rise(from, to));
        parcel.setPos(from);
        level.addFreshEntity(parcel);
        return parcel;
    }

    /** As high as the ceiling lets it. */
    private double rise(Vec3 from, Vec3 to) {
        double rise = HIGHEST;
        for (double t : new double[] {0.25, 0.5, 0.75}) {
            Vec3 line = from.lerp(to, t);
            BlockHitResult up = level().clip(new ClipContext(line, line.add(0, HIGHEST + HEADROOM, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            // Inside a wall says nothing about the ceiling: it means to go over that.
            if (up.getType() != HitResult.Type.MISS && !up.isInside()) rise = Math.min(rise, (SableBridge.toWorld(level(), up.getLocation()).y - line.y - HEADROOM) / (4 * t * (1 - t)));
        }
        return Math.max(LOWEST, rise);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_FROM, new Vector3f());
        builder.define(DATA_TO, new Vector3f());
        builder.define(DATA_RISE, (float) HIGHEST);
        builder.define(DATA_SAND, false);
    }

    public boolean isSand() {
        return this.entityData.get(DATA_SAND);
    }

    /** The middle of the circle, on the floor. */
    public Vec3 landing() {
        return new Vec3(this.entityData.get(DATA_TO));
    }

    /** 0 when it leaves, 1 when it lands. */
    public float progress(float partialTick) {
        return Math.min(1, (this.tickCount + partialTick) / FLIGHT_TICKS);
    }

    private Vec3 at(double t) {
        return new Vec3(this.entityData.get(DATA_FROM)).lerp(landing(), t).add(0, this.entityData.get(DATA_RISE) * 4 * t * (1 - t), 0);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 before = position(), now = at(progress(0));
        setPos(now);
        if (level().isClientSide) return;
        if (this.tickCount >= FLIGHT_TICKS) {
            burst(landing());
            return;
        }
        // On its way up it leaves over the edge of things. Coming down, a roof is where it ends.
        if (this.tickCount * 2 < FLIGHT_TICKS) return;
        BlockHitResult hit = level().clip(new ClipContext(before, now, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) burst(SableBridge.toWorld(level(), hit.getLocation()));
    }

    private void burst(Vec3 at) {
        for (Player player : level().getEntitiesOfClass(Player.class, AABB.ofSize(at, RADIUS * 2 + 1, 6, RADIUS * 2 + 1))) {
            if (!player.isAlive() || player.isSpectator() || !CombatZones.isCombatZone(player)) continue;
            Vec3 off = player.position().subtract(at);
            if (off.horizontalDistance() > RADIUS + 0.15 || off.y > TALL || off.y < -2) continue;
            Vec3 away = new Vec3(off.x, 0, off.z);
            Combat.api().damage(DamageEvent.of(this.owner, player, this.attack, DamageEvent.Kind.AREA, isSand() ? SAND_DAMAGE : DAMAGE).direct(this)
                    .knockback((away.lengthSqr() < 0.01 ? Vec3.ZERO : away.normalize().scale(0.35)).add(0, 0.25, 0)));
            if (isSand()) Statuses.slow(player, SAND_SLOW, SAND_TICKS);
        }
        if (isSand() && level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), at.x, at.y + 0.2, at.z, 50, RADIUS * 0.4, 0.15, RADIUS * 0.4, 0.15);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.SAND_BREAK, getSoundSource(), 1.3f, 0.6f);
        } else if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.2, at.z, 16, RADIUS * 0.4, 0.1, RADIUS * 0.4, 0.06);
            server.sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.2, at.z, 14, RADIUS * 0.3, 0.1, RADIUS * 0.3, 0.3);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_BREAK, getSoundSource(), 1f, 0.6f);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST, getSoundSource(), 0.9f, 0.7f);
        }
        discard();
    }

    @Override
    public @Nullable LivingEntity owner() {
        return owner;
    }

    @Override
    public ProjectileColor color() {
        return ProjectileColor.ORANGE;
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
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
