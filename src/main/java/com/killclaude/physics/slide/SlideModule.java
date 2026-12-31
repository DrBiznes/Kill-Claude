package com.killclaude.physics.slide;

import com.killclaude.KillClaude;
import com.killclaude.physics.SableBridge;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wiring of the slides. */
public final class SlideModule {
    private SlideModule() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredBlock<IceBlock> ICE = BLOCKS.registerBlock("slide_ice", IceBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.ICE).strength(2.0f, 6.0f).friction(0.98f).sound(SoundType.GLASS).noLootTable());

    /** The same, but it pushes a sled on. */
    public static final DeferredBlock<BoostBlock> BOOST = BLOCKS.registerBlock("slide_boost", BoostBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).strength(2.0f, 6.0f).friction(0.98f).sound(SoundType.GLASS).noLootTable().lightLevel(state -> 10));

    /** What a sled is made of. There is no item of it. */
    public static final DeferredBlock<SledBlock> SLED = BLOCKS.registerBlock("sled_deck", SledBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1.0f, 3600000.0f).sound(SoundType.WOOD).noLootTable().noOcclusion());

    /** Lives in the sled's own block grid (tag {@code sable:retain_in_sub_level}). */
    public static final DeferredHolder<EntityType<?>, EntityType<SledSeatEntity>> SEAT = ENTITIES.register("sled_seat",
            () -> EntityType.Builder.<SledSeatEntity>of(SledSeatEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.1f).passengerAttachments(0f).clientTrackingRange(10).noSave().noSummon().fireImmune().build("sled_seat"));

    static {
        ITEMS.registerSimpleBlockItem(ICE);
        ITEMS.registerSimpleBlockItem(BOOST);
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        SableBridge.onPrePhysicsTick(FreeSled::physics);
        // Nothing hurts whoever sits on a sled: a ride's only danger is leaving the ice (james, 2026-12-31).
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LivingIncomingDamageEvent event) -> {
            if (event.getEntity().getVehicle() instanceof SledSeatEntity && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                FreeSled.tick(level);
                SledRun.tick(level);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            FreeSled.clear();
            SledRun.clear();
        });
    }
}
