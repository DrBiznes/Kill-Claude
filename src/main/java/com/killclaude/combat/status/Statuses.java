package com.killclaude.combat.status;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.HitTag;
import com.killclaude.combat.arsenal.DelayedHits;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Puts a {@link Status} on somebody, and knows what is on whom. Another fire or cold makes it last longer and never worse;
 * bleeding is the one that adds up. Server thread only.
 */
public final class Statuses {
    private Statuses() {}

    /** Told of every status as it is put on, a new one or one more of the same. */
    @FunctionalInterface
    public interface Listener {
        /** @param by who put it there, if anyone */
        void applied(@Nullable LivingEntity by, LivingEntity target, Status status);
    }

    private static final List<Listener> LISTENERS = new ArrayList<>();
    /** What else counts as a status: a gun's own fire, for one. */
    private static final Map<Status, List<Predicate<LivingEntity>>> ALSO = new EnumMap<>(Status.class);

    /** At mod construction. */
    public static synchronized void listen(Listener listener) {
        LISTENERS.add(listener);
    }

    /** At mod construction: something kept elsewhere that is this status too. */
    public static synchronized void also(Status status, Predicate<LivingEntity> has) {
        ALSO.computeIfAbsent(status, s -> new ArrayList<>()).add(has);
    }

    private static final List<java.util.function.ObjIntConsumer<LivingEntity>> BLEED_BEATS = new ArrayList<>();

    /** Told of every beat of somebody's bleeding, with the number of wounds: for what shows it. At mod construction. */
    public static void onBleedBeat(java.util.function.ObjIntConsumer<LivingEntity> listener) {
        BLEED_BEATS.add(listener);
    }

    private static void applied(@Nullable LivingEntity by, LivingEntity target, Status status) {
        for (int i = 0; i < LISTENERS.size(); i++) LISTENERS.get(i).applied(by, target, status);
    }

    // ---- What is on whom ---------------------------------------------------------------------

    /** How much of it is on them: wounds for bleeding, 1 or 0 for the others. */
    public static int stacks(LivingEntity target, Status status) {
        int own = switch (status) {
            case BLEED -> bleeds(target);
            case BURN -> BURNS.containsKey(target) || target.isOnFire() ? 1 : 0;
            case COLD -> Math.max(chills(target), target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || target.getTicksFrozen() > 0 ? 1 : 0);
            case MARK, SHOCK -> held(target, status) == null ? 0 : 1;
        };
        if (own > 0) return own;
        for (Predicate<LivingEntity> has : ALSO.getOrDefault(status, List.of())) if (has.test(target)) return 1;
        return 0;
    }

    public static boolean has(LivingEntity target, Status status) {
        return stacks(target, status) > 0;
    }

    /** How many different statuses are on them. */
    public static int kinds(LivingEntity target) {
        int n = 0;
        for (Status status : Status.values()) if (has(target, status)) n++;
        return n;
    }

    // ---- Statuses that are only there for a time ---------------------------------------------

    private record Held(int until, double strength) {}

    private static final Map<LivingEntity, Map<Status, Held>> HELD = new WeakHashMap<>();

    private static int now(LivingEntity target) {
        return target.getServer() == null ? 0 : target.getServer().getTickCount();
    }

    private static @Nullable Held held(LivingEntity target, Status status) {
        Map<Status, Held> all = HELD.get(target);
        Held held = all == null ? null : all.get(status);
        return held != null && held.until() >= now(target) ? held : null;
    }

    /** How strong a status that {@link #hold} put there is; 0 if it isn't there. */
    public static double strength(LivingEntity target, Status status) {
        Held held = held(target, status);
        return held == null ? 0 : held.strength();
    }

    /**
     * Puts a status there for a time. Again, it lasts as long as a new one and is as strong as the stronger.
     *
     * @return whether it wasn't there before
     */
    public static boolean hold(@Nullable LivingEntity by, LivingEntity target, Status status, int ticks, double strength) {
        Held before = held(target, status);
        HELD.computeIfAbsent(target, t -> new EnumMap<>(Status.class))
                .put(status, new Held(now(target) + ticks, before == null ? strength : Math.max(strength, before.strength())));
        applied(by, target, status);
        return before == null;
    }

    // ---- Fire --------------------------------------------------------------------------------

    private static final class Burn {
        int seconds;
        double perSecond;
        @Nullable LivingEntity by;
        ResourceLocation source;
    }

    /** Everyone who burns. */
    private static final Map<LivingEntity, Burn> BURNS = new WeakHashMap<>();

    /** One hit a second. Lit again, it lasts as long as a new one and burns as hard as the harder of the two, and the hits keep their beat. */
    public static void burn(@Nullable LivingEntity by, LivingEntity target, ResourceLocation source, double perSecond, int seconds) {
        target.igniteForTicks(seconds * 20);
        Burn running = BURNS.get(target);
        Burn burn = running == null ? new Burn() : running;
        burn.seconds = Math.max(burn.seconds, seconds);
        if (running == null || perSecond > burn.perSecond) {
            burn.perSecond = perSecond;
            burn.by = by;
            burn.source = source;
        }
        applied(by, target, Status.BURN);
        if (running != null) return;
        BURNS.put(target, burn);
        DelayedHits.repeat(20, Integer.MAX_VALUE, i -> {
            if (BURNS.get(target) != burn || burn.seconds <= 0 || target.isRemoved() || !target.isAlive() || !CombatZones.isCombatZone(target)) {
                BURNS.remove(target, burn);
                return false;
            }
            boolean last = --burn.seconds <= 0;
            if (last) BURNS.remove(target, burn);
            Combat.api().damage(DamageEvent.of(burn.by, target, burn.source, DamageEvent.Kind.STATUS, burn.perSecond)
                    .tag(HitTag.FIRE, HitTag.OVER_TIME).noCrit().hitStop(0).proc(0, 1));
            return !last;
        });
    }

    /** Whether they are on fire, whoever lit them. */
    public static boolean burns(LivingEntity target) {
        return has(target, Status.BURN);
    }

    // ---- Bleeding ----------------------------------------------------------------------------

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
        applied(by, target, Status.BLEED);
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
            for (int l = 0; l < BLEED_BEATS.size(); l++) BLEED_BEATS.get(l).accept(target, bleeds.size());
            // Still theirs while the hit lands: whoever falls to it falls bleeding.
            beat.forEach((who, damage) -> Combat.api().damage(DamageEvent.of((LivingEntity) who.get(0), target, (ResourceLocation) who.get(1), DamageEvent.Kind.STATUS, damage)
                    .tag(HitTag.BLEED, HitTag.OVER_TIME).noCrit().hitStop(0).proc(0, 1)));
            bleeds.removeIf(bleed -> --bleed.beats()[0] <= 0);
            return true;
        });
    }

    // ---- Cold --------------------------------------------------------------------------------

    /** Minecraft's own slowness takes this share of a walk with each level. */
    private static final double SLOW_PER_LEVEL = 0.15;

    /** @param share of their walking speed, 0 to 1. Goes in steps of {@value #SLOW_PER_LEVEL} */
    public static void slow(LivingEntity target, double share, int ticks) {
        slow(null, target, share, ticks);
    }

    public static void slow(@Nullable LivingEntity by, LivingEntity target, double share, int ticks) {
        int level = Math.max(1, (int) Math.round(share / SLOW_PER_LEVEL));
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level - 1, false, false, true));
        applied(by, target, Status.COLD);
    }

    // ---- Frost -------------------------------------------------------------------------------

    /** Chills that freeze, how long one lasts, how long the freeze does, and how long nothing takes after it. */
    public static final int CHILLS_TO_FREEZE = 5, CHILL_TICKS = 80, FREEZE_TICKS = 40, FREEZE_REST = 120;
    /** Of their walking speed, for each chill. */
    public static final double CHILL_SLOW = 0.15;

    private static final class Frost {
        int chills, until, frozenUntil = Integer.MIN_VALUE, restsUntil = Integer.MIN_VALUE;
        /** Whether the freeze switched them off, and so has to switch them on again. */
        boolean thaw;
    }

    private static final Map<LivingEntity, Frost> FROSTS = new WeakHashMap<>();
    /** Who can be frozen solid. Everyone else is only slowed. Set at mod construction by whoever knows the enemies. */
    private static volatile Predicate<LivingEntity> freezable = target -> true;

    public static void freezable(Predicate<LivingEntity> who) {
        freezable = who;
    }

    /** Chills on them now. A frozen enemy has all of them. */
    public static int chills(LivingEntity target) {
        Frost frost = FROSTS.get(target);
        if (frost == null) return 0;
        if (frozen(target)) return CHILLS_TO_FREEZE;
        return frost.until >= now(target) ? frost.chills : 0;
    }

    public static boolean frozen(LivingEntity target) {
        Frost frost = FROSTS.get(target);
        return frost != null && frost.frozenUntil >= now(target);
    }

    /**
     * Adds chills. Each slows; the fifth freezes them solid for a moment, after which nothing takes for a while.
     *
     * @return whether this froze them
     */
    public static boolean chill(@Nullable LivingEntity by, LivingEntity target, int times) {
        if (!target.isAlive() || times <= 0) return false;
        Frost frost = FROSTS.computeIfAbsent(target, t -> new Frost());
        int now = now(target);
        if (now <= frost.restsUntil) return false;
        if (frost.until < now) frost.chills = 0;
        boolean can = freezable.test(target);
        frost.chills = Math.min(frost.chills + times, can ? CHILLS_TO_FREEZE : CHILLS_TO_FREEZE - 1);
        frost.until = now + CHILL_TICKS;
        slow(by, target, frost.chills * CHILL_SLOW, CHILL_TICKS);
        if (frost.chills < CHILLS_TO_FREEZE) return false;
        frost.chills = 0;
        frost.frozenUntil = now + FREEZE_TICKS;
        frost.restsUntil = now + FREEZE_TICKS + FREEZE_REST;
        // Minecraft's own way to switch a mob off. One that was off already, a test's, stays off.
        frost.thaw = target instanceof Mob mob && !mob.isNoAi();
        if (frost.thaw) ((Mob) target).setNoAi(true);
        target.setDeltaMovement(0, Math.min(0, target.getDeltaMovement().y), 0);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, FREEZE_TICKS, 9, false, false, true));
        int until = frost.frozenUntil;
        DelayedHits.later(FREEZE_TICKS, () -> {
            // Not if it was broken open and frozen again since.
            if (frost.frozenUntil == until) thaw(target, frost);
        });
        return true;
    }

    private static void thaw(LivingEntity target, Frost frost) {
        if (frost.thaw && !target.isRemoved()) ((Mob) target).setNoAi(false);
        frost.thaw = false;
    }

    /**
     * Breaks a frozen enemy out of the ice at once.
     *
     * @return whether it was frozen
     */
    public static boolean shatter(LivingEntity target) {
        Frost frost = FROSTS.get(target);
        if (frost == null || !frozen(target)) return false;
        frost.frozenUntil = now(target) - 1;
        target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        thaw(target, frost);
        return true;
    }

    /** On server stop. */
    public static void clear() {
        FROSTS.clear();
        HELD.clear();
        BURNS.clear();
        BLEEDS.clear();
    }
}
