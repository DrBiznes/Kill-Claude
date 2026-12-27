package com.killclaude.rooms.building;

import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A full block with a frame, left out towards neighbours of the same kind: a wall of them reads as one large panel. */
public class JoinedBlock extends Block implements JoinsNeighbours {
    private static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;

    public JoinedBlock(Properties properties) {
        super(properties);
        BlockState alone = stateDefinition.any();
        for (BooleanProperty side : SIDES.values()) alone = alone.setValue(side, false);
        registerDefaultState(alone);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        SIDES.values().forEach(builder::add);
    }

    @Override
    public BlockState joined(BlockState state, Function<Direction, BlockState> beside) {
        for (Direction dir : Direction.values()) state = state.setValue(SIDES.get(dir), beside.apply(dir).is(this));
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return joined(defaultBlockState(), dir -> context.getLevel().getBlockState(context.getClickedPos().relative(dir)));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState next, LevelAccessor level, BlockPos pos, BlockPos nextPos) {
        return state.setValue(SIDES.get(dir), next.is(this));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return moved(state, rotation::rotate);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return moved(state, mirror::mirror);
    }

    private static BlockState moved(BlockState state, Function<Direction, Direction> to) {
        BlockState out = state;
        for (Direction dir : Direction.values()) out = out.setValue(SIDES.get(to.apply(dir)), state.getValue(SIDES.get(dir)));
        return out;
    }
}
