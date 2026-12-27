package com.killclaude.rooms.hook;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** An anchor made of sand. Whoever hangs on it cracks it, and then it falls ({@link Weights}). */
public class CrumblingAnchorBlock extends Block {
    public static final BooleanProperty CRACKED = BooleanProperty.create("cracked");

    public CrumblingAnchorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(CRACKED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CRACKED);
    }
}
