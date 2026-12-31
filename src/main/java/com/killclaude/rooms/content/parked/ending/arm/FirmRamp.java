package com.killclaude.rooms.content.parked.ending.arm;

import com.killclaude.rooms.content.parked.ending.EndingModule;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Firm ground along a straight slope that may point anywhere. One block thick: what is under it stays open.
 *
 * @param foot the low end, in the middle of its width
 * @param top  the high end
 */
public record FirmRamp(Vec3 foot, Vec3 top, double width) {
    /** So far past its ends a block may have its middle: half a block's diagonal, so that no corner is left open. */
    private static final double END = 0.75;

    /** What lies where. Only the heights: whoever lays it leaves out what is in the way. */
    public Map<BlockPos, BlockState> blocks() {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        AABB box = new AABB(foot, top).inflate(width);
        for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX); x++) {
            for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ); z++) {
                Vec3 at = new Vec3(x + 0.5, 0, z + 0.5);
                if (!covers(at, 0.25, END)) continue;
                // Whole eighths, rounded down: two neighbours are then never further apart than the slope itself.
                int eighths = Math.max(Mth.floor(height(at) * 8 + 1.0E-6), Mth.floor(foot.y * 8) + 1);
                int y = Math.floorDiv(eighths - 1, 8);
                blocks.put(new BlockPos(x, y, z), EndingModule.FIRM.get().defaultBlockState().setValue(FirmBlock.HEIGHT, eighths - y * 8));
            }
        }
        return blocks;
    }

    /** Lays it where there is room. @return what was laid, to be taken away again */
    public Map<BlockPos, BlockState> lay(Function<BlockPos, BlockState> get, BiConsumer<BlockPos, BlockState> set) {
        Map<BlockPos, BlockState> blocks = blocks();
        blocks.keySet().removeIf(at -> !get.apply(at).isAir());
        blocks.forEach(set);
        return blocks;
    }

    /** Takes away what is still there of a ramp. */
    public static void lift(Map<BlockPos, BlockState> laid, Function<BlockPos, BlockState> get, BiConsumer<BlockPos, BlockState> set) {
        for (BlockPos at : laid.keySet()) if (get.apply(at).is(EndingModule.FIRM.get())) set.accept(at, Blocks.AIR.defaultBlockState());
        laid.clear();
    }

    private Vec3 flat() {
        return top.subtract(foot).multiply(1, 0, 1);
    }

    /** How far from the foot towards the top, in blocks along the floor. */
    public double along(Vec3 at) {
        return at.subtract(foot).multiply(1, 0, 1).dot(flat().normalize());
    }

    /** How far to its side: more than 0 is to the left, looking up it. */
    public double aside(Vec3 at) {
        Vec3 way = flat().normalize(), to = at.subtract(foot);
        return to.x * way.z - to.z * way.x;
    }

    /** Whether it is under, or over, a place on the floor. */
    public boolean covers(Vec3 at, double more) {
        return covers(at, more, more);
    }

    private boolean covers(Vec3 at, double more, double ends) {
        double along = along(at);
        return along >= -ends && along <= flat().length() + ends && Math.abs(aside(at)) <= width / 2 + more;
    }

    public double height(Vec3 at) {
        double length = flat().length();
        return foot.y + (top.y - foot.y) * Mth.clamp(along(at) / length, 0, 1);
    }
}
