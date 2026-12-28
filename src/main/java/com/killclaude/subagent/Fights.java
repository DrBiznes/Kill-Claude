package com.killclaude.subagent;

import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.world.ArenaSpawner;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Whether somebody is in a fight: until the end of it in a run, also between two waves, and anywhere else while enemies are near and awake. */
public final class Fights {
    private Fights() {}

    private static final Map<UUID, Set<String>> ON = new HashMap<>();

    static void init() {
        RunEvents.listen((run, event) -> {
            switch (event) {
                case RunEvent.FightBegan began -> began.players().forEach(id -> ON.computeIfAbsent(id, x -> new HashSet<>()).add(key(began.place(), began.fight())));
                case RunEvent.FightOver over -> ON.values().forEach(fights -> fights.remove(key(over.place(), over.fight())));
                case RunEvent.Began began -> ON.clear();
                case RunEvent.Over over -> ON.clear();
                default -> {}
            }
        });
    }

    static void clear() {
        ON.clear();
    }

    private static String key(String place, String fight) {
        return place + "/" + fight;
    }

    public static boolean on(ServerPlayer player) {
        if (!ON.getOrDefault(player.getUUID(), Set.of()).isEmpty()) return true;
        return !player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SubagentTuning.FIGHT_RANGE), Fights::awake).isEmpty();
    }

    private static boolean awake(LivingEntity e) {
        return e instanceof KcEnemy enemy && !enemy.isSpent() && e.isAlive() && !(e instanceof Mob mob && mob.isNoAi()) && !e.getTags().contains(ArenaSpawner.FIXTURE)
                && !(e instanceof KcEnemyEntity hunter && hunter.huntedPlayer() == null);
    }
}
