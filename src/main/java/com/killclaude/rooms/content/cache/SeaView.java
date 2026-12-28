package com.killclaude.rooms.content.cache;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Windows onto the sea for the rooms of The Cache's branches: an oval of glass in a brass ring, and behind it a real tank with sand, coral
 * and kelp in it, deep enough to look into. Build them after the room: they cut through its wall.
 */
public final class SeaView {
    private SeaView() {}

    private static final Block[] CORALS = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};
    private static final Block[] FANS = {Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL_FAN};
    private static final int BEYOND = 3;

    /**
     * A window in a wall.
     *
     * @param x,y,z the middle of the opening, on the wall's own first block
     * @param out   away from the room
     * @param half  how far the glass goes to each side
     * @param tall  and up and down
     * @param deep  how far you can see
     * @param light of the water: 5 leaves a dark room dark, 12 lights up what is near
     */
    public static void window(Sculpt s, int x, int y, int z, Direction out, int half, int tall, int deep, int light) {
        window(s, x, y, z, out, half, tall, deep, light, false);
    }

    /** @param flush with the wall: its frame is a ledge to stand on otherwise, and beside a drop that is a way round it */
    public static void window(Sculpt s, int x, int y, int z, Direction out, int half, int tall, int deep, int light, boolean flush) {
        Direction right = out.getClockWise();
        for (int d = 0; d <= deep + 2; d++) for (int w = -half - BEYOND - 1; w <= half + BEYOND + 1; w++) for (int h = -tall - 3; h <= tall + 3; h++) {
            int px = x + out.getStepX() * d + right.getStepX() * w, pz = z + out.getStepZ() * d + right.getStepZ() * w, py = y + h;
            double far = Math.hypot(w / (half + 0.45), h / (tall + 0.45)), ring = Math.hypot(w / (half + 1.45), h / (tall + 1.45));
            if (d == 0) {
                // What stands in front of the wall already, a post or a bell, is not ours.
                if (far <= 1) s.set(px, py, pz, flush ? BuildingBlocks.SEA_GLASS.get().defaultBlockState() : Sculpt.AIR);
                else if (ring <= 1) s.set(px, py, pz, BuildingBlocks.PANEL_BRASS.get());
            } else if (d == 1) {
                if (far <= 1) s.set(px, py, pz, BuildingBlocks.SEA_GLASS.get());
                else if (ring <= 1.2) s.set(px, py, pz, BuildingBlocks.HULL_PLATE.get());
            } else {
                boolean edge = d == deep + 2 || Math.abs(w) == half + BEYOND + 1 || Math.abs(h) == tall + 3;
                // Right behind the wall the water is no wider than the glass.
                if (d == 2 && ring > 1.2) edge = true;
                sea(s, px, py, pz, edge, h == -tall - 2, light);
            }
        }
        garden(s, x, y - tall - 1, z, out, half + BEYOND - 1, 3, deep + 1);
    }

    /** Glass in a flat ceiling, with the sea over it. {@code y} is the ceiling's lowest block. */
    public static void skylight(Sculpt s, int cx, int y, int cz, int rx, int rz, int deep, int light) {
        for (int x = -rx - 3; x <= rx + 3; x++) for (int z = -rz - 3; z <= rz + 3; z++) for (int h = 0; h <= deep + 1; h++) {
            double far = Math.hypot(x / (rx + 0.45), z / (rz + 0.45)), ring = Math.hypot(x / (rx + 1.6), z / (rz + 1.6));
            if (h == 0) {
                if (far <= 1) s.set(cx + x, y, cz + z, x == 0 || z == 0 ? BuildingBlocks.PANEL_BRASS.get() : BuildingBlocks.SEA_GLASS.get());
                else if (ring <= 1) s.set(cx + x, y, cz + z, BuildingBlocks.PANEL_BRASS.get());
                continue;
            }
            if (ring > 1.25) continue;
            sea(s, cx + x, y + h, cz + z, h == deep + 1 || ring > 1, false, light);
        }
        // Something swims by up there, and lamps hang on its rock.
        for (int[] at : new int[][] {{-rx / 2, -rz / 3}, {rx / 3, rz / 2}, {rx / 2, -rz / 2}}) {
            s.set(cx + at[0], y + deep, cz + at[1], Blocks.PEARLESCENT_FROGLIGHT);
            for (int up = 1; up <= 2; up++) s.set(cx + at[0] + 1, y + deep - up + 1, cz + at[1], CORALS[Math.floorMod(at[0] + up, 5)]);
        }
    }

    private static void sea(Sculpt s, int x, int y, int z, boolean edge, boolean floor, int light) {
        if (edge) s.set(x, y, z, s.roll(x, y, z, 31) < 0.3 ? Blocks.PRISMARINE : Blocks.DARK_PRISMARINE);
        else if (floor) s.set(x, y, z, s.roll(x, y, z, 32) < 0.25 ? Blocks.GRAVEL : Blocks.SAND);
        else if (Math.floorMod(x, 3) == 0 && Math.floorMod(y, 3) == 0 && Math.floorMod(z, 3) == 0) s.set(x, y, z, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, light).setValue(BlockStateProperties.WATERLOGGED, true));
        else s.set(x, y, z, Blocks.WATER);
    }

    /** What grows on the sand. {@code y} is the lowest water. */
    private static void garden(Sculpt s, int x, int y, int z, Direction out, int half, int from, int to) {
        Direction right = out.getClockWise();
        for (int w = -half; w <= half; w++) for (int d = from; d <= to; d++) {
            BlockPos at = new BlockPos(x, y, z).relative(out, d).relative(right, w);
            if (!s.v.at(at.getX(), y, at.getZ()).is(Blocks.WATER)) continue;
            double r = s.roll(at.getX(), y, at.getZ(), 33);
            int kind = (int) (s.roll(at.getX(), y, at.getZ(), 34) * 5);
            // Low in front and higher at the back, so that nothing hides the rest.
            int back = d - from;
            if (r < 0.14) {
                int tall = 1 + Math.min(3, back / 2);
                for (int up = 0; up < tall; up++) s.set(at.getX(), y + up, at.getZ(), CORALS[kind]);
                wet(s, at.above(tall), FANS[kind].defaultBlockState());
            } else if (r < 0.26) {
                wet(s, at, FANS[kind].defaultBlockState());
            } else if (r < 0.4 && back > 1) {
                int tall = 2 + kind;
                for (int up = 0; up < tall; up++) {
                    BlockPos p = at.above(up);
                    if (!s.v.at(p.getX(), p.getY(), p.getZ()).is(Blocks.WATER) || !s.v.at(p.getX(), p.getY() + 1, p.getZ()).is(Blocks.WATER)) break;
                    s.set(p.getX(), p.getY(), p.getZ(), up == tall - 1 ? Blocks.KELP : Blocks.KELP_PLANT);
                }
            } else if (r < 0.46) {
                s.set(at.getX(), y, at.getZ(), Blocks.SEAGRASS);
            } else if (r < 0.49) {
                wet(s, at, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1));
            }
        }
    }

    private static void wet(Sculpt s, BlockPos at, BlockState state) {
        if (s.v.at(at.getX(), at.getY(), at.getZ()).is(Blocks.WATER)) s.set(at.getX(), at.getY(), at.getZ(), state.setValue(BlockStateProperties.WATERLOGGED, true));
    }
}
