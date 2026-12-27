package com.killclaude.sound;

import com.killclaude.KillClaude;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The jukebox in Claude's house (docs/HUB.md §4a): two blocks tall, plays what the player at it has unlocked, to everybody in that hub, in
 * place of the hub's own songs. The list is a screen of the client's ({@code client/JukeboxScreen}); whether a song may play is decided here.
 */
public final class Jukebox {
    private Jukebox() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KillClaude.MODID);
    private static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final double REACH = 8;
    /** Ticks between two records of one player. */
    private static final int PATIENCE = 10;

    public static final DeferredBlock<Block> BLOCK = BLOCKS.registerBlock("hub_jukebox", JukeboxBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1, 3_600_000).sound(SoundType.WOOD).noOcclusion().noLootTable());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<JukeboxBlockEntity>> ENTITY = ENTITIES.register("hub_jukebox",
            () -> BlockEntityType.Builder.of(JukeboxBlockEntity::new, BLOCK.get()).build(null));

    /** Client side: the record that is on where this player is, or null. Assigned by {@code client/SoundClient}. */
    public static volatile Supplier<@Nullable Track> onNow = () -> null;

    private static final Map<UUID, Integer> LAST = new HashMap<>();

    static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
    }

    static void forget(UUID player) {
        LAST.remove(player);
    }

    static void stopped() {
        LAST.clear();
    }

    /** Both halves. @param facing where its front looks */
    public static void build(BlockPos foot, Direction facing, BiConsumer<BlockPos, BlockState> set) {
        BlockState state = BLOCK.get().defaultBlockState().setValue(FACING, facing);
        set.accept(foot, state);
        set.accept(foot.above(), state.setValue(HALF, DoubleBlockHalf.UPPER));
    }

    /**
     * A player at the jukebox asks for a song, or with an empty one for quiet.
     *
     * @return whether they got it
     */
    public static boolean use(ServerPlayer player, BlockPos at, String track) {
        Quiet music = Conductor.place(player.level());
        if (music == null || player.isSpectator() || !at.closerToCenterThan(player.position(), REACH) || !player.level().isLoaded(at)
                || !player.level().getBlockState(at).is(BLOCK.get())) return false;
        int now = player.server.getTickCount();
        Integer last = LAST.get(player.getUUID());
        if (last != null && now - last < PATIENCE) return false;
        if (track.isEmpty()) {
            if (music.chosen() == null) return false;
            music.stop();
        } else {
            Tracks.Entry entry = Tracks.jukebox().stream().filter(e -> e.track().id().equals(track)).findFirst().orElse(null);
            if (entry == null || !entry.open(Profiles.get(player, Worlds.PART), Profiles.get(player, Branches.PART))) return false;
            Conductor.Demo.off();
            music.play(entry.track(), Conductor.listeners(player.level()));
        }
        LAST.put(player.getUUID(), now);
        player.serverLevel().playSound(null, at, (track.isEmpty() ? KcSounds.JUKEBOX_STOP : KcSounds.JUKEBOX_CHANGE).get(), SoundSource.BLOCKS, 1, 1);
        return true;
    }

    private static final class JukeboxBlock extends Block implements EntityBlock {
        private static final VoxelShape DEEP_Z = Block.box(0, 0, 1, 16, 16, 15), DEEP_X = Block.box(1, 0, 0, 15, 16, 16);

        JukeboxBlock(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, HALF);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(FACING).getAxis() == Direction.Axis.Z ? DEEP_Z : DEEP_X;
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new JukeboxBlockEntity(pos, state) : null;
        }
    }

    /** Holds nothing. It is there so that the model can be drawn. */
    public static final class JukeboxBlockEntity extends BlockEntity implements GeoBlockEntity {
        private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), PLAY = RawAnimation.begin().thenPlay("change").thenLoop("play");

        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        private @Nullable Track shown;

        JukeboxBlockEntity(BlockPos pos, BlockState state) {
            super(ENTITY.get(), pos, state);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "music", 0, state -> {
                Track now = onNow.get();
                if (now != shown) {
                    shown = now;
                    state.getController().forceAnimationReset();
                }
                state.setAnimation(now == null ? IDLE : PLAY);
                return PlayState.CONTINUE;
            }));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }
    }
}
