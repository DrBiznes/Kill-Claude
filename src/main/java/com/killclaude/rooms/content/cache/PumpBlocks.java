package com.killclaude.rooms.content.cache;

import com.killclaude.KillClaude;
import com.killclaude.rooms.block.ClickBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The one block The Pump House has of its own: a wheel on the end of a pipe, to hit or to use. */
public final class PumpBlocks {
    private PumpBlocks() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);

    public static final DeferredBlock<Valve> VALVE = BLOCKS.registerBlock("pump_valve", Valve::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().forceSolidOn().sound(SoundType.COPPER).lightLevel(state -> state.getValue(Valve.OPEN) ? 12 : 4));

    /** Red and turned while water comes out of it. */
    public static final class Valve extends ClickBlock {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
        private static final MapCodec<ClickBlock> CODEC = simpleCodec(Valve::new);

        public Valve(Properties properties) {
            super(properties, true);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
        }

        @Override
        protected MapCodec<ClickBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, OPEN);
        }
    }

    static BlockState valve(Direction faces, boolean open) {
        return VALVE.get().defaultBlockState().setValue(Valve.FACING, faces).setValue(Valve.OPEN, open);
    }

    static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
