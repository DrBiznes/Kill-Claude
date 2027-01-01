package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The trampoline yard (docs/RANCH.md §4): one trampoline, three in a row, a springboard tower. A mat is only a barrier in blocks: the
 * mat that sags on it (with its frame and springs) and the springboards are models, drawn by {@code ranch/play/client/TrampolineView}.
 */
public final class RanchTrampoline {
    private RanchTrampoline() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, G = RanchLand.G, F = G + 1;
    /** The floors of the tower's two platforms: their upper sides are the heights of the two springboards. */
    private static final int LOW = F + 4, HIGH = F + 9;

    /** What level 1 looks like, in a few boxes, for the hologram while nothing stands there. In level coordinates. */
    public static final List<AABB> OUTLINE = outline();

    /** Where a flag flies: the top of its pole, at that level. It streams to the east. */
    public static List<Vec3> flags(int level) {
        return switch (level) {
            case 1 -> List.of(point(-10.5, 4.6, -12.5));
            case 3 -> List.of(point(-10.5, 15.9, -10.5));
            default -> List.of();
        };
    }

    /** The ends of the strings that pennants hang from, two by two, at the height of the chain. */
    public static List<Vec3> strings(int level) {
        return switch (level) {
            case 2 -> List.of(point(-11, 4.45, -13.5), point(-3, 4.45, -13.5));
            // Down the east side of the mat, and two more along the back of the tower.
            case 3 -> List.of(point(-2.5, 4.45, -13), point(-2.5, 4.45, -8), point(-12.06, 9, -13.5), point(-12.06, 9, -7.5),
                    point(-12.06, 12, -13.5), point(-12.06, 12, -7.5));
            default -> List.of();
        };
    }

    /** From the meadow's middle block: x east, y over the ground, z south. */
    private static Vec3 point(double x, double y, double z) {
        return new Vec3(CX + x, F + y, CZ + z);
    }

    private static List<AABB> outline() {
        List<AABB> out = new ArrayList<>();
        out.add(box(-10, 0.5, -13, -4, 1, -12));
        out.add(box(-10, 0.5, -9, -4, 1, -8));
        out.add(box(-10, 0.5, -12, -9, 1, -9));
        out.add(box(-5, 0.5, -12, -4, 1, -9));
        out.add(box(-9, 0.9, -12, -5, 1, -9));
        out.add(box(-8, 0, -8, -6, 0.5, -7));
        for (int x : new int[] {-10, -5}) for (int z : new int[] {-13, -9}) out.add(box(x, 0, z, x + 1, 0.5, z + 1));
        out.add(box(-10.6, 0, -12.6, -10.4, 4.6, -12.4));
        return List.copyOf(out);
    }

    private static AABB box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return new AABB(CX + x0, F + y0, CZ + z0, CX + x1, F + y1, CZ + z1);
    }

    public static void paint(Sculpt s, RanchSites.Spot spot, int level) {
        switch (level) {
            case 1 -> one(s);
            case 2 -> three(s);
            case 3 -> tower(s);
            default -> {}
        }
    }

    // ---- Small hands -------------------------------------------------------------------------

    private static final BlockState RIM = slab(Blocks.SMOOTH_QUARTZ_SLAB, true), LEG = Blocks.SMOOTH_QUARTZ.defaultBlockState();

    private static void put(Sculpt s, int x, int y, int z, BlockState state) {
        s.set(CX + x, y, CZ + z, state);
    }

    private static void put(Sculpt s, int x, int y, int z, Block block) {
        s.set(CX + x, y, CZ + z, block);
    }

    private static void fill(Sculpt s, int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        s.box(CX + x0, y0, CZ + z0, CX + x1, y1, CZ + z1, block);
    }

    private static void clear(Sculpt s, int x0, int z0, int x1, int z1) {
        s.clear(CX + x0, F, CZ + z0, CX + x1, F + 15, CZ + z1);
    }

    /** A mat: what one lands on, its top a block over the ground, and trodden earth in its shade. */
    private static void mat(Sculpt s, int x0, int z0, int x1, int z1) {
        fill(s, x0, F, z0, x1, F, z1, Blocks.BARRIER);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            double k = s.roll(CX + x, G, CZ + z, 1501);
            put(s, x, G, z, k < 0.45 ? Blocks.COARSE_DIRT : k < 0.75 ? Blocks.PACKED_MUD : Blocks.ROOTED_DIRT);
        }
    }

    /**
     * One run of rim between the posts at {@code from} and {@code to}, which are not painted here: white corbels lean on the posts, and
     * {@code middle} lies between.
     *
     * @param alongX the run lies along x, at {@code other} in z
     */
    private static void run(Sculpt s, boolean alongX, int other, int from, int to, BlockState middle) {
        for (int i = from + 1; i < to; i++) {
            BlockState state = i == from + 1 ? corbel(alongX ? Direction.WEST : Direction.NORTH) : i == to - 1 ? corbel(alongX ? Direction.EAST : Direction.SOUTH) : middle;
            put(s, alongX ? i : other, F, alongX ? other : i, state);
        }
    }

    private static BlockState corbel(Direction post) {
        return stairs(Blocks.SMOOTH_QUARTZ_STAIRS, post, true);
    }

    /** Red steps up to the rim from the south. */
    private static void steps(Sculpt s, int x0, int x1, int z) {
        for (int x = x0; x <= x1; x++) put(s, x, F, z, stairs(Blocks.MANGROVE_STAIRS, Direction.NORTH, false));
    }

    /** A flower in a pot on a barrel. */
    private static void pot(Sculpt s, int x, int z, Block flower) {
        put(s, x, F, z, facing(Blocks.BARREL, Direction.UP));
        put(s, x, F + 1, z, flower);
    }

    /** A thin post of fence from {@code from} up to {@code to}, with a lantern on it. */
    private static void lampPost(Sculpt s, int x, int z, int from, int to) {
        fill(s, x, from, z, x, to, z, Blocks.SPRUCE_FENCE);
        put(s, x, to + 1, z, Blocks.LANTERN);
    }

    /** A copper foot at a corner of a frame, its flat top level with the rim. {@code in} is the way along x into the frame. */
    private static void corner(Sculpt s, int x, int z, Direction in) {
        put(s, x, F, z, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, in, true));
    }

    private static void barrel(Sculpt s, int x, int z) {
        put(s, x, F, z, facing(Blocks.BARREL, Direction.UP));
        put(s, x, F + 1, z, Blocks.LANTERN);
    }

    private static void bale(Sculpt s, int x, int y, int z, Direction.Axis axis) {
        put(s, x, y, z, Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
    }

    // ---- Level 1: one trampoline -----------------------------------------------------------------

    private static void one(Sculpt s) {
        clear(s, -11, -13, -4, -8);
        mat(s, -9, -12, -6, -10);
        for (int z : new int[] {-13, -9}) {
            corner(s, -10, z, Direction.EAST);
            corner(s, -5, z, Direction.WEST);
        }
        run(s, true, -13, -10, -8, RIM);
        run(s, true, -13, -8, -5, RIM);
        put(s, -8, F, -13, LEG);
        run(s, true, -9, -10, -5, RIM);
        for (int x : new int[] {-10, -5}) {
            put(s, x, F, -11, LEG);
            run(s, false, x, -13, -11, RIM);
            run(s, false, x, -11, -9, RIM);
        }
        steps(s, -8, -7, -8);
        // The flag's pole.
        fill(s, -11, F, -13, -11, F + 3, -13, Blocks.SPRUCE_FENCE);
        put(s, -11, F + 4, -13, Blocks.LIGHTNING_ROD);
        bale(s, -11, F, -11, Direction.Axis.Z);
        put(s, -11, F, -10, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
        barrel(s, -4, -12);
        pot(s, -4, -11, Blocks.POTTED_ORANGE_TULIP);
        bale(s, -4, F, -10, Direction.Axis.X);
    }

    // ---- Level 2: three in a row -----------------------------------------------------------------

    private static void three(Sculpt s) {
        clear(s, -12, -14, -3, -8);
        for (int x0 : new int[] {-11, -8, -5}) {
            mat(s, x0, -12, x0 + 1, -10);
            for (int z : new int[] {-13, -9}) run(s, true, z, x0 - 1, x0 + 2, RIM);
            steps(s, x0, x0 + 1, -8);
        }
        for (int x : new int[] {-12, -9, -6, -3}) {
            boolean end = x == -12 || x == -3;
            // Copper bars between the mats, white down the ends.
            run(s, false, x, -13, -9, end ? RIM : slab(Blocks.WAXED_CUT_COPPER_SLAB, true));
            put(s, x, F, -11, LEG);
            for (int z : new int[] {-13, -9}) corner(s, x, z, x == -3 || x == -9 ? Direction.WEST : Direction.EAST);
            if (!end) put(s, x, F + 1, -13, Blocks.LANTERN);
        }
        back(s);
    }

    /** The low fence behind, between two posts that carry the string of pennants and lanterns, with flower boxes along it. */
    private static void back(Sculpt s) {
        for (int x = -11; x <= -4; x++) put(s, x, F, -14, Blocks.SPRUCE_FENCE);
        Block[] flowers = {Blocks.POTTED_ORANGE_TULIP, Blocks.POTTED_OXEYE_DAISY, Blocks.POTTED_CORNFLOWER};
        int n = 0;
        for (int x : new int[] {-11, -4}) pot(s, x, -14, flowers[n++ % 3]);
        BlockState chain = Blocks.CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = -11; x <= -4; x++) put(s, x, F + 4, -14, chain);
        for (int x : new int[] {-10, -5}) put(s, x, F + 3, -14, Lodge.HANGING);
        for (int x : new int[] {-12, -3}) {
            put(s, x, F, -14, Blocks.STRIPPED_SPRUCE_LOG);
            lampPost(s, x, -14, F + 1, F + 4);
        }
        sunrise(s);
    }

    /** A painted board on the back wall: an orange sun coming up into the dark blue, under a white moulding. */
    private static void sunrise(Sculpt s) {
        for (int x = -10; x <= -5; x++) {
            put(s, x, F, -14, Blocks.MANGROVE_PLANKS);
            put(s, x, F + 1, -14, x >= -9 && x <= -6 ? Blocks.ACACIA_PLANKS : Blocks.BLUE_WOOL);
            put(s, x, F + 2, -14, Blocks.BLUE_WOOL);
            put(s, x, F + 3, -14, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        }
        // Two stairs back to back round it off.
        put(s, -8, F + 2, -14, stairs(Blocks.ACACIA_STAIRS, Direction.EAST, false));
        put(s, -7, F + 2, -14, stairs(Blocks.ACACIA_STAIRS, Direction.WEST, false));
    }

    // ---- Level 3: the springboard tower ------------------------------------------------------------

    private static void tower(Sculpt s) {
        clear(s, -12, -14, -3, -8);
        bigMat(s);
        padding(s);
        legs(s);
        deck(s, LOW, -10);
        deck(s, HIGH, -12);
        board(s);
        ladder(s);
        roof(s);
        foot(s);
    }

    private static void bigMat(Sculpt s) {
        mat(s, -8, -13, -4, -9);
        for (int x : new int[] {-9, -3}) {
            put(s, x, F, -11, LEG);
            run(s, false, x, -14, -11, RIM);
            run(s, false, x, -11, -8, RIM);
        }
        for (int z : new int[] {-14, -8}) {
            put(s, -6, F, z, LEG);
            run(s, true, z, -9, -6, RIM);
            run(s, true, z, -6, -3, RIM);
        }
        for (int z : new int[] {-14, -8}) {
            corner(s, -9, z, Direction.EAST);
            corner(s, -3, z, Direction.WEST);
        }
        steps(s, -7, -5, -8);
    }

    /** The padding on the rim, in orange and white, and the poles of the string down the east side. */
    private static void padding(Sculpt s) {
        for (int x = -9; x <= -3; x++) for (int z = -14; z <= -8; z++) {
            boolean rim = x == -9 || x == -3 || z == -14 || z == -8;
            if (rim && !(z == -8 && x >= -7 && x <= -5)) put(s, x, F + 1, z, Math.floorMod(x + z, 2) == 0 ? Blocks.ORANGE_CARPET : Blocks.WHITE_CARPET);
        }
        for (int z : new int[] {-14, -8}) lampPost(s, -3, z, F + 1, F + 4);
        BlockState chain = Blocks.CHAIN.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        for (int z = -13; z <= -9; z++) put(s, -3, F + 4, z, chain);
        for (int z : new int[] {-12, -10}) put(s, -3, F + 3, z, Lodge.HANGING);
    }

    /** Four posts on stone feet, braced as the barn's timbers are. */
    private static void legs(Sculpt s) {
        for (int x : new int[] {-12, -10}) for (int z : new int[] {-14, -8}) {
            put(s, x, F, z, Blocks.STONE_BRICKS);
            // Stout at the back, and in front slender above the first floor, so the ladder is seen.
            int stout = z == -14 ? HIGH : LOW;
            fill(s, x, F + 1, z, x, stout, z, Blocks.STRIPPED_SPRUCE_LOG);
            fill(s, x, stout + 1, z, x, F + 12, z, Blocks.SPRUCE_FENCE);
        }
        // Red braces crosswise on the west side, up to the first floor.
        for (int k = 0; k < 4; k++) {
            put(s, -12, F + k, -13 + k, stairs(Blocks.MANGROVE_STAIRS, Direction.SOUTH, false));
            put(s, -12, F + k, -9 - k, stairs(Blocks.MANGROVE_STAIRS, Direction.NORTH, false));
        }
        put(s, -11, LOW - 1, -14, slab(Blocks.SPRUCE_SLAB, true));
        for (int y : new int[] {LOW - 1, HIGH - 1}) for (int x : new int[] {-12, -10}) {
            if (x == -12 && y == LOW - 1) continue;
            put(s, x, y, -13, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, true));
            put(s, x, y, -9, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, true));
        }
    }

    /** A platform with a rail all round, open for the ladder and where its springboard goes off to the east. */
    private static void deck(Sculpt s, int floor, int board) {
        for (int x = -12; x <= -10; x++) for (int z = -14; z <= -9; z++) {
            if (x != -11 && z == -14) continue;
            // Red boards between beams, with a white one along the back as on the barn.
            put(s, x, floor, z, z == -14 ? Blocks.SMOOTH_QUARTZ : x == -11 ? Blocks.MANGROVE_PLANKS : Blocks.STRIPPED_SPRUCE_WOOD);
        }
        for (int z = -13; z <= -9; z++) {
            put(s, -12, floor + 1, z, Blocks.SPRUCE_FENCE);
            if (z != board) put(s, -10, floor + 1, z, Blocks.SPRUCE_FENCE);
        }
        put(s, -11, floor + 1, -14, Blocks.SPRUCE_FENCE);
        // The springboard is a model, its walking side level with this floor, over a bracket.
        for (int x = -9; x <= -8; x++) put(s, x, floor, board, Blocks.BARRIER);
        put(s, -9, floor - 1, board, stairs(Blocks.SPRUCE_STAIRS, Direction.WEST, true));
    }

    /** A painted board over the lower rail on the west side: red with a white cross, as the barn's doors. */
    private static void board(Sculpt s) {
        for (int k = 0; k <= 2; k++) for (int n = 0; n <= 4; n++) {
            boolean cross = n == k * 2 || n == 4 - k * 2;
            put(s, -12, LOW + 2 + k, -13 + n, cross ? Blocks.SMOOTH_QUARTZ : Blocks.MANGROVE_PLANKS);
        }
    }

    private static void ladder(Sculpt s) {
        // What it leans on, but where one steps off.
        fill(s, -11, F, -9, -11, LOW - 1, -9, Blocks.STRIPPED_SPRUCE_LOG);
        fill(s, -11, HIGH - 2, -9, -11, HIGH - 1, -9, Blocks.STRIPPED_SPRUCE_LOG);
        BlockState rung = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int y = F; y <= HIGH + 1; y++) put(s, -11, y, -8, rung);
    }

    /** A striped valance, a copper gable with white ends, and the flag's pole on the ridge. */
    private static void roof(Sculpt s) {
        for (int z = -14; z <= -8; z++) {
            boolean end = z == -14 || z == -8;
            for (int x = -12; x <= -10; x++) if (end == (x == -11)) put(s, x, F + 12, z, Math.floorMod(x + z, 2) == 0 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL);
            put(s, -12, F + 13, z, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, Direction.EAST, false));
            put(s, -10, F + 13, z, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, Direction.WEST, false));
            put(s, -11, F + 13, z, end ? Blocks.SMOOTH_QUARTZ : Blocks.SPRUCE_PLANKS);
            put(s, -11, F + 14, z, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        }
        put(s, -11, F + 14, -11, Blocks.SPRUCE_FENCE);
        put(s, -11, F + 15, -11, Blocks.LIGHTNING_ROD);
    }

    /** Lanterns under each floor and the roof, and what lies about at the tower's foot. */
    private static void foot(Sculpt s) {
        put(s, -11, LOW - 1, -11, Lodge.HANGING);
        put(s, -11, HIGH - 1, -12, Lodge.HANGING);
        put(s, -11, F + 12, -11, Lodge.HANGING);
        bale(s, -11, F, -13, Direction.Axis.X);
        bale(s, -11, F, -12, Direction.Axis.Z);
        bale(s, -11, F + 1, -13, Direction.Axis.Z);
        barrel(s, -10, -11);
    }
}
