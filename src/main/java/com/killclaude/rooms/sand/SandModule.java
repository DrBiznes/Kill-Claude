package com.killclaude.rooms.sand;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wiring of the sand that rises and falls. */
public final class SandModule {
    private SandModule() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredBlock<SinkSandBlock> SAND = BLOCKS.registerBlock("sink_sand", SinkSandBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
            .strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.SAND).isSuffocating((state, level, pos) -> false));

    /** What falls from above while the sand comes in. Nothing touches it. */
    public static final DeferredBlock<Block> STREAM = BLOCKS.registerSimpleBlock("sand_stream", BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
            .strength(-1.0f, 3600000.0f).noLootTable().noCollission().noOcclusion().sound(SoundType.SAND));

    /** Only drawn by {@link SandWheel}, never placed. */
    public static final DeferredBlock<Block> WHEEL_LOOK = BLOCKS.registerSimpleBlock("sand_wheel", BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).noLootTable().noOcclusion());

    /** Not saved: the glass it belongs to puts it back. */
    public static final DeferredHolder<EntityType<?>, EntityType<SandWheel>> WHEEL = ENTITIES.register("sand_wheel",
            () -> EntityType.Builder.<SandWheel>of(SandWheel::new, MobCategory.MISC).sized(2.2f, 2.2f).clientTrackingRange(8).updateInterval(20).noSave().fireImmune().build("sand_wheel"));

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(WHEEL.get(), LivingEntity.createLivingAttributes().build()));
    }
}
