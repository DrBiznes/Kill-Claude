package com.killclaude.ranch.life;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What the meadow's {@link Ball} is to the physics: a round thing of boxes that rolls, bounces and knocks crates over. Nobody sees it, a {@link Toy}
 * is drawn where it is, and nobody runs against it: who walks into the ball kicks it.
 */
public final class BallBlock extends Block {
    /** Half as wide, high and deep as the ball is thick: each corner lies on the ball. */
    private static final double[][] BOXES = {{0.95, 0.22, 0.22}, {0.82, 0.4, 0.4}, {0.67, 0.67, 0.32}, {0.577, 0.577, 0.577}};
    private static final VoxelShape ROUND = round();

    public BallBlock(Properties properties) {
        super(properties);
    }

    private static VoxelShape round() {
        VoxelShape shape = Shapes.empty();
        for (double[] box : BOXES) for (int turn = 0; turn < 3; turn++) {
            double x = box[turn] * Ball.SIZE, y = box[(turn + 1) % 3] * Ball.SIZE, z = box[(turn + 2) % 3] * Ball.SIZE;
            shape = Shapes.or(shape, Shapes.box(0.5 - x, 0.5 - y, 0.5 - z, 0.5 + x, 0.5 + y, 0.5 + z));
        }
        return shape;
    }

    /** Nothing for anybody who runs there. The physics asks without naming one. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return context instanceof EntityCollisionContext who && who.getEntity() != null ? Shapes.empty() : ROUND;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }
}
