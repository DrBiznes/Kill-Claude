package com.killclaude.rooms.content.cold_storage;

import com.killclaude.KillClaude;
import com.killclaude.rooms.block.ClickBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Thaw's own blocks (art/blocks/thaw.py). */
public final class PoolBlocks {
    private PoolBlocks() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);

    /** One of the eight cells a load fills. Not seen itself: the load is a display that slides. */
    public static final DeferredBlock<Load> LOAD = BLOCKS.registerBlock("pool_load", Load::new, solid(SoundType.WOOD));
    /** Two blocks each way from its lowest corner. Only ever shown, never placed. */
    public static final DeferredBlock<Block> BARREL = BLOCKS.registerSimpleBlock("pool_barrel", solid(SoundType.WOOD)), WEIGHT = BLOCKS.registerSimpleBlock("pool_weight", solid(SoundType.ANVIL));
    public static final DeferredBlock<Lever> LEVER = BLOCKS.registerBlock("pool_lever", Lever::new, solid(SoundType.COPPER).lightLevel(state -> 10));

    /** The end of a piece of the shaft. */
    public static final DeferredBlock<Axle> AXLE = BLOCKS.registerBlock("pool_axle", Axle::new, solid(SoundType.FROGLIGHT).lightLevel(state -> 15));

    private static BlockBehaviour.Properties solid(SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().forceSolidOn().sound(sound);
    }

    /** Two pixels short on the side it faces, so that a turning piece clears the edge it reaches to: one that touches it stands still. */
    public static final class Axle extends Block {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        private static final VoxelShape NORTH = box(1, 0, 2, 15, 16, 16), SOUTH = box(1, 0, 0, 15, 16, 14);

        public Axle(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(FACING) == Direction.SOUTH ? SOUTH : NORTH;
        }
    }

    /** Nothing to see, so it darkens nothing round it either. */
    public static final class Load extends ClickBlock {
        public Load(Properties properties) {
            super(properties, false);
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 1;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }
    }

    /** A flake on one side, a drop on the other, and the arm points at what the room is now. It wants the block above it free. */
    public static final class Lever extends ClickBlock {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        public static final BooleanProperty COLD = BooleanProperty.create("cold");
        private static final MapCodec<ClickBlock> CODEC = simpleCodec(Lever::new);

        public Lever(Properties properties) {
            super(properties, true);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COLD, true));
        }

        @Override
        protected MapCodec<ClickBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, COLD);
        }
    }

    /** @param faces towards whoever pulls it */
    static BlockState lever(Direction faces, boolean cold) {
        return LEVER.get().defaultBlockState().setValue(Lever.FACING, faces).setValue(Lever.COLD, cold);
    }

    static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
