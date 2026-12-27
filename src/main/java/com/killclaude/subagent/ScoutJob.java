package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A machine gun on its back: a short burst a second at one enemy. */
final class ScoutJob implements Job {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_scout");

    private final SubagentEntity pet;
    private @Nullable LivingEntity target;
    private int wait, shots;

    ScoutJob(SubagentEntity pet) {
        this.pet = pet;
    }

    @Override
    public boolean fromShoulder() {
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        if (wait > 0) wait--;
        if (shots > 0) {
            if (!worth(owner)) {
                shots = 0;
                return false;
            }
            pet.stand();
            pet.face(target.position());
            if (wait == 0) shoot(owner, target);
            return true;
        }
        if (wait > 0) return worth(owner) && pet.distanceTo(owner) < SubagentTuning.FOLLOW_FROM * 1.5;
        if (pet.tickCount % 4 != 0) return false;
        target = Targets.pick(pet, owner, SubagentTuning.SCOUT_RANGE);
        if (target == null) return false;
        shots = SubagentTuning.SCOUT_SHOTS;
        pet.play("shoot");
        return true;
    }

    private boolean worth(ServerPlayer owner) {
        return target != null && Targets.worth(pet, owner, target, SubagentTuning.SCOUT_RANGE);
    }

    private void shoot(ServerPlayer owner, LivingEntity enemy) {
        shots--;
        wait = shots > 0 ? SubagentTuning.SCOUT_GAP : SubagentTuning.SCOUT_EVERY - SubagentTuning.SCOUT_GAP * (SubagentTuning.SCOUT_SHOTS - 1);
        Vec3 aim = enemy.getBoundingBox().getCenter(), way = pet.wayTo(aim), muzzle = pet.muzzle(way);
        ServerLevel level = owner.serverLevel();
        double length = aim.distanceTo(muzzle);
        for (double d = 0; d < length; d += 0.8) KitFx.particles(level, KitFx.TEAL_SMALL, muzzle.add(way.scale(d)), 1, 0, 0);
        KitFx.sound(level, muzzle, SoundEvents.DISPENSER_LAUNCH, 0.35f, 1.8f);
        Targets.hit(pet, owner, enemy, SOURCE, DamageEvent.Kind.RANGED, SubagentTuning.SCOUT_DAMAGE, SubagentTuning.SCOUT_PROC, way.multiply(0.05, 0, 0.05));
    }

    @Override
    public void drop() {
        shots = 0;
        target = null;
    }
}
