package com.killclaude.combat;

import com.killclaude.KcIds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Where our combat rules replace vanilla's (custom max HP, armour as damage reduction, vanilla damage cancelled,
 * weapon inputs live, custom HUD). Safe on both sides. The run dimension joins this in M2.
 */
public final class CombatZones {
    private CombatZones() {}

    public static boolean isCombatZone(Level level) {
        return level != null && level.dimension() == KcIds.ARENA;
    }

    public static boolean isCombatZone(Entity entity) {
        return entity != null && isCombatZone(entity.level());
    }
}
