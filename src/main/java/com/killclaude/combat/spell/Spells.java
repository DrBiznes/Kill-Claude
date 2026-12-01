package com.killclaude.combat.spell;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemyProjectile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
 * What every spell does (docs/m1b/arsenal.md §5). Items decide when; this decides what. All hits go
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

    private static void line(ServerLevel level, Vec3 a, Vec3 b) {
        Vec3 d = b.subtract(a);
        int n = Math.max(2, (int) (d.length() * 3));
        for (int i = 0; i <= n; i++) {
            Vec3 p = a.add(d.scale(i / (double) n));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    // --- bolts ----------------------------------------------------------------------------------

    static void boltHit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {
        ServerLevel level = owner.serverLevel();
        Vec3 push = bolt.getDeltaMovement().normalize().scale(0.15).add(0, 0.05, 0);
        switch (bolt.kind()) {
            case SPARK -> {
                hit(owner, target, SpellModule.SPARK_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.SPARK_DAMAGE, bolt, push, true, 1);
                if (owner.getRandom().nextDouble() < SpellTuning.SPARK_CHAIN_CHANCE) {
                    enemiesNear(owner, center(target), SpellTuning.SPARK_CHAIN_RANGE).stream()
                            .filter(e -> e != target)
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(target)))
                            .ifPresent(next -> {
                                line(level, center(target), center(next));
                                hit(owner, next, SpellModule.SPARK_WAND.getId(), DamageEvent.Kind.AREA, SpellTuning.SPARK_CHAIN_DAMAGE,
                                        bolt, Vec3.ZERO, false, 0);
                            });
                }
            }
            case EMBER -> {
                hit(owner, target, SpellModule.EMBER_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.EMBER_DAMAGE, bolt, push, true, 2);
                emberSplash(owner, bolt, center(target), target);
                burn(owner, target);
            }
            case FROST -> {
                hit(owner, target, SpellModule.FROST_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.FROST_DAMAGE, bolt, push, true, 1);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SpellTuning.FROST_SLOW_TICKS, 1, false, true));
                level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + 1, target.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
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
            default -> owner.serverLevel().sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 3, 0.05, 0.05, 0.05, 0.01);
        }
    }

    private static void emberSplash(ServerPlayer owner, Entity bolt, Vec3 at, LivingEntity except) {
        ServerLevel level = owner.serverLevel();
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 14, 0.5, 0.3, 0.5, 0.03);
        KitFx.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.6f, 1.3f);
        for (LivingEntity e : enemiesNear(owner, at, SpellTuning.EMBER_SPLASH_RADIUS)) {
            if (e == except) continue;
            hit(owner, e, SpellModule.EMBER_WAND.getId(), DamageEvent.Kind.AREA, SpellTuning.EMBER_SPLASH, bolt, Vec3.ZERO, false, 0);
        }
    }

    /** Ignite stand-in: a few small ticks of pipeline damage, and vanilla flames for the look. */
    private static void burn(ServerPlayer owner, LivingEntity target) {
        target.igniteForTicks(SpellTuning.EMBER_BURN_TICKS * 20);
        DelayedHits.repeat(20, SpellTuning.EMBER_BURN_TICKS, i -> {
            if (!target.isAlive() || !owner.isAlive() || target.level() != owner.level()) return false;
            hit(owner, target, SpellModule.EMBER_WAND.getId(), DamageEvent.Kind.STATUS, SpellTuning.EMBER_BURN_DAMAGE, owner, Vec3.ZERO, false, 0);
            return true;
        });
    }

    // --- wands ----------------------------------------------------------------------------------

    static void spark(ServerPlayer p) {
        SpellBoltEntity.fire(p, SpellBoltEntity.Kind.SPARK, p.getLookAngle(), SpellTuning.BOLT_SPEED, SpellTuning.BOLT_LIFE);
        KitFx.sound(p, SoundEvents.AMETHYST_BLOCK_HIT, 0.8f, 1.8f);
    }

    static void ember(ServerPlayer p) {
        SpellBoltEntity.fire(p, SpellBoltEntity.Kind.EMBER, p.getLookAngle(), SpellTuning.BOLT_SPEED * 0.9, SpellTuning.BOLT_LIFE);
        KitFx.sound(p, SoundEvents.BLAZE_SHOOT, 0.6f, 1.4f);
    }

    static void frost(ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        int n = SpellTuning.FROST_SHARDS;
        for (int i = 0; i < n; i++) {
            double yaw = Math.toRadians(-SpellTuning.FROST_SPREAD_DEGREES / 2 + SpellTuning.FROST_SPREAD_DEGREES * i / (n - 1));
            Vec3 dir = look.yRot((float) yaw);
            SpellBoltEntity.fire(p, SpellBoltEntity.Kind.FROST, dir, SpellTuning.BOLT_SPEED * 1.2, SpellTuning.FROST_LIFE);
        }
        KitFx.sound(p, SoundEvents.GLASS_BREAK, 0.6f, 1.8f);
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
        Vec3 hand = eye.add(look.scale(0.6)).subtract(0, 0.3, 0);
        for (LivingEntity e : targets) {
            line(level, hand, center(e));
            hit(p, e, SpellModule.STATIC_WAND.getId(), DamageEvent.Kind.RANGED, SpellTuning.STATIC_DAMAGE, p, Vec3.ZERO, true, 0);
        }
        if (!targets.isEmpty()) KitFx.sound(p, SoundEvents.BEE_LOOP_AGGRESSIVE, 0.25f, 2.0f);
    }

    // --- books ----------------------------------------------------------------------------------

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
        KitFx.particles(level, KitFx.TEAL_BIG, p.position().add(0, 1, 0), 40, 2.0, 0.3);
        KitFx.sound(p, SoundEvents.BEACON_DEACTIVATE, 1.0f, 1.6f);
        return shots.size();
    }

    static void pulse(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        for (Entity e : enemyProjectiles(level, p.position(), SpellTuning.PULSE_RANGE)) {
            if (e instanceof KcEnemyProjectile proj && proj.color() == ProjectileColor.ORANGE) e.discard();
        }
        push(p, SpellTuning.PULSE_RANGE, 1.2);
        for (int i = 0; i < 24; i++) {
            double a = i / 24.0 * Math.PI * 2;
            KitFx.particles(level, KitFx.TEAL, p.position().add(Math.cos(a) * 2, 0.3, Math.sin(a) * 2), 1, 0, 0);
        }
        KitFx.sound(p, SoundEvents.WIND_CHARGE_BURST.value(), 1.0f, 1.0f);
    }

    private static void push(ServerPlayer p, double range, double strength) {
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
        Vec3 end = hit.getType() == HitResult.Type.MISS ? eye.add(look.scale(SpellTuning.BLINK_RANGE)) : hit.getLocation().subtract(look.scale(0.6));
        // Step back toward the player until the body fits.
        for (int i = 0; i < 16; i++) {
            Vec3 feet = end.subtract(0, p.getEyeHeight(), 0);
            AABB body = p.getBoundingBox().move(feet.subtract(p.position()));
            if (level.noCollision(p, body)) {
                Vec3 from = p.position();
                KitFx.particles(level, KitFx.TEAL_BIG, from.add(0, 1, 0), 12, 0.3, 0.05);
                p.teleportTo(feet.x, feet.y, feet.z);
                p.resetFallDistance();
                KitFx.particles(level, KitFx.TEAL_BIG, feet.add(0, 1, 0), 12, 0.3, 0.05);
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
