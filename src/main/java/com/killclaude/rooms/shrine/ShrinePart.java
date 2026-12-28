package com.killclaude.rooms.shrine;

import com.killclaude.rooms.block.ClickBlock;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A cell of a shrine beside the one its model stands in, like a chest's: seen by nobody, but solid, and a click on it is a click on the shrine. */
public final class ShrinePart extends ClickBlock {
    private static final EnumProperty<ShrineKind> KIND = EnumProperty.create("kind", ShrineKind.class);
    private static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Where this cell is, seen from the middle one: 0 to 2 for -1 to 1 along x and z. */
    private static final IntegerProperty X = IntegerProperty.create("x", 0, 2), Y = IntegerProperty.create("y", 0, 2), Z = IntegerProperty.create("z", 0, 2);

    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    ShrinePart(Properties properties) {
        super(properties, false);
        for (BlockState state : getStateDefinition().getPossibleStates()) {
            VoxelShape whole = state.getValue(KIND).shape(state.getValue(FACING)).move(1 - state.getValue(X), -state.getValue(Y), 1 - state.getValue(Z));
            shapes.put(state, Shapes.join(whole, Shapes.block(), BooleanOp.AND));
        }
    }

    /** Puts them round a shrine in the middle. Where there is something else already, that stays. */
    public void around(ShrineKind kind, Direction facing, BlockPos middle, Predicate<BlockPos> free, BiConsumer<BlockPos, BlockState> set) {
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                for (int z = 0; z < 3; z++) {
                    BlockState state = defaultBlockState().setValue(KIND, kind).setValue(FACING, facing).setValue(X, x).setValue(Y, y).setValue(Z, z);
                    BlockPos at = middle.offset(x - 1, y, z - 1);
                    if (!at.equals(middle) && !shapes.get(state).isEmpty() && free.test(at)) set.accept(at, state);
                }
            }
        }
    }

    /** Where the shrine itself is. */
    public static BlockPos middle(BlockState part, BlockPos pos) {
        return pos.offset(1 - part.getValue(X), -part.getValue(Y), 1 - part.getValue(Z));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND, FACING, X, Y, Z);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    @Override
    public boolean takesHits() {
        return false;
    }

    @Override
    public boolean click(ServerPlayer player, BlockPos pos) {
        BlockPos middle = middle(player.level().getBlockState(pos), pos);
        return player.level().getBlockState(middle).getBlock() instanceof ClickBlock block && !(block instanceof ShrinePart) && block.click(player, middle);
    }
}
