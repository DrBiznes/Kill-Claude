package com.killclaude.rooms.shrine;

import com.killclaude.KillClaude;
import com.killclaude.combat.loot.WeaponLootModule;
import com.killclaude.rooms.block.RoomBlocks;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Shrine wiring: the cells round a middle one, and the block entity of the box and the two shrines of a run. The hammer's and the reels' own is with their cards. */
public final class ShrineModule {
    private ShrineModule() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KillClaude.MODID);

    /** Solid however low it is, or flowing water washes it away. */
    public static final DeferredBlock<ShrinePart> PART = BLOCKS.registerBlock("shrine_part", ShrinePart::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().forceSolidOn().sound(SoundType.WOOD));

    public static final Supplier<BlockEntityType<ShrineBlockEntity>> ENTITY = ENTITIES.register("shrine",
            () -> BlockEntityType.Builder.of(ShrineBlockEntity::new, WeaponLootModule.SHRINE_BOX.get(), RoomBlocks.COMBAT_SHRINE.get(), RoomBlocks.MOUNTAIN_SHRINE.get(), RoomBlocks.CHANCE_SHRINE.get()).build(null));

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
    }
}
