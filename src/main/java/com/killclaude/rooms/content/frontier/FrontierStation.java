package com.killclaude.rooms.content.frontier;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The Frontier, while it is not a layer: ride its land from the playground, and play its two games. */
@PlaygroundStation
public final class FrontierStation extends BasicStation {
    public FrontierStation() {
        super(Frontier.ID, "THE FRONTIER", District.WORLDS, 300, Blocks.RED_TERRACOTTA);
    }

    @Override
    public int columns() {
        return 2;
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>(List.of(
                StationButton.action("in", "Ride it", "the stage stop", player -> FrontierWalk.enter(player, "in")),
                StationButton.action("station", "Ride it", "the station", player -> FrontierWalk.enter(player, "station")),
                StationButton.action("eye", "Ride it", "under the Eye", player -> FrontierWalk.enter(player, "eye")),
                StationButton.action("hall", "Ride it", "the Long Hall", player -> FrontierWalk.enter(player, "hall")),
                StationButton.action("windows", "Ride it", "the Windows", player -> FrontierWalk.enter(player, "windows")),
                StationButton.action("ranch", "Ride it", "the ranch", player -> FrontierWalk.enter(player, "ranch")),
                StationButton.action("gallery", "Ride it", "the shooting gallery", player -> FrontierWalk.enter(player, "gallery")),
                StationButton.action("horse", "My horse", "bring it here", FrontierWalk::callHorse),
                StationButton.action("carrots", "Carrots", "six again", FrontierWalk::carrots)));
        for (int heat = 1; heat <= 3; heat++) {
            int which = heat;
            out.add(StationButton.action("heat_" + heat, "The Derby: heat " + heat, heat == 1 ? "twice round" : heat == 2 ? "the steeplechase" : "out and back",
                    player -> FrontierWalk.then(player, "ranch", p -> Derby.start(p.serverLevel(), which, FrontierWalk.walkers(p.server)))));
        }
        for (int round = 1; round <= 3; round++) {
            int which = round;
            out.add(StationButton.action("round_" + round, "Few-Shot: round " + round, round == 1 ? "cans and ducks" : round == 2 ? "the painted street" : "The Barker",
                    player -> FrontierWalk.then(player, "gallery", p -> {
                        if (Derby.phase() == Derby.Phase.IDLE || Derby.phase() == Derby.Phase.OVER) FewShot.start(p.serverLevel(), which, FrontierWalk.walkers(p.server));
                    })));
        }
        out.add(StationButton.command("last_call", "Last Call", "the saloon brawl", "killclaude run branch " + LastCall.ID));
        return out;
    }
}
