package com.killclaude.combat;

import com.killclaude.KcIds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Where our combat rules replace vanilla's (custom max HP, armour as damage reduction, vanilla damage cancelled,
 * weapon inputs live, custom HUD): the run dimension, the hub (so you can try your class there), the test arena
 * and the dev playground. Safe on both sides.
 */
public final class CombatZones {
    private CombatZones() {}

    public static boolean isCombatZone(Level level) {
        return level != null && isCombatZone(level.dimension().location());
    }

    public static boolean isCombatZone(ResourceLocation dimension) {
        return dimension.equals(KcIds.ARENA.location()) || dimension.equals(KcIds.RUN.location()) || dimension.equals(KcIds.PLAYGROUND.location())
                || dimension.equals(KcIds.HUB.location()) || dimension.equals(KcIds.HUB_BEFORE.location())
                || dimension.equals(KcIds.HOMESTEAD.location()) || dimension.equals(KcIds.HOMESTEAD_BEFORE.location());
    }

    public static boolean isCombatZone(Entity entity) {
        return entity != null && isCombatZone(entity.level());
    }
}
