package com.killclaude.rooms.level;

import com.killclaude.layout.Wings;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.level.show.IdleWool;
import com.killclaude.rooms.level.show.TakeShow;
import com.killclaude.run.Run;
import java.util.Set;
import net.minecraft.world.level.block.Blocks;

/**
 * What a run puts into a level before anyone arrives: the chests that are there from the start, the open gates, the wools,
 * the loot and the level's own things. For a run that was left, all of it as it was then, from the level's facts. Silent: {@link LiveSite#sound} plays nothing meanwhile.
 */
final class SiteSetup {
    private SiteSetup() {}

    /** @param offered the wools this run can still win */
    static void run(LiveSite live, Set<String> offered) {
        Site site = live.site;
        Run run = live.run;
        live.chests().setup();
        for (String slot : site.slots) {
            if (run.wingAt(slot) == null) continue;
            live.portals().openGate(slot);
            // The door of a building opens with its wool: the way back out.
            if (site.doors.containsKey("gate_" + slot) && (!site.buildings.containsKey(slot) || run.isDone(slot))) live.openDoor("gate_" + slot);
        }
        for (Site.Fight fight : site.fights) {
            if (!live.isCleared(fight.id())) continue;
            fight.locks().forEach(live::openDoor);
            fight.opens().forEach(live::openDoor);
        }
        for (var wool : site.wools.entrySet()) {
            if (!offered.contains(wool.getKey())) continue;
            Site.Stand stand = site.stands.get(wool.getKey());
            if (run.isDone(wool.getKey())) {
                live.set(wool.getValue(), Blocks.AIR.defaultBlockState());
                if (stand != null) TakeShow.bloomed(live, stand, Wings.get(wool.getKey()));
                continue;
            }
            live.set(wool.getValue(), stand == null ? run.woolBlock(wool.getKey()) : RoomBlocks.WOOL_SPOT.get().defaultBlockState());
            if (stand != null) live.idle(new IdleWool(live, wool.getKey(), stand));
        }
        Lids.setup(live);
        live.loot().setup();
        Groves.setup(live);
        // The main area is the one with the monument.
        if (!site.slots.isEmpty()) run.showPlaced(live);
        site.onSetup.forEach(set -> set.accept(live));
    }
}
