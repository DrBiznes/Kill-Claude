package com.killclaude.rooms.hook;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The block and the entity of this package. */
public final class HookParts {
    private HookParts() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    /** In the {@code killclaude:grapple_anchors} tag, so the Hookshot takes it for any other anchor. */
    public static final DeferredBlock<CrumblingAnchorBlock> CRUMBLING_ANCHOR = BLOCKS.registerBlock("crumbling_anchor", CrumblingAnchorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(-1.0f, 3600000.0f).sound(SoundType.SUSPICIOUS_SAND).lightLevel(state -> 8));

    /** Not saved: {@link Handles} puts it back. */
    public static final DeferredHolder<EntityType<?>, EntityType<HandleEntity>> HANDLE = ENTITIES.register("hook_handle",
            () -> EntityType.Builder.<HandleEntity>of(HandleEntity::new, MobCategory.MISC).sized(1.0f, 1.0f).clientTrackingRange(8).updateInterval(1).noSave().fireImmune().build("hook_handle"));

    static {
        ITEMS.registerSimpleBlockItem(CRUMBLING_ANCHOR);
    }

    public static BlockState crumbling(boolean cracked) {
        return CRUMBLING_ANCHOR.get().defaultBlockState().setValue(CrumblingAnchorBlock.CRACKED, cracked);
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(HANDLE.get(), LivingEntity.createLivingAttributes().build()));
        HookPlay.init();
    }
}
