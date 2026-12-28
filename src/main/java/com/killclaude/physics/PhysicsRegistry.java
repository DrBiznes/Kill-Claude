package com.killclaude.physics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Who made which physics body (TECH §5b). Every body we assemble is tracked under an owner, so a
 * reset removes exactly what that owner made and nothing else. Owners are plain strings with
 * {@code /} between parts: a room will use its room id, the playground uses {@code playground/...};
 * removing {@code "playground"} also removes {@code "playground/props"}.
 *
 * <p>Memory only: no physics state survives a server stop (research/SABLE.md §3). Server thread only.
 */
public final class PhysicsRegistry {
    private PhysicsRegistry() {}

    private static final Map<ResourceKey<Level>, Map<String, Set<UUID>>> BODIES = new HashMap<>();

    public static void register(IEventBus gameBus) {
        gameBus.addListener((ServerStoppedEvent event) -> BODIES.clear());
    }

    /** Records a body under an owner. A null id (nothing was assembled) is ignored. */
    public static UUID track(ServerLevel level, String owner, UUID id) {
        if (id != null) owners(level).computeIfAbsent(owner, key -> new LinkedHashSet<>()).add(id);
        return id;
    }

    /** The live bodies of an owner and of every owner under it. */
    public static List<UUID> bodies(ServerLevel level, String owner) {
        List<UUID> out = new ArrayList<>();
        for (Map.Entry<String, Set<UUID>> entry : owners(level).entrySet()) {
            if (!covers(owner, entry.getKey())) continue;
            // Bodies can vanish without us: Sable removes one that falls out of the world.
            entry.getValue().removeIf(id -> !SableBridge.exists(level, id));
            out.addAll(entry.getValue());
        }
        return out;
    }

    public static int count(ServerLevel level, String owner) {
        return bodies(level, owner).size();
    }

    /**
     * Removes the bodies and ropes of an owner and of every owner under it, and stops any platform among them.
     *
     * @return how many bodies were removed
     */
    public static int remove(ServerLevel level, String owner) {
        com.killclaude.physics.rope.Ropes.cut(level, owner);
        List<UUID> ids = bodies(level, owner);
        owners(level).keySet().removeIf(key -> covers(owner, key));
        KinematicMover.forget(level, ids);
        return SableBridge.remove(level, ids);
    }

    /** Removes every body we track in this level. */
    public static int removeAll(ServerLevel level) {
        int removed = 0;
        for (String owner : new ArrayList<>(owners(level).keySet())) removed += remove(level, owner);
        return removed;
    }

    private static boolean covers(String owner, String key) {
        return key.equals(owner) || key.startsWith(owner + "/");
    }

    private static Map<String, Set<UUID>> owners(ServerLevel level) {
        return BODIES.computeIfAbsent(level.dimension(), key -> new HashMap<>());
    }
}
