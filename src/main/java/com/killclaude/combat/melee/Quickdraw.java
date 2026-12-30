package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.MeleeTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.motion.Motions;
import com.killclaude.combat.weapon.BigFx;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Zero Latency: into the sheath, wait for the glint, let go. Nothing seems to happen, and then everybody around is cut. Whoever lets go
 * right at the glint does more, and their blade stays live for a while: every cut throws a crescent of light far ahead.
 */
final class Quickdraw implements Special {
    private static final ResourceLocation SLOW = KcIds.id("zero_latency_sheathed");
    /** Until which tick whose blade is live. */
    private static final Map<UUID, Integer> LIVE = new HashMap<>();

    static void forget(ServerPlayer player) {
        LIVE.remove(player.getUUID());
    }

    static void clear() {
        LIVE.clear();
    }

    static boolean live(ServerPlayer player) {
        return LIVE.getOrDefault(player.getUUID(), 0) > player.server.getTickCount();
    }

    @Override
    public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
        if (!live(player)) return;
        ServerLevel level = player.serverLevel();
        Vec3 way = KitTargeting.horizontalLook(player), from = player.position().add(0, 1.1, 0);
        List<LivingEntity> ahead = KitTargeting.lane(player, from, way, WAVE_REACH, WAVE_WIDTH);
        ahead.removeAll(targets);
        KitFx.sound(player, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.5f, 2);
        int ticks = (int) Math.ceil(WAVE_REACH / WAVE_SPEED);
        BigFx.crescent(level, from.add(way.scale(1.5)), way, WAVE_WIDTH, BigFx.TEAL_HUGE);
        DelayedHits.repeat(1, ticks, t -> {
            if (!player.isAlive() || player.level() != level) return false;
            double far = (t + 1) * WAVE_SPEED;
            BigFx.crescent(level, from.add(way.scale(1.5 + far)), way, WAVE_WIDTH, BigFx.TEAL_HUGE);
            BigFx.crescent(level, from.add(way.scale(0.5 + far)), way, WAVE_WIDTH * 0.8, KitFx.TEAL);
            ahead.removeIf(target -> {
                if (target.position().subtract(from).dot(way) > far + 1.5) return false;
                if (target.isAlive() && target.level() == level) weapon.strike(player, target, DamageEvent.Kind.RANGED, WAVE_DAMAGE, 0.3, 0.1, 1);
                return true;
            });
            return true;
        });
    }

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
        MeleeFx.storm(player, DRAW_REACH, DRAW_LATE, sharp);
        if (sharp) {
            LIVE.put(player.getUUID(), player.server.getTickCount() + DRAW_LATE + WAVE_TICKS);
            KitFx.sound(player, SoundEvents.BEACON_POWER_SELECT, 0.8f, 2);
        }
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
