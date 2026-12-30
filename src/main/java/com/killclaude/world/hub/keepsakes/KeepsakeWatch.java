package com.killclaude.world.hub.keepsakes;

import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.layout.Wings;
import com.killclaude.meta.Profiles;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunManager;
import com.killclaude.stats.Measure;
import com.killclaude.stats.PlayerStats;
import com.killclaude.stats.RunStats;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/** Notes what the hub shows of a run: who was met and beaten, and how it ended. Everybody for themselves; practice doesn't count. Server thread only. */
final class KeepsakeWatch {
    private KeepsakeWatch() {}

    /** Ticks between two looks around, and between two times kills go into the profile, which is a message and a file each time. */
    private static final int LOOK = 20, PAY = 100;
    /** This near, you have met it. */
    private static final double MEETS = 20;

    /** Kills not yet written down. */
    private static final Map<UUID, Map<String, Integer>> KILLS = new HashMap<>();
    private static int ticks;
    /** The layer whose last boss is in the books already. */
    private static @Nullable Run counted;

    /** What the museum has a place for: everything a fight buys. Bosses are on its gallery. */
    static boolean isShown(Enemy<?> enemy) {
        return !enemy.isParked() && (enemy.isBoss() || enemy.cost() > 0);
    }

    static void tick() {
        ticks++;
        if (ticks % PAY == 0) pay();
        Run run = RunManager.current();
        if (ticks % LOOK != 0 || run == null || !run.counts()) return;
        lastBoss(run);
        for (ServerPlayer player : run.party()) {
            if (!Profiles.ready(player)) continue;
            Bestiary known = Profiles.get(player, Bestiary.PART);
            for (KcEnemyEntity near : player.serverLevel().getEntitiesOfClass(KcEnemyEntity.class, player.getBoundingBox().inflate(MEETS))) {
                Enemy<?> enemy = EnemyEntities.of(near.getType());
                if (enemy == null || !isShown(enemy)) continue;
                if (!known.has(enemy.id().getPath()) && player.hasLineOfSight(near)) Bestiary.met(player.getUUID(), enemy.id().getPath());
            }
        }
    }

    static void killed(TriggerContext ctx) {
        Run run = RunManager.current();
        if (run == null || !run.counts() || ctx.other() == null || !(ctx.owner() instanceof ServerPlayer player) || !run.has(player)) return;
        killed(player.getUUID(), ctx.other().getType());
    }

    private static void killed(UUID player, EntityType<?> type) {
        Enemy<?> enemy = EnemyEntities.of(type);
        if (enemy == null || enemy.isBoss() || !isShown(enemy)) return;
        KILLS.computeIfAbsent(player, id -> new HashMap<>()).merge(enemy.id().getPath(), 1, Integer::sum);
    }

    static void told(Run run, RunEvent event) {
        if (!run.counts()) return;
        // By what they guarded, not by the fight: a fight can come twice when a run was left in the middle of it.
        if (event instanceof RunEvent.WoolTaken wool) freed(run, Wings.get(wool.branch()).boss());
        if (!(event instanceof RunEvent.Over over)) return;
        pay();
        lastBoss(run);
        RunLog.End end = switch (over.outcome()) {
            case WON -> RunLog.End.WON;
            case WIPED -> RunLog.End.LOST;
            case QUIT -> RunLog.End.LEFT;
            // It goes on.
            case LEFT, NEXT -> null;
        };
        if (end == null) return;
        RunStats stats = RunStats.of(run);
        Set<UUID> all = everybody(run);
        long now = System.currentTimeMillis();
        for (UUID id : all) {
            PlayerStats mine = stats == null ? null : stats.player(id);
            RunLog.write(id, new RunLog.Entry(run.world().id(), run.layer(), end, run.ticks() / 20, mine == null ? 0 : mine.allKills(), mine == null ? 0 : mine.downs(),
                    mine == null ? "" : worst(mine.of(Measure.DOWNS)), all.size(), now));
        }
    }

    /** At the win itself and not on the way to the next layer: whoever stops in between has beaten it too, and goes on after it. */
    private static void lastBoss(Run run) {
        if (counted == run || run.outcome() != Run.Outcome.WON && run.outcome() != Run.Outcome.NEXT) return;
        counted = run;
        // The road to the last fight ends without one.
        if (run.finalBoss() != null) freed(run, run.finalBoss().entity());
    }

    /** @param boss null for a branch that ends with an ordinary fight */
    private static void freed(Run run, @Nullable ResourceLocation boss) {
        if (boss != null) everybody(run).forEach(id -> Bestiary.beat(id, boss.getPath(), 1));
    }

    /** Whatever brought them down most often. The stats say {@code enemy/attack}, or only the attack. */
    static String worst(Map<String, Double> downs) {
        Map<String, Double> by = new HashMap<>();
        downs.forEach((what, times) -> by.merge(what.split("/")[0], times, Double::sum));
        return by.entrySet().stream().max(Map.Entry.<String, Double>comparingByValue().thenComparing(Map.Entry.comparingByKey())).map(Map.Entry::getKey).orElse("");
    }

    private static void pay() {
        if (KILLS.isEmpty()) return;
        Map<UUID, Map<String, Integer>> now = Map.copyOf(KILLS);
        KILLS.clear();
        // One change for all of them, so that it is one message.
        now.forEach((id, kinds) -> Profiles.change(id, Bestiary.PART, old -> {
            Bestiary next = old;
            for (Map.Entry<String, Integer> kind : kinds.entrySet()) next = next.with(kind.getKey(), kind.getValue());
            return next;
        }));
    }

    /** Also whoever has lost the connection for now. */
    private static Set<UUID> everybody(Run run) {
        Set<UUID> all = new LinkedHashSet<>();
        run.party().forEach(p -> all.add(p.getUUID()));
        all.addAll(run.away());
        return all;
    }

    static void stopped() {
        pay();
        counted = null;
    }
}
