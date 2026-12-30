package com.killclaude.rooms.block;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * The staves of The Frontier's water tower, bare or with a thin hoop round their middle: iron, or painted a wool's colour.
 * Drawn by {@code art/blocks/tank_stave.py}. It is a whole cube of wood; the hoop is only in the texture.
 */
public final class TankStaveBlock extends Block {
    public static final EnumProperty<Band> BAND = EnumProperty.create("band", Band.class);

    /** Nothing, iron, and vanilla's sixteen colours under their own names. */
    public enum Band implements StringRepresentable {
        NONE, IRON, WHITE, ORANGE, MAGENTA, LIGHT_BLUE, YELLOW, LIME, PINK, GRAY, LIGHT_GRAY, CYAN, PURPLE, BLUE, BROWN, GREEN, RED, BLACK;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public TankStaveBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BAND, Band.NONE));
    }

    public static BlockState of(Band band) {
        return RoomBlocks.TANK_STAVE.get().defaultBlockState().setValue(BAND, band);
    }

    public static BlockState painted(DyeColor dye) {
        return of(Band.valueOf(dye.getName().toUpperCase(Locale.ROOT)));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BAND);
    }
}
