package com.killclaude.rooms.content.sandbox;

import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.stations.WorldStation;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Layer 2. */
@PlaygroundStation
public final class SandboxStation extends WorldStation {
    public SandboxStation() {
        super(SandboxLayer.LAYER, Blocks.SMOOTH_SANDSTONE);
    }

    /** On foot, with nothing alive in it, and a run that begins at the yacht. */
    @Override
    protected List<StationButton> more() {
        return List.of(
                StationButton.action("in", "Walk it", "the way in", player -> SandboxWalk.enter(player, "in")),
                StationButton.action("canyon", "Walk it", "the canyon", player -> SandboxWalk.enter(player, "canyon")),
                StationButton.action("castle", "Walk it", "the castle", player -> SandboxWalk.enter(player, "castle")),
                StationButton.action("dunes", "Walk it", "the dunes", player -> SandboxWalk.enter(player, "dunes")),
                place("yacht", "Sand yacht", "a run beside it"));
    }
}
