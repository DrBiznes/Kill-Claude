package com.killclaude.rooms.shrine;

import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One model each ({@code art/scripts/shrine_models.py}), and what of it is solid. */
public enum ShrineKind implements StringRepresentable {
    BOX(new int[][] {{-18, 0, -11, 18, 26, 11}}),
    HAMMER(new int[][] {{-11, 0, -12, 11, 11, 10}, {-9, 11, -10, 9, 22, 1}, {-3, 11, 5, 3, 37, 11}, {-4, 27, -10, 4, 36, 5}}),
    REELS(new int[][] {{-12, 0, -10, 12, 35, 9}}),
    COMBAT(new int[][] {{-24, 0, -14, 24, 6, 14}, {-22, 6, -4, -14, 39, 4}, {14, 6, -4, 22, 39, 4}, {-24, 39, -4, 24, 46, 4}, {-12, 12, -2, 12, 36, 2}, {-23, 6, -14, -15, 11, -6}, {15, 6, -14, 23, 11, -6}}),
    MOUNTAIN(new int[][] {{-23, 0, -19, 23, 6, 19}, {-17, 6, -13, 15, 12, 15}, {-14, 12, -9, 15, 23, 14}, {-10, 23, -6, 7, 34, 10}});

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
