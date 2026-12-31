package com.killclaude.combat.gun.own.helloworld;

import com.killclaude.combat.gun.own.flamewar.BulletCostume;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** What a bullet of HelloWorld is seen as ({@link BulletCostume}). */
public class ToastShot extends BulletCostume {
    public ToastShot(EntityType<? extends ToastShot> type, Level level) {
        super(type, level);
    }
}
