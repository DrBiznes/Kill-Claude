package com.killclaude.world.hub.bench;

import com.killclaude.KillClaude;
import com.killclaude.run.RunManager;
import com.killclaude.run.Temperature;
import java.util.function.BiConsumer;
import java.util.function.ToDoubleFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/**
 * The blocks on the workbench, and the bench. Of most the server only knows that they stand there: what they are set to is each player's
 * own, so their game reads it, turns it and draws it ({@code client/BenchClient}). The big one in the middle is the {@link Temperature},
 * which belongs to the world: the server turns it and tells everybody.
 */
public final class Bench {
    private Bench() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KillClaude.MODID);

    /** The temperature is a block of its own, {@link #TEMPERATURE}. */
    public static final EnumProperty<Dial> SETS = EnumProperty.create("sets", Dial.class, dial -> dial != Dial.TEMPERATURE);

    public static final DeferredBlock<Block> DIAL = BLOCKS.registerBlock("dial", DialBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PODZOL).strength(-1, 3_600_000).sound(SoundType.COPPER).noOcclusion().noLootTable());
    /** Two blocks high, and wider than one: leave room beside it. */
    public static final DeferredBlock<Block> TEMPERATURE = BLOCKS.registerBlock("temperature_dial", TemperatureBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PODZOL).strength(-1, 3_600_000).sound(SoundType.COPPER).noOcclusion().noLootTable());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DialBlockEntity>> DIAL_ENTITY = ENTITIES.register("dial",
            () -> BlockEntityType.Builder.of(DialBlockEntity::new, DIAL.get(), TEMPERATURE.get()).build(null));

    /** Client side: how far a dial is turned, 0 to 1. For the robot; assigned by {@code BenchClient}. */
    public static volatile ToDoubleFunction<Dial> reading = dial -> -1;

    /** How many blocks the bench is long. */
    public static final int LENGTH = Dial.values().length + 2;

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        // Before the hub's own rule that furniture is only for looking at.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, Bench::onUse);
    }

    /** What a block on the bench sets, or null for any other block. */
    public static @Nullable Dial dial(BlockState state) {
        return state.is(DIAL.get()) ? state.getValue(SETS) : state.is(TEMPERATURE.get()) ? Dial.TEMPERATURE : null;
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().getBlockState(event.getPos()).is(TEMPERATURE.get())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) turn(player, event.getPos(), player.isSecondaryUseActive() ? -1 : 1);
    }

    private static void turn(ServerPlayer player, BlockPos at, int way) {
        MinecraftServer server = player.server;
        if (!server.isDedicatedServer() && !server.isSingleplayerOwner(player.getGameProfile())) {
            player.displayClientMessage(Component.translatable("killclaude.temperature.host"), true);
            return;
        }
        Temperature[] all = Temperature.values();
        int now = Temperature.next(server).ordinal(), next = Math.clamp(now + way, 0, all.length - 1);
        if (next == now) {
            player.level().playSound(null, at, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.8f, 0.7f);
            return;
        }
        Temperature.choose(server, all[next]);
        player.level().playSound(null, at, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 1, 0.7f + 0.3f * next);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.displayClientMessage(all[next].describe(), true);
        if (RunManager.current() != null) player.sendSystemMessage(Component.translatable("killclaude.temperature.next"));
    }

    /**
     * The whole bench: dials, the temperature with a gap on either side, levers.
     *
     * @param left   the bench's left end for whoever stands before it, on the floor
     * @param facing where the dials look
     */
    public static void build(BlockPos left, Direction facing, BiConsumer<BlockPos, BlockState> set) {
        Direction right = facing.getCounterClockWise();
        for (int i = 0; i < LENGTH; i++) set.accept(left.relative(right, i), (i == 0 || i == LENGTH - 1 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_PLANKS).defaultBlockState());
        for (Dial dial : Dial.values()) if (dial != Dial.TEMPERATURE) set.accept(at(left, facing, dial), DIAL.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing).setValue(SETS, dial));
        BlockState big = TEMPERATURE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        BlockPos middle = at(left, facing, Dial.TEMPERATURE);
        set.accept(middle, big);
        set.accept(middle.above(), big.setValue(TemperatureBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Where a dial stands on a bench built by {@link #build}. */
    public static BlockPos at(BlockPos left, Direction facing, Dial dial) {
        return left.relative(facing.getCounterClockWise(), dial.ordinal() + (dial.lever() ? 2 : dial == Dial.TEMPERATURE ? 1 : 0)).above();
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

    private static final class TemperatureBlock extends Block implements EntityBlock {
        private static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
        private static final VoxelShape ALONG_X = Block.box(0, 0, 4, 16, 16, 12), ALONG_Z = Block.box(4, 0, 0, 12, 16, 16);

        TemperatureBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, HALF);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ALONG_X : ALONG_Z;
        }

        @Override
        public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new DialBlockEntity(pos, state) : null;
        }

        /** It can be chosen in the party screen, at the gate and by a command too, so the dial looks by itself. */
        @Override
        public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide || state.getValue(HALF) == DoubleBlockHalf.UPPER ? null : (l, pos, s, entity) -> {
                if (entity instanceof DialBlockEntity dial && l.getServer() != null) dial.show(Temperature.next(l.getServer()));
            };
        }
    }

    /** There so that the pointer and the words can be drawn. Only the temperature is known to the server, and sent. */
    public static final class DialBlockEntity extends BlockEntity {
        private Temperature temperature = Temperature.WARM;

        DialBlockEntity(BlockPos pos, BlockState state) {
            super(DIAL_ENTITY.get(), pos, state);
        }

        public Temperature temperature() {
            return temperature;
        }

        private void show(Temperature now) {
            if (now == temperature) return;
            temperature = now;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            temperature = Temperature.byId(tag.getString("Temperature"));
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putString("Temperature", temperature.id());
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveCustomOnly(registries);
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
