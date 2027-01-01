package com.killclaude.rooms.level;

import it.unimi.dsi.fastutil.HashCommon;
import java.util.Random;
import org.jetbrains.annotations.Nullable;

/**
 * Which shrine stands on a layer's shrine spot ({@link Site#shrineSpot}) in one run: one of them, never two (docs/LOOT.md,
 * "Shrines"). The seed alone decides. A new kind of shrine for the spot is one more value of {@link Kind}, and what puts it there in
 * {@link SiteLoot}.
 */
public final class SpotShrines {
    private SpotShrines() {}

    public enum Kind {
        CHANCE, COPY_PRESS
    }

    /** For the playground: this one on every layer, to try it. Null leaves it to the seed. */
    public static volatile @Nullable Kind forced;

    /** What stands on this level's spot, or null if it has none. */
    public static @Nullable Kind pick(Site site, long seed) {
        if (site.shrineSpot == null) return null;
        Kind kind = forced;
        if (kind != null) return kind;
        // Mixed, as the chests are, or neighbouring seeds would pick alike.
        return Kind.values()[new Random(HashCommon.mix(seed ^ site.id.hashCode() ^ 0x5B07L)).nextInt(Kind.values().length)];
    }
}
