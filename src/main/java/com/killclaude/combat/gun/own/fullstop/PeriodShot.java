package com.killclaude.combat.gun.own.fullstop;

import static com.killclaude.combat.gun.own.fullstop.FullStopTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.physics.Push;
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

/** Full Stop's fourth: a dot of ink that flies like a bullet. Over whom it meets it swells to a giant period and comes down on them. From then on this stands at their feet. */
public class PeriodShot extends OwnShot {
    /** Entity id of whom it falls on plus one, 0 while it flies; and whether it is down. */
    private static final EntityDataAccessor<Integer> OVER = SynchedEntityData.defineId(PeriodShot.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DOWN = SynchedEntityData.defineId(PeriodShot.class, EntityDataSerializers.BOOLEAN);

    private @Nullable LivingEntity target;
    /** This side's age when it began to fall and when it was down. */
    private int since, landed;

    public PeriodShot(EntityType<? extends PeriodShot> type, Level level) {
        super(type, level);
    }

    /** Entity id of whom it falls on, or -1. */
    public int over() {
        return entityData.get(OVER) - 1;
    }

    public boolean down() {
        return entityData.get(DOWN);
    }

    /** Ticks since it began to fall, and since it was down. */
    public float falling(float partial) {
        return tickCount - since + partial;
    }

    public float lying(float partial) {
        return tickCount - landed + partial;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (OVER.equals(key)) since = tickCount;
        if (DOWN.equals(key)) landed = tickCount;
    }

    @Override
    protected double speed() {
        return PERIOD_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        if (down()) {
            if (tickCount - landed == 5) GunFx.sound(level, position(), FullStop.BELL, 1, 1);
            if (tickCount - landed > SLAM_SHOWN) discard();
            return;
        }
        if (over() >= 0) {
            // Whoever is gone by now leaves the place where they stood.
            if (target != null && target.isAlive()) setPos(target.position());
            if (tickCount - since >= SLAM_TICKS) slam(level, owner);
            return;
        }
        Vec3 from = position(), way = getDeltaMovement(), to = from.add(way);
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity met = struck(owner, from, end, 0.15);
        for (double d = 0.5; d < from.distanceTo(end); d += 0.9) if (tickCount > 1 || d > 1.5) GunFx.show(level, GunSprite.of(FullStop.GUN, "ink", 7, 0.24f), from.lerp(end, d / from.distanceTo(end)));
        if (met != null) {
            target = met;
            setDeltaMovement(Vec3.ZERO);
            setPos(met.position());
            entityData.set(OVER, met.getId() + 1);
            KitFx.sound(level, met.position(), SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.7f, 0.55f);
        } else if (wall != null) {
            LooseHits.shot(level, wall, way, LooseHits.byDamage(damage), owner);
            GunFx.show(level, GunSprite.of(FullStop.GUN, "splat", 12, 1.1f), end.subtract(way.normalize().scale(0.1)));
            miss(owner);
        } else if (tickCount > PERIOD_LIFE) {
            miss(owner);
        } else {
            setPos(to);
        }
    }

    /** Only on an enemy: the big one at a wall is a miss like any other. */
    private void miss(ServerPlayer owner) {
        FullStop.missed(owner, true);
        discard();
    }

    private void slam(ServerLevel level, ServerPlayer owner) {
        entityData.set(DOWN, true);
        Vec3 at = position().add(0, 0.5, 0);
        boolean stands = target != null && target.isAlive();
        for (LivingEntity near : around(owner, at, PUNCTUATION_RADIUS)) if (near != target) splash(owner, near, PUNCTUATION_WAVE, Vec3.ZERO);
        if (stands) {
            hit(owner, target, damage, Vec3.ZERO, 3);
            if (target.isDeadOrDying()) FullStop.refill(owner);
        }
        Push.blast(level, at, PUNCTUATION_RADIUS, LooseHits.FULL_STOP, owner);
        GunFx.shake(owner, FullStop.GUN.tier(), 1);
        GunFx.sound(level, at, FullStop.SLAM, 1.1f, 1);
        KitFx.sound(level, at, SoundEvents.MACE_SMASH_GROUND, 0.9f, 0.8f);
        GunFx.show(level, GunSprite.of(FullStop.GUN, "ink", 14, 0.4f), at.add(0, 0.3, 0), 16, 0.5, 0.42);
        Vec3 floor = BigFx.floor(level, at, 3, this);
        // Behind the ink, or white ink on black.
        GunFx.show(level, GunSprite.kit("ring", 8, 1.6f).tint(0xFFFFFF).growing((float) PUNCTUATION_RADIUS * 1.25f).onFloor(), floor.add(0, 0.12, 0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OVER, 0).define(DOWN, false);
    }
}
