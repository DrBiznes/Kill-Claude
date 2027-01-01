package com.killclaude.combat.gun.own.flamewar;

import com.killclaude.combat.gun.own.BulletCostume;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** What a bullet of FlameWar is seen as ({@link BulletCostume}). */
public class BubbleShot extends BulletCostume {
    public BubbleShot(EntityType<? extends BubbleShot> type, Level level) {
        super(type, level);
    }
}
