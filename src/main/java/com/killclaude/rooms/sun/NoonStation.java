package com.killclaude.rooms.sun;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.hook.HookPlay;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The Sandbox's two other hidden branches, each from its door or straight at its last room. */
@PlaygroundStation
public final class NoonStation extends BasicStation {
    public NoonStation() {
        super("noon_and_toys", "NOON AND TOYS", District.PLOTS, 27, Blocks.SMOOTH_SANDSTONE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(StationButton.action("high_noon", "High Noon", "from the door", player -> HookPlay.fromDoor("high_noon")),
                StationButton.command("high_noon_end", "High Noon", "its last room", "killclaude run boss high_noon"),
                StationButton.action("toy_chest", "Toy Chest", "not finished: door", player -> HookPlay.fromDoor("toy_chest")),
                StationButton.command("toy_chest_end", "Toy Chest", "not finished: end", "killclaude run boss toy_chest"));
    }
}
