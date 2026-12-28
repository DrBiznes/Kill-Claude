package com.killclaude.playground.stations;

import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Station;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.Stations;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;

/** For every world a board of its branches: from its door above, its boss below. Read from {@link Layer#branches}, so a new branch is on it by itself. */
@PlaygroundStation
public final class BranchBoards implements Stations.Many {
    @Override
    public List<? extends Station> stations() {
        return Layers.ALL.stream().map(Board::new).toList();
    }

    private static final class Board extends BasicStation {
        private final Layer layer;

        Board(Layer layer) {
            super(layer.id() + "_branches", layer.title().getString().toUpperCase(Locale.ROOT) + ": BRANCHES", District.WORLDS, 11 + 10 * Layers.ALL.indexOf(layer), Blocks.BLACK_CONCRETE);
            this.layer = layer;
        }

        @Override
        public int rows() {
            return 2;
        }

        @Override
        public List<StationButton> buttons() {
            List<StationButton> doors = new ArrayList<>(), bosses = new ArrayList<>();
            for (Wings.Wing wing : layer.branches()) {
                doors.add(StationButton.command(wing.id(), wing.title().getString(), "from its door", "killclaude run branch " + wing.id()));
                // Without a boss it still ends in a fight.
                bosses.add(StationButton.command(wing.id() + "_boss", wing.boss() == null ? "Its last fight" : boss(wing.boss()), "the boss", "killclaude run boss " + wing.id()));
            }
            doors.addAll(bosses);
            return doors;
        }
    }

    static String boss(ResourceLocation id) {
        return BuiltInRegistries.ENTITY_TYPE.get(id).getDescription().getString();
    }
}
