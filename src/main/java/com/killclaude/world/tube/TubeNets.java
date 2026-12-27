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

    public static @Nullable TubeNet of(Level level) {
        if (onTrial != null && level.dimension() == Level.OVERWORLD) return onTrial;
        if (level.dimension() == KcIds.PLAYGROUND) return TubePlot.net();
        if (level.dimension() == KcIds.HOMESTEAD) return HubTubes.inWorld(false);
        return level.dimension() == KcIds.HOMESTEAD_BEFORE ? HubTubes.inWorld(true) : null;
    }
}
