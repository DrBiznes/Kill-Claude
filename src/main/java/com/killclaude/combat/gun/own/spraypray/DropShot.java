package com.killclaude.combat.gun.own.spraypray;

import com.killclaude.combat.gun.own.flamewar.BulletCostume;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** What a bullet of SprayPray is seen as ({@link BulletCostume}). */
public class DropShot extends BulletCostume {
    public DropShot(EntityType<? extends DropShot> type, Level level) {
        super(type, level);
    }
}
