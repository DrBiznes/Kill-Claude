package com.killclaude.subagent;

import com.killclaude.combat.weapon.KitFx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Sends off one homing rocket, and then thinks about it for a while. What the rocket does is in {@link RocketEntity}. */
final class RocketJob implements Job {
    private int wait = 20, stand;

    RocketJob(SubagentEntity pet) {}

    @Override
    public boolean fromShoulder() {
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        if (stand > 0) {
            stand--;
            pet.stand();
            return true;
        }
        if (wait > 0) wait--;
        if (wait > 0 || pet.tickCount % 4 != 0) return false;
        LivingEntity target = Targets.pick(pet, owner, SubagentTuning.ROCKET_RANGE);
        if (target == null) return false;
        wait = SubagentTuning.ROCKET_EVERY - 10;
        stand = 10;
        pet.face(target.position());
        // Up a little first, so that it clears its owner's feet and the grass.
        Vec3 way = pet.wayTo(target.getBoundingBox().getCenter()).add(0, 0.45, 0).normalize();
        RocketEntity.launch(owner, target, pet.muzzle(way), way);
        pet.play("launch");
        KitFx.sound(pet, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8f, 0.9f);
        return true;
    }
}
