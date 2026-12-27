package com.killclaude.combat.belt;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.Vec3;

/** A floor that runs the way it faces. */
public class BeltBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<BeltBlock> CODEC = simpleCodec(BeltBlock::new);

    public BeltBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<BeltBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    /** Carried where it is moved: a player on their own client, everything else on the server. */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (entity.isControlledByLocalInstance()) {
            Direction way = state.getValue(FACING);
            entity.setDeltaMovement(entity.getDeltaMovement().add(way.getStepX() * BeltTuning.PUSH, 0, way.getStepZ() * BeltTuning.PUSH));
        }
        super.stepOn(level, pos, state, entity);
    }

    /** Which way whatever stands at {@code feet} is carried in a tick, for those that move themselves. */
    public static Vec3 carries(BlockGetter level, Vec3 feet) {
        BlockState state = level.getBlockState(BlockPos.containing(feet.x, feet.y - 0.2, feet.z));
        return state.getBlock() instanceof BeltBlock ? Vec3.atLowerCornerOf(state.getValue(FACING).getNormal()).scale(BeltTuning.SPEED) : Vec3.ZERO;
    }
}
