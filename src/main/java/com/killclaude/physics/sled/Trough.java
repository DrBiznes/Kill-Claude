package com.killclaude.physics.sled;

import com.killclaude.physics.yacht.Rut;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The ice the sled runs in: a floor of snow that rises to the sides, a wall of ice along both, and the gates. */
public final class Trough {
    private Trough() {}

    /** What the sled needs: half its length and width with room to lean, and from the top of its deck down to the snow. */
    public static final double HALF_LONG = 4, HALF_WIDE = 3.4, DEEP = 1.45;
    /** Free over the floor of the trough: riders on their feet, and a jump. */
    public static final int CLEAR = 7;
    private static final double WALL = 4.9, WALL_TOP = 0.3;

    /**
     * A gate: a bell on the wall that the sled reaches when it rides high up that side.
     *
     * @param at   along the rut
     * @param left the side of someone riding down
     */
    public record Gate(double at, boolean left) {}

    /**
     * @param set  places a block
     * @param foot how far below the floor the ice goes on
     */
    public static void build(Rut rut, List<Gate> gates, int foot, BiConsumer<BlockPos, BlockState> set) {
        Map<Long, Double> floor = rut.floor(HALF_LONG, HALF_WIDE, DEEP, Sledding.BANK);
        Map<Long, Double> walls = new HashMap<>();
        for (double s = 0; s < rut.length(); s += 0.4) {
            Vec3 middle = rut.at(s), right = rut.right(s);
            for (double w = HALF_WIDE; w <= WALL; w += 0.4) for (int side = -1; side <= 1; side += 2) {
                Vec3 at = middle.add(right.scale(w * side));
                long column = Rut.column(Mth.floor(at.x), Mth.floor(at.z));
                if (!floor.containsKey(column)) walls.merge(column, middle.y + WALL_TOP, Math::max);
            }
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        floor.forEach((column, y) -> {
            int x = (int) (column >> 32), z = (int) (long) column, full = Mth.floor(y);
            for (int i = 0; i < CLEAR + 2; i++) set.accept(new BlockPos(x, full + i, z), air);
            for (int i = 1; i <= foot; i++) set.accept(new BlockPos(x, full - i, z), (i == 1 ? Blocks.SNOW_BLOCK : Blocks.PACKED_ICE).defaultBlockState());
            // A snow layer of n stands in for n eighths, and is walked on as n - 1.
            int layers = Math.min(7, (int) ((y - full) * 8));
            if (layers > 0) set.accept(new BlockPos(x, full, z), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers));
        });
        walls.forEach((column, y) -> {
            int x = (int) (column >> 32), z = (int) (long) column, top = Mth.floor(y);
            for (int i = 0; i <= foot + 2; i++) set.accept(new BlockPos(x, top - i, z), (i == 0 ? Blocks.SNOW_BLOCK : i == 1 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState());
        });
        for (Gate gate : gates) {
            BlockPos bell = bell(rut, gate);
            set.accept(bell.below(), Blocks.GOLD_BLOCK.defaultBlockState());
            set.accept(bell, Blocks.BELL.defaultBlockState());
        }
    }

    /** Where a gate's bell stands: on the wall. */
    public static BlockPos bell(Rut rut, Gate gate) {
        Vec3 at = rut.at(gate.at()).add(rut.right(gate.at()).scale(gate.left() ? -4.3 : 4.3));
        return BlockPos.containing(at.x, at.y + WALL_TOP + 1, at.z);
    }

    /** What stands in the sled's way. A trough that is clear gives none. */
    public static List<String> inTheWay(Rut rut, net.minecraft.world.level.BlockGetter level) {
        return rut.inTheWay(level, 3.4, 1.5, 4);
    }
}
