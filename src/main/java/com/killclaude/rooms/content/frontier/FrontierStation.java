package com.killclaude.rooms.content.frontier;

import com.killclaude.enemy.boss.ExpressEntity;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.stations.WorldStation;
import com.killclaude.rooms.content.frontier.built.derby.Derby;
import com.killclaude.rooms.content.frontier.built.few_shot.FewShot;
import com.killclaude.run.RunManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** The Frontier: a run on it, and its land and its two games without one. */
@PlaygroundStation
public final class FrontierStation extends WorldStation {
    public FrontierStation() {
        super(FrontierLayer.LAYER, Blocks.RED_TERRACOTTA);
    }

    @Override
    public int columns() {
        return 2;
    }

    private static void run(ServerPlayer player, String from) {
        Component problem = RunManager.start(player.server, player.server.getPlayerList().getPlayers(), FrontierLayer.LAYER.maps().getFirst(), null, null, from);
        if (problem != null) player.displayClientMessage(problem, false);
    }

    @Override
    protected List<StationButton> more() {
        List<StationButton> out = new ArrayList<>(List.of(
                StationButton.action("in", "Ride it", "the stage stop", player -> FrontierWalk.enter(player, "in")),
                StationButton.action("station", "Ride it", "the station", player -> FrontierWalk.enter(player, "station")),
                StationButton.action("eye", "Ride it", "under the Eye", player -> FrontierWalk.enter(player, "eye")),
                StationButton.action("hall", "Ride it", "the Long Hall", player -> FrontierWalk.enter(player, "hall")),
                StationButton.action("windows", "Ride it", "the Windows", player -> FrontierWalk.enter(player, "windows")),
                StationButton.action("ranch", "Ride it", "the ranch", player -> FrontierWalk.enter(player, "ranch")),
                StationButton.action("gallery", "Ride it", "the shooting gallery", player -> FrontierWalk.enter(player, "gallery")),
                StationButton.action("horse", "My horse", "bring it here", FrontierWalk::callHorse),
                StationButton.action("carrots", "Carrots", "six again", FrontierWalk::carrots),
                StationButton.action("short_fuse", "Short Fuse", "the dynamite mine", player -> run(player, "branch/short_fuse")),
                StationButton.action("next_wool", "Next wool", "lamps, flood, whistle", Wools::next)));
        for (int heat = 1; heat <= 3; heat++) {
            int which = heat;
            out.add(StationButton.action("heat_" + heat, "The Derby: heat " + heat, heat == 1 ? "twice round" : heat == 2 ? "the steeplechase" : "out and back",
                    player -> FrontierWalk.then(player, "ranch", p -> Derby.start(p.serverLevel(), which, FrontierWalk.walkers(p.server)))));
        }
        out.add(StationButton.action("showdown", "The Derby: showdown", "Odds-On, after heat 3",
                player -> FrontierWalk.then(player, "ranch", p -> Derby.duelForTest(p.serverLevel(), FrontierWalk.walkers(p.server)))));
        for (int round = 1; round <= 3; round++) {
            int which = round;
            out.add(StationButton.action("round_" + round, "Few-Shot: round " + round, round == 1 ? "the back bar" : round == 2 ? "the rail line" : "camp, The Barker",
                    player -> FrontierWalk.then(player, "gallery", p -> {
                        if (Derby.phase() == Derby.Phase.IDLE || Derby.phase() == Derby.Phase.OVER) FewShot.start(p.serverLevel(), which, FrontierWalk.walkers(p.server));
                    })));
        }
        // The Express from its later rounds: round 1 is the last boss's own button above.
        for (int round = 2; round <= 3; round++) {
            int which = round;
            out.add(StationButton.action("express_" + round, "The Express: round " + round, round == 2 ? "the buffer rolls on" : "two buffers",
                    player -> {
                        ExpressEntity.nextOpensAt(which);
                        Component problem = RunManager.start(player.server, player.server.getPlayerList().getPlayers(), "frontier", null, null, "finale/short_fuse/heist/express");
                        if (problem == null) return;
                        ExpressEntity.nextOpensAt(0);
                        player.displayClientMessage(problem, true);
                    }));
        }
        out.add(StationButton.action("heist_mail_run", "The Heist: the mail run", "the Hookshot puzzle", player -> run(player, "branch/heist@mail_run")));
        for (int round = 1; round <= 3; round++) {
            int which = round;
            out.add(StationButton.action("heist_boss_" + round, "The Mail Hook: round " + round, round == 1 ? "throw it a sack" : round == 2 ? "claw shut, signal arms" : "the tunnel",
                    player -> run(player, "heist@" + which)));
        }
        return out;
    }
}
