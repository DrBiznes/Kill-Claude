package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Baked rooms, stamped behind the board (ROOM_KIT §12). A room's button pressed again loads its next skin. */
@PlaygroundStation
public final class RoomsStation extends BasicStation {
    public RoomsStation() {
        super("rooms", "BAKED ROOMS", District.ROOMS, 10, Blocks.LIME_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.asPlayer("specimen", "Specimen", "the kit, clean", "killclaude room load dev/specimen"),
                StationButton.asPlayer("specimen_deep", "Specimen", "deep in a wing", "killclaude room load dev/specimen_deep"),
                StationButton.asPlayer("arena", "Arena room", "M1 arena, kit", "killclaude room load dev/arena"),
                StationButton.asPlayer("push", "Push room", "no tool", "killclaude room load dev/phys_push"),
                StationButton.asPlayer("tool", "Tool Use room", "physics puzzle", "killclaude room load dev/phys_tool"),
                StationButton.asPlayer("phys_arena", "Lift arena", "loose cover", "killclaude room load dev/phys_arena"),
                StationButton.command("reset", "Reset room", "as baked", "killclaude room reset"),
                StationButton.command("wave", "Room wave", "at its markers", "killclaude room wave"),
                StationButton.command("markers", "Markers", "show / hide", "killclaude room markers"));
    }
}
