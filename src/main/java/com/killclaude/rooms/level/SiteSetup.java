package com.killclaude.rooms.level;

import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.level.show.IdleWool;
import com.killclaude.run.Run;
import java.util.Set;

/**
 * What a run puts into a level before anyone arrives: the chests that are there from the start, the open gates, the wools,
 * the loot and the level's own things. Silent: {@link LiveSite#sound} plays nothing meanwhile.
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
            if (site.doors.containsKey("gate_" + slot) && !site.buildings.containsKey(slot)) live.openDoor("gate_" + slot);
        }
        for (var wool : site.wools.entrySet()) {
            if (!offered.contains(wool.getKey())) continue;
            Site.Stand stand = site.stands.get(wool.getKey());
            live.set(wool.getValue(), stand == null ? run.woolBlock(wool.getKey()) : RoomBlocks.WOOL_SPOT.get().defaultBlockState());
            if (stand != null) live.idle(new IdleWool(live, wool.getKey(), stand));
        }
        live.loot().setup();
        if (site.onSetup != null) site.onSetup.accept(live);
    }
}
