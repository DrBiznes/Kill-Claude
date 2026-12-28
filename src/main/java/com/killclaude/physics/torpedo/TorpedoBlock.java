package com.killclaude.physics.torpedo;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One of the four pieces of a torpedo, which lies from north to south with its nose in the south. Drawn by {@code art/physics/torpedo.py}. */
public final class TorpedoBlock extends Block {
    /** 0 to 3 from the tail to the nose. Drawn in the air only: {@link #STERN} is the tail without its screw, {@link #SCREW} the screw alone. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 5);
    public static final int STERN = 4, SCREW = 5;
    private static final MapCodec<TorpedoBlock> CODEC = simpleCodec(TorpedoBlock::new);
    /** As thick as the hull: what is seen lies on the floor. */
    private static final VoxelShape SHAPE = Block.box(1.5, 1.5, 0, 14.5, 14.5, 16);

    public TorpedoBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PART, 0));
    }

    @Override
    protected MapCodec<TorpedoBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
