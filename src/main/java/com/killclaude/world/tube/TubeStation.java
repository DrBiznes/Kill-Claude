package com.killclaude.world.tube;

import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.phys.Vec3;

/** The part of the tubes that is blocks: a pad and an address board at every stop, and the posts under the pipes. The glass is drawn by the client. */
public final class TubeStation {
    private TubeStation() {}

    /** Addresses side by side on a board, and how far behind the pad's middle its signs hang. */
    private static final int COLUMNS = 3, BACK = 2;
    /** The address with a letter too many, in the version of the hub where things are slightly off. Every board has the Old Town or the ranch there. */
    private static final int MISSPELLED = 3;
    /** Blocks of pipe between two posts, and the least from a post to a station's ball. */
    private static final double POSTS = 18, FREE = 7;

    /** Where on the board of a stop its n-th address hangs. The reader's left to right, then down. */
    private static BlockPos address(TubeNet.Stop stop, int n) {
        // Whoever reads it looks against the way the station faces.
        Direction right = stop.faces().getCounterClockWise();
        return stop.pad().above(3 - n / COLUMNS).relative(stop.faces().getOpposite(), BACK).relative(right, n % COLUMNS - 1);
    }

    /** The block with the address of stop {@code to} on the board of stop {@code from}. */
    public static BlockPos address(TubeNet net, int from, int to) {
        return address(net.stops().get(from), net.addresses(from).indexOf(to));
    }

    /** The stop whose address hangs there, or -1. */
    static int addressAt(TubeNet net, int stop, BlockPos at) {
        List<Integer> addresses = net.addresses(stop);
        for (int n = 0; n < addresses.size(); n++) if (address(net.stops().get(stop), n).equals(at)) return addresses.get(n);
        return -1;
    }

    /** Everything for one stop, within three blocks of its middle. The floor under it must stand already. */
    public static void build(Sculpt s, TubeNet net, int index) {
        TubeNet.Stop stop = net.stops().get(index);
        BlockPos pad = stop.pad();
        Direction back = stop.faces().getOpposite(), right = stop.faces().getCounterClockWise();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            int d = dx * dx + dz * dz;
            if (d > 5) continue;
            Block block = d == 0 ? Blocks.WAXED_COPPER_GRATE : d <= 2 ? Blocks.WAXED_CUT_COPPER : Blocks.POLISHED_ANDESITE;
            s.set(pad.getX() + dx, pad.getY(), pad.getZ() + dz, block);
            for (int y = 1; y <= 3; y++) s.set(pad.getX() + dx, pad.getY() + y, pad.getZ() + dz, Sculpt.AIR);
        }
        for (int w = -1; w <= 1; w++) for (int y = 1; y <= 4; y++) {
            BlockPos at = pad.above(y).relative(back, BACK + 1).relative(right, w);
            s.set(at.getX(), at.getY(), at.getZ(), y == 1 || y == 4 ? Blocks.WAXED_CUT_COPPER : Blocks.STRIPPED_SPRUCE_WOOD);
        }
        BlockPos lamp = pad.above(5).relative(back, BACK + 1);
        s.set(lamp.getX(), lamp.getY(), lamp.getZ(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
        List<Integer> addresses = net.addresses(index);
        for (int n = 0; n < addresses.size(); n++) {
            BlockPos at = address(stop, n);
            s.wallSign(at.getX(), at.getY(), at.getZ(), stop.faces(), "killclaude.tube.to." + net.stops().get(addresses.get(n)).id() + (net.wrong() && n == MISSPELLED ? "_off" : ""), 2);
        }
    }

    /**
     * Posts under every pipe, from the ground to just below the glass.
     *
     * @param ground the highest block of the ground in a column
     * @param free   whether a post may stand there
     */
    public static void posts(Sculpt s, TubeNet net, java.util.function.IntBinaryOperator ground, BiPredicate<Integer, Integer> free) {
        for (TubeNet.Line line : net.lines()) {
            TubePath pipe = TubePath.pipe(net, line);
            for (double at : posts(pipe)) {
                Vec3 p = pipe.at(at);
                int x = (int) Math.floor(p.x), z = (int) Math.floor(p.z), top = postTop(p);
                if (!free.test(x, z)) continue;
                for (int y = ground.applyAsInt(x, z) + 1; y <= top; y++) {
                    if (y == top) s.set(x, y, z, Blocks.WAXED_CUT_COPPER);
                    else s.set(x, y, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
                }
            }
        }
    }

    /** How far along a pipe its posts stand. Whether one is really there, the ground decides. */
    public static double[] posts(TubePath pipe) {
        double room = pipe.length - 2 * FREE;
        int n = Math.max(1, (int) Math.round(room / POSTS));
        double[] out = new double[n];
        // On the middle of a block column as nearly as the pipe allows, so that the clamp sits on the post.
        for (int i = 0; i < n; i++) {
            double about = FREE + room * (i + 0.5) / n, best = about, off = 9;
            for (double at = about - 3; at <= about + 3; at += 0.1) {
                Vec3 p = pipe.at(at);
                double d = Math.max(Math.abs(p.x - Math.floor(p.x) - 0.5), Math.abs(p.z - Math.floor(p.z) - 0.5));
                if (d < off - 1e-6) {
                    off = d;
                    best = at;
                }
            }
            out[i] = best;
        }
        return out;
    }

    /** The highest block of the post under this point of a pipe. */
    public static int postTop(Vec3 pipe) {
        return (int) Math.floor(pipe.y - TubeNet.RADIUS - 0.25) - 1;
    }
}
