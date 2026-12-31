package com.killclaude.utility.thermalpaste;

import com.killclaude.KcIds;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import com.killclaude.utility.UtilityPower;
import com.killclaude.utility.logicbomb.ThrownUtility;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A thrown tube of paste that leaves a puddle: it spreads, and whoever walks on it is slowed and burns. Players don't. */
public class ThermalPasteEntity extends ThrownUtility {
    public static final int LIFE = 20 * 8, SPREAD = 40;
    public static final double START_RADIUS = 1.0, RADIUS = 4.0;
    public static final double SLOW = 0.45, BURN_PER_SECOND = 8;
    public static final int BURN_SECONDS = 3;
    private static final EntityDataAccessor<Float> PUDDLE = SynchedEntityData.defineId(ThermalPasteEntity.class, EntityDataSerializers.FLOAT);

    private int age;

    public ThermalPasteEntity(EntityType<? extends ThermalPasteEntity> type, Level level) {
        super(type, level);
        // The puddle is far wider than the box.
        noCulling = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PUDDLE, 0f);
    }

    /** How far the puddle reaches now; 0 in the air. */
    public float radius() {
        return entityData.get(PUDDLE);
    }

    @Override
    protected Item getDefaultItem() {
        return com.killclaude.utility.UtilityModule.THERMAL_PASTE.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.05;
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (level().isClientSide || resting()) return;
        if (hit.getDirection() == Direction.UP) splash(hit);
        else spill(SableBridge.toWorld(level(), hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.4))));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level().isClientSide || resting()) return;
        spill(hit.getEntity().position().add(0, 0.5, 0));
    }

    /** Hit something that isn't a floor: it runs down to the floor under it, if there is one. */
    private void spill(Vec3 from) {
        BlockHitResult floor = level().clip(new ClipContext(from, from.add(0, -10, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (floor.getType() == HitResult.Type.MISS) discard();
        else splash(floor);
    }

    private void splash(BlockHitResult floor) {
        restOn(floor, 0.03);
        ServerLevel server = (ServerLevel) level();
        entityData.set(PUDDLE, (float) START_RADIUS);
        Push.blast(server, position().add(0, 0.4, 0), 2.5, LooseHits.DUCK, thrower());
        KitFx.sound(server, position(), SoundEvents.SLIME_BLOCK_BREAK, 1.2f, 0.7f);
        KitFx.sound(server, position(), SoundEvents.FIRECHARGE_USE, 0.6f, 1.4f);
        server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.2, getZ(), 16, 0.2, 0.1, 0.2, 0.1);
    }

    @Override
    protected void restTick(ServerLevel level) {
        if (!follow() || ++age >= LIFE) {
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1, getZ(), 10, radius() * 0.4, 0.05, radius() * 0.4, 0.01);
            discard();
            return;
        }
        double r = START_RADIUS + (RADIUS - START_RADIUS) * Math.min(1.0, age / (double) SPREAD);
        entityData.set(PUDDLE, (float) r);
        if (age % 5 == 1) cook(level, r);
        if (age % 3 == 0) {
            // Teal flames and steam across it, more the wider it is.
            for (int i = 0; i < r; i++) {
                double a = random.nextDouble() * Math.PI * 2, d = Math.sqrt(random.nextDouble()) * r;
                level.sendParticles(random.nextInt(4) == 0 ? ParticleTypes.CLOUD : ParticleTypes.SOUL_FIRE_FLAME,
                        getX() + Math.cos(a) * d, getY() + 0.1, getZ() + Math.sin(a) * d, 0, 0, 1, 0, 0.03);
            }
        }
        if (age % 24 == 0) KitFx.sound(level, position(), SoundEvents.FIRE_AMBIENT, 0.8f, 1.3f);
    }

    private void cook(ServerLevel level, double r) {
        ServerPlayer owner = thrower();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(r + 2, 2, r + 2),
                e -> KitTargeting.isValidTarget(owner, e))) {
            double up = e.getY() - getY();
            if (up < -0.6 || up > 1.0 || Math.hypot(e.getX() - getX(), e.getZ() - getZ()) > r + e.getBbWidth() / 2
                    || !clearTo(position().add(0, 0.5, 0), e.position().add(0, 0.5, 0))) continue;
            Statuses.slow(owner, e, SLOW, 15);
            Statuses.burn(owner, e, KcIds.id("thermal_paste"), UtilityPower.damage(BURN_PER_SECOND), BURN_SECONDS);
        }
    }
}
