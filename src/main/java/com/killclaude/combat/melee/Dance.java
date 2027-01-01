package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.melee.kit.UncommonFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.combat.weapon.KitTuning;
import com.killclaude.motion.Motions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Tab and Shift: round and round for as long as RMB is held, faster on your feet, and you go where you like. */
final class Dance implements Special {
    private static final ResourceLocation SPEED = KcIds.id("tab_shift_dance");

    @Override
    public int recharge() {
        return DANCE_RECHARGE;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        if (!held || use.age >= DANCE_TICKS) return false;
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        // Never saved, and gone with end().
        if (speed != null && !speed.hasModifier(SPEED)) speed.addTransientModifier(new AttributeModifier(SPEED, DANCE_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        if (use.age == 0) Motions.play(player, "chain_dance", 0);
        if (use.age % DANCE_EVERY != 0) return true;
        MeleeItem.show(player, Move.DANCE, 1, Vec3.ZERO, 0);
        UncommonFx.marked(() -> MeleeFx.round(player, DANCE_RADIUS, DANCE_EVERY, use.age * 45));
        LooseHits.swing(player, DANCE_RADIUS, 180, LooseHits.CUT);
        for (LivingEntity target : KitTargeting.cylinder(player, DANCE_RADIUS, KitTuning.BLADE_REACH_DOWN, KitTuning.BLADE_REACH_UP)) {
            weapon.strike(player, target, DamageEvent.Kind.AREA, DANCE_DAMAGE, 0.15, 0.05, 1);
        }
        return true;
    }

    @Override
    public void end(ServerPlayer player) {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED);
        Motions.stop(player);
    }
}
