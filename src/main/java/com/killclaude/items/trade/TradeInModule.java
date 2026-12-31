package com.killclaude.items.trade;

import com.killclaude.KillClaude;
import com.killclaude.rooms.block.ClickBlock;
import com.killclaude.rooms.shrine.ShrineBlock;
import com.killclaude.rooms.shrine.ShrineKind;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The trade-in machine (docs/COMBAT_AND_ITEMS.md §2.2b). What it does is in {@link TradeIn}. */
public final class TradeInModule {
    private TradeInModule() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredBlock<TradeInBlock> BLOCK = BLOCKS.registerBlock("trade_in", TradeInBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(-1, 3600000).noLootTable().noOcclusion().forceSolidOn().sound(SoundType.COPPER).lightLevel(state -> 10));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TradeInEntity>> ENTITY = ENTITIES.register("trade_in",
            () -> BlockEntityType.Builder.of(TradeInEntity::new, BLOCK.get()).build(null));

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> TradeIn.clear());
    }

    /**
     * The middle of the machine, two blocks wide and under three high. Whoever places it puts the solid cells round it, as with a shrine:
     * {@code ShrineModule.PART.get().around(ShrineKind.PRESS, ...)}. Only the use button counts: a swing in a fight beside it must not give anything away.
     */
    public static final class TradeInBlock extends ClickBlock implements ShrineBlock {
        public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        private static final Map<Direction, VoxelShape> SHAPES = ShrineBlock.shapes(ShrineKind.PRESS);

        TradeInBlock(Properties properties) {
            super(properties, true);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public ShrineKind shrine() {
            return ShrineKind.PRESS;
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        public boolean takesHits() {
            return false;
        }

        @Override
        public boolean click(ServerPlayer player, BlockPos pos) {
            if (player.level().getBlockEntity(pos) instanceof TradeInEntity machine) TradeIn.click(player, machine);
            return true;
        }

        @Override
        public TradeInEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new TradeInEntity(pos, state);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES.get(state.getValue(FACING));
        }
    }
}
