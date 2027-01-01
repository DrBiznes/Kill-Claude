package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.combat.melee.kit.LegendaryFx;
import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Singularity: the blade goes up, and a dark star lights over it. Everyone within sight is drawn in, light ones off their feet,
 * while a sword as big as a tower hangs in the sky. Then both come down.
 */
final class Collapse implements Special {
    private static final ResourceLocation SLOW = KcIds.id("singularity_raised");
    /** How high over the player the star stands, and the great sword over the ground. */
    private static final double STAR = 4.2, SKY = 26;

    @Override
    public int recharge() {
        return COLLAPSE_RECHARGE;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        ServerLevel level = player.serverLevel();
        // In front of the feet, where the blade will land.
        Vec3 at = player.position().add(use.way.scale(1.5));
        if (use.age == 0) {
            MeleeItem.show(player, Move.CAST, 1, Vec3.ZERO, 0);
            KitFx.sound(player, SoundEvents.BEACON_ACTIVATE, 1.2f, 0.5f);
            KitFx.sound(player, SoundEvents.PORTAL_TRIGGER, 0.5f, 1.6f);
            var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && !speed.hasModifier(SLOW)) speed.addTransientModifier(new AttributeModifier(SLOW, COLLAPSE_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            use.before = at;
            // Out past whom it draws in, so that the way ahead stays open to see.
            Vec3 far = at.add(use.way.scale(9));
            var shown = BigFx.giant(level, new ItemStack(weapon), far.add(0, SKY, 0), player.getYRot(), true, 7, COLLAPSE_TICKS - 4, COLLAPSE_TICKS + 8);
            // It sinks a little way while the star grows, and the rest all at once.
            com.killclaude.combat.arsenal.DelayedHits.later(2, () -> BigFx.move(shown, far.add(0, 11, 0)));
            MeleeFx.darkening(player, at, use.way, COLLAPSE_REACH, COLLAPSE_TICKS);
        }
        if (use.age < COLLAPSE_TICKS) {
            double part = use.age / (double) COLLAPSE_TICKS;
            use.before = at;
            MeleeFx.star(player, player.position().add(0, STAR, 0), COLLAPSE_REACH, use.age, COLLAPSE_TICKS);
            if (use.age % 6 == 0) KitFx.sound(player, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.9f, 0.5f + (float) part);
            LooseHits.pull(level, at, COLLAPSE_REACH, LooseHits.BLACK_HOLE, player);
            for (LivingEntity target : KitTargeting.cylinder(player, COLLAPSE_REACH, 4, 8)) {
                Vec3 in = at.subtract(target.position());
                double flat = in.horizontalDistance();
                if (flat < 1.6) continue;
                boolean light = target instanceof KcEnemy enemy && enemy.isLaunchable();
                double pull = Math.min(flat * 0.5, light ? COLLAPSE_PULL : COLLAPSE_HEAVY_PULL);
                Vec3 way = in.multiply(1, 0, 1).normalize().scale(pull);
                target.setDeltaMovement(way.x, light ? Math.max(target.getDeltaMovement().y, 0.12) : target.getDeltaMovement().y, way.z);
                target.hurtMarked = true;
                if (use.age % 4 == 0) LegendaryFx.thrust(level, Palette.NIGHT, target.getBoundingBox().getCenter(), target.getBoundingBox().getCenter().add(way.normalize().scale(2)), 5);
            }
            return true;
        }

        use.done = true;
        MeleeItem.show(player, Move.SLAB_DOWN, 1, Vec3.ZERO, 0);
        MeleeItem.show(player, Move.LANDED, 1, Vec3.ZERO, 0);
        MeleeFx.collapsed(player, at, COLLAPSE_RADIUS, COLLAPSE_REACH);
        LooseHits.swing(player, COLLAPSE_RADIUS, 180, LooseHits.PLUNGE);
        for (LivingEntity target : KitTargeting.cylinder(player, COLLAPSE_RADIUS + 1.5, 4, 8)) {
            if (target.position().subtract(at).horizontalDistance() - target.getBbWidth() / 2 > COLLAPSE_RADIUS) continue;
            boolean light = target instanceof KcEnemy enemy && enemy.isLaunchable();
            weapon.strike(player, target, DamageEvent.Kind.AREA, COLLAPSE_DAMAGE, light ? 1.1 : 0.4, light ? COLLAPSE_LAUNCH : 0.2, 8);
        }
        return false;
    }

    @Override
    public void end(ServerPlayer player) {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SLOW);
    }
}
