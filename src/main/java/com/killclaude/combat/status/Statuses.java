package com.killclaude.combat.status;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.arsenal.DelayedHits;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Puts a status on somebody. Another fire or cold makes it last longer and never worse; bleeding is the one that adds up.
 * Server thread only.
 */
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

    /** Whether they are on fire, whoever lit them. */
    public static boolean burns(LivingEntity target) {
        return BURNS.containsKey(target) || target.isOnFire();
    }

    /** What drips while they bleed. */
    public static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.75f, 0.10f, 0.12f), 0.9f);
    private static final int BLEED_BEAT = 10;

    private record Bleed(@Nullable LivingEntity by, ResourceLocation source, double perBeat, int[] beats) {}

    private static final Map<LivingEntity, List<Bleed>> BLEEDS = new WeakHashMap<>();

    /** How many bleeds are on them. */
    public static int bleeds(LivingEntity target) {
        List<Bleed> bleeds = BLEEDS.get(target);
        return bleeds == null ? 0 : bleeds.size();
    }

    /**
     * Opens {@code times} wounds. Each bleeds for its own time, and all of them together do one hit every half second, for each
     * one who opened them.
     */
    public static void bleed(@Nullable LivingEntity by, LivingEntity target, ResourceLocation source, double perSecond, int seconds, int times) {
        if (!target.isAlive()) return;
        List<Bleed> running = BLEEDS.get(target);
        List<Bleed> bleeds = running == null ? new ArrayList<>() : running;
        for (int i = 0; i < times; i++) bleeds.add(new Bleed(by, source, perSecond * BLEED_BEAT / 20, new int[] {seconds * 20 / BLEED_BEAT}));
        if (running != null) return;
        BLEEDS.put(target, bleeds);
        DelayedHits.repeat(BLEED_BEAT, Integer.MAX_VALUE, i -> {
            if (bleeds.isEmpty() || target.isRemoved() || !target.isAlive() || !CombatZones.isCombatZone(target)) {
                BLEEDS.remove(target, bleeds);
                return false;
            }
            if (target.level() instanceof ServerLevel level) {
                level.sendParticles(BLOOD, target.getX(), target.getY(0.55), target.getZ(), Math.min(12, 2 + bleeds.size()), target.getBbWidth() * 0.3, target.getBbHeight() * 0.2, target.getBbWidth() * 0.3, 0);
            }
            // By whoever opened them, and with what: their stats count, and the run's notes say which item it was.
            Map<List<Object>, Double> beat = new LinkedHashMap<>();
            for (Bleed bleed : bleeds) beat.merge(Arrays.asList(bleed.by(), bleed.source()), bleed.perBeat(), Double::sum);
            // Still theirs while the hit lands: whoever falls to it falls bleeding.
            beat.forEach((who, damage) -> Combat.api().damage(DamageEvent.of((LivingEntity) who.get(0), target, (ResourceLocation) who.get(1), DamageEvent.Kind.STATUS, damage)
                    .noCrit().hitStop(0).proc(0, 1)));
            bleeds.removeIf(bleed -> --bleed.beats()[0] <= 0);
            return true;
        });
    }

    /** @param share of their walking speed, 0 to 1. Goes in steps of {@value #SLOW_PER_LEVEL} */
    public static void slow(LivingEntity target, double share, int ticks) {
        int level = Math.max(1, (int) Math.round(share / SLOW_PER_LEVEL));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level - 1, false, false, true));
    }
}
