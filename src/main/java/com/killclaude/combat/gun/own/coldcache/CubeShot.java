package com.killclaude.combat.gun.own.coldcache;

import com.killclaude.combat.gun.own.flamewar.BulletCostume;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** What a bullet of ColdCache is seen as ({@link BulletCostume}). */
public class CubeShot extends BulletCostume {
    public CubeShot(EntityType<? extends CubeShot> type, Level level) {
        super(type, level);
    }
}
