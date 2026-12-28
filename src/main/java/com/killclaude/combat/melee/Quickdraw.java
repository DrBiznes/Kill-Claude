package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.motion.Motions;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Zero Latency: into the sheath, wait for the glint, let go. Nothing seems to happen, and then everybody around is cut. Whoever lets go right at the glint does more. */
final class Quickdraw implements Special {
    private static final ResourceLocation SLOW = KcIds.id("zero_latency_sheathed");

    @Override
    public int recharge() {
        return DRAW_RECHARGE;
    }

    @Override
    public int recharge(Use use) {
        return use.done ? DRAW_RECHARGE : DRAW_CALLED_OFF;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        if (use.age == 0) {
            MeleeItem.show(player, Move.SHEATHE, 1, Vec3.ZERO, 0);
            KitFx.sound(player, SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.8f, 1.4f);
            var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            // Never saved, and gone with end().
            if (speed != null && !speed.hasModifier(SLOW)) speed.addTransientModifier(new AttributeModifier(SLOW, DRAW_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (use.age == DRAW_READY) {
            KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.8f);
            Vec3 hip = player.position().add(0, 1.1, 0).add(player.getLookAngle().scale(0.9));
            KitFx.particles(player.serverLevel(), ParticleTypes.END_ROD, hip, 6, 0.05, 0.08);
        }
        if (held && use.age < DRAW_READY + DRAW_HOLD) return true;
        // Too soon: the sword just comes out again.
        if (use.age < DRAW_READY) return false;

        use.done = true;
        boolean sharp = use.age <= DRAW_READY + DRAW_SHARP;
        MeleeItem.show(player, Move.QUICKDRAW, 1, Vec3.ZERO, 0);
        List<LivingEntity> targets = KitTargeting.cylinder(player, DRAW_REACH, DRAW_DOWN, DRAW_UP);
        MeleeFx.drawn(player, DRAW_REACH, targets, sharp);
        DelayedHits.later(DRAW_LATE, () -> {
            if (!player.isAlive()) return;
            KitFx.sound(player, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1, 1.6f);
            LooseHits.swing(player, DRAW_REACH, 180, LooseHits.DRAW);
            for (LivingEntity target : targets) {
                if (target.isAlive() && target.level() == player.level()) weapon.strike(player, target, DamageEvent.Kind.AREA, sharp ? DRAW_SHARP_DAMAGE : DRAW_DAMAGE, 0.3, 0.15, sharp ? 8 : 5);
            }
        });
        return false;
    }

    @Override
    public void end(ServerPlayer player) {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SLOW);
    }
}
