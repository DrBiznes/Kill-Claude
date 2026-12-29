package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.items.ItemServer.State;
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

    static void tick(ServerPlayer player, State s, int copies) {
        if (copies == 0 || player.isSpectator() || --s.gazeWait > 0) return;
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

        Vec3 from = orb(player), path = target.getBoundingBox().getCenter().subtract(from);
        int points = Math.max(2, (int) (path.length() * 2.5));
        for (int i = 1; i <= points; i++) {
            KitFx.particles(player.serverLevel(), focus >= 1 ? KitFx.TEAL : KitFx.TEAL_SMALL, from.add(path.scale(i / (double) points)), 1, 0, 0);
        }
        // At full focus the shot is a stroke of light, and it shows where it lands.
        if (focus >= 1) {
            ProcFx.arcFrom(player.serverLevel(), from, from.add(path));
            ProcFx.strike(player.serverLevel(), from.add(path), 3);
        }
        KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_HIT, 0.35f, 1.1f + 0.9f * focus);
        Combat.api().damage(DamageEvent.of(player, target, Passive.ATTENTION_HEAD.source, DamageEvent.Kind.RANGED, damage).hitStop(0).proc(0.5, 1));
    }

    /** What one copy does after this many shots in a row at the same enemy. */
    static double damage(int shots) {
        return Mth.lerp(Math.min(1, shots / (double) ItemTuning.ATTENTION_FULL_SHOTS), ItemTuning.ATTENTION_DAMAGE, ItemTuning.ATTENTION_DAMAGE_FULL);
    }

    /** Where the worn model hangs ({@code worn/attention_head.json}). */
    private static Vec3 orb(ServerPlayer player) {
        double yaw = player.getYRot() * Mth.DEG_TO_RAD;
        return player.position().add(-Math.cos(yaw) * 0.65, 1.95, -Math.sin(yaw) * 0.65);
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
