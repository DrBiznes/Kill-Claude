package com.killclaude.combat.gun.own.packetstorm;

import com.killclaude.combat.gun.own.flamewar.BulletCostume;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** What a bullet of PacketStorm is seen as ({@link BulletCostume}). */
public class LetterShot extends BulletCostume {
    public LetterShot(EntityType<? extends LetterShot> type, Level level) {
        super(type, level);
    }
}
