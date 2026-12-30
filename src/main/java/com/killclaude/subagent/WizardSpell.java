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

/**
 * The Wizard's ability, two spells in turn. Frost: it darts to its owner, and everything near them is hurt and slowed. Lightning: from where
 * it flies, at what the crosshair is on, and on through the wave.
 */
final class WizardSpell implements Ability {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_wizard");
    /** From the start of the wave of its staff to the spell. */
    private static final int WAVE = 12;

    private boolean frost = true;
    private int casting;
    private @Nullable LivingEntity target;

    @Override
    public int waitTicks() {
        return SubagentTuning.WIZARD_WAIT;
    }

    /** For tests and the playground: which spell is next. */
    boolean frostNext() {
        return frost;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner) {
        if (frost) {
            if (Targets.near(owner, owner.position(), SubagentTuning.WIZARD_FROST_RADIUS + 4).isEmpty()) return false;
        } else {
            target = Targets.aimedOrNear(owner, SubagentTuning.WIZARD_RANGE);
            if (target == null) return false;
        }
        casting = WAVE;
        pet.play("cast");
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        if (frost) pet.errand(owner.position().add(0, 1.1, 0));
        else if (target != null) pet.face(target.position());
        if (--casting > 0) return true;
        pet.errand(null);
        if (frost) frost(pet, owner);
        else lightning(pet, owner);
        frost = !frost;
        target = null;
        return false;
    }

    private void frost(SubagentEntity pet, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        Vec3 at = owner.position().add(0, 0.5, 0);
        KitFx.sound(level, at, SoundEvents.PLAYER_HURT_FREEZE, 0.9f, 1.1f);
        Targets.fx(level, Shape.BLAST, School.FROST, at, Vec3.ZERO, SubagentTuning.WIZARD_FROST_RADIUS, 0);
        for (LivingEntity enemy : Targets.near(owner, at, SubagentTuning.WIZARD_FROST_RADIUS)) {
            Targets.hit(pet, owner, enemy, SOURCE, DamageEvent.Kind.AREA, SubagentTuning.WIZARD_FROST_DAMAGE, 0.5, Vec3.ZERO);
            Statuses.slow(enemy, SubagentTuning.WIZARD_SLOW, SubagentTuning.WIZARD_SLOW_TICKS);
        }
    }

    private void lightning(SubagentEntity pet, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        LivingEntity first = target != null && target.isAlive() ? target : Targets.aimedOrNear(owner, SubagentTuning.WIZARD_RANGE);
        if (first == null) return;
        Vec3 at = first.getBoundingBox().getCenter(), from = pet.muzzle(pet.wayTo(at)).add(0, 0.3, 0);
        KitFx.sound(level, at, SoundEvents.TRIDENT_THUNDER.value(), 0.3f, 1.8f);
        List<LivingEntity> struck = new ArrayList<>();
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

    @Override
    public void drop() {
        casting = 0;
        target = null;
    }
}
