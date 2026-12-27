package com.killclaude.rooms.building;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** One tile of any puzzle. It only shows a state; the puzzle sets it. During a run, through {@code LiveSite.set}. */
public final class PuzzleTile extends Block {
    public enum Mark implements StringRepresentable {
        /** Dark, an empty square. */
        OFF,
        /** Lit, a thick square: touched, or part of the line. */
        ON,
        /** Green with a tick: solved, and it stays so. */
        DONE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Mark> MARK = EnumProperty.create("mark", Mark.class);

    public PuzzleTile(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MARK, Mark.OFF));
    }

    public BlockState showing(Mark mark) {
        return defaultBlockState().setValue(MARK, mark);
    }

    static int light(BlockState state) {
        return switch (state.getValue(MARK)) {
            case OFF -> 0;
            case ON -> 9;
            case DONE -> 6;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MARK);
    }
}
