package com.killclaude.combat.gun.own.shipit;

import static com.killclaude.combat.gun.own.shipit.ShipItTuning.*;

import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What comes out of Ship It's blast: a small rocket that goes up and out, then turns to the enemy it was given and gets there. With nobody to go to it pops in the air. */
public class HotfixShot extends OwnShot {
    private @Nullable LivingEntity target;
    private int after = 5;

    public HotfixShot(EntityType<? extends HotfixShot> type, Level level) {
        super(type, level);
    }

    /** @param after ticks it flies its own way first */
    void seek(@Nullable LivingEntity target, int after) {
        this.target = target;
        this.after = after;
    }

    @Override
    protected double speed() {
        return HOTFIX_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        Vec3 from = position(), way = getDeltaMovement();
        boolean out = tickCount <= after;
        if (out) {
            way = way.scale(0.9);
            // It was born inside the blast: nothing stops it yet but a wall, which sends it back.
            if (wall(from, from.add(way)) != null) way = way.reverse();
        } else if (target != null && KitTargeting.isValidTarget(owner, target)) {
            Vec3 wants = target.getBoundingBox().getCenter().subtract(from).normalize().scale(HOTFIX_SPEED * (1 + (tickCount - after) * 0.06));
            way = way.lerp(wants, Math.min(1, 0.15 + (tickCount - after) * 0.06));
        }
        Vec3 to = from.add(way);
        if (!out) {
            var wall = wall(from, to);
            Vec3 end = wall == null ? to : world(wall);
            LivingEntity met = struck(owner, from, end, 0.35);
            if (met != null || wall != null || tickCount > HOTFIX_LIFE || target == null && tickCount > after + 6) {
                pop(level, owner, met == null ? end : met.getBoundingBox().getCenter(), met);
                return;
            }
        }
        setPos(to);
        setDeltaMovement(way);
        KitFx.particles(level, ParticleTypes.SOUL_FIRE_FLAME, from, 1, 0.02, 0);
        KitFx.particles(level, KitFx.TEAL_SMALL, from, 1, 0.03, 0);
    }

    private void pop(ServerLevel level, ServerPlayer owner, Vec3 at, @Nullable LivingEntity met) {
        if (met != null) splash(owner, met, damage, getDeltaMovement().multiply(1, 0, 1).normalize().scale(0.2));
        KitFx.sound(level, at, SoundEvents.FIREWORK_ROCKET_BLAST, 0.6f, 1.4f + level.random.nextFloat() * 0.4f);
        KitFx.particles(level, KitFx.TEAL_BIG, at, 10, 0.3, 0.05);
        KitFx.particles(level, ParticleTypes.SOUL_FIRE_FLAME, at, 8, 0.1, 0.08);
        discard();
    }
}
