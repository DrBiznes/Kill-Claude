package com.killclaude.rooms.content.cache;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.show.Show;

/** The tide of one run in The Cache, from the first turn of the wheel on. It is low again when the run leaves. */
final class TideShow extends Show {
    private static final String KEY = "tide";
    private final Tide.Ring ring;

    private TideShow(LiveSite live) {
        super(live);
        ring = new Tide.Ring("cache", live.level, live.site.origin, live.site.origin.getY() + Cache.LAGOON_FLOOR);
    }

    static void turn(LiveSite live) {
        TideShow tide = (TideShow) live.memory().get(KEY);
        if (tide == null) {
            tide = new TideShow(live);
            live.memory().put(KEY, tide);
            live.play(tide);
        }
        tide.ring.startToggle();
    }

    @Override
    protected boolean play() {
        ring.tick();
        return false;
    }

    @Override
    public void end() {
        ring.cleanup();
        super.end();
    }
}
