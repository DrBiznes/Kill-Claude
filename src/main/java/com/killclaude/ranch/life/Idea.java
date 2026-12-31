package com.killclaude.ranch.life;

import com.killclaude.ranch.Building;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Something that idle pets may think of. Each has one object for the whole game, in {@link Ideas}; what goes on is an {@link Activity}. */
public interface Idea {
    /** Lower case, for the playground, tests and the log. */
    String id();

    /** How likely it is beside the others: 10 is usual, 0 is not now. Asked about twice a second, so it must be cheap. */
    default int weight(Meadow meadow) {
        return 10;
    }

    /** Ticks after its end until anybody thinks of it again by themselves. */
    default int rest() {
        return 200;
    }

    /** One of the rare moments: they come by themselves only now and then, and never two in a row ({@link Meadow}). */
    default boolean rare() {
        return false;
    }

    /** What has to stand on the ranch for it, at the level it takes at least. The playground builds it, and nobody thinks of it before. */
    default Map<Building, Integer> needs() {
        return Map.of();
    }

    /** Where one sees it best, for the playground and robots: where the eyes are, and what they look at. In level coordinates, like {@link HubRanch}. */
    default View view() {
        return new View(HubRanch.MIDDLE.add(-15, 6, 9), HubRanch.MIDDLE);
    }

    record View(Vec3 eyes, Vec3 at) {}

    /**
     * Makes the activity with some of {@code free} in it ({@link Activity#join}) and its places taken ({@link Activity#hold}). Moving them is
     * for {@link Activity#tick}.
     *
     * @param free nobody of these does anything, in no order. None wears a bundle
     * @return null if it can't be now: too few are free, or its place is taken
     */
    @Nullable Activity begin(Meadow meadow, List<HomePet> free);
}
