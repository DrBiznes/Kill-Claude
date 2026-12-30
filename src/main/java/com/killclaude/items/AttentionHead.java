package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.items.ItemServer.State;
import com.killclaude.items.fx.ItemFx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * An orb over the right shoulder that shoots at the enemy you look at, by itself, and harder the longer you keep looking at
 * the same one (docs/m2b/items.md). It works with any weapon, and while you reload or run.
 */
final class AttentionHead {
    private AttentionHead() {}

    /** Its beam, from the eye they wear, for as long as its focus holds: looked at only, nothing is changed. */
    private static void show(ServerPlayer player, State s) {
        if (ItemServer.now(player) - s.gazeTick > ItemTuning.ATTENTION_MEMORY_TICKS || !(player.level().getEntity(s.gazeTarget) instanceof LivingEntity on)
                || !on.isAlive() || !player.hasLineOfSight(on)) {
            return;
        }
        ItemFx.gaze(player, on, Math.min(1, Math.max(0, s.gazeShots - 1) / (double) ItemTuning.ATTENTION_FULL_SHOTS));
    }

    static void tick(ServerPlayer player, State s, int copies) {
        if (copies == 0 || player.isSpectator()) return;
        if (ItemServer.now(player) % ItemFx.GAZE_AGAIN == 0) show(player, s);
        if (--s.gazeWait > 0) return;
        LivingEntity target = lookedAt(player);
        if (target == null) {
            s.gazeWait = ItemTuning.ATTENTION_LOOK_EVERY;
            // Looking past them for a moment, to dodge, costs nothing.
            if (ItemServer.now(player) - s.gazeTick > ItemTuning.ATTENTION_MEMORY_TICKS) s.gazeTarget = -1;
            return;
        }
        if (target.getId() != s.gazeTarget) {
            s.gazeTarget = target.getId();
            s.gazeShots = 0;
        }
        s.gazeTick = ItemServer.now(player);
        s.gazeWait = ItemTuning.ATTENTION_INTERVAL;
        double damage = damage(s.gazeShots) * Passive.ATTENTION_HEAD.strength(copies);
        float focus = Math.min(1, s.gazeShots / (float) ItemTuning.ATTENTION_FULL_SHOTS);
        if (++s.gazeShots >= ItemTuning.ATTENTION_FULL_SHOTS) ProcFeed.show(player, Passive.ATTENTION_HEAD);

        KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_HIT, 0.35f, 1.1f + 0.9f * focus);
        Combat.api().damage(Procs.hit(player, target, Passive.ATTENTION_HEAD, DamageEvent.Kind.RANGED, damage).hitStop(0).proc(0.5, 1));
    }

    /** What one copy does after this many shots in a row at the same enemy. */
    static double damage(int shots) {
        return Mth.lerp(Math.min(1, shots / (double) ItemTuning.ATTENTION_FULL_SHOTS), ItemTuning.ATTENTION_DAMAGE, ItemTuning.ATTENTION_DAMAGE_FULL);
    }

    /** The enemy nearest the crosshair, within a narrow cone. Only real enemies: a shopkeeper is safe to look at. */
    private static @Nullable LivingEntity lookedAt(ServerPlayer player) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        LivingEntity best = null;
        double nearest = ItemTuning.ATTENTION_ANGLE;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(ItemTuning.ATTENTION_RANGE),
                e -> e instanceof KcEnemy && KitTargeting.isValidTarget(player, e))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double distance = to.length();
            if (distance > ItemTuning.ATTENTION_RANGE) continue;
            double size = Math.toDegrees(Math.atan2(Math.max(e.getBbWidth(), e.getBbHeight()) / 2, distance));
            double off = Math.max(0, Math.toDegrees(Math.acos(Mth.clamp(to.dot(look) / Math.max(1.0e-6, distance), -1, 1))) - size);
            // Between two under the crosshair, the closer one.
            double score = off + distance * 0.01;
            if (off <= ItemTuning.ATTENTION_ANGLE && (best == null || score < nearest) && player.hasLineOfSight(e)) {
                best = e;
                nearest = score;
            }
        }
        return best;
    }
}
