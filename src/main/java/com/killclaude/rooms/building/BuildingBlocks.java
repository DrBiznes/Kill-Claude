package com.killclaude.rooms.building;

import com.killclaude.KillClaude;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The game's own building blocks. What each is for, and where it must not be used: docs/ROOM_KIT.md §2e. */
public final class BuildingBlocks {
    private BuildingBlocks() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    /** Black and yellow: <b>this part moves</b>. Never as decoration, never on a floor where you fight. */
    public static final DeferredBlock<Block> HAZARD_STRIPE = block("hazard_stripe", Block::new, solid(MapColor.COLOR_YELLOW, SoundType.COPPER));
    public static final DeferredBlock<SlabBlock> HAZARD_STRIPE_SLAB = block("hazard_stripe_slab", SlabBlock::new, solid(MapColor.COLOR_YELLOW, SoundType.COPPER));
    public static final DeferredBlock<StripBlock> HAZARD_STRIP = strip("hazard_strip", 4, MapColor.COLOR_YELLOW, 0);

    /** The border of a platform or a path. Lay them with {@link Edges}. */
    public static final DeferredBlock<StripBlock> EDGE_STRIP_LIGHT = strip("edge_strip_light", 4, MapColor.QUARTZ, 0);
    public static final DeferredBlock<StripBlock> EDGE_STRIP_DARK = strip("edge_strip_dark", 4, MapColor.COLOR_GRAY, 0);

    /** Neighbours join into one large panel: machine walls, puzzle boards. */
    public static final DeferredBlock<JoinedBlock> PANEL_LIGHT = block("panel_light", JoinedBlock::new, solid(MapColor.QUARTZ, SoundType.STONE));
    public static final DeferredBlock<JoinedBlock> PANEL_DARK = block("panel_dark", JoinedBlock::new, solid(MapColor.COLOR_GRAY, SoundType.STONE));
    public static final DeferredBlock<JoinedBlock> PANEL_SAND = block("panel_sand", JoinedBlock::new, solid(MapColor.SAND, SoundType.STONE));

    /** Painted boards for the houses of Cold Storage's town. */
    public static final DeferredBlock<Block> CLAPBOARD_WHITE = block("clapboard_white", Block::new, solid(MapColor.QUARTZ, SoundType.WOOD));
    public static final DeferredBlock<Block> CLAPBOARD_RED = block("clapboard_red", Block::new, solid(MapColor.COLOR_RED, SoundType.WOOD));
    public static final DeferredBlock<Block> CLAPBOARD_OCHRE = block("clapboard_ochre", Block::new, solid(MapColor.TERRACOTTA_YELLOW, SoundType.WOOD));
    public static final DeferredBlock<Block> CLAPBOARD_SLATE = block("clapboard_slate", Block::new, solid(MapColor.TERRACOTTA_CYAN, SoundType.WOOD));
    public static final DeferredBlock<Block> CLAPBOARD_GRAY = block("clapboard_gray", Block::new, solid(MapColor.PODZOL, SoundType.WOOD));

    /** Its roofs, bare and with snow on them. Under eaves and in a gable's shelter there is none. */
    public static final Roof SHINGLES = roof("shingles_slate", MapColor.COLOR_GRAY), SHINGLES_SNOWY = roof("shingles_slate_snowy", MapColor.SNOW);

    /** Painted wood for Cold Storage's town. */
    public static final DeferredBlock<JoinedBlock> PANEL_SLATE = block("panel_slate", JoinedBlock::new, solid(MapColor.TERRACOTTA_CYAN, SoundType.WOOD));
    /** Riveted plates for The Cache: new brass, and old copper gone green. */
    public static final DeferredBlock<JoinedBlock> PANEL_BRASS = block("panel_brass", JoinedBlock::new, solid(MapColor.GOLD, SoundType.COPPER));
    public static final DeferredBlock<JoinedBlock> PANEL_VERDIGRIS = block("panel_verdigris", JoinedBlock::new, solid(MapColor.WARPED_STEM, SoundType.COPPER));

    /** A band with a pattern, one for each world, and the block where two bands meet. Axis x and z lie, y stands. */
    public static final DeferredBlock<RotatedPillarBlock> TRIM_TERRACES = block("trim_terraces", RotatedPillarBlock::new, solid(MapColor.TERRACOTTA_WHITE, SoundType.STONE));
    public static final DeferredBlock<Block> TRIM_TERRACES_CORNER = block("trim_terraces_corner", Block::new, solid(MapColor.TERRACOTTA_WHITE, SoundType.STONE));
    public static final DeferredBlock<RotatedPillarBlock> TRIM_SANDBOX = block("trim_sandbox", RotatedPillarBlock::new, solid(MapColor.SAND, SoundType.STONE));
    public static final DeferredBlock<Block> TRIM_SANDBOX_CORNER = block("trim_sandbox_corner", Block::new, solid(MapColor.SAND, SoundType.STONE));
    public static final DeferredBlock<RotatedPillarBlock> TRIM_COLD_STORAGE = block("trim_cold_storage", RotatedPillarBlock::new, solid(MapColor.TERRACOTTA_CYAN, SoundType.WOOD));
    public static final DeferredBlock<Block> TRIM_COLD_STORAGE_CORNER = block("trim_cold_storage_corner", Block::new, solid(MapColor.TERRACOTTA_CYAN, SoundType.WOOD));

    public static final DeferredBlock<RotatedPillarBlock> TRIM_CACHE = block("trim_cache", RotatedPillarBlock::new, solid(MapColor.GOLD, SoundType.COPPER));
    public static final DeferredBlock<Block> TRIM_CACHE_CORNER = block("trim_cache_corner", Block::new, solid(MapColor.GOLD, SoundType.COPPER));

    /** Ship's iron, a rivet in each corner. */
    public static final DeferredBlock<Block> HULL_PLATE = block("hull_plate", Block::new, solid(MapColor.COLOR_CYAN, SoundType.NETHERITE_BLOCK));
    /** A window in a brass frame. Joins like a panel: build a round one, and it is one round window. */
    public static final DeferredBlock<JoinedGlass> SEA_GLASS = glass("sea_glass");
    /** The same with next to no frame, for glass that is big and should hardly be seen. */
    public static final DeferredBlock<JoinedGlass> CLEAR_GLASS = glass("clear_glass");

    /** Neutral white light, flush with a floor or a wall. Joins like a panel. */
    public static final DeferredBlock<JoinedBlock> INSET_LIGHT = block("inset_light", JoinedBlock::new, solid(MapColor.SNOW, SoundType.GLASS).lightLevel(state -> 15));
    public static final DeferredBlock<StripBlock> LIGHT_STRIP = strip("light_strip", 2, MapColor.SNOW, 11);

    public static final DeferredBlock<PuzzleTile> PUZZLE_TILE = block("puzzle_tile", PuzzleTile::new, solid(MapColor.COLOR_GRAY, SoundType.STONE).lightLevel(PuzzleTile::light));

    /** A trim and its corner block. */
    public record Trim(DeferredBlock<RotatedPillarBlock> band, DeferredBlock<Block> corner) {
        public BlockState along(Direction.Axis axis) {
            return band.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
        }
    }

    public static final Trim TERRACES = new Trim(TRIM_TERRACES, TRIM_TERRACES_CORNER), SANDBOX = new Trim(TRIM_SANDBOX, TRIM_SANDBOX_CORNER),
            COLD_STORAGE = new Trim(TRIM_COLD_STORAGE, TRIM_COLD_STORAGE_CORNER), CACHE = new Trim(TRIM_CACHE, TRIM_CACHE_CORNER);

    public record Roof(DeferredBlock<Block> block, DeferredBlock<StairBlock> stairs, DeferredBlock<SlabBlock> slab) {}

    private static DeferredBlock<JoinedGlass> glass(String id) {
        return block(id, JoinedGlass::new, solid(MapColor.NONE, SoundType.GLASS).noOcclusion()
                .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));
    }

    private static Roof roof(String id, MapColor color) {
        DeferredBlock<Block> block = block(id, Block::new, solid(color, SoundType.DEEPSLATE_TILES));
        return new Roof(block, block(id + "_stairs", p -> new StairBlock(block.get().defaultBlockState(), p), solid(color, SoundType.DEEPSLATE_TILES)),
                block(id + "_slab", SlabBlock::new, solid(color, SoundType.DEEPSLATE_TILES)));
    }

    private static BlockBehaviour.Properties solid(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(2.0f, 6.0f).sound(sound).noLootTable();
    }

    private static DeferredBlock<StripBlock> strip(String id, int wide, MapColor color, int light) {
        // Solid although nothing bumps into it, or flowing water washes it away.
        return block(id, p -> new StripBlock(p, wide), solid(color, SoundType.COPPER).noCollission().noOcclusion().forceSolidOn().lightLevel(state -> light));
    }

    private static <B extends Block> DeferredBlock<B> block(String id, Function<BlockBehaviour.Properties, B> make, BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.registerBlock(id, make, properties);
        ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    /** All of them, in the order above. */
    public static List<? extends Block> all() {
        return BLOCKS.getEntries().stream().map(net.neoforged.neoforge.registries.DeferredHolder::get).toList();
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) all().forEach(event::accept);
        });
    }
}
