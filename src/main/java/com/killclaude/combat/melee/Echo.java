package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.melee.kit.UncommonFx;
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

/** Ping: out to whoever you look at, one hit, and back to where you stood before they have answered. */
final class Echo implements Special {
    @Override
    public int recharge() {
        return PING_RECHARGE;
    }

    @Override
    public int recharge(Use use) {
        return use.caught == null ? PING_MISSED : PING_RECHARGE;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        if (use.age == 0) {
            use.before = player.position();
            use.caught = KitTargeting.lane(player, PING_REACH, PING_WIDTH).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
            KitFx.sound(player, SoundEvents.NOTE_BLOCK_BIT.value(), 1, 1.8f);
            if (use.caught == null) {
                MeleeItem.show(player, Move.LONG_THRUST, 1, Vec3.ZERO, 0);
                UncommonFx.thrust(player, Palette.TEAL, PING_REACH);
                return false;
            }
            int glide = (int) Math.ceil(gap(player, use.caught) / PING_SPEED);
            MeleeItem.show(player, Move.SKEWER, 1, glide <= 0 ? Vec3.ZERO : KitTargeting.away(player, use.caught).scale(PING_SPEED), Math.max(0, glide));
            use.done = glide <= 0;
        }
        player.resetFallDistance();
        LivingEntity caught = use.caught;
        if (caught == null) return false;
        // The way it went, in chevrons behind you.
        if (use.age % 2 == 1 && player.position().distanceToSqr(use.before) > 1) UncommonFx.thrust(player.serverLevel(), Palette.TEAL, use.before.add(0, 0.7, 0), player.position().add(0, 0.7, 0), 6);
        if (use.age < PING_TICKS && caught.isAlive() && gap(player, caught) > 0.3 && !use.done) return true;

        // There, or as near as it gets: the hit, and home again.
        if (caught.isAlive() && caught.level() == player.level()) {
            weapon.strike(player, caught, DamageEvent.Kind.MELEE, PING_DAMAGE, 0.4, 0.1, 4);
            KitFx.sound(caught, SoundEvents.NOTE_BLOCK_BIT.value(), 1, 1.2f);
            // The answer, over their head.
            UncommonFx.sprite(player.serverLevel(), Palette.TEAL, "ping:ping", caught.position().add(0, caught.getBbHeight() + 0.6, 0), 0.6, 0.5, 14);
            UncommonFx.burst(player.serverLevel(), Palette.TEAL, caught.getBoundingBox().getCenter(), 8, 0.9, 9);
        }
        Vec3 home = use.before.subtract(player.position()).multiply(1, 0, 1);
        int glide = (int) Math.ceil(home.length() / PING_SPEED);
        if (glide > 0) MeleeItem.show(player, Move.THRUST, 1, home.normalize().scale(PING_SPEED), glide);
        return false;
    }

    private static double gap(ServerPlayer player, LivingEntity caught) {
        return Math.hypot(caught.getX() - player.getX(), caught.getZ() - player.getZ()) - caught.getBbWidth() / 2 - 1.6;
    }
}
