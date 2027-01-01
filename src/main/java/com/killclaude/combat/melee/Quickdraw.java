package com.killclaude.combat.melee;

import static com.killclaude.combat.melee.ZeroLatencyTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemyProjectile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Zero Latency: into the sheath, wait for the glint, let go, and time stands still. Every LMB is a dash that leaves a cut hanging in the air.
 * Back into the sheath, with RMB or when time runs out, and all the cuts go off at once. Whoever let go right at the glint has longer,
 * and ends it with a slash through everything around. LMB otherwise: a ghost of the blade does every cut again a moment later.
 *
 * <p>Whatever ends it early (another weapon, death, leaving, a new level) comes through {@link #end} or {@link #forget}: time goes on, and no
 * cut goes off.
 */
final class Quickdraw implements Special {
    private static final ResourceLocation SLOW = KcIds.id("zero_latency_sheathed");
    /** Presses of LMB count this long before the next dash can begin. */
    private static final int EARLY = 6;
    /** So long after it opens RMB is the sheath again, and so far from the middle it is called off. */
    private static final int SETTLED = 4;
    private static final double GONE = 26;

    /** Time standing still round one player. */
    private static final class Field {
        final ServerLevel level;
        final Vec3 middle;
        final boolean sharp;
        /** All in ticks since it opened; -1 is not yet. */
        int age, closedAt = -1, burstAt = -1;
        /** RMB has been let go since, so that the next press is the sheath. */
        boolean letGo;
        /** Whoever is caught, and how many cuts go through them. */
        final Map<LivingEntity, Integer> caught = new LinkedHashMap<>();
        final Set<Entity> shots = new HashSet<>();

        int dashes, wantedUntil = -1, nextDash;
        /** The dash that goes on now. */
        int dashAt = -100;
        Vec3 from = Vec3.ZERO, way = Vec3.ZERO, before = Vec3.ZERO;
        double far;
        final Set<LivingEntity> crossed = new HashSet<>();

        Field(ServerPlayer player, boolean sharp) {
            this.level = player.serverLevel();
            this.middle = player.position();
            this.sharp = sharp;
        }

        int lasts() {
            return sharp ? FIELD_SHARP_TICKS : FIELD_TICKS;
        }
    }

    private static final Map<UUID, Field> FIELDS = new HashMap<>();

    @Override
    public int recharge() {
        return RECHARGE;
    }

    @Override
    public int recharge(Use use) {
        return use.done ? RECHARGE : DRAW_CALLED_OFF;
    }

    // --- the ghost blade ------------------------------------------------------------------------

    @Override
    public double bladeShare() {
        return 1 - GHOST_SHARE;
    }

    @Override
    public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
        Vec3 at = player.position();
        ServerLevel level = player.serverLevel();
        ZeroLatencyPayload.send(player, ZeroLatencyPayload.Kind.GHOST, at, KitTargeting.horizontalLook(player), hit.reach, GHOST_LATE, hit.way.ordinal());
        if (targets.isEmpty()) return;
        List<LivingEntity> again = new ArrayList<>(targets);
        DelayedHits.later(GHOST_LATE, () -> {
            if (!player.isAlive() || player.isRemoved() || player.isSpectator() || player.level() != level || player.getMainHandItem().getItem() != weapon) return;
            for (LivingEntity target : again) {
                if (!KitTargeting.isValidTarget(player, target) || target.position().distanceTo(at) - target.getBbWidth() > hit.reach + GHOST_SLACK) continue;
                // The same cut once more, so what items do on a hit isn't done twice.
                Combat.api().damage(DamageEvent.of(player, target, weapon.id(), DamageEvent.Kind.MELEE, hit.damage * GHOST_SHARE).hitStop(1).proc(0, 1));
                KitFx.particles(level, ParticleTypes.ENCHANTED_HIT, target.getBoundingBox().getCenter(), 4, 0.15, 0.3);
            }
            KitFx.sound(player, SoundEvents.AMETHYST_CLUSTER_HIT, 0.7f, 1.7f);
        });
    }

    // --- RMB ------------------------------------------------------------------------------------

    @Override
    public boolean pressed(ServerPlayer player, Use use) {
        Field field = FIELDS.get(player.getUUID());
        if (field != null) field.wantedUntil = field.age + EARLY;
        // With the sword in its sheath there is nothing to cut with either.
        return true;
    }

    @Override
    public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
        Field field = FIELDS.get(player.getUUID());
        if (field != null) return stands(player, weapon, use, field, held);

        if (use.age == 0) {
            MeleeItem.show(player, Move.SHEATHE, 1, Vec3.ZERO, 0);
            KitFx.sound(player, SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.8f, 1.4f);
            // Looks only: what one sees of the sheath and its glint.
            ZeroLatencyPayload.send(player, ZeroLatencyPayload.Kind.SHEATHE, player.position(), Vec3.ZERO, DRAW_READY + DRAW_HOLD, DRAW_READY, DRAW_SHARP);
            var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            // Never saved, and gone with end().
            if (speed != null && !speed.hasModifier(SLOW)) speed.addTransientModifier(new AttributeModifier(SLOW, DRAW_SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (use.age == DRAW_READY) {
            KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.8f);
            KitFx.sound(player, SoundEvents.NOTE_BLOCK_BELL.value(), 0.6f, 2);
        }
        if (held && use.age < DRAW_READY + DRAW_HOLD) return true;
        // Too soon: the sword just comes out again.
        if (use.age < DRAW_READY) return false;

        use.done = true;
        open(player, use.age <= DRAW_READY + DRAW_SHARP);
        return true;
    }

    private void open(ServerPlayer player, boolean sharp) {
        unslow(player);
        Field field = new Field(player, sharp);
        FIELDS.put(player.getUUID(), field);
        MeleeItem.show(player, Move.QUICKDRAW, 1, Vec3.ZERO, 0);
        for (LivingEntity target : KitTargeting.cylinder(player, FIELD_REACH, FIELD_DOWN, FIELD_UP)) field.caught.put(target, 0);
        ZeroLatencyPayload.send(player, ZeroLatencyPayload.Kind.OPEN, field.middle, Vec3.ZERO, FIELD_REACH, field.lasts(), sharp ? 1 : 0);
        KitFx.sound(player, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.9f, 1.8f);
        KitFx.sound(player, SoundEvents.BEACON_DEACTIVATE, 1.3f, 1.2f);
        if (sharp) KitFx.sound(player, SoundEvents.BEACON_POWER_SELECT, 0.9f, 2);
        player.displayClientMessage(Component.translatable("killclaude.zero_latency.hint", Component.keybind("key.attack"), Component.keybind("key.use")), true);
        hold(player, field);
    }

    /** @return whether it goes on */
    private boolean stands(ServerPlayer player, MeleeItem weapon, Use use, Field field, boolean held) {
        field.age++;
        if (player.level() != field.level || !player.isAlive() || player.position().distanceTo(field.middle) > GONE) return false;
        hold(player, field);

        if (field.burstAt >= 0) {
            if (field.age < field.burstAt + SPLIT_LATE) return true;
            split(player, weapon);
            return false;
        }
        crossing(player, field);
        if (field.closedAt >= 0) {
            if (field.age < field.closedAt + CLOSE_TICKS) return true;
            burst(player, weapon, field);
            field.burstAt = field.age;
            if (field.sharp) return true;
            finished(player);
            return false;
        }

        if (!held) field.letGo = true;
        // Time is heard to run out.
        int left = field.lasts() - field.age;
        if (left > 0 && (left % 20 == 0 || left < 20 && left % 5 == 0)) KitFx.sound(player, SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f, left < 20 ? 1.6f : 1.1f);
        // A dash that has begun is finished first.
        boolean dashing = field.age <= field.dashAt + DASH_TICKS;
        if (!dashing && (left <= 0 || held && field.letGo && field.age > SETTLED)) {
            field.closedAt = field.age;
            MeleeItem.show(player, Move.SHEATHE, 1, Vec3.ZERO, 0);
            KitFx.sound(player, SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1, 0.8f);
            ZeroLatencyPayload.send(player, ZeroLatencyPayload.Kind.CLOSE, player.position(), Vec3.ZERO, 0, CLOSE_TICKS, 0);
            return true;
        }
        if (left > 0 && field.age >= field.nextDash && (use.primary || field.age <= field.wantedUntil)) dash(player, field);
        return true;
    }

    /** Whoever comes in is caught too, and so is every shot. */
    private void hold(ServerPlayer player, Field field) {
        Vec3 eye = field.middle.add(0, 1.6, 0);
        AABB box = new AABB(field.middle, field.middle).inflate(FIELD_REACH + 2, 0, FIELD_REACH + 2).expandTowards(0, FIELD_UP, 0).expandTowards(0, -FIELD_DOWN, 0);
        for (LivingEntity target : field.level.getEntitiesOfClass(LivingEntity.class, box, e -> !field.caught.containsKey(e) && KitTargeting.isValidTarget(player, e))) {
            Vec3 at = target.getBoundingBox().getCenter();
            if (flat(at.subtract(eye)).length() - target.getBbWidth() / 2 <= FIELD_REACH && open(player, eye, at)) field.caught.put(target, 0);
        }
        for (Entity shot : field.level.getEntities((Entity) null, box, e -> e instanceof KcEnemyProjectile && e.isAlive())) {
            if (flat(shot.position().subtract(eye)).length() <= FIELD_REACH) field.shots.add(shot);
        }
        field.shots.removeIf(shot -> !shot.isAlive());
        for (LivingEntity target : field.caught.keySet()) {
            if (target.isAlive()) Stasis.hold(player.getUUID(), target, 2);
        }
        for (Entity shot : field.shots) Stasis.hold(player.getUUID(), shot, 2);
    }

    // --- the dash -------------------------------------------------------------------------------

    private void dash(ServerPlayer player, Field field) {
        field.wantedUntil = -1;
        field.dashAt = field.age;
        field.nextDash = field.age + DASH_TICKS + DASH_REST;
        field.dashes++;
        field.crossed.clear();

        Vec3 way = KitTargeting.horizontalLook(player);
        double far = DASH;
        LivingEntity target = ahead(player, field, way);
        if (target != null) {
            Vec3 to = flat(target.position().subtract(player.position()));
            if (to.length() > 0.5) way = to.normalize();
            far = Mth.clamp(to.length() + DASH_PAST, DASH_LEAST, DASH_MOST);
        }
        far = Math.max(0.5, room(player, way, far));
        field.from = field.before = player.position();
        field.way = way;
        field.far = far;

        boolean right = field.dashes % 2 == 1;
        MeleeItem.show(player, right ? Move.DRAW_RIGHT : Move.DRAW_LEFT, 1, way.scale(far / DASH_TICKS), DASH_TICKS);
        ZeroLatencyPayload.send(player, ZeroLatencyPayload.Kind.CUT, field.from.add(0, 1.1, 0), field.from.add(way.scale(far)).add(0, 1.1, 0), DASH_WIDTH, DASH_TICKS, field.dashes);
        KitFx.sound(player, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.55f, 2);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 1.3f + Math.min(0.6f, field.dashes * 0.07f));
    }

    /** Whom a dash is for: near the look, near, and rather somebody without a cut. */
    private static @Nullable LivingEntity ahead(ServerPlayer player, Field field, Vec3 look) {
        LivingEntity best = null;
        double least = Double.MAX_VALUE;
        for (var entry : field.caught.entrySet()) {
            LivingEntity target = entry.getKey();
            Vec3 to = flat(target.position().subtract(player.position()));
            double dist = to.length();
            if (!target.isAlive() || dist < 0.8 || dist > DASH_MOST) continue;
            double angle = Math.toDegrees(Math.acos(Mth.clamp(to.dot(look) / dist, -1, 1)));
            if (angle > DASH_ANGLE) continue;
            double score = angle / DASH_ANGLE + dist / DASH_MOST + entry.getValue() * 0.5;
            if (score < least) {
                least = score;
                best = target;
            }
        }
        return best;
    }

    /** How far the body gets before a wall, at the knees and at the head. */
    private static double room(ServerPlayer player, Vec3 way, double far) {
        for (double height : new double[] {0.7, 1.6}) {
            Vec3 from = player.position().add(0, height, 0);
            HitResult hit = player.level().clip(new ClipContext(from, from.add(way.scale(far + 0.4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) far = Math.min(far, hit.getLocation().distanceTo(from) - 0.4);
        }
        return far;
    }

    /** Whoever the body goes through is cut, once by every dash. The body is what counts, wherever the dash was meant to go. */
    private void crossing(ServerPlayer player, Field field) {
        int since = field.age - field.dashAt;
        // A little longer than the dash, for a player whose steps get here late.
        int late = DASH_TICKS + DASH_REST;
        if (since < 1 || since > late) return;
        Vec3 now = player.position();
        for (var entry : field.caught.entrySet()) {
            LivingEntity target = entry.getKey();
            if (!target.isAlive() || field.crossed.contains(target)) continue;
            AABB box = target.getBoundingBox().inflate(DASH_WIDTH, 0, DASH_WIDTH).expandTowards(0, -FIELD_UP, 0).expandTowards(0, 1.5, 0);
            Vec3 a = field.before.add(0, 0.9, 0), b = now.add(0, 0.9, 0);
            if (!box.contains(a) && !box.contains(b) && box.clip(a, b).isEmpty()) continue;
            field.crossed.add(target);
            int cuts = Math.min(CUTS_COUNT, entry.getValue() + 1);
            entry.setValue(cuts);
            ZeroLatencyPayload.send(player, ZeroLatencyPayload.Kind.MARK, target.getBoundingBox().getCenter(), field.way, 0, cuts, target.getId());
            KitFx.sound(field.level, target.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 0.9f, 0.9f + cuts * 0.3f);
        }
        field.before = now;
        double got = now.subtract(field.from).dot(field.way);
        if (since == late && got < field.far - 1) {
            ZeroLatencyPayload.send(player, ZeroLatencyPayload.Kind.CUT_END, field.from, field.from.add(field.way.scale(Math.max(0.5, got))).add(0, 1.1, 0), 0, 0, 0);
        }
    }

    // --- the end --------------------------------------------------------------------------------

    private void burst(ServerPlayer player, MeleeItem weapon, Field field) {
        MeleeItem.show(player, Move.QUICKDRAW, 1, Vec3.ZERO, 0);
        ZeroLatencyPayload.send(player, ZeroLatencyPayload.Kind.BURST, player.position(), Vec3.ZERO, FIELD_REACH, 0, field.sharp ? 1 : 0);
        KitFx.sound(player, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1.2f, 1.6f);
        KitFx.sound(player, SoundEvents.GLASS_BREAK, 1.2f, 0.7f);
        KitFx.sound(player, SoundEvents.TRIDENT_THUNDER.value(), 0.8f, 1.7f);
        KitFx.sound(player, SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 1.5f);
        LooseHits.swing(player, FIELD_REACH, 180, LooseHits.DRAW);
        field.caught.forEach((target, cuts) -> {
            if (KitTargeting.isValidTarget(player, target)) weapon.strike(player, target, DamageEvent.Kind.AREA, FIELD_DAMAGE + cuts * PASS_DAMAGE, 0.3, 0.2, 4 + cuts);
        });
        for (Entity shot : field.shots) {
            if (!shot.isAlive()) continue;
            KitFx.particles(field.level, ParticleTypes.ITEM_SNOWBALL, shot.position(), 5, 0.1, 0.05);
            shot.discard();
        }
        if (field.sharp) {
            ZeroLatencyPayload.send(player, ZeroLatencyPayload.Kind.SPLIT, player.position(), KitTargeting.horizontalLook(player), SPLIT_REACH, SPLIT_LATE, 0);
            KitFx.sound(player, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1, 0.8f);
        }
    }

    private void split(ServerPlayer player, MeleeItem weapon) {
        MeleeItem.show(player, Move.DRAW_RIGHT, 1, Vec3.ZERO, 0);
        for (LivingEntity target : KitTargeting.cylinder(player, SPLIT_REACH, FIELD_DOWN, FIELD_UP)) weapon.strike(player, target, DamageEvent.Kind.AREA, SPLIT_DAMAGE, 0.9, 0.35, 8);
        KitFx.sound(player, SoundEvents.TRIDENT_THUNDER.value(), 1, 1.2f);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.6f);
        KitFx.sound(player, SoundEvents.BELL_RESONATE, 0.8f, 1.8f);
        finished(player);
    }

    /** It ran to its end, so nothing has to be called off. */
    private static void finished(ServerPlayer player) {
        FIELDS.remove(player.getUUID());
        Stasis.release(player.getUUID());
    }

    @Override
    public void end(ServerPlayer player) {
        unslow(player);
        if (FIELDS.remove(player.getUUID()) == null) return;
        Stasis.release(player.getUUID());
        ZeroLatencyPayload.send(player, ZeroLatencyPayload.Kind.GONE, player.position(), Vec3.ZERO, 0, 0, 0);
    }

    @Override
    public void forget(ServerPlayer player) {
        end(player);
    }

    @Override
    public void clear() {
        FIELDS.clear();
        Stasis.clear();
    }

    private static void unslow(ServerPlayer player) {
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null || !speed.hasModifier(SLOW)) return;
        speed.removeModifier(SLOW);
        // Only one who had it in the sheath is slow, so this is every way out of it.
        ZeroLatencyPayload.send(player, ZeroLatencyPayload.Kind.PUT_AWAY, player.position(), Vec3.ZERO, 0, 0, 0);
    }

    private static boolean open(ServerPlayer player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }
}
