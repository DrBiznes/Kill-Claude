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
        return level != null && (level.dimension() == KcIds.ARENA || level.dimension() == KcIds.RUN || level.dimension() == KcIds.PLAYGROUND
                || level.dimension() == KcIds.HUB || level.dimension() == KcIds.HUB_BEFORE
                || level.dimension() == KcIds.HOMESTEAD || level.dimension() == KcIds.HOMESTEAD_BEFORE);
    }

    public static boolean isCombatZone(ResourceLocation dimension) {
        return dimension.equals(KcIds.ARENA.location()) || dimension.equals(KcIds.RUN.location()) || dimension.equals(KcIds.PLAYGROUND.location());
    }

    public static boolean isCombatZone(Entity entity) {
        return entity != null && isCombatZone(entity.level());
    }
}
