package com.killclaude.physics.turtle;

import com.killclaude.physics.yacht.Rut;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What stands at a stop of the turtle, to the right of its way: a bell on a few boards, and a sunshade that is seen from far off. */
public final class Stop {
    private Stop() {}

    /** A spot beside a stop: this far ahead of its middle, and this far out from the way. */
    public static Vec3 beside(Rut way, int stop, double ahead, double out) {
        double s = way.landing(stop);
        Vec3 right = way.right(s);
        return way.at(s).add(new Vec3(right.z, 0, -right.x).scale(ahead)).add(right.scale(out));
    }

    public static BlockPos bell(Rut way, int stop) {
        return BlockPos.containing(beside(way, stop, 2, 18).add(0, 0.1, 0));
    }

    /** The columns that have to be level from its way to the bell, and how high the sand is there. */
    public static Map<Long, Double> floor(Rut way, int stop) {
        Map<Long, Double> out = new HashMap<>();
        for (double u = -4; u <= 4; u += 0.5) for (double w = 12; w <= 21; w += 0.5) {
            Vec3 at = beside(way, stop, u, w);
            out.putIfAbsent(Rut.column(Mth.floor(at.x), Mth.floor(at.z)), at.y);
        }
        return out;
    }

    public static void build(Rut way, int stop, BiConsumer<BlockPos, BlockState> set) {
        for (double u = -3; u <= 3; u += 0.5) for (double w = 16; w <= 20; w += 0.5) set.accept(BlockPos.containing(beside(way, stop, u, w).subtract(0, 0.5, 0)), Blocks.SPRUCE_PLANKS.defaultBlockState());
        set.accept(bell(way, stop), Blocks.BELL.defaultBlockState());
        BlockPos pole = BlockPos.containing(beside(way, stop, -1.5, 18.5).add(0, 0.1, 0));
        for (int y = 0; y < 4; y++) set.accept(pole.above(y), Blocks.ACACIA_FENCE.defaultBlockState());
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            if (Math.abs(x) == 2 && Math.abs(z) == 2) continue;
            set.accept(pole.offset(x, x == 0 && z == 0 ? 5 : 4, z), (Math.floorMod(x + z, 2) == 0 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL).defaultBlockState());
        }
        set.accept(pole.above(4), Blocks.WHITE_WOOL.defaultBlockState());
    }
}
