package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The Keepers' corner (docs/HUB.md §4d): where every Keeper you free moves in. A court with a long table laid down its middle and
 * a hearth at its head, under one roof that runs round three sides. Under the roof are six bays, one for each world. What is in a
 * bay each player sees for themselves ({@code world/hub/keepsakes/client}): boxes under a sheet, or a piece of that world with
 * its Keeper and the Guardian that held them. Here it is only a place kept free for that: the row at the back of a bay is shut
 * with barriers, so nobody walks through what is drawn there.
 *
 * <p>In the wrong version one of the seats is higher than the others.
 */
public final class HubKeepers {
    private static final Plot PLOT = Homestead.plot("spare_yard");
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    /** The outer walls: west, and north and south. The east end is open. Its far corners are the plot's edge. */
    private static final int WEST = -8, EAST = 8, BACK = 6;
    /** A bay is this wide, and what is drawn at its back this high. */
    public static final int WIDE = 4, HIGH = 3;
    /** A post between two bays, and at both ends. */
    private static final int[] POSTS = {-7, -2, 3, 8};

    /**
     * One world's bay.
     *
     * @param x0    its western cell, from the middle of the court
     * @param north on the north side, looking south. The others look north
     */
    public record Bay(String world, int x0, boolean north) {
        /**
         * A cell of it, as somebody in the court sees it: {@code u} from the left, {@code y} up from the floor, {@code v} towards
         * them from the back row. Rows 1 and 2 are floor to stand on.
         */
        public BlockPos cell(int u, int y, int v) {
            return new BlockPos(CX + (north ? x0 + u : x0 + WIDE - 1 - u), F + 1 + y, CZ + (north ? v - BACK + 1 : BACK - 1 - v));
        }

        /** A point of it, in the same directions, from the left back corner of its floor. */
        public Vec3 point(double u, double y, double v) {
            return new Vec3(CX + (north ? x0 + u : x0 + WIDE - u), F + 1 + y, CZ + (north ? v - BACK + 1 : BACK - v));
        }

        /** What turns a block drawn for a north bay into this one's. */
        public Rotation turn() {
            return north ? Rotation.NONE : Rotation.CLOCKWISE_180;
        }

        /** Where its Keeper stands: at the edge of the court, in the middle of the bay. */
        public BlockPos keeper() {
            return cell(2, 0, 2);
        }
    }

    /** From the way in to the hearth, in the order of the game: whoever was freed first sits nearest the door. */
    public static final List<Bay> BAYS = List.of(new Bay("terraces", 4, true), new Bay("sandbox", 4, false), new Bay("cold_storage", -1, true), new Bay("cache", -1, false),
            new Bay("fine_print", -6, true), new Bay("frontier", -6, false));

    /** By the hearth, for the Keeper of a world that has no bay yet. They are still unpacking. */
    public static final List<BlockPos> SPARE = List.of(new BlockPos(CX - 6, F + 1, CZ - 1), new BlockPos(CX - 6, F + 1, CZ + 1));

    /** Everywhere a Keeper can stand. */
    public static final List<BlockPos> SPOTS = Stream.concat(BAYS.stream().map(Bay::keeper), SPARE.stream()).toList();

    /** The middle of the court. */
    public static final BlockPos MIDDLE = new BlockPos(CX, F + 1, CZ);

    private HubKeepers() {}

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        Mix court = Mix.patches(Blocks.PACKED_MUD, 2, Blocks.MUD_BRICKS, 3, Blocks.PACKED_MUD, 1);
        for (int dx = WEST; dx <= EAST; dx++) {
            for (int dz = -BACK; dz <= BACK; dz++) {
                int x = CX + dx, z = CZ + dz, side = BACK - Math.abs(dz), west = dx - WEST;
                // How far in from the nearest wall: 0 is the wall, 3 the edge of the roof. The west side is one row shallower.
                int in = Math.min(side, west);
                boolean roofed = side <= 3 || west <= 2, post = side <= 3 && isPost(dx);
                s.set(x, F, z, in == 0 ? Lodge.FOOT : roofed && in < 3 ? Lodge.BOARDS : in == 3 ? Mix.of(Blocks.STONE_BRICKS) : court);
                if (in == 0) {
                    // Stone to the knee, boards above, and a log wherever two bays meet. The chimney is stone all the way.
                    boolean chimney = dx == WEST && Math.abs(dz) <= 1;
                    s.box(x, F + 1, z, x, F + 4, z, chimney ? Lodge.BRICK : post || dx == WEST && Math.abs(dz) == 3 || dx == WEST && side == 0 ? Mix.of(Lodge.POST) : Lodge.FILL);
                    if (!chimney) s.set(x, F + 1, z, Lodge.BRICK);
                } else if (post && side <= 3 && side != 2) {
                    // Between two bays: shut beside what is drawn, open in front of it, and a post under the edge of the roof.
                    if (side == 1) s.box(x, F + 1, z, x, F + 4, z, Lodge.FILL);
                    else s.box(x, F + 1, z, x, F + 2, z, Blocks.SPRUCE_FENCE);
                }
                if (!roofed) continue;
                s.set(x, in == 0 ? F + 5 : in == 3 ? F + 3 : F + 4, z, Mix.of(slab(in == 1 || in == 3 ? Blocks.WAXED_EXPOSED_CUT_COPPER_SLAB : Blocks.WAXED_CUT_COPPER_SLAB, in == 1 || in == 3)));
            }
        }
        // Kept free for what each player sees there.
        for (Bay bay : BAYS) {
            BlockPos a = bay.cell(0, 0, 0), b = bay.cell(WIDE - 1, HIGH - 1, 0);
            s.box(Math.min(a.getX(), b.getX()), a.getY(), a.getZ(), Math.max(a.getX(), b.getX()), b.getY(), b.getZ(), Blocks.BARRIER);
        }
        // A lamp over the way between two bays.
        for (int dx : POSTS) for (int dz : new int[] {-BACK + 2, BACK - 2}) if (dx != WEST + 1) s.set(CX + dx, F + 3, CZ + dz, Lodge.HANGING);
        hearth(s);
        table(s, before);
        s.sign(CX + WEST + 1, F + 1, CZ + 1, Direction.EAST, "killclaude.hub.keepers.note", 4);
        Lodge.path(s, CX + EAST + 1.5, CZ + 0.5, CX + PLOT.radius() + 5, CZ + 2.5, F, 1.8);
        Lodge.lawn(s, PLOT);
        site.arrival("keepers", CX + EAST + 0.5, F + 1, CZ + 0.5, 90);
        site.camera("keep_out", CX + 16, F + 8, CZ + 10, CX, F + 2, CZ).camera("keep_in", CX + 8, F + 2.7, CZ + 0.5, CX - 6, F + 1.6, CZ + 0.5)
                .camera("keep_north", CX + 3, F + 2.6, CZ + 2, CX + 1, F + 1.8, CZ - 5).camera("keep_south", CX - 3, F + 2.6, CZ - 2, CX - 1, F + 1.8, CZ + 5)
                .camera("keep_top", CX + 6, F + 19, CZ + 7, CX, F, CZ);
    }

    private static boolean isPost(int dx) {
        for (int post : POSTS) if (post == dx) return true;
        return false;
    }

    /** At the head of the table: a fire, the kettle that is always on, and the boxes of whoever comes next. */
    private static void hearth(Sculpt s) {
        int x = CX + WEST + 1;
        s.box(CX + WEST, F + 5, CZ, CX + WEST, F + 8, CZ, Lodge.BRICK);
        s.set(CX + WEST, F + 9, CZ, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        s.set(x, F + 1, CZ, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        s.set(x, F + 2, CZ, Blocks.CAULDRON);
        // Somebody has carried boxes here already, in case.
        Lodge.clutter(s, x, F + 1, CZ - 2, Direction.EAST);
        s.set(x, F + 1, CZ + 2, Blocks.COMPOSTER);
        s.set(x, F + 2, CZ + 2, Blocks.ORANGE_TULIP);
    }

    /** One long table, a seat for every bay, and more cake than anybody has eaten. */
    private static void table(Sculpt s, boolean before) {
        int x0 = CX - 3, x1 = CX + 5;
        for (int x = x0; x <= x1; x++) s.set(x, F + 1, CZ, x == x0 || x == x1 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : slab(Blocks.SPRUCE_SLAB, true));
        s.set(CX + 1, F + 2, CZ, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        s.set(x0, F + 2, CZ, Blocks.POTTED_AZURE_BLUET);
        s.set(x1, F + 2, CZ, Blocks.FLOWER_POT);
        s.set(CX - 1, F + 2, CZ, Blocks.CAKE);
        s.set(CX + 3, F + 2, CZ, Blocks.CAKE.defaultBlockState().setValue(BlockStateProperties.BITES, 2));
        for (int x = x0 + 1; x < x1; x += 3) {
            for (int dz : new int[] {-1, 1}) s.set(x, F + 1, CZ + dz, stairs(Blocks.SPRUCE_STAIRS, dz < 0 ? Direction.NORTH : Direction.SOUTH, false));
        }
        if (before) {
            s.set(x0 + 4, F + 2, CZ + 1, s.v.at(x0 + 4, F + 1, CZ + 1));
            s.set(x0 + 4, F + 1, CZ + 1, Blocks.SPRUCE_PLANKS);
        }
    }
}
