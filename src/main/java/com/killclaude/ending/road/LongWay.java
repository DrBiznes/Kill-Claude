package com.killclaude.ending.road;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.layout.Layer;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biomes;

/**
 * The plan of The Long Way Home. x is east and the road goes north, so further on is a smaller z. Its middle is x 0.
 * Heights are of the floor's block; feet are one above.
 */
public final class LongWay {
    private LongWay() {}

    public static final String ID = "long_way";
    public static final Layer STAGE = Layer.stage(ID, LongWay::build);
    /** North of The Cache, with nothing round it. */
    public static final BlockPos ORIGIN = new BlockPos(0, 48, -4096);

    /** Floor of the rooms with the seam, and of the dead end and the boulevard behind it. */
    static final int HIGH = 100, LOW = 88;
    /** Where each stretch begins. */
    static final int CRASH = -176, DEAD_END = -422, BOULEVARD = -441, GATE = -800, SHORE = -852;

    static Site build() {
        Site site = new Site(ID, ORIGIN, 0x10A6A7L);
        site.biome = Biomes.WINDSWEPT_HILLS;
        Sculpt s = site.sculpt;
        Scraps.scatter(s);
        TwoVersions.build(site);
        Falling falling = Everything.build(site);
        Boulevard.build(site);
        HomeShore.build(site);
        site.onSetup.add(live -> live.play(new RoadShow(live, falling)));
        site.pits.add(box(-200, -60, SHORE + 26, 200, LOW - 22, 60));
        site.pits.add(box(-200, -60, SHORE - 200, 200, 8, SHORE + 26));
        // One way only, so "a way out" is a way to the end.
        site.route(HomeShore.DOOR.getX(), HomeShore.DOOR.getY(), HomeShore.DOOR.getZ(), 0, HIGH + 1, TwoVersions.START);
        return site;
    }
}
