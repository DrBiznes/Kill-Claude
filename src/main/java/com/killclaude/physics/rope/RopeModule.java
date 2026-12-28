package com.killclaude.physics.rope;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wiring of the ropes. */
public final class RopeModule {
    private RopeModule() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredBlock<RopeBlock> BLOCK = BLOCKS.registerBlock("rope", RopeBlock::new,
            BlockBehaviour.Properties.of().noCollission().noOcclusion().replaceable().noLootTable().strength(-1, 3600000).pushReaction(PushReaction.BLOCK));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RopeBlockEntity>> BLOCK_ENTITY = BLOCK_ENTITIES.register("rope",
            () -> BlockEntityType.Builder.of(RopeBlockEntity::new, BLOCK.get()).build(null));
    /** One that is tied during a run. */
    public static final DeferredHolder<EntityType<?>, EntityType<RopeEntity>> ENTITY = ENTITIES.register("rope",
            () -> EntityType.Builder.<RopeEntity>of(RopeEntity::new, MobCategory.MISC).sized(0.1f, 0.1f).clientTrackingRange(10).updateInterval(2)
                    .noSave().noSummon().fireImmune().build("rope"));

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITIES.register(modBus);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) Ropes.tick(level);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Ropes.clear());
    }
}
