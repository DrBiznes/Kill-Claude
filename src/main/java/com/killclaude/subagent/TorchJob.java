package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A flamethrower: trots up to whoever is near its owner and roasts everybody in front of it. */
final class TorchJob implements Job {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_torch");

    private final SubagentEntity pet;
    private @Nullable LivingEntity target;

    TorchJob(SubagentEntity pet) {
        this.pet = pet;
    }

    @Override
    public boolean fromShoulder() {
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        if (pet.tickCount % 5 == 0) target = Targets.pick(pet, owner, SubagentTuning.TORCH_SEEK);
        // It doesn't run off after one that goes away.
        if (target == null || !target.isAlive() || target.distanceTo(owner) > SubagentTuning.TORCH_SEEK + 2) return false;
        double far = pet.distanceTo(target) - target.getBbWidth() / 2;
        if (far > SubagentTuning.TORCH_RANGE - 1) pet.walkTo(target.position(), 1.1);
        else pet.stand();
        if (far > SubagentTuning.TORCH_RANGE) return true;
        pet.face(target.position());
        burn(owner, target);
        return true;
    }

    private void burn(ServerPlayer owner, LivingEntity at) {
        ServerLevel level = owner.serverLevel();
        Vec3 way = pet.wayTo(at.getBoundingBox().getCenter()), muzzle = pet.muzzle(way);
        // Without a count, the numbers are a speed.
        for (int i = 0; i < 2; i++) {
            Vec3 fly = way.add(new Vec3(level.random.nextGaussian(), level.random.nextGaussian(), level.random.nextGaussian()).scale(0.12)).scale(0.28);
            level.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, 0, fly.x, fly.y, fly.z, 1);
        }
        if (pet.tickCount % 10 == 0) KitFx.sound(level, muzzle, SoundEvents.BLAZE_SHOOT, 0.25f, 1.6f);
        if (pet.tickCount % SubagentTuning.TORCH_EVERY != 0) return;
        for (LivingEntity enemy : Targets.near(owner, muzzle, SubagentTuning.TORCH_RANGE)) {
            Vec3 to = enemy.getBoundingBox().getCenter().subtract(muzzle).normalize();
            if (to.dot(way) < SubagentTuning.TORCH_CONE || !pet.sees(enemy)) continue;
            Targets.hit(pet, owner, enemy, SOURCE, DamageEvent.Kind.AREA, SubagentTuning.TORCH_DAMAGE, SubagentTuning.TORCH_PROC, Vec3.ZERO);
            // For the look.
            enemy.igniteForTicks(20);
        }
    }

    @Override
    public void drop() {
        target = null;
    }
}
