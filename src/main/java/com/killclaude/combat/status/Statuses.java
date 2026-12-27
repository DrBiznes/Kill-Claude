package com.killclaude.combat.status;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.arsenal.DelayedHits;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Puts a status on somebody. Another one of the same kind makes it last longer and never hurts more. Server thread only. */
public final class Statuses {
    private Statuses() {}

    /** Minecraft's own slowness takes this share of a walk with each level. */
    private static final double SLOW_PER_LEVEL = 0.15;

    /** Seconds everyone who burns still has to go. */
    private static final Map<LivingEntity, Integer> BURNS = new WeakHashMap<>();

    /** One hit a second. Lit again, it lasts as long as a new one, and the hits keep their beat. */
    public static void burn(@Nullable LivingEntity by, LivingEntity target, ResourceLocation source, double perSecond, int seconds) {
        target.igniteForTicks(seconds * 20);
        if (BURNS.put(target, seconds) != null) return;
        DelayedHits.repeat(20, Integer.MAX_VALUE, i -> {
            int left = BURNS.getOrDefault(target, 0);
            if (left <= 0 || target.isRemoved() || !target.isAlive() || !CombatZones.isCombatZone(target)) {
                BURNS.remove(target);
                return false;
            }
            if (left == 1) BURNS.remove(target);
            else BURNS.put(target, left - 1);
            Combat.api().damage(DamageEvent.of(by, target, source, DamageEvent.Kind.STATUS, perSecond).noCrit().hitStop(0).proc(0, 1));
            return left > 1;
        });
    }

    /** @param share of their walking speed, 0 to 1. Goes in steps of {@value #SLOW_PER_LEVEL} */
    public static void slow(LivingEntity target, double share, int ticks) {
        int level = Math.max(1, (int) Math.round(share / SLOW_PER_LEVEL));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level - 1, false, false, true));
    }
}
