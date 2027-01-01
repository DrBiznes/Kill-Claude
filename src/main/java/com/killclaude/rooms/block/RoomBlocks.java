package com.killclaude.rooms.block;

import com.killclaude.KillClaude;
import com.killclaude.rooms.shrine.RunShrineBlock;
import com.killclaude.rooms.shrine.ShrineKind;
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

    /** A node of a world's wild grove. Not seen itself: what it gives floats in it. */
    public static final DeferredBlock<ClickBlock> GATHER_NODE = BLOCKS.registerBlock("gather_node", p -> new ClickBlock(p, false),
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().sound(SoundType.GRASS).lightLevel(state -> 10));

    /** A cell of an empty socket on the monument. */
    public static final DeferredBlock<ClickBlock> WOOL_SOCKET = BLOCKS.registerBlock("wool_socket", p -> new ClickBlock(p, true),
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1.0f, 3600000.0f).sound(SoundType.WOOL).noOcclusion().lightLevel(state -> 6));

    /** The crate a player pushes by walking into it (docs/ROOMS_AND_PUZZLES.md). Sable takes its weight from the {@code sable:light} tag
     * and its grip, that of ice, from {@code sable:slippery}. */
    public static final DeferredBlock<Block> PUSH_CRATE = BLOCKS.registerSimpleBlock("push_crate",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.0f, 3.0f).sound(SoundType.WOOD));

    /** A valve that raises water: the Greenhouse's, and whoever repeats its lesson. */
    public static final DeferredBlock<ValveBlock> VALVE = BLOCKS.registerBlock("valve", ValveBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE)
            .strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().forceSolidOn().sound(SoundType.COPPER).lightLevel(state -> state.getValue(ValveBlock.LOOK) == ValveBlock.Look.READY ? 9 : 0));

    /**
     * "Yellow paint": where something belongs, or what there is to use. One block for every puzzle, so that players learn it once:
     * a goal a crate has to lie on, the grip of a zipline's post.
     */
    public static final DeferredBlock<Block> GOAL_MARK = BLOCKS.registerSimpleBlock("goal_mark",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.COPPER).lightLevel(state -> 7));

    /** The wood of The Frontier's water tower, with its hoops. */
    public static final DeferredBlock<TankStaveBlock> TANK_STAVE = BLOCKS.registerBlock("tank_stave", TankStaveBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.WOOD));

    /** The end of a chain that can be pulled, in the colour of what it moves. */
    public static final DeferredBlock<PullHandleBlock> PULL_HANDLE = BLOCKS.registerBlock("pull_handle", PullHandleBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().sound(SoundType.CHAIN).lightLevel(state -> 9));

    /** What stands under a platform while it is up (ROOM_KIT §5a). {@code physics/PlatformGuard} puts it there and takes it away. */
    public static final DeferredBlock<GuardBlock> PLATFORM_GUARD = BLOCKS.registerBlock("platform_guard", GuardBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.NONE)
            .strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().noTerrainParticles().isValidSpawn((state, level, pos, type) -> false)
            .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));

    // What a run's money goes into and comes out of (docs/LOOT.md). The chests are in rooms/chest.
    public static final DeferredBlock<LootBlock> TOKEN_STASH = loot("token_stash", MapColor.GOLD, 7, 2, 10);
    public static final DeferredBlock<LootBlock> COMBAT_SHRINE = shrine("combat_shrine", MapColor.COLOR_RED, ShrineKind.COMBAT);
    /** The Shrine of Chance: dice, thrown for every try (docs/CHESTS.md §5a). */
    public static final DeferredBlock<LootBlock> CHANCE_SHRINE = shrine("chance_shrine", MapColor.COLOR_PURPLE, ShrineKind.CHANCE);
    public static final DeferredBlock<LootBlock> MOUNTAIN_SHRINE = shrine("mountain_shrine", MapColor.COLOR_LIGHT_BLUE, ShrineKind.MOUNTAIN);

    /** Where one of the shop's goods floats: takes the click, draws nothing. */
    public static final DeferredBlock<LootBlock> SHOP_SPOT = BLOCKS.register("shop_spot", () -> new LootBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE)
            .strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().sound(SoundType.WOOL).lightLevel(state -> state.getValue(LootBlock.USED) ? 0 : 10), 2, 16, false));

    private static DeferredBlock<LootBlock> loot(String id, MapColor color, int light, int inset, int height) {
        // Solid however low it is, or flowing water washes it away: there is a stash on the bottom of the Greenhouse's basin.
        return BLOCKS.register(id, () -> new LootBlock(BlockBehaviour.Properties.of().mapColor(color).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().forceSolidOn()
                .sound(SoundType.COPPER).lightLevel(state -> state.getValue(LootBlock.USED) ? 0 : light), inset, height));
    }

    private static DeferredBlock<LootBlock> shrine(String id, MapColor color, ShrineKind kind) {
        return BLOCKS.register(id, () -> new RunShrineBlock(BlockBehaviour.Properties.of().mapColor(color).strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().forceSolidOn()
                .sound(SoundType.COPPER).lightLevel(state -> state.getValue(LootBlock.USED) && kind == ShrineKind.COMBAT ? 0 : 11), kind));
    }

    static {
        ITEMS.registerSimpleBlockItem(GRAPPLE_ANCHOR);
        ITEMS.registerSimpleBlockItem(PUSH_CRATE);
        ITEMS.registerSimpleBlockItem(GOAL_MARK);
        ITEMS.registerSimpleBlockItem(PULL_HANDLE);
        for (var block : java.util.List.of(TOKEN_STASH, COMBAT_SHRINE, MOUNTAIN_SHRINE)) ITEMS.registerSimpleBlockItem(block);
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }
}
