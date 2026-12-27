package com.killclaude.rooms.building;

import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** A block whose look depends on what is beside it. A sculpted level asks once, when it is finished: nothing updates a stamped block. */
public interface JoinsNeighbours {
    BlockState joined(BlockState state, Function<Direction, BlockState> beside);
}
