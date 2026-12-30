package com.killclaude.rooms.content.sandbox.built.pyramid;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

/**
 * A gate and its lock.
 *
 * @param id     the {@code Site.Door} it moves
 * @param rooms  the two rooms it joins
 * @param faces  the blocks of the lock. One in a wall between two rooms has a face in each
 * @param from   the rooms the lock can be reached from
 * @param red    whether it is open while its lock is empty, and shut by a key
 * @param colour what lock and gate have in common
 */
record KeyGate(String id, List<String> rooms, List<BlockPos> faces, List<String> from, boolean red, Block colour) {
    boolean open(boolean key) {
        return key != red;
    }
}
