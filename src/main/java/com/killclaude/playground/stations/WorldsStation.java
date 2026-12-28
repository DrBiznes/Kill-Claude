package com.killclaude.playground.stations;

import com.killclaude.layout.Layers;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Every world in a column: play it, its last boss, its own boards. On the plaza, because it is what is tried most. */
@PlaygroundStation
public final class WorldsStation extends BasicStation {
    public WorldsStation() {
        super("worlds", "WORLDS", District.PLAZA, 15, Blocks.BLACK_CONCRETE);
    }

    @Override
    public int rows() {
        return 3;
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        Layers.ALL.forEach(layer -> out.add(StationButton.command(layer.id(), layer.title().getString(), "play it", "killclaude run start " + layer.maps().getFirst())));
        Layers.ALL.forEach(layer -> out.add(WorldStation.lastBoss(layer.finals().getFirst())));
        Layers.ALL.forEach(layer -> out.add(StationButton.action("go_" + layer.id(), layer.title().getString(), "its boards", player -> PlaygroundBuilder.toBoard(player, layer.id()))));
        return out;
    }
}
