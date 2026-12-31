package com.killclaude.combat.gun.own.shipit;

import static com.killclaude.combat.gun.own.shipit.ShipItTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.physics.Push;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Ship It: a rocket that gets faster as it goes and takes a whole corner of the room with it. Out of the blast come the hotfixes ({@link HotfixShot}). */
public class RocketShot extends OwnShot {
    public RocketShot(EntityType<? extends RocketShot> type, Level level) {
        super(type, level);
    }

    @Override
    protected double speed() {
        return SHIP_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        Vec3 from = position(), way = getDeltaMovement();
        way = way.normalize().scale(Math.min(SHIP_TOP_SPEED, way.length() * SHIP_FASTER));
        Vec3 to = from.add(way);
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity target = struck(owner, from, end, 0.3);
        if (target != null) {
            blast(level, owner, target.getBoundingBox().inflate(0.3).clip(from, end).orElse(from), target);
            return;
        }
        if (wall != null) {
            LooseHits.shot(level, wall, way, LooseHits.byDamage(damage), owner);
            blast(level, owner, end.add(Vec3.atLowerCornerOf(wall.getDirection().getNormal()).scale(0.3)), null);
            return;
        }
        setPos(to);
        setDeltaMovement(way);
        Vec3 tail = from.subtract(way.normalize().scale(0.5));
        KitFx.particles(level, ParticleTypes.SOUL_FIRE_FLAME, tail, 3, 0.05, 0.01);
        KitFx.particles(level, ParticleTypes.LARGE_SMOKE, tail, 1, 0.08, 0.01);
        KitFx.particles(level, KitFx.TEAL_BIG, tail, 2, 0.1, 0);
        if (tickCount > SHIP_LIFE) blast(level, owner, to, null);
    }

    private void blast(ServerLevel level, ServerPlayer owner, Vec3 at, @Nullable LivingEntity met) {
        if (met != null) hit(owner, met, damage, away(at, met), 3);
        for (LivingEntity near : around(owner, at, SHIP_RADIUS)) {
            if (near != met) splash(owner, near, damage * share(Math.sqrt(near.getBoundingBox().distanceToSqr(at))), away(at, near));
        }
        Push.blast(level, at, SHIP_RADIUS, LooseHits.GRENADE, owner);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.8f, 0.7f);
        KitFx.sound(level, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.4f, 0.8f);
        KitFx.particles(level, ParticleTypes.EXPLOSION_EMITTER, at, 1, 0, 0);
        KitFx.particles(level, ParticleTypes.SOUL_FIRE_FLAME, at, 60, 0.4, 0.25);
        BigFx.shockwave(level, BigFx.floor(level, at, 4, this).add(0, 0.15, 0), 1, SHIP_RADIUS, 5, BigFx.TEAL_HUGE);
        BigFx.ball(level, at, 1.8, KitFx.TEAL_BIG, 40);

        List<Mob> wanted = level.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(SHIP_HOTFIX_RANGE),
                e -> KitTargeting.isValidTarget(owner, e) && e.getBoundingBox().getCenter().distanceTo(at) <= SHIP_HOTFIX_RANGE);
        wanted.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        for (int i = 0; i < SHIP_HOTFIXES; i++) {
            // Up and out first, each its own way, so that they are seen before they arrive.
            double a = i * Math.PI * 2 / SHIP_HOTFIXES + tickCount;
            Vec3 out = new Vec3(Math.cos(a) * 0.7, 1, Math.sin(a) * 0.7);
            if (ShipIt.HOTFIX.shoot(owner, gun, damage * SHIP_HOTFIX, at.add(0, 0.5, 0), out) instanceof HotfixShot hotfix) {
                hotfix.seek(wanted.isEmpty() ? null : wanted.get(i % wanted.size()), 5 + i * 2);
            }
        }
        discard();
    }

    /** How much of the blast arrives so far from it. */
    public static double share(double distance) {
        return Mth.clampedMap(distance, SHIP_FULL, SHIP_RADIUS, 1, SHIP_EDGE);
    }

    private static Vec3 away(Vec3 from, LivingEntity target) {
        Vec3 way = target.getBoundingBox().getCenter().subtract(from).multiply(1, 0, 1);
        return way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.normalize().scale(SHIP_PUSH).add(0, 0.25, 0);
    }
}
