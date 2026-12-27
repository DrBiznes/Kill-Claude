package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.run.Run;
import java.util.Collection;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** For the robot that plays runs: does a player's profile say what happened (docs/dev/PROFILE.md)? */
record ProgressCheck(UUID id, Worlds.World before) {
    /** A run may be left a few times, and each time up to a second is not counted. Time in a branch that was quit is. */
    private static final int LESS = 8, MORE = 60;

    static ProgressCheck of(ServerPlayer player, String world) {
        return new ProgressCheck(player.getUUID(), Profiles.get(player, Worlds.PART).get(world));
    }

    /** @return what is wrong, or null */
    @Nullable String after(MinecraftServer server, Run run, Collection<String> branches) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) return "somebody is gone whose profile was to be checked";
        Worlds.World now = Profiles.get(player, Worlds.PART).get(run.world().id());
        int visits = now.visits() - before.visits(), beaten = now.beaten() - before.beaten(), won = run.outcome() == Run.Outcome.WON ? 1 : 0;
        long late = now.seconds() - before.seconds() - run.played() / 20;
        var finished = Profiles.get(player, Branches.PART).finished();
        String all = visits + " visits, " + beaten + " wins, " + (now.seconds() - before.seconds()) + " s of a run of " + run.played() / 20 + " s, branches " + finished;
        KillClaude.LOGGER.info("[runtest] the profile of {} has {}", player.getGameProfile().getName(), all);
        return visits == 1 && beaten == won && late >= -LESS && late <= MORE && finished.containsAll(branches) ? null : "the profile of a run that ended " + run.outcome() + ": " + all;
    }
}
