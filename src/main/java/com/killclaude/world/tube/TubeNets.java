package com.killclaude.world.tube;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.hub.HubTubes;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Which tubes a dimension has. The same on both sides, from code alone. */
public final class TubeNets {
    private TubeNets() {}

    /** Tubes in the overworld, for a game test: its server has none of our dimensions. */
    public static volatile @Nullable TubeNet onTrial;

    /** What is land and what is water round a network. */
    public interface Ground {
        boolean dry(double x, double z);
    }

    /** Null where there is nothing worth drawing. The first call takes a moment, so not on a thread that anybody waits for. */
    public static @Nullable Ground ground(TubeNet net) {
        return net == HubTubes.inWorld(false) || net == HubTubes.inWorld(true) ? HubTubes.ground() : null;
    }

    public static @Nullable TubeNet of(Level level) {
        if (onTrial != null && level.dimension() == Level.OVERWORLD) return onTrial;
        if (level.dimension() == KcIds.PLAYGROUND) return TubePlot.net();
        if (level.dimension() == KcIds.HOMESTEAD) return HubTubes.inWorld(false);
        return level.dimension() == KcIds.HOMESTEAD_BEFORE ? HubTubes.inWorld(true) : null;
    }
}
