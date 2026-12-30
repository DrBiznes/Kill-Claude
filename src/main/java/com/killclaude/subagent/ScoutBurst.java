package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Scout's ability: three seconds of machine gun, from where it flies, at whatever its owner's crosshair is on. The crosshair is asked
 * again for every shot, so the burst can be swept across a wave.
 */
final class ScoutBurst implements Ability {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_scout");
    /** How far beside the line of a shot still counts. */
    private static final double WIDE = 0.3;

    private int shots, gap;

    @Override
    public int waitTicks() {
        return SubagentTuning.SCOUT_WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner) {
        if (Targets.near(owner, owner.position(), SubagentTuning.SCOUT_RANGE + 8).isEmpty()) return false;
        shots = SubagentTuning.SCOUT_SHOTS;
        gap = 4;
        pet.play("burst");
        pet.chirp(1.9f);
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        Vec3 aim = aim(owner);
        pet.face(aim);
        if (--gap > 0) return true;
        gap = SubagentTuning.SCOUT_GAP;
        shoot(pet, owner, aim);
        if (--shots > 0) return true;
        pet.tight(false);
        return false;
    }

    /** What the crosshair is on: an enemy's weak point or middle, or else where the look ends. */
    private static Vec3 aim(ServerPlayer owner) {
        Vec3 eye = owner.getEyePosition(), end = eye.add(owner.getLookAngle().scale(SubagentTuning.SCOUT_RANGE));
        Vec3 stop = owner.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
        LivingEntity aimed = first(owner, eye, stop);
        return aimed != null ? KitTargeting.aimPoint(owner, aimed) : stop;
    }

    /** The first enemy on a line that can be hurt now. */
    private static @Nullable LivingEntity first(ServerPlayer owner, Vec3 from, Vec3 to) {
        return owner.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1),
                        e -> Targets.open(owner, e) && (e.getBoundingBox().inflate(WIDE).contains(from) || e.getBoundingBox().inflate(WIDE).clip(from, to).isPresent()))
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
    }

    private void shoot(SubagentEntity pet, ServerPlayer owner, Vec3 aim) {
        ServerLevel level = owner.serverLevel();
        Vec3 way = pet.wayTo(aim), muzzle = pet.muzzle(way);
        BlockHitResult wall = level.clip(new ClipContext(muzzle, aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, pet));
        boolean blocked = wall.getType() != HitResult.Type.MISS && wall.getLocation().distanceToSqr(aim) > 0.25;
        // Something is between it and what its owner looks at: it comes in to their side, where the line is theirs.
        pet.tight(blocked);
        Vec3 end = blocked ? wall.getLocation() : aim;
        LivingEntity enemy = first(owner, muzzle, end);
        if (enemy != null) end = enemy.getBoundingBox().inflate(WIDE).clip(muzzle, end).orElse(end);
        double length = end.distanceTo(muzzle);
        for (double d = 0.4; d < length; d += 0.9) KitFx.particles(level, KitFx.TEAL_SMALL, muzzle.add(way.scale(d)), 1, 0, 0);
        KitFx.particles(level, enemy == null ? ParticleTypes.SMOKE : ParticleTypes.CRIT, end, 2, 0.05, 0.02);
        KitFx.sound(level, muzzle, SoundEvents.DISPENSER_LAUNCH, 0.4f, 1.7f + pet.getRandom().nextFloat() * 0.25f);
        if (enemy != null) Targets.hit(pet, owner, enemy, SOURCE, DamageEvent.Kind.RANGED, SubagentTuning.SCOUT_DAMAGE, SubagentTuning.SCOUT_PROC, way.multiply(0.04, 0, 0.04));
    }

    @Override
    public void drop() {
        shots = 0;
    }
}
