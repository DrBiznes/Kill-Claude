package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.combat.melee.kit.LegendaryFx;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Hard Fork: thrown at the sky, it comes down as big as a tower where you look. From where it stands the ground splits in two,
 * and each crack in two again: a fork of forks. Each crack hurts whoever it runs under, once.
 */
final class Fork implements Special {
    private static final double SKY = 34;
    private static final float SIZE = 8;
    /** When the hand has let go of it. */
    private static final int THROWN = 5;

    @Override
    public int recharge() {
        return FORK_RECHARGE;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        if (use.age == 0) {
            MeleeItem.show(player, Move.JAVELIN, 1, Vec3.ZERO, 0);
            KitFx.sound(player, SoundEvents.TRIDENT_THROW.value(), 1, 0.7f);
            // Up from the throwing hand, to the right of what one looks at.
            Vec3 ahead = KitTargeting.horizontalLook(player), hand = player.getEyePosition().add(ahead.scale(2.5)).add(-ahead.z * 1.4, 0, ahead.x * 1.4);
            LegendaryFx.thrust(player.serverLevel(), Palette.TEAL, hand, hand.add(0, 12, 0), 8);
            LegendaryFx.fly(player.serverLevel(), Palette.TEAL, hand, hand.add(0, 22, 0), 1.2, THROWN + 1, "hard_fork:tine");
        }
        if (use.age < THROWN) return true;
        use.done = true;
        fall(player, weapon, aim(player), KitTargeting.horizontalLook(player), use.hit);
        return false;
    }

    /** Where the player looks, on the floor. */
    private static Vec3 aim(ServerPlayer player) {
        Vec3 from = player.getEyePosition(), to = from.add(player.getLookAngle().scale(FORK_AIM));
        var hit = player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 at = hit.getType() == HitResult.Type.MISS ? to : hit.getLocation().subtract(player.getLookAngle().scale(0.3));
        return BigFx.floor(player.serverLevel(), at, 40, player);
    }

    private static void fall(ServerPlayer player, MeleeItem weapon, Vec3 at, Vec3 way, Set<Integer> hit) {
        ServerLevel level = player.serverLevel();
        float yaw = player.getYRot();
        // A drawing on a wall is 0.7 of its size, and its middle is what is placed: the points end a little under the floor.
        Vec3 stands = at.add(0, SIZE * 1.1, 0);
        var shown = BigFx.giant(level, new ItemStack(weapon), stands.add(0, SKY, 0), yaw, true, SIZE, FORK_FALLS - 2, FORK_FALLS + 50);
        DelayedHits.later(2, () -> BigFx.move(shown, stands));
        // The whole arena knows: the air goes green-dark, and it rains light where the fork will stand.
        LegendaryFx.gloom(level, Palette.TEAL, at, 40, FORK_FALLS + 46);
        LegendaryFx.storm(level, Palette.TEAL, at, 18, FORK_FALLS + 46);
        KitFx.sound(level, at, SoundEvents.TRIDENT_THUNDER.value(), 1.5f, 0.8f);
        DelayedHits.repeat(1, FORK_FALLS, t -> {
            if (t % 3 == 0) {
                // Lightning that closes in on the spot.
                double r = FORK_RADIUS * 2 * (1 - t / (double) FORK_FALLS) + 1;
                for (int i = 0; i < 3; i++) {
                    Vec3 foot = at.add(Math.cos(t + i * 2.09) * r, 0, Math.sin(t + i * 2.09) * r);
                    LegendaryFx.bolt(level, Palette.TEAL, foot.add(0, 16, 0), foot, 0.14, 4);
                    LegendaryFx.burst(level, Palette.TEAL, foot.add(0, 0.2, 0), 5, 0.8, 8);
                }
            }
            if (t < FORK_FALLS - 1) return true;
            if (!player.isAlive() || player.level() != level) return false;
            for (int i = 0; i < 5; i++) LegendaryFx.bolt(level, Palette.TEAL, at.add(Math.cos(i * 1.26) * 7, 30, Math.sin(i * 1.26) * 7), at, 0.34, 10);
            LegendaryFx.ring(level, Palette.TEAL, at, FORK_RADIUS, 14);
            LegendaryFx.ring(level, Palette.TEAL, at, FORK_RADIUS * 2.4, 22);
            LegendaryFx.burst(level, Palette.TEAL, at.add(0, 0.8, 0), 70, FORK_RADIUS, 22);
            LegendaryFx.pillar(level, Palette.TEAL, at, 0.3, 20, 16);
            for (int i = 0; i < 10; i++) {
                Vec3 out = new Vec3(Math.cos(i * Math.PI / 5), 0, Math.sin(i * Math.PI / 5));
                spikes(player, at.add(out.scale(2)), at.add(out.scale(FORK_RADIUS)), 1.6, 3, 36);
            }
            KitFx.sound(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5f, 0.7f);
            KitFx.sound(level, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.5f, 0.5f);
            for (LivingEntity target : around(player, at, FORK_RADIUS)) {
                boolean light = target instanceof KcEnemy enemy && enemy.isLaunchable();
                weapon.strike(player, target, DamageEvent.Kind.AREA, FORK_DAMAGE, 0.4, light ? FORK_LAUNCH : 0.2, 8);
            }
            for (int side = -1; side <= 1; side += 2) crack(player, weapon, at, way.yRot((float) Math.toRadians(side * CRACK_ANGLE)), hit, 1);
            return false;
        });
    }

    /** One crack runs out, and at its end it is two. */
    private static void crack(ServerPlayer player, MeleeItem weapon, Vec3 from, Vec3 way, Set<Integer> hit, int forksLeft) {
        ServerLevel level = player.serverLevel();
        int ticks = (int) Math.ceil(CRACK_LENGTH / CRACK_SPEED);
        Vec3[] head = {from};
        DelayedHits.repeat(1, ticks, t -> {
            if (!player.isAlive() || player.level() != level) return false;
            Vec3 next = BigFx.floor(level, head[0].add(way.scale(CRACK_SPEED)).add(0, 2, 0), 8, player);
            LegendaryFx.crack(level, Palette.TEAL, head[0], next, 50);
            spikes(player, head[0], next, 0.8 + (t % 3) * 0.35, 2, 40);
            LegendaryFx.beam(level, Palette.TEAL, head[0].add(0, 0.25, 0), next.add(0, 0.25, 0), 0.22, 14);
            BigFx.crumbs(level, next, 10);
            if (t % 2 == 0) KitFx.sound(level, next, SoundEvents.DEEPSLATE_BREAK, 1, 0.6f);
            head[0] = next;
            for (LivingEntity target : around(player, next, CRACK_WIDTH / 2 + 0.6)) {
                if (hit.add(target.getId())) weapon.strike(player, target, DamageEvent.Kind.AREA, CRACK_DAMAGE, 0.2, 0.45, 4);
            }
            if (t < ticks - 1) return true;
            LegendaryFx.bolt(level, Palette.TEAL, next.add(0, 24, 0), next, 0.3, 9);
            if (forksLeft > 0) {
                // Where it splits, a fork of light breaks out of the floor.
                LegendaryFx.plane(level, Palette.TEAL, "hard_fork:tine", next, way, 3, Fx.Motion.RISE, 30);
                LegendaryFx.ring(level, Palette.TEAL, next, 2.5, 10);
                KitFx.sound(level, next, SoundEvents.LIGHTNING_BOLT_IMPACT, 1, 1.2f);
                for (int side = -1; side <= 1; side += 2) crack(player, weapon, next, way.yRot((float) Math.toRadians(side * CRACK_ANGLE)), hit, forksLeft - 1);
            } else {
                // And at every end one comes down.
                LegendaryFx.plane(level, Palette.TEAL, "hard_fork:tine", next, way, 5.5, Fx.Motion.FALL, 36);
                LegendaryFx.pillar(level, Palette.TEAL, next, 0.35, 12, 16);
                LegendaryFx.burst(level, Palette.TEAL, next.add(0, 0.5, 0), 24, 2.5, 16);
            }
            return false;
        });
    }

    /** Spikes of light, but none so close to the thrower that they would stand in front of their eyes. */
    private static void spikes(ServerPlayer player, Vec3 from, Vec3 to, double height, int count, int ticks) {
        if (to.subtract(player.position()).horizontalDistance() < 4 || from.subtract(player.position()).horizontalDistance() < 4) return;
        LegendaryFx.spikes(player.serverLevel(), Palette.TEAL, from, to, height, count, ticks);
    }

    /** Everyone whose feet are within so far of a place, on about its height. */
    private static java.util.List<LivingEntity> around(ServerPlayer player, Vec3 at, double radius) {
        return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius + 2, 4, radius + 2),
                e -> KitTargeting.isValidTarget(player, e) && e.position().subtract(at).horizontalDistance() - e.getBbWidth() / 2 <= radius);
    }
}
