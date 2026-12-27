package com.killclaude.subagent;

import com.killclaude.combat.Combat;
import com.killclaude.combat.weapon.KitFx;
import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Patches up whoever of the party is hurt the most, in a fight and never above a certain point. */
final class MedicJob implements Job {
    /** When the next one may be, for everybody in a level: two Medics don't add up. */
    private static final Map<Level, Long> NEXT = new WeakHashMap<>();

    MedicJob(SubagentEntity pet) {}

    @Override
    public boolean fromShoulder() {
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        long now = pet.level().getGameTime();
        if (pet.tickCount % 10 != 0 || now < NEXT.getOrDefault(pet.level(), 0L) || !Fights.on(owner)) return false;
        ServerPlayer worst = owner.serverLevel().players().stream()
                .filter(p -> p.isAlive() && !p.isSpectator() && share(p) < SubagentTuning.MEDIC_BELOW && p.distanceTo(pet) < SubagentTuning.MEDIC_RANGE)
                .min(Comparator.comparingDouble(MedicJob::share)).orElse(null);
        if (worst == null) return false;
        NEXT.put(pet.level(), now + SubagentTuning.MEDIC_EVERY);
        Combat.api().heal(worst, SubagentTuning.MEDIC_HEALS, "subagent_medic");
        pet.face(worst.position());
        pet.play("give");
        ServerLevel level = worst.serverLevel();
        Vec3 from = pet.position().add(0, 0.8, 0), way = worst.position().add(0, 1, 0).subtract(from);
        for (int i = 0; i <= 6; i++) KitFx.particles(level, ParticleTypes.HAPPY_VILLAGER, from.add(way.scale(i / 6.0)), 1, 0.05, 0);
        KitFx.particles(level, ParticleTypes.HEART, worst.position().add(0, 1.6, 0), 2, 0.3, 0);
        KitFx.sound(pet, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.5f);
        return false;
    }

    private static double share(ServerPlayer player) {
        return player.getHealth() / player.getMaxHealth();
    }

    /** For tests and the playground: the wait is over. */
    static void ready(Level level) {
        NEXT.remove(level);
    }
}
