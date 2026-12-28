package com.killclaude.rooms.content.cache;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.torpedo.Tube;
import com.killclaude.physics.torpedo.Tubes;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The torpedo tubes, the way to get around that only this world has (docs/layers/cache/README.md §5d). Three of them make a round:
 * from beside the way in up to the high shelf, from there over the chest to the iron whale, and from the whale to the east door.
 */
public final class CacheTubes {
    private CacheTubes() {}

    private static final String OWNER = "site/cache/torpedo";

    /** In the level's own coordinates. */
    public static final List<Tube> TUBES = List.of(
            Tube.of("shelf", new BlockPos(-22, Cache.SAND, 116), Vec3.atBottomCenterOf(new BlockPos(85, Cache.SHELF + 1, -84)), 18),
            Tube.of("whale", new BlockPos(94, Cache.SHELF, -75), Vec3.atBottomCenterOf(new BlockPos(-76, Cache.SAND + 1, 38)), 30),
            Tube.of("east", new BlockPos(-54, Cache.SAND, 32), Vec3.atBottomCenterOf(new BlockPos(90, Cache.DOOR_FLOOR + 1, 52)), 26));

    /** Ground they need level: x, z, radius. */
    static final List<int[]> KEPT = List.of(new int[] {-22, 116, 6}, new int[] {-76, 38, 7}, new int[] {-83, 43, 5}, new int[] {-54, 32, 7}, new int[] {90, 52, 7});

    static void build(Site site, Sculpt s) {
        BiConsumer<BlockPos, BlockState> set = (pos, state) -> s.set(pos.getX(), pos.getY(), pos.getZ(), state);
        for (Tube tube : TUBES) {
            tube.build(set);
            tube.mark(set);
            BlockPos in = BlockPos.containing(tube.behind()), out = BlockPos.containing(tube.land());
            site.route(in.getX(), in.getY(), in.getZ(), out.getX(), out.getY(), out.getZ());
            Vec3 side = new Vec3(-tube.speed().z, 0, tube.speed().x).normalize(), at = tube.behind().add(side.scale(9)).add(0, 6, 0);
            site.camera("tube_" + tube.id(), at.x, at.y, at.z, tube.seat().x, tube.seat().y + 2, tube.seat().z);
        }
        // A run that begins beside the first one.
        Tube first = TUBES.getFirst();
        site.arrival("tube", first.behind().x, first.behind().y, first.behind().z, first.yaw());
        site.onSetup.add(live -> live.play(new Loaded(live)));
    }

    private static final class Loaded extends Show {
        private final Tubes tubes;

        Loaded(LiveSite live) {
            super(live);
            Vec3 by = Vec3.atLowerCornerOf(live.site.origin);
            tubes = new Tubes(TUBES.stream().map(tube -> tube.moved(by)).toList(), OWNER, torpedo -> torpedo.addTag(Site.RUN_TAG));
        }

        @Override
        protected boolean play() {
            tubes.tick(site.level, site.playersHere());
            return false;
        }

        @Override
        public void end() {
            super.end();
            PhysicsRegistry.remove(site.level, OWNER);
        }
    }
}
