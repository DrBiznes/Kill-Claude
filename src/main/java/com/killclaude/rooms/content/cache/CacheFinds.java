package com.killclaude.rooms.content.cache;

import com.killclaude.combat.Move;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.CachePalette;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;

/** The Cache's six secrets, two for each move (docs/ROOMS_AND_PUZZLES.md §2d). {@code cacheSecretsTakeAMove} measures them to the block. */
final class CacheFinds {
    private CacheFinds() {}

    private static final int MAST_X = 30, MAST_Z = 127, CARGO_X = 64, CARGO_Z = -62, LOFT = 58, ROCK_X = -36, ROCK_Z = -37, HATCH_X = 62, HATCH_Z = -102;

    /** Ground these need level: x, z, radius. */
    static final List<int[]> KEPT = List.of(new int[] {MAST_X, MAST_Z, 5}, new int[] {-121, -16, 7}, new int[] {67, 105, 7});

    static void build(Site site, Sculpt s, boolean openRoof) {
        crowsNest(site, s);
        cargo(site, s, openRoof);
        shaft(site, s, "shaft_west", -127, -17, Direction.WEST);
        shaft(site, s, "shaft_shore", 66, 111, Direction.SOUTH);
        lagoonRock(site, s);
        lid(site, s, "lid_grotto", HATCH_X, HATCH_Z, Cache.GROTTO, 6);
        site.camera("crows_nest", 4, 62, 127, 30, 58, 127).camera("cargo", 82, 82, -80, 64, 78, -62).camera("shaft_west", -112, 52, -10, -128, 53, -16).camera("lagoon_rock", -52, 52, -52, -36, 43, -37);
    }

    /** The top of a mast that sticks out of the sand, as high as the ledge you arrive on: the first thing you see and can't have. */
    private static void crowsNest(Site site, Sculpt s) {
        int top = Cache.ENTRY;
        s.box(MAST_X, Cache.SAND - 2, MAST_Z, MAST_X, top + 7, MAST_Z, Blocks.DARK_OAK_LOG);
        s.box(MAST_X, top - 5, MAST_Z - 6, MAST_X, top - 5, MAST_Z + 6, Blocks.STRIPPED_DARK_OAK_WOOD);
        for (int dz = -5; dz <= 5; dz++) for (int down = 6; down <= 9 + (dz & 3); down++) if (dz != 0 && s.roll(MAST_X, down, dz, 71) < 0.8) s.set(MAST_X, top - down, MAST_Z + dz, Blocks.WHITE_WOOL);
        s.fill(Sdf.cylinder(MAST_X + 0.5, MAST_Z + 0.5, 3.1, top, top), CachePalette.PLANK);
        s.set(MAST_X, top, MAST_Z, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.clear(MAST_X, top + 1, MAST_Z, MAST_X, top + 7, MAST_Z);
        for (int side = -1; side <= 1; side += 2) s.set(MAST_X, top + 1, MAST_Z + side * 3, Blocks.LANTERN);
        site.secret("crows_nest", MAST_X, top + 1, MAST_Z, Direction.WEST, Move.LEAP);
    }

    /** Cargo nobody fetched, on a chain beside the high shelf. */
    private static void cargo(Site site, Sculpt s, boolean openRoof) {
        int top = Cache.SHELF;
        s.fill(Sdf.box(CARGO_X - 2, top, CARGO_Z - 2, CARGO_X + 2, top, CARGO_Z + 2), Mix.of(Blocks.SPRUCE_PLANKS));
        s.box(CARGO_X - 2, top - 1, CARGO_Z, CARGO_X + 2, top - 1, CARGO_Z, Blocks.DARK_OAK_LOG);
        for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) {
            s.box(CARGO_X + dx, top + 1, CARGO_Z + dz, CARGO_X + dx, top + 5, CARGO_Z + dz, Blocks.CHAIN);
            s.set(CARGO_X + dx, top + 6, CARGO_Z + dz, Blocks.DARK_OAK_LOG);
        }
        s.box(CARGO_X - 2, top + 6, CARGO_Z - 2, CARGO_X + 2, top + 6, CARGO_Z + 2, Blocks.DARK_OAK_PLANKS);
        s.set(CARGO_X, top + 5, CARGO_Z, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        CacheMassing.heavyChain(s, CARGO_X, top + 7, CARGO_Z, openRoof ? Cache.OPEN_ROOF_Y : Cache.ceilingY(CARGO_X, CARGO_Z) + 1);
        site.secret("cargo", CARGO_X, top + 1, CARGO_Z, Direction.EAST, Move.LEAP);
    }

    /** A crack two wide in the cavern's wall, up to a room with a barred window. {@code (x, z)} is its left foot at the face of the rock, {@code in} the way it goes. */
    private static void shaft(Site site, Sculpt s, String id, int x, int z, Direction in) {
        Direction over = in == Direction.WEST ? Direction.SOUTH : Direction.EAST;
        int feet = Cache.SAND + 1;
        Box at = (d0, w0, y0, d1, w1, y1, mix) -> s.box(x + in.getStepX() * d0 + over.getStepX() * w0, y0, z + in.getStepZ() * d0 + over.getStepZ() * w0,
                x + in.getStepX() * d1 + over.getStepX() * w1, y1, z + in.getStepZ() * d1 + over.getStepZ() * w1, mix);
        Mix air = Mix.of(Sculpt.AIR);
        // A buttress: its face is flat where the crack is, its sides and its top lean back into the wall.
        int[] back = {0, 0, 0, 1, 2, 4, 6};
        for (int side = 0; side < back.length; side++) for (int y = feet - 2; y <= LOFT + 14; y++) {
            int d = back[side] + (side > 1 ? (y / 5 + side) % 2 : 0) + Math.max(0, y - LOFT - 4);
            if (d > 9) continue;
            at.fill(d, -side, y, 9, -side, y, CachePalette.ROCK);
            at.fill(d, side + 1, y, 9, side + 1, y, CachePalette.ROCK);
        }
        at.fill(-7, 0, feet - 1, 6, 1, feet - 1, CachePalette.PATH);
        at.fill(-7, 0, feet, 6, 1, feet + 2, air);
        at.fill(5, 0, feet, 6, 1, LOFT + 4, air);
        // The room at the top, and its window.
        at.fill(1, -1, LOFT + 1, 6, 2, LOFT + 3, air);
        at.fill(0, 0, LOFT + 1, 0, 1, LOFT + 2, Mix.of(Blocks.IRON_BARS));
        at.fill(2, -1, LOFT + 1, 2, -1, LOFT + 1, Mix.of(Blocks.LANTERN));
        at.fill(4, 0, feet - 1, 4, 0, feet - 1, Mix.of(Blocks.OCHRE_FROGLIGHT));
        BlockPos chest = new BlockPos(x, LOFT + 1, z).relative(in, 4).relative(over, 1);
        site.secret(id, chest.getX(), chest.getY(), chest.getZ(), in.getOpposite(), Move.WALL_KICK);
    }

    @FunctionalInterface
    private interface Box {
        /** From d0 to d1 into the rock, from w0 to w1 across. */
        void fill(int d0, int w0, int y0, int d1, int w1, int y1, Mix mix);
    }

    /** A rock in the lagoon that no tide covers, and what is under it. */
    private static void lagoonRock(Site site, Sculpt s) {
        s.fill(Sdf.lathe(ROCK_X + 0.5, ROCK_Z + 0.5, 5, Cache.LAGOON_FLOOR - 1, Cache.SAND, h -> 4.3 - Math.max(0, h - Cache.LAGOON_FLOOR) * 0.08), CachePalette.ROCK);
        lid(site, s, "lid_lagoon", ROCK_X, ROCK_Z, Cache.SAND, 13);
    }

    /** A cracked lid with a cellar {@code deep} under it, and a ladder out. */
    private static void lid(Site site, Sculpt s, String id, int x, int z, int ground, int deep) {
        int floor = ground - deep;
        s.box(x - 3, floor - 1, z - 3, x + 3, floor + 5, z + 6, CachePalette.ROCK);
        s.box(x - 2, floor, z - 1, x + 2, floor, z + 5, Blocks.SMOOTH_SANDSTONE);
        s.clear(x - 2, floor + 1, z - 1, x + 2, floor + 4, z + 5);
        s.box(x - 2, floor + 5, z - 2, x + 2, ground - 1, z + 2, CachePalette.ROCK);
        s.clear(x - 1, floor + 5, z - 1, x + 1, ground, z + 1);
        for (int y = floor + 1; y < ground; y++) {
            s.set(x, y, z - 2, CachePalette.ROCK);
            s.set(x, y, z - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        }
        s.box(x - 2, ground, z - 2, x + 2, ground, z + 2, Blocks.STONE_BRICKS);
        s.box(x - 1, ground, z - 1, x + 1, ground, z + 1, Blocks.CRACKED_STONE_BRICKS);
        s.set(x, ground, z, Blocks.WAXED_COPPER_GRATE);
        s.clear(x - 2, ground + 1, z - 2, x + 2, ground + 3, z + 2);
        site.lid(id, x - 1, ground, z - 1, x + 1, ground, z + 1);
        for (int side = -2; side <= 2; side += 4) s.set(x + side, floor + 1, z + 5, Blocks.LANTERN);
        site.route(x, floor + 1, z, x, ground + 1, z - 2);
        site.secret(id, x, floor + 1, z + 3, Direction.NORTH, Move.SLAM);
    }
}
