package com.killclaude.physics.slide;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One of the fifteen pieces of a sled. Only its boards bump into things: what is under them is held up by {@link FreeSled}. */
public final class SledBlock extends Block {
    public static final IntegerProperty X = IntegerProperty.create("x", 0, 2), Z = IntegerProperty.create("z", 0, 4);
    private static final MapCodec<SledBlock> CODEC = simpleCodec(SledBlock::new);
    private static final VoxelShape BOARDS = Block.box(0, 12, 0, 16, 16, 16);

    public SledBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(X, 1).setValue(Z, 2));
    }

    @Override
    protected MapCodec<SledBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(X, Z);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BOARDS;
    }
}
