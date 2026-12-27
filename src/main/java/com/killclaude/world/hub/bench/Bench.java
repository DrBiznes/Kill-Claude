package com.killclaude.world.hub.bench;

import com.killclaude.KillClaude;
import java.util.function.BiConsumer;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The blocks on the workbench, and the bench. The server only knows that they stand there: what they are set to is each player's own, so
 * their game reads it, turns it and draws it ({@code client/BenchClient}).
 */
public final class Bench {
    private Bench() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KillClaude.MODID);

    public static final EnumProperty<Dial> SETS = EnumProperty.create("sets", Dial.class);

    public static final DeferredBlock<Block> DIAL = BLOCKS.registerBlock("dial", DialBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PODZOL).strength(-1, 3_600_000).sound(SoundType.COPPER).noOcclusion().noLootTable());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DialBlockEntity>> DIAL_ENTITY = ENTITIES.register("dial",
            () -> BlockEntityType.Builder.of(DialBlockEntity::new, DIAL.get()).build(null));

    /** Client side: how far a dial is turned, 0 to 1. For the robot; assigned by {@code BenchClient}. */
    public static volatile ToDoubleFunction<Dial> reading = dial -> -1;

    /** How many blocks the bench is long. */
    public static final int LENGTH = Dial.values().length + 1;

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
    }

    /**
     * The whole bench, with a lantern between the dials and the levers.
     *
     * @param left   the bench's left end for whoever stands before it, on the floor
     * @param facing where the dials look
     */
    public static void build(BlockPos left, Direction facing, BiConsumer<BlockPos, BlockState> set) {
        Direction right = facing.getCounterClockWise();
        for (int i = 0; i < LENGTH; i++) set.accept(left.relative(right, i), (i == 0 || i == LENGTH - 1 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_PLANKS).defaultBlockState());
        for (Dial dial : Dial.values()) set.accept(at(left, facing, dial), DIAL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing).setValue(SETS, dial));
        set.accept(left.relative(right, Dial.BOBBING.ordinal()).above(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
    }

    /** Where a dial stands on a bench built by {@link #build}. */
    public static BlockPos at(BlockPos left, Direction facing, Dial dial) {
        return left.relative(facing.getCounterClockWise(), dial.ordinal() + (dial.lever() ? 1 : 0)).above();
    }

    private static final class DialBlock extends Block implements EntityBlock {
        private static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        private static final VoxelShape ALONG_X = Block.box(1, 0, 4, 15, 13, 12), ALONG_Z = Block.box(4, 0, 1, 12, 13, 15);

        DialBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(SETS, Dial.VOLUME));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, SETS);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ALONG_X : ALONG_Z;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new DialBlockEntity(pos, state);
        }
    }

    /** Holds nothing. It is there so that the pointer and the words can be drawn. */
    public static final class DialBlockEntity extends BlockEntity {
        DialBlockEntity(BlockPos pos, BlockState state) {
            super(DIAL_ENTITY.get(), pos, state);
        }
    }
}
