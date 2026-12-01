package com.killclaude.combat.weapon;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A Repeater shot. No gravity, no drag. Each server tick it sweeps a ray along its step against
 * blocks and against target hitboxes inflated by {@link KitTuning#BOLT_HIT_INFLATE}. The client only
 * flies it forward for drawing; hits are decided here on the server.
 */
public class BoltEntity extends Projectile {
    private static final EntityDataAccessor<Boolean> CHARGED = SynchedEntityData.defineId(BoltEntity.class, EntityDataSerializers.BOOLEAN);

    private double damage = KitTuning.BOLT_DAMAGE;
    private ResourceLocation sourceId = KcIds.ATK_REPEATER_BOLT;
    private boolean piercing;
    private int hitStopTicks = KitTuning.BOLT_HIT_STOP;
    private double knockback = KitTuning.BOLT_KNOCKBACK;
    private double knockbackY;
    private double travelled;
    private final IntSet alreadyHit = new IntOpenHashSet();
    /** Client only: reached a wall or the end of its range and is waiting for the server to remove it. */
    private boolean spent;

    public BoltEntity(EntityType<? extends BoltEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** Spawns a normal bolt. */
    public static BoltEntity shoot(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 direction) {
        BoltEntity bolt = create(level, owner, from, direction, KitTuning.BOLT_SPEED);
        level.addFreshEntity(bolt);
        return bolt;
    }

    /** Spawns a charged piercing bolt; {@code charge} is 0..1. */
    public static BoltEntity shootCharged(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 direction, double charge) {
        BoltEntity bolt = create(level, owner, from, direction, KitTuning.CHARGED_SPEED);
        bolt.entityData.set(CHARGED, true);
        bolt.piercing = true;
        bolt.sourceId = KcIds.ATK_REPEATER_CHARGED;
        bolt.damage = KitTuning.CHARGED_DAMAGE_MIN + (KitTuning.CHARGED_DAMAGE_MAX - KitTuning.CHARGED_DAMAGE_MIN) * charge;
        bolt.knockback = KitTuning.CHARGED_KNOCKBACK_MIN + (KitTuning.CHARGED_KNOCKBACK_MAX - KitTuning.CHARGED_KNOCKBACK_MIN) * charge;
        bolt.knockbackY = KitTuning.CHARGED_KNOCKBACK_Y;
        bolt.hitStopTicks = charge >= 1.0 ? KitTuning.CHARGED_FULL_HIT_STOP : DamageEvent.DEFAULT_HIT_STOP_TICKS;
        level.addFreshEntity(bolt);
        return bolt;
    }

    private static BoltEntity create(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 direction, double speed) {
        BoltEntity bolt = new BoltEntity(KitRegistry.BOLT.get(), level);
        bolt.setOwner(owner);
        bolt.setPos(from);
        bolt.setDeltaMovement(direction.normalize().scale(speed));
        return bolt;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CHARGED, false);
    }

    public boolean isCharged() {
        return this.entityData.get(CHARGED);
    }

    public boolean isSpent() {
        return this.spent;
    }

    private double maxRange() {
        return isCharged() ? KitTuning.CHARGED_RANGE : KitTuning.BOLT_RANGE;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.spent) return;

        Vec3 from = this.position();
        Vec3 velocity = this.getDeltaMovement();
        double speed = velocity.length();
        if (speed < 1.0e-4) {
            finish(from);
            return;
        }
        double step = Math.min(speed, maxRange() - this.travelled);
        Vec3 to = from.add(velocity.scale(step / speed));

        BlockHitResult blockHit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean hitBlock = blockHit.getType() != HitResult.Type.MISS;
        Vec3 end = hitBlock ? blockHit.getLocation() : to;

        if (this.level() instanceof ServerLevel serverLevel) {
            if (sweepTargets(serverLevel, from, end, velocity.scale(1.0 / speed))) return;
            if (hitBlock) {
                KitFx.particles(serverLevel, KitFx.TEAL, end, isCharged() ? 10 : 4, 0.08, 0);
                KitFx.sound(serverLevel, end, SoundEvents.AMETHYST_BLOCK_HIT, 0.35f, 1.6f);
            }
        } else if (isCharged() || (this.tickCount & 1) == 0) {
            Vec3 mid = from.lerp(end, 0.5);
            this.level().addParticle(isCharged() ? KitFx.TEAL : KitFx.TEAL_SMALL, mid.x, mid.y, mid.z, 0, 0, 0);
        }

        this.setPos(end);
        this.travelled += end.distanceTo(from);
        if (hitBlock || this.travelled >= maxRange() - 1.0e-3) finish(end);
    }

    /** Applies hits along the step. Returns true if the bolt was consumed by a target. */
    private boolean sweepTargets(ServerLevel level, Vec3 from, Vec3 end, Vec3 direction) {
        Entity owner = this.getOwner();
        LivingEntity attacker = owner instanceof LivingEntity living ? living : null;
        AABB search = new AABB(from, end).inflate(KitTuning.BOLT_HIT_INFLATE + 1.0);

        record Hit(LivingEntity target, Vec3 point, double distSqr) {}
        List<Hit> hits = new ArrayList<>();
        for (Entity entity : level.getEntities(this, search, e -> KitTargeting.isValidTarget(owner, e))) {
            if (this.alreadyHit.contains(entity.getId())) continue;
            AABB box = entity.getBoundingBox().inflate(KitTuning.BOLT_HIT_INFLATE);
            Vec3 point;
            if (box.contains(from)) {
                point = from;
            } else {
                Optional<Vec3> clipped = box.clip(from, end);
                if (clipped.isEmpty()) continue;
                point = clipped.get();
            }
            hits.add(new Hit((LivingEntity) entity, point, point.distanceToSqr(from)));
        }
        if (hits.isEmpty()) return false;
        hits.sort(Comparator.comparingDouble(Hit::distSqr));

        Vec3 impulse = new Vec3(direction.x * this.knockback, direction.y * this.knockback + this.knockbackY, direction.z * this.knockback);
        for (Hit hit : hits) {
            this.alreadyHit.add(hit.target.getId());
            Combat.api().damage(DamageEvent.of(attacker, hit.target, this.sourceId, DamageEvent.Kind.RANGED, this.damage)
                    .direct(this)
                    .knockback(impulse)
                    .hitStop(this.hitStopTicks));
            KitFx.particles(level, ParticleTypes.ENCHANTED_HIT, hit.point, this.piercing ? 8 : 3, 0.1, 0.2);
            if (!this.piercing) {
                this.setPos(hit.point);
                finish(hit.point);
                return true;
            }
        }
        return false;
    }

    private void finish(Vec3 at) {
        if (this.level().isClientSide) {
            this.spent = true;
            this.setDeltaMovement(Vec3.ZERO);
        } else {
            this.discard();
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96.0 * 96.0;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
