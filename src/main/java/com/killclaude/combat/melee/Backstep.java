package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.combat.melee.kit.Swipe;
import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Palette;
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
        MeleeItem.show(player, Move.SWORD_LEFT, 1, use.way.scale(-BACK_SPEED).add(0, BACK_UP, 0), 0);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.3f);
        ServerLevel level = player.serverLevel();
        Vec3 middle = player.position().add(0, 1.1, 0);
        // The cut stays where it was made, while you leave.
        Fx.swipe(level, Swipe.SABRE, -1, middle, use.way, BACK_REACH, Fx.Way.FROM_RIGHT, true);
        com.killclaude.combat.weapon.BigFx.crumbs(level, player.position(), 8);
        LooseHits.swing(player, BACK_REACH, BACK_ARC, LooseHits.CUT);
        for (LivingEntity target : KitTargeting.cone(player, BACK_REACH, BACK_ARC)) weapon.strike(player, target, DamageEvent.Kind.MELEE, BACK_DAMAGE, 0.5, 0.15, 3);
        player.resetFallDistance();
        return false;
    }
}
