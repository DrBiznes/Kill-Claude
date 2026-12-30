package com.killclaude.subagent;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.boss.BossEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

/**
 * The Distract's ability: it stays where it is and waves its flags, and every enemy of the wave stands and looks at it. A boss looks for a
 * moment only. Whoever is already attacking doesn't fall for it ({@link KcEnemyEntity#distract}).
 */
final class DistractWave implements Ability {
    private int left;

    @Override
    public int waitTicks() {
        return SubagentTuning.DISTRACT_WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner) {
        int looking = 0;
        for (KcEnemyEntity enemy : pet.level().getEntitiesOfClass(KcEnemyEntity.class, pet.getBoundingBox().inflate(SubagentTuning.DISTRACT_RANGE),
                e -> e.isAlive() && !e.isNoAi() && e.huntedPlayer() != null)) {
            if (enemy.distract(pet, enemy instanceof BossEntity ? SubagentTuning.DISTRACT_BOSS_TICKS : SubagentTuning.DISTRACT_TICKS)) looking++;
        }
        if (looking == 0) return false;
        left = SubagentTuning.DISTRACT_TICKS;
        pet.errand(pet.position());
        pet.face(owner.position());
        pet.play("wave");
        KitFx.sound(pet, SoundEvents.NOTE_BLOCK_BELL.value(), 0.9f, 1.6f);
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        if (left == SubagentTuning.DISTRACT_TICKS / 2) pet.play("wave");
        if (--left > 0) return true;
        pet.errand(null);
        return false;
    }
}
