package com.killclaude.rooms.content.branches.finders_keepers;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.hook.HookPlay;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Playground board for Finders Keepers (first two rooms: The Counter and Shelves A to F). */
@PlaygroundStation
public final class FindersKeepersStation extends BasicStation {
    public FindersKeepersStation() {
        super(FindersKeepers.ID, "FINDERS KEEPERS", District.PLOTS, 36, Blocks.GOLD_BLOCK);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("fk_door", "From door", "Rooms 1 & 2", player -> HookPlay.fromDoor(FindersKeepers.ID)),
                StationButton.action("fk_shelves", "Room 2: Shelves", "jump if in run", player -> {
                    Run run = RunManager.current();
                    LiveSite live = run == null ? null : run.siteOf(player);
                    if (live != null && FindersKeepers.ID.equals(live.site.id)) {
                        Site.Arrival arrival = live.site.arrivals.get("shelves");
                        if (arrival != null) {
                            run.teleport(player, live.site.world(arrival.pos()), arrival.yaw());
                            return;
                        }
                    }
                    HookPlay.fromDoor(FindersKeepers.ID);
                }));
    }
}
