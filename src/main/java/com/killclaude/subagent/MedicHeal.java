package com.killclaude.subagent;

import com.killclaude.combat.Combat;
import com.killclaude.combat.weapon.KitFx;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

/** The Medic's ability: it darts to its owner and heals everybody of the party who is near, also outside a fight. */
final class MedicHeal implements Ability {
    private int ticks;

    @Override
    public int waitTicks() {
        return SubagentTuning.MEDIC_WAIT;
    }

    private static List<ServerPlayer> near(ServerPlayer owner) {
        return owner.serverLevel().players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.distanceTo(owner) <= SubagentTuning.MEDIC_RANGE).toList();
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner) {
        if (near(owner).stream().noneMatch(p -> p.getHealth() < p.getMaxHealth())) return false;
        ticks = SubagentTuning.DART_TICKS;
        pet.play("give");
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        pet.errand(owner.position().add(0, 1.1, 0));
        if (--ticks > 0) return true;
        pet.errand(null);
        ServerLevel level = owner.serverLevel();
        for (ServerPlayer hurt : near(owner)) {
            Combat.api().heal(hurt, SubagentTuning.MEDIC_HEALS, "subagent_medic");
            KitFx.particles(level, ParticleTypes.HEART, hurt.position().add(0, 1.6, 0), 4, 0.3, 0);
            KitFx.particles(level, ParticleTypes.HAPPY_VILLAGER, hurt.position().add(0, 0.9, 0), 8, 0.4, 0);
        }
        KitFx.sound(pet, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 1.5f);
        return false;
    }
}
