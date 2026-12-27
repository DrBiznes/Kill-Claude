package com.killclaude.rooms.content.sandbox;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Layer 2's land, to walk on before any run goes there. */
@PlaygroundStation
public final class SandboxStation extends BasicStation {
    public SandboxStation() {
        super("sandbox", "THE SANDBOX", District.PLOTS, 15, Blocks.SMOOTH_SANDSTONE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("in", "Walk it", "the way in", player -> SandboxWalk.enter(player, "in")),
                StationButton.action("canyon", "Walk it", "the canyon", player -> SandboxWalk.enter(player, "canyon")),
                StationButton.action("castle", "Walk it", "the castle", player -> SandboxWalk.enter(player, "castle")),
                StationButton.action("dunes", "Walk it", "the dunes", player -> SandboxWalk.enter(player, "dunes")),
                StationButton.command("run", "Play it", "no monument yet", "killclaude run start sandbox"),
                StationButton.command("loot", "Play it", "with 200 Tokens", "killclaude run trial loot sandbox"),
                StationButton.command("shop", "Play it", "in the bucket", "killclaude run trial shop sandbox"),
                StationButton.command("moves", "Play it", "with every move", "killclaude run trial moves sandbox"));
    }
}
