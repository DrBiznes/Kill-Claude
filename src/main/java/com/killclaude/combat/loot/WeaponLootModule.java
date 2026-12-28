package com.killclaude.combat.loot;

import com.killclaude.KillClaude;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the weapon shrine, the version of a weapon, and weapon loot ({@link WeaponLoot}) with the run's loot rolls. */
public final class WeaponLootModule {
    private WeaponLootModule() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KillClaude.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, KillClaude.MODID);

    /** Which version a weapon is ({@link WeaponVersions}). Missing on the first. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> VERSION = COMPONENTS.registerComponentType("weapon_version",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** The box in the middle. It keeps the id of the Reroll Shrine it grew out of, for saved runs. */
    public static final DeferredBlock<WeaponShrine.BoxBlock> SHRINE_BOX = BLOCKS.registerBlock("reroll_shrine", WeaponShrine.BoxBlock::new, stone(MapColor.COLOR_CYAN));
    public static final DeferredBlock<ShrinePlate> UPDATE_PLATE = BLOCKS.registerBlock("shrine_update", p -> new ShrinePlate(p, true), stone(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<ShrinePlate> GAMBLE_PLATE = BLOCKS.registerBlock("shrine_gamble", p -> new ShrinePlate(p, false), stone(MapColor.COLOR_CYAN));
    public static final DeferredItem<BlockItem> SHRINE_BOX_ITEM = ITEMS.registerSimpleBlockItem(SHRINE_BOX);

    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShrinePlate.Card>> PLATE_CARD = ENTITIES.register("shrine_plate",
            () -> BlockEntityType.Builder.of(ShrinePlate.Card::new, UPDATE_PLATE.get(), GAMBLE_PLATE.get()).build(null));

    private static BlockBehaviour.Properties stone(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().forceSolidOn().sound(SoundType.LODESTONE).lightLevel(state -> 10);
    }

    /** For the client's renderer. */
    public static BlockEntityType<ShrinePlate.Card> plateCard() {
        return PLATE_CARD.get();
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(ShrinePayload.TYPE, ShrinePayload.STREAM_CODEC,
                (payload, context) -> ShrinePayload.latest = payload));
        WeaponLoot.register();
        WeaponShrine.init(NeoForge.EVENT_BUS);
    }
}
