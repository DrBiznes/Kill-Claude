package com.killclaude.world.tube;

import com.killclaude.KcIds;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Which tubes a dimension has. The same on both sides, from code alone. */
public final class TubeNets {
    private TubeNets() {}

    public static @Nullable TubeNet of(Level level) {
        return level.dimension() == KcIds.PLAYGROUND ? TubePlot.net() : null;
    }
}
