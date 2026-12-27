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

    /**
     * ON_SHOT / ON_RELOAD / ON_EMPTY come from Iron's Arms guns (combat/gun, TECH §5a): a shot fired, a
     * reload finished, a shot that emptied the magazine. ON_CAST comes from our spell items,
     * ON_SWING from a blow or a throw of our melee and thrown weapons, whether it hits or not.
     */
    enum TriggerType { ON_HIT, ON_CRIT, ON_KILL, ON_DAMAGE_TAKEN, ON_JUMP, ON_LAND, ON_MOVE, ON_ROOM_CLEAR,
        ON_SHOT, ON_RELOAD, ON_EMPTY, ON_CAST, ON_SWING }

    /**
     * @param owner the entity whose trigger this is (attacker for ON_HIT/ON_CRIT/ON_KILL, victim for ON_DAMAGE_TAKEN)
     * @param damage the hit that caused it, or null for movement/room/gun/cast triggers (ON_MOVE: Slam, Wall Kick, Leap; COMBAT §2.5)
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

    /** Makes a player's vanilla max health equal {@link Stat#MAX_HEALTH} now. It happens by itself every tick in a combat zone. */
    void syncMaxHealth(net.minecraft.server.level.ServerPlayer player);

    /** @param source what heals, as an id: the stats of a run add it up */
    void heal(LivingEntity target, double amount, String source);

    default void heal(LivingEntity target, double amount) {
        heal(target, amount, "other");
    }

    /** Handlers are global; each filters on {@code ctx.owner()} itself. */
    void registerTrigger(TriggerType type, TriggerHandler handler);

    void fireTrigger(TriggerContext ctx);

    /** Freezes an entity's tick (AI, movement, animation progress) for a few ticks. */
    void hitStop(Entity entity, int ticks);

    boolean isHitStopped(Entity entity);
}
