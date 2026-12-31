package com.killclaude.utility.logicbomb;

import com.killclaude.KcIds;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.utility.UtilityPower;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A thrown Logic Bomb: sticks to the first floor, wall or enemy and waits to be set off. One that never is, fizzles. */
public class LogicBombEntity extends ThrownUtility {
    public static final int LIFE = 20 * 60, WARNING = 20 * 5;
    public static final double RADIUS = 3.5, DAMAGE = 35, EDGE = 0.6;

    /** Whom it is stuck to, where on them, and how they were turned then. */
    private @Nullable LivingEntity host;
    private Vec3 offset = Vec3.ZERO;
    private float hostYaw;
    int age;

    public LogicBombEntity(EntityType<? extends LogicBombEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item getDefaultItem() {
        return com.killclaude.utility.UtilityModule.LOGIC_BOMB.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.045;
    }

    public @Nullable LivingEntity host() {
        return host;
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        if (level().isClientSide || resting()) return;
        restOn(hit, 0.12);
        clunk();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level().isClientSide || resting() || !(hit.getEntity() instanceof LivingEntity target)) return;
        host = target;
        AABB box = target.getBoundingBox();
        Vec3 on = new Vec3(Math.clamp(getX(), box.minX, box.maxX), Math.clamp(getY(), box.minY, box.maxY), Math.clamp(getZ(), box.minZ, box.maxZ));
        offset = on.subtract(target.position());
        hostYaw = target.getYRot();
        setResting(true);
        setPos(on.x, on.y, on.z);
        clunk();
    }

    private void clunk() {
        KitFx.sound((ServerLevel) level(), position(), SoundEvents.COPPER_BULB_PLACE, 0.9f, 1.5f);
    }

    @Override
    protected void flightTick(ServerLevel level) {
        expire(level);
    }

    @Override
    protected void restTick(ServerLevel level) {
        if (host != null) {
            if (host.isAlive() && !host.isRemoved() && host.level() == level) {
                Vec3 at = host.position().add(offset.yRot((float) Math.toRadians(hostYaw - host.getYRot())));
                setPos(at.x, at.y, at.z);
            } else {
                // Whoever carried it is gone: it drops and sticks to the floor.
                host = null;
                setResting(false);
                return;
            }
        } else if (!follow()) {
            setResting(false);
            return;
        }
        expire(level);
        // A blink that says whose it is, faster and louder when it is about to give up.
        boolean warning = age > LIFE - WARNING;
        if (age % (warning ? 5 : 15) == 0) {
            KitFx.particles(level, KitFx.TEAL, position().add(0, 0.2, 0), 3, 0.06, 0);
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.3, getZ(), 1, 0, 0, 0, 0);
            if (warning) KitFx.sound(level, position(), SoundEvents.NOTE_BLOCK_HAT.value(), 0.6f, 0.8f);
        }
    }

    private void expire(ServerLevel level) {
        if (++age < LIFE || isRemoved()) return;
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 6, 0.1, 0.1, 0.1, 0.02);
        KitFx.sound(level, position(), SoundEvents.FIRE_EXTINGUISH, 0.5f, 1.6f);
        discard();
    }

    void detonate() {
        if (isRemoved() || !(level() instanceof ServerLevel server)) return;
        Vec3 c = position().add(0, 0.1, 0);
        server.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        server.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 10, 0.1, 0.1, 0.1, 0.18);
        KitFx.particles(server, KitFx.TEAL_BIG, c, 20, RADIUS * 0.35, 0.2);
        KitFx.sound(server, c, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.35f + random.nextFloat() * 0.3f);
        blast(server, c, RADIUS, UtilityPower.damage(DAMAGE), EDGE, KcIds.id("logic_bomb"));
        discard();
    }
}
