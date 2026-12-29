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

/** Backslash: one wide cut, and a leap back out of whatever comes in answer. */
final class Backstep implements Special {
    @Override
    public int recharge() {
        return BACK_RECHARGE;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        MeleeItem.show(player, Move.DRAW_LEFT, 1, use.way.scale(-BACK_SPEED).add(0, BACK_UP, 0), 0);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.3f);
        ServerLevel level = player.serverLevel();
        Vec3 middle = player.position().add(0, 1.1, 0);
        for (int i = -10; i <= 10; i++) KitFx.particles(level, KitFx.TEAL_BIG, middle.add(use.way.yRot((float) Math.toRadians(i * BACK_ARC / 20)).scale(BACK_REACH * 0.9)).add(0, -i * 0.06, 0), 1, 0, 0);
        LooseHits.swing(player, BACK_REACH, BACK_ARC, LooseHits.CUT);
        for (LivingEntity target : KitTargeting.cone(player, BACK_REACH, BACK_ARC)) weapon.strike(player, target, DamageEvent.Kind.MELEE, BACK_DAMAGE, 0.5, 0.15, 3);
        player.resetFallDistance();
        return false;
    }
}
