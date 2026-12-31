package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Storm's ability: it flies up over what its owner's crosshair is on, puffs up into a thundercloud ({@link StormCloudEntity}), squeezes, and
 * drops one huge forked bolt. Whoever stands close is hurt too, and all of them stand stunned, but not a boss. It rains down as itself.
 */
final class StormBolt implements Ability {
    static final int WAIT = 600, STUN = 40;
    /** Flying up, then growing and squeezing as a cloud, then raining down. */
    static final int RISE = 10, SQUEEZE = 16, RAIN = 16;
    static final double DAMAGE = 60, NEAR_DAMAGE = 15, RADIUS = 3, RANGE = 24;
    /** How high over its enemy it gathers, where there is room. */
    private static final double OVER = 3.2;
    private static final ResourceLocation SOURCE = KcIds.id("subagent_storm");
    private static final DustParticleOptions YELLOW = new DustParticleOptions(new Vector3f(1.0f, 0.96f, 0.55f), 2.4f),
            CORE = new DustParticleOptions(new Vector3f(1.0f, 1.0f, 0.90f), 1.6f),
            SCORCH = new DustParticleOptions(new Vector3f(0.10f, 0.09f, 0.08f), 1.6f);

    private int ticks;
    private Sheet has = Sheet.NONE;
    private @Nullable LivingEntity target;
    private @Nullable StormCloudEntity cloud;
    private @Nullable SubagentEntity body;
    /** Where the bolt comes down, followed while its enemy stands, and where the cloud gathers. */
    private Vec3 spot = Vec3.ZERO, above = Vec3.ZERO;

    @Override
    public int waitTicks() {
        return WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner, Sheet has) {
        target = Targets.aimedOrNear(owner, RANGE);
        if (target == null) return false;
        body = pet;
        this.has = has;
        ticks = 0;
        follow(owner);
        pet.play("storm");
        pet.chirp(0.7f);
        return true;
    }

    private void follow(ServerPlayer owner) {
        if (target == null || !target.isAlive()) return;
        spot = target.position();
        Vec3 middle = target.getBoundingBox().getCenter(), want = spot.add(0, target.getBbHeight() + OVER, 0);
        BlockHitResult ceiling = owner.level().clip(new ClipContext(middle, want, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        above = ceiling.getType() == HitResult.Type.MISS ? want : ceiling.getLocation().add(0, -0.7, 0);
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        ticks++;
        if (ticks <= RISE + SQUEEZE) follow(owner);
        pet.errand(above);
        if (ticks <= RISE) {
            pet.face(spot);
            if (ticks == RISE) {
                cloud = new StormCloudEntity(SubagentModule.CLOUD.get(), level);
                cloud.of(pet);
                cloud.setPos(pet.position());
                // Its face towards its owner.
                cloud.setYRot(owner.getYRot() + 180);
                level.addFreshEntity(cloud);
                pet.setInvisible(true);
                pet.puff(10);
                KitFx.sound(level, pet.position(), SoundEvents.PUFFER_FISH_BLOW_UP, 1.0f, 0.8f);
            }
            return true;
        }
        if (cloud == null || cloud.isRemoved()) {
            end();
            return false;
        }
        cloud.setPos(cloud.position().lerp(above.add(0, -0.5, 0), ticks <= RISE + SQUEEZE ? 0.3 : 0.05));
        if (ticks == RISE + SQUEEZE) strike(level, pet, owner);
        if (ticks > RISE + SQUEEZE) {
            KitFx.particles(level, ParticleTypes.FALLING_WATER, cloud.position(), 8, 0.6, 0);
            if (ticks % 4 == 0) KitFx.sound(level, cloud.position(), SoundEvents.WEATHER_RAIN, 0.3f, 1.6f);
        }
        if (ticks < RISE + SQUEEZE + RAIN) return true;
        end();
        return false;
    }

    private void strike(ServerLevel level, SubagentEntity pet, ServerPlayer owner) {
        if (cloud == null) return;
        cloud.strike();
        bolt(level, cloud.position().add(0, 0.3, 0), spot);
        scorch(level, spot);
        KitFx.sound(level, spot, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.0f, 1.0f);
        KitFx.sound(level, spot, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7f, 1.2f);
        LivingEntity struck = target != null && target.isAlive() ? target : null;
        List<LivingEntity> hit = new ArrayList<>(Targets.near(owner, spot, RADIUS * has.times(Boost.SIZE)));
        if (struck != null && !hit.contains(struck)) hit.add(struck);
        for (LivingEntity enemy : hit) {
            boolean main = enemy == struck;
            Targets.hit(pet, owner, enemy, SOURCE, DamageEvent.Kind.AREA, (main ? DAMAGE : NEAR_DAMAGE) * has.times(Boost.PUNCH), main ? 1 : 0.5, Vec3.ZERO);
            stun(enemy, Math.round(STUN * has.times(Boost.LINGER)));
        }
    }

    /** Stands as it stood for a while. A boss does not: it takes the damage. Neither does one that something else has switched off already. */
    private static void stun(LivingEntity enemy, int ticks) {
        if (!(enemy instanceof Mob mob) || enemy instanceof BossEntity || !enemy.isAlive() || mob.isNoAi()) return;
        mob.setNoAi(true);
        mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
        DelayedHits.later(ticks, () -> {
            if (!mob.isRemoved()) mob.setNoAi(false);
        });
        DelayedHits.repeat(5, ticks / 5, i -> {
            if (!mob.isAlive() || mob.isRemoved() || !(mob.level() instanceof ServerLevel level)) return false;
            KitFx.particles(level, ParticleTypes.ELECTRIC_SPARK, mob.position().add(0, mob.getBbHeight() * 0.7, 0), 4, mob.getBbWidth() * 0.4, 0.05);
            return true;
        });
    }

    /** Thick, jagged, and forked on the way down. */
    private static void bolt(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 last = from;
        for (int i = 1; i <= 5; i++) {
            Vec3 next = from.lerp(to, i / 5.0);
            if (i < 5) next = next.add((level.random.nextDouble() - 0.5) * 0.9, 0, (level.random.nextDouble() - 0.5) * 0.9);
            line(level, last, next, YELLOW, 3);
            line(level, last, next, CORE, 1);
            if (i == 2 || i == 3) line(level, next, next.add((level.random.nextDouble() - 0.5) * 2.5, -1.2, (level.random.nextDouble() - 0.5) * 2.5), CORE, 1);
            last = next;
        }
        KitFx.particles(level, ParticleTypes.FLASH, to.add(0, 0.5, 0), 1, 0, 0);
        KitFx.particles(level, ParticleTypes.ELECTRIC_SPARK, to.add(0, 0.2, 0), 30, 0.6, 0.4);
    }

    private static void line(ServerLevel level, Vec3 from, Vec3 to, DustParticleOptions dust, int thick) {
        int steps = Math.max(1, (int) (from.distanceTo(to) / 0.15));
        for (int i = 0; i <= steps; i++) KitFx.particles(level, dust, from.lerp(to, i / (double) steps), thick, thick > 1 ? 0.07 : 0.01, 0);
    }

    /** A star of five points burnt into the floor. */
    private static void scorch(ServerLevel level, Vec3 at) {
        for (int i = 0; i < 5; i++) {
            double turn = Math.PI * 2 * i / 5;
            for (double out = 0.2; out < 1.4; out += 0.2) KitFx.particles(level, SCORCH, at.add(Math.cos(turn) * out, 0.05, Math.sin(turn) * out), 2, 0.04, 0);
        }
        KitFx.particles(level, ParticleTypes.SMOKE, at.add(0, 0.1, 0), 12, 0.4, 0.02);
    }

    private void end() {
        if (body != null) {
            body.errand(null);
            if (cloud != null && body.isInvisible()) {
                body.setPos(cloud.position());
                if (body.level() instanceof ServerLevel level) KitFx.particles(level, ParticleTypes.SPLASH, body.position().add(0, 0.5, 0), 20, 0.3, 0.1);
            }
            body.setInvisible(false);
        }
        if (cloud != null) cloud.discard();
        cloud = null;
        target = null;
        body = null;
    }

    @Override
    public void drop() {
        end();
    }
}
