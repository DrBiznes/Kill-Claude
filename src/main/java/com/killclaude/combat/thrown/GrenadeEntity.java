package com.killclaude.combat.thrown;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A thrown grenade (docs/m1b/arsenal.md §4). Which grenade is decided by its item: Hard Reset bounces
 * and explodes on a fuse or on an enemy; Rate Limiter sticks where it lands and holds a stasis field.
 * Rendered as its item. Never saved.
 */
public class GrenadeEntity extends ThrowableItemProjectile {
    private int fuse;
    private int bounces;
    private boolean stuck;
    private int stuckTicks;
    private final Set<Entity> frozen = new HashSet<>();

    public GrenadeEntity(EntityType<? extends GrenadeEntity> type, Level level) {
        super(type, level);
    }

    GrenadeEntity(Level level, LivingEntity owner, Item item) {
        super(ThrownModule.GRENADE_ENTITY.get(), owner, level);
        setItem(new ItemStack(item));
    }

    @Override
    protected Item getDefaultItem() {
        return ThrownModule.HARD_RESET.get();
    }

    private boolean isStasis() {
        return getItem().is(ThrownModule.RATE_LIMITER.get());
    }

    private @Nullable ServerPlayer thrower() {
        return getOwner() instanceof ServerPlayer p ? p : null;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && KitTargeting.isValidTarget(getOwner(), target);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (isStasis()) {
            stick(SableBridge.toWorld(level(), result.getLocation()));
            return;
        }
        Vec3 v = getDeltaMovement();
        Vec3 n = SableBridge.toWorldDirection(level(), result.getLocation(), Vec3.atLowerCornerOf(result.getDirection().getNormal()));
        Vec3 reflected = v.subtract(n.scale(2 * v.dot(n))).scale(ThrownTuning.FRAG_BOUNCE_KEEP);
        if (v.length() > 0.15 && bounces++ < ThrownTuning.FRAG_BOUNCES) {
            playSound(SoundEvents.CHAIN_PLACE, 0.6f, 1.6f);
            setDeltaMovement(reflected);
        } else {
            // Out of bounces: roll to a stop on the floor.
            setDeltaMovement(reflected.multiply(0.3, 0.2, 0.3));
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide) return;
        if (isStasis()) stick(result.getLocation());
        else explode();
    }

    private void stick(Vec3 at) {
        if (stuck) return;
        stuck = true;
        setDeltaMovement(Vec3.ZERO);
        setNoGravity(true);
        setPos(at.x, at.y, at.z);
        playSound(SoundEvents.BEACON_ACTIVATE, 0.8f, 1.8f);
    }

    @Override
    public void tick() {
        if (stuck) {
            // Stuck: no projectile movement at all, just the field.
            baseTick();
            if (!level().isClientSide) stasisTick();
            return;
        }
        super.tick();
        if (level().isClientSide || isRemoved()) return;
        if (isStasis()) {
            if (tickCount > ThrownTuning.STASIS_MAX_FLIGHT) discard();
            return;
        }
        fuse++;
        if (level() instanceof ServerLevel server && fuse % Math.max(2, (ThrownTuning.FRAG_FUSE - fuse) / 3) == 0) {
            KitFx.particles(server, KitFx.TEAL_SMALL, position().add(0, 0.2, 0), 2, 0.05, 0.01);
            KitFx.sound(server, position(), SoundEvents.NOTE_BLOCK_HAT.value(), 0.5f, 1.2f + fuse / (float) ThrownTuning.FRAG_FUSE);
        }
        if (fuse >= ThrownTuning.FRAG_FUSE) explode();
    }

    private void explode() {
        if (isRemoved() || !(level() instanceof ServerLevel server)) return;
        ServerPlayer owner = thrower();
        Vec3 c = position().add(0, 0.25, 0);
        double r = ThrownTuning.FRAG_RADIUS;
        server.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        KitFx.particles(server, KitFx.TEAL_BIG, c, 24, r * 0.4, 0.2);
        KitFx.sound(server, c, SoundEvents.GENERIC_EXPLODE.value(), 1.0f, 1.3f);
        Push.blast(server, c, r, LooseHits.GRENADE, owner);
        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), e -> KitTargeting.isValidTarget(owner, e))) {
            double d = e.position().add(0, e.getBbHeight() / 2, 0).distanceTo(c);
            if (d > r + e.getBbWidth() / 2) continue;
            double falloff = 1.0 - (1.0 - ThrownTuning.FRAG_EDGE) * Math.min(1.0, d / r);
            Vec3 away = e.position().subtract(c);
            Vec3 push = away.lengthSqr() > 1e-6 ? away.normalize().scale(0.5).add(0, 0.3, 0) : new Vec3(0, 0.4, 0);
            Combat.api().damage(DamageEvent.of(owner, e, ThrownModule.HARD_RESET.getId(), DamageEvent.Kind.AREA,
                    ThrownTuning.FRAG_DAMAGE * falloff).direct(this).knockback(push).noCrit());
        }
        discard();
    }

    private void stasisTick() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 c = position();
        double r = ThrownTuning.STASIS_RADIUS;
        AABB box = new AABB(c, c).inflate(r);
        ServerPlayer owner = thrower();
        for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, box, e -> KitTargeting.isValidTarget(owner, e))) {
            if (e.distanceToSqr(c) <= r * r) {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, ThrownTuning.STASIS_SLOW_AMPLIFIER, false, false));
            }
        }
        for (Entity p : server.getEntities((Entity) null, box, e -> e instanceof KcEnemyProjectile && e.isAlive())) {
            if (p.distanceToSqr(c) > r * r) continue;
            frozen.add(p);
            Combat.api().hitStop(p, 3);
        }
        if (stuckTicks % 4 == 0) {
            for (int i = 0; i < 16; i++) {
                double a = (i / 16.0) * Math.PI * 2 + stuckTicks * 0.05;
                KitFx.particles(server, KitFx.TEAL_SMALL, c.add(Math.cos(a) * r, 0.1, Math.sin(a) * r), 1, 0, 0);
            }
        }
        if (++stuckTicks >= ThrownTuning.STASIS_TICKS) {
            // Shatter: every projectile it held is deleted.
            for (Entity p : frozen) {
                if (p.isAlive()) {
                    server.sendParticles(ParticleTypes.ITEM_SNOWBALL, p.getX(), p.getY(), p.getZ(), 4, 0.1, 0.1, 0.1, 0.05);
                    p.discard();
                }
            }
            KitFx.sound(server, c, SoundEvents.GLASS_BREAK, 1.0f, 1.4f);
            discard();
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
