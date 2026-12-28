package com.killclaude.rooms.style;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

/**
 * The six branches of Onboarding (STORY §5e). All share cream walls, birch, warm lamps, one bright edge line and copper
 * decks to ride on; each has its own second material, posts and windows. To recolour a branch, change its constructor.
 */
public final class Looks {
    private Looks() {}

    /** Cream, warmer low down, with no speckle: detail comes from posts and windows. */
    private static final Mix CREAM = Mix.of(Blocks.SMOOTH_SANDSTONE);
    private static final Mix WARM_ROCK = (x, y, z, seed, depth) -> {
        double band = y / 3.0 + Space.wave(seed + 5, x, 0, z, 13) * 1.6;
        return (switch (Math.floorMod((int) Math.floor(band), 7)) {
            case 0, 3 -> Blocks.CALCITE;
            case 1, 4 -> Blocks.WHITE_TERRACOTTA;
            case 2 -> Blocks.DRIPSTONE_BLOCK;
            case 5 -> Blocks.SMOOTH_SANDSTONE;
            default -> Blocks.TUFF;
        }).defaultBlockState();
    };
    private static final BlockState GLOW = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    private static final BlockState PALE_GLASS = Blocks.WHITE_STAINED_GLASS.defaultBlockState(), CREAM_GLASS = Blocks.YELLOW_STAINED_GLASS.defaultBlockState();

    /** Big tiles of one block with thin joints of another. */
    private static Mix tiles(Block tile, Block joint, Block corner, int size) {
        return (x, y, z, seed, depth) -> {
            int u = Math.floorMod(x, size), w = Math.floorMod(z, size);
            if (u == 0 && w == 0) return corner.defaultBlockState();
            if (u != 0 && w != 0) return tile.defaultBlockState();
            return (depth > 0.3 && Space.wave(seed + 77, x, y, z, 6) > 0.75 - depth * 0.6 ? Blocks.MOSS_BLOCK : joint).defaultBlockState();
        };
    }

    private abstract static class Garden extends Look {
        Garden() {
            trim = BuildingBlocks.TERRACES;
            body = CREAM;
            rock = WARM_ROCK;
            light = GLOW;
            stand = Blocks.CHISELED_SANDSTONE.defaultBlockState();
            hanging = Blocks.LANTERN.defaultBlockState();
            deck = Onb.DECK;
            // It says that this part moves.
            deckRim = Mix.of(BuildingBlocks.HAZARD_STRIPE.get());
            glass = Blocks.GLASS.defaultBlockState();
        }

        final void wood(Block planks, Block logs, Block stairs, Block slabs) {
            beam = shaft = logs.defaultBlockState();
            head = foot = frame = planks.defaultBlockState();
            jamb = logs.defaultBlockState();
            stair = step = stairs;
            slab = slabs;
        }

        @Override
        public BlockState post(int bay, int v, int down) {
            return v % storey == 5 && down > 2 ? light : shaft;
        }
    }

    /** Moving Parts: a garden railway. Brick below, cream above, station windows, signal posts. */
    public static final Look RAILWAY = new Garden() {
        {
            wood(Blocks.BIRCH_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB);
            base = under = Mix.of(Blocks.BRICKS);
            course = Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
            frieze = Mix.of(Blocks.BIRCH_PLANKS);
            pier = Mix.of(Blocks.BRICKS);
            foot = Blocks.POLISHED_ANDESITE.defaultBlockState();
            head = Blocks.SPRUCE_PLANKS.defaultBlockState();
            floor = tiles(BuildingBlocks.PANEL_LIGHT.get(), Blocks.BIRCH_PLANKS, Blocks.BRICKS, 5);
            border = Mix.of(Blocks.BIRCH_PLANKS);
            rim = Mix.of(Blocks.SMOOTH_QUARTZ);
            // Everything moves here, so a warning on each deck would say nothing.
            deckRim = Mix.of(BuildingBlocks.PANEL_BRASS.get());
            fill = Mix.of(Blocks.SPRUCE_PLANKS);
            ceiling = Mix.of(Blocks.BIRCH_PLANKS);
            roof = Mix.of(Blocks.TERRACOTTA);
            dark = Mix.of(Blocks.POLISHED_DEEPSLATE);
            cover = Mix.of(Blocks.BRICKS);
        }

        @Override
        public BlockState ceiling(int x, int y, int z, int mx, int mz, long seed, float depth) {
            // A strip of roof light between every pair of trusses, brightest along the ridge.
            int p = Math.floorMod(mz, 8);
            if (Math.abs(mx) <= 4 && p != 4 && Math.abs(mx) != 2) return Math.floorMod(mz, 2) == 0 && mx % 4 == 0 ? light : PALE_GLASS;
            return super.ceiling(x, y, z, mx, mz, seed, depth);
        }

        @Override
        protected @Nullable BlockState bay(Space.Cell c, int h, int floor) {
            double t = Math.abs(c.t());
            // Above the ground floor only every other bay has a window: a wall needs somewhere quiet.
            if (floor > 0 && Math.floorMod(c.bay() + floor, 2) == 1) return null;
            if (arched(t, h, 3, 8, 2.2)) {
                if (c.layer() == 0) return Sculpt.AIR;
                boolean bar = t < 0.5 || h == 5;
                return c.layer() == 1 ? bar ? Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState() : PALE_GLASS : light;
            }
            if (c.layer() == 0 && arched(t, h, 3, 9, 3.2)) return Blocks.BRICKS.defaultBlockState();
            return null;
        }
    };

    /** Containment: a walled playground. Round windows, painted posts, a painted sky. */
    public static final Look PLAYGROUND = new Garden() {
        private final Block[] paint = Props.PAINT;

        {
            wood(Blocks.BIRCH_PLANKS, Blocks.STRIPPED_BIRCH_WOOD, Blocks.BIRCH_STAIRS, Blocks.BIRCH_SLAB);
            base = Mix.of(Blocks.BIRCH_PLANKS);
            course = Mix.of(Blocks.WHITE_CONCRETE);
            frieze = Mix.of(Blocks.WHITE_CONCRETE);
            body = Mix.of(BuildingBlocks.PANEL_LIGHT.get());
            under = Mix.of(Blocks.STRIPPED_BIRCH_WOOD);
            pier = Mix.of(Blocks.STRIPPED_BIRCH_WOOD);
            shaft = Blocks.WHITE_CONCRETE.defaultBlockState();
            floor = tiles(BuildingBlocks.PANEL_SAND.get(), Blocks.BIRCH_PLANKS, Blocks.WHITE_TERRACOTTA, 7);
            border = Mix.of(Blocks.STRIPPED_BIRCH_WOOD);
            rim = Mix.of(Blocks.LIME_CONCRETE);
            fill = Mix.of(Blocks.BIRCH_PLANKS);
            roof = Mix.of(Blocks.TERRACOTTA);
            dark = Mix.of(Blocks.BROWN_TERRACOTTA);
            cover = (x, y, z, seed, depth) -> paint[Math.floorMod(x + z, 3)].defaultBlockState();
            // Clouds on a pale sky.
            ceiling = (x, y, z, seed, depth) -> (Space.wave(seed + 9, x, 0, z * 2, 9) + Space.wave(seed + 10, x, 0, z, 4) * 0.35 > 0.28 ? Blocks.WHITE_WOOL : Blocks.LIGHT_BLUE_WOOL).defaultBlockState();
        }

        @Override
        public BlockState post(int bay, int v, int down) {
            // Toy blocks stacked up: two painted, then a white one. A post has one colour, the next post the next.
            return v % 3 == 2 ? v % 9 == 5 ? light : shaft : paint[Math.floorMod(bay, 3)].defaultBlockState();
        }

        @Override
        public BlockState ceiling(int x, int y, int z, int mx, int mz, long seed, float depth) {
            return Math.floorMod(mx, 8) == 0 && Math.floorMod(mz, 8) == 0 ? light : super.ceiling(x, y, z, mx, mz, seed, depth);
        }

        @Override
        protected @Nullable BlockState bay(Space.Cell c, int h, int floor) {
            if (Math.floorMod(c.bay(), 2) == 0 || c.bay() == 0) {
                if (circle(c.t(), h, 5, 1.6)) return c.layer() == 0 ? Sculpt.AIR : c.layer() == 1 ? c.t() == 0 || h == 5 ? Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState() : CREAM_GLASS : light;
                if (circle(c.t(), h, 5, 2.6)) return paint[Math.floorMod(c.bay() / 2 + floor, 3)].defaultBlockState();
                return null;
            }
            // A shelf of toy blocks.
            if (Math.abs(c.t()) > 2 || h < 4 || h > 6) return null;
            if (c.layer() > 0) return Blocks.BIRCH_PLANKS.defaultBlockState();
            if (h == 4) return Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState();
            double r = roll(c, 3);
            return h == 5 && r < 0.65 ? paint[(int) (r * 100) % 3].defaultBlockState() : Sculpt.AIR;
        }
    };

    /** Load Test: a warehouse on a quay. Timber on brick feet, racks of barrels, high windows, sacks and rope. */
    public static final Look WAREHOUSE = new Garden() {
        {
            wood(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB);
            base = under = pier = Mix.of(Blocks.MUD_BRICKS);
            course = Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
            body = Mix.of(Blocks.BIRCH_PLANKS);
            frieze = Mix.of(Blocks.SPRUCE_PLANKS);
            foot = Blocks.MUD_BRICKS.defaultBlockState();
            floor = tiles(BuildingBlocks.PANEL_SAND.get(), Blocks.STONE_BRICKS, Blocks.MUD_BRICKS, 5);
            border = Mix.of(Blocks.MUD_BRICKS);
            rim = Mix.of(Blocks.CUT_SANDSTONE);
            fill = Mix.of(Blocks.SPRUCE_PLANKS);
            ceiling = Mix.of(Blocks.SPRUCE_PLANKS);
            roof = Mix.of(Blocks.TERRACOTTA);
            dark = Mix.of(Blocks.DARK_OAK_PLANKS);
            cover = Mix.of(Blocks.HAY_BLOCK);
        }

        @Override
        public BlockState post(int bay, int v, int down) {
            // A few turns of rope round every post.
            return v == 3 || v == 4 ? Blocks.HAY_BLOCK.defaultBlockState() : super.post(bay, v, down);
        }

        @Override
        protected @Nullable BlockState bay(Space.Cell c, int h, int floor) {
            double t = Math.abs(c.t());
            if (t <= 2.1 && h >= 6 && h <= 7) return c.layer() == 0 ? Sculpt.AIR : c.layer() == 1 ? t < 0.6 ? Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState() : CREAM_GLASS : light;
            if (floor > 0 || c.bay() == 0 || t > 2.1 || h < 1 || h > 4) return null;
            if (c.layer() == 1) return Blocks.SPRUCE_PLANKS.defaultBlockState();
            if (c.layer() > 1) return null;
            // Racks: barrels end on, sacks, and gaps where something was taken.
            if (h == 1 || h == 3) {
                double r = roll(c, 4);
                if (r < 0.5) return Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, c.in());
                return r < 0.7 ? Blocks.HAY_BLOCK.defaultBlockState() : r < 0.8 ? Blocks.COMPOSTER.defaultBlockState() : Sculpt.AIR;
            }
            return ledge(Blocks.SPRUCE_SLAB);
        }
    };

    /** Line of Sight: an observatory cut into a cliff. Pale stone, brass, and star charts everywhere you look up. */
    public static final Look OBSERVATORY = new Garden() {
        private final BlockState night = Blocks.CYAN_TERRACOTTA.defaultBlockState(), brass = BuildingBlocks.PANEL_BRASS.get().defaultBlockState();

        {
            wood(Blocks.DARK_OAK_PLANKS, Blocks.STRIPPED_DARK_OAK_WOOD, Blocks.SMOOTH_SANDSTONE_STAIRS, Blocks.SMOOTH_SANDSTONE_SLAB);
            base = under = pier = Mix.of(BuildingBlocks.PANEL_DARK.get());
            body = Mix.of(BuildingBlocks.PANEL_LIGHT.get());
            course = Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD);
            frieze = Mix.of(Blocks.POLISHED_DEEPSLATE);
            shaft = Blocks.QUARTZ_PILLAR.defaultBlockState();
            foot = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            head = brass;
            frame = Blocks.DARK_OAK_PLANKS.defaultBlockState();
            beam = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            floor = tiles(BuildingBlocks.PANEL_SAND.get(), Blocks.CALCITE, Blocks.POLISHED_DEEPSLATE, 7);
            border = Mix.of(Blocks.POLISHED_DEEPSLATE);
            rim = Mix.of(Blocks.CHISELED_SANDSTONE);
            fill = Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD);
            roof = Mix.of(Blocks.DARK_OAK_PLANKS);
            dark = Mix.of(Blocks.POLISHED_DEEPSLATE);
            cover = Mix.of(Blocks.CALCITE);
            storey = 12;
        }

        @Override
        public BlockState post(int bay, int v, int down) {
            return v % storey == 1 || v % storey == storey - 2 ? brass : super.post(bay, v, down);
        }

        @Override
        public BlockState ceiling(int x, int y, int z, int mx, int mz, long seed, float depth) {
            // Stars joined up by thin lines, on a grid pushed about so that it does not look like one.
            double r = Mix.unit(Mix.hash(seed + 71, x, 0, z));
            if (r < 0.022) return GLOW;
            return r < 0.05 ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : night;
        }

        @Override
        protected @Nullable BlockState bay(Space.Cell c, int h, int floor) {
            double t = Math.abs(c.t());
            if (floor > 0 && Math.floorMod(c.bay() + floor, 2) == 1) return null;
            if (arched(t, h, 3, 9, 2.1)) {
                if (c.layer() == 0) return Sculpt.AIR;
                if (c.layer() > 1) return light;
                return chart(c, h, floor);
            }
            return c.layer() == 0 && arched(t, h, 3, 10, 3.1) ? Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState() : null;
        }

        /** Night with a constellation in it, a new one in every bay. */
        private BlockState chart(Space.Cell c, int h, int floor) {
            int row = h - 3, at = (int) Math.round(c.t());
            int want = (int) (rollBay(c, floor, row / 2) * 5) - 2;
            if (row % 2 == 0 && at == want) return GLOW;
            return rollBay(c, floor, 9 + row) < 0.35 && at == -want ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : night;
        }
    };

    /** The Drop Tower: a fairground ride. White timber, yellow stripes, strings of flags. */
    public static final Look FAIRGROUND = new Garden() {
        {
            wood(Blocks.BIRCH_PLANKS, Blocks.STRIPPED_BIRCH_WOOD, Blocks.BIRCH_STAIRS, Blocks.BIRCH_SLAB);
            base = under = Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
            course = frieze = Mix.of(Blocks.WHITE_CONCRETE);
            body = Mix.of(BuildingBlocks.PANEL_LIGHT.get());
            floor = Mix.of(Blocks.BIRCH_PLANKS);
            border = Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
            rim = Mix.of(Blocks.WHITE_CONCRETE);
            fill = Mix.of(Blocks.SPRUCE_PLANKS);
            roof = (x, y, z, seed, depth) -> (Math.floorMod(x + z, 4) < 2 ? Blocks.YELLOW_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState();
            dark = Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
        }
    };

    /** The Greenhouse: birch and iron, wet stone, and plants that have stopped asking. */
    public static final Look GLASSHOUSE = new Garden() {
        {
            wood(Blocks.BIRCH_PLANKS, Blocks.STRIPPED_BIRCH_WOOD, Blocks.BIRCH_STAIRS, Blocks.BIRCH_SLAB);
            base = under = Mix.of(Blocks.MUD_BRICKS);
            course = Mix.of(Blocks.STRIPPED_BIRCH_WOOD);
            frieze = Mix.of(Blocks.TERRACOTTA);
            floor = tiles(BuildingBlocks.PANEL_SAND.get(), Blocks.PACKED_MUD, Blocks.TERRACOTTA, 5);
            border = Mix.of(Blocks.MUD_BRICKS);
            rim = Mix.of(Blocks.CUT_SANDSTONE);
            fill = Mix.of(Blocks.PACKED_MUD);
            roof = Mix.of(Blocks.TERRACOTTA);
            dark = Mix.of(Blocks.MUD_BRICKS);
            deck = Onb.DECK;
        }
    };
}
