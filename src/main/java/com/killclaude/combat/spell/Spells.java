package com.killclaude.combat.spell;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.Luck;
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
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).map(e -> KitTargeting.aimPoint(p, e)).orElse(end);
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
        Vec3 at = bolt.position();
        switch (bolt.kind()) {
            case SPARK -> {
                fx(level, Shape.HIT, School.SHOCK, owner, at, bolt.getDeltaMovement().normalize(), 0.6, 0);
                KitFx.sound(level, bolt.position(), SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.5f, 1.8f);
                hit(owner, target, SpellModule.SPARK_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.SPARK_DAMAGE, bolt, push, true, 1);
                if (Luck.roll(owner, SpellTuning.SPARK_CHAIN_CHANCE)) {
                    enemiesNear(owner, center(target), SpellTuning.SPARK_CHAIN_RANGE).stream()
                            .filter(e -> e != target)
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(target)))
                            .ifPresent(next -> {
                                fx(level, Shape.ARC, School.SHOCK, null, center(target), center(next), 0.6, 6);
                                hit(owner, next, SpellModule.SPARK_WAND.getId(), DamageEvent.Kind.AREA, SpellTuning.SPARK_CHAIN_DAMAGE,
                                        bolt, Vec3.ZERO, false, 0);
                            });
                }
            }
            case EMBER -> {
                hit(owner, target, SpellModule.EMBER_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.EMBER_DAMAGE, bolt, push, true, 2);
                emberSplash(owner, bolt, center(target), target);
                burn(owner, target, SpellModule.EMBER_WAND.getId());
            }
            case FROST -> {
                hit(owner, target, SpellModule.FROST_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.FROST_DAMAGE, bolt, push, true, 1);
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
            case ROCK -> {
                hit(owner, target, SpellModule.HEAVY_LOAD.getId(), DamageEvent.Kind.RANGED, SpellTuning.ROCK_DAMAGE, bolt, push.scale(3), true, 3);
                rockBreaks(level, at, bolt.getDeltaMovement());
            }
            case NIGHT -> {
                hit(owner, target, SpellModule.DARK_MODE.getId(), DamageEvent.Kind.RANGED, SpellTuning.NIGHT_DAMAGE, bolt, push, true, 1);
                fx(level, Shape.HIT, School.NIGHT, owner, at, bolt.getDeltaMovement().normalize(), 0.7, 0);
                KitFx.sound(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.6f, 0.6f);
            }
            case MOON -> {}
            case FLOAT -> {
                // Light ones are thrown into the air, where the next ball finds them helpless.
                Vec3 toss = heavy(target) ? push : new Vec3(push.x, SpellTuning.FLOAT_TOSS, push.z);
                hit(owner, target, SpellModule.FLOATING_POINT.getId(), DamageEvent.Kind.RANGED, SpellTuning.FLOAT_DAMAGE, bolt, toss, true, 2);
                target.fallDistance = 0;
                fx(level, Shape.HIT, School.VOID, owner, at, bolt.getDeltaMovement().normalize(), 0.9, 0);
                KitFx.sound(level, at, SoundEvents.SHULKER_BULLET_HIT, 0.8f, 0.7f);
            }
            case DISC, BIG_DISC -> {
                hit(owner, target, SpellModule.CALLBACK.getId(), DamageEvent.Kind.RANGED, bolt.kind() == SpellBoltEntity.Kind.DISC ? SpellTuning.DISC_DAMAGE : SpellTuning.PROMISE_DAMAGE, bolt, push, true, 1);
                fx(level, Shape.HIT, School.LIGHT, owner, center(target), bolt.getDeltaMovement().normalize(), 0.6, 0);
                KitFx.sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.6f);
            }
            case BUBBLE -> bubblePops(owner, center(target));
            case BIG_BUBBLE -> {}
            case ARROW, GREAT_ARROW -> {
                boolean great = bolt.kind() == SpellBoltEntity.Kind.GREAT_ARROW;
                hit(owner, target, SpellModule.EXTENDED_THINKING.getId(), DamageEvent.Kind.RANGED, bolt.power(), bolt, push.scale(great ? 3 : 1), true, great ? 4 : 1);
                fx(level, Shape.HIT, School.LIGHT, owner, center(target), bolt.getDeltaMovement().normalize(), great ? 1.3 : 0.6, 0);
                KitFx.sound(level, at, SoundEvents.TRIDENT_HIT, great ? 1.0f : 0.5f, great ? 0.8f : 1.5f);
            }
            case GUST -> {
                Vec3 shove = bolt.getDeltaMovement().normalize().scale(heavy(target) ? 0.1 : SpellTuning.GUST_PUSH).add(0, 0.15, 0);
                hit(owner, target, SpellModule.SPIN_LOCK.getId(), DamageEvent.Kind.RANGED, SpellTuning.GUST_DAMAGE, bolt, shove, true, 1);
                fx(level, Shape.HIT, School.FROST, owner, center(target), bolt.getDeltaMovement().normalize(), 0.7, 0);
            }
            case CRESCENT -> {
                hit(owner, target, SpellModule.CUTTING_EDGE.getId(), DamageEvent.Kind.RANGED, SpellTuning.CRESCENT_DAMAGE, bolt, push.scale(1.5), true, 2);
                fx(level, Shape.HIT, School.LIGHT, owner, center(target), bolt.getDeltaMovement().normalize(), 0.9, 0);
                KitFx.sound(level, at, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 1.5f);
            }
            case PROMPT -> {
                hit(owner, target, SpellModule.PROMPT_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.PROMPT_DAMAGE, bolt, push, true, 1);
                fx(level, Shape.HIT, School.LIGHT, owner, at, bolt.getDeltaMovement().normalize(), 0.6, 0);
                KitFx.sound(level, at, SoundEvents.NOTE_BLOCK_BIT.value(), 0.5f, 1.6f);
            }
            case STACK -> {
                fx(level, Shape.HIT, School.SHOCK, owner, at, bolt.getDeltaMovement().normalize(), 0.5, 0);
                KitFx.sound(level, at, SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.35f, 2.0f);
                if (target.isAlive()) Combat.api().damage(DamageEvent.of(owner, target, SpellModule.STACK_OVERFLOW.getId(), DamageEvent.Kind.RANGED, SpellTuning.STACK_DAMAGE)
                        .direct(bolt).knockback(push.scale(0.5)).hitStop(0).proc(SpellTuning.STACK_PROC, 0));
            }
        }
    }

    static void boltHitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {
        switch (bolt.kind()) {
            case EMBER -> emberSplash(owner, bolt, at, null);
            case FORK -> forkBomb(owner, at);
            case SPARK -> fx(owner.serverLevel(), Shape.HIT, School.SHOCK, owner, at, bolt.getDeltaMovement().normalize(), 0.45, 0);
            case FROST -> fx(owner.serverLevel(), Shape.HIT, School.FROST, owner, at, bolt.getDeltaMovement().normalize(), 0.45, 0);
            case ROCK -> rockBreaks(owner.serverLevel(), at, bolt.getDeltaMovement());
            case NIGHT -> fx(owner.serverLevel(), Shape.HIT, School.NIGHT, owner, at, bolt.getDeltaMovement().normalize(), 0.5, 0);
            case MOON -> {}
            case FLOAT -> fx(owner.serverLevel(), Shape.HIT, School.VOID, owner, at, bolt.getDeltaMovement().normalize(), 0.6, 0);
            case DISC, BIG_DISC, ARROW -> fx(owner.serverLevel(), Shape.HIT, School.LIGHT, owner, at, bolt.getDeltaMovement().normalize(), 0.5, 0);
            case GREAT_ARROW -> fx(owner.serverLevel(), Shape.HIT, School.LIGHT, owner, at, bolt.getDeltaMovement().normalize(), 1.2, 0);
            case BUBBLE -> bubblePops(owner, at);
            case BIG_BUBBLE -> {}
            case GUST -> fx(owner.serverLevel(), Shape.HIT, School.FROST, owner, at, bolt.getDeltaMovement().normalize(), 0.6, 0);
            case CRESCENT -> {
                fx(owner.serverLevel(), Shape.HIT, School.LIGHT, owner, at, bolt.getDeltaMovement().normalize(), 1.1, 0);
                KitFx.sound(owner.serverLevel(), at, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.7f, 1.3f);
            }
            case PROMPT -> fx(owner.serverLevel(), Shape.HIT, School.LIGHT, owner, at, bolt.getDeltaMovement().normalize(), 0.45, 0);
            case STACK -> fx(owner.serverLevel(), Shape.HIT, School.SHOCK, owner, at, bolt.getDeltaMovement().normalize(), 0.35, 0);
            case ECHO -> fx(owner.serverLevel(), Shape.HIT, School.VOID, owner, at, bolt.getDeltaMovement().normalize(), 0.45, 0);
        }
    }

    private static void emberSplash(ServerPlayer owner, Entity bolt, Vec3 at, LivingEntity except) {
        ServerLevel level = owner.serverLevel();
        fx(level, Shape.BLAST, School.FIRE, owner, at, Vec3.ZERO, SpellTuning.EMBER_SPLASH_RADIUS, 0);
        KitFx.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.8f, 0.9f);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.35f, 1.7f);
        Push.blast(level, at, SpellTuning.EMBER_SPLASH_RADIUS, LooseHits.EMBER, owner);
        for (LivingEntity e : enemiesNear(owner, at, SpellTuning.EMBER_SPLASH_RADIUS)) {
            if (e == except) continue;
            hit(owner, e, SpellModule.EMBER_WAND.getId(), DamageEvent.Kind.AREA, SpellTuning.EMBER_SPLASH, bolt, Vec3.ZERO, false, 0);
        }
    }

    /** Ignite stand-in: a few small ticks of pipeline damage, and vanilla flames for the look. */
    private static void burn(ServerPlayer owner, LivingEntity target, ResourceLocation source) {
        target.igniteForTicks(SpellTuning.EMBER_BURN_TICKS * 20);
        DelayedHits.repeat(20, SpellTuning.EMBER_BURN_TICKS, i -> {
            if (!target.isAlive() || !owner.isAlive() || target.level() != owner.level()) return false;
            hit(owner, target, source, DamageEvent.Kind.STATUS, SpellTuning.EMBER_BURN_DAMAGE, owner, Vec3.ZERO, false, 0);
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

    /** Prompt Wand: one bolt, straight where you look. */
    static void prompt(ServerPlayer p) {
        SpellBoltEntity.fire(p, SpellBoltEntity.Kind.PROMPT, p.getLookAngle(), SpellTuning.PROMPT_SPEED, SpellTuning.WAND_BOLT_LIFE);
        fx(p.serverLevel(), Shape.HIT, School.LIGHT, p, HAND, p.getLookAngle(), 0.25, 0);
        KitFx.sound(p, SoundEvents.NOTE_BLOCK_BIT.value(), 0.5f, 1.2f);
    }

    /** Completion: after a breath, a lance along your look through everyone on it, as far as the first wall. */
    static void lance(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        fx(level, Shape.CAST, School.LIGHT, p, p.position(), Vec3.ZERO, 1.0, SpellTuning.LANCE_DELAY + 4);
        KitFx.sound(p, SoundEvents.BEACON_POWER_SELECT, 0.6f, 1.9f);
        DelayedHits.later(SpellTuning.LANCE_DELAY, () -> {
            if (gone(p, level)) return;
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), far = eye.add(look.scale(SpellTuning.LANCE_RANGE));
            BlockHitResult wall = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 end = wall.getType() == HitResult.Type.MISS ? far : SableBridge.toWorld(level, wall.getLocation());
            Vec3 from = eye.add(look.scale(0.8)).subtract(0, 0.2, 0);
            fx(level, Shape.STREAK, School.LIGHT, p, from, end, 1.0, 10);
            fx(level, Shape.ARC, School.LIGHT, null, from, end, 1.2, 8);
            fx(level, Shape.HIT, School.LIGHT, p, end, look, 1.2, 0);
            KitFx.sound(p, SoundEvents.TRIDENT_RIPTIDE_3.value(), 0.7f, 1.7f);
            if (wall.getType() != HitResult.Type.MISS) LooseHits.shot(level, wall, look, LooseHits.STRIKE, p);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(SpellTuning.LANCE_HALF_WIDTH + 1), e -> KitTargeting.isValidTarget(p, e))) {
                if (e.getBoundingBox().inflate(SpellTuning.LANCE_HALF_WIDTH).clip(eye, end).isEmpty()) continue;
                fx(level, Shape.HIT, School.LIGHT, p, center(e), look, 0.9, 0);
                areaHit(p, e, SpellModule.PROMPT_WAND.getId(), SpellTuning.LANCE_DAMAGE, look.scale(0.4).add(0, 0.15, 0), 3, 0.6);
            }
        });
    }

    /** When each caster last cast Stack Overflow, and how many sparks that was. */
    private static final Map<ServerPlayer, long[]> STACKS = new java.util.WeakHashMap<>();

    /** Stack Overflow: one spark, and one more for every cast that follows soon enough, up to five. */
    static void stack(ServerPlayer p) {
        long now = p.level().getGameTime();
        long[] row = STACKS.computeIfAbsent(p, who -> new long[2]);
        int n = now - row[0] > SpellTuning.STACK_GAP ? 1 : (int) Math.min(SpellTuning.STACK_MOST, row[1] + 1);
        row[0] = now;
        row[1] = n;
        Vec3 look = p.getLookAngle();
        for (int i = 0; i < n; i++) {
            double yaw = Math.toRadians(SpellTuning.STACK_FAN * (i - (n - 1) / 2.0));
            SpellBoltEntity.fire(p, SpellBoltEntity.Kind.STACK, look.yRot((float) yaw), SpellTuning.WAND_BOLT_SPEED, SpellTuning.WAND_BOLT_LIFE);
        }
        fx(p.serverLevel(), Shape.HIT, School.SHOCK, p, HAND, look, 0.2 + 0.06 * n, 0);
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_HIT, 0.8f, 1.2f + 0.18f * n);
        if (n == SpellTuning.STACK_MOST) KitFx.sound(p, SoundEvents.FIREWORK_ROCKET_BLAST_FAR, 0.35f, 1.9f);
    }

    /** Overflow: lightning on everyone near you that you could see, or where you aim if nobody is. */
    static void overflow(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        List<LivingEntity> near = enemiesNear(p, eye, SpellTuning.OVERFLOW_RADIUS).stream().filter(e -> clear(level, p, eye, center(e)))
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p))).limit(SpellTuning.OVERFLOW_MOST).toList();
        Vec3 lone = near.isEmpty() ? floorUnder(level, p, aim(p, SpellTuning.AIM_RANGE)) : null;
        fx(level, Shape.CAST, School.SHOCK, p, p.position(), Vec3.ZERO, 1.6, SpellTuning.OVERFLOW_DELAY + 5);
        KitFx.sound(p, SoundEvents.EVOKER_PREPARE_ATTACK, 0.8f, 1.6f);
        if (lone != null) fx(level, Shape.MARK, School.SHOCK, p, lone, Vec3.ZERO, SpellTuning.OVERFLOW_LONE_RADIUS, SpellTuning.OVERFLOW_DELAY);
        for (LivingEntity e : near) fx(level, Shape.MARK, School.SHOCK, p, floorUnder(level, p, e.position()), Vec3.ZERO, 1.2, SpellTuning.OVERFLOW_DELAY);
        DelayedHits.later(SpellTuning.OVERFLOW_DELAY, () -> {
            if (gone(p, level)) return;
            ResourceLocation source = SpellModule.STACK_OVERFLOW.getId();
            if (lone != null) {
                overflowBolt(p, level, lone);
                for (LivingEntity e : enemiesNear(p, lone.add(0, 1, 0), SpellTuning.OVERFLOW_LONE_RADIUS)) areaHit(p, e, source, SpellTuning.OVERFLOW_DAMAGE, away(lone, e, 0.35, 0.35), 4, 0.6);
                return;
            }
            for (LivingEntity e : near) {
                if (!e.isAlive()) continue;
                overflowBolt(p, level, e.position());
                areaHit(p, e, source, SpellTuning.OVERFLOW_DAMAGE, new Vec3(0, 0.3, 0), 4, 0.6);
            }
        });
    }

    private static void overflowBolt(ServerPlayer p, ServerLevel level, Vec3 floor) {
        fx(level, Shape.STRIKE, School.SHOCK, p, above(level, p, floor, new Vec3(0, 28, 0)), floor, 1.6, 12);
        KitFx.sound(level, floor, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.2f, 1.4f);
        Push.blast(level, floor.add(0, 1, 0), 2, LooseHits.STRIKE, p);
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

    /** Heavy Load: a rock breaks out of the floor beside you, and flies to where you look. */
    static void rock(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(p), side = new Vec3(-ahead.z, 0, ahead.x).scale(p.getRandom().nextBoolean() ? 1 : -1);
        Vec3 floor = floorUnder(level, p, beside(p, p.position().add(0, 0.6, 0), side.scale(1.2 + 0.5 * p.getRandom().nextDouble()).add(ahead.scale(1.1))));
        SpellBoltEntity.wait(p, SpellBoltEntity.Kind.ROCK, floor.add(0, 0.2, 0), SpellTuning.ROCK_RISES, SpellTuning.ROCK_SPEED, SpellTuning.WAND_BOLT_LIFE);
        dig(level, floor, 14);
        KitFx.sound(p, SoundEvents.DEEPSLATE_BREAK, 0.9f, 0.8f);
    }

    /** Dark Mode: splinters gather over your shoulders and go one after the other. */
    static void night(ServerPlayer p) {
        Vec3 ahead = KitTargeting.horizontalLook(p), side = new Vec3(-ahead.z, 0, ahead.x);
        for (int i = 0; i < SpellTuning.NIGHT_SPLINTERS; i++) {
            double across = i - (SpellTuning.NIGHT_SPLINTERS - 1) / 2.0;
            Vec3 start = beside(p, p.getEyePosition(), side.scale(across * 1.1).add(ahead.scale(0.6)).add(0, 0.75 - Math.abs(across) * 0.35, 0));
            SpellBoltEntity.wait(p, SpellBoltEntity.Kind.NIGHT, start, 3 + 2 * i, SpellTuning.NIGHT_SPEED, SpellTuning.WAND_BOLT_LIFE);
        }
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8f, 0.5f);
        KitFx.sound(p, SoundEvents.PHANTOM_FLAP, 0.4f, 1.5f);
    }

    /** That far off, or as far as there is room. */
    private static Vec3 beside(ServerPlayer p, Vec3 from, Vec3 off) {
        BlockHitResult wall = p.serverLevel().clip(new ClipContext(from, from.add(off), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return wall.getType() == HitResult.Type.MISS ? from.add(off) : from.add(off.scale(0.7 * SableBridge.toWorld(p.level(), wall.getLocation()).distanceTo(from) / off.length()));
    }

    private static void rockBreaks(ServerLevel level, Vec3 at, Vec3 way) {
        fx(level, Shape.HIT, School.EARTH, null, at, way.normalize(), 0.8, 0);
        KitFx.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), at, 12, 0.2, 0.15);
        KitFx.sound(level, at, SoundEvents.STONE_BREAK, 0.9f, 0.7f);
    }

    /** Crumbs of whatever the floor is there. */
    private static void dig(ServerLevel level, Vec3 floor, int count) {
        BlockState state = level.getBlockState(BlockPos.containing(floor.x, floor.y - 0.3, floor.z));
        if (!state.isAir()) KitFx.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, state), floor.add(0, 0.15, 0), count, 0.35, 0.15);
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
        fx(p.serverLevel(), Shape.CAST, School.FIRE, p, p.position(), Vec3.ZERO, 1.2, SpellTuning.METEOR_FALL);
        KitFx.sound(p, SoundEvents.EVOKER_PREPARE_ATTACK, 0.7f, 1.2f);
        meteor(p, floorUnder(p.serverLevel(), p, aim(p, SpellTuning.AIM_RANGE)), SpellModule.EMBER_WAND.getId(), SpellTuning.METEOR_RADIUS, SpellTuning.METEOR_DAMAGE, 1);
    }

    private static void meteor(ServerPlayer p, Vec3 floor, ResourceLocation source, double radius, double damage, float loud) {
        ServerLevel level = p.serverLevel();
        Vec3 back = KitTargeting.horizontalLook(p).scale(-SpellTuning.METEOR_HEIGHT * 0.45);
        Vec3 start = above(level, p, floor, back.add(0, SpellTuning.METEOR_HEIGHT, 0));
        fx(level, Shape.MARK, School.FIRE, p, floor, Vec3.ZERO, radius, SpellTuning.METEOR_FALL);
        fx(level, Shape.METEOR, School.FIRE, p, start, floor, radius * 0.32, SpellTuning.METEOR_FALL);
        KitFx.sound(level, floor, SoundEvents.GHAST_SHOOT, 1.5f * loud, 0.5f);
        DelayedHits.later(SpellTuning.METEOR_FALL, () -> {
            if (gone(p, level)) return;
            KitFx.sound(level, floor, SoundEvents.FIRECHARGE_USE, 1.5f * loud, 0.5f);
            KitFx.sound(level, floor, SoundEvents.GENERIC_EXPLODE.value(), 2.0f * loud, 0.7f);
            for (LivingEntity e : lands(p, floor, source, School.FIRE, radius, damage)) burn(p, e, source);
        });
    }

    /** Something heavy comes down: full damage in the middle and half at the edge. @return whom it hit */
    private static List<LivingEntity> lands(ServerPlayer p, Vec3 floor, ResourceLocation source, School school, double radius, double damage) {
        ServerLevel level = p.serverLevel();
        Vec3 middle = floor.add(0, 1, 0);
        fx(level, Shape.BLAST, school, p, floor.add(0, 0.6, 0), Vec3.ZERO, radius, 0);
        Push.blast(level, middle, radius, LooseHits.METEOR, p);
        List<LivingEntity> struck = new ArrayList<>();
        for (LivingEntity e : enemiesNear(p, middle, radius)) {
            if (!clear(level, p, middle, center(e))) continue;
            double share = 1 - 0.5 * Math.min(1, center(e).distanceTo(middle) / radius);
            areaHit(p, e, source, damage * share, away(floor, e, 0.6, 0.45), 4, 0.6);
            struck.add(e);
        }
        return struck;
    }

    /** Heavy Load's big one: a piece of the ground in front of you rises, and is thrown where you look by then. */
    static void heavyLoad(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 from = floorUnder(level, p, beside(p, p.position().add(0, 0.6, 0), KitTargeting.horizontalLook(p).scale(3)));
        Vec3 top = above(level, p, from, new Vec3(0, SpellTuning.LOAD_HEIGHT, 0));
        fx(level, Shape.CAST, School.EARTH, p, p.position(), Vec3.ZERO, 1.2, SpellTuning.LOAD_LIFT);
        fx(level, Shape.LIFT, School.EARTH, p, from, top, 1, SpellTuning.LOAD_LIFT);
        dig(level, from, 50);
        KitFx.sound(level, from, SoundEvents.DEEPSLATE_BREAK, 1.5f, 0.5f);
        KitFx.sound(level, from, SoundEvents.WARDEN_DIG, 0.8f, 1.4f);
        DelayedHits.later(SpellTuning.LOAD_LIFT, () -> {
            if (gone(p, level)) return;
            Vec3 floor = floorUnder(level, p, aim(p, SpellTuning.AIM_RANGE));
            fx(level, Shape.HURL, School.EARTH, p, top, floor, 1, SpellTuning.LOAD_FLY);
            fx(level, Shape.MARK, School.EARTH, p, floor, Vec3.ZERO, SpellTuning.LOAD_RADIUS, SpellTuning.LOAD_FLY);
            KitFx.sound(level, top, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1, 0.6f);
            DelayedHits.later(SpellTuning.LOAD_FLY, () -> {
                if (gone(p, level)) return;
                lands(p, floor, SpellModule.HEAVY_LOAD.getId(), School.EARTH, SpellTuning.LOAD_RADIUS, SpellTuning.LOAD_DAMAGE);
                dig(level, floor, 60);
                KitFx.sound(level, floor, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.5f, 0.6f);
                KitFx.sound(level, floor, SoundEvents.DEEPSLATE_BREAK, 2, 0.5f);
            });
        });
    }

    /** Dark Mode's big one: a cold, dark moon that drifts to where you look and bursts there ({@link SpellBoltEntity}). */
    static void moon(ServerPlayer p) {
        Vec3 look = p.getLookAngle(), from = beside(p, p.getEyePosition(), look.scale(2.2));
        int life = (int) Math.clamp(aim(p, SpellTuning.AIM_RANGE).distanceTo(from) / SpellTuning.MOON_SPEED, 6, SpellTuning.MOON_LIFE);
        fx(p.serverLevel(), Shape.CAST, School.NIGHT, p, p.position(), Vec3.ZERO, 1.3, 14);
        SpellBoltEntity moon = SpellBoltEntity.fire(p, SpellBoltEntity.Kind.MOON, look, SpellTuning.MOON_SPEED, life);
        moon.setPos(from);
        KitFx.sound(p, SoundEvents.WARDEN_SONIC_CHARGE, 1, 1.3f);
        KitFx.sound(p, SoundEvents.PLAYER_HURT_FREEZE, 0.8f, 0.5f);
    }

    /** What the moon does to those around it on its way. */
    static void moonPasses(ServerPlayer p, Vec3 at, int age) {
        ServerLevel level = p.serverLevel();
        for (Entity shot : enemyProjectiles(level, at, SpellTuning.MOON_REACH)) {
            fx(level, Shape.HIT, School.NIGHT, p, shot.position(), at.subtract(shot.position()).normalize(), 0.4, 0);
            shot.discard();
        }
        if (age % SpellTuning.MOON_EVERY != 0) return;
        for (LivingEntity e : enemiesNear(p, at, SpellTuning.MOON_REACH)) {
            if (!clear(level, p, at, center(e))) continue;
            areaHit(p, e, SpellModule.DARK_MODE.getId(), SpellTuning.MOON_DAMAGE, Vec3.ZERO, 1, 0.3);
            slow(e, 40);
            fx(level, Shape.HIT, School.NIGHT, p, center(e), new Vec3(0, 1, 0), 0.8, 0);
        }
        KitFx.sound(level, at, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8f, 0.5f);
    }

    static void moonBursts(ServerPlayer p, Vec3 at) {
        ServerLevel level = p.serverLevel();
        fx(level, Shape.BLAST, School.NIGHT, p, at, Vec3.ZERO, SpellTuning.MOON_BURST_RADIUS, 0);
        KitFx.sound(level, at, SoundEvents.GLASS_BREAK, 1.5f, 0.5f);
        KitFx.sound(level, at, SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 1.2f);
        Push.blast(level, at, SpellTuning.MOON_BURST_RADIUS, LooseHits.METEOR, p);
        for (LivingEntity e : enemiesNear(p, at, SpellTuning.MOON_BURST_RADIUS)) {
            if (!clear(level, p, at, center(e))) continue;
            areaHit(p, e, SpellModule.DARK_MODE.getId(), SpellTuning.MOON_BURST_DAMAGE, away(at, e, 0.5, 0.35), 4, 0.6);
            slow(e, 60);
        }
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

    // --- the wands of 2026-12-29: weight, fire and the sword ---------------------------------------

    /** Floating Point: a small, heavy ball. Whom it hits loses their footing. */
    static void weight(ServerPlayer p) {
        SpellBoltEntity.fire(p, SpellBoltEntity.Kind.FLOAT, p.getLookAngle(), SpellTuning.FLOAT_SPEED, SpellTuning.WAND_BOLT_LIFE);
        fx(p.serverLevel(), Shape.HIT, School.VOID, p, HAND, p.getLookAngle(), 0.3, 0);
        KitFx.sound(p, SoundEvents.SHULKER_SHOOT, 0.5f, 0.6f);
    }

    /** Everyone who stands over a circle on the floor, however high. */
    private static List<LivingEntity> over(ServerPlayer p, Vec3 floor, double radius, double tall) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(floor, floor).inflate(radius + 1, 0, radius + 1).expandTowards(0, tall, 0).expandTowards(0, -1.5, 0),
                e -> KitTargeting.isValidTarget(p, e))) {
            if (e.position().subtract(floor).horizontalDistance() <= radius + e.getBbWidth() / 2) out.add(e);
        }
        return out;
    }

    /**
     * Rounding Error: where you aim, nothing weighs anything. Enemies and loose things float up and hang there, and
     * then all of it is thrown at the floor. Bosses stay down, and are hurt all the same.
     */
    static void roundingError(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 floor = floorUnder(level, p, aim(p, SpellTuning.AIM_RANGE));
        Vec3 held = floor.add(0, SpellTuning.ROUND_HEIGHT, 0);
        double tall = SpellTuning.ROUND_HEIGHT + 4;
        ResourceLocation source = SpellModule.FLOATING_POINT.getId();
        fx(level, Shape.CAST, School.VOID, p, p.position(), Vec3.ZERO, 1.4, SpellTuning.ROUND_HOLD);
        fx(level, Shape.FLOAT, School.VOID, p, floor, Vec3.ZERO, SpellTuning.ROUND_RADIUS, SpellTuning.ROUND_HOLD);
        dig(level, floor, 40);
        KitFx.sound(level, floor, SoundEvents.WARDEN_SONIC_CHARGE, 1.2f, 0.6f);
        KitFx.sound(level, floor, SoundEvents.BEACON_ACTIVATE, 1.2f, 0.5f);
        DelayedHits.repeat(1, SpellTuning.ROUND_HOLD, i -> {
            if (gone(p, level)) return false;
            LooseHits.pull(level, held, SpellTuning.ROUND_RADIUS, LooseHits.BLACK_HOLE, p);
            List<LivingEntity> caught = over(p, floor, SpellTuning.ROUND_RADIUS, tall);
            if (i < SpellTuning.ROUND_HOLD - 1) {
                for (LivingEntity e : caught) {
                    if (heavy(e)) {
                        slow(e, 10);
                        continue;
                    }
                    // Up to where they hang, and a little toward the middle, turning.
                    Vec3 in = floor.subtract(e.position()).multiply(1, 0, 1);
                    Vec3 round = new Vec3(-in.z, 0, in.x).scale(0.03).add(in.scale(0.02));
                    e.setDeltaMovement(round.x, Mth.clamp((held.y - 0.5 * e.getBbHeight() - e.getY()) * 0.3, -0.15, 0.5), round.z);
                    e.fallDistance = 0;
                    e.hurtMarked = true;
                }
                if (i % 8 == 4) KitFx.sound(level, held, SoundEvents.BEACON_AMBIENT, 1.2f, 0.5f + 0.02f * i);
                return true;
            }
            fx(level, Shape.BLAST, School.VOID, p, floor.add(0, 0.6, 0), Vec3.ZERO, SpellTuning.ROUND_RADIUS, 0);
            fx(level, Shape.RING, School.VOID, p, floor.add(0, 0.1, 0), Vec3.ZERO, SpellTuning.ROUND_RADIUS * 1.4, 0);
            dig(level, floor, 60);
            KitFx.sound(level, floor, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.8f, 0.5f);
            KitFx.sound(level, floor, SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 0.7f);
            Push.blast(level, floor.add(0, 1, 0), SpellTuning.ROUND_RADIUS, LooseHits.METEOR, p);
            for (LivingEntity e : caught) {
                e.fallDistance = 0;
                areaHit(p, e, source, SpellTuning.ROUND_DAMAGE, new Vec3(0, heavy(e) ? 0 : -1.4, 0), 5, 0.6);
            }
            return false;
        });
    }

    /** Overclock: one puff of a stream of fire. Everyone in it is hurt, however many. */
    static void breath(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        fx(level, Shape.BREATH, School.FIRE, p, eye, look, SpellTuning.BREATH_RANGE, SpellTuning.BREATH_COOLDOWN + 1);
        long now = level.getGameTime();
        if (now % 8 < SpellTuning.BREATH_COOLDOWN) KitFx.sound(p, SoundEvents.BLAZE_SHOOT, 0.35f, 0.6f + p.getRandom().nextFloat() * 0.2f);
        if (now % 16 < SpellTuning.BREATH_COOLDOWN) KitFx.sound(p, SoundEvents.FIRE_AMBIENT, 1.2f, 0.8f);
        double half = SpellTuning.BREATH_RANGE / 2;
        for (LivingEntity e : enemiesNear(p, eye.add(look.scale(half)), half + 2)) {
            Vec3 to = center(e).subtract(eye);
            double along = to.dot(look), beside = to.subtract(look.scale(along)).length(), body = e.getBbWidth() / 2;
            if (along < -0.5 || along > SpellTuning.BREATH_RANGE + body) continue;
            if (beside > SpellTuning.BREATH_NARROW + Math.max(0, along) * SpellTuning.BREATH_WIDENS + body) continue;
            if (!clear(level, p, eye, center(e))) continue;
            if (!e.isAlive()) continue;
            Combat.api().damage(DamageEvent.of(p, e, SpellModule.OVERCLOCK.getId(), DamageEvent.Kind.RANGED, SpellTuning.BREATH_DAMAGE)
                    .direct(p).knockback(look.scale(0.04)).hitStop(0).proc(SpellTuning.BREATH_PROC, 0));
            e.igniteForTicks(30);
        }
    }

    /** Where the pillars of one ring of Thermal Runaway stand. The client works out the same places. */
    public static int runawayPillars(int ring) {
        return 6 + 4 * ring;
    }

    /**
     * Thermal Runaway: fire breaks out of the floor in rings round you, each further out than the last. You stand in
     * the eye of it. Everyone is hit once, by the ring that reaches them.
     */
    static void runaway(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = floorUnder(level, p, p.position().add(0, 0.5, 0));
        double reach = SpellTuning.RUNAWAY_STEP * (SpellTuning.RUNAWAY_RINGS + 0.5);
        ResourceLocation source = SpellModule.OVERCLOCK.getId();
        fx(level, Shape.CAST, School.FIRE, p, p.position(), Vec3.ZERO, 1.5, SpellTuning.RUNAWAY_WINDUP + SpellTuning.RUNAWAY_RINGS * SpellTuning.RUNAWAY_EVERY);
        fx(level, Shape.MARK, School.FIRE, p, c, Vec3.ZERO, reach, SpellTuning.RUNAWAY_WINDUP + SpellTuning.RUNAWAY_EVERY);
        KitFx.sound(p, SoundEvents.EVOKER_PREPARE_ATTACK, 0.8f, 0.9f);
        KitFx.sound(p, SoundEvents.BLAZE_AMBIENT, 0.8f, 0.6f);
        Set<LivingEntity> burnt = new HashSet<>();
        DelayedHits.later(Math.max(1, SpellTuning.RUNAWAY_WINDUP - SpellTuning.RUNAWAY_EVERY), () -> DelayedHits.repeat(SpellTuning.RUNAWAY_EVERY, SpellTuning.RUNAWAY_RINGS, i -> {
            if (gone(p, level)) return false;
            double r = SpellTuning.RUNAWAY_STEP * (i + 1), halfStep = SpellTuning.RUNAWAY_STEP / 2;
            fx(level, Shape.PILLARS, School.FIRE, p, c, new Vec3(runawayPillars(i), i * 0.5, SpellTuning.RUNAWAY_HEIGHT), r, 16);
            KitFx.sound(level, c, SoundEvents.FIRECHARGE_USE, 1.5f, 0.5f + 0.1f * i);
            KitFx.sound(level, c, SoundEvents.GENERIC_EXPLODE.value(), 1.0f + 0.3f * i, 1.1f - 0.15f * i);
            Vec3 middle = c.add(0, 1.2, 0);
            Push.blast(level, middle, r + halfStep, LooseHits.STRIKE, p);
            for (LivingEntity e : over(p, c, r + halfStep, SpellTuning.RUNAWAY_HEIGHT)) {
                // The first ring also burns whoever stands right beside you.
                if (i > 0 && e.position().subtract(c).horizontalDistance() < r - halfStep - e.getBbWidth() / 2) continue;
                if (!clear(level, p, middle, center(e)) || !burnt.add(e)) continue;
                areaHit(p, e, source, SpellTuning.RUNAWAY_DAMAGE, away(c, e, 0.3, 0.55), 3, 0.6);
                burn(p, e, source);
            }
            return true;
        }));
    }

    /** Cutting Edge: a crescent of light as wide as a doorway, through everyone in its way ({@link SpellBoltEntity}). */
    static void crescent(ServerPlayer p) {
        SpellBoltEntity.fire(p, SpellBoltEntity.Kind.CRESCENT, p.getLookAngle(), SpellTuning.CRESCENT_SPEED, SpellTuning.CRESCENT_LIFE);
        fx(p.serverLevel(), Shape.HIT, School.LIGHT, p, HAND, p.getLookAngle(), 0.35, 0);
        KitFx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 1.3f);
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6f, 1.6f);
    }

    /**
     * Bleeding Edge: a sword of light, far too big, gathers over your shoulder and is swung from right to left at the
     * height of your chest. It cuts everyone it passes, once, and the shots it passes are gone.
     */
    static void greatsword(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        ResourceLocation source = SpellModule.CUTTING_EDGE.getId();
        fx(level, Shape.CAST, School.LIGHT, p, p.position(), Vec3.ZERO, 1.6, SpellTuning.SWORD_WINDUP + SpellTuning.SWORD_SWING);
        fx(level, Shape.SWEEP, School.LIGHT, p, p.position(), KitTargeting.horizontalLook(p), SpellTuning.SWORD_LENGTH, SpellTuning.SWORD_WINDUP + SpellTuning.SWORD_SWING);
        KitFx.sound(p, SoundEvents.BEACON_POWER_SELECT, 1.0f, 0.7f);
        KitFx.sound(p, SoundEvents.WARDEN_SONIC_CHARGE, 0.8f, 1.6f);
        DelayedHits.later(SpellTuning.SWORD_WINDUP, () -> {
            if (gone(p, level)) return;
            Vec3 dir = KitTargeting.horizontalLook(p), left = new Vec3(dir.z, 0, -dir.x);
            KitFx.sound(p, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.2f, 0.6f);
            KitFx.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1.5f, 0.5f);
            Set<LivingEntity> cut = new HashSet<>();
            DelayedHits.repeat(1, SpellTuning.SWORD_SWING, i -> {
                if (gone(p, level)) return false;
                Vec3 c = p.position().add(0, 1.0, 0);
                // It started on the right. Whoever stands this far round by now, it has passed.
                double half = SpellTuning.SWORD_ARC / 2, passed = half - SpellTuning.SWORD_ARC * (i + 1) / SpellTuning.SWORD_SWING;
                for (Entity shot : enemyProjectiles(level, c, SpellTuning.SWORD_LENGTH)) {
                    if (Math.abs(shot.getY() - c.y) > SpellTuning.SWORD_TALL || !swept(dir, shot.position().subtract(c), half, passed)) continue;
                    fx(level, Shape.HIT, School.LIGHT, p, shot.position(), left, 0.5, 0);
                    shot.discard();
                }
                for (LivingEntity e : enemiesNear(p, c, SpellTuning.SWORD_LENGTH)) {
                    Vec3 to = center(e).subtract(c);
                    if (Math.abs(to.y) > SpellTuning.SWORD_TALL + e.getBbHeight() / 2 || !swept(dir, to, half, passed)) continue;
                    if (!clear(level, p, c, center(e)) || !cut.add(e)) continue;
                    fx(level, Shape.HIT, School.LIGHT, p, center(e), left, 1.4, 0);
                    KitFx.sound(level, center(e), SoundEvents.TRIDENT_HIT, 1.0f, 0.6f);
                    areaHit(p, e, source, SpellTuning.SWORD_DAMAGE, left.scale(0.7).add(0, 0.3, 0), 5, 0.6);
                }
                if (i == SpellTuning.SWORD_SWING / 2) Push.blast(level, c.add(dir.scale(SpellTuning.SWORD_LENGTH / 2)), SpellTuning.SWORD_LENGTH / 2, LooseHits.METEOR, p);
                return true;
            });
        });
    }

    // --- rings, bubbles, arrows and wind -----------------------------------------------------------

    /** Callback: a ring of light that turns round after a while, or at a wall, and comes back to your hand ({@link SpellBoltEntity}). */
    static void disc(ServerPlayer p) {
        SpellBoltEntity.fire(p, SpellBoltEntity.Kind.DISC, p.getLookAngle(), SpellTuning.DISC_SPEED, SpellTuning.DISC_OUT * 4 + 20);
        fx(p.serverLevel(), Shape.HIT, School.LIGHT, p, HAND, p.getLookAngle(), 0.25, 0);
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6f, 1.8f);
    }

    /** Promise: three big rings in a fan. Each comes back. */
    static void promise(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        for (int i = -1; i <= 1; i++) {
            SpellBoltEntity.fire(p, SpellBoltEntity.Kind.BIG_DISC, look.yRot((float) Math.toRadians(i * SpellTuning.PROMISE_FAN)), SpellTuning.DISC_SPEED, SpellTuning.DISC_OUT * 4 + 20);
        }
        fx(p.serverLevel(), Shape.CAST, School.LIGHT, p, p.position(), Vec3.ZERO, 1.2, 10);
        KitFx.sound(p, SoundEvents.BEACON_POWER_SELECT, 0.7f, 1.7f);
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0f, 1.2f);
    }

    /** Bubble Sort: one slow bubble. */
    static void bubble(ServerPlayer p) {
        // Not all the same way: a stream of them spreads a little, as bubbles do.
        Vec3 way = p.getLookAngle().add((p.getRandom().nextDouble() - 0.5) * 0.08, (p.getRandom().nextDouble() - 0.5) * 0.08, (p.getRandom().nextDouble() - 0.5) * 0.08);
        SpellBoltEntity.fire(p, SpellBoltEntity.Kind.BUBBLE, way, SpellTuning.BUBBLE_SPEED, SpellTuning.BUBBLE_LIFE);
        KitFx.sound(p, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.9f, 0.8f + p.getRandom().nextFloat() * 0.6f);
    }

    /** A bubble bursts: everyone near is hurt, the one it touched no more than the others. */
    static void bubblePops(ServerPlayer owner, Vec3 at) {
        ServerLevel level = owner.serverLevel();
        fx(level, Shape.HIT, School.FROST, owner, at, new Vec3(0, -1, 0), 1.3, 0);
        fx(level, Shape.RING, School.FROST, owner, at, Vec3.ZERO, SpellTuning.BUBBLE_RADIUS * 0.7, 0);
        KitFx.sound(level, at, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.5f, 0.6f);
        KitFx.sound(level, at, SoundEvents.PLAYER_SPLASH, 0.4f, 1.6f);
        for (LivingEntity e : enemiesNear(owner, at, SpellTuning.BUBBLE_RADIUS)) {
            hit(owner, e, SpellModule.BUBBLE_SORT.getId(), DamageEvent.Kind.AREA, SpellTuning.BUBBLE_DAMAGE, owner, away(at, e, 0.15, 0.12), false, 0);
        }
    }

    /** Big O: a bubble as big as a room drifts to where you aimed, takes light enemies along, and bursts there. */
    static void bigO(ServerPlayer p) {
        Vec3 look = p.getLookAngle(), from = beside(p, p.getEyePosition(), look.scale(2.6));
        int life = (int) Math.clamp(aim(p, SpellTuning.AIM_RANGE).distanceTo(from) / SpellTuning.BIGO_SPEED, 6, SpellTuning.BIGO_LIFE);
        fx(p.serverLevel(), Shape.CAST, School.FROST, p, p.position(), Vec3.ZERO, 1.3, 14);
        SpellBoltEntity bubble = SpellBoltEntity.fire(p, SpellBoltEntity.Kind.BIG_BUBBLE, look, SpellTuning.BIGO_SPEED, life);
        bubble.setPos(from);
        KitFx.sound(p, SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 1.5f, 0.6f);
        KitFx.sound(p, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.6f, 0.6f);
    }

    /** Whoever the big bubble meets on its way is drawn inside and goes with it. */
    static void bubblePasses(ServerPlayer p, Vec3 at) {
        for (LivingEntity e : enemiesNear(p, at, SpellTuning.BIGO_REACH)) {
            if (heavy(e)) {
                slow(e, 20);
                continue;
            }
            Vec3 in = at.subtract(center(e));
            e.setDeltaMovement(in.scale(Math.min(1, 0.45 / Math.max(0.1, in.length()))).scale(Math.min(1, in.length())));
            e.fallDistance = 0;
            e.hurtMarked = true;
        }
    }

    static void bubbleBursts(ServerPlayer p, Vec3 at) {
        ServerLevel level = p.serverLevel();
        fx(level, Shape.BLAST, School.FROST, p, at, Vec3.ZERO, SpellTuning.BIGO_RADIUS, 0);
        fx(level, Shape.RING, School.FROST, p, floorUnder(level, p, at).add(0, 0.1, 0), Vec3.ZERO, SpellTuning.BIGO_RADIUS * 1.5, 0);
        KitFx.sound(level, at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.5f, 0.5f);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.0f, 1.5f);
        Push.blast(level, at, SpellTuning.BIGO_RADIUS, LooseHits.METEOR, p);
        for (LivingEntity e : enemiesNear(p, at, SpellTuning.BIGO_RADIUS)) {
            if (!clear(level, p, at, center(e))) continue;
            e.fallDistance = 0;
            areaHit(p, e, SpellModule.BUBBLE_SORT.getId(), SpellTuning.BIGO_DAMAGE, away(at, e, 0.9, 0.6), 4, 0.6);
        }
    }

    /** Extended Thinking, while the button is held: the arrow gathers, and a chime says when it is whole. */
    static void thinking(ServerPlayer p, int held) {
        if (held > SpellTuning.THINK_FULL + 1) return;
        float part = Math.min(1, held / (float) SpellTuning.THINK_FULL);
        if (held % 8 == 1) {
            fx(p.serverLevel(), Shape.CAST, School.LIGHT, p, p.position(), Vec3.ZERO, 0.6 + 0.9 * part, 9);
            KitFx.sound(p, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5f, 0.8f + part);
        }
        if (held == SpellTuning.THINK_FULL) {
            fx(p.serverLevel(), Shape.HIT, School.LIGHT, p, HAND, p.getLookAngle(), 0.7, 0);
            KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.8f);
        }
    }

    /** Extended Thinking, let go: the arrow does more the longer it was held, and a whole one goes through everyone. */
    static void loose(ServerPlayer p, int held) {
        double part = Math.min(1, held / (double) SpellTuning.THINK_FULL);
        arrow(p, p.getLookAngle(), part >= 1, Mth.lerp(part, SpellTuning.THINK_LEAST, SpellTuning.THINK_DAMAGE));
        KitFx.sound(p, SoundEvents.TRIDENT_THROW.value(), 0.6f + 0.6f * (float) part, 1.8f - 0.9f * (float) part);
        if (part >= 1) KitFx.sound(p, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.7f, 1.6f);
    }

    private static void arrow(ServerPlayer p, Vec3 way, boolean great, double damage) {
        SpellBoltEntity.fire(p, great ? SpellBoltEntity.Kind.GREAT_ARROW : SpellBoltEntity.Kind.ARROW, way, SpellTuning.THINK_SPEED, SpellTuning.WAND_BOLT_LIFE).power(damage);
        fx(p.serverLevel(), Shape.HIT, School.LIGHT, p, HAND, way, great ? 0.6 : 0.25, 0);
    }

    /** Conclusion: three whole arrows at once. */
    static void conclusion(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        for (int i = -1; i <= 1; i++) arrow(p, look.yRot((float) Math.toRadians(i * SpellTuning.CONCLUSION_FAN)), true, SpellTuning.CONCLUSION_DAMAGE);
        fx(p.serverLevel(), Shape.CAST, School.LIGHT, p, p.position(), Vec3.ZERO, 1.5, 10);
        KitFx.sound(p, SoundEvents.TRIDENT_RIPTIDE_2.value(), 0.9f, 1.3f);
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.2f);
    }

    /** Spin Lock: a blade of wind, wide and short-lived, that shoves ({@link SpellBoltEntity}). */
    static void gust(ServerPlayer p) {
        SpellBoltEntity.fire(p, SpellBoltEntity.Kind.GUST, p.getLookAngle(), SpellTuning.GUST_SPEED, SpellTuning.GUST_LIFE);
        KitFx.sound(p, SoundEvents.BREEZE_SHOOT, 0.6f, 1.3f + p.getRandom().nextFloat() * 0.3f);
    }

    /** One step of a whirlwind along the floor: up and down steps, and it stays where a wall or a drop is. The client walks it the same way. */
    public static Vec3 cycloneStep(net.minecraft.world.level.Level level, Vec3 at, Vec3 step) {
        Vec3 from = at.add(0, 1.2, 0), to = from.add(step);
        net.minecraft.world.phys.shapes.CollisionContext nobody = net.minecraft.world.phys.shapes.CollisionContext.empty();
        if (level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, nobody)).getType() != HitResult.Type.MISS) return at;
        BlockHitResult ground = level.clip(new ClipContext(to, to.subtract(0, 4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, nobody));
        return ground.getType() == HitResult.Type.MISS ? at : SableBridge.toWorld(level, ground.getLocation());
    }

    /**
     * Cyclone: a whirlwind starts in front of you, walks to what you aimed at and stays on it. Light enemies go round with it, off
     * the floor, and it throws them when it ends. Bosses are slowed and hurt.
     */
    static void cyclone(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 dir = KitTargeting.horizontalLook(p), step = dir.scale(SpellTuning.CYCLONE_SPEED);
        Vec3[] at = {floorUnder(level, p, beside(p, p.position().add(0, 0.6, 0), dir.scale(2.5)))};
        ResourceLocation source = SpellModule.SPIN_LOCK.getId();
        fx(level, Shape.CAST, School.FROST, p, p.position(), Vec3.ZERO, 1.4, 14);
        // It walks as far as what you aimed at, and stays on it.
        int walks = (int) Math.clamp(aim(p, SpellTuning.AIM_RANGE).subtract(at[0]).horizontalDistance() / SpellTuning.CYCLONE_SPEED, 0, SpellTuning.CYCLONE_TICKS);
        fx(level, Shape.TORNADO, School.FROST, p, at[0], new Vec3(step.x, walks, step.z), SpellTuning.CYCLONE_RADIUS, SpellTuning.CYCLONE_TICKS);
        KitFx.sound(level, at[0], SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.5f, 0.5f);
        DelayedHits.repeat(1, SpellTuning.CYCLONE_TICKS, i -> {
            if (gone(p, level)) return false;
            if (i < walks) at[0] = cycloneStep(level, at[0], step);
            Vec3 c = at[0];
            boolean last = i == SpellTuning.CYCLONE_TICKS - 1;
            LooseHits.pull(level, c.add(0, 2, 0), SpellTuning.CYCLONE_RADIUS, LooseHits.BLACK_HOLE, p);
            for (LivingEntity e : over(p, c, SpellTuning.CYCLONE_RADIUS, SpellTuning.CYCLONE_TALL)) {
                if (i % SpellTuning.CYCLONE_EVERY == 0) areaHit(p, e, source, SpellTuning.CYCLONE_DAMAGE, Vec3.ZERO, 0, 0.3);
                if (!e.isAlive()) continue;
                if (heavy(e)) {
                    slow(e, 10);
                    continue;
                }
                Vec3 in = c.subtract(e.position()).multiply(1, 0, 1);
                double far = in.length();
                Vec3 inward = far < 1e-3 ? Vec3.ZERO : in.scale(1 / far), round = new Vec3(-inward.z, 0, inward.x);
                e.fallDistance = 0;
                e.hurtMarked = true;
                if (last) {
                    e.setDeltaMovement(inward.scale(-0.9).add(round.scale(0.4)).add(0, 0.5, 0));
                    continue;
                }
                // Round and round, a little off the floor, held about half way out.
                double hold = (far - SpellTuning.CYCLONE_RADIUS * 0.45) * 0.15;
                e.setDeltaMovement(round.scale(0.4).add(inward.scale(hold)).add(i < walks ? step : Vec3.ZERO).add(0, Mth.clamp((c.y + 2.2 - e.getY()) * 0.25, -0.1, 0.4), 0));
            }
            if (i % 10 == 0) KitFx.sound(level, c, SoundEvents.BREEZE_IDLE_AIR, 1.5f, 0.6f);
            if (last) KitFx.sound(level, c, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.5f, 0.8f);
            return true;
        });
    }

    /** Whether the sword has passed something by now: {@code to} is where it is from the caster, positive angles are to the right. */
    private static boolean swept(Vec3 dir, Vec3 to, double half, double passed) {
        Vec3 flat = to.multiply(1, 0, 1);
        if (flat.lengthSqr() < 1.5 * 1.5) return true; // right beside you
        double angle = Math.toDegrees(Math.atan2(dir.x * flat.z - dir.z * flat.x, dir.dot(flat)));
        return angle <= half + 6 && angle >= passed - 6;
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
                KitTargeting.SpotHit spot = KitTargeting.spotOnTheWay(p, level, eye, end, SpellTuning.BEAM_HALF_WIDTH);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, search, e -> KitTargeting.isValidTarget(p, e))) {
                    AABB box = e.getBoundingBox().inflate(SpellTuning.BEAM_HALF_WIDTH);
                    if (box.contains(eye) || box.clip(eye, end).isPresent() || spot != null && spot.target() == e) {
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

    /** A wall of light across the player's view, a few blocks ahead. No enemy shot comes through, and whoever walks through is burned. */
    static void firewall(ServerPlayer p, ResourceLocation source, int width, int ticks, double damage) {
        ServerLevel level = p.serverLevel();
        Vec3 fwd = KitTargeting.horizontalLook(p), side = new Vec3(-fwd.z, 0, fwd.x);
        Vec3 mid = floorUnder(level, p, beside(p, p.position().add(0, 0.6, 0), fwd.scale(SpellTuning.FIREWALL_DISTANCE)));
        // Not into a wall at either end.
        Vec3 up = new Vec3(0, 0.6, 0), a = beside(p, mid.add(up), side.scale(-width / 2.0)).subtract(up), b = beside(p, mid.add(up), side.scale(width / 2.0)).subtract(up);
        double height = SpellTuning.FIREWALL_HEIGHT;
        fx(level, Shape.WALL, School.LIGHT, p, a, b, height, ticks);
        KitFx.sound(level, mid, SoundEvents.BEACON_ACTIVATE, 1.2f, 1.5f);
        KitFx.sound(level, mid, SoundEvents.BLAZE_SHOOT, 0.8f, 0.7f);
        AABB near = new AABB(a, b).inflate(4).expandTowards(0, height, 0);
        DelayedHits.repeat(1, ticks, i -> {
            if (gone(p, level)) return false;
            for (Entity shot : level.getEntities((Entity) null, near, e -> e instanceof KcEnemyProjectile && e.isAlive())) {
                if (!crosses(shot, a, b, fwd, height)) continue;
                fx(level, Shape.HIT, School.LIGHT, p, shot.position(), fwd.scale(-1), 0.5, 0);
                KitFx.sound(level, shot.position(), SoundEvents.FIRE_EXTINGUISH, 0.3f, 1.8f);
                shot.discard();
            }
            if (i % SpellTuning.FIREWALL_DAMAGE_EVERY == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, near, e -> KitTargeting.isValidTarget(p, e))) {
                    if (between(center(e), a, b, height) && Math.abs(center(e).subtract(a).dot(fwd)) < 0.5 + e.getBbWidth() / 2) areaHit(p, e, source, damage, Vec3.ZERO, 1, 0.3);
                }
            }
            if (i % 30 == 29) KitFx.sound(level, mid, SoundEvents.BEACON_AMBIENT, 0.8f, 1.8f);
            return true;
        });
        DelayedHits.later(ticks, () -> KitFx.sound(level, mid, SoundEvents.BEACON_DEACTIVATE, 0.8f, 1.6f));
    }

    /** Whether something is in the wall, or was on its other side a tick ago or will be in a tick. */
    private static boolean crosses(Entity shot, Vec3 a, Vec3 b, Vec3 across, double height) {
        Vec3 at = shot.position();
        double off = at.subtract(a).dot(across);
        double step = Math.abs(shot.getDeltaMovement().dot(across));
        return Math.abs(off) <= Math.max(0.5, step) && between(at, a, b, height);
    }

    /** Whether it is no further out than either end of the wall, and no higher. */
    private static boolean between(Vec3 at, Vec3 a, Vec3 b, double height) {
        Vec3 along = b.subtract(a);
        double part = at.subtract(a).multiply(1, 0, 1).dot(along) / along.lengthSqr(), y = at.y - Mth.lerp(Mth.clamp(part, 0, 1), a.y, b.y);
        return part >= 0 && part <= 1 && y > -0.5 && y < height + 0.3;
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

    /** Meteor Shower: rock after rock, each near where you look by then. */
    static void meteorShower(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        fx(level, Shape.CAST, School.FIRE, p, p.position(), Vec3.ZERO, 1.4, SpellTuning.SHOWER_ROCKS * SpellTuning.SHOWER_EVERY);
        KitFx.sound(p, SoundEvents.EVOKER_PREPARE_ATTACK, 1, 0.8f);
        DelayedHits.repeat(SpellTuning.SHOWER_EVERY, SpellTuning.SHOWER_ROCKS, i -> {
            if (gone(p, level)) return false;
            Vec3 aimed = aim(p, SpellTuning.AIM_RANGE);
            // The first is for what you look at; the others spread out evenly round it.
            double turn = i * 2.4, out = SpellTuning.SHOWER_SPREAD * Math.sqrt(i / (double) SpellTuning.SHOWER_ROCKS);
            Vec3 off = new Vec3(Math.cos(turn) * out, 0, Math.sin(turn) * out);
            Vec3 at = clear(level, p, aimed.add(0, 0.5, 0), aimed.add(off).add(0, 0.5, 0)) ? aimed.add(off) : aimed;
            meteor(p, floorUnder(level, p, at), SpellModule.SCROLL_OF_METEOR_SHOWER.getId(), SpellTuning.SHOWER_RADIUS, SpellTuning.SHOWER_DAMAGE, 0.6f);
            return true;
        });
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
}
