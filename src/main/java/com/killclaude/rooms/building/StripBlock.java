package com.killclaude.rooms.building;

import java.util.Arrays;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A thin line along the edges of a surface: floor, wall or ceiling. It sits in the cell in front of the surface, one pixel
 * thick, and nothing bumps into it, so it never trips a player, an enemy or a crate. {@link Edges} works out the lines
 * round a whole area.
 */
public final class StripBlock extends Block {
    /** Where the surface is, seen from the strip. Down: the strip lies on a floor. */
    public static final DirectionProperty ON = DirectionProperty.create("on", Direction.values());
    /**
     * Every way a strip can lie in one cell: bits 0 to 3 are the edges in the order of {@link #edges}, bit 4 + i the inner
     * corner between edge i and the next. A corner is only of use where neither of its edges is. The drawing script counts
     * the same way.
     */
    private static final int[] MASKS = IntStream.range(1, 256).filter(StripBlock::makesSense).toArray();
    public static final IntegerProperty SHAPE = IntegerProperty.create("shape", 0, MASKS.length - 1);

    private final VoxelShape[] shapes;

    public StripBlock(Properties properties, int wide) {
        super(properties);
        shapes = new VoxelShape[6 * MASKS.length];
        for (Direction on : Direction.values()) {
            for (int i = 0; i < MASKS.length; i++) shapes[on.ordinal() * MASKS.length + i] = outline(on, MASKS[i], wide);
        }
        registerDefaultState(stateDefinition.any().setValue(ON, Direction.DOWN).setValue(SHAPE, indexOf(0b1111)));
    }

    private static boolean makesSense(int mask) {
        for (int i = 0; i < 4; i++) if ((mask >> 4 + i & 1) != 0 && (mask >> i & 1 | mask >> (i + 1) % 4 & 1) != 0) return false;
        return true;
    }

    /** The four edges of a surface, going round it. */
    public static Direction[] edges(Direction on) {
        if (on.getAxis().isVertical()) return new Direction[] {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        return new Direction[] {Direction.UP, on.getClockWise(), Direction.DOWN, on.getCounterClockWise()};
    }

    private static int indexOf(int mask) {
        int i = Arrays.binarySearch(MASKS, mask);
        if (i < 0) throw new IllegalArgumentException("No strip lies like this: " + mask);
        return i;
    }

    /** With a line along each of these edges. */
    public BlockState along(Direction on, Direction... lines) {
        return lying(on, Arrays.asList(lines)::contains, i -> false);
    }

    /**
     * @param line   whether there is a line along an edge
     * @param corner whether the cell across the corner between edge i and the next is outside
     */
    BlockState lying(Direction on, Predicate<Direction> line, Predicate<Integer> corner) {
        Direction[] edges = edges(on);
        int mask = 0;
        for (int i = 0; i < 4; i++) {
            if (line.test(edges[i])) mask |= 1 << i;
            else if (!line.test(edges[(i + 1) % 4]) && corner.test(i)) mask |= 16 << i;
        }
        return defaultBlockState().setValue(ON, on).setValue(SHAPE, indexOf(mask));
    }

    private static VoxelShape outline(Direction on, int mask, int wide) {
        Direction[] edges = edges(on);
        VoxelShape shape = Shapes.empty();
        for (int i = 0; i < 4; i++) {
            if ((mask >> i & 1) != 0) shape = Shapes.or(shape, piece(wide, on, edges[i]));
            if ((mask >> 4 + i & 1) != 0) shape = Shapes.or(shape, piece(wide, on, edges[i], edges[(i + 1) % 4]));
        }
        return shape;
    }

    private static VoxelShape piece(int wide, Direction on, Direction... sides) {
        double[] lo = {0, 0, 0}, hi = {16, 16, 16};
        press(lo, hi, on, 1);
        for (Direction side : sides) press(lo, hi, side, wide);
        return Block.box(lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]);
    }

    private static void press(double[] lo, double[] hi, Direction to, int thick) {
        int axis = to.getAxis().ordinal();
        if (to.getAxisDirection() == Direction.AxisDirection.NEGATIVE) hi[axis] = thick;
        else lo[axis] = 16 - thick;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ON, SHAPE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(ON).ordinal() * MASKS.length + state.getValue(SHAPE)];
    }

    /** By hand: the edge nearest to where you clicked. Again on the same strip adds another. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState there = context.getLevel().getBlockState(context.getClickedPos());
        Direction on = there.is(this) ? there.getValue(ON) : context.getClickedFace().getOpposite();
        Direction near = nearest(on, context.getClickLocation().subtract(Vec3.atCenterOf(context.getClickedPos())));
        int mask = there.is(this) ? MASKS[there.getValue(SHAPE)] & 15 : 0;
        Direction[] edges = edges(on);
        return lying(on, edge -> edge == near || (mask >> Arrays.asList(edges).indexOf(edge) & 1) != 0, i -> false);
    }

    private static Direction nearest(Direction on, Vec3 from) {
        Direction best = edges(on)[0];
        for (Direction edge : edges(on)) if (reach(from, edge) > reach(from, best)) best = edge;
        return best;
    }

    private static double reach(Vec3 from, Direction to) {
        return from.dot(Vec3.atLowerCornerOf(to.getNormal()));
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return !context.isSecondaryUseActive() && context.getItemInHand().is(asItem()) || super.canBeReplaced(state, context);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return moved(state, rotation::rotate);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return moved(state, mirror::mirror);
    }

    private BlockState moved(BlockState state, Function<Direction, Direction> to) {
        Direction on = to.apply(state.getValue(ON));
        Direction[] before = edges(state.getValue(ON));
        java.util.List<Direction> after = Arrays.asList(edges(on));
        int mask = MASKS[state.getValue(SHAPE)], out = 0;
        for (int i = 0; i < 4; i++) {
            int a = after.indexOf(to.apply(before[i])), b = after.indexOf(to.apply(before[(i + 1) % 4]));
            if ((mask >> i & 1) != 0) out |= 1 << a;
            // Mirrored, the two edges of a corner come the other way round.
            if ((mask >> 4 + i & 1) != 0) out |= 16 << ((a + 1) % 4 == b ? a : b);
        }
        return state.setValue(ON, on).setValue(SHAPE, indexOf(out));
    }
}
