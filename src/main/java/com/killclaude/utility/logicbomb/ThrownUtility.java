package com.killclaude.utility.logicbomb;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What the thrown utilities share (Logic Bomb, Honeypot, Thermal Paste): the flight, coming to rest on a block (of the world or
 * of a loose body, which it then rides), the burst, and going away with whoever threw it. Never saved.
 */
public abstract class ThrownUtility extends ThrowableItemProjectile {
    /** Fallen out of the world. */
    private static final int MAX_FLIGHT = 100;
    private static final EntityDataAccessor<Boolean> RESTING = SynchedEntityData.defineId(ThrownUtility.class, EntityDataSerializers.BOOLEAN);

    /** The block it rests on and where, both as the raycast reported them: plot coordinates if it is a loose body's. */
    private @Nullable BlockPos support;
    private Vec3 anchor = Vec3.ZERO;
    private int flight;

    protected ThrownUtility(EntityType<? extends ThrownUtility> type, Level level) {
        super(type, level);
    }

    /** Throws it from the player's eyes the way they look. */
    public static <T extends ThrownUtility> T launch(ServerPlayer player, T thrown, float speed) {
        thrown.setOwner(player);
        thrown.setPos(player.getX(), player.getEyeY() - 0.15, player.getZ());
        thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, speed, 0.3f);
        thrown.addTag(Site.RUN_TAG);
        player.level().addFreshEntity(thrown);
        return thrown;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RESTING, false);
    }

    public boolean resting() {
        return entityData.get(RESTING);
    }

    protected void setResting(boolean resting) {
        entityData.set(RESTING, resting);
        setNoGravity(resting);
        if (resting) setDeltaMovement(Vec3.ZERO);
        else flight = 0;
    }

    public @Nullable ServerPlayer thrower() {
        return getOwner() instanceof ServerPlayer p ? p : null;
    }

    /** Not while its thrower is gone: left the game, the level or their life. */
    private boolean orphaned() {
        ServerPlayer owner = thrower();
        return owner == null || owner.isRemoved() || !owner.isAlive() || owner.level() != level();
    }

    @Override
    public void tick() {
        if (!level().isClientSide && orphaned()) {
            discard();
            return;
        }
        if (resting()) {
            baseTick();
            if (!level().isClientSide) restTick((ServerLevel) level());
            return;
        }
        super.tick();
        if (level().isClientSide || isRemoved()) return;
        if (++flight > MAX_FLIGHT || getY() < level().getMinBuildHeight()) discard();
        else flightTick((ServerLevel) level());
    }

    /** Server, every tick in the air. */
    protected void flightTick(ServerLevel level) {}

    /** Server, every tick while resting. */
    protected abstract void restTick(ServerLevel level);

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && KitTargeting.isValidTarget(getOwner(), target);
    }

    /** Comes to rest at a spot of the face that was hit, {@code off} out from it. */
    protected void restOn(BlockHitResult hit, double off) {
        support = hit.getBlockPos().immutable();
        anchor = hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(off));
        setResting(true);
        Vec3 at = SableBridge.toWorld(level(), anchor);
        setPos(at.x, at.y, at.z);
    }

    /** Moves with what it rests on. @return false if that is gone */
    protected boolean follow() {
        if (support == null || level().getBlockState(support).isAir()) return false;
        Vec3 at = SableBridge.toWorld(level(), anchor);
        setPos(at.x, at.y, at.z);
        return true;
    }

    /** Whether no wall of the world stands between. */
    protected boolean clearTo(Vec3 from, Vec3 to) {
        BlockHitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.MISS || SableBridge.bodyAt(level(), hit.getBlockPos()) != null;
    }

    /**
     * A blast at a point: hurts every enemy in reach that no wall hides, throws them outwards and shoves loose things.
     *
     * @param damage at the middle, already scaled ({@code UtilityPower})
     * @param edge   the share of it at the rim
     */
    protected void blast(ServerLevel level, Vec3 centre, double radius, double damage, double edge, ResourceLocation source) {
        ServerPlayer owner = thrower();
        Push.blast(level, centre, radius, LooseHits.GRENADE, owner);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(centre, centre).inflate(radius), e -> KitTargeting.isValidTarget(owner, e))) {
            Vec3 middle = e.getBoundingBox().getCenter();
            double d = Math.sqrt(e.getBoundingBox().distanceToSqr(centre));
            if (d > radius || !clearTo(centre, middle)) continue;
            Vec3 away = middle.subtract(centre).multiply(1, 0, 1);
            Vec3 push = (away.lengthSqr() > 1e-6 ? away.normalize().scale(0.45) : Vec3.ZERO).add(0, 0.3, 0);
            Combat.api().damage(DamageEvent.of(owner, e, source, DamageEvent.Kind.AREA, damage * (1 - (1 - edge) * d / radius))
                    .direct(this).knockback(push).noCrit());
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
