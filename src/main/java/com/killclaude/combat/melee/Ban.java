package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Kit;
import com.killclaude.combat.melee.kit.Lingering;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.RareFx;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Ban Hammer. Its second blow bans whom it hits (marked, a sign over their head). RMB: a gavel as tall as a house comes down out of the
 * sky on whoever you look at, with a wave round it, and whoever it throws into a wall is hurt once more (docs/m1b/melee/rework_ban_hammer.md).
 */
final class Ban implements Special {
    private static final Palette RED = Palette.BLOOD;
    private static final String GAVEL = "ban_hammer:gavel", SIGN = "ban_hammer:banned";
    private static final float GAVEL_SLANT = (float) Math.toRadians(55);

    @Override
    public int recharge() {
        return BAN_RECHARGE;
    }

    /** The swing flings chips off the floor; the blow from above breaks it, and bans. */
    @Override
    public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
        ServerLevel level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player), right = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 end = Kit.ground(player, player.position().add(ahead.scale(hit.reach * 0.7)));
        if (hit.way != Hit.Way.DOWN) {
            RareFx.rubble(level, end.add(0, 0.2, 0), right.scale(-1), 3, 100, 6, Fx.floor(level, end), 18);
            for (LivingEntity target : targets) RareFx.burst(level, RED, target.getBoundingBox().getCenter(), 10, 1.3, 10);
            return;
        }
        RareFx.rubble(level, end.add(0, 0.2, 0), ahead, 4, 360, 16, Fx.floor(level, end), 26);
        RareFx.ring(level, RED, end, 3, 9);
        for (int i = -2; i <= 2; i++) {
            double a = i * 0.6;
            RareFx.crack(level, RED, end, end.add(ahead.scale(Math.cos(a) * 2.6)).add(right.scale(Math.sin(a) * 2.6)), 22);
        }
        for (int side = -1; side <= 1; side += 2) RareFx.pillar(level, RED, end.add(right.scale(side * 1.8)), 0.25, 2.4, 9);
        for (LivingEntity target : targets) ban(player, weapon, target);
    }

    /** Marked, and seen to be: the sign stays over their head as long as the mark does. */
    private static void ban(ServerPlayer player, MeleeItem weapon, LivingEntity target) {
        if (!target.isAlive()) return;
        Statuses.hold(player, target, Status.MARK, BANNED_TICKS, 1);
        ServerLevel level = player.serverLevel();
        Lingering.start(player, "ban_hammer_sign_" + target.getId(), BANNED_TICKS, age -> {
            if (!player.getMainHandItem().is(weapon) || !target.isAlive() || !Statuses.has(target, Status.MARK)) return false;
            if (age % 4 == 0) RareFx.hover(level, RED, SIGN, target.position().add(0, target.getBbHeight() + 0.6, 0), 0.42, 6, target.getId());
            return true;
        });
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        ServerLevel level = player.serverLevel();
        if (use.age == 0) {
            use.done = true;
            MeleeItem.show(player, Move.CAST, 1, Vec3.ZERO, 0);
            RareFx.pillar(level, RED, player.position().add(use.way.scale(-0.6)), 0.2, 3.5, 8);
            RareFx.ring(level, RED, player.position(), 2, 8);
            KitFx.sound(player, SoundEvents.BELL_BLOCK, 1.2f, 0.5f);
            // Kept from here on: the gavel comes down where they stood when it was called.
            use.before = mark(player);
        }
        if (use.age == BAN_FALLS) {
            // At a slant and gone soon after it lands, so that it doesn't stand as a wall in front of whoever called it.
            RareFx.plane(level, RED, GAVEL, use.before, use.way.scale(-1).yRot(GAVEL_SLANT), 5, Fx.Motion.FALL, BAN_LANDS - BAN_FALLS + 3);
            KitFx.sound(level, use.before, SoundEvents.MACE_SMASH_AIR, 1.5f, 0.5f);
        }
        if (use.age < BAN_LANDS) return true;
        slam(player, weapon, use.before, use.way);
        return false;
    }

    /** The floor under the first one on the line of the player's look, or a spot ahead. */
    private static Vec3 mark(ServerPlayer player) {
        Vec3 look = KitTargeting.horizontalLook(player);
        LivingEntity first = null;
        for (LivingEntity target : Kit.line(player, player.getEyePosition(), player.getEyePosition().add(player.getLookAngle().scale(BAN_AIM)), 2.5)) {
            if (first == null || target.distanceToSqr(player) < first.distanceToSqr(player)) first = target;
        }
        if (first != null) return Kit.ground(player, first.position());
        Vec3 ahead = Kit.aim(player, BAN_AIM);
        return ahead.distanceTo(player.position()) < BAN_EMPTY ? ahead : Kit.ground(player, player.position().add(look.scale(BAN_EMPTY)));
    }

    private static void slam(ServerPlayer player, MeleeItem weapon, Vec3 at, Vec3 way) {
        ServerLevel level = player.serverLevel();
        MeleeItem.show(player, Move.LANDED, 1, Vec3.ZERO, 0);
        LooseHits.swing(player, BAN_WAVE_RADIUS, 180, LooseHits.BAN);
        for (LivingEntity target : Kit.around(player, at, BAN_WAVE_RADIUS)) {
            boolean full = target.position().subtract(at).horizontalDistance() - target.getBbWidth() / 2 <= BAN_RADIUS;
            boolean light = Kit.isLight(target), boss = Kit.isBoss(target);
            weapon.strike(player, target, DamageEvent.Kind.AREA, full ? BAN_DAMAGE : BAN_WAVE_DAMAGE, boss ? 0 : light ? BAN_PUSH : 0.8, boss ? 0 : light ? BAN_LIFT : 0.2, full ? 8 : 4);
            ban(player, weapon, target);
            RareFx.burst(level, RED, target.getBoundingBox().getCenter(), full ? 16 : 8, full ? 1.8 : 1, 12);
            if (light) fly(player, weapon, target);
        }
        RareFx.ring(level, RED, at, BAN_RADIUS, 10);
        RareFx.ring(level, RED, at, BAN_WAVE_RADIUS, 16);
        RareFx.rubble(level, at.add(0, 0.3, 0), way, BAN_WAVE_RADIUS, 360, 28, Fx.floor(level, at), 28);
        RareFx.burst(level, RED, at.add(0, 0.5, 0), 22, BAN_RADIUS * 1.4, 14);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5 + 0.3;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            RareFx.crack(level, RED, at.add(out), at.add(out.scale(BAN_WAVE_RADIUS * 0.85)), 34);
            if (i % 2 == 0) RareFx.spikes(level, RED, at.add(out.scale(2.6)), at.add(out.scale(BAN_RADIUS + 2)), 0.9, 3, 16);
        }
        // The word of the judge, over it all.
        RareFx.sprite(level, RED, SIGN, at.add(0, 8.2, 0), 1.6, 0.8, 18);
        KitFx.sound(level, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.5f, 0.6f);
        KitFx.sound(level, at, SoundEvents.ANVIL_LAND, 1, 0.6f);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 0.6f);
    }

    /** Watches somebody who was thrown. It ends with the weapon, and when its owner falls or leaves. */
    private static void fly(ServerPlayer player, MeleeItem weapon, LivingEntity target) {
        double[] fast = {0};
        Lingering.start(player, "ban_hammer_fly_" + target.getId(), BAN_FLIES, age -> {
            if (!player.getMainHandItem().is(weapon) || !target.isAlive() || target.level() != player.level()) return false;
            double speed = target.getDeltaMovement().horizontalDistance();
            if (target.horizontalCollision && fast[0] > BAN_WALL_SPEED) {
                weapon.strike(player, target, DamageEvent.Kind.AREA, BAN_WALL_DAMAGE, 0, 0, 6);
                wall(target);
                return false;
            }
            fast[0] = Math.max(speed, fast[0] * 0.8);
            if (age % 2 == 0 && speed > 0.2) RareFx.burst(player.serverLevel(), RED, target.getBoundingBox().getCenter(), 3, 0.5, 8);
            return true;
        });
    }

    /** Somebody has met a wall. */
    private static void wall(LivingEntity target) {
        ServerLevel level = (ServerLevel) target.level();
        Vec3 at = target.getBoundingBox().getCenter();
        RareFx.burst(level, RED, at, 24, 1.8, 14);
        RareFx.rubble(level, at, new Vec3(1, 0, 0), 2.5, 360, 10, Fx.floor(level, target.position()), 20);
        KitFx.sound(level, at, SoundEvents.ANVIL_LAND, 0.7f, 1.3f);
    }
}
