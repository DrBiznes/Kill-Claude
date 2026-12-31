package com.killclaude.rooms.shrine;

import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One model each ({@code art/scripts/puzzle_shrines.py}, the mountain in {@code puzzle_models.py}), and what of it is solid. */
public enum ShrineKind implements StringRepresentable {
    BOX(new int[][] {{-18, 0, -11, 18, 24, 11}, {-7, 24, -7, 7, 37, 7}}),
    HAMMER(new int[][] {{-12, 0, -12, 12, 11, 10}, {-10, 11, -9, 8, 19, 1}, {7, 11, -8, 13, 31, 0}, {-7, 27, -10, 8, 40, 2}}),
    REELS(new int[][] {{-13, 0, -10, 13, 37, 10}}),
    CHANCE(new int[][] {{-15, 0, -11, 15, 11, 11}, {-8, 11, -8, 8, 36, 8}}),
    COMBAT(new int[][] {{-24, 0, -14, 24, 6, 14}, {-22, 6, -4, -14, 39, 4}, {14, 6, -4, 22, 39, 4}, {-24, 39, -5, 24, 48, 5}, {-12, 12, -2, 12, 38, 2}, {-23, 6, -14, -15, 11, -6}, {15, 6, -14, 23, 11, -6}}),
    MOUNTAIN(new int[][] {{-22, 0, -18, 22, 6, 18}, {-15, 6, -12, 15, 15, 12}, {-11, 15, -9, 11, 25, 9}, {-7, 25, -6, 7, 41, 6}}),
    /** The Copy Press of {@code items/trade}. */
    PRESS(new int[][] {{-16, 0, -11, 16, 13, 11}, {-16, 13, -7, -10, 30, 7}, {10, 13, -7, 16, 30, 7}, {-10, 13, 5, 10, 30, 7}, {-16, 28, -10, 16, 39, 8}});

    /** Of the model, its texture and its animations. */
    public final String id = "shrine_" + name().toLowerCase(Locale.ROOT);
    /** In pixels from the middle of the block it stands in, front to the north: from x, y, z to x, y, z. */
    private final int[][] solid;

    ShrineKind(int[][] solid) {
        this.solid = solid;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** All of it, also what is outside of its block. */
    VoxelShape shape(Direction facing) {
        VoxelShape out = Shapes.empty();
        for (int[] b : solid) {
            int x0 = b[0], z0 = b[2], x1 = b[3], z1 = b[5];
            for (Direction d = Direction.NORTH; d != facing; d = d.getClockWise()) {
                int x = -z1, z = x0, x2 = -z0, z2 = x1;
                x0 = x;
                z0 = z;
                x1 = x2;
                z1 = z2;
            }
            out = Shapes.or(out, Block.box(8 + x0, b[1], 8 + z0, 8 + x1, b[4], 8 + z1));
        }
        return out;
    }
}
