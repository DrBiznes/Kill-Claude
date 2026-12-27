package com.killclaude.rooms.content.sandbox;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Layer 2's land, to walk on or to play, before any run leads there. */
@PlaygroundStation
public final class SandboxStation extends BasicStation {
    public SandboxStation() {
        super("sandbox", "THE SANDBOX", District.PLOTS, 15, Blocks.SMOOTH_SANDSTONE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("run", "Play it", "a whole run", "killclaude run start sandbox"),
                StationButton.command("finale", "The castle", "ring the bell", "killclaude run trial finale sandbox"),
                StationButton.action("in", "Walk it", "the way in", player -> SandboxWalk.enter(player, "in")),
                StationButton.action("canyon", "Walk it", "the canyon", player -> SandboxWalk.enter(player, "canyon")),
                StationButton.action("castle", "Walk it", "the castle", player -> SandboxWalk.enter(player, "castle")),
                StationButton.action("dunes", "Walk it", "the dunes", player -> SandboxWalk.enter(player, "dunes")));
    }
}
