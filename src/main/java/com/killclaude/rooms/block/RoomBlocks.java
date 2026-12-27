package com.killclaude.rooms.block;

import com.killclaude.KillClaude;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocks the level kit places. They look the same on every layer, so a player learns them once. */
public final class RoomBlocks {
    private RoomBlocks() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    /** What the Hookshot grips. The item finds it through the {@code killclaude:grapple_anchors} block tag. */
    public static final DeferredBlock<Block> GRAPPLE_ANCHOR = BLOCKS.registerSimpleBlock("grapple_anchor",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(-1.0f, 3600000.0f).sound(SoundType.COPPER).lightLevel(state -> 9));

    /** Holds the place of a wool on its stand. Not seen itself: the wool floats in it, turning. */
    public static final DeferredBlock<ClickBlock> WOOL_SPOT = BLOCKS.registerBlock("wool_spot", p -> new ClickBlock(p, false),
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1.0f, 3600000.0f).sound(SoundType.WOOL).noOcclusion().lightLevel(state -> 12));

    /** A cell of an empty socket on the monument. */
    public static final DeferredBlock<ClickBlock> WOOL_SOCKET = BLOCKS.registerBlock("wool_socket", p -> new ClickBlock(p, true),
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1.0f, 3600000.0f).sound(SoundType.WOOL).noOcclusion().lightLevel(state -> 6));

    /** The crate a player pushes by walking into it (docs/ROOMS_AND_PUZZLES.md). Sable takes its weight and grip from the {@code sable:light} tag. */
    public static final DeferredBlock<Block> PUSH_CRATE = BLOCKS.registerSimpleBlock("push_crate",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.0f, 3.0f).sound(SoundType.WOOD));

    /** A valve that raises water: the Greenhouse's, and whoever repeats its lesson. */
    public static final DeferredBlock<ValveBlock> VALVE = BLOCKS.registerBlock("valve", ValveBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
            .strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().forceSolidOn().sound(SoundType.COPPER).lightLevel(state -> state.getValue(ValveBlock.LOOK) == ValveBlock.Look.READY ? 9 : 0));

    // What a run's money goes into and comes out of (docs/LOOT.md).
    public static final DeferredBlock<LootBlock> SMALL_CHEST = loot("small_chest", MapColor.QUARTZ, 0, 2, 11);
    public static final DeferredBlock<LootBlock> LARGE_CHEST = loot("large_chest", MapColor.COLOR_CYAN, 4, 1, 14);
    public static final DeferredBlock<LootBlock> GOLDEN_CHEST = loot("golden_chest", MapColor.GOLD, 9, 1, 15);
    public static final DeferredBlock<LootBlock> SUPPLY_CRATE = loot("supply_crate", MapColor.COLOR_GREEN, 5, 2, 10);
    public static final DeferredBlock<LootBlock> TOKEN_STASH = loot("token_stash", MapColor.GOLD, 7, 3, 7);
    public static final DeferredBlock<LootBlock> COMBAT_SHRINE = loot("combat_shrine", MapColor.COLOR_RED, 11, 2, 16);
    public static final DeferredBlock<LootBlock> MOUNTAIN_SHRINE = loot("mountain_shrine", MapColor.COLOR_LIGHT_BLUE, 11, 1, 16);

    /** Where one of the shop's goods floats: takes the click, draws nothing. */
    public static final DeferredBlock<LootBlock> SHOP_SPOT = BLOCKS.register("shop_spot", () -> new LootBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE)
            .strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().sound(SoundType.WOOL).lightLevel(state -> state.getValue(LootBlock.USED) ? 0 : 10), 2, 16, false));

    private static DeferredBlock<LootBlock> loot(String id, MapColor color, int light, int inset, int height) {
        // Solid however low it is, or flowing water washes it away: there is a stash on the bottom of the Greenhouse's basin.
        return BLOCKS.register(id, () -> new LootBlock(BlockBehaviour.Properties.of().mapColor(color).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().forceSolidOn()
                .sound(SoundType.COPPER).lightLevel(state -> state.getValue(LootBlock.USED) ? 0 : light), inset, height));
    }

    static {
        ITEMS.registerSimpleBlockItem(GRAPPLE_ANCHOR);
        ITEMS.registerSimpleBlockItem(PUSH_CRATE);
        for (var block : java.util.List.of(SMALL_CHEST, LARGE_CHEST, GOLDEN_CHEST, SUPPLY_CRATE, TOKEN_STASH, COMBAT_SHRINE, MOUNTAIN_SHRINE)) ITEMS.registerSimpleBlockItem(block);
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }
}
