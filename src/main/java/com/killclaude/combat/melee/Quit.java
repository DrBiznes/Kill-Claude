package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.UncommonFx;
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

/** Force Quit: one blow from above. Whoever has little left is ended by it, and then it is ready again almost at once. */
final class Quit implements Special {
    @Override
    public int recharge() {
        return QUIT_RECHARGE;
    }

    @Override
    public int recharge(Use use) {
        return use.done ? QUIT_AGAIN : QUIT_RECHARGE;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        if (use.age == 0) {
            MeleeItem.show(player, Move.SLAB_RAISE, 1, Vec3.ZERO, 0);
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.5f);
        }
        if (use.age < QUIT_LANDS) return true;
        MeleeItem.show(player, Move.SLAB_DOWN, 1, Vec3.ZERO, 0);
        ServerLevel level = player.serverLevel();
        LooseHits.swing(player, QUIT_REACH, QUIT_ARC, LooseHits.HAMMER);
        KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND, 1, 0.7f);
        UncommonFx.slash(player, Palette.EMBER, QUIT_REACH, 0, Fx.Way.DOWN, true);
        Vec3 edge = player.position().add(KitTargeting.horizontalLook(player).scale(QUIT_REACH));
        UncommonFx.crack(level, Palette.EMBER, player.position().add(KitTargeting.horizontalLook(player).scale(1.2)), edge, 16);
        BigFx.crumbs(level, edge, 14);
        for (LivingEntity target : KitTargeting.cone(player, QUIT_REACH, QUIT_ARC)) {
            boolean low = target.getHealth() <= target.getMaxHealth() * QUIT_BELOW;
            if (low) {
                Vec3 at = target.getBoundingBox().getCenter();
                // The window of whoever is closed, over them.
                UncommonFx.sprite(level, Palette.EMBER, "force_quit:window", at.add(0, target.getBbHeight() * 0.5 + 1.25, 0), 0.5, 0.5, 18);
                UncommonFx.burst(level, Palette.EMBER, at, 16, 1.4, 12);
                KitFx.sound(level, at, SoundEvents.ANVIL_LAND, 0.8f, 1.6f);
            }
            weapon.strike(player, target, DamageEvent.Kind.MELEE, low ? QUIT_DAMAGE * QUIT_TIMES : QUIT_DAMAGE, 0.6, 0.2, low ? 8 : 5);
            if (!target.isAlive()) use.done = true;
        }
        if (use.done) KitFx.sound(player, SoundEvents.BEACON_POWER_SELECT, 0.8f, 1.6f);
        return false;
    }
}
