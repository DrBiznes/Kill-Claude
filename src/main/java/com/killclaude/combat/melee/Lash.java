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

/** Daisy Chain: the lash goes out to the first in line, and from them to the next nearest, and on, each link a hit. */
final class Lash implements Special {
    @Override
    public int recharge() {
        return LASH_RECHARGE;
    }

    @Override
    public int recharge(Use use) {
        return use.done ? LASH_RECHARGE : LASH_MISSED;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        MeleeItem.show(player, Move.HOOK, 1, Vec3.ZERO, 0);
        KitFx.sound(player, SoundEvents.CHAIN_PLACE, 1, 1.2f);
        LivingEntity first = KitTargeting.lane(player, LASH_REACH, LASH_WIDTH).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
        if (first == null) {
            MeleeFx.chain(player, player.getEyePosition().add(player.getLookAngle().scale(LASH_REACH)));
            return false;
        }
        use.done = true;
        ServerLevel level = player.serverLevel();
        MeleeFx.chain(player, first.getBoundingBox().getCenter());
        link(player, weapon, first);
        use.hit.add(first.getId());
        LivingEntity[] last = {first};
        DelayedHits.repeat(LASH_EVERY, LASH_LINKS, i -> {
            if (!player.isAlive() || player.level() != level) return false;
            Vec3 from = last[0].getBoundingBox().getCenter();
            List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(LASH_JUMP),
                    e -> KitTargeting.isValidTarget(player, e) && !use.hit.contains(e.getId()) && e.distanceToSqr(last[0]) <= LASH_JUMP * LASH_JUMP);
            LivingEntity next = near.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(last[0]))).orElse(null);
            if (next == null) return false;
            BigFx.line(level, from, next.getBoundingBox().getCenter(), KitFx.TEAL_BIG, 0.3);
            use.hit.add(next.getId());
            link(player, weapon, next);
            last[0] = next;
            return true;
        });
        return false;
    }

    private static void link(ServerPlayer player, MeleeItem weapon, LivingEntity target) {
        weapon.strike(player, target, DamageEvent.Kind.MELEE, LASH_DAMAGE, 0.1, 0.1, 2);
        KitFx.sound(target, SoundEvents.CHAIN_BREAK, 0.9f, 1.3f);
    }
}
