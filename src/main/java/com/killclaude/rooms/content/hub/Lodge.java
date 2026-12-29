package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Wilds;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

/**
 * How Claude builds at home now (docs/HUB.md §7): a stone foot, a spruce frame that stands out of the wall, planks
 * between, windows with a sill, and a steep roof. A house is a list of {@link Wing}s; where two meet, the higher roof wins,
 * so porches, gables and cross wings join by themselves.
 */
final class Lodge {
    private Lodge() {}

    static final Mix FOOT = Mix.patches(Blocks.COBBLESTONE, 4, Blocks.STONE_BRICKS, 3, Blocks.MOSSY_COBBLESTONE, 1, Blocks.ANDESITE, 1);
    static final Mix BRICK = Mix.patches(Blocks.STONE_BRICKS, 6, Blocks.CRACKED_STONE_BRICKS, 1, Blocks.STONE_BRICKS, 4, Blocks.MOSSY_STONE_BRICKS, 1);
    static final Mix FILL = Mix.patches(Blocks.OAK_PLANKS, 5, Blocks.STRIPPED_OAK_WOOD, 1, Blocks.OAK_PLANKS, 4);
    static final Mix BOARDS = Mix.of(Blocks.SPRUCE_PLANKS);
    static final BlockState POST = Blocks.SPRUCE_LOG.defaultBlockState();
    static final BlockState HANGING = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);

    /** What a roof is laid with: mostly one stair, now and then the other. */
    record Tiles(Block stair, Block odd, double oddShare, Mix full, Block slab) {}

    static final Tiles COPPER = new Tiles(Blocks.WAXED_CUT_COPPER_STAIRS, Blocks.WAXED_EXPOSED_CUT_COPPER_STAIRS, 0.16, Mix.of(Blocks.WAXED_CUT_COPPER), Blocks.WAXED_CUT_COPPER_SLAB);
    static final Tiles SPRUCE = new Tiles(Blocks.SPRUCE_STAIRS, Blocks.DARK_OAK_STAIRS, 0.12, Mix.of(Blocks.SPRUCE_PLANKS), Blocks.SPRUCE_SLAB);

    /**
     * One box of a house with a gable roof of its own.
     *
     * @param eave   the top course of its side walls
     * @param alongX the ridge runs along x
     * @param open   no walls, only posts at the corners: a porch
     * @param into   how far its roof runs on past its low (negative) or high (positive) end, into the wing behind it
     */
    record Wing(int x0, int z0, int x1, int z1, int eave, boolean alongX, boolean open, int into) {
        boolean inside(int x, int z) {
            return x > x0 && x < x1 && z > z0 && z < z1;
        }

        boolean on(int x, int z) {
            return x >= x0 && x <= x1 && z >= z0 && z <= z1;
        }

        /** The roof's block over this column, or MIN_VALUE. The eave hangs one block out, level with the top of the wall. */
        int roof(int x, int z) {
            int u = alongX ? z : x, v = alongX ? x : z, u0 = (alongX ? z0 : x0) - 1, u1 = (alongX ? z1 : x1) + 1;
            int v0 = (alongX ? x0 : z0) - 1 + Math.min(0, into), v1 = (alongX ? x1 : z1) + 1 + Math.max(0, into);
            return u < u0 || u > u1 || v < v0 || v > v1 ? Integer.MIN_VALUE : eave + Math.min(u - u0, u1 - u);
        }

        /** Which way is up on that roof, or null on the ridge. */
        @Nullable Direction up(int x, int z) {
            int u = alongX ? z : x, sum = alongX ? z0 + z1 : x0 + x1;
            if (2 * u == sum) return null;
            return alongX ? 2 * u < sum ? Direction.SOUTH : Direction.NORTH : 2 * u < sum ? Direction.EAST : Direction.WEST;
        }
    }

    static Wing wing(int x0, int z0, int x1, int z1, int eave, boolean alongX) {
        return new Wing(x0, z0, x1, z1, eave, alongX, false, 0);
    }

    private static @Nullable Wing over(List<Wing> wings, int x, int z) {
        Wing best = null;
        for (Wing w : wings) if (w.roof(x, z) != Integer.MIN_VALUE && (best == null || w.roof(x, z) > best.roof(x, z))) best = w;
        return best;
    }

    /** Whether a post stands {@code along} blocks from the corner of a wall that is {@code length} longer than one block. */
    private static boolean post(int along, int length) {
        int n = Math.max(1, Math.round(length / 4.2f));
        for (int i = 0; i <= n; i++) if (Math.round(i * length / (float) n) == along) return true;
        return false;
    }

    /** The whole house. {@code floor} is the block you walk on; doors and what stands inside come after. */
    static void house(Sculpt s, int floor, List<Wing> wings, Mix fill, Mix boards, Tiles tiles) {
        int x0 = wings.stream().mapToInt(Wing::x0).min().orElseThrow() - 2, x1 = wings.stream().mapToInt(Wing::x1).max().orElseThrow() + 2;
        int z0 = wings.stream().mapToInt(Wing::z0).min().orElseThrow() - 2, z1 = wings.stream().mapToInt(Wing::z1).max().orElseThrow() + 2;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int px = x, pz = z;
                Wing top = over(wings, x, z);
                if (top == null) continue;
                if (wings.stream().anyMatch(w -> w.on(px, pz))) {
                    s.box(x, floor - 2, z, x, floor - 1, z, FOOT);
                    s.set(x, floor, z, boards);
                    s.clear(x, floor + 1, z, x, top.roof(x, z), z);
                }
            }
        }
        for (Wing w : wings) {
            for (int x = w.x0; x <= w.x1; x++) {
                for (int z = w.z0; z <= w.z1; z++) {
                    int px = x, pz = z;
                    if (w.inside(x, z) || wings.stream().anyMatch(o -> !o.open && o.inside(px, pz))) continue;
                    wall(s, floor, wings, w, x, z, fill);
                }
            }
        }
        roof(s, wings, tiles, x0, z0, x1, z1);
    }

    private static void wall(Sculpt s, int floor, List<Wing> wings, Wing w, int x, int z, Mix fill) {
        boolean ex = x == w.x0 || x == w.x1, ez = z == w.z0 || z == w.z1, corner = ex && ez;
        // Which way is out, for the two walls that make a corner the one across the ridge.
        Direction out = ez && !(corner && w.alongX) ? z == w.z0 ? Direction.NORTH : Direction.SOUTH : x == w.x0 ? Direction.WEST : Direction.EAST;
        BlockState beam = POST.setValue(RotatedPillarBlock.AXIS, out.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
        int top = over(wings, x, z).roof(x, z);
        if (w.open) {
            if (corner) s.box(x, floor + 1, z, x, w.eave - 1, z, POST);
            s.set(x, w.eave, z, beam);
            if (ez != w.alongX && !corner) for (int y = w.eave + 1; y < top; y++) s.set(x, y, z, fill);
            return;
        }
        int along = out.getAxis() == Direction.Axis.X ? z - w.z0 : x - w.x0, length = out.getAxis() == Direction.Axis.X ? w.z1 - w.z0 : w.x1 - w.x0;
        boolean upright = corner || post(along, length);
        for (int y = floor + 1; y < top; y++) {
            if (y == floor + 1) s.set(x, y, z, FOOT);
            else if (y == w.eave) s.set(x, y, z, beam);
            else if (upright && y < w.eave) s.set(x, y, z, POST);
            else if (y < w.eave - 1 && y >= floor + 3 && y <= floor + 5) s.set(x, y, z, Blocks.GLASS_PANE);
            else s.set(x, y, z, fill);
        }
        int ox = x + out.getStepX(), oz = z + out.getStepZ();
        if (wings.stream().anyMatch(o -> o.on(ox, oz))) return;
        s.box(ox, floor - 1, oz, ox, floor, oz, FOOT);
        if (upright) {
            s.set(ox, floor + 1, oz, FOOT);
            s.box(ox, floor + 2, oz, ox, w.eave - 1, oz, POST);
        } else {
            s.set(ox, floor + 1, oz, stairs(Blocks.COBBLESTONE_STAIRS, out.getOpposite(), false));
            s.set(ox, floor + 2, oz, stairs(Blocks.SPRUCE_STAIRS, out.getOpposite(), true));
        }
    }

    private static void roof(Sculpt s, List<Wing> wings, Tiles tiles, int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                Wing w = over(wings, x, z);
                if (w == null) continue;
                int y = w.roof(x, z);
                Direction up = w.up(x, z);
                if (up == null) {
                    s.set(x, y, z, tiles.full);
                    s.set(x, y + 1, z, slab(tiles.slab, false));
                } else s.set(x, y, z, stairs(s.roll(x, y, z, 1201) < tiles.oddShare ? tiles.odd : tiles.stair, up, false));
                // Under a valley the two slopes only meet at a corner.
                boolean valley = false;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    Wing n = over(wings, x + d.getStepX(), z + d.getStepZ());
                    valley |= n != null && n != w && n.roof(x + d.getStepX(), z + d.getStepZ()) >= y;
                }
                if (valley && s.v.isAir(x, y - 1, z)) s.set(x, y - 1, z, tiles.full);
                // From inside it is a wooden ceiling with a rafter now and then.
                int px = x, pz = z;
                if (wings.stream().noneMatch(o -> !o.open && o.inside(px, pz))) continue;
                boolean rafter = Math.floorMod((w.alongX ? x - w.x0 : z - w.z0), 4) == 2;
                s.set(x, y - 1, z, rafter ? Mix.of(Blocks.SPRUCE_WOOD) : FILL);
            }
        }
    }

    /**
     * An opening through a wall and everything that stands out of it, with a frame.
     *
     * @param out  the way out
     * @param half blocks to each side of the middle
     */
    static void doorway(Sculpt s, int x, int floor, int z, Direction out, int half, int high) {
        Direction side = out.getClockWise();
        for (int i = -half - 1; i <= half + 1; i++) {
            int px = x + side.getStepX() * i, pz = z + side.getStepZ() * i;
            boolean jamb = Math.abs(i) > half;
            for (int k = 1; k <= high + 1; k++) s.set(px, floor + k, pz, jamb ? POST : k > high ? POST.setValue(RotatedPillarBlock.AXIS, side.getAxis()) : Sculpt.AIR);
            if (jamb) continue;
            s.set(px, floor, pz, Blocks.SPRUCE_PLANKS);
            s.set(px + out.getStepX(), floor, pz + out.getStepZ(), Blocks.STONE_BRICKS);
            for (int k = 1; k <= high; k++) s.set(px + out.getStepX(), floor + k, pz + out.getStepZ(), Sculpt.AIR);
        }
        for (int i : new int[] {-half, half}) {
            s.set(x + side.getStepX() * i, floor + high, z + side.getStepZ() * i, stairs(Blocks.SPRUCE_STAIRS, i < 0 ? side.getOpposite() : side, true));
        }
    }

    // ---- Small things --------------------------------------------------------------------------

    static void hang(Sculpt s, int x, int y, int z, int chain) {
        for (int i = 0; i < chain; i++) s.set(x, y - i, z, Blocks.CHAIN);
        s.set(x, y - chain, z, HANGING);
    }

    /** Three wide, its back away from where it {@code faces}. */
    static void bench(Sculpt s, int x, int y, int z, Direction faces) {
        Direction side = faces.getClockWise();
        for (int i = -1; i <= 1; i++) s.set(x + side.getStepX() * i, y, z + side.getStepZ() * i, stairs(Blocks.SPRUCE_STAIRS, faces.getOpposite(), false));
        for (int i : new int[] {-2, 2}) {
            s.set(x + side.getStepX() * i, y, z + side.getStepZ() * i, facing(Blocks.SPRUCE_TRAPDOOR, i < 0 ? side.getOpposite() : side).setValue(BlockStateProperties.OPEN, true));
        }
    }

    /** A chest, a barrel or two and what lies on them: things pile up where somebody lives. */
    static void clutter(Sculpt s, int x, int y, int z, Direction faces) {
        Direction side = faces.getClockWise();
        s.set(x, y, z, facing(Blocks.BARREL, faces));
        s.set(x + side.getStepX(), y, z + side.getStepZ(), Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(x, y + 1, z, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(x + side.getStepX(), y + 1, z + side.getStepZ(), Blocks.LANTERN);
    }

    static void flower(Sculpt s, int x, int y, int z) {
        Block[] kinds = {Blocks.ORANGE_TULIP, Blocks.OXEYE_DAISY, Blocks.POPPY, Blocks.CORNFLOWER, Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.DANDELION};
        s.set(x, y, z, kinds[(int) (Noise.at(s.seed + 3, x / 3.0, 0, z / 3.0) * 0.6 * kinds.length + s.roll(x, y, z, 5) * 0.4 * kinds.length)]);
    }

    /** What a building leaves of its plot becomes a lawn again. Whatever is not trodden plot ground stays. */
    static void lawn(Sculpt s, Plot p) {
        lawn(s, p, (x, z) -> false);
    }

    /** @param bare earth that is meant to stay bare */
    static void lawn(Sculpt s, Plot p, java.util.function.BiPredicate<Integer, Integer> bare) {
        for (int x = p.x() - p.radius() - 1; x <= p.x() + p.radius() + 1; x++) {
            for (int z = p.z() - p.radius() - 1; z <= p.z() + p.radius() + 1; z++) {
                BlockState there = s.v.at(x, p.y(), z);
                if (Math.hypot(x - p.x(), z - p.z()) > p.radius() + 0.5 || !(Wilds.soil(there) || there.is(Blocks.ROOTED_DIRT)) || !s.v.isAir(x, p.y() + 1, z) || bare.test(x, z)) continue;
                s.set(x, p.y(), z, Blocks.GRASS_BLOCK);
                double k = s.roll(x, p.y(), z, 1211), drift = Noise.at(s.seed + 1212, x / 4.0, 0, z / 4.0);
                if (drift > 0.6 && k < 0.45) flower(s, x, p.y() + 1, z);
                else if (k < 0.2) s.set(x, p.y() + 1, z, Blocks.SHORT_GRASS);
                else if (k > 0.98) s.set(x, p.y() + 1, z, Blocks.FERN);
            }
        }
    }

    /** A gravel way between two spots, {@code half} wide to each side, on whatever ground is at {@code y}. Its border is the outermost block, and three blocks side by side stay free of it. */
    static void path(Sculpt s, double x0, double z0, double x1, double z1, int y, double half) {
        double far = Math.hypot(x1 - x0, z1 - z0);
        for (int x = (int) (Math.min(x0, x1) - half - 1); x <= Math.max(x0, x1) + half + 1; x++) {
            for (int z = (int) (Math.min(z0, z1) - half - 1); z <= Math.max(z0, z1) + half + 1; z++) {
                double t = Math.max(0, Math.min(1, ((x + 0.5 - x0) * (x1 - x0) + (z + 0.5 - z0) * (z1 - z0)) / (far * far)));
                double d = Math.hypot(x + 0.5 - x0 - (x1 - x0) * t, z + 0.5 - z0 - (z1 - z0) * t);
                if (d <= half && s.v.isFull(x, y, z)) s.set(x, y, z, d > Math.max(half - 0.8, com.killclaude.rooms.sculpt.Land.KERB) ? Wilds.PATH_EDGE : Wilds.PATH);
            }
        }
    }
}
