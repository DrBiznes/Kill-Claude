package com.killclaude.combat.gun.own.ducklauncher;

import static com.killclaude.combat.gun.own.ducklauncher.DuckLauncherTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Rubber Duck Launcher: a duck that bounces twice, quacks each time, and bursts on an enemy or the next thing it touches. */
public class DuckShot extends OwnShot {
    /** From its middle to its belly. */
    public static final double HALF = 0.2;

    private int bounces;

    public DuckShot(EntityType<? extends DuckShot> type, Level level) {
        super(type, level);
    }

    @Override
    protected double speed() {
        return DUCK_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        Vec3 from = position(), way = getDeltaMovement(), to = from.add(way);
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity target = struck(owner, from, end, HALF);
        if (target != null) {
            burst(level, owner, target.getBoundingBox().inflate(HALF).clip(from, end).orElse(from), target);
            return;
        }
        if (wall != null) {
            boolean loose = LooseHits.shot(level, wall, way, LooseHits.byDamage(damage), owner);
            Vec3 out = Vec3.atLowerCornerOf(wall.getDirection().getNormal());
            // Something loose has sides of its own, so it can't be bounced off.
            if (loose || SableBridge.bodyAt(level, wall.getBlockPos()) != null || bounces >= DUCK_BOUNCES) {
                burst(level, owner, end, null);
                return;
            }
            bounces++;
            setPos(end.add(out.scale(HALF)));
            Vec3 back = way.subtract(out.scale(way.dot(out) * (1 + DUCK_BOUNCE)));
            // It hops: along a floor it would roll otherwise.
            setDeltaMovement(out.y > 0 ? new Vec3(back.x, Math.max(back.y, DUCK_HOP), back.z) : back);
            KitFx.sound(level, end, DuckLauncher.QUACK.get(), 0.7f, 0.95f + 0.15f * bounces);
            GunFx.show(level, GunSprite.kit("puff", 5, 0.3f).growing(1.6f), end);
        } else {
            setPos(to);
            setDeltaMovement(way.add(0, -DUCK_GRAVITY, 0));
        }
        if (tickCount > DUCK_LIFE) burst(level, owner, position(), null);
    }

    private void burst(ServerLevel level, ServerPlayer owner, Vec3 at, @Nullable LivingEntity first) {
        if (first != null) hit(owner, first, damage, away(at, first), 2);
        for (LivingEntity near : around(owner, at, DUCK_RADIUS)) if (near != first) splash(owner, near, damage, away(at, near));
        Push.blast(level, at, DUCK_RADIUS, LooseHits.DUCK, owner);
        KitFx.sound(level, at, DuckLauncher.QUACK.get(), 1.1f, 1.45f);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.45f, 1.7f);
        // Feathers, bathwater and a ring as wide as it hurts.
        GunFx.show(level, GunSprite.kit("ring", 7, 0.6f).growing((float) (DUCK_RADIUS * 2 / 0.6)).tint(0xFFE880), at);
        GunFx.show(level, GunSprite.kit("puff", 9, 0.9f).growing(1.6f).tint(0xEAF6FF), at, 4, 0.4, 0.02);
        GunFx.show(level, GunSprite.of(DuckLauncher.GUN, "feather", 16, 0.3f), at.add(0, 0.2, 0), 12, 0.35, 0.14);
        KitFx.particles(level, ParticleTypes.BUBBLE_POP, at, 16, 0.6, 0.05);
        KitFx.particles(level, ParticleTypes.SPLASH, at, 20, 0.5, 0.05);
        discard();
    }

    private static Vec3 away(Vec3 from, LivingEntity target) {
        Vec3 way = target.getBoundingBox().getCenter().subtract(from).multiply(1, 0, 1);
        return way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.normalize().scale(DUCK_PUSH);
    }
}
