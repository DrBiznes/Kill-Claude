package com.killclaude.meta;

import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Looks at the run once a second and notes what its players keep: visits, time, finished branches and wins
 * (docs/dev/PROFILE.md). Practice doesn't count. Server thread only.
 */
final class RunWatch {
    private RunWatch() {}

    private static final int LOOK = 20;
    /** Seconds collected before they go into the profile, which is a message and a file each time. */
    private static final int COLLECT = 10;

    /** What was noted of this run already. A run that was left and gone on with is a new one here; the profile knows better. */
    private static @Nullable Run watched;
    private static String world = "";
    private static final Set<UUID> SEEN = new HashSet<>();
    private static final Set<String> DONE = new HashSet<>();
    private static boolean won;
    private static final Map<UUID, Integer> SECONDS = new HashMap<>();
    private static int ticks;

    static void tick() {
        if (++ticks % LOOK != 0) return;
        Run run = RunManager.current();
        // The ending is no world of its own.
        if (run != null && (!run.counts() || run.stage())) run = null;
        if (run != watched) {
            forget();
            watched = run;
            if (run != null) world = run.world().id();
        }
        if (run == null) return;
        List<UUID> here = run.party().stream().map(ServerPlayer::getUUID).toList();
        for (UUID player : here) {
            if (SEEN.add(player)) Worlds.visit(player, world, run.id());
            if (run.outcome() == null) SECONDS.merge(player, 1, Integer::sum);
        }
        Set<UUID> all = new LinkedHashSet<>(here);
        all.addAll(run.away());
        for (String branch : run.dealt().values()) {
            if (run.isDone(branch) && DONE.add(branch)) all.forEach(player -> Branches.finish(player, branch));
        }
        if ((run.outcome() == Run.Outcome.WON || run.outcome() == Run.Outcome.NEXT) && !won) {
            won = true;
            all.forEach(player -> Worlds.beaten(player, world));
        }
        if (ticks % (LOOK * COLLECT) == 0) pay();
    }

    private static void pay() {
        SECONDS.forEach((player, seconds) -> Worlds.played(player, world, seconds));
        SECONDS.clear();
    }

    private static void forget() {
        pay();
        watched = null;
        SEEN.clear();
        DONE.clear();
        won = false;
    }

    static void stopped() {
        SECONDS.clear();
        forget();
    }
}
