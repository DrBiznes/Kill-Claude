package com.killclaude.rooms.content.cold_storage.built.lighthouse;

import com.killclaude.physics.slide.Chute;
import com.killclaude.physics.slide.Chute.Kind;
import com.killclaude.physics.slide.Chute.Point;
import com.killclaude.rooms.content.cold_storage.HarborLand;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Colonial;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Lighthouse, Cold Storage's branch on the mountain (docs/layers/cold_storage/README.md §4a). */
public final class Slide {
    private Slide() {}

    /**
     * From beside the lighthouse west off the mountain with a jump, on trestles over the harbor and out over the sea, back in along the
     * mountain's north and east faces, over a gully, and through the hill to the shore.
     */
    public static final Chute CHUTE = new Chute(List.of(
            new Point(112, 160, -58, 6), new Point(98, 160, -60, 6), new Point(84, 153, -65, 5.5), new Point(73, 147.5, -71, 5.5, Kind.BOOST), new Point(63, 145.8, -76, 5.5), new Point(54, 147, -80.5, 5.5, Kind.GAP),
            new Point(42, 142.5, -86.5, 6.5), new Point(22, 134.5, -95, 6.5), new Point(0, 130, -101, 6.5), new Point(-22, 126, -107, 6), new Point(-41, 122.5, -115, 5.5, Kind.OPEN), new Point(-50, 119, -129, 5.5),
            new Point(-41, 115.5, -144, 6), new Point(-20, 112, -150, 6), new Point(4, 109, -146, 5.5, Kind.OPEN), new Point(25, 106, -134, 5, Kind.OPEN), new Point(46, 102.5, -124, 5), new Point(66, 99.5, -113, 5.5),
            new Point(84, 96.5, -104, 6), new Point(106, 92.5, -108, 6, Kind.OPEN_LEFT), new Point(127, 88.5, -99, 6), new Point(140, 85, -80, 6, Kind.OPEN_LEFT), new Point(143, 81.5, -60, 5.5, Kind.BOOST), new Point(141, 80, -47, 5.5),
            new Point(138, 81.3, -38, 5.5, Kind.GAP), new Point(134, 78, -26, 6.5), new Point(127, 72, -9, 6.5), new Point(113, 69.5, 0, 6), new Point(102.5, 67.3, -13, 5), new Point(104, 65, -31, 5),
            new Point(98, 63, -47, 5), new Point(85, 62, -53, 5), new Point(73, 61.3, -47, 5), new Point(66, 61, -36, 5), new Point(64, 61, -26, 5)));
    public static final double ON_LEDGE = along(84, 96.5, -104), JUMPS = along(138, 81.3, -38), LANDS = along(134, 78, -26), INTO_HILL = along(113, 69.5, 0);
    private static final double LEGS = 15;
    /** How much a trestle's legs stand apart more, for each block down. */
    private static final double SPLAY = 0.11;

    private static double along(double x, double y, double z) {
        return CHUTE.nearest(new Vec3(x, y, z), -1);
    }

    public static void build(Site site, Sculpt s, Land land) {
        for (double at = along(54, 147, -80.5) - 4; at < ON_LEDGE; at += LEGS) if (CHUTE.kind(at) != Kind.GAP) trestle(s, land, at);
        CHUTE.build(1, 9, (pos, state) -> {
            s.set(pos.getX(), pos.getY(), pos.getZ(), state);
            // In the air it lies on planks.
            if (state.is(Blocks.BLUE_ICE) && pos.getY() - land.top(pos.getX(), pos.getZ()) > 3) s.set(pos.getX(), pos.getY() - 1, pos.getZ(), Blocks.SPRUCE_PLANKS);
        });
        // The gully it jumps, and room over the ice beyond for a sled that comes down out of the air.
        for (double at = JUMPS - 8; at < LANDS + 22; at += 0.5) for (double w = -7; w <= 7; w += 0.5) {
            Vec3 p = CHUTE.at(at).add(CHUTE.right(at).scale(w));
            int x = Mth.floor(p.x), z = Mth.floor(p.z), y = Mth.floor(p.y);
            s.clear(x, CHUTE.kind(at) == Kind.GAP ? y - 9 : y + 4, z, x, y + 15, z);
        }
        Colonial.lighthouse(s, HarborLand.HEAD_X + 6, HarborLand.HEAD_TOP, HarborLand.HEAD_Z + 8, 21);
    }

    /** Two leaning legs of logs with crosspieces between, from under the ice down to the ground or the bottom of the sea. */
    private static void trestle(Sculpt s, Land land, double along) {
        Vec3 top = CHUTE.at(along), right = CHUTE.right(along);
        double half = CHUTE.half(along) - 1.5;
        int high = Mth.floor(top.y) - 3;
        for (int side = -1; side <= 1; side += 2) for (int y = high; y > 40; y--) if (CHUTE.under(leg(top, right, side * (half + (high - y) * SPLAY)), y + 4, along)) return;
        BlockState beam = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState(), brace = Blocks.SPRUCE_WOOD.defaultBlockState();
        for (int y = high; y > 40; y--) {
            double wide = half + (high - y) * SPLAY;
            BlockPos a = leg(top, right, -wide), b = leg(top, right, wide);
            boolean stands = y <= land.top(a.getX(), a.getZ()) && y <= land.top(b.getX(), b.getZ());
            if (stands) return;
            for (BlockPos p : new BlockPos[] {a, b}) if (y > land.top(p.getX(), p.getZ())) {
                s.set(p.getX(), y, p.getZ(), beam);
                Vec3 on = CHUTE.ahead(along);
                s.set(p.getX() + (int) Math.round(on.x), y, p.getZ() + (int) Math.round(on.z), beam);
            }
            int story = (high - y) % 12;
            // A crosspiece at each story, and two braces that cross in it.
            if (story == 0) for (double w = -wide; w <= wide; w += 0.5) put(s, leg(top, right, w), y, beam);
            double t = story / 12.0;
            put(s, leg(top, right, wide * (1 - 2 * t)), y, brace);
            put(s, leg(top, right, wide * (2 * t - 1)), y, brace);
        }
    }

    private static void put(Sculpt s, BlockPos column, int y, BlockState state) {
        s.set(column.getX(), y, column.getZ(), state);
    }

    private static BlockPos leg(Vec3 top, Vec3 right, double w) {
        return BlockPos.containing(top.x + right.x * w, 0, top.z + right.z * w);
    }
}
