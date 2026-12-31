package com.killclaude.harbour;

import com.killclaude.KillClaude;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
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
 * The Harbour Star (docs/HUB.md §2e): Claude's burst as a lamp, on the beacons and on a plinth on the quay. It turns
 * slowly and always faces whoever looks at it. Pressing one calls every star nearby: they flare and ring.
 *
 * <p>A {@link #CROOKED} one, as in the hub before the win, has a gray ray and catches as it turns.
 */
public final class HarbourStar {
    private HarbourStar() {}

    /** The big ones, on the beacons. */
    public static final BooleanProperty GREAT = BooleanProperty.create("great");
    /** Something is wrong with it (docs/HUB.md §5). */
    public static final BooleanProperty CROOKED = BooleanProperty.create("crooked");
    /** How far off the other stars answer a call. */
    private static final int HEARD = 64;
    /** Ticks a call lasts, in which another one does nothing. */
    private static final int CALL = 80;
    private static final double REACH = 8;

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredBlock<Block> BLOCK = BLOCKS.registerBlock("harbour_star", Lamp::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_ORANGE).strength(-1, 3_600_000).sound(SoundType.LANTERN).lightLevel(state -> 15).noOcclusion().noLootTable());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Star>> ENTITY = ENTITIES.register("harbour_star",
            () -> BlockEntityType.Builder.of(Star::new, BLOCK.get()).build(null));

    private static final Map<UUID, Integer> LAST = new HashMap<>();

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToServer(HarbourStarPayload.TYPE, HarbourStarPayload.CODEC,
                (payload, ctx) -> {
                    if (ctx.player() instanceof ServerPlayer player) press(player, payload.at());
                }));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> LAST.clear());
    }

    /** Whether a player has ever pressed one, since the server started. For the robot. */
    public static boolean pressed(UUID player) {
        return LAST.containsKey(player);
    }

    /** The state to sculpt or set. */
    public static BlockState state(boolean great, boolean crooked) {
        return BLOCK.get().defaultBlockState().setValue(GREAT, great).setValue(CROOKED, crooked);
    }

    /**
     * A player presses a star.
     *
     * @return whether it was in reach and not already calling
     */
    public static boolean press(ServerPlayer player, BlockPos at) {
        if (player.isSpectator() || !at.closerToCenterThan(player.position(), REACH) || !player.level().isLoaded(at)
                || !player.level().getBlockState(at).is(BLOCK.get())) return false;
        int now = player.server.getTickCount();
        Integer last = LAST.get(player.getUUID());
        if (last != null && now - last < CALL) return false;
        LAST.put(player.getUUID(), now);
        call(player.serverLevel(), at);
        player.displayClientMessage(Component.translatable("killclaude.hub.star.called"), true);
        return true;
    }

    /** Every star round {@code at} flares and rings. */
    public static void call(ServerLevel level, BlockPos at) {
        for (Star star : near(level, at)) {
            BlockPos pos = star.getBlockPos();
            star.triggerAnim("turn", "flare");
            boolean great = star.getBlockState().getValue(GREAT);
            Vec3 middle = Vec3.atCenterOf(pos).add(0, great ? 1.7 : 0.75, 0);
            level.sendParticles(ParticleTypes.END_ROD, middle.x, middle.y, middle.z, great ? 40 : 16, 0.2, 0.2, 0.2, great ? 0.16 : 0.08);
            level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, great ? 4 : 1, star.getBlockState().getValue(CROOKED) ? 0.94F : 1.2F);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, great ? 4 : 1, 0.7F);
        }
    }

    private static List<Star> near(ServerLevel level, BlockPos at) {
        List<Star> out = new ArrayList<>();
        int reach = (HEARD >> 4) + 1;
        for (int cx = (at.getX() >> 4) - reach; cx <= (at.getX() >> 4) + reach; cx++) {
            for (int cz = (at.getZ() >> 4) - reach; cz <= (at.getZ() >> 4) + reach; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                for (BlockEntity entity : level.getChunk(cx, cz).getBlockEntities().values()) {
                    if (entity instanceof Star star && entity.getBlockPos().closerThan(at, HEARD)) out.add(star);
                }
            }
        }
        return out;
    }

    /** Puts one down. */
    public static void build(BlockPos at, boolean great, boolean crooked, BiConsumer<BlockPos, BlockState> set) {
        set.accept(at, state(great, crooked));
    }

    public static final class Lamp extends Block implements EntityBlock {
        private static final VoxelShape STAND = Block.box(4, 0, 4, 12, 10, 12);

        Lamp(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(GREAT, false).setValue(CROOKED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(GREAT, CROOKED);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return STAND;
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Star(pos, state);
        }
    }

    /** Holds nothing. It is there so that the model can be drawn and can flare. */
    public static final class Star extends BlockEntity implements GeoBlockEntity {
        private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), CAUGHT = RawAnimation.begin().thenLoop("idle_before"),
                FLARE = RawAnimation.begin().thenPlay("flare");

        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        Star(BlockPos pos, BlockState state) {
            super(ENTITY.get(), pos, state);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "turn", 5, state -> {
                @Nullable BlockState block = getBlockState();
                state.setAnimation(block.getValue(CROOKED) ? CAUGHT : IDLE);
                return PlayState.CONTINUE;
            }).triggerableAnim("flare", FLARE));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }
    }
}
