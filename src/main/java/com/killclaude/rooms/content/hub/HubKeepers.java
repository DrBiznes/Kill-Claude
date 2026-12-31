package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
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
     * @param porch the row its front posts stand in
     * @param odd   now and then a tile of another kind
     */
    private record Look(int high, int porch, Mix wall, Block tile, Block odd, Block lip) {}

    private static Look look(String world) {
        return switch (world) {
            case "terraces" -> new Look(3, 3, Mix.of(Blocks.WHITE_TERRACOTTA), Blocks.BRICK_STAIRS, Blocks.GRANITE_STAIRS, Blocks.BRICK_SLAB);
            case "sandbox" -> new Look(3, 3, Mix.patches(Blocks.SMOOTH_SANDSTONE, 5, Blocks.CUT_SANDSTONE, 1), Blocks.MUD_BRICK_STAIRS, Blocks.JUNGLE_STAIRS, Blocks.MUD_BRICK_SLAB);
            case "cold_storage" -> new Look(4, 3, Mix.of(BuildingBlocks.CLAPBOARD_SLATE.get()), BuildingBlocks.SHINGLES.stairs().get(), BuildingBlocks.SHINGLES_SNOWY.stairs().get(),
                    BuildingBlocks.SHINGLES.slab().get());
            case "fine_print" -> new Look(4, 3, Mix.of(Blocks.MUSHROOM_STEM), Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.DEEPSLATE_TILE_SLAB);
            // Its porch is a block deeper: what stands in it is long.
            default -> new Look(3, 4, Mix.patches(Blocks.SPRUCE_PLANKS, 3, Blocks.STRIPPED_SPRUCE_WOOD, 2, Blocks.STRIPPED_OAK_WOOD, 1), Blocks.SPRUCE_STAIRS, Blocks.DARK_OAK_STAIRS,
                    Blocks.SPRUCE_SLAB);
        };
    }

    private HubKeepers() {}

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        court(s);
        for (Bay bay : BAYS) house(s, bay, look(bay.world()));
        terraces(s, BAYS.get(0), look("terraces"));
        sandbox(s, BAYS.get(1), look("sandbox"));
        coldStorage(s, BAYS.get(2), look("cold_storage"));
        finePrint(s, BAYS.get(3), look("fine_print"));
        frontier(s, BAYS.get(4), look("frontier"));
        frame(s);
        planks(s);
        garden(s);
        hearth(s);
        table(s, before);
        tree(s);
        petals(s);
        s.sign(CX + 6, F + 1, CZ + 3, Direction.EAST, "killclaude.hub.keepers.note", 4);
        Lodge.path(s, CX + 7.5, CZ + 0.5, CX + PLOT.radius() + 5, CZ + 2.5, F, 1.8);
        Lodge.lawn(s, PLOT);
        gate(s);
        site.arrival("keepers", CX + 8.5, F + 1, CZ + 0.5, 90);
        site.camera("keep_out", CX + 19, F + 11, CZ + 4, CX - 2, F + 2, CZ - 1).camera("keep_in", CX + 9.5, F + 2.7, CZ + 0.5, CX - 6, F + 3, CZ + 0.5)
                .camera("keep_north", CX, F + 3.6, CZ + 3.5, CX - 0.5, F + 2, CZ - 9).camera("keep_south", CX + 2, F + 3.6, CZ - 3.5, CX - 1, F + 2, CZ + 9)
                .camera("keep_top", CX + 5, F + 27, CZ + 10, CX, F, CZ).camera("keep_road", 0.5, F + 4.5, CZ + 5.5, CX - 3, F + 3, CZ - 1)
                .camera("keep_river", CX - 21, F + 9, CZ + 3, CX - 4, F + 2, CZ);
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

    /** The course of the roof over column {@code u}. */
    private static int roof(int high, int u) {
        return high - 1 + Math.min(u + 2, WIDE + 1 - u);
    }

    /** Four cells wide, a back and two sides, a porch beam, and a gable that faces the court. */
    private static void house(Sculpt s, Bay bay, Look look) {
        int high = look.high, porch = look.porch;
        Direction right = bay.right(), left = right.getOpposite();
        BlockState deep = right.getAxis() == Direction.Axis.X ? BEAM_Z : BEAM_X;
        for (int u = -1; u <= WIDE; u++) {
            for (int v = -1; v <= porch; v++) {
                boolean side = u == -1 || u == WIDE, back = v == -1;
                put(s, bay, u, -1, v, side || back ? Town.FOOT : v == porch ? Town.PAVING : Mix.of(Blocks.SPRUCE_PLANKS));
                for (int y = 0; y < high; y++) put(s, bay, u, y, v, Sculpt.AIR);
                if (side && back) for (int y = 0; y < high; y++) put(s, bay, u, y, v, TIMBER);
                else if (side && v == porch) for (int y = 0; y < high; y++) put(s, bay, u, y, v, y == 0 ? Blocks.STONE_BRICK_WALL : Blocks.DARK_OAK_FENCE);
                else if (side || back) for (int y = 0; y < high; y++) put(s, bay, u, y, v, y == 0 ? Town.FOOT : look.wall);
                // The wall plate, and a loft floor inside it.
                if (side) put(s, bay, u, high, v, back || v == porch ? TIMBER : deep);
                else if (back || v == porch) put(s, bay, u, high, v, look.wall);
                else put(s, bay, u, high, v, Blocks.SPRUCE_PLANKS);
            }
        }
        // Braces under the porch beam, and a lamp.
        put(s, bay, 0, high - 1, porch, stairs(Blocks.DARK_OAK_STAIRS, left, true));
        put(s, bay, WIDE - 1, high - 1, porch, stairs(Blocks.DARK_OAK_STAIRS, right, true));
        put(s, bay, 1, high - 1, porch, Lodge.HANGING);
        // What is drawn at the back stands here.
        for (int u = 0; u < WIDE; u++) for (int y = 0; y < HIGH; y++) put(s, bay, u, y, 0, Blocks.BARRIER);
        // Gables, then the roof over them: it ends on the walls, with a thin lip, so that they show.
        for (int v : new int[] {-1, porch}) {
            for (int u = -1; u <= WIDE; u++) for (int y = high + 1; y < roof(high, u); y++) put(s, bay, u, y, v, look.wall);
        }
        for (int v = -2; v <= porch + 1; v++) {
            for (int u = -1; u <= WIDE; u++) {
                BlockPos p = bay.cell(u, roof(high, u), v);
                if (Math.hypot(p.getX() - CX, p.getZ() - CZ) > PLOT.radius() + 0.5) continue;
                boolean odd = bay.world().equals("cold_storage") ? Noise.at(1621, p.getX() / 2.5, p.getY(), p.getZ() / 2.5) > 0.56 : s.roll(p.getX(), p.getY(), p.getZ(), 1622) < 0.18;
                put(s, bay, u, roof(high, u), v, stairs(odd ? look.odd : look.tile, u <= 1 ? right : left, false));
            }
            for (int u : new int[] {-2, WIDE + 1}) put(s, bay, u, high - 1, v, slab(look.lip, true));
        }
        // The back: a window with its shutters shut and a sill, and a barrel.
        for (int u = 1; u <= 2; u++) {
            put(s, bay, u, 1, -2, facing(Blocks.DARK_OAK_TRAPDOOR, bay.faces().getOpposite()).setValue(BlockStateProperties.OPEN, true));
            put(s, bay, u, 0, -2, stairs(Blocks.SPRUCE_STAIRS, bay.faces(), true));
        }
        put(s, bay, -1, 0, -2, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    /**
     * A window in the side at column {@code u}, with shutters, a sill and something in flower.
     *
     * @param out from the wall
     */
    private static void window(Sculpt s, Bay bay, int u, Direction out, Block flower) {
        int beyond = u < 0 ? u - 1 : u + 1;
        put(s, bay, u, 1, 1, Blocks.GLASS_PANE);
        for (int v : new int[] {0, 2}) put(s, bay, beyond, 1, v, facing(Blocks.DARK_OAK_TRAPDOOR, out).setValue(BlockStateProperties.OPEN, true));
        put(s, bay, beyond, 0, 1, stairs(Blocks.SPRUCE_STAIRS, out.getOpposite(), true));
        put(s, bay, beyond, 1, 1, flower);
    }

    /** A little window standing out of the side of a roof, over column {@code u}. */
    private static void dormer(Sculpt s, Bay bay, Look look, int u) {
        int y = look.high + 1, in = u < 0 ? 1 : -1;
        put(s, bay, u, y, 0, look.wall);
        put(s, bay, u, y, 1, Blocks.GLASS_PANE);
        put(s, bay, u, y, 2, look.wall);
        for (int i = 0; i <= 1; i++) {
            put(s, bay, u + in * i, y + 1, 0, stairs(look.tile, bay.faces(), false));
            put(s, bay, u + in * i, y + 1, 1, slab(look.lip, false));
            put(s, bay, u + in * i, y + 1, 2, stairs(look.tile, bay.faces().getOpposite(), false));
        }
    }

    /** A stone chimney with a fire at its top, against a slope of the roof. */
    private static void chimney(Sculpt s, Bay bay, int u, int high, Block stone) {
        for (int y = high; y <= high + 3; y++) put(s, bay, u, y, 0, stone);
        put(s, bay, u, high + 4, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
    }

    /** Beds stepping down along the side that faces the road, and a window over them. */
    private static void terraces(Sculpt s, Bay bay, Look look) {
        Block[] blooms = {Blocks.PINK_TULIP, Blocks.AZURE_BLUET, Blocks.ALLIUM, Blocks.OXEYE_DAISY, Blocks.RED_TULIP};
        for (int v = -1; v <= 3; v++) {
            // The lip of the roof would shade them.
            put(s, bay, WIDE + 1, look.high - 1, v, Sculpt.AIR);
            put(s, bay, WIDE + 1, 0, v, Blocks.TERRACOTTA);
            put(s, bay, WIDE + 1, 1, v, Blocks.MOSS_BLOCK);
            put(s, bay, WIDE + 1, 2, v, blooms[(v + 1) % 5]);
            if (v < 0 || v > 2) continue;
            put(s, bay, WIDE + 2, 0, v, Blocks.MOSS_BLOCK);
            put(s, bay, WIDE + 2, 1, v, blooms[(v + 3) % 5]);
        }
        dormer(s, bay, look, WIDE);
        window(s, bay, -1, bay.right().getOpposite(), Blocks.POTTED_PINK_TULIP);
    }

    /** A striped awning over the front, a dormer to the road, and pots of sand. */
    private static void sandbox(Sculpt s, Bay bay, Look look) {
        for (int u = -1; u <= WIDE; u++) put(s, bay, u, 2, 4, slab(Math.floorMod(u, 2) == 0 ? Blocks.SMOOTH_SANDSTONE_SLAB : Blocks.RED_SANDSTONE_SLAB, true));
        window(s, bay, -1, bay.right().getOpposite(), Blocks.POTTED_CACTUS);
        window(s, bay, WIDE, bay.right(), Blocks.POTTED_DEAD_BUSH);
        dormer(s, bay, look, -1);
        put(s, bay, -2, -1, 3, Blocks.SAND);
        put(s, bay, -2, 0, 3, Blocks.DEAD_BUSH);
        put(s, bay, -2, 0, -1, Blocks.CHISELED_SANDSTONE);
    }

    /** Snow that lies, a brick chimney and the wood for it. */
    private static void coldStorage(Sculpt s, Bay bay, Look look) {
        window(s, bay, -1, bay.right().getOpposite(), Blocks.POTTED_SPRUCE_SAPLING);
        window(s, bay, WIDE, bay.right(), Blocks.POTTED_FERN);
        chimney(s, bay, -1, look.high, Blocks.BRICKS);
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, bay.right().getAxis());
        put(s, bay, -2, 0, 3, log);
        put(s, bay, -2, 0, 2, Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 2));
        put(s, bay, -2, 1, 3, Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 2));
        put(s, bay, WIDE + 1, 0, 3, Blocks.SNOW.defaultBlockState().setValue(BlockStateProperties.LAYERS, 3));
    }

    /** Books, a lectern by the door, and a red ribbon from the ridge to keep the place. */
    private static void finePrint(Sculpt s, Bay bay, Look look) {
        window(s, bay, -1, bay.right().getOpposite(), Blocks.POTTED_POPPY);
        window(s, bay, WIDE, bay.right(), Blocks.POTTED_WHITE_TULIP);
        chimney(s, bay, WIDE, look.high, Blocks.DEEPSLATE_BRICKS);
        put(s, bay, -2, 0, 3, facing(Blocks.LECTERN, bay.faces()));
        put(s, bay, WIDE + 1, 0, 3, Blocks.BOOKSHELF);
        put(s, bay, WIDE + 1, 1, 3, Blocks.BLACK_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        for (int y = 4; y <= 5; y++) put(s, bay, 1, y, 4, Blocks.RED_WOOL);
    }

    /** A false front taller than the house behind it, with a shuttered window up in it, and a rail to tie a horse to. */
    private static void frontier(Sculpt s, Bay bay, Look look) {
        int porch = look.porch;
        window(s, bay, -1, bay.right().getOpposite(), Blocks.POTTED_DEAD_BUSH);
        window(s, bay, WIDE, bay.right(), Blocks.POTTED_CACTUS);
        for (int u = -1; u <= WIDE; u++) {
            // The roof stops at the boards.
            put(s, bay, u, roof(look.high, u), porch + 1, Sculpt.AIR);
            int top = u >= 0 && u < WIDE ? 6 : 4;
            for (int y = 3; y <= top; y++) put(s, bay, u, y, porch, Mix.patches(Blocks.SPRUCE_PLANKS, 3, Blocks.STRIPPED_SPRUCE_WOOD, 1));
            put(s, bay, u, top + 1, porch, slab(Blocks.DARK_OAK_SLAB, false));
            put(s, bay, u, 2, porch + 1, slab(Blocks.SPRUCE_SLAB, true));
        }
        for (int u = 1; u <= 2; u++) put(s, bay, u, 4, porch + 1, facing(Blocks.DARK_OAK_TRAPDOOR, bay.faces()).setValue(BlockStateProperties.OPEN, true));
        put(s, bay, -2, 0, porch, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        for (int v = 3; v <= porch; v++) put(s, bay, WIDE + 1, 0, v, Blocks.SPRUCE_FENCE);
        put(s, bay, WIDE + 1, 1, porch, Blocks.LANTERN);
    }

    /** The way in: a small gate with a shingle roof and one lamp, three can walk through side by side. */
    private static void gate(Sculpt s) {
        int x = CX + 11;
        // Nothing grows on the way to it.
        for (int px = CX + 8; px <= CX + 19; px++) for (int pz = CZ - 1; pz <= CZ + 3; pz++) for (int y = F + 1; y <= F + 2; y++) {
            if (!s.v.isAir(px, y, pz) && !s.v.isFull(px, y, pz)) s.set(px, y, pz, Sculpt.AIR);
        }
        for (int z : new int[] {CZ - 2, CZ + 2}) {
            s.set(x, F, z, Town.FOOT);
            s.set(x, F + 1, z, Blocks.CHISELED_STONE_BRICKS);
            s.box(x, F + 2, z, x, F + 3, z, Blocks.DARK_OAK_FENCE);
        }
        s.box(x, F + 4, CZ - 2, x, F + 4, CZ + 2, BEAM_Z);
        for (int z = CZ - 2; z <= CZ + 2; z++) {
            s.set(x - 1, F + 5, z, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
            s.set(x + 1, F + 5, z, stairs(Blocks.SPRUCE_STAIRS, Direction.WEST, false));
            s.set(x, F + 5, z, Blocks.SPRUCE_PLANKS);
            s.set(x, F + 6, z, slab(Blocks.SPRUCE_SLAB, false));
        }
        s.set(x, F + 3, CZ, Lodge.HANGING);
    }

    // ---- Sites where nobody has built yet ------------------------------------------------------

    /** South of the way in: the stone foot is laid and the first of the frame is up. */
    private static void frame(Sculpt s) {
        int x0 = CX + 9, x1 = CX + 11, z0 = CZ + 5, z1 = CZ + 7;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            s.set(x, F, z, edge ? Town.FOOT : Mix.of(Blocks.COARSE_DIRT));
            if (edge && !(x == x0 && z > z0 && z < z1)) s.set(x, F + 1, z, stairs(Blocks.COBBLESTONE_STAIRS, x == x1 ? Direction.WEST : z == z0 ? Direction.SOUTH : Direction.NORTH, false));
        }
        for (int[] at : new int[][] {{x1, z0}, {x1, z1}, {x0, z0}}) s.box(at[0], F + 1, at[1], at[0], F + 2, at[1], Blocks.OAK_FENCE);
        for (int z = z0; z <= z1; z++) s.set(x1, F + 3, z, slab(Blocks.OAK_SLAB, false));
        for (int x = x0; x < x1; x++) s.set(x, F + 3, z0, slab(Blocks.OAK_SLAB, false));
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

    /** North of the way in: a bed dug before any house, to see what grows. */
    private static void garden(Sculpt s) {
        int x0 = CX + 9, x1 = CX + 11, z0 = CZ - 6, z1 = CZ - 5;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            s.set(x, F, z, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
            s.set(x, F + 1, z, x == x0 ? Blocks.CARROTS.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7) : x == x1 ? Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 4)
                    : Blocks.BEETROOTS.defaultBlockState().setValue(BlockStateProperties.AGE_3, 3));
        }
        for (int x = x0; x <= x1; x++) for (int z : new int[] {z0 - 1, z1 + 1}) s.set(x, F + 1, z, facing(Blocks.SPRUCE_TRAPDOOR, z < z0 ? Direction.SOUTH : Direction.NORTH).setValue(BlockStateProperties.OPEN, true));
        for (int z = z0; z <= z1; z++) s.set(x1 + 1, F + 1, z, facing(Blocks.SPRUCE_TRAPDOOR, Direction.WEST).setValue(BlockStateProperties.OPEN, true));
        s.set(x1 + 1, F + 1, z0 - 1, Blocks.COMPOSTER);
        s.set(x1, F + 1, z1 + 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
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

    /** A cherry at the far end of the table, leaning over it: a few rising limbs, each with a cloud of its own, and strands that hang. */
    private static void tree(Sculpt s) {
        BlockState leaf = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        Vec3 foot = new Vec3(CX - 4.5, F + 1, CZ + 2.5), knee = new Vec3(CX - 4.5, F + 3, CZ + 2.3), fork = new Vec3(CX - 3.5, F + 4.6, CZ + 1.5);
        Garden.limb(s, Blocks.CHERRY_LOG, foot, knee, 0);
        Garden.limb(s, Blocks.CHERRY_LOG, knee, fork, 0);
        // Its feet.
        s.set(CX - 6, F + 1, CZ + 2, Blocks.CHERRY_WOOD);
        s.set(CX - 5, F + 1, CZ + 3, Blocks.CHERRY_WOOD);
        // Where each limb ends, and how wide and high its cloud is.
        double[][] limbs = {{0.8, 7.2, -0.8, 2.7, 1.6}, {-6.5, 7.4, -1.2, 2.5, 1.5}, {-4.5, 7, 4.8, 2.4, 1.4}, {-2.2, 8.6, 0.8, 2.8, 1.7}};
        for (double[] a : limbs) {
            Vec3 end = new Vec3(CX + a[0], F + a[1], CZ + a[2]);
            Garden.limb(s, Blocks.CHERRY_LOG, fork, end, -0.3);
            Garden.cushion(s, end.x, end.y, end.z, a[3], a[4], leaf, leaf, 0, 0.3);
        }
        // Little clouds between, so that the edge is broken.
        for (double[] a : new double[][] {{2.5, 6.6, 1.5, 1.6}, {-1, 7, -3.2, 1.7}, {-7, 6.6, 2, 1.5}, {0, 7.4, 3, 1.8}}) {
            Garden.cushion(s, CX + a[0], F + a[1], CZ + a[2], a[3], 1, leaf, leaf, 0, 0.3);
        }
        // Strands that hang from the undersides, never low enough to walk into.
        for (int x = CX - 10; x <= CX + 5; x++) for (int z = CZ - 5; z <= CZ + 8; z++) {
            if (s.roll(x, F, z, 1631) > 0.22) continue;
            for (int y = F + 6; y <= F + 8; y++) {
                if (!s.v.at(x, y, z).is(Blocks.CHERRY_LEAVES) || !s.v.isAir(x, y - 1, z)) continue;
                int down = 1 + (int) (s.roll(x, y, z, 1632) * 2);
                for (int k = 1; k <= down && y - k >= F + 4 && s.v.isAir(x, y - k, z); k++) s.set(x, y - k, z, leaf);
                break;
            }
        }
        // Lamps on chains from whatever hangs over these spots.
        for (int[] at : new int[][] {{-1, -1}, {1, 1}, {-6, -2}, {-2, 3}}) {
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
