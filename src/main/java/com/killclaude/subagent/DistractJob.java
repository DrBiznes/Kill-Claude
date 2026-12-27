package com.killclaude.subagent;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.BossEntity;
import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Waves its flags at one enemy, which looks at them and does nothing else. Never at a boss, and never at one that is already attacking. */
public final class DistractJob implements Job {
    /** When the next wave may be, for everybody in a level: two of them share one wait. */
    private static final Map<Level, Long> NEXT = new WeakHashMap<>();

    private final SubagentEntity pet;
    private @Nullable KcEnemyEntity watched;
    private int left;

    DistractJob(SubagentEntity pet) {
        this.pet = pet;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        if (left > 0) {
            left--;
            pet.stand();
            if (watched != null && watched.isAlive()) pet.face(watched.position());
            return true;
        }
        watched = null;
        long now = pet.level().getGameTime();
        if (pet.tickCount % 5 != 0 || now < NEXT.getOrDefault(pet.level(), 0L)) return false;
        KcEnemyEntity enemy = pet.level().getEntitiesOfClass(KcEnemyEntity.class, pet.getBoundingBox().inflate(SubagentTuning.DISTRACT_RANGE),
                        e -> !(e instanceof BossEntity) && e.isAlive() && !e.isNoAi() && e.huntedPlayer() != null && pet.sees(e)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(owner))).orElse(null);
        if (enemy == null || !enemy.distract(pet, SubagentTuning.DISTRACT_TICKS)) return false;
        watched = enemy;
        left = SubagentTuning.DISTRACT_TICKS;
        NEXT.put(pet.level(), now + SubagentTuning.DISTRACT_EVERY);
        pet.play("wave");
        KitFx.sound(pet, SoundEvents.NOTE_BLOCK_BELL.value(), 0.7f, 1.6f);
        return true;
    }

    @Override
    public void drop() {
        left = 0;
        watched = null;
    }

    /** For tests and the playground: the wait is over. */
    public static void ready(Level level) {
        NEXT.remove(level);
    }
}
