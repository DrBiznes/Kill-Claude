package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Ban Hammer: one swing from below that sends them off, and whoever is stopped by a wall is hurt once more. */
final class Ban implements Special {
    @Override
    public int recharge() {
        return BAN_RECHARGE;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        if (use.age == 0) {
            MeleeItem.show(player, Move.BAN, 1, Vec3.ZERO, 0);
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.5f);
        }
        if (use.age < BAN_LANDS) return true;

        MeleeItem.show(player, Move.LANDED, 1, KitTargeting.horizontalLook(player).scale(0.2), 0);
        MeleeFx.banned(player, BAN_REACH);
        LooseHits.swing(player, BAN_REACH, BAN_ARC, LooseHits.BAN);
        for (LivingEntity target : KitTargeting.cone(player, BAN_REACH, BAN_ARC)) {
            boolean light = target instanceof KcEnemy enemy && enemy.isLaunchable();
            weapon.strike(player, target, DamageEvent.Kind.MELEE, BAN_DAMAGE, light ? BAN_PUSH : 0.8, light ? BAN_LIFT : 0.2, 4);
            if (light) fly(player, weapon, target);
        }
        return false;
    }

    private static void fly(ServerPlayer player, MeleeItem weapon, LivingEntity target) {
        double[] fast = {0};
        DelayedHits.repeat(1, BAN_FLIES, i -> {
            if (!target.isAlive() || !player.isAlive() || target.level() != player.level()) return false;
            double speed = target.getDeltaMovement().horizontalDistance();
            if (target.horizontalCollision && fast[0] > BAN_WALL_SPEED) {
                weapon.strike(player, target, DamageEvent.Kind.AREA, BAN_WALL_DAMAGE, 0, 0, 6);
                MeleeFx.wall(target);
                return false;
            }
            fast[0] = Math.max(speed, fast[0] * 0.8);
            KitFx.particles(player.serverLevel(), KitFx.TEAL, target.getBoundingBox().getCenter(), 2, 0.2, 0);
            return true;
        });
    }
}
