package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.summon.SummonModule;
import com.killclaude.combat.summon.SummonTuning;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.boss.BossEntity;
import java.util.Comparator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A machine gun on its back: a short burst a second at one enemy. The owner is the attacker, so everything they carry that works on
 * a hit works on these. It never opens a boss: that is for players ({@code BossEntity.hurt}).
 */
final class ScoutJob implements Job {
    static final ResourceLocation SOURCE = KcIds.id("subagent_scout");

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
            if (target == null || !worth(target, owner)) {
                shots = 0;
                return false;
            }
            pet.stand();
            pet.face(target.position());
            if (wait == 0) shoot(owner, target);
            return true;
        }
        if (wait > 0) return target != null && worth(target, owner) && pet.distanceTo(owner) < SubagentTuning.FOLLOW_FROM * 1.5;
        if (pet.tickCount % 4 != 0) return false;
        target = pick(owner);
        if (target == null) return false;
        shots = SubagentTuning.SCOUT_SHOTS;
        pet.play("shoot");
        return true;
    }

    private void shoot(ServerPlayer owner, LivingEntity enemy) {
        shots--;
        wait = shots > 0 ? SubagentTuning.SCOUT_GAP : SubagentTuning.SCOUT_EVERY - SubagentTuning.SCOUT_GAP * (SubagentTuning.SCOUT_SHOTS - 1);
        Vec3 aim = enemy.getBoundingBox().getCenter(), way = aim.subtract(pet.getEyePosition()).normalize();
        Vec3 muzzle = pet.position().add(0, 0.8, 0).add(way.scale(0.5));
        ServerLevel level = owner.serverLevel();
        double length = aim.distanceTo(muzzle);
        for (double d = 0; d < length; d += 0.8) KitFx.particles(level, KitFx.TEAL_SMALL, muzzle.add(way.scale(d)), 1, 0, 0);
        KitFx.sound(level, muzzle, SoundEvents.DISPENSER_LAUNCH, 0.35f, 1.8f);
        double damage = SubagentTuning.SCOUT_DAMAGE * (SummonModule.isTagged(owner, enemy) ? 1 + SummonTuning.TAG_COMPANION_BONUS : 1);
        Combat.api().damage(DamageEvent.of(owner, enemy, SOURCE, DamageEvent.Kind.RANGED, damage).direct(pet)
                .proc(SubagentTuning.SCOUT_PROC, 0).knockback(way.multiply(0.05, 0, 0.05)).hitStop(0));
    }

    /** The one the whip has tagged, or else the nearest. */
    private @Nullable LivingEntity pick(ServerPlayer owner) {
        LivingEntity tagged = SummonModule.tagged(owner);
        if (tagged != null && worth(tagged, owner)) return tagged;
        return pet.level().getEntitiesOfClass(LivingEntity.class, pet.getBoundingBox().inflate(SubagentTuning.SCOUT_RANGE), e -> worth(e, owner)).stream()
                .min(Comparator.comparingDouble(pet::distanceToSqr)).orElse(null);
    }

    private boolean worth(LivingEntity enemy, ServerPlayer owner) {
        return enemy instanceof KcEnemy && KitTargeting.isValidTarget(owner, enemy) && enemy.distanceTo(pet) <= SubagentTuning.SCOUT_RANGE
                // Shut, it only clinks.
                && !(enemy instanceof BossEntity boss && !boss.isDown()) && pet.sees(enemy);
    }

    @Override
    public void drop() {
        shots = 0;
        target = null;
    }
}
