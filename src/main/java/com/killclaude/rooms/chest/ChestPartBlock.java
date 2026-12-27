package com.killclaude.rooms.chest;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A cell of a chest that is bigger than a block, beside the one its model stands in: seen by nobody, but solid, and a click on it is a click on the chest. */
public class ChestPartBlock extends Block {
    private static final EnumProperty<ChestKind> KIND = EnumProperty.create("kind", ChestKind.class);
    /** Where this cell is, seen from the chest's own: 0 to 2 for -1 to 1 along x and z. */
    private static final IntegerProperty X = IntegerProperty.create("x", 0, 2), Y = IntegerProperty.create("y", 0, 2), Z = IntegerProperty.create("z", 0, 2);

    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    public ChestPartBlock(Properties properties) {
        super(properties);
        for (BlockState state : getStateDefinition().getPossibleStates()) {
            Direction facing = state.getValue(ChestBlock.FACING);
            VoxelShape whole = state.getValue(KIND).shape(facing).move(1 - state.getValue(X), -state.getValue(Y), 1 - state.getValue(Z));
            shapes.put(state, Shapes.join(whole, Shapes.block(), BooleanOp.AND));
        }
    }

    /** The cells round such a chest that faces this way, by where they are from it. None if it fits its block. */
    public Map<BlockPos, BlockState> around(ChestKind kind, Direction facing) {
        Map<BlockPos, BlockState> out = new HashMap<>();
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                for (int z = 0; z < 3; z++) {
                    BlockState state = defaultBlockState().setValue(KIND, kind).setValue(ChestBlock.FACING, facing).setValue(X, x).setValue(Y, y).setValue(Z, z);
                    BlockPos at = new BlockPos(x - 1, y, z - 1);
                    if (!at.equals(BlockPos.ZERO) && !shapes.get(state).isEmpty()) out.put(at, state);
                }
            }
        }
        return out;
    }

    /** Where the chest itself is. */
    public static BlockPos chest(BlockState part, BlockPos pos) {
        return pos.offset(1 - part.getValue(X), -part.getValue(Y), 1 - part.getValue(Z));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND, ChestBlock.FACING, X, Y, Z);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
