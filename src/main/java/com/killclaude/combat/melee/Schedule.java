package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import java.util.Comparator;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Cron Job: one sweep all the way round now, and the same again at this place every so often, whether you are still there or not. */
final class Schedule implements Special {
    @Override
    public int recharge() {
        return CRON_RECHARGE;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        ServerLevel level = player.serverLevel();
        Vec3 at = player.position();
        MeleeItem.show(player, Move.POLE_ROUND, 1, Vec3.ZERO, 0);
        run(player, weapon, at);
        DelayedHits.repeat(1, CRON_EVERY * CRON_RUNS, t -> {
            if (!player.isAlive() || player.level() != level) return false;
            int left = CRON_EVERY - 1 - t % CRON_EVERY;
            // The clock on the floor: a ring, and a hand that goes round once between two runs.
            if (t % 4 == 0) BigFx.ring(level, at.add(0, 0.15, 0), CRON_RADIUS, KitFx.TEAL_SMALL);
            double a = Math.PI * 2 * left / CRON_EVERY;
            BigFx.line(level, at.add(0, 0.2, 0), at.add(Math.sin(a) * CRON_RADIUS, 0.2, Math.cos(a) * CRON_RADIUS), KitFx.TEAL, 0.5);
            if (left == 0) run(player, weapon, at);
            return true;
        });
        return false;
    }

    private static void run(ServerPlayer player, MeleeItem weapon, Vec3 at) {
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < 3; i++) BigFx.ring(level, at.add(0, 0.6 + i * 0.5, 0), CRON_RADIUS * (0.95 - i * 0.12), KitFx.TEAL_BIG);
        KitFx.particles(level, net.minecraft.core.particles.ParticleTypes.SWEEP_ATTACK, at.add(0, 1, 0), 6, CRON_RADIUS * 0.4, 0);
        KitFx.sound(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8f);
        KitFx.sound(level, at, SoundEvents.BELL_BLOCK, 0.4f, 1.8f);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(CRON_RADIUS + 2, 3, CRON_RADIUS + 2),
                e -> KitTargeting.isValidTarget(player, e) && e.position().subtract(at).horizontalDistance() - e.getBbWidth() / 2 <= CRON_RADIUS)) {
            weapon.strike(player, target, DamageEvent.Kind.AREA, CRON_DAMAGE, 0.3, 0.15, 3);
        }
    }
}
