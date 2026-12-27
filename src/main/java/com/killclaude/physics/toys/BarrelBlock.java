package com.killclaude.physics.toys;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A round barrel. As a physics body it rolls, because Sable collides with the shape and not with the block. */
public final class BarrelBlock extends RotatedPillarBlock {
    /** Half widths of the slabs that make up a circle of radius 7: close enough to round to roll by itself on a slope. */
    private static final double[][] SLABS = {{7, 1.6}, {6.6, 2.5}, {5.9, 3.8}, {5, 5}, {3.8, 5.9}, {2.5, 6.6}, {1.6, 7}};
    private static final VoxelShape X = round(Direction.Axis.X), Y = round(Direction.Axis.Y), Z = round(Direction.Axis.Z);

    public BarrelBlock(Properties properties) {
        super(properties);
    }

    private static VoxelShape round(Direction.Axis axis) {
        VoxelShape shape = Shapes.empty();
        for (double[] half : SLABS) {
            double a = 8 - half[0], b = 8 - half[1], c = 8 + half[0], d = 8 + half[1];
            shape = Shapes.or(shape, switch (axis) {
                case X -> box(0, a, b, 16, c, d);
                case Y -> box(a, 0, b, c, 16, d);
                case Z -> box(a, b, 0, c, d, 16);
            });
        }
        return shape;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }
}
