package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The Torch's ability: it darts to its owner and lays a ring of fire round them, which stays on the ground for a while. */
final class TorchRing implements Ability {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_torch");

    private int ticks;
    private Vec3 middle = Vec3.ZERO;

    @Override
    public int waitTicks() {
        return SubagentTuning.TORCH_WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner) {
        if (Targets.near(owner, owner.position(), SubagentTuning.TORCH_NEAR).isEmpty()) return false;
        ticks = -SubagentTuning.DART_TICKS;
        pet.play("cast");
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        if (ticks < 0) {
            pet.errand(owner.position().add(0, 1.1, 0));
        } else if (ticks == 0) {
            pet.errand(null);
            middle = owner.position();
            KitFx.sound(level, middle, SoundEvents.BLAZE_SHOOT, 0.8f, 0.8f);
            burn(pet, owner, SubagentTuning.TORCH_HIT, 1);
        } else if (ticks % SubagentTuning.TORCH_EVERY == 0) {
            burn(pet, owner, SubagentTuning.TORCH_BURN, SubagentTuning.TORCH_PROC);
        }
        if (ticks >= 0 && ticks % 2 == 0) {
            for (int i = 0; i < 10; i++) {
                float turn = (ticks * 0.21f + i * Mth.TWO_PI / 10), far = (float) SubagentTuning.TORCH_RADIUS * (i % 2 == 0 ? 1 : level.random.nextFloat());
                level.sendParticles(ParticleTypes.FLAME, middle.x + Mth.cos(turn) * far, middle.y + 0.15, middle.z + Mth.sin(turn) * far, 1, 0.05, 0.05, 0.05, 0.01);
            }
        }
        return ++ticks <= SubagentTuning.TORCH_TICKS;
    }

    private void burn(SubagentEntity pet, ServerPlayer owner, double damage, double proc) {
        for (LivingEntity enemy : Targets.near(owner, middle, SubagentTuning.TORCH_RADIUS)) {
            if (Math.abs(enemy.getY() - middle.y) > 3) continue;
            Targets.hit(pet, owner, enemy, SOURCE, DamageEvent.Kind.AREA, damage, proc, Vec3.ZERO);
            // For the look.
            enemy.igniteForTicks(20);
        }
    }

    @Override
    public void drop() {
        ticks = SubagentTuning.TORCH_TICKS + 1;
    }
}
