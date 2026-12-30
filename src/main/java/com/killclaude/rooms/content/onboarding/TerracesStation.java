package com.killclaude.rooms.content.onboarding;

import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.stations.WorldStation;
import com.killclaude.rooms.content.onboarding.built.playhouse.Playhouse;
import com.killclaude.run.RunManager;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;

/** Layer 1. */
@PlaygroundStation
public final class TerracesStation extends WorldStation {
    public TerracesStation() {
        super(Onboarding.LAYER, Blocks.GRASS_BLOCK);
    }

    @Override
    protected List<StationButton> more() {
        return List.of(StationButton.command("wool", "Wool show", "take 1, place 3", "killclaude run trial wool terraces"),
                StationButton.command("lift", "The chairlift", "at its foot", "killclaude run trial lift terraces"),
                StationButton.action("hecklers", "Playhouse hecklers", "under the stage", player -> {
                    String map = Onboarding.LAYER.maps().stream().filter(m -> m.contains(Playhouse.ID)).findFirst().orElseThrow();
                    Component problem = RunManager.start(player.server, player.server.getPlayerList().getPlayers(), map, null, null, "place/under_" + Playhouse.ID);
                    if (problem != null) player.displayClientMessage(problem, true);
                }));
    }
}
