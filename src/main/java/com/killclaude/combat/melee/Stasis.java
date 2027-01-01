package com.killclaude.combat.melee;

import com.killclaude.combat.Combat;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.net.KcNetwork;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Holds enemies and their shots in time. Nothing is ever done to them that would have to be undone: hit-stop skips their next tick, and
 * is asked for again every tick for as long as somebody holds them. Whatever goes wrong, a tick later they move.
 * A boss is never held, only slowed to half its speed. Players are left alone. Two who hold the same enemy don't get in each
 * other's way: it is free when the last has let go. Server thread only.
 */
public final class Stasis {
    private Stasis() {}

    /** On an enemy that a test or the playground wants treated as a boss. */
    public static final String AS_BOSS = "kc_as_boss";
    /** How often clients are told again, for whoever comes along later, and how long they believe it. */
    private static final int AGAIN = 10, BELIEVED = AGAIN + 6;

    /** Who holds what, each until which tick. */
    private static final Map<Entity, Map<UUID, Integer>> HELD = new IdentityHashMap<>();
    /** What clients were last told about: true is held, false is slowed. */
    private static final Map<Entity, Boolean> TOLD = new IdentityHashMap<>();

    static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(StasisPayload.TYPE, StasisPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> StasisPayload.onClient.accept(payload))));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer().getTickCount()));
    }

    /** A boss, or a piece of one: whatever is an enemy and isn't one that comes in crowds. */
    public static boolean onlySlows(Entity entity) {
        if (entity.getTags().contains(AS_BOSS)) return true;
        if (!(entity instanceof KcEnemy)) return false;
        Enemy<?> entry = EnemyEntities.of(entity.getType());
        return entry == null || entry.isBoss();
    }

    /** For so many ticks from now, unless {@code by} says so again. */
    public static void hold(UUID by, Entity entity, int ticks) {
        if (entity instanceof Player || entity.isRemoved() || !(entity.level() instanceof ServerLevel level)) return;
        HELD.computeIfAbsent(entity, e -> new HashMap<>()).put(by, level.getServer().getTickCount() + ticks);
        if (!onlySlows(entity)) Combat.api().hitStop(entity, 2);
    }

    /** Whatever {@code by} holds is free, unless somebody else holds it too. */
    public static void release(UUID by) {
        HELD.values().forEach(claims -> claims.remove(by));
    }

    public static boolean held(Entity entity) {
        Map<UUID, Integer> claims = HELD.get(entity);
        return claims != null && !claims.isEmpty();
    }

    static void clear() {
        HELD.clear();
        TOLD.clear();
    }

    private static void tick(int now) {
        if (HELD.isEmpty() && TOLD.isEmpty()) return;
        Set<ServerLevel> changed = new HashSet<>();
        HELD.entrySet().removeIf(entry -> {
            entry.getValue().values().removeIf(until -> until < now);
            return entry.getValue().isEmpty() || entry.getKey().isRemoved();
        });
        TOLD.keySet().removeIf(entity -> {
            if (HELD.containsKey(entity)) return false;
            if (entity.level() instanceof ServerLevel level) changed.add(level);
            return true;
        });
        for (Entity entity : HELD.keySet()) {
            boolean slowed = onlySlows(entity);
            // Every other tick of a boss is skipped.
            if (!slowed) Combat.api().hitStop(entity, 2);
            else if (now % 2 == 0) Combat.api().hitStop(entity, 1);
            if (TOLD.put(entity, !slowed) == null || now % AGAIN == 0) changed.add((ServerLevel) entity.level());
        }
        for (ServerLevel level : changed) tell(level);
    }

    /** All there is in this level, so that one message is the whole truth. */
    private static void tell(ServerLevel level) {
        List<Integer> still = new ArrayList<>(), slow = new ArrayList<>();
        TOLD.forEach((entity, held) -> {
            if (entity.level() == level) (held ? still : slow).add(entity.getId());
        });
        StasisPayload payload = new StasisPayload(still, slow, BELIEVED);
        for (ServerPlayer viewer : level.players()) KcNetwork.sendToPlayer(viewer, payload);
    }
}
