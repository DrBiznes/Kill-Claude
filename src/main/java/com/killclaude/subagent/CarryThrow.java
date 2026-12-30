package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.physics.GrabController;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Carry's ability: it lifts the loose thing its owner's crosshair is on, or the nearest, and throws it where they look
 * ({@link GrabController#throwFor}). What the thing then does to whom is physics, and its owner's doing. With nothing to lift it throws itself.
 */
final class CarryThrow implements Ability {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_carry");

    private @Nullable LivingEntity target;
    private int ticks;

    @Override
    public int waitTicks() {
        return SubagentTuning.CARRY_WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner) {
        target = null;
        Vec3 lifted = GrabController.throwFor(owner, SubagentTuning.CARRY_RANGE);
        if (lifted != null) {
            // It is there for the throw, and back before anybody asks how.
            pet.puff(4);
            pet.setPos(lifted.add(0, 0.6, 0));
            pet.puff(6);
            pet.play("give");
            KitFx.sound(pet, SoundEvents.PISTON_EXTEND, 0.6f, 1.4f);
            ticks = 8;
            return true;
        }
        target = Targets.aimedOrNear(owner, SubagentTuning.CARRY_SELF_RANGE);
        if (target == null) return false;
        ticks = SubagentTuning.CARRY_SELF_TICKS;
        pet.play("spin");
        pet.chirp(2.0f);
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        if (target == null) return --ticks > 0;
        if (!target.isAlive()) {
            pet.errand(null);
            return false;
        }
        Vec3 at = target.getBoundingBox().getCenter();
        pet.errand(at);
        pet.face(at);
        if (--ticks > 0 && pet.position().distanceTo(at) > 1.3) return true;
        pet.errand(null);
        if (pet.position().distanceTo(at) <= 2.5) {
            Targets.hit(pet, owner, target, SOURCE, DamageEvent.Kind.MELEE, SubagentTuning.CARRY_SELF_DAMAGE, 1, pet.wayTo(at).multiply(0.5, 0, 0.5).add(0, 0.2, 0));
            KitFx.particles(owner.serverLevel(), ParticleTypes.CRIT, at, 10, 0.3, 0.2);
            KitFx.sound(pet, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.9f, 1.2f);
        }
        return false;
    }

    @Override
    public void drop() {
        target = null;
        ticks = 0;
    }
}
