package com.killclaude.physics.yacht;

import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A big crate stuck in the sand beside a {@link Rut}. A yacht that comes past fast enough throws a rope on it and drags it out
 * ({@link Tow}). The flag over it says how much sail that takes.
 *
 * @param id    unique on its rut
 * @param along where on the way, in blocks from its start
 * @param right whether it lies to the right of someone going along
 * @param sail  the least step of the sail that pulls it out
 */
public record Buried(String id, double along, boolean right, int sail) {
    /** Half the crate's length and width, and its height. */
    public static final int HALF = 1, HIGH = 2;
    /** From the middle of the way to the middle of the crate: the deck passes beside it. */
    private static final double SIDE = 5.6;
    private static final Block[] FLAG = {Blocks.WHITE_WOOL, Blocks.WHITE_WOOL, Blocks.ORANGE_WOOL, Blocks.RED_WOOL};

    /** Blocks per second it takes: a little under what that sail settles at. */
    public double speed() {
        return Sailing.speed(sail) * 0.85;
    }

    /** The middle block of the crate's lowest layer. */
    public BlockPos at(Rut rut) {
        Vec3 way = rut.at(along);
        Vec3 at = way.add(rut.right(along).scale(right ? SIDE : -SIDE));
        return BlockPos.containing(at.x, way.y - Rut.DEEP + 0.6, at.z);
    }

    /** The land round it: level ground, open towards the way, and sand heaped up behind it with the flag. Leaves the crate's own room empty. */
    public void ground(Rut rut, BiConsumer<BlockPos, BlockState> set) {
        BlockPos base = at(rut);
        Vec3 out = rut.right(along).scale(right ? 1 : -1);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            double far = Math.hypot(x, z), back = x * out.x + z * out.z;
            // The way itself stays as it is.
            if (far > 4.3 || back < -HALF - 0.8) continue;
            boolean crate = Math.abs(x) <= HALF && Math.abs(z) <= HALF;
            int heap = crate ? 0 : Math.max(0, Mth.floor(Math.min(back + 0.6, 4.6 - far) + 0.4));
            for (int y = -2; y < 0; y++) set.accept(base.offset(x, y, z), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
            for (int y = 0; y < 6; y++) set.accept(base.offset(x, y, z), (y >= heap ? Blocks.AIR : y == heap - 1 ? Blocks.SAND : Blocks.SMOOTH_SANDSTONE).defaultBlockState());
        }
        BlockPos foot = BlockPos.containing(Vec3.atCenterOf(base).add(out.scale(3)));
        for (int y = 0; y < 7; y++) set.accept(foot.above(y), Blocks.STRIPPED_BIRCH_LOG.defaultBlockState());
        flag(rut, set, true);
    }

    /** Up while there is something to fetch. */
    public void flag(Rut rut, BiConsumer<BlockPos, BlockState> set, boolean up) {
        Vec3 out = rut.right(along).scale(right ? 1 : -1);
        BlockPos foot = BlockPos.containing(Vec3.atCenterOf(at(rut)).add(out.scale(3)));
        // Along the way and not across it, away from the mast.
        boolean alongX = Math.abs(out.z) > Math.abs(out.x);
        for (int k = 1; k <= 3; k++) for (int y = 5; y <= 6; y++) {
            set.accept(foot.offset(alongX ? k : 0, y, alongX ? 0 : k), up ? FLAG[sail].defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
    }

    /** The crate itself, bound in dark wood, with gold where it opens. */
    public void crate(Rut rut, BiConsumer<BlockPos, BlockState> set) {
        BlockPos base = at(rut);
        for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) for (int y = 0; y < HIGH; y++) {
            boolean corner = x != 0 && z != 0, middle = x == 0 && z == 0;
            Block block = corner ? Blocks.STRIPPED_DARK_OAK_LOG : y == HIGH - 1 && !middle ? Blocks.GOLD_BLOCK : Blocks.SPRUCE_PLANKS;
            set.accept(base.offset(x, y, z), block.defaultBlockState());
        }
    }
}
