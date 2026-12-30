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

/**
 * One of the fifteen pieces of a sled. The middle one draws all of it, a block and a half wide and three long (art/models/sled.bbmodel),
 * and only the boards under that drawing bump into things. The pieces round it are there for the sled's weight alone: with them it
 * turns and tips as it did when it was drawn three wide and five long (james, 2026-12-29: "the actual model is way too big looking").
 */
public final class SledBlock extends Block {
    public static final IntegerProperty X = IntegerProperty.create("x", 0, 2), Z = IntegerProperty.create("z", 0, 4);
    private static final MapCodec<SledBlock> CODEC = simpleCodec(SledBlock::new);
    /** Low enough to sit on what is drawn, high enough over the ice to stay off it in a hard landing. */
    static final double BOARDS_TOP = 6 / 16.0;
    private static final VoxelShape BOARDS = Block.box(0, 2, 0, 16, 6, 16), RIGHT = Block.box(12, 2, 0, 16, 6, 16), LEFT = Block.box(0, 2, 0, 4, 6, 16);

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
        int z = state.getValue(Z);
        if (z == 0 || z == 4) return net.minecraft.world.phys.shapes.Shapes.empty();
        return switch (state.getValue(X)) {
            case 0 -> RIGHT;
            case 1 -> BOARDS;
            default -> LEFT;
        };
    }

    @Override
    protected net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state) {
        return state.getValue(X) == 1 && state.getValue(Z) == 2 ? net.minecraft.world.level.block.RenderShape.MODEL : net.minecraft.world.level.block.RenderShape.INVISIBLE;
    }
}
