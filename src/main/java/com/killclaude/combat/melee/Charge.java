package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.combat.melee.kit.Swipe;
import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Palette;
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

/** Brute Force: held back for as long as RMB is down, and the longer the harder. At its fullest the floor jumps. */
final class Charge implements Special {
    private static final ResourceLocation SLOW = KcIds.id("brute_force_raised");

    @Override
    public int recharge() {
        return BRUTE_RECHARGE;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        if (use.age == 0) {
            MeleeItem.show(player, Move.SLAB_RAISE, 1, Vec3.ZERO, 0);
            var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && !speed.hasModifier(SLOW)) speed.addTransientModifier(new AttributeModifier(SLOW, BRUTE_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (use.age == BRUTE_FULL) {
            KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.8f);
            // A glint on the raised club: it is at its fullest.
            Fx.sprite(player.serverLevel(), Palette.STEEL, "brute_force:glint", player.position().add(0, 2.8, 0), 0.45, 0, 9);
        }
        if (held && use.age < BRUTE_FULL + BRUTE_HOLD) return true;

        use.done = true;
        boolean full = use.age >= BRUTE_FULL;
        double part = Math.min(1, use.age / (double) BRUTE_FULL), damage = BRUTE_LEAST + (BRUTE_MOST - BRUTE_LEAST) * part;
        MeleeItem.show(player, Move.SLAB_DOWN, 1, Vec3.ZERO, 0);
        if (full) MeleeItem.show(player, Move.LANDED, 1, Vec3.ZERO, 0);
        Vec3 at = player.position().add(KitTargeting.horizontalLook(player).scale(BRUTE_REACH * 0.6));
        Fx.swipe(player, Swipe.BLUNT, BRUTE_REACH, Fx.Way.DOWN, full);
        if (full) {
            Vec3 ahead = KitTargeting.horizontalLook(player);
            for (int i = -1; i <= 1; i++) Fx.crack(player.serverLevel(), Palette.STEEL, at, at.add(ahead.yRot(i * 0.7f).scale(2.4)), 18);
            Fx.ring(player.serverLevel(), Palette.STEEL, at, 2.6, 8);
            Fx.burst(player.serverLevel(), Palette.STEEL, at.add(0, 0.3, 0), 14, 1.6, 10);
        }
        BigFx.crumbs(player.serverLevel(), at, full ? 30 : 10);
        KitFx.sound(player, full ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, 1, 0.8f);
        LooseHits.swing(player, BRUTE_REACH, BRUTE_ARC, full ? LooseHits.BAN : LooseHits.HAMMER);
        for (LivingEntity target : KitTargeting.cone(player, BRUTE_REACH, BRUTE_ARC)) {
            boolean light = target instanceof KcEnemy enemy && enemy.isLaunchable();
            weapon.strike(player, target, DamageEvent.Kind.MELEE, damage, 0.5 + part, light && full ? 0.6 : 0.2, full ? 6 : 3);
        }
        return false;
    }

    @Override
    public void end(ServerPlayer player) {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SLOW);
    }
}
