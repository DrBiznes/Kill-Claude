package com.killclaude.physics.toys;

import com.killclaude.KillClaude;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wiring of the physics toys. */
public final class ToysModule {
    private ToysModule() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredBlock<BarrelBlock> BARREL = BLOCKS.registerBlock("rolling_barrel", BarrelBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f, 3.0f).sound(SoundType.WOOD).noOcclusion());

    /** The same barrel with a fuse: what makes it go off is whoever put it there ({@code BoatKegs}). */
    public static final DeferredBlock<BarrelBlock> POWDER_KEG = BLOCKS.registerBlock("powder_keg", BarrelBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0f, 3.0f).sound(SoundType.WOOD).noOcclusion());

    /** Lives in the swing's own block grid, so it goes where the swing goes on both sides (tag {@code sable:retain_in_sub_level}). */
    public static final DeferredHolder<EntityType<?>, EntityType<SwingSeatEntity>> SWING_SEAT = ENTITIES.register("swing_seat",
            () -> EntityType.Builder.<SwingSeatEntity>of(SwingSeatEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.1f).passengerAttachments(0f).clientTrackingRange(10).noSave().noSummon().fireImmune().build("swing_seat"));

    static {
        ITEMS.registerSimpleBlockItem(BARREL);
        ITEMS.registerSimpleBlockItem(POWDER_KEG);
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                Barrels.tick(level);
                Pillars.tick(level);
                Swings.tick(level);
                ToyPlot.tick(level);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            Barrels.clear();
            Pillars.clear();
            Swings.clear();
        });
    }
}
