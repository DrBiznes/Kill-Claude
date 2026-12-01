package com.killclaude.combat.core;

import com.killclaude.combat.StatSheet;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Server-side sheet storage. Players are keyed by UUID (the sheet survives respawn, which replaces
 * the player object) and dropped on logout; other entities are keyed by identity and dropped when
 * they leave the level. Transient: nothing is saved in M1.
 */
final class StatSheets {
    /** Returned for client-side entities: the API is server-only, so the client only ever sees defaults. */
    private static final StatSheetImpl CLIENT_PLAYER = new StatSheetImpl(true, true);
    private static final StatSheetImpl CLIENT_OTHER = new StatSheetImpl(false, true);

    private final HashMap<UUID, StatSheetImpl> players = new HashMap<>();
    private final Reference2ObjectOpenHashMap<LivingEntity, StatSheetImpl> others = new Reference2ObjectOpenHashMap<>();

    StatSheet get(LivingEntity entity) {
        boolean player = entity instanceof Player;
        if (entity.level().isClientSide) return player ? CLIENT_PLAYER : CLIENT_OTHER;
        StatSheetImpl sheet = player ? players.get(entity.getUUID()) : others.get(entity);
        if (sheet == null) {
            sheet = new StatSheetImpl(player, false);
            // A removed entity gets a working sheet but it is not stored, so late calls cannot leak.
            if (!entity.isRemoved()) {
                if (player) players.put(entity.getUUID(), sheet);
                else others.put(entity, sheet);
            }
        }
        return sheet;
    }

    void dropPlayer(UUID id) {
        players.remove(id);
    }

    void dropEntity(Entity entity) {
        if (!others.isEmpty()) others.remove(entity);
    }

    /** Safety net for entities that were removed without a leave-level event reaching us. */
    void sweep() {
        if (!others.isEmpty()) others.keySet().removeIf(Entity::isRemoved);
    }

    void clear() {
        players.clear();
        others.clear();
    }
}
