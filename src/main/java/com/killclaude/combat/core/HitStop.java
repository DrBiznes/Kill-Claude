package com.killclaude.combat.core;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Server hit-stop. A frozen entity has its whole tick cancelled (EntityTickEvent.Pre); its velocity
 * is parked here and zeroed, and handed back when the freeze ends, so a launch from the hit that
 * caused the freeze plays out afterwards instead of being lost. Players are never frozen.
 * Server thread only.
 */
final class HitStop {
    private static final class Entry {
        int ticks;
        Vec3 parked = Vec3.ZERO;
    }

    private final Reference2ObjectOpenHashMap<Entity, Entry> frozen = new Reference2ObjectOpenHashMap<>();

    void start(Entity entity, int ticks) {
        if (ticks <= 0 || entity == null || entity instanceof Player || entity.level().isClientSide || entity.isRemoved()) return;
        Entry entry = frozen.get(entity);
        if (entry == null) {
            entry = new Entry();
            frozen.put(entity, entry);
        }
        if (ticks > entry.ticks) entry.ticks = ticks;
        park(entity, entry);
    }

    boolean isFrozen(Entity entity) {
        return !frozen.isEmpty() && frozen.containsKey(entity);
    }

    /** Called for every server-side entity tick. Returns true if that tick must be cancelled. */
    boolean consumeTick(Entity entity) {
        if (frozen.isEmpty()) return false;
        Entry entry = frozen.get(entity);
        if (entry == null) return false;
        if (--entry.ticks <= 0) {
            frozen.remove(entity);
            release(entity, entry);
        } else {
            park(entity, entry);
        }
        return true;
    }

    void drop(Entity entity) {
        if (!frozen.isEmpty()) frozen.remove(entity);
    }

    /** Once per server tick: forget entities that were removed while frozen. */
    void sweep() {
        if (!frozen.isEmpty()) frozen.keySet().removeIf(Entity::isRemoved);
    }

    void clear() {
        frozen.clear();
    }

    /** Moves whatever velocity the entity has picked up (knockback included) into the parked impulse. */
    private static void park(Entity entity, Entry entry) {
        Vec3 v = entity.getDeltaMovement();
        if (v.x != 0.0 || v.y != 0.0 || v.z != 0.0) {
            entry.parked = entry.parked.add(v);
            entity.setDeltaMovement(Vec3.ZERO);
            entity.hurtMarked = true;
        }
    }

    private static void release(Entity entity, Entry entry) {
        Vec3 v = entity.getDeltaMovement().add(entry.parked);
        if (v.x != 0.0 || v.y != 0.0 || v.z != 0.0) {
            entity.setDeltaMovement(v);
            entity.hasImpulse = true;
            entity.hurtMarked = true;
        }
    }
}
