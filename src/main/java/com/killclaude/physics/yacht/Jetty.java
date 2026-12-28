package com.killclaude.physics.yacht;

import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Planks beside a landing, on the right of the way and level with the deck, with the bell that calls the yacht. */
public final class Jetty {
    private Jetty() {}

    /**
     * @param passes the columns the yacht goes over ({@link Rut#floor}): it stops there
     * @param ground the lowest block of its posts
     */
    public static void build(Rut rut, int landing, Set<Long> passes, int ground, BiConsumer<BlockPos, BlockState> set) {
        double s = rut.landing(landing);
        Vec3 at = rut.at(s), right = rut.right(s), ahead = new Vec3(right.z, 0, -right.x);
        int top = Mth.floor(at.y + 0.01);
        for (double u = -3; u <= 3; u += 0.5) {
            for (double w = 3; w <= 6.4; w += 0.5) {
                Vec3 p = at.add(ahead.scale(u)).add(right.scale(w));
                if (passes.contains(Rut.column(Mth.floor(p.x), Mth.floor(p.z)))) continue;
                for (int y = ground; y < top; y++) set.accept(BlockPos.containing(p.x, y, p.z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int y = top; y < top + 4; y++) set.accept(BlockPos.containing(p.x, y, p.z), Blocks.AIR.defaultBlockState());
            }
        }
        set.accept(bell(rut, landing), Blocks.BELL.defaultBlockState());
    }

    public static BlockPos bell(Rut rut, int landing) {
        double s = rut.landing(landing);
        Vec3 at = rut.at(s), right = rut.right(s), ahead = new Vec3(right.z, 0, -right.x);
        return BlockPos.containing(at.add(ahead.scale(2.6)).add(right.scale(5.6)).add(0, 0.1, 0));
    }
}
