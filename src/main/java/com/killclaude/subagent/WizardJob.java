package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Waves its staff and casts, in turns: frost, which hurts and slows a small crowd, and lightning, which jumps from one to the next. */
final class WizardJob implements Job {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_wizard");
    /** From the start of the wave to the spell. */
    private static final int WAVE = 12;

    private final SubagentEntity pet;
    private @Nullable LivingEntity target;
    private int wait = 20, casting;
    private boolean frost = true;

    WizardJob(SubagentEntity pet) {
        this.pet = pet;
    }

    @Override
    public boolean fromShoulder() {
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        if (casting > 0) {
            pet.stand();
            if (target == null || !Targets.worth(pet, owner, target, SubagentTuning.WIZARD_RANGE + 2)) {
                casting = 0;
                wait = 10;
                return false;
            }
            pet.face(target.position());
            if (--casting == 0) cast(owner, target);
            return true;
        }
        if (wait > 0) wait--;
        if (wait > 0 || pet.tickCount % 4 != 0) return false;
        target = Targets.pick(pet, owner, SubagentTuning.WIZARD_RANGE);
        if (target == null) return false;
        casting = WAVE;
        pet.play("cast");
        return true;
    }

    private void cast(ServerPlayer owner, LivingEntity first) {
        wait = SubagentTuning.WIZARD_EVERY - WAVE;
        ServerLevel level = owner.serverLevel();
        Vec3 at = first.getBoundingBox().getCenter(), staff = pet.muzzle(pet.wayTo(at)).add(0, 0.3, 0);
        if (frost) {
            KitFx.sound(level, at, SoundEvents.PLAYER_HURT_FREEZE, 0.8f, 1.3f);
            Targets.fx(level, Shape.STREAK, School.FROST, staff, at, 0, 0);
            Targets.fx(level, Shape.BLAST, School.FROST, at, Vec3.ZERO, SubagentTuning.WIZARD_FROST_RADIUS, 0);
            for (LivingEntity enemy : Targets.near(owner, at, SubagentTuning.WIZARD_FROST_RADIUS)) {
                Targets.hit(pet, owner, enemy, SOURCE, DamageEvent.Kind.AREA, enemy == first ? SubagentTuning.WIZARD_DAMAGE : SubagentTuning.WIZARD_NEXT, 0.5, Vec3.ZERO);
                Statuses.slow(enemy, SubagentTuning.WIZARD_SLOW, SubagentTuning.WIZARD_SLOW_TICKS);
            }
        } else {
            KitFx.sound(level, at, SoundEvents.TRIDENT_THUNDER.value(), 0.25f, 1.8f);
            List<LivingEntity> struck = new ArrayList<>();
            Vec3 from = staff;
            for (LivingEntity next = first; next != null && struck.size() < SubagentTuning.WIZARD_JUMPS; ) {
                Vec3 to = next.getBoundingBox().getCenter();
                Targets.fx(level, Shape.ARC, School.SHOCK, from, to, 0.9, 8);
                struck.add(next);
                Targets.hit(pet, owner, next, SOURCE, DamageEvent.Kind.AREA, next == first ? SubagentTuning.WIZARD_DAMAGE : SubagentTuning.WIZARD_NEXT, 0.5, Vec3.ZERO);
                from = to;
                next = Targets.near(owner, to, SubagentTuning.WIZARD_JUMP_RANGE).stream().filter(e -> !struck.contains(e))
                        .min(Comparator.comparingDouble(e -> e.distanceToSqr(to))).orElse(null);
            }
        }
        frost = !frost;
    }

    @Override
    public void drop() {
        casting = 0;
        target = null;
    }
}
