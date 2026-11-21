package com.killclaude.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * The only way gameplay code deals damage, heals, or reads stats. Server thread only.
 * Implemented by the combat core and installed into {@link Combat} during mod construction.
 *
 * Pipeline order: attacker modifiers (DAMAGE, crit roll) -> ON_HIT / ON_CRIT triggers ->
 * defender modifiers (DAMAGE_REDUCTION) -> ON_DAMAGE_TAKEN -> apply to vanilla health with the
 * killclaude:combat damage type -> knockback -> hit-stop -> ON_KILL -> HitFeedbackPayload.
 */
public interface CombatApi {
    record DamageResult(boolean applied, double amount, boolean crit, boolean killed) {
        public static final DamageResult NONE = new DamageResult(false, 0, false, false);
    }

    enum TriggerType { ON_HIT, ON_CRIT, ON_KILL, ON_DAMAGE_TAKEN, ON_JUMP, ON_LAND, ON_MOVE, ON_ROOM_CLEAR }

    /**
     * @param owner the entity whose trigger this is (attacker for ON_HIT/ON_CRIT/ON_KILL, victim for ON_DAMAGE_TAKEN)
     * @param damage the hit that caused it, or null for movement/room triggers (ON_MOVE: Slam, Wall Kick, Leap; COMBAT §2.5)
     * @param other the other party to the hit, if any
     */
    record TriggerContext(TriggerType type, LivingEntity owner, @Nullable DamageEvent damage, @Nullable LivingEntity other,
                          double procCoefficient, int procDepth) {}

    @FunctionalInterface
    interface TriggerHandler {
        void handle(TriggerContext ctx);
    }

    StatSheet stats(LivingEntity entity);

    DamageResult damage(DamageEvent event);

    void heal(LivingEntity target, double amount);

    /** Handlers are global; each filters on {@code ctx.owner()} itself. */
    void registerTrigger(TriggerType type, TriggerHandler handler);

    void fireTrigger(TriggerContext ctx);

    /** Freezes an entity's tick (AI, movement, animation progress) for a few ticks. */
    void hitStop(Entity entity, int ticks);

    boolean isHitStopped(Entity entity);
}
