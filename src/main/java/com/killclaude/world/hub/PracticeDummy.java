package com.killclaude.world.hub;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Straw to try a class on. Takes every hit like an enemy would, and is whole again two seconds after the last one. Some
 * run on a rail between two spots; nothing else ever moves one. If the range is set so, it answers a hit with a small one of its own,
 * from any distance: it is for trying what you carry against being hit, not for dodging.
 */
public class PracticeDummy extends Mob {
    public static final int HEALTH = 1000;
    private float last = HEALTH;
    private int calm;
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
    private double seconds = 1;
    private static final ResourceLocation ANSWER = KcIds.id("practice_dummy");
    private static final double ANSWER_DAMAGE = 3;
    /** Ticks from being hit to hitting back, and the furthest it reaches. */
    private static final int ANSWER_AFTER = 12, ANSWER_REACH = 40;
    /** Nobody is beaten by straw: below this health it lets them be. */
    private static final float SPARE = 6;
    private @org.jetbrains.annotations.Nullable ServerPlayer answers;
    private int answerIn;

    public PracticeDummy(EntityType<? extends PracticeDummy> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    /** @param to the other end of its rail, or the same spot to stand still */
    public void post(Vec3 at, Vec3 to, double seconds, float yaw) {
        this.from = at;
        this.to = to;
        this.seconds = seconds;
        moveTo(at.x, at.y, at.z, yaw, 0);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    /** Whether this is the dummy that belongs on that spot, wherever on its rail it is now. */
    boolean standsFor(Vec3 at) {
        return from.distanceToSqr(at) < 0.01;
    }

    @Override
    protected void customServerAiStep() {
        calm = getHealth() < last ? 0 : calm + 1;
        if (calm == 40) setHealth(getMaxHealth());
        last = getHealth();
        if (answers != null && --answerIn <= 0) {
            ServerPlayer whom = answers;
            answers = null;
            if (whom.isAlive() && whom.level() == level() && whom.distanceTo(this) < ANSWER_REACH && TrainingGround.hitsBack() && whom.getHealth() > SPARE) {
                swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                Combat.api().damage(DamageEvent.of(this, whom, ANSWER, DamageEvent.Kind.RANGED, ANSWER_DAMAGE));
                TrainingGround.struck(whom);
                ((ServerLevel) level()).sendParticles(ParticleTypes.CRIT, whom.getX(), whom.getY() + 1, whom.getZ(), 6, 0.2, 0.3, 0.2, 0.1);
                playSound(SoundEvents.GRASS_BREAK, 1, 0.7f);
            }
        }
        // Slows down at both ends, so that there is a good moment to hit it.
        if (!from.equals(to)) setPos(from.lerp(to, 0.5 - 0.5 * Math.cos(tickCount / 20.0 / seconds * Math.PI)));
    }

    /** It will hit this player back in a moment. One answer at a time. */
    void answer(ServerPlayer player) {
        if (answers != null) return;
        answers = player;
        answerIn = ANSWER_AFTER;
    }

    /** On a post in the ground: whatever hits it, from any weapon, it only ever falls. */
    @Override
    public void setDeltaMovement(Vec3 motion) {
        super.setDeltaMovement(new Vec3(0, Math.min(0, motion.y), 0));
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity other) {}

    @Override
    public boolean canBeLeashed() {
        return false;
    }
}
