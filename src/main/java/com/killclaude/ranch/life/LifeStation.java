package com.killclaude.ranch.life;

import com.killclaude.playground.StationButton;
import com.killclaude.subagent.RanchStation;
import java.util.ArrayList;
import java.util.List;

/** The buttons on the board THE RANCH that show what they do at home, without waiting for it. */
final class LifeStation {
    private LifeStation() {}

    static List<StationButton> buttons() {
        List<StationButton> all = new ArrayList<>();
        all.add(show("toys", "Life: the toys", "seesaw, ball, barrel", "seesaw"));
        all.add(StationButton.action("life_all", "Life: all at once", "16 pets, 3 minutes", player -> RanchStation.go(player, 34, true, there -> Meadows.when(there, meadow -> meadow.everything(20 * 180)))));
        return all;
    }

    /** Twenty pets, and this begins as soon as they stand there. */
    private static StationButton show(String id, String title, String what, String idea) {
        return StationButton.action("life_" + id, title, what, player -> RanchStation.go(player, 20, true, there -> Meadows.when(there, meadow -> meadow.force(idea))));
    }
}
