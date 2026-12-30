package com.killclaude.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * The only way gameplay code deals damage, heals, or reads stats. Server thread only.
 * Implemented by the combat core and installed into {@link Combat} during mod construction.
 *
 * Pipeline order (docs/COMBAT_AND_ITEMS.md §3e). First what changes the hit: attacker's DAMAGE -> MODIFY_HIT -> crit ->
 * ON_WEAKNESS -> defender's DAMAGE_REDUCTION -> ON_DAMAGE_TAKEN. Then it lands on vanilla health with the killclaude:combat
 * damage type, with knockback and hit-stop. Only a hit that landed is reacted to: ON_HIT -> ON_CRIT -> ON_KILL ->
 * HitFeedbackPayload.
 */
public interface CombatApi {
    record DamageResult(boolean applied, double amount, boolean crit, boolean killed) {
        public static final DamageResult NONE = new DamageResult(false, 0, false, false);
    }

    /**
     * MODIFY_HIT, ON_WEAKNESS and ON_DAMAGE_TAKEN come before the hit lands and may change or cancel it. MODIFY_HIT is the
     * attacker's: what makes this hit bigger, or a crit for sure. ON_WEAKNESS is the target's: what makes any hit on them
     * bigger, whoever made it. ON_DAMAGE_TAKEN is the target's too: what makes it smaller, and what must happen before it lands.
     * ON_HIT, ON_CRIT and ON_KILL come after it has landed and never change it; a hit that was stopped starts none of them.
     *
     * <p>ON_SHOT / ON_RELOAD / ON_EMPTY come from Iron's Arms guns (combat/gun, TECH §5a): a shot fired, a
     * reload finished, a shot that emptied the magazine. ON_CAST comes from our spell items,
     * ON_SWING from a blow or a throw of our melee and thrown weapons, whether it hits or not.
     */
    enum TriggerType { MODIFY_HIT, ON_WEAKNESS, ON_HIT, ON_CRIT, ON_KILL, ON_DAMAGE_TAKEN, ON_JUMP, ON_LAND, ON_MOVE, ON_ROOM_CLEAR,
        ON_SHOT, ON_RELOAD, ON_EMPTY, ON_CAST, ON_SWING }

    /**
     * @param owner the entity whose trigger this is (attacker for MODIFY_HIT/ON_HIT/ON_CRIT/ON_KILL, victim for ON_WEAKNESS/ON_DAMAGE_TAKEN)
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
