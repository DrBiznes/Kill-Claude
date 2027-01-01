package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import java.util.Comparator;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Git Pull: the hook flies out. Somebody light comes to you, and somebody heavy is what you come to. */
final class Hook implements Special {
    @Override
    public int recharge() {
        return HOOK_RECHARGE;
    }

    @Override
    public int recharge(Use use) {
        return use.caught == null ? HOOK_MISSED : HOOK_RECHARGE;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        if (use.age == 0) {
            KitFx.sound(player, SoundEvents.CHAIN_PLACE, 1, 0.8f);
            use.caught = KitTargeting.lane(player, HOOK_REACH, HOOK_WIDTH).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
            if (use.caught == null) {
                MeleeItem.show(player, Move.HOOK, 1, Vec3.ZERO, 0);
                chain(player, player.getEyePosition().add(player.getLookAngle().scale(HOOK_REACH)), 7);
                return false;
            }
            Vec3 way = KitTargeting.away(player, use.caught);
            int glide = (int) Math.ceil(gap(player, use.caught) / HOOK_SPEED);
            boolean come = comes(use.caught);
            MeleeItem.show(player, Move.HOOK, 1, come || glide <= 0 ? Vec3.ZERO : way.scale(HOOK_SPEED), come ? 0 : Math.max(0, glide));
            weapon.strike(player, use.caught, DamageEvent.Kind.MELEE, HOOK_DAMAGE, 0, 0, 0);
            KitFx.sound(use.caught, SoundEvents.CHAIN_BREAK, 1, 0.7f);
            Fx.burst(player.serverLevel(), Palette.STEEL, use.caught.getBoundingBox().getCenter(), 8, 0.9, 8);
        }
        LivingEntity caught = use.caught;
        if (caught == null || !caught.isAlive() || caught.level() != player.level()) return false;
        chain(player, caught.getBoundingBox().getCenter(), 2);
        double gap = gap(player, caught);
        if (gap <= 0.2 || use.age >= HOOK_TICKS) {
            // Whoever arrives needs a moment to find their feet.
            if (comes(caught)) {
                caught.setDeltaMovement(Vec3.ZERO);
                caught.hurtMarked = true;
                Combat.api().hitStop(caught, HOOK_STUN);
            }
            return false;
        }
        if (comes(caught)) {
            Vec3 in = KitTargeting.away(caught, player).scale(Math.min(HOOK_SPEED, gap));
            // Level with the player, so that nobody hangs on a step or falls into a gap on the way.
            double up = Math.clamp((player.getY() + 0.4 - caught.getY()) * 0.3, -0.4, 0.5);
            caught.setDeltaMovement(in.x, up, in.z);
            caught.hurtMarked = true;
            caught.resetFallDistance();
        } else {
            player.resetFallDistance();
        }
        return true;
    }

    /** Iron links from the hand, with the hook at their end. */
    private static void chain(ServerPlayer player, Vec3 to, int ticks) {
        Vec3 from = player.getEyePosition().add(0, -0.55, 0).add(player.getLookAngle().scale(0.9));
        Fx.links(player.serverLevel(), Palette.STEEL, from, to, ticks);
        Fx.sprite(player.serverLevel(), Palette.STEEL, "git_pull:hook", to, 0.4, 0, ticks);
    }

    private static boolean comes(LivingEntity caught) {
        return caught instanceof KcEnemy enemy && enemy.isLaunchable();
    }

    /** How far there is to go until they stand in front of each other. */
    private static double gap(ServerPlayer player, LivingEntity caught) {
        return Math.hypot(caught.getX() - player.getX(), caught.getZ() - player.getZ()) - caught.getBbWidth() / 2 - HOOK_STOPS;
    }
}
