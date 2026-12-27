package com.killclaude.rooms.level;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Ground the terrain keeps free for somebody to build on. Flat at block {@code y} for {@code radius} around
 * ({@code x}, {@code z}); {@link LevelChecks} makes sure of it and that you can walk to {@code approach}.
 *
 * @param faces    the side people come from: where the door and the front belong
 * @param approach feet position at the end of the road that leads here
 * @param reach    how hard it is to get to, for whoever picks by that
 */
public record Plot(String id, Kind kind, int x, int y, int z, int radius, Direction faces, BlockPos approach, Reach reach) {
    public enum Kind { ENTRY, LANDMARK, ARENA, BRANCH, SHRINE, SHOP, CHEST, TRAVEL, EASTER_EGG }

    public enum Reach { PLAIN, DETOUR, HIDDEN }

    /** Where someone standing in the middle has their feet. */
    public BlockPos feet() {
        return new BlockPos(x, y + 1, z);
    }
}
