package com.killclaude.rooms.content.cold_storage;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.physics.GrabController;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsDamage;
import com.killclaude.physics.SableBridge;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * How things slide on Cold Storage's ice (docs/layers/cold_storage/README.md §1), wherever there is some: the lake and its curling sheet (§6).
 * <ul>
 *   <li>Clear ice ({@code ice}, {@code packed_ice}, {@code blue_ice} without a snow layer on top) is slippery;
 *       snow and other blocks have grip.</li>
 *   <li>Curling stones (loose bodies made of {@link IceTuning#STONE_BLOCK}) glide ~25 blocks on clear ice,
 *       deal {@link IceTuning#STONE_DAMAGE} to enemies, and launch them sliding; players take no sliding damage.</li>
 *   <li>Hard-hit, shoved, or killed enemies on clear ice glide on until hitting a board ({@link IceTuning#WALL_DAMAGE}),
 *       another enemy ({@link IceTuning#ENEMY_DAMAGE} to both, passing speed on), or snow.</li>
 * </ul>
 * Server thread only.
 */
public final class IceSliding {
    private IceSliding() {}

    private static final class StoneState {
        Vec3 dir;
        double speed;
        boolean gliding;
        final Map<UUID, Long> rehit = new HashMap<>();

        StoneState(Vec3 dir, double speed, boolean gliding) {
            this.dir = dir;
            this.speed = speed;
            this.gliding = gliding;
        }
    }

    private static final class EnemySlide {
        final ServerLevel level;
        final UUID entityId;
        final @Nullable UUID attackerId;
        Vec3 dir;
        double speed;
        int ticks;
        int corpseTicks;
        final int passes;
        final Set<UUID> crashed;

        EnemySlide(ServerLevel level, UUID entityId, @Nullable UUID attackerId, Vec3 dir, double speed, int passes, Set<UUID> crashed) {
            this.level = level;
            this.entityId = entityId;
            this.attackerId = attackerId;
            this.dir = dir;
            this.speed = speed;
            this.passes = passes;
            this.crashed = crashed;
        }
    }

    private static final Map<UUID, StoneState> STONES = new HashMap<>();
    private static final Map<UUID, EnemySlide> SLIDES = new HashMap<>();

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            for (ServerLevel level : event.getServer().getAllLevels()) tickStones(level);
            tickEnemies();
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> clear());
        Combat.api().registerTrigger(TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            DamageEvent event = ctx.damage();
            if (event == null || !(ctx.owner().level() instanceof ServerLevel level)) return;
            // Curling stones deal their authored 18 to enemies and 0 to players via tickStones, so suppress generic PhysicsDamage on them.
            if (PhysicsDamage.SOURCE.equals(event.sourceId) && isNearCurlingStone(level, ctx.owner())) {
                event.cancelled = true;
                return;
            }
            if (!(ctx.owner() instanceof KcEnemy) || ctx.owner() instanceof BossEntity) return;
            if (IceTuning.SLIDE_SOURCE.equals(event.sourceId) || IceTuning.STONE_SOURCE.equals(event.sourceId)) return;
            if (!isOnClearIce(ctx.owner())) return;
            double kb = event.knockback == null ? 0.0 : event.knockback.horizontalDistance();
            boolean hard = kb >= IceTuning.HARD_HIT_KB || event.amount >= IceTuning.HARD_HIT_DAMAGE || event.crit;
            if (!hard) return;
            Vec3 dir = slideDirection(ctx.owner(), event.attacker, event.direct, event.knockback);
            if (dir == null) return;
            double speed = launchSpeed(ctx.owner(), kb);
            if (speed >= IceTuning.ENEMY_STOP_SPEED) {
                startEnemySlide(level, ctx.owner(), event.attacker instanceof ServerPlayer p ? p.getUUID() : null, dir, speed, 0, new HashSet<>());
            }
        });
        Combat.api().registerTrigger(TriggerType.ON_KILL, ctx -> {
            DamageEvent event = ctx.damage();
            LivingEntity victim = ctx.other();
            if (event == null || victim == null || !(victim.level() instanceof ServerLevel level)) return;
            if (!(victim instanceof KcEnemy) || victim instanceof BossEntity) return;
            if (IceTuning.SLIDE_SOURCE.equals(event.sourceId)) return;
            if (!isOnClearIce(victim)) return;
            // Even a light finishing shot sends a killed enemy sliding across the ice into whoever stands behind it.
            if (SLIDES.containsKey(victim.getUUID())) return;
            Vec3 dir = slideDirection(victim, event.attacker, event.direct, event.knockback);
            if (dir == null) return;
            double kb = event.knockback == null ? 0.0 : event.knockback.horizontalDistance();
            double speed = Math.max(IceTuning.ENEMY_MIN_LAUNCH, launchSpeed(victim, kb));
            startEnemySlide(level, victim, event.attacker instanceof ServerPlayer p ? p.getUUID() : null, dir, speed, 0, new HashSet<>());
        });
    }

    public static void clear() {
        STONES.clear();
        SLIDES.clear();
    }

    /** True if the block at {@code floor} is clear ice (ice, packed_ice, blue_ice) and is not covered by snow. */
    public static boolean isClearIce(Level level, BlockPos floor) {
        BlockState state = level.getBlockState(floor);
        if (!state.is(Blocks.ICE) && !state.is(Blocks.PACKED_ICE) && !state.is(Blocks.BLUE_ICE)) return false;
        return !level.getBlockState(floor.above()).is(Blocks.SNOW);
    }

    /** True if an entity is standing on or hopping just over clear ice. */
    public static boolean isOnClearIce(Entity entity) {
        Level level = entity.level();
        int x = net.minecraft.util.Mth.floor(entity.getX());
        int z = net.minecraft.util.Mth.floor(entity.getZ());
        int y = net.minecraft.util.Mth.floor(entity.getY() - 0.05);
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos p = new BlockPos(x, y - dy, z);
            if (level.getBlockState(p).isAir()) continue;
            return isClearIce(level, p);
        }
        return false;
    }

    /** True if this Sable body is a curling stone. */
    public static boolean isCurlingStone(ServerLevel level, UUID bodyId) {
        BlockState block = SableBridge.block(level, bodyId);
        return block != null && block.is(IceTuning.STONE_BLOCK);
    }

    private static boolean isNearCurlingStone(ServerLevel level, LivingEntity entity) {
        AABB near = entity.getBoundingBox().inflate(0.6);
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            if (!body.box().intersects(near)) continue;
            if (isCurlingStone(level, body.id())) return true;
        }
        return false;
    }

    // ---- Curling stones --------------------------------------------------------------------------

    private static void tickStones(ServerLevel level) {
        long now = level.getGameTime();
        if (now % 200 == 0) STONES.keySet().removeIf(id -> !SableBridge.exists(level, id));
        if (SableBridge.count(level) == 0 && STONES.isEmpty()) return;
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            if (body.pinned() || KinematicMover.isPlatform(level, body.id()) || GrabController.isHeld(body.id())) continue;
            if (!isCurlingStone(level, body.id())) continue;
            tickStone(level, body, now);
        }
    }

    private static void tickStone(ServerLevel level, SableBridge.Body body, long now) {
        Vec3 vel = body.velocity();
        Vec3 flat = new Vec3(vel.x, 0.0, vel.z);
        double speed = flat.length();
        BlockPos floor = BlockPos.containing(body.position().x, body.box().minY - 0.12, body.position().z);
        boolean onIce = isClearIce(level, floor) || isClearIce(level, floor.below());
        StoneState state = STONES.get(body.id());

        if (state == null) {
            if (speed < IceTuning.STONE_TRIGGER_SPEED) return;
            Vec3 dir = flat.scale(1.0 / speed);
            double launch = onIce ? Math.min(IceTuning.STONE_MAX_SPEED, speed >= 2.5 ? Math.max(speed, IceTuning.STONE_LAUNCH_SPEED) : IceTuning.STONE_PUSH_SPEED) : speed;
            state = new StoneState(dir, launch, onIce);
            STONES.put(body.id(), state);
            if (onIce && launch > speed) {
                SableBridge.roll(level, body.id(), dir.scale(launch - speed), Vec3.ZERO);
                level.playSound(null, body.position().x, body.position().y, body.position().z, SoundEvents.GLASS_STEP, SoundSource.BLOCKS, 0.7f, 1.35f);
            }
            return;
        }

        // Did a fresh push or hit send a resting/slow stone off again?
        if (!state.gliding) {
            if (speed < IceTuning.STONE_TRIGGER_SPEED) {
                if (speed < 0.2) STONES.remove(body.id());
                return;
            }
            state.dir = flat.scale(1.0 / speed);
            state.speed = onIce ? Math.min(IceTuning.STONE_MAX_SPEED, speed >= 2.5 ? Math.max(speed, IceTuning.STONE_LAUNCH_SPEED) : IceTuning.STONE_PUSH_SPEED) : speed;
            state.gliding = onIce;
            if (onIce && state.speed > speed) {
                SableBridge.roll(level, body.id(), state.dir.scale(state.speed - speed), Vec3.ZERO);
            }
        }

        // Did a player hit an already-gliding stone in a new direction?
        if (speed > state.speed + 1.2) {
            state.dir = flat.scale(1.0 / speed);
            state.speed = Math.min(IceTuning.STONE_MAX_SPEED, Math.max(speed, IceTuning.STONE_LAUNCH_SPEED));
            state.gliding = onIce;
        }

        // Wall / board collision check: sudden velocity drop or reversal while gliding.
        double along = flat.dot(state.dir);
        if (state.gliding && (speed < state.speed * IceTuning.STONE_KNOCKED || along < state.speed * 0.2)) {
            if (speed > 1.5 && onIce) {
                // Rebounded off a board or another stone: follow the new direction.
                state.dir = flat.scale(1.0 / speed);
                state.speed = Math.min(state.speed * 0.65, speed);
            } else {
                state.gliding = false;
                state.speed = speed;
            }
            Vec3 p = body.position();
            level.playSound(null, p.x, p.y, p.z, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.9f, 0.85f);
            level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 6, 0.25, 0.15, 0.25, 0.04);
        }

        double keep = onIce ? IceTuning.STONE_ICE_KEEP : IceTuning.STONE_GRIP_KEEP;
        double want = state.speed * keep;
        if (!onIce) state.gliding = false;

        if (want < IceTuning.STONE_STOP_SPEED) {
            if (speed < IceTuning.STONE_STOP_SPEED) STONES.remove(body.id());
            else state.speed = speed;
            return;
        }

        // Maintain flat glide velocity without tumbling.
        if (onIce && state.gliding && Math.abs(vel.y) < 3.5) {
            Vec3 targetVel = state.dir.scale(want);
            SableBridge.roll(level, body.id(), targetVel.subtract(flat), Vec3.ZERO);
            state.speed = want;
            if (now % 4 == 0 && want > 2.5) {
                Vec3 p = body.position();
                level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, body.box().minY + 0.08, p.z, 1, 0.15, 0.02, 0.15, 0.01);
            }
        } else if (!onIce && speed > want) {
            Vec3 dir = speed > 1e-4 ? flat.scale(1.0 / speed) : state.dir;
            SableBridge.roll(level, body.id(), dir.scale(want - speed), Vec3.ZERO);
            state.speed = want;
        } else {
            state.speed = speed;
        }

        if (CombatZones.isCombatZone(level) && state.speed >= IceTuning.STONE_HIT_SPEED) {
            hitEnemiesWithStone(level, body, state, now);
        }
    }

    private static void hitEnemiesWithStone(ServerLevel level, SableBridge.Body body, StoneState state, long now) {
        ServerPlayer attacker = PhysicsDamage.creditor(level, body.id());
        AABB sweep = body.box().inflate(0.25).expandTowards(state.dir.x * 0.4, 0, state.dir.z * 0.4);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, sweep, LivingEntity::isAlive)) {
            if (!(target instanceof KcEnemy) || target instanceof Player) continue;
            Long again = state.rehit.get(target.getUUID());
            if (again != null && now < again) continue;
            state.rehit.put(target.getUUID(), now + IceTuning.STONE_REHIT_TICKS);

            Vec3 impactDir = target.position().subtract(body.position()).multiply(1, 0, 1);
            Vec3 pushDir = impactDir.lengthSqr() > 0.04 ? state.dir.scale(0.65).add(impactDir.normalize().scale(0.35)).normalize() : state.dir;
            Vec3 kb = pushDir.scale(0.65).add(0, 0.18, 0);
            Combat.api().damage(DamageEvent.of(attacker, target, IceTuning.STONE_SOURCE, DamageEvent.Kind.PHYSICS, IceTuning.STONE_DAMAGE * damageScale())
                    .noCrit().knockback(kb).hitStop(2));

            Vec3 at = target.getBoundingBox().getCenter();
            level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.45f, 1.3f);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 10, 0.3, 0.3, 0.3, 0.12);

            if (!(target instanceof BossEntity) && isOnClearIce(target)) {
                double slideSpeed = Math.clamp(state.speed / 20.0 * 1.35, IceTuning.ENEMY_MIN_LAUNCH, IceTuning.ENEMY_MAX_SPEED);
                startEnemySlide(level, target, attacker == null ? null : attacker.getUUID(), pushDir, slideSpeed, 0, new HashSet<>());
            }
            // Plowing through an enemy slows the stone slightly so it can still bowl through a pin row.
            state.speed *= IceTuning.STONE_THROUGH_KEEP;
        }
    }

    // ---- Sliding enemies -------------------------------------------------------------------------

    /** Starts or refreshes a slide on an enemy across clear ice. */
    public static void startEnemySlide(ServerLevel level, LivingEntity entity, @Nullable UUID attackerId, Vec3 dir, double speed, int passes, Set<UUID> crashed) {
        // A Drift on its belly or a Cold Start in its block has rules of its own (enemy/Slide).
        if (entity instanceof KcEnemy enemy && enemy.slidesByItself()) return;
        Vec3 flat = new Vec3(dir.x, 0.0, dir.z);
        if (flat.lengthSqr() < 1e-6) return;
        Vec3 unit = flat.normalize();
        double clamped = Math.min(IceTuning.ENEMY_MAX_SPEED, speed);
        SLIDES.put(entity.getUUID(), new EnemySlide(level, entity.getUUID(), attackerId, unit, clamped, passes, crashed));
        entity.setDeltaMovement(unit.x * clamped, Math.max(entity.getDeltaMovement().y, 0.04), unit.z * clamped);
        entity.hurtMarked = true;
    }

    private static void tickEnemies() {
        if (SLIDES.isEmpty()) return;
        List<EnemySlide> active = new ArrayList<>(SLIDES.values());
        for (EnemySlide slide : active) {
            if (SLIDES.get(slide.entityId) != slide) continue;
            if (!tickEnemy(slide)) SLIDES.remove(slide.entityId, slide);
        }
    }

    private static boolean tickEnemy(EnemySlide slide) {
        Entity found = slide.level.getEntity(slide.entityId);
        if (!(found instanceof LivingEntity entity) || entity.isRemoved()) return false;
        boolean alive = entity.isAlive();
        if (!alive && ++slide.corpseTicks > IceTuning.CORPSE_SLIDE_TICKS) return false;
        if (++slide.ticks > IceTuning.ENEMY_SLIDE_MAX_TICKS) return false;
        if (Combat.api().isHitStopped(entity)) return true;

        boolean onIce = isOnClearIce(entity);
        double keep = onIce ? IceTuning.ENEMY_ICE_KEEP : IceTuning.ENEMY_GRIP_KEEP;
        slide.speed *= keep;
        if (slide.speed < IceTuning.ENEMY_STOP_SPEED) return false;

        ServerPlayer attacker = slide.attackerId == null ? null : slide.level.getServer().getPlayerList().getPlayer(slide.attackerId);

        // 1. Check collision with another enemy first (billiards pass-on).
        if (slide.speed >= IceTuning.ENEMY_CRASH_MIN_SPEED) {
            AABB sweep = entity.getBoundingBox().inflate(0.2).expandTowards(slide.dir.x * slide.speed, 0, slide.dir.z * slide.speed);
            for (LivingEntity other : slide.level.getEntitiesOfClass(LivingEntity.class, sweep, LivingEntity::isAlive)) {
                if (other == entity || other instanceof Player || !(other instanceof KcEnemy)) continue;
                if (slide.crashed.contains(other.getUUID())) continue;
                if (attacker != null && !KitTargeting.isValidTarget(attacker, other)) continue;
                crashIntoEnemy(slide, entity, other, attacker, alive);
                return false;
            }
        }

        // 2. Check collision with a board / wall.
        if (slide.ticks >= 2 && slide.speed >= IceTuning.ENEMY_CRASH_MIN_SPEED && hitBoard(entity, slide.dir, slide.speed)) {
            crashIntoWall(slide, entity, attacker, alive);
            return false;
        }

        // 3. Keep gliding smoothly along the ice.
        double y = entity.onGround() ? 0.0 : entity.getDeltaMovement().y;
        Vec3 step = new Vec3(slide.dir.x * slide.speed, y, slide.dir.z * slide.speed);
        entity.setDeltaMovement(step);
        entity.hurtMarked = true;
        if (!alive) entity.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(step.x, 0.0, step.z));
        if (onIce && slide.ticks % 3 == 0) {
            Vec3 p = entity.position();
            slide.level.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y + 0.1, p.z, 2, 0.2, 0.05, 0.2, 0.01);
        }
        return true;
    }

    private static boolean hitBoard(LivingEntity entity, Vec3 dir, double speed) {
        if (entity.horizontalCollision) return true;
        AABB ahead = entity.getBoundingBox().move(dir.x * Math.max(0.35, speed), 0.1, dir.z * Math.max(0.35, speed)).deflate(0.05, 0.15, 0.05);
        return !entity.level().noCollision(entity, ahead);
    }

    private static void crashIntoWall(EnemySlide slide, LivingEntity entity, @Nullable ServerPlayer attacker, boolean alive) {
        Vec3 at = entity.getBoundingBox().getCenter();
        slide.level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 0.7f, 1.15f);
        slide.level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 10, 0.3, 0.3, 0.3, 0.08);
        slide.level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.25, 0.25, 0.25, 0.08);
        if (alive) {
            Combat.api().damage(DamageEvent.of(attacker, entity, IceTuning.SLIDE_SOURCE, DamageEvent.Kind.PHYSICS, IceTuning.WALL_DAMAGE * damageScale())
                    .noCrit().knockback(slide.dir.scale(-0.2).add(0, 0.15, 0)).hitStop(2).proc(0.5, 1));
        }
    }

    private static void crashIntoEnemy(EnemySlide slide, LivingEntity slider, LivingEntity other, @Nullable ServerPlayer attacker, boolean sliderAlive) {
        slide.crashed.add(slider.getUUID());
        slide.crashed.add(other.getUUID());
        Vec3 at = other.getBoundingBox().getCenter();
        slide.level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4f, 1.45f);
        slide.level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 8, 0.3, 0.3, 0.3, 0.06);
        slide.level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.25, 0.25, 0.25, 0.1);

        Vec3 away = other.position().subtract(slider.position()).multiply(1, 0, 1);
        Vec3 passDir = away.lengthSqr() > 0.04 ? slide.dir.scale(0.6).add(away.normalize().scale(0.4)).normalize() : slide.dir;
        double passedSpeed = slide.speed * IceTuning.ENEMY_PASS_ON;

        // Hurt both for 8 * difficulty health scale (Cold Storage §4c, NEW_WORLD §0).
        double dmg = IceTuning.ENEMY_DAMAGE * damageScale();
        Combat.api().damage(DamageEvent.of(attacker, other, IceTuning.SLIDE_SOURCE, DamageEvent.Kind.PHYSICS, dmg)
                .noCrit().knockback(passDir.scale(0.35).add(0, 0.12, 0)).hitStop(2).proc(0.5, 1));
        if (sliderAlive && slider.isAlive()) {
            Combat.api().damage(DamageEvent.of(attacker, slider, IceTuning.SLIDE_SOURCE, DamageEvent.Kind.PHYSICS, dmg)
                    .noCrit().knockback(Vec3.ZERO).hitStop(2).proc(0.5, 1));
            slider.setDeltaMovement(slider.getDeltaMovement().multiply(0.25, 1.0, 0.25));
            slider.hurtMarked = true;
        }
        // Pass the speed on to the struck enemy (even if killed by the 8 damage, it bowls onward!).
        if (slide.passes < IceTuning.MAX_PASSES && !(other instanceof BossEntity) && passedSpeed >= IceTuning.ENEMY_STOP_SPEED && isOnClearIce(other)) {
            startEnemySlide(slide.level, other, slide.attackerId, passDir, passedSpeed, slide.passes + 1, slide.crashed);
        }
    }

    private static @Nullable Vec3 slideDirection(LivingEntity target, @Nullable LivingEntity attacker, @Nullable Entity direct, @Nullable Vec3 knockback) {
        if (knockback != null && knockback.horizontalDistanceSqr() > 0.0025) {
            return new Vec3(knockback.x, 0.0, knockback.z).normalize();
        }
        Entity from = direct != null ? direct : attacker;
        if (from != null) {
            Vec3 away = target.position().subtract(from.position()).multiply(1, 0, 1);
            if (away.lengthSqr() > 1e-4) return away.normalize();
            Vec3 look = from.getLookAngle().multiply(1, 0, 1);
            if (look.lengthSqr() > 1e-4) return look.normalize();
        }
        return null;
    }

    private static double launchSpeed(LivingEntity target, double kb) {
        double resist = target.getAttributes().hasAttribute(Attributes.KNOCKBACK_RESISTANCE)
                ? Math.min(0.85, target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE))
                : 0.0;
        double base = Math.max(IceTuning.ENEMY_MIN_LAUNCH, kb * IceTuning.ENEMY_KB_BOOST);
        return Math.min(IceTuning.ENEMY_MAX_SPEED, base * (1.0 - resist));
    }

    /** Multiplies authored room damage by Economy.health(run.difficulty()) during a run, or 1 outside one (NEW_WORLD §0). */
    private static double damageScale() {
        com.killclaude.run.Run run = com.killclaude.run.RunManager.current();
        return run == null ? 1.0 : com.killclaude.director.Economy.health(run.difficulty());
    }
}
