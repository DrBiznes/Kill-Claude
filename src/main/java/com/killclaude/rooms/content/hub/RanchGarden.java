package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.ranch.food.Ingredient;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Garden;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PinkPetalsBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What can be harvested at the ranch: the field, the orchard, the pond and the flower bed. The blocks here are the beds as nobody's garden has
 * them, with everything still young. What is ripe is each player's own, so their own game draws it at the {@link #patches}. All positions are
 * level coordinates.
 */
public final class RanchGarden {
    private RanchGarden() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, G = RanchLand.G, F = G + 1;
    /** Whoever is this near a bed is at the ranch. */
    private static final double NEAR = 6;

    /** The field inside its fence: wheat north of the boards, carrots south of them. */
    private static final int FIELD_X0 = CX + 21, FIELD_X1 = CX + 30, FIELD_Z0 = CZ + 15, FIELD_Z1 = CZ + 25, BOARDS = CZ + 20;
    /** Each tree of the orchard: where its trunk stands, and how much higher than the meadow. The first is nearest the way. */
    private static final int[][] TREES = {{-1, 28, 1}, {-1, 34, 0}, {-8, 28, 2}, {-8, 34, 0}, {-15, 28, 0}, {-15, 34, -2}};
    /** Where apples hang, from the trunk, this high over the ground at its foot. */
    private static final int[][] HANG = {{2, 0}, {1, 1}, {0, -2}, {-1, 1}, {2, -1}, {0, 2}, {-2, -1}};
    private static final int HANGS = 3;
    /** Where the fish of each patch circle, west to east and out from the end of the dock. */
    private static final int[][] SHOALS = {{10, 38}, {12, 40}, {8, 39}, {13, 37}, {10, 41}, {14, 39}};
    /** The cells of the flower bed that each patch is, the first at its front. */
    private static final int[][][] BLOOMS = {{{6, 25}, {5, 24}}, {{6, 23}, {5, 23}}, {{3, 24}, {4, 25}}, {{3, 23}, {2, 24}}, {{6, 24}, {5, 25}}, {{2, 25}, {4, 23}}};

    private static final List<List<BlockPos>> WHEAT = rows(FIELD_Z0 + 3, FIELD_Z0 + 1), CARROT = rows(BOARDS + 1, BOARDS + 4), APPLE = hanging(), FISH = shoals(), FLOWERS = blooms();

    /** Where a click picks it: any block in here. For the fish it is the end of the dock, from where one casts. */
    public static AABB bed(Ingredient what) {
        return switch (what) {
            case WHEAT -> new AABB(FIELD_X0, G, FIELD_Z0, FIELD_X1 + 1, F + 1, BOARDS);
            case CARROT -> new AABB(FIELD_X0, G, BOARDS + 1, FIELD_X1 + 1, F + 1, FIELD_Z1 + 1);
            case APPLE -> new AABB(CX - 18, G - 2, CZ + 26, CX + 2, F + 9, CZ + 38);
            case FISH -> new AABB(CX + 8, G, CZ + 32, CX + 13, F + 1, CZ + 36);
            case DYE_FLOWER -> AABB.of(RanchSites.FLOWER_BED.box());
            default -> throw new IllegalArgumentException(what + " grows nowhere at the ranch");
        };
    }

    /** Where the rod stands in the corner of the dock, its front to the water. */
    public static final Vec3 ROD = new Vec3(CX + 9.5, F, CZ + 35.5);

    /** Over which the hologram floats. */
    public static Vec3 panel(Ingredient what) {
        return switch (what) {
            case WHEAT -> new Vec3(FIELD_X0 + 2.5, F + 1.3, FIELD_Z0 + 2.5);
            case CARROT -> new Vec3(FIELD_X0 + 2.5, F + 1.3, BOARDS + 3.5);
            case APPLE -> new Vec3(CX + 1.5, F + 1.6, CZ + 31);
            case FISH -> new Vec3(CX + 10.5, F + 1, CZ + 38.5);
            case DYE_FLOWER -> new Vec3(CX + 4.5, F + 1.2, CZ + 24.5);
            default -> throw new IllegalArgumentException(what + " grows nowhere at the ranch");
        };
    }

    /** The water one casts into from the dock. */
    public static AABB water() {
        return new AABB(CX + 2, G - 4, CZ + 27, CX + 23, G + 1, CZ + 47);
    }

    /**
     * Where the ripe ones stand: a patch for each that is ripe, up to all of them. Crops and flowers stand in these blocks, apples hang in
     * them, and for the fish they are the water they swim in.
     */
    public static List<List<BlockPos>> patches(Ingredient what) {
        return switch (what) {
            case WHEAT -> WHEAT;
            case CARROT -> CARROT;
            case APPLE -> APPLE;
            case FISH -> FISH;
            case DYE_FLOWER -> FLOWERS;
            default -> List.of();
        };
    }

    /** Six patches of four in a bed of the field: three along, in two strips of two rows, taken so that few look spread out. */
    private static List<List<BlockPos>> rows(int near, int far) {
        List<List<BlockPos>> out = new ArrayList<>();
        for (int[] p : new int[][] {{0, 0}, {1, 1}, {2, 0}, {0, 1}, {1, 0}, {2, 1}}) {
            int x = FIELD_X0 + 1 + p[0] * 3, z = p[1] == 0 ? near : far;
            out.add(List.of(new BlockPos(x, F, z), new BlockPos(x + 1, F, z), new BlockPos(x, F, z + 1), new BlockPos(x + 1, F, z + 1)));
        }
        return List.copyOf(out);
    }

    private static List<List<BlockPos>> hanging() {
        return Arrays.stream(TREES).map(tree -> Arrays.stream(HANG).map(p -> new BlockPos(CX + tree[0] + p[0], G + tree[2] + HANGS, CZ + tree[1] + p[1])).toList()).toList();
    }

    private static List<List<BlockPos>> shoals() {
        return Arrays.stream(SHOALS).map(p -> List.of(new BlockPos(CX + p[0], G - 1, CZ + p[1]))).toList();
    }

    private static List<List<BlockPos>> blooms() {
        return Arrays.stream(BLOOMS).map(patch -> Arrays.stream(patch).map(p -> new BlockPos(CX + p[0], F, CZ + p[1])).toList()).toList();
    }

    /** Whether somebody there is in the garden, seen from above. */
    static boolean on(double x, double z) {
        for (Ingredient one : Ingredient.grown()) {
            AABB bed = bed(one);
            if (x > bed.minX - NEAR && x < bed.maxX + NEAR && z > bed.minZ - NEAR && z < bed.maxZ + NEAR) return true;
        }
        return false;
    }

    static void build(Sculpt s) {
        field(s);
        orchard(s);
        pond(s);
        flowerBed(s);
    }

    // ---- The field -------------------------------------------------------------------------------

    private static void field(Sculpt s) {
        // No square: the corners are round.
        double mx = (FIELD_X0 + FIELD_X1) / 2.0, mz = (FIELD_Z0 + FIELD_Z1) / 2.0;
        BiPredicate<Integer, Integer> sown = (x, z) -> x >= FIELD_X0 && x <= FIELD_X1 && z >= FIELD_Z0 && z <= FIELD_Z1
                && Math.pow(Math.abs(x - mx) / 5, 4) + Math.pow(Math.abs(z - mz) / 5.6, 4) <= 1.1;
        BlockState soil = Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7);
        // Level ground, cut into the foot of the windmill's rise, with a fence round what is sown.
        for (int x = FIELD_X0 - 1; x <= FIELD_X1 + 1; x++) for (int z = FIELD_Z0 - 1; z <= FIELD_Z1 + 1; z++) {
            boolean beside = false;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) beside |= sown.test(x + dx, z + dz);
            if (!beside) continue;
            s.clear(x, F, z, x, F + 4, z);
            if (sown.test(x, z)) {
                s.set(x, G, z, soil);
                if (z < BOARDS) s.set(x, F, z, young(Blocks.WHEAT, BlockStateProperties.AGE_7, 1 + (int) (s.roll(x, G, z, 1430) * 2.4)));
                else if (z > BOARDS) s.set(x, F, z, young(Blocks.CARROTS, BlockStateProperties.AGE_7, (int) (s.roll(x, G, z, 1431) * 3.4)));
            } else {
                s.set(x, G, z, Blocks.COARSE_DIRT);
                s.set(x, F, z, Blocks.SPRUCE_FENCE);
            }
        }
        // Boards between the two, over the channel that waters them both, and the way in from the west.
        BlockState board = slab(Blocks.SPRUCE_SLAB, true).setValue(BlockStateProperties.WATERLOGGED, true);
        for (int x = FIELD_X0; x <= FIELD_X1; x++) {
            s.set(x, G - 1, BOARDS, Blocks.DIRT);
            s.set(x, G, BOARDS, board);
            s.clear(x, F, BOARDS, x, F + 3, BOARDS);
        }
        // Both ends of the channel are shut.
        for (int x : new int[] {FIELD_X0 - 1, FIELD_X1 + 1}) s.set(x, G, BOARDS, Blocks.COARSE_DIRT);
        s.clear(FIELD_X0 - 1, F, BOARDS, FIELD_X0 - 1, F + 1, BOARDS);
        // Somebody to keep the birds off, at the far end of the boards.
        int x = FIELD_X1 + 1;
        s.box(x, F, BOARDS, x, F + 1, BOARDS, Blocks.SPRUCE_FENCE);
        s.set(x, F + 2, BOARDS, Blocks.HAY_BLOCK);
        for (int side : new int[] {-1, 1}) s.set(x, F + 2, BOARDS + side, Blocks.SPRUCE_FENCE);
        s.set(x, F + 3, BOARDS, facing(Blocks.CARVED_PUMPKIN, Direction.WEST));
        s.set(x, F + 4, BOARDS, slab(Blocks.SPRUCE_SLAB, false));
        cart(s, FIELD_X0 - 2, BOARDS + 3);
        // Sacks by the gate.
        s.set(FIELD_X0 - 2, F, BOARDS - 3, Blocks.HAY_BLOCK);
        s.set(FIELD_X0 - 2, F, BOARDS - 4, Blocks.BROWN_MUSHROOM_BLOCK);
        s.set(FIELD_X0 - 2, F + 1, BOARDS - 4, Blocks.BROWN_MUSHROOM_BLOCK);
    }

    private static BlockState young(Block crop, net.minecraft.world.level.block.state.properties.IntegerProperty age, int at) {
        return crop.defaultBlockState().setValue(age, at);
    }

    /** A hand cart full of what was weeded, its shafts to the north. */
    private static void cart(Sculpt s, int x, int z) {
        s.set(x, F, z, Blocks.COMPOSTER.defaultBlockState().setValue(BlockStateProperties.LEVEL_COMPOSTER, 6));
        for (Direction side : new Direction[] {Direction.EAST, Direction.WEST}) {
            s.set(x + side.getStepX(), F, z, facing(Blocks.SPRUCE_TRAPDOOR, side).setValue(TrapDoorBlock.OPEN, true));
        }
        s.set(x, F, z - 1, Blocks.SPRUCE_FENCE);
        s.set(x, F, z + 1, Blocks.HAY_BLOCK);
    }

    // ---- The orchard -----------------------------------------------------------------------------

    private static void orchard(Sculpt s) {
        BlockState bloom = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        BlockState cherry = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int i = 0; i < TREES.length; i++) {
            int x = CX + TREES[i][0], z = CZ + TREES[i][1], y = G + TREES[i][2];
            crown(s, x, y, z, i % 3 == 1 ? cherry : bloom);
            s.box(x, y + 1, z, x, y + 4, z, Blocks.OAK_LOG);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                if (s.roll(x + dx, y, z + dz, 1450) > 0.22) continue;
                int at = RanchGrounds.ground(s, x + dx, z + dz);
                if (at != Integer.MIN_VALUE && s.v.isAir(x + dx, at + 1, z + dz)) s.set(x + dx, at + 1, z + dz, petals(s, x + dx, z + dz));
            }
        }
        // A ladder up the first, and baskets under it.
        int x = CX + TREES[0][0], z = CZ + TREES[0][1], y = G + TREES[0][2];
        for (int up = 1; up <= HANGS; up++) s.set(x + 1, y + up, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
        basket(s, CX, CZ + 30);
        basket(s, CX, CZ + 31);
        basket(s, CX + TREES[1][0] - 2, CZ + TREES[1][1] + 1);
        // A cart of what was picked.
        int at = RanchGrounds.ground(s, CX - 4, CZ + 25);
        if (at == Integer.MIN_VALUE) return;
        s.set(CX - 4, at + 1, CZ + 25, Blocks.COMPOSTER);
        s.set(CX - 3, at + 1, CZ + 25, Blocks.HAY_BLOCK);
        s.set(CX - 3, at + 2, CZ + 25, Blocks.LANTERN);
    }

    /** A round crown, flat underneath so that apples show under it. */
    private static void crown(Sculpt s, int x, int y, int z, BlockState leaf) {
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            double d = Math.hypot(dx, dz) + (s.roll(x + dx, y, z + dz, 1451) - 0.5) * 0.5;
            if (d <= 2.9) leaves(s, x + dx, y + HANGS + 1, z + dz, leaf);
            if (d <= 2.4) leaves(s, x + dx, y + HANGS + 2, z + dz, leaf);
            if (d <= 1.4) leaves(s, x + dx, y + HANGS + 3, z + dz, leaf);
            // A fringe, only further out than any apple.
            if (d > 2.4 && d <= 3 && s.roll(x + dx, y, z + dz, 1452) < 0.3) leaves(s, x + dx, y + HANGS, z + dz, leaf);
        }
    }

    private static void leaves(Sculpt s, int x, int y, int z, BlockState leaf) {
        if (s.v.isAir(x, y, z)) s.set(x, y, z, leaf);
    }

    private static BlockState petals(Sculpt s, int x, int z) {
        return Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 1 + (int) (s.roll(x, G, z, 1453) * 3))
                .setValue(PinkPetalsBlock.FACING, Direction.from2DDataValue((int) (s.roll(x, G, z, 1454) * 4)));
    }

    private static void basket(Sculpt s, int x, int z) {
        int y = RanchGrounds.ground(s, x, z);
        if (y != Integer.MIN_VALUE) s.set(x, y + 1, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP).setValue(BarrelBlock.OPEN, true));
    }

    // ---- The pond --------------------------------------------------------------------------------

    private static void pond(Sculpt s) {
        // A dock out over the water from the meadow's side, wider at its end.
        for (int z = CZ + 27; z <= CZ + 35; z++) for (int x = CX + 8; x <= CX + 12; x++) {
            boolean wide = x == CX + 8 || x == CX + 12;
            if (wide && z < CZ + 34) continue;
            s.set(x, G, z, Blocks.SPRUCE_PLANKS);
            s.clear(x, F, z, x, F + 2, z);
        }
        for (int[] post : new int[][] {{9, 27}, {11, 27}, {9, 31}, {11, 31}, {8, 35}, {12, 35}}) {
            int x = CX + post[0], z = CZ + post[1];
            s.box(x, G - 3, z, x, G - 1, z, Blocks.SPRUCE_LOG);
            s.set(x, F, z, Blocks.SPRUCE_FENCE);
            s.set(x, F + 1, z, Blocks.LANTERN);
        }
        // Somewhere to sit, a bucket and a creel.
        s.set(CX + 8, F, CZ + 34, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
        s.set(CX + 12, F, CZ + 34, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        s.set(CX + 11, F, CZ + 32, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        // The rod in its stand is a model each player's game draws (ranch/food/client/GardenCast): here only what keeps one out of it.
        s.box(CX + 9, F, CZ + 35, CX + 9, F + 1, CZ + 35, Blocks.BARRIER.defaultBlockState());
        // Lily pads and reeds. Nothing floats where one casts from the end of the dock.
        for (int x = CX + 2; x <= CX + 22; x++) for (int z = CZ + 27; z <= CZ + 46; z++) {
            double r = s.roll(x, G, z, 1460);
            boolean cast = x >= CX + 7 && x <= CX + 14 && z >= CZ + 35 && z <= CZ + 43;
            if (!cast && s.v.at(x, G - 1, z).is(Blocks.WATER) && s.v.isAir(x, G, z) && r < 0.11) s.set(x, G, z, Blocks.LILY_PAD);
            int y = RanchGrounds.ground(s, x, z);
            if (y != G || !s.v.isAir(x, F, z) || r > 0.6) continue;
            boolean shore = false;
            for (Direction d : Direction.Plane.HORIZONTAL) shore |= s.v.at(x + d.getStepX(), G - 1, z + d.getStepZ()).is(Blocks.WATER);
            if (!shore) continue;
            if (r < 0.22) Garden.tall(s, x, F, z, Blocks.TALL_GRASS);
            else if (r < 0.34) Garden.tall(s, x, F, z, Blocks.LARGE_FERN);
            else s.set(x, F, z, r < 0.42 ? Blocks.BLUE_ORCHID : r < 0.46 ? Blocks.LILY_OF_THE_VALLEY : Blocks.SHORT_GRASS);
        }
        willow(s, CX + 2, CZ + 38);
        // A rock in the creek, to step out on.
        s.set(CX + 15, G - 2, CZ + 41, Blocks.MOSSY_COBBLESTONE);
    }

    /** A willow: a crown with curtains of leaves hanging from it. */
    private static void willow(Sculpt s, int x, int z) {
        int y = RanchGrounds.ground(s, x, z);
        if (y == Integer.MIN_VALUE) return;
        BlockState leaf = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        Garden.limb(s, Blocks.OAK_LOG, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 2, y + 6, z - 0.5), 0);
        Garden.cushion(s, x + 2, y + 7, z - 0.5, 4.2, 2.2, leaf, leaf, 0, 0.1);
        for (int dx = -4; dx <= 5; dx++) for (int dz = -5; dz <= 4; dz++) {
            double d = Math.hypot(x + dx + 0.5 - (x + 2), z + dz + 0.5 - (z - 0.5));
            if (d < 2.6 || d > 4.4 || s.roll(x + dx, y, z + dz, 1470) > 0.45) continue;
            int long_ = 2 + (int) (s.roll(x + dx, y, z + dz, 1471) * 4);
            for (int k = 0; k < long_; k++) if (s.v.isAir(x + dx, y + 6 - k, z + dz)) s.set(x + dx, y + 6 - k, z + dz, leaf);
        }
    }

    // ---- The flower bed ----------------------------------------------------------------------------

    /** Dark earth full of green shoots, edged with boards towards the way, with a low fence behind it. */
    private static void flowerBed(Sculpt s) {
        var box = RanchSites.FLOWER_BED.box();
        int x0 = box.minX(), x1 = box.maxX(), z0 = box.minZ(), z1 = box.maxZ();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            s.clear(x, F, z, x, F + 2, z);
            if (x == x0) {
                s.set(x, F, z, Blocks.SPRUCE_FENCE);
                if (z == z0 || z == z1) {
                    s.set(x, F + 1, z, Blocks.SPRUCE_FENCE);
                    s.set(x, F + 2, z, Blocks.LANTERN);
                }
            } else if (x == x1 || z == z1) {
                // Flat boards, low enough to see every flower over them.
                s.set(x, F, z, Blocks.SPRUCE_TRAPDOOR);
            } else {
                double r = s.roll(x, G, z, 1466);
                s.set(x, G, z, r < 0.55 ? Blocks.PODZOL : r < 0.8 ? Blocks.ROOTED_DIRT : Blocks.MOSS_BLOCK);
                double p = s.roll(x, G, z, 1467);
                if (p < 0.45) s.set(x, F, z, Blocks.FERN);
                else if (p < 0.75) s.set(x, F, z, petals(s, x, z).setValue(PinkPetalsBlock.AMOUNT, 1));
                else s.set(x, F, z, Blocks.SHORT_GRASS);
            }
        }
    }
}
