package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Pointer: a charge along the floor. Everyone in line is hit once. */
final class Skewer implements Special {
    private static final double STILL = 0.3;
    private static final int LATE = 10;

    @Override
    public int recharge() {
        return SKEWER_RECHARGE;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        if (use.age == 0) {
            MeleeItem.show(player, Move.SKEWER, 1, use.way.scale(SKEWER_SPEED), SKEWER_TICKS);
            KitFx.sound(player, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.7f, 1.5f);
        }
        for (LivingEntity target : KitTargeting.lane(player, player.getEyePosition(), use.way, SKEWER_REACH, SKEWER_WIDTH)) {
            if (use.hit.add(target.getId())) weapon.strike(player, target, DamageEvent.Kind.MELEE, SKEWER_DAMAGE, 0.7, 0.3, 3);
        }
        if (use.age % 3 == 0) LooseHits.swing(player, SKEWER_REACH, 40, LooseHits.SKEWER);
        for (int i = 0; i < 6; i++) KitFx.particles(player.serverLevel(), i > 3 ? KitFx.TEAL_BIG : KitFx.TEAL, player.position().add(0, 1.1, 0).add(use.way.scale(i * 0.5)), 1, 0.06, 0);
        // The client moves by itself and is a little behind, so it isn't over before the player has come to a stop.
        boolean moving = player.position().distanceToSqr(use.before) > STILL * STILL;
        use.before = player.position();
        return use.age < SKEWER_TICKS || moving && use.age < SKEWER_TICKS + LATE;
    }
}
