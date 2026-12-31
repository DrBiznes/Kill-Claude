package com.killclaude.combat.gun.own.kernelpanic;

import static com.killclaude.combat.gun.own.kernelpanic.KernelPanicTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.physics.Push;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Kernel Panic: a shell in an arc that goes off where it lands, throws everybody up, stays there, and goes off again, harder and wider. */
public class ShellShot extends OwnShot {
    /** Seen by the client: it lies where it landed and waits for its second blast. */
    private static final EntityDataAccessor<Boolean> DOWN = SynchedEntityData.defineId(ShellShot.class, EntityDataSerializers.BOOLEAN);

    private int again;

    public ShellShot(EntityType<? extends ShellShot> type, Level level) {
        super(type, level);
    }

    public boolean down() {
        return entityData.get(DOWN);
    }

    @Override
    protected double speed() {
        return PANIC_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        if (down()) {
            int left = again - tickCount;
            // The ring closes in on it, so that one sees when and how far.
            if (left > 0 && left % 2 == 0) BigFx.ring(level, position().add(0, 0.1, 0), PANIC_AGAIN_RADIUS * left / PANIC_GAP, KitFx.TEAL_SMALL);
            if (left <= 0) second(level, owner);
            return;
        }
        Vec3 from = position(), way = getDeltaMovement(), to = from.add(way);
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity target = struck(owner, from, end, 0.2);
        if (target != null) {
            first(level, owner, target.getBoundingBox().inflate(0.2).clip(from, end).orElse(from), target);
        } else if (wall != null) {
            LooseHits.shot(level, wall, way, LooseHits.byDamage(damage), owner);
            first(level, owner, end.add(Vec3.atLowerCornerOf(wall.getDirection().getNormal()).scale(0.2)), null);
        } else if (tickCount > PANIC_LIFE) {
            first(level, owner, from, null);
        } else {
            setPos(to);
            setDeltaMovement(way.add(0, -PANIC_GRAVITY, 0));
        }
    }

    private void first(ServerLevel level, ServerPlayer owner, Vec3 at, @Nullable LivingEntity met) {
        setPos(at);
        setDeltaMovement(Vec3.ZERO);
        entityData.set(DOWN, true);
        again = tickCount + PANIC_GAP;
        Vec3 up = new Vec3(0, PANIC_LIFT, 0);
        if (met != null) hit(owner, met, damage, up, 2);
        for (LivingEntity near : around(owner, at, PANIC_RADIUS)) if (near != met) splash(owner, near, damage, up);
        Push.blast(level, at, PANIC_RADIUS, LooseHits.DUCK, owner);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 1.6f);
        KitFx.sound(level, at, SoundEvents.NOTE_BLOCK_BIT.value(), 1, 0.5f);
        KitFx.particles(level, ParticleTypes.EXPLOSION, at, 1, 0, 0);
        KitFx.particles(level, KitFx.TEAL_BIG, at, 24, PANIC_RADIUS * 0.35, 0.05);
    }

    private void second(ServerLevel level, ServerPlayer owner) {
        Vec3 at = position();
        for (LivingEntity near : around(owner, at, PANIC_AGAIN_RADIUS)) {
            Vec3 away = near.getBoundingBox().getCenter().subtract(at).multiply(1, 0, 1);
            splash(owner, near, damage * PANIC_AGAIN, away.lengthSqr() < 1e-4 ? Vec3.ZERO : away.normalize().scale(PANIC_PUSH));
        }
        Push.blast(level, at, PANIC_AGAIN_RADIUS, LooseHits.GRENADE, owner);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.3f, 0.8f);
        KitFx.particles(level, ParticleTypes.EXPLOSION_EMITTER, at, 1, 0, 0);
        BigFx.shockwave(level, BigFx.floor(level, at, 3, this).add(0, 0.15, 0), 1, PANIC_AGAIN_RADIUS, 4, KitFx.TEAL_BIG);
        BigFx.ball(level, at, PANIC_AGAIN_RADIUS * 0.4, BigFx.TEAL_HUGE, 30);
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DOWN, false);
    }
}
