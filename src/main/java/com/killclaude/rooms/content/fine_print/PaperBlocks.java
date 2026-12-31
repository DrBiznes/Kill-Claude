package com.killclaude.rooms.content.fine_print;

import com.killclaude.KillClaude;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * What The Fine Print is built from (docs/layers/fine_print/README.md §1). Drawn by {@code art/blocks/paper_blocks.py}.
 *
 * <p>Three rules of the world live in here. <b>Fights stand on {@link #CARD}, never on {@link #PAGE}:</b> warnings are white and
 * would vanish on cream. <b>Red at floor height means it folds:</b> {@link #CREASE} is the only red a floor gets, and it does nothing
 * on a click (the red that turns a page is {@code physics/page/PageBlocks.EDGE}). <b>Print is a picture:</b> nobody has to read {@link #PRINT}.
 */
public final class PaperBlocks {
    private PaperBlocks() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    /** Cream paper: ground you walk over. */
    public static final DeferredBlock<Block> PAGE = block("paper_page", Block::new, paper(MapColor.SAND));
    /** The same with lines of print on top. */
    public static final DeferredBlock<Block> PRINT = block("paper_print", Block::new, paper(MapColor.SAND));
    /** Brown corrugated card: every floor somebody fights on. */
    public static final DeferredBlock<Block> CARD = block("card_brown", Block::new, paper(MapColor.DIRT));
    /** Pale card, for walls: a wall of it reads as sheets lying on each other. */
    public static final DeferredBlock<Block> CARD_PALE = block("card_pale", Block::new, paper(MapColor.TERRACOTTA_WHITE));
    /** The top row of a card wall that was torn off. You see through above the tear. */
    public static final DeferredBlock<Block> CARD_TORN = block("card_torn", Block::new, paper(MapColor.TERRACOTTA_WHITE).noOcclusion()
            .isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false));
    /** Red book cloth: the cover, a bookmark. Never at floor height where something folds. */
    public static final DeferredBlock<Block> CLOTH = block("book_cloth", Block::new, paper(MapColor.COLOR_RED).sound(SoundType.WOOL));
    /** Half steps of both, where the ground goes from one height to the next. */
    public static final DeferredBlock<SlabBlock> PAGE_SLAB = block("paper_page_slab", SlabBlock::new, paper(MapColor.SAND)), CARD_SLAB = block("card_brown_slab", SlabBlock::new, paper(MapColor.DIRT));
    /** Ink, as this world's water: you wade through it, slowly. */
    public static final DeferredBlock<Block> INK = block("ink", Block::new, paper(MapColor.COLOR_BLUE).sound(SoundType.HONEY_BLOCK).speedFactor(0.6f));
    /** A fold line in a card floor. Dark red at rest, white for the moment before it stands up. */
    public static final DeferredBlock<Crease> CREASE = block("paper_crease", Crease::new, paper(MapColor.DIRT).lightLevel(state -> state.getValue(Crease.LIT) ? 10 : 0));

    /** Lantern paper with light behind it. */
    public static final DeferredBlock<Block> RICE = block("rice_paper", Block::new, paper(MapColor.SAND).lightLevel(state -> 9));
    /** The outside of a festival dragon, and its gold bands. */
    public static final DeferredBlock<Block> SCALES = block("dragon_scales", Block::new, paper(MapColor.COLOR_RED));
    public static final DeferredBlock<Block> BAND = block("dragon_band", Block::new, paper(MapColor.GOLD));
    /** Split cane bound with red thread: the hoops that hold paper up. */
    public static final DeferredBlock<RotatedPillarBlock> CANE = block("cane", RotatedPillarBlock::new, paper(MapColor.WOOD).sound(SoundType.BAMBOO_WOOD));
    /** The world's lamp: a paper shade. */
    public static final DeferredBlock<Block> SHADE = block("paper_shade", Block::new, paper(MapColor.SNOW).lightLevel(state -> 15));
    /** A round red lantern. Loose ones are made of it. */
    public static final DeferredBlock<Block> LANTERN = block("paper_lantern", Block::new, paper(MapColor.COLOR_RED).lightLevel(state -> 12));
    /** Leather pleats between two boards. */
    public static final DeferredBlock<Block> BELLOWS = block("bellows", Block::new, paper(MapColor.COLOR_BROWN).sound(SoundType.WOOD));
    /** Flat gray plate with bolts: what was bolted on to a boss, when it is made of blocks. Nowhere else. */
    public static final DeferredBlock<Block> STEEL = block("steel_plate", Block::new, paper(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK));

    // The Magic Lantern's.
    /** A shadow on the screen that you can stand on. */
    public static final DeferredBlock<Block> SHADOW = block("shadow", Block::new, paper(MapColor.COLOR_BLACK).sound(SoundType.WOOL));
    /** The shadow of a card that a handle moves: its edge is the colour of the handle's plates. */
    public static final DeferredBlock<EdgedShadow> SHADOW_BLUE = block("shadow_blue", EdgedShadow::new, paper(MapColor.COLOR_BLACK).sound(SoundType.WOOL)),
            SHADOW_ROSE = block("shadow_rose", EdgedShadow::new, paper(MapColor.COLOR_BLACK).sound(SoundType.WOOL));
    /** The screen, lit from the far side, and the same where a shadow is about to be. */
    public static final DeferredBlock<Block> SCREEN = block("lantern_screen", Block::new, paper(MapColor.SNOW).sound(SoundType.WOOL).lightLevel(state -> 13));
    public static final DeferredBlock<Block> SCREEN_MARK = block("lantern_screen_mark", Block::new, paper(MapColor.SNOW).sound(SoundType.WOOL).lightLevel(state -> 15));
    /** What the lantern's house is made of. */
    public static final DeferredBlock<Block> CARD_BLACK = block("card_black", Block::new, paper(MapColor.COLOR_BLACK));
    /** The two halves of a handle: one push makes its card's shadow bigger, or smaller. */
    public static final DeferredBlock<Block> BIGGER = block("handle_bigger", Block::new, paper(MapColor.GOLD).sound(SoundType.COPPER));
    public static final DeferredBlock<Block> SMALLER = block("handle_smaller", Block::new, paper(MapColor.GOLD).sound(SoundType.COPPER));
    /** The same in the colour of the shadow they move. */
    public static final DeferredBlock<Block> BIGGER_BLUE = block("handle_bigger_blue", Block::new, paper(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.COPPER).lightLevel(state -> 12)),
            SMALLER_BLUE = block("handle_smaller_blue", Block::new, paper(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.COPPER).lightLevel(state -> 12)),
            BIGGER_ROSE = block("handle_bigger_rose", Block::new, paper(MapColor.COLOR_PINK).sound(SoundType.COPPER).lightLevel(state -> 12)),
            SMALLER_ROSE = block("handle_smaller_rose", Block::new, paper(MapColor.COLOR_PINK).sound(SoundType.COPPER).lightLevel(state -> 12));
    /** Puts every card of a stage back, and lights a lamp. */
    public static final DeferredBlock<Block> BACK = block("handle_back", Block::new, paper(MapColor.GOLD).sound(SoundType.COPPER));
    public static final DeferredBlock<Block> SWITCH = block("lamp_switch", Block::new, paper(MapColor.GOLD).sound(SoundType.COPPER));
    /** The lamp of a magic lantern. */
    public static final DeferredBlock<Block> LENS = block("lantern_lens", Block::new, paper(MapColor.GOLD).sound(SoundType.GLASS).lightLevel(state -> 15));

    /** A shadow that knows on which sides it ends, as seen from the stalls: east is the picture's right. */
    public static final class EdgedShadow extends Block {
        EdgedShadow(Properties properties) {
            super(properties);
            registerDefaultState(ends(defaultBlockState(), false, false, false, false));
        }

        public static BlockState ends(BlockState state, boolean up, boolean down, boolean east, boolean west) {
            return state.setValue(BlockStateProperties.UP, up).setValue(BlockStateProperties.DOWN, down).setValue(BlockStateProperties.EAST, east).setValue(BlockStateProperties.WEST, west);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BlockStateProperties.UP, BlockStateProperties.DOWN, BlockStateProperties.EAST, BlockStateProperties.WEST);
        }
    }

    /** A fold line along x or z. */
    public static final class Crease extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        public static final BooleanProperty LIT = BlockStateProperties.LIT;

        Crease(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X).setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(AXIS, LIT);
        }
    }

    /** A crease whose line runs along this axis. */
    public static BlockState crease(Direction.Axis along, boolean lit) {
        return CREASE.get().defaultBlockState().setValue(Crease.AXIS, along).setValue(Crease.LIT, lit);
    }

    public static BlockState cane(Direction.Axis along) {
        return CANE.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, along);
    }

    private static BlockBehaviour.Properties paper(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(2.0f, 6.0f).sound(SoundType.CHERRY_WOOD).noLootTable();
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
        InkBlotEntity.init(modBus);
    }
}
