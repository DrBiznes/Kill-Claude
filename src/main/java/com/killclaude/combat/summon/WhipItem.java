package com.killclaude.combat.summon;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import java.util.Comparator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Tagging Whip (COMBAT §2.3b, docs/m1b/arsenal.md §4b), the summoner's hand weapon: LMB cracks the
 * nearest enemy in a narrow reach in front of you. The hit is light, but it tags the enemy: your
 * companions switch to it and hit it harder while the tag lasts.
 */
public class WhipItem extends ActionItem {
    public WhipItem(Properties properties) {
        super(properties);
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (secondary || !ready(player)) return;
        attackCooldown(player, SummonTuning.WHIP_COOLDOWN);
        player.swing(InteractionHand.MAIN_HAND, true);
        ServerLevel level = player.serverLevel();
        LivingEntity target = KitTargeting.cone(player, SummonTuning.WHIP_RANGE, SummonTuning.WHIP_ARC).stream()
                .min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.6)).subtract(0, 0.3, 0);
        Vec3 tip = target != null ? target.getBoundingBox().getCenter()
                : player.getEyePosition().add(player.getLookAngle().scale(SummonTuning.WHIP_RANGE));
        // The lash: a teal line out to the tip, and the crack at the end.
        for (int i = 1; i <= 10; i++) {
            Vec3 p = hand.lerp(tip, i / 10.0);
            level.sendParticles(KitFx.TEAL_SMALL, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        KitFx.sound(level, tip, SoundEvents.LEASH_KNOT_BREAK, 1.0f, 1.6f);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5f, 1.9f);
        if (target == null) return;
        Vec3 push = target.position().subtract(player.position()).normalize().scale(0.15);
        Combat.api().damage(DamageEvent.of(player, target, SummonModule.TAGGING_WHIP.getId(), DamageEvent.Kind.MELEE,
                SummonTuning.WHIP_DAMAGE).knockback(push).hitStop(1));
        SummonModule.tag(player, target);
        KitFx.particles(level, KitFx.TEAL_BIG, tip, 8, 0.2, 0.05);
        KitFx.sound(level, tip, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.5f);
    }
}
