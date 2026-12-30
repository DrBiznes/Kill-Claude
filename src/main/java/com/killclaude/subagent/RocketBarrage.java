package com.killclaude.subagent;

import com.killclaude.combat.weapon.KitFx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The Rocket's ability: four homing rockets, the first at what its owner's crosshair is on and the others each at another enemy. What a rocket does is in {@link RocketEntity}. */
final class RocketBarrage implements Ability {
    private final List<LivingEntity> targets = new ArrayList<>();
    private int sent, gap;

    @Override
    public int waitTicks() {
        return SubagentTuning.ROCKET_WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner) {
        LivingEntity first = Targets.aimedOrNear(owner, SubagentTuning.ROCKET_RANGE);
        if (first == null) return false;
        targets.clear();
        targets.add(first);
        Targets.near(owner, first.position(), SubagentTuning.ROCKET_RANGE).stream().filter(e -> e != first)
                .sorted(Comparator.comparingDouble(first::distanceToSqr)).limit(SubagentTuning.ROCKET_COUNT - 1).forEach(targets::add);
        sent = 0;
        gap = 3;
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        LivingEntity target = targets.get(sent % targets.size());
        pet.face(target.position());
        if (--gap > 0) return true;
        gap = SubagentTuning.ROCKET_GAP;
        // Whoever is gone by now leaves their rocket to the first, and it finds its own way if that one is gone too.
        if (!target.isAlive()) target = targets.getFirst();
        // Up a little first, so that it clears the grass and whoever stands between.
        Vec3 way = pet.wayTo(target.getBoundingBox().getCenter()).add(0, 0.45, 0).normalize();
        RocketEntity.launch(owner, target, pet.muzzle(way), way);
        pet.play("launch");
        KitFx.sound(pet, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8f, 0.9f + sent * 0.08f);
        return ++sent < SubagentTuning.ROCKET_COUNT;
    }

    @Override
    public void drop() {
        targets.clear();
    }
}
