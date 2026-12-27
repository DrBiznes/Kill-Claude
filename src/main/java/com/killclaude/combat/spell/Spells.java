package com.killclaude.combat.spell;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.Stat;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.SpellFxPayload;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What every spell does (docs/MAGIC.md). Items decide when; this decides what. All hits go
 * through the pipeline. Statuses don't exist yet: Frost is vanilla Slowness, burns and Echo use
 * {@link DelayedHits}. Server thread only.
 */
public final class Spells {
    private Spells() {}

    // --- shared ---------------------------------------------------------------------------------

    static void cast(ServerPlayer player) {
        Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_CAST, player, null, null, 1.0, 0));
    }

    static void hit(ServerPlayer owner, LivingEntity target, ResourceLocation source, DamageEvent.Kind kind, double amount,
                    Entity direct, Vec3 push, boolean canCrit, int hitStop) {
        if (!target.isAlive()) return;
        DamageEvent e = DamageEvent.of(owner, target, source, kind, amount).direct(direct).knockback(push).hitStop(hitStop);
        if (!canCrit) e.noCrit();
        if (direct instanceof SpellBoltEntity bolt && bolt.along()) e.hitStop(0).proc(0.5, 1);
        Combat.api().damage(e);
    }

    /** One of many hits from the same spell: items that trigger on hits get a smaller share of each. */
    private static void areaHit(ServerPlayer owner, LivingEntity target, ResourceLocation source, double amount, Vec3 push, int hitStop, double proc) {
        if (!target.isAlive()) return;
        Combat.api().damage(DamageEvent.of(owner, target, source, DamageEvent.Kind.AREA, amount).direct(owner).knockback(push)
                .hitStop(hitStop).proc(proc, 0));
    }

    /** Sends one effect to every player who could see it. */
    static void fx(ServerLevel level, Shape shape, School school, Entity caster, Vec3 a, Vec3 b, double size, int ticks) {
        SpellFxPayload payload = new SpellFxPayload(shape, school, caster == null ? -1 : caster.getId(), a, b, (float) size, ticks);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(a) < FX_RANGE * FX_RANGE) KcNetwork.sendToPlayer(viewer, payload);
        }
    }

    private static final double FX_RANGE = 112;

    private static boolean gone(ServerPlayer p, ServerLevel level) {
        return !p.isAlive() || p.isRemoved() || p.level() != level;
    }

    private static boolean heavy(LivingEntity e) {
        return e.getMaxHealth() >= SpellTuning.HEAVY_HP;
    }

    private static boolean clear(ServerLevel level, Entity by, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by)).getType() == HitResult.Type.MISS;
    }

    /** Where the player is aiming: the enemy under (or right beside) the crosshair, else the block, else the end of the range. */
    public static Vec3 aim(ServerPlayer p, double range) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        BlockHitResult block = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 end = block.getType() == HitResult.Type.MISS ? eye.add(look.scale(range)) : SableBridge.toWorld(level, block.getLocation()).subtract(look.scale(0.05));
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), e -> KitTargeting.isValidTarget(p, e)).stream()
                .filter(e -> e.getBoundingBox().inflate(0.6).clip(eye, end).isPresent())
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).map(Spells::center).orElse(end);
    }

    /** The floor under a point, or the point itself when it hangs over a drop. */
    private static Vec3 floorUnder(ServerLevel level, Entity by, Vec3 at) {
        BlockHitResult down = level.clip(new ClipContext(at.add(0, 0.1, 0), at.subtract(0, 12, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by));
        return down.getType() == HitResult.Type.MISS ? at : SableBridge.toWorld(level, down.getLocation());
    }

    /** As far above a floor as a spell can fall from: {@code height}, or just under the ceiling. */
    private static Vec3 above(ServerLevel level, Entity by, Vec3 floor, Vec3 offset) {
        Vec3 from = floor.add(0, 0.5, 0);
        BlockHitResult up = level.clip(new ClipContext(from, floor.add(offset), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by));
        return up.getType() == HitResult.Type.MISS ? floor.add(offset) : SableBridge.toWorld(level, up.getLocation());
    }

    private static Vec3 center(Entity e) {
        return e.position().add(0, e.getBbHeight() / 2, 0);
    }

    private static List<LivingEntity> enemiesNear(ServerPlayer owner, Vec3 c, double r) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : owner.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> KitTargeting.isValidTarget(owner, e))) {
            if (center(e).distanceTo(c) <= r + e.getBbWidth() / 2) out.add(e);
        }
        return out;
    }

    private static List<Entity> enemyProjectiles(ServerLevel level, Vec3 c, double r) {
        List<Entity> out = new ArrayList<>();
        for (Entity e : level.getEntities((Entity) null, new AABB(c, c).inflate(r), e -> e instanceof KcEnemyProjectile && e.isAlive())) {
            if (e.position().distanceTo(c) <= r) out.add(e);
        }
        return out;
    }

    // --- bolts ----------------------------------------------------------------------------------

    static void boltHit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
        ServerLevel level = owner.serverLevel();
        Vec3 push = bolt.getDeltaMovement().normalize().scale(0.15).add(0, 0.05, 0);
        // A bolt is a tick's flight short of what it hits. From beside the head that would flash right before the eyes.
        Vec3 at = bolt.along() ? center(target).subtract(bolt.getDeltaMovement().normalize().scale(0.5)) : bolt.position();
        switch (bolt.kind()) {
            case SPARK -> {
                fx(level, Shape.HIT, School.SHOCK, owner, at, bolt.getDeltaMovement().normalize(), 0.6, 0);
                KitFx.sound(level, bolt.position(), SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.5f, 1.8f);
                hit(owner, target, SpellModule.SPARK_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.SPARK_DAMAGE * bolt.share(), bolt, push, true, 1);
                if (owner.getRandom().nextDouble() < SpellTuning.SPARK_CHAIN_CHANCE) {
                    enemiesNear(owner, center(target), SpellTuning.SPARK_CHAIN_RANGE).stream()
                            .filter(e -> e != target)
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(target)))
                            .ifPresent(next -> {
                                fx(level, Shape.ARC, School.SHOCK, null, center(target), center(next), 0.6, 6);
                                hit(owner, next, SpellModule.SPARK_WAND.getId(), DamageEvent.Kind.AREA, SpellTuning.SPARK_CHAIN_DAMAGE * bolt.share(),
                                        bolt, Vec3.ZERO, false, 0);
                            });
                }
            }
            case EMBER -> {
                hit(owner, target, SpellModule.EMBER_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.EMBER_DAMAGE * bolt.share(), bolt, push, true, 2);
                emberSplash(owner, bolt, center(target), target);
                burn(owner, target, bolt.share());
            }
            case FROST -> {
                hit(owner, target, SpellModule.FROST_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.FROST_DAMAGE * bolt.share(), bolt, push, true, 1);
                slow(target, SpellTuning.FROST_SLOW_TICKS);
                fx(level, Shape.HIT, School.FROST, owner, at, bolt.getDeltaMovement().normalize(), 0.6, 0);
            }
            case ECHO -> {
                hit(owner, target, SpellModule.ECHO_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.ECHO_DAMAGE, bolt, push, true, 2);
                KitFx.sound(level, center(target), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0f, 1.2f);
                DelayedHits.later(SpellTuning.ECHO_DELAY, () -> {
                    if (!target.isAlive() || !owner.isAlive() || target.level() != owner.level()) return;
                    KitFx.particles(level, KitFx.TEAL_BIG, center(target), 12, 0.3, 0.05);
                    KitFx.sound(level, center(target), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.8f);
                    hit(owner, target, SpellModule.ECHO_WAND.getId(), DamageEvent.Kind.AREA, SpellTuning.ECHO_DAMAGE, owner, Vec3.ZERO, true, 2);
                });
            }
            case FORK -> forkBomb(owner, center(target));
        }
    }

    static void boltHitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
        switch (bolt.kind()) {
            case EMBER -> emberSplash(owner, bolt, at, null);
            case FORK -> forkBomb(owner, at);
            case SPARK -> fx(owner.serverLevel(), Shape.HIT, School.SHOCK, owner, at, bolt.getDeltaMovement().normalize(), 0.45, 0);
            case FROST -> fx(owner.serverLevel(), Shape.HIT, School.FROST, owner, at, bolt.getDeltaMovement().normalize(), 0.45, 0);
            case ECHO -> fx(owner.serverLevel(), Shape.HIT, School.VOID, owner, at, bolt.getDeltaMovement().normalize(), 0.45, 0);
        }
    }

    private static void emberSplash(ServerPlayer owner, Entity bolt, Vec3 at, LivingEntity except) {
        ServerLevel level = owner.serverLevel();
        fx(level, Shape.BLAST, School.FIRE, owner, at, Vec3.ZERO, SpellTuning.EMBER_SPLASH_RADIUS, 0);
        KitFx.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.8f, 0.9f);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.35f, 1.7f);
        Push.blast(level, at, SpellTuning.EMBER_SPLASH_RADIUS, LooseHits.EMBER * (bolt instanceof SpellBoltEntity b ? b.share() : 1), owner);
        double share = bolt instanceof SpellBoltEntity b ? b.share() : 1;
        for (LivingEntity e : enemiesNear(owner, at, SpellTuning.EMBER_SPLASH_RADIUS)) {
            if (e == except) continue;
            hit(owner, e, SpellModule.EMBER_WAND.getId(), DamageEvent.Kind.AREA, SpellTuning.EMBER_SPLASH * share, bolt, Vec3.ZERO, false, 0);
        }
    }

    /** Ignite stand-in: a few small ticks of pipeline damage, and vanilla flames for the look. */
    private static void burn(ServerPlayer owner, LivingEntity target, double share) {
        target.igniteForTicks(SpellTuning.EMBER_BURN_TICKS * 20);
        DelayedHits.repeat(20, SpellTuning.EMBER_BURN_TICKS, i -> {
            if (!target.isAlive() || !owner.isAlive() || target.level() != owner.level()) return false;
            hit(owner, target, SpellModule.EMBER_WAND.getId(), DamageEvent.Kind.STATUS, SpellTuning.EMBER_BURN_DAMAGE * share, owner, Vec3.ZERO, false, 0);
            return true;
        });
    }

    // --- wands ----------------------------------------------------------------------------------

    static void spark(ServerPlayer p) {
        SpellBoltEntity.fire(p, SpellBoltEntity.Kind.SPARK, p.getLookAngle(), SpellTuning.WAND_BOLT_SPEED, SpellTuning.WAND_BOLT_LIFE);
        fx(p.serverLevel(), Shape.HIT, School.SHOCK, p, HAND, p.getLookAngle(), 0.25, 0);
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_HIT, 0.8f, 1.8f);
        KitFx.sound(p, SoundEvents.FIREWORK_ROCKET_BLAST_FAR, 0.35f, 1.9f);
    }

    static void ember(ServerPlayer p) {
        SpellBoltEntity.fire(p, SpellBoltEntity.Kind.EMBER, p.getLookAngle(), SpellTuning.WAND_BOLT_SPEED * 0.85, SpellTuning.WAND_BOLT_LIFE);
        fx(p.serverLevel(), Shape.HIT, School.FIRE, p, HAND, p.getLookAngle(), 0.35, 0);
        KitFx.sound(p, SoundEvents.BLAZE_SHOOT, 0.6f, 1.4f);
    }

    static void frost(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        int n = SpellTuning.FROST_SHARDS;
        for (int i = 0; i < n; i++) {
            double yaw = Math.toRadians(-SpellTuning.FROST_SPREAD_DEGREES / 2 + SpellTuning.FROST_SPREAD_DEGREES * i / (n - 1));
            Vec3 dir = look.yRot((float) yaw);
            SpellBoltEntity.fire(p, SpellBoltEntity.Kind.FROST, dir, SpellTuning.WAND_BOLT_SPEED, SpellTuning.FROST_LIFE);
        }
        fx(p.serverLevel(), Shape.HIT, School.FROST, p, HAND, look, 0.35, 0);
        KitFx.sound(p, SoundEvents.GLASS_BREAK, 0.6f, 1.8f);
    }

    /**
     * A wand's quick attack from beside the player, for a share of its damage: the Ensemble.
     *
     * @return ticks until the wand would cast again in the hand; 0 if it has nothing to cast
     */
    public static int along(ServerPlayer p, SpellItems.Wand wand, double share, Vec3 from, Vec3 at) {
        Vec3 way = at.subtract(from).normalize();
        int cooldown = switch (wand) {
            case SPARK -> {
                SpellBoltEntity.fireAlong(p, SpellBoltEntity.Kind.SPARK, from, way, SpellTuning.WAND_BOLT_SPEED, SpellTuning.WAND_BOLT_LIFE, share);
                yield SpellTuning.SPARK_COOLDOWN;
            }
            case EMBER -> {
                SpellBoltEntity.fireAlong(p, SpellBoltEntity.Kind.EMBER, from, way, SpellTuning.WAND_BOLT_SPEED * 0.85, SpellTuning.WAND_BOLT_LIFE, share);
                yield SpellTuning.EMBER_COOLDOWN;
            }
            case FROST -> {
                for (int i = 0; i < SpellTuning.FROST_SHARDS; i++) {
                    double yaw = Math.toRadians(SpellTuning.FROST_SPREAD_DEGREES * (i / (SpellTuning.FROST_SHARDS - 1.0) - 0.5));
                    SpellBoltEntity.fireAlong(p, SpellBoltEntity.Kind.FROST, from, way.yRot((float) yaw), SpellTuning.WAND_BOLT_SPEED, SpellTuning.FROST_LIFE, share);
                }
                yield SpellTuning.FROST_COOLDOWN;
            }
            case ECHO, STATIC -> 0;
        };
        return cooldown == 0 ? 0 : Math.max(1, (int) Math.round(cooldown / Math.max(0.1, Combat.api().stats(p).get(Stat.ATTACK_SPEED))));
    }

    static void echo(ServerPlayer p) {
        SpellBoltEntity.fire(p, SpellBoltEntity.Kind.ECHO, p.getLookAngle(), SpellTuning.BOLT_SPEED * 0.8, SpellTuning.BOLT_LIFE);
        KitFx.sound(p, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8f, 1.4f);
    }

    /** One Static Wand pulse: arcs to the nearest few enemies the player can see, roughly ahead. */
    static void staticArc(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        List<LivingEntity> targets = enemiesNear(p, eye, SpellTuning.STATIC_RANGE).stream()
                .filter(e -> center(e).subtract(eye).normalize().dot(look) > 0.35)
                .filter(e -> level.clip(new ClipContext(eye, center(e), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS)
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p)))
                .limit(SpellTuning.STATIC_TARGETS).toList();
        for (LivingEntity e : targets) {
            fx(level, Shape.ARC, School.SHOCK, p, HAND, center(e), 0.7, 5);
            hit(p, e, SpellModule.STATIC_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.STATIC_DAMAGE, p, Vec3.ZERO, true, 0);
        }
        if (!targets.isEmpty()) KitFx.sound(p, SoundEvents.BEE_LOOP_AGGRESSIVE, 0.25f, 2.0f);
    }

    // --- the wands' big spells -------------------------------------------------------------------

    /** With this as the position, a HIT is drawn at the caster's hand: the flash of a cast. */
    static final Vec3 HAND = Vec3.ZERO;

    static void slow(LivingEntity target, int ticks) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1, false, true));
    }

    /** Thunderstrike: a mark under what you aim at, then lightning that jumps on to everything near. */
    static void thunderstrike(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 floor = floorUnder(level, p, aim(p, SpellTuning.AIM_RANGE));
        fx(level, Shape.CAST, School.SHOCK, p, p.position(), Vec3.ZERO, 1.1, SpellTuning.STRIKE_DELAY + 5);
        fx(level, Shape.MARK, School.SHOCK, p, floor, Vec3.ZERO, SpellTuning.STRIKE_RADIUS, SpellTuning.STRIKE_DELAY);
        KitFx.sound(p, SoundEvents.EVOKER_PREPARE_ATTACK, 0.7f, 1.9f);
        DelayedHits.later(SpellTuning.STRIKE_DELAY, () -> {
            if (gone(p, level)) return;
            fx(level, Shape.STRIKE, School.SHOCK, p, above(level, p, floor, new Vec3(0, 28, 0)), floor, SpellTuning.STRIKE_RADIUS, 12);
            KitFx.sound(level, floor, SoundEvents.TRIDENT_THUNDER.value(), 2.0f, 1.3f);
            KitFx.sound(level, floor, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5f, 1.2f);
            Vec3 middle = floor.add(0, 1, 0);
            ResourceLocation source = SpellModule.SPARK_WAND.getId();
            Push.blast(level, middle, SpellTuning.STRIKE_RADIUS, LooseHits.STRIKE, p);
            Set<LivingEntity> struck = new HashSet<>();
            for (LivingEntity e : enemiesNear(p, middle, SpellTuning.STRIKE_RADIUS)) {
                if (!clear(level, p, middle, center(e))) continue;
                struck.add(e);
                areaHit(p, e, source, SpellTuning.STRIKE_DAMAGE, away(floor, e, 0.35, 0.35), 4, 0.6);
            }
            // The rest of the charge jumps on, enemy to enemy.
            Vec3 from = middle;
            for (int i = 0; i < SpellTuning.STRIKE_CHAINS && !struck.isEmpty(); i++) {
                Vec3 at = from;
                LivingEntity next = enemiesNear(p, at, SpellTuning.STRIKE_CHAIN_RANGE).stream().filter(e -> !struck.contains(e))
                        .filter(e -> clear(level, p, at, center(e))).min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
                if (next == null) break;
                struck.add(next);
                from = center(next);
                fx(level, Shape.ARC, School.SHOCK, null, at, from, 1.0, 9);
                areaHit(p, next, source, SpellTuning.STRIKE_CHAIN_DAMAGE, Vec3.ZERO, 3, 0.4);
            }
        });
    }

    /** Meteor: a burning rock out of the sky, or from just under the ceiling indoors. */
    static void meteor(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 floor = floorUnder(level, p, aim(p, SpellTuning.AIM_RANGE));
        Vec3 back = KitTargeting.horizontalLook(p).scale(-SpellTuning.METEOR_HEIGHT * 0.45);
        Vec3 start = above(level, p, floor, back.add(0, SpellTuning.METEOR_HEIGHT, 0));
        fx(level, Shape.CAST, School.FIRE, p, p.position(), Vec3.ZERO, 1.2, SpellTuning.METEOR_FALL);
        fx(level, Shape.MARK, School.FIRE, p, floor, Vec3.ZERO, SpellTuning.METEOR_RADIUS, SpellTuning.METEOR_FALL);
        fx(level, Shape.METEOR, School.FIRE, p, start, floor, 1.6, SpellTuning.METEOR_FALL);
        KitFx.sound(p, SoundEvents.EVOKER_PREPARE_ATTACK, 0.7f, 1.2f);
        KitFx.sound(level, floor, SoundEvents.GHAST_SHOOT, 1.5f, 0.5f);
        DelayedHits.later(SpellTuning.METEOR_FALL, () -> {
            if (gone(p, level)) return;
            Vec3 middle = floor.add(0, 1, 0);
            fx(level, Shape.BLAST, School.FIRE, p, floor.add(0, 0.6, 0), Vec3.ZERO, SpellTuning.METEOR_RADIUS, 0);
            KitFx.sound(level, floor, SoundEvents.GENERIC_EXPLODE.value(), 2.0f, 0.7f);
            KitFx.sound(level, floor, SoundEvents.FIRECHARGE_USE, 1.5f, 0.5f);
            Push.blast(level, middle, SpellTuning.METEOR_RADIUS, LooseHits.METEOR, p);
            for (LivingEntity e : enemiesNear(p, middle, SpellTuning.METEOR_RADIUS)) {
                if (!clear(level, p, middle, center(e))) continue;
                double share = 1 - 0.5 * Math.min(1, center(e).distanceTo(middle) / SpellTuning.METEOR_RADIUS);
                areaHit(p, e, SpellModule.EMBER_WAND.getId(), SpellTuning.METEOR_DAMAGE * share, away(floor, e, 0.6, 0.45), 4, 0.6);
                burn(p, e, 1);
            }
        });
    }

    /** Ice Wave: crystals break out of the floor in a line away from you, and hold what they hit. */
    static void iceWave(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 dir = KitTargeting.horizontalLook(p);
        fx(level, Shape.CAST, School.FROST, p, p.position(), Vec3.ZERO, 1.1, 10);
        KitFx.sound(p, SoundEvents.PLAYER_HURT_FREEZE, 0.9f, 0.7f);
        Set<LivingEntity> hit = new HashSet<>();
        // From the floor, so a jump cast still works. at[0] is where the last crystal stood.
        Vec3[] at = {floorUnder(level, p, p.position().add(0, 0.5, 0)).add(dir.scale(0.8))};
        DelayedHits.repeat(1, SpellTuning.WAVE_LENGTH, i -> {
            if (gone(p, level)) return false;
            Vec3 from = at[0].add(0, 1.2, 0);
            Vec3 to = from.add(dir);
            // Before the wall check: a crate in the way is thrown, and then stops the wave.
            Push.blast(level, at[0], SpellTuning.WAVE_HALF_WIDTH, LooseHits.ICE_WAVE, p);
            if (!clear(level, p, from, to)) return false; // a wall two blocks high stops it; a step does not
            BlockHitResult ground = level.clip(new ClipContext(to, to.subtract(0, 4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (ground.getType() == HitResult.Type.MISS) return false;
            at[0] = SableBridge.toWorld(level, ground.getLocation());
            double grow = 0.55 + 0.45 * i / (SpellTuning.WAVE_LENGTH - 1.0);
            fx(level, Shape.SPIKES, School.FROST, p, at[0], dir, 2.4 * grow, SpellTuning.WAVE_FREEZE);
            if (i % 2 == 0) KitFx.sound(level, at[0], SoundEvents.GLASS_BREAK, 0.8f, 0.7f + 0.04f * i);
            Vec3 middle = at[0].add(0, 1, 0);
            for (LivingEntity e : enemiesNear(p, middle, SpellTuning.WAVE_HALF_WIDTH)) {
                if (!hit.add(e)) continue;
                areaHit(p, e, SpellModule.FROST_WAND.getId(), SpellTuning.WAVE_DAMAGE, new Vec3(0, 0.15, 0), 3, 0.6);
                slow(e, SpellTuning.WAVE_FREEZE * 2);
                if (e.isAlive() && !heavy(e)) Combat.api().hitStop(e, SpellTuning.WAVE_FREEZE);
                fx(level, Shape.HIT, School.FROST, p, center(e), dir, 1.0, 0);
            }
            return true;
        });
    }

    private static Vec3 away(Vec3 from, Entity e, double out, double up) {
        Vec3 d = e.position().subtract(from).multiply(1, 0, 1);
        return (d.lengthSqr() < 1e-4 ? Vec3.ZERO : d.normalize().scale(out)).add(0, up, 0);
    }

    // --- books ----------------------------------------------------------------------------------

    /** Garbage Collection: a black hole that drags in enemies and swallows their shots, then bursts. */
    static void blackHole(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 aimed = aim(p, SpellTuning.HOLE_RANGE);
        Vec3 floor = floorUnder(level, p, aimed);
        Vec3 at = aimed.y - floor.y < 1.8 ? floor.add(0, 1.8, 0) : aimed;
        ResourceLocation source = SpellModule.BOOK_OF_GARBAGE_COLLECTION.getId();
        fx(level, Shape.HOLE, School.VOID, p, at, floor, SpellTuning.HOLE_RADIUS, SpellTuning.HOLE_TICKS);
        KitFx.sound(level, at, SoundEvents.WARDEN_SONIC_CHARGE, 1.5f, 0.7f);
        DelayedHits.repeat(1, SpellTuning.HOLE_TICKS, i -> {
            if (gone(p, level)) return false;
            for (Entity shot : enemyProjectiles(level, at, SpellTuning.HOLE_EATS)) {
                fx(level, Shape.HIT, School.VOID, p, shot.position(), at.subtract(shot.position()).normalize(), 0.4, 0);
                shot.discard();
            }
            LooseHits.pull(level, at, SpellTuning.HOLE_RADIUS, LooseHits.BLACK_HOLE, p);
            for (LivingEntity e : enemiesNear(p, at, SpellTuning.HOLE_RADIUS)) {
                if (!clear(level, p, at, center(e))) continue;
                Vec3 in = at.subtract(center(e));
                double d = in.length();
                if (!heavy(e) && d > 0.4) {
                    double pull = Math.min(d, SpellTuning.HOLE_PULL * (1.6 - 0.6 * d / SpellTuning.HOLE_RADIUS));
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.4).add(in.scale(pull / d)));
                    e.hurtMarked = true;
                }
                if (i % SpellTuning.HOLE_DAMAGE_EVERY == 0) areaHit(p, e, source, SpellTuning.HOLE_DAMAGE, Vec3.ZERO, 0, 0.3);
            }
            if (i % 12 == 0) KitFx.sound(level, at, SoundEvents.PORTAL_AMBIENT, 0.8f, 0.5f);
            if (i < SpellTuning.HOLE_TICKS - 1) return true;
            fx(level, Shape.BLAST, School.VOID, p, at, Vec3.ZERO, SpellTuning.HOLE_BURST_RADIUS, 0);
            KitFx.sound(level, at, SoundEvents.WARDEN_SONIC_BOOM, 1.5f, 0.9f);
            KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 0.6f);
            Push.blast(level, at, SpellTuning.HOLE_BURST_RADIUS, LooseHits.BLACK_HOLE_BURST, p);
            for (LivingEntity e : enemiesNear(p, at, SpellTuning.HOLE_BURST_RADIUS)) {
                if (clear(level, p, at, center(e))) areaHit(p, e, source, SpellTuning.HOLE_BURST_DAMAGE, away(at, e, 0.8, 0.5), 4, 0.6);
            }
            return false;
        });
    }

    /** Full Attention: a beam that follows your look for as long as you hold the book. */
    static void beam(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        ResourceLocation source = SpellModule.BOOK_OF_FULL_ATTENTION.getId();
        fx(level, Shape.BEAM, School.LIGHT, p, p.position(), Vec3.ZERO, SpellTuning.BEAM_RANGE, SpellTuning.BEAM_TICKS);
        KitFx.sound(p, SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 1.5f);
        KitFx.sound(p, SoundEvents.BEACON_ACTIVATE, 1.5f, 1.6f);
        SpellItems.slowCaster(p, SpellTuning.BEAM_MOVE);
        DelayedHits.repeat(1, SpellTuning.BEAM_TICKS, i -> {
            if (gone(p, level) || !p.getMainHandItem().is(SpellModule.BOOK_OF_FULL_ATTENTION.get())) {
                SpellItems.freeCaster(p);
                return false;
            }
            Vec3 eye = p.getEyePosition();
            Vec3 look = p.getLookAngle();
            Vec3 far = eye.add(look.scale(SpellTuning.BEAM_RANGE));
            BlockHitResult wall = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 end = wall.getType() == HitResult.Type.MISS ? far : SableBridge.toWorld(level, wall.getLocation());
            AABB search = new AABB(eye, end).inflate(2);
            for (Entity shot : level.getEntities((Entity) null, search, e -> e instanceof KcEnemyProjectile && e.isAlive())) {
                if (shot.getBoundingBox().inflate(SpellTuning.BEAM_HALF_WIDTH).clip(eye, end).isPresent()) shot.discard();
            }
            if (i % SpellTuning.BEAM_DAMAGE_EVERY == 0) {
                LooseHits.shot(level, wall, look, LooseHits.BEAM, p);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, search, e -> KitTargeting.isValidTarget(p, e))) {
                    AABB box = e.getBoundingBox().inflate(SpellTuning.BEAM_HALF_WIDTH);
                    if (box.contains(eye) || box.clip(eye, end).isPresent()) {
                        areaHit(p, e, source, SpellTuning.BEAM_DAMAGE, look.scale(0.08), 1, 0.3);
                    }
                }
            }
            if (i % 8 == 0) KitFx.sound(p, SoundEvents.BEACON_AMBIENT, 1.5f, 2.0f);
            if (i < SpellTuning.BEAM_TICKS - 1) return true;
            SpellItems.freeCaster(p);
            KitFx.sound(p, SoundEvents.BEACON_DEACTIVATE, 1.0f, 1.8f);
            return false;
        });
    }

    static void coldStorage(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        List<Entity> held = enemyProjectiles(level, p.position(), SpellTuning.COLD_STORAGE_RANGE);
        for (Entity e : held) {
            Combat.api().hitStop(e, SpellTuning.COLD_STORAGE_TICKS + 2);
            level.sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getY(), e.getZ(), 3, 0.1, 0.1, 0.1, 0.01);
        }
        KitFx.sound(p, SoundEvents.PLAYER_HURT_FREEZE, 1.0f, 0.6f);
        DelayedHits.later(SpellTuning.COLD_STORAGE_TICKS, () -> {
            for (Entity e : held) {
                if (!e.isAlive()) continue;
                level.sendParticles(ParticleTypes.ITEM_SNOWBALL, e.getX(), e.getY(), e.getZ(), 4, 0.1, 0.1, 0.1, 0.05);
                e.discard();
            }
            KitFx.sound(level, p.position(), SoundEvents.GLASS_BREAK, 1.0f, 1.2f);
        });
    }

    static void forkBombLaunch(ServerPlayer p) {
        SpellBoltEntity.fire(p, SpellBoltEntity.Kind.FORK, p.getLookAngle(), SpellTuning.BOLT_SPEED * 0.7, 30);
        KitFx.sound(p, SoundEvents.EVOKER_CAST_SPELL, 0.8f, 1.6f);
    }

    /** 1, then 2, then 4, then 8 small explosions spreading out from {@code at}. */
    static void forkBomb(ServerPlayer owner, Vec3 at) {
        forkStage(owner, List.of(at), 0);
    }

    private static void forkStage(ServerPlayer owner, List<Vec3> points, int stage) {
        if (!owner.isAlive()) return;
        ServerLevel level = owner.serverLevel();
        List<Vec3> next = new ArrayList<>();
        for (Vec3 c : points) {
            level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, 0, 0, 0, 0);
            KitFx.particles(level, KitFx.TEAL, c, 6, 0.4, 0.05);
            for (LivingEntity e : enemiesNear(owner, c, SpellTuning.FORK_BOMB_RADIUS)) {
                hit(owner, e, SpellModule.BOOK_OF_FORK_BOMB.getId(), DamageEvent.Kind.AREA, SpellTuning.FORK_BOMB_DAMAGE,
                        owner, e.position().subtract(c).normalize().scale(0.2).add(0, 0.15, 0), false, 0);
            }
            for (int i = 0; i < 2; i++) {
                double a = owner.getRandom().nextDouble() * Math.PI * 2;
                Vec3 off = new Vec3(Math.cos(a), 0, Math.sin(a)).scale(SpellTuning.FORK_BOMB_SPREAD * (stage + 1) * 0.6);
                next.add(c.add(off));
            }
        }
        KitFx.sound(level, points.get(0), SoundEvents.GENERIC_EXPLODE.value(), 0.5f, 1.6f + stage * 0.1f);
        if (stage + 1 < SpellTuning.FORK_BOMB_STAGES) {
            DelayedHits.later(SpellTuning.FORK_BOMB_STAGE_DELAY, () -> forkStage(owner, next, stage + 1));
        }
    }

    /** A wall of fire across the player's view, a few blocks ahead. Blocks orange shots, burns walkers. */
    static void firewall(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 fwd = KitTargeting.horizontalLook(p);
        Vec3 side = new Vec3(-fwd.z, 0, fwd.x);
        Vec3 mid = p.position().add(fwd.scale(SpellTuning.FIREWALL_DISTANCE));
        double half = SpellTuning.FIREWALL_WIDTH / 2.0;
        Vec3 a = mid.add(side.scale(-half));
        Vec3 b = mid.add(side.scale(half));
        AABB box = new AABB(a, b).inflate(0.8, 0, 0.8).expandTowards(0, 2.5, 0);
        KitFx.sound(p, SoundEvents.BLAZE_SHOOT, 1.0f, 0.7f);
        DelayedHits.repeat(1, SpellTuning.FIREWALL_TICKS, i -> {
            if (!p.isAlive() || p.level() != level) return false;
            if (i % 3 == 0) {
                for (int k = 0; k <= SpellTuning.FIREWALL_WIDTH; k++) {
                    Vec3 q = a.add(b.subtract(a).scale(k / (double) SpellTuning.FIREWALL_WIDTH));
                    level.sendParticles(ParticleTypes.FLAME, q.x, q.y + 0.3, q.z, 2, 0.15, 0.6, 0.15, 0.01);
                }
            }
            for (Entity e : level.getEntities((Entity) null, box, e -> e instanceof KcEnemyProjectile proj && proj.color() == ProjectileColor.ORANGE)) {
                level.sendParticles(ParticleTypes.SMOKE, e.getX(), e.getY(), e.getZ(), 3, 0.05, 0.05, 0.05, 0.02);
                e.discard();
            }
            if (i % SpellTuning.FIREWALL_DAMAGE_EVERY == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> KitTargeting.isValidTarget(p, e))) {
                    hit(p, e, SpellModule.BOOK_OF_FIREWALL.getId(), DamageEvent.Kind.AREA, SpellTuning.FIREWALL_DAMAGE, p, Vec3.ZERO, false, 0);
                }
            }
            return true;
        });
    }

    // --- scrolls --------------------------------------------------------------------------------

    /** Our blank (COMBAT §2.6): every enemy projectile in range is deleted, nearby enemies pushed back. */
    public static int interrupt(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        List<Entity> shots = enemyProjectiles(level, p.position(), SpellTuning.INTERRUPT_RANGE);
        for (Entity e : shots) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY(), e.getZ(), 3, 0.05, 0.05, 0.05, 0.05);
            e.discard();
        }
        push(p, SpellTuning.INTERRUPT_PUSH_RANGE, 0.9);
        fx(level, Shape.RING, School.LIGHT, p, p.position().add(0, 0.15, 0), Vec3.ZERO, 14, 0);
        KitFx.sound(p, SoundEvents.BEACON_DEACTIVATE, 1.0f, 1.6f);
        return shots.size();
    }

    static void pulse(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        for (Entity e : enemyProjectiles(level, p.position(), SpellTuning.PULSE_RANGE)) {
            if (e instanceof KcEnemyProjectile proj && proj.color() == ProjectileColor.ORANGE) e.discard();
        }
        push(p, SpellTuning.PULSE_RANGE, 1.2);
        fx(level, Shape.RING, School.LIGHT, p, p.position().add(0, 0.15, 0), Vec3.ZERO, SpellTuning.PULSE_RANGE, 0);
        KitFx.sound(p, SoundEvents.WIND_CHARGE_BURST.value(), 1.0f, 1.0f);
    }

    private static void push(ServerPlayer p, double range, double strength) {
        Push.blast(p.serverLevel(), p.position().add(0, 0.9, 0), range, LooseHits.PULSE, p);
        for (LivingEntity e : enemiesNear(p, p.position(), range)) {
            Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1);
            Vec3 dir = away.lengthSqr() > 1e-4 ? away.normalize() : new Vec3(1, 0, 0);
            e.push(dir.x * strength, 0.35, dir.z * strength);
            e.hurtMarked = true;
        }
    }

    /** @return false if there was no room to blink into */
    static boolean blink(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(SpellTuning.BLINK_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 end = hit.getType() == HitResult.Type.MISS ? eye.add(look.scale(SpellTuning.BLINK_RANGE)) : SableBridge.toWorld(level, hit.getLocation()).subtract(look.scale(0.6));
        // Step back toward the player until the body fits.
        for (int i = 0; i < 16; i++) {
            Vec3 feet = end.subtract(0, p.getEyeHeight(), 0);
            AABB body = p.getBoundingBox().move(feet.subtract(p.position()));
            if (level.noCollision(p, body)) {
                Vec3 from = p.position();
                p.teleportTo(feet.x, feet.y, feet.z);
                p.resetFallDistance();
                fx(level, Shape.STREAK, School.LIGHT, p, from.add(0, 1, 0), feet.add(0, 1, 0), 1, 0);
                KitFx.sound(level, feet, SoundEvents.ENDERMAN_TELEPORT, 0.7f, 1.6f);
                return true;
            }
            end = end.subtract(look.scale(0.5));
            if (end.distanceTo(eye) < 1) break;
        }
        return false;
    }

    static void snapshot(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 pos = p.position();
        float yaw = p.getYRot(), pitch = p.getXRot();
        float hp = p.getHealth();
        KitFx.sound(p, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.0f, 1.4f);
        DelayedHits.repeat(4, SpellTuning.SNAPSHOT_DELAY / 4, i -> {
            if (!p.isAlive() || p.level() != level) return false;
            KitFx.particles(level, KitFx.TEAL_SMALL, pos.add(0, 1, 0), 3, 0.25, 0.01);
            if (i < SpellTuning.SNAPSHOT_DELAY / 4 - 1) return true;
            KitFx.particles(level, KitFx.TEAL_BIG, p.position().add(0, 1, 0), 12, 0.3, 0.05);
            p.teleportTo(level, pos.x, pos.y, pos.z, yaw, pitch);
            p.resetFallDistance();
            p.setHealth(Math.min(hp, p.getMaxHealth()));
            KitFx.sound(level, pos, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 0.8f);
            return false;
        });
    }
}
