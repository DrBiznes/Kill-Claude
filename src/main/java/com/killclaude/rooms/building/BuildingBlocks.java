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

    /** A band with a pattern, one for each world, and the block where two bands meet. Axis x and z lie, y stands. */
    public static final DeferredBlock<RotatedPillarBlock> TRIM_TERRACES = block("trim_terraces", RotatedPillarBlock::new, solid(MapColor.TERRACOTTA_WHITE, SoundType.STONE));
    public static final DeferredBlock<Block> TRIM_TERRACES_CORNER = block("trim_terraces_corner", Block::new, solid(MapColor.TERRACOTTA_WHITE, SoundType.STONE));
    public static final DeferredBlock<RotatedPillarBlock> TRIM_SANDBOX = block("trim_sandbox", RotatedPillarBlock::new, solid(MapColor.SAND, SoundType.STONE));
    public static final DeferredBlock<Block> TRIM_SANDBOX_CORNER = block("trim_sandbox_corner", Block::new, solid(MapColor.SAND, SoundType.STONE));

    public static final DeferredBlock<RotatedPillarBlock> TRIM_CACHE = block("trim_cache", RotatedPillarBlock::new, solid(MapColor.GOLD, SoundType.COPPER));
    public static final DeferredBlock<Block> TRIM_CACHE_CORNER = block("trim_cache_corner", Block::new, solid(MapColor.GOLD, SoundType.COPPER));

    /** Ship's iron, a rivet in each corner. */
    public static final DeferredBlock<Block> HULL_PLATE = block("hull_plate", Block::new, solid(MapColor.COLOR_CYAN, SoundType.NETHERITE_BLOCK));
    /** A window in a brass frame. Joins like a panel: build a round one, and it is one round window. */
    public static final DeferredBlock<JoinedGlass> SEA_GLASS = block("sea_glass", JoinedGlass::new, solid(MapColor.NONE, SoundType.GLASS).noOcclusion()
            .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));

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

    public static final Trim TERRACES = new Trim(TRIM_TERRACES, TRIM_TERRACES_CORNER), SANDBOX = new Trim(TRIM_SANDBOX, TRIM_SANDBOX_CORNER), CACHE = new Trim(TRIM_CACHE, TRIM_CACHE_CORNER);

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
