package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Station;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.Stations;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.level.block.Blocks;

/** The first board of a street: a way to every other board on it, and back to the plaza. Fills itself. */
public final class DirectoryStation extends BasicStation {
    private DirectoryStation(District district) {
        super("find_" + district.name().toLowerCase(Locale.ROOT), "ON THIS STREET", district, 0, Blocks.LIGHT_GRAY_CONCRETE);
    }

    @PlaygroundStation
    public static final class Each implements Stations.Many {
        @Override
        public List<? extends Station> stations() {
            return Arrays.stream(District.values()).filter(District::street).map(DirectoryStation::new).toList();
        }
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        out.add(StationButton.action("plaza", "Back", "to the plaza", player -> PlaygroundBuilder.arrive(player, District.PLAZA)));
        for (Station station : Stations.all()) {
            if (station.district() != district() || station == this) continue;
            out.add(StationButton.action(station.id(), station.title(), "", player -> PlaygroundBuilder.toBoard(player, station.id())));
        }
        return out;
    }
}
