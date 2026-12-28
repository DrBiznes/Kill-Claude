package com.killclaude.rooms.content.branches.rink;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The Rink (J1): first two rooms, to try curling stones and ice sliding from the playground. */
@PlaygroundStation
public final class RinkStation extends BasicStation {
    public RinkStation() {
        super("rink", "THE RINK", District.WORLDS, 34, Blocks.PACKED_ICE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("both", "Both rooms", "from the door", player -> RinkPlay.enter(player, "in")),
                StationButton.action("hire", "1 Skate hire", "stone + plate", player -> RinkPlay.enter(player, "room_1")),
                StationButton.action("practice", "2 Practice", "ice + pins", player -> RinkPlay.enter(player, "room_2")),
                StationButton.action("reset", "Reset rink", "stones + pins", RinkPlay::resetAll));
    }
}
