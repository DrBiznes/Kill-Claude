package com.killclaude.physics.deck;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Waxed planks, and the same in dark for a deck's edge. */
public final class DeckPlanksBlock extends Block {
    public static final BooleanProperty EDGE = BooleanProperty.create("edge");

    public DeckPlanksBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(EDGE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(EDGE);
    }
}
