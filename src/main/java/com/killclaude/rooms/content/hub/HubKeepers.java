package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Garden;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The Keepers' corner (docs/HUB.md §4d): where every Keeper you free moves in. A hamlet of very small houses round a cherry
 * tree and one long table, open to the road in the east. One house for each world, each with its front open like a porch, and
 * a few sites where nobody has built yet. What is in a house each player sees for themselves ({@code world/hub/keepsakes/client}):
 * boxes under a sheet, or a piece of that world with its Keeper and the Guardian that held them. Here it is only a place kept
 * free for that: the row at the back is shut with barriers, so nobody walks through what is drawn there. From outside a house
 * says which world, never who.
 *
 * <p>In the wrong version one of the seats is higher than the others.
 */
public final class HubKeepers {
    private static final Plot PLOT = Homestead.plot("spare_yard");
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    /** A bay is this wide, and what is drawn at its back this high. */
    public static final int WIDE = 4, HIGH = 3;

    /**
     * One world's bay, the inside of its house.
     *
     * @param x     with {@code z}, its left back cell, from the middle of the court
     * @param faces the way it is open: towards whoever looks in
     */
    public record Bay(String world, int x, int z, Direction faces) {
        /** From the left of whoever looks in to their right. */
        private Direction right() {
            return faces.getCounterClockWise();
        }

        /**
         * A cell of it, as somebody in the court sees it: {@code u} from the left, {@code y} up from the floor, {@code v} towards
         * them from the back row. Rows 1 and 2 are floor to stand on.
         */
        public BlockPos cell(int u, int y, int v) {
            Direction r = right();
            return new BlockPos(CX + x + r.getStepX() * u + faces.getStepX() * v, F + 1 + y, CZ + z + r.getStepZ() * u + faces.getStepZ() * v);
        }

        /** A point of it, in the same directions, from the left back corner of its floor. */
        public Vec3 point(double u, double y, double v) {
            Direction r = right();
            double a = u - 0.5, b = v - 0.5;
            return new Vec3(CX + x + 0.5 + r.getStepX() * a + faces.getStepX() * b, F + 1 + y, CZ + z + 0.5 + r.getStepZ() * a + faces.getStepZ() * b);
        }

        /** What turns a block drawn for a bay that is open to the south into this one's. */
        public Rotation turn() {
            return switch (faces) {
                case NORTH -> Rotation.CLOCKWISE_180;
                case WEST -> Rotation.CLOCKWISE_90;
                case EAST -> Rotation.COUNTERCLOCKWISE_90;
                default -> Rotation.NONE;
            };
        }

        /** Where its Keeper stands: at the edge of the court, in the middle of the bay. */
        public BlockPos keeper() {
            return cell(2, 0, 2);
        }
    }

    /** From the way in to the far side, in the order of the game: whoever was freed first lives nearest the road. */
    public static final List<Bay> BAYS = List.of(new Bay("terraces", 3, -9, Direction.SOUTH), new Bay("sandbox", 5, 8, Direction.NORTH),
            new Bay("cold_storage", -5, -10, Direction.SOUTH), new Bay("fine_print", -3, 9, Direction.NORTH), new Bay("frontier", -10, -2, Direction.EAST));

    /** By the hearth, for the Keeper of a world that has no house yet. They are still unpacking. */
    public static final List<BlockPos> SPARE = List.of(new BlockPos(CX - 7, F + 1, CZ + 4), new BlockPos(CX - 7, F + 1, CZ + 6));

    /** Everywhere a Keeper can stand. */
    public static final List<BlockPos> SPOTS = Stream.concat(BAYS.stream().map(Bay::keeper), SPARE.stream()).toList();

    /** The middle of the court. */
    public static final BlockPos MIDDLE = new BlockPos(CX, F + 1, CZ);

    // ---- What the houses are made of -----------------------------------------------------------

    private static final BlockState TIMBER = Town.TRIM, BEAM_X = TIMBER.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), BEAM_Z = TIMBER.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);

    /**
     * What one house has of its own. They are siblings: the same foot, frame, steep gable and open porch.
     *
     * @param high how high its walls are
     */
    private record Look(int high, Mix wall, Block tile) {}

    private static Look look(String world) {
        return switch (world) {
            case "terraces" -> new Look(3, Mix.of(Blocks.WHITE_TERRACOTTA), Blocks.BRICK_STAIRS);
            case "sandbox" -> new Look(3, Mix.patches(Blocks.SMOOTH_SANDSTONE, 5, Blocks.CUT_SANDSTONE, 1), Blocks.MUD_BRICK_STAIRS);
            case "cold_storage" -> new Look(4, Mix.of(BuildingBlocks.CLAPBOARD_SLATE.get()), BuildingBlocks.SHINGLES_SNOWY.stairs().get());
            case "fine_print" -> new Look(4, Mix.of(Blocks.MUSHROOM_STEM), Blocks.DEEPSLATE_TILE_STAIRS);
            default -> new Look(3, Mix.patches(Blocks.SPRUCE_PLANKS, 3, Blocks.STRIPPED_SPRUCE_WOOD, 2, Blocks.STRIPPED_OAK_WOOD, 1), Blocks.SPRUCE_STAIRS);
        };
    }

    private HubKeepers() {}

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        court(s);
        for (Bay bay : BAYS) house(s, bay, look(bay.world()));
        terraces(s, BAYS.get(0));
        sandbox(s, BAYS.get(1));
        coldStorage(s, BAYS.get(2));
        finePrint(s, BAYS.get(3));
        frontier(s, BAYS.get(4));
        frame(s);
        planks(s);
        garden(s);
        hearth(s);
        table(s, before);
        tree(s);
        petals(s);
        s.sign(CX + 6, F + 1, CZ + 3, Direction.EAST, "killclaude.hub.keepers.note", 4);
        Town.lamp(s, CX + 12, F + 1, CZ - 2, Direction.NORTH);
        Town.lamp(s, CX + 12, F + 1, CZ + 3, Direction.SOUTH);
        Lodge.path(s, CX + 7.5, CZ + 0.5, CX + PLOT.radius() + 5, CZ + 2.5, F, 1.8);
        Lodge.lawn(s, PLOT);
        site.arrival("keepers", CX + 8.5, F + 1, CZ + 0.5, 90);
        site.camera("keep_out", CX + 19, F + 11, CZ + 4, CX - 2, F + 2, CZ - 1).camera("keep_in", CX + 9.5, F + 2.7, CZ + 0.5, CX - 6, F + 3, CZ + 0.5)
                .camera("keep_north", CX, F + 3.6, CZ + 3.5, CX - 0.5, F + 2, CZ - 9).camera("keep_south", CX + 2, F + 3.6, CZ - 3.5, CX - 1, F + 2, CZ + 9)
                .camera("keep_top", CX + 5, F + 27, CZ + 10, CX, F, CZ).camera("keep_road", 0.5, F + 4.5, CZ + 5.5, CX - 3, F + 3, CZ - 1);
    }

    /** Trodden earth between the houses, with stones laid where people walk most. */
    private static void court(Sculpt s) {
        Mix earth = Mix.patches(Blocks.PACKED_MUD, 5, Blocks.COARSE_DIRT, 1);
        for (int dx = -10; dx <= 8; dx++) {
            for (int dz = -8; dz <= 7; dz++) {
                double far = Math.hypot((dx - 0.2) / 8.4, (dz + 0.2) / 6.6) + (s.roll(dx, 0, dz, 1601) - 0.5) * 0.16;
                if (far > 1) continue;
                boolean stone = Math.hypot((dx - 0.5) / 5.5, (dz - 0.5) / 2.9) < 0.95 + (s.roll(dx, 1, dz, 1602) - 0.5) * 0.35 || dx >= 5 && Math.abs(dz) <= 1;
                s.set(CX + dx, F, CZ + dz, stone ? Town.PAVING : earth);
            }
        }
    }

    // ---- The houses ----------------------------------------------------------------------------

    private static void put(Sculpt s, Bay bay, int u, int y, int v, BlockState state) {
        BlockPos p = bay.cell(u, y, v);
        s.set(p.getX(), p.getY(), p.getZ(), state);
    }

    private static void put(Sculpt s, Bay bay, int u, int y, int v, Block block) {
        put(s, bay, u, y, v, block.defaultBlockState());
    }

    private static void put(Sculpt s, Bay bay, int u, int y, int v, Mix mix) {
        BlockPos p = bay.cell(u, y, v);
        s.set(p.getX(), p.getY(), p.getZ(), mix);
    }

    /** The course of the roof over column {@code u}, which hangs a block out on both sides. */
    private static int roof(int high, int u) {
        return high - 1 + Math.min(u + 2, WIDE + 1 - u);
    }

    /** Four cells wide and three deep, a back and two sides, a porch beam, and a gable that faces the court. */
    private static void house(Sculpt s, Bay bay, Look look) {
        int high = look.high;
        Direction right = bay.right(), left = right.getOpposite();
        BlockState deep = right.getAxis() == Direction.Axis.X ? BEAM_Z : BEAM_X;
        for (int u = -1; u <= WIDE; u++) {
            for (int v = -1; v <= 3; v++) {
                boolean side = u == -1 || u == WIDE, back = v == -1;
                put(s, bay, u, -1, v, side || back ? Town.FOOT : v == 3 ? Town.PAVING : Mix.of(Blocks.SPRUCE_PLANKS));
                for (int y = 0; y < high; y++) put(s, bay, u, y, v, Sculpt.AIR);
                if (side && back) for (int y = 0; y < high; y++) put(s, bay, u, y, v, TIMBER);
                else if (side && v == 3) for (int y = 0; y < high; y++) put(s, bay, u, y, v, y == 0 ? Blocks.STONE_BRICK_WALL : Blocks.DARK_OAK_FENCE);
                else if (side || back) for (int y = 0; y < high; y++) put(s, bay, u, y, v, y == 0 ? Town.FOOT : look.wall);
                // The wall plate, and a loft floor inside it.
                if (side) put(s, bay, u, high, v, v == -1 || v == 3 ? TIMBER : deep);
                else if (back || v == 3) put(s, bay, u, high, v, look.wall);
                else put(s, bay, u, high, v, Blocks.SPRUCE_PLANKS);
            }
        }
        // Braces under the porch beam, and a lamp.
        put(s, bay, 0, high - 1, 3, stairs(Blocks.DARK_OAK_STAIRS, left, true));
        put(s, bay, WIDE - 1, high - 1, 3, stairs(Blocks.DARK_OAK_STAIRS, right, true));
        put(s, bay, 1, high - 1, 3, Lodge.HANGING);
        // A window in either side.
        for (int u : new int[] {-1, WIDE}) put(s, bay, u, 1, 1, Blocks.GLASS_PANE);
        // What is drawn at the back stands here.
        for (int u = 0; u < WIDE; u++) for (int y = 0; y < HIGH; y++) put(s, bay, u, y, 0, Blocks.BARRIER);
        // Gables, then the roof over them.
        for (int v : new int[] {-1, 3}) {
            for (int u = -1; u <= WIDE; u++) for (int y = high + 1; y < roof(high, u); y++) put(s, bay, u, y, v, look.wall);
        }
        // A shuttered window at the back, and what gets put down behind a house.
        for (int u = 1; u <= 2; u++) put(s, bay, u, 1, -2, facing(Blocks.DARK_OAK_TRAPDOOR, bay.faces().getOpposite()).setValue(BlockStateProperties.OPEN, true));
        put(s, bay, -1, 0, -2, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        // Behind, it hangs out only as far as the plot goes.
        BlockPos corner = bay.cell(-2, 0, -2), other = bay.cell(WIDE + 1, 0, -2);
        int from = Math.max(Math.hypot(corner.getX() - CX, corner.getZ() - CZ), Math.hypot(other.getX() - CX, other.getZ() - CZ)) <= PLOT.radius() + 0.5 ? -2 : -1;
        for (int u = -2; u <= WIDE + 1; u++) {
            for (int v = from; v <= 4; v++) {
                int y = roof(high, u);
                put(s, bay, u, y, v, stairs(look.tile, u <= 1 ? right : left, false));
            }
        }
    }

    /** A stone chimney with a fire at its top, against a slope of the roof. */
    private static void chimney(Sculpt s, Bay bay, int u, int high, Block stone) {
        for (int y = high; y <= high + 3; y++) put(s, bay, u, y, 0, stone);
        put(s, bay, u, high + 4, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
    }

    /** Beds stepping down along the side that faces the road, and birch at the windows. */
    private static void terraces(Sculpt s, Bay bay) {
        int u = WIDE + 1;
        for (int v = -1; v <= 3; v++) {
            int up = v < 1 ? 1 : 0;
            put(s, bay, u, up - 1, v, Blocks.MOSS_BLOCK);
            if (up == 1) put(s, bay, u, -1, v, Blocks.TERRACOTTA);
            else put(s, bay, u + 1, -1, v, Blocks.TERRACOTTA);
            put(s, bay, u, up, v, new Block[] {Blocks.PINK_TULIP, Blocks.AZURE_BLUET, Blocks.ALLIUM, Blocks.OXEYE_DAISY, Blocks.PINK_TULIP}[v + 1]);
        }
        for (int v : new int[] {0, 2}) put(s, bay, -2, 1, v, facing(Blocks.BIRCH_TRAPDOOR, bay.right().getOpposite()).setValue(BlockStateProperties.OPEN, true));
    }

    /** A striped awning over the front, and a pot of sand. */
    private static void sandbox(Sculpt s, Bay bay) {
        for (int u = -1; u <= WIDE; u++) put(s, bay, u, 2, 4, slab(Math.floorMod(u, 2) == 0 ? Blocks.SMOOTH_SANDSTONE_SLAB : Blocks.RED_SANDSTONE_SLAB, true));
        put(s, bay, -2, -1, 3, Blocks.SAND);
        put(s, bay, -2, 0, 3, Blocks.DEAD_BUSH);
        put(s, bay, -2, -1, 2, Blocks.SAND);
        put(s, bay, -2, 0, 2, Blocks.SANDSTONE_WALL);
        put(s, bay, -2, 0, 1, Blocks.CHISELED_SANDSTONE);
    }

    /** Snow that lies, a brick chimney and the wood for it. */
    private static void coldStorage(Sculpt s, Bay bay) {
        chimney(s, bay, -1, 4, Blocks.BRICKS);
        for (int v = -1; v <= 2; v++) {
            put(s, bay, -2, 0, v, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, bay.right().getAxis()));
            if (v < 1) put(s, bay, -2, 1, v, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, bay.right().getAxis()));
            put(s, bay, -2, v < 1 ? 2 : 1, v, Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, v < 1 ? 2 : 1));
        }
        put(s, bay, -2, 0, 3, Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 3));
        put(s, bay, WIDE + 1, 0, 3, Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 2));
        for (int v : new int[] {0, 2}) put(s, bay, WIDE + 1, 1, v, facing(Blocks.SPRUCE_TRAPDOOR, bay.right()).setValue(BlockStateProperties.OPEN, true));
    }

    /** Books in the window, a lectern by the door, and a red ribbon from the ridge to keep the place. */
    private static void finePrint(Sculpt s, Bay bay) {
        chimney(s, bay, WIDE, 4, Blocks.DEEPSLATE_BRICKS);
        for (int u : new int[] {-1, WIDE}) put(s, bay, u, 1, 0, Blocks.BOOKSHELF);
        put(s, bay, -2, 0, 3, facing(Blocks.LECTERN, bay.faces()));
        put(s, bay, -2, 0, 2, Blocks.BOOKSHELF);
        put(s, bay, -2, 1, 2, Blocks.BLACK_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        for (int y = 4; y <= 5; y++) put(s, bay, 1, y, 4, Blocks.RED_WOOL);
    }

    /** A false front taller than the house behind it, with a tin star, and a rail to tie a horse to. */
    private static void frontier(Sculpt s, Bay bay) {
        // The roof stops at the boards.
        for (int u = -2; u <= WIDE + 1; u++) put(s, bay, u, roof(3, u), 4, Sculpt.AIR);
        for (int u = -1; u <= WIDE; u++) {
            int top = u >= 0 && u < WIDE ? 6 : 4;
            for (int y = 3; y <= top; y++) put(s, bay, u, y, 3, Mix.patches(Blocks.SPRUCE_PLANKS, 3, Blocks.STRIPPED_SPRUCE_WOOD, 1));
            put(s, bay, u, top + 1, 3, slab(Blocks.DARK_OAK_SLAB, false));
            put(s, bay, u, 2, 4, slab(Blocks.SPRUCE_SLAB, true));
        }
        // The tin star, let into the boards: two points up and two down.
        Direction right = bay.right(), left = right.getOpposite();
        put(s, bay, 1, 5, 3, stairs(Blocks.DIORITE_STAIRS, right, false));
        put(s, bay, 2, 5, 3, stairs(Blocks.DIORITE_STAIRS, left, false));
        put(s, bay, 1, 4, 3, stairs(Blocks.DIORITE_STAIRS, right, true));
        put(s, bay, 2, 4, 3, stairs(Blocks.DIORITE_STAIRS, left, true));
        for (int v = 1; v <= 3; v++) put(s, bay, WIDE + 1, 0, v, Blocks.SPRUCE_FENCE);
        put(s, bay, WIDE + 1, 1, 1, Blocks.LANTERN);
        put(s, bay, -2, 0, 3, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    // ---- Sites where nobody has built yet ------------------------------------------------------

    /** North of the way in: the stone foot is laid and the first of the frame is up. */
    private static void frame(Sculpt s) {
        int x0 = CX + 9, x1 = CX + 12, z0 = CZ - 6, z1 = CZ - 3;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            s.set(x, F, z, edge ? Town.FOOT : Mix.of(Blocks.COARSE_DIRT));
            if (edge && !(x == x0 && z > z0 && z < z1)) s.set(x, F + 1, z, stairs(Blocks.COBBLESTONE_STAIRS, x == x1 ? Direction.WEST : z == z0 ? Direction.SOUTH : Direction.NORTH, false));
        }
        for (int[] at : new int[][] {{x1, z0}, {x1, z1}, {x0, z0}}) s.box(at[0], F + 1, at[1], at[0], F + 3, at[1], Blocks.OAK_FENCE);
        for (int z = z0; z <= z1; z++) s.set(x1, F + 4, z, slab(Blocks.OAK_SLAB, false));
        for (int x = x0; x < x1; x++) s.set(x, F + 4, z0, slab(Blocks.OAK_SLAB, false));
        s.set(x0, F + 1, z1, Blocks.STRIPPED_OAK_LOG.defaultBlockState());
        s.set(x0 + 1, F + 1, z0 + 1, Blocks.CRAFTING_TABLE);
        s.set(x0 + 1, F + 2, z0 + 1, Blocks.LANTERN);
    }

    /** West, by the water: timber carried in and stacked, and a bench to saw it on. */
    private static void planks(Sculpt s) {
        int x = CX - 11, z = CZ + 1;
        BlockState log = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        for (int dz = 1; dz <= 4; dz++) {
            s.set(x, F + 1, z + dz, log);
            s.set(x + 1, F + 1, z + dz, log);
            if (dz < 4) s.set(x, F + 2, z + dz, log);
        }
        for (int dz = 1; dz <= 3; dz++) {
            s.set(x + 3, F + 1, z + dz, dz == 3 ? slab(Blocks.OAK_SLAB, false) : Blocks.OAK_PLANKS.defaultBlockState());
            if (dz == 1) s.set(x + 3, F + 2, z + dz, slab(Blocks.OAK_SLAB, false));
        }
        s.set(x + 1, F + 2, z + 1, facing(Blocks.STONECUTTER, Direction.EAST));
    }

    /** South of the way in: a bed dug before any house, to see what grows. */
    private static void garden(Sculpt s) {
        int x0 = CX + 8, x1 = CX + 10, z0 = CZ + 4, z1 = CZ + 6;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            s.set(x, F, z, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
            s.set(x, F + 1, z, x == x0 ? Blocks.CARROTS.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7) : x == x1 ? Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 4)
                    : Blocks.BEETROOTS.defaultBlockState().setValue(BlockStateProperties.AGE_3, 3));
        }
        for (int x = x0; x <= x1; x++) for (int z : new int[] {z0 - 1, z1 + 1}) s.set(x, F + 1, z, facing(Blocks.SPRUCE_TRAPDOOR, z < z0 ? Direction.SOUTH : Direction.NORTH).setValue(BlockStateProperties.OPEN, true));
        for (int z = z0; z <= z1; z++) s.set(x1 + 1, F + 1, z, facing(Blocks.SPRUCE_TRAPDOOR, Direction.WEST).setValue(BlockStateProperties.OPEN, true));
        s.set(x0 - 1, F + 1, z0, Blocks.COMPOSTER);
        s.set(x0 - 1, F + 1, z1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
    }

    // ---- The court -----------------------------------------------------------------------------

    /** In the corner by the water: a fire, the kettle that is always on, and a chimney. */
    private static void hearth(Sculpt s) {
        int x = CX - 11, z = CZ + 7;
        for (int dz = 0; dz <= 1; dz++) s.box(x, F + 1, z + dz, x, F + 3, z + dz, Lodge.BRICK);
        s.set(x, F + 4, z + 1, stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false));
        s.box(x, F + 4, z, x, F + 6, z, Lodge.BRICK);
        s.set(x, F + 7, z, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        s.set(x + 1, F, z, Blocks.STONE_BRICKS);
        s.set(x + 1, F + 1, z, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        s.set(x + 1, F + 2, z, Blocks.CAULDRON);
        s.set(x + 1, F + 1, z + 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(x + 1, F + 2, z + 1, Blocks.FLOWER_POT);
        s.set(x + 2, F + 1, z + 1, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
    }

    /** One long table under the tree, a seat for every house, and more cake than anybody has eaten. */
    private static void table(Sculpt s, boolean before) {
        int x0 = CX - 3, x1 = CX + 4;
        for (int x = x0; x <= x1; x++) s.set(x, F + 1, CZ, x == x0 || x == x1 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : slab(Blocks.SPRUCE_SLAB, true));
        s.set(CX + 1, F + 2, CZ, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        s.set(x0, F + 2, CZ, Blocks.POTTED_AZURE_BLUET);
        s.set(x1, F + 2, CZ, Blocks.POTTED_PINK_TULIP);
        s.set(CX - 1, F + 2, CZ, Blocks.CAKE);
        s.set(CX + 3, F + 2, CZ, Blocks.CAKE.defaultBlockState().setValue(BlockStateProperties.BITES, 2));
        for (int x = x0 + 1; x < x1; x += 2) {
            for (int dz : new int[] {-1, 1}) s.set(x, F + 1, CZ + dz, stairs(Blocks.SPRUCE_STAIRS, dz < 0 ? Direction.NORTH : Direction.SOUTH, false));
        }
        s.set(x1 + 1, F + 1, CZ, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
        if (before) {
            s.set(x0 + 3, F + 2, CZ + 1, s.v.at(x0 + 3, F + 1, CZ + 1));
            s.set(x0 + 3, F + 1, CZ + 1, Blocks.SPRUCE_PLANKS);
        }
    }

    /** A cherry at the far end of the table, leaning over it, high enough to walk under, with lamps in its arms. */
    private static void tree(Sculpt s) {
        BlockState leaf = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        Vec3 foot = new Vec3(CX - 4.5, F + 1, CZ + 2.5), fork = new Vec3(CX - 3.8, F + 5.5, CZ + 1.6);
        Garden.limb(s, Blocks.CHERRY_LOG, foot, fork, 0);
        s.set(CX - 5, F + 1, CZ + 3, Blocks.CHERRY_WOOD);
        double[][] arms = {{-0.5, 9, 0.3, 3.3, 2}, {-5, 8.5, -0.5, 2.7, 1.7}, {-3, 10, 1.5, 2.8, 2}, {1.8, 8.6, -0.8, 2, 1.4}};
        for (double[] a : arms) {
            Vec3 end = new Vec3(CX + a[0], F + a[1], CZ + a[2]);
            Garden.limb(s, Blocks.CHERRY_LOG, fork, end, -0.2);
            Garden.cushion(s, end.x, end.y, end.z, a[3], a[4], leaf, leaf, 0, 0.14);
        }
        // Lamps on chains from whatever hangs over these spots.
        for (int[] at : new int[][] {{-1, -1}, {1, 1}, {-5, -1}, {-2, 2}}) {
            int x = CX + at[0], z = CZ + at[1], y = F + 5;
            while (y < F + 11 && s.v.isAir(x, y, z)) y++;
            if (y >= F + 11) continue;
            for (int c = F + 5; c < y; c++) s.set(x, c, z, Blocks.CHAIN);
            s.set(x, F + 4, z, Lodge.HANGING);
        }
    }

    private static void petals(Sculpt s) {
        for (int dx = -9; dx <= 7; dx++) for (int dz = -7; dz <= 6; dz++) {
            int x = CX + dx, z = CZ + dz;
            double near = Math.hypot(dx + 2, dz), r = s.roll(x, F + 1, z, 1611);
            if (r > 0.42 - near * 0.045 || !s.v.isAir(x, F + 1, z) || !s.v.isFull(x, F, z) || SPOTS.contains(new BlockPos(x, F + 1, z))) continue;
            if (s.v.at(x, F, z).is(Blocks.SPRUCE_PLANKS)) continue;
            s.set(x, F + 1, z, Blocks.PINK_PETALS.defaultBlockState().setValue(BlockStateProperties.FLOWER_AMOUNT, 1 + (int) (s.roll(x, F, z, 1612) * 4))
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue((int) (s.roll(x, F, z, 1613) * 4))));
        }
    }
}
