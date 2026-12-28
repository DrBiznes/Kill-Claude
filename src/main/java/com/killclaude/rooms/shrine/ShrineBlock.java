package com.killclaude.rooms.shrine;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The block in the middle of one of the models. Those round it are {@link ShrinePart}. */
public interface ShrineBlock extends EntityBlock {
    ShrineKind shrine();

    /** Whether it is open, or used up: how the model stands. */
    default boolean on(BlockState state) {
        return false;
    }

    static Direction facing(BlockState state) {
        return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    /** For each way it can face, what of it is in its own block. Nothing may stick out of that, or it can be walked into but not pointed at. */
    static Map<Direction, VoxelShape> shapes(ShrineKind kind) {
        Map<Direction, VoxelShape> out = new EnumMap<>(Direction.class);
        for (Direction facing : Direction.Plane.HORIZONTAL) out.put(facing, Shapes.join(kind.shape(facing), Shapes.block(), BooleanOp.AND));
        return out;
    }
}
