package com.killclaude.rooms.chest;

import com.killclaude.KillClaude;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Chest wiring: a block for each kind, one block entity for all of them, the packets. */
public final class ChestModule {
    private ChestModule() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KillClaude.MODID);

    private static final Map<ChestKind, DeferredBlock<ChestBlock>> CHESTS = new EnumMap<>(ChestKind.class);
    public static final DeferredBlock<ChestPartBlock> PART = BLOCKS.register("chest_part", () -> new ChestPartBlock(properties(0)));

    static {
        for (ChestKind kind : ChestKind.values()) CHESTS.put(kind, BLOCKS.register(kind.id, () -> new ChestBlock(properties(kind.light), kind)));
    }

    public static final Supplier<BlockEntityType<ChestBlockEntity>> ENTITY = ENTITIES.register("chest",
            () -> BlockEntityType.Builder.of(ChestBlockEntity::new, CHESTS.values().stream().map(DeferredBlock::get).toArray(ChestBlock[]::new)).build(null));

    public static ChestBlock block(ChestKind kind) {
        return CHESTS.get(kind).get();
    }

    /** Solid however low it is, or flowing water washes it away. */
    private static BlockBehaviour.Properties properties(int light) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().forceSolidOn().sound(SoundType.WOOD).lightLevel(state -> light);
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(ChestPayload.TYPE, ChestPayload.CODEC, (payload, ctx) -> ChestPayload.onReceive.accept(payload));
            registrar.playToServer(ChestUsePayload.TYPE, ChestUsePayload.CODEC, (payload, ctx) -> {
                if (ctx.player() instanceof ServerPlayer player) Chests.clicked(player, payload);
            });
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> Chests.tickAll());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Chests.forgetAll());
    }
}
