package com.killclaude.rooms.block;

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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A shrine, Token stash or shop stand of a run. It only looks and answers the click, so that the item in hand is not
 * used on it; what the click does belongs to the run ({@link com.killclaude.rooms.level.SiteLoot}).
 */
public class LootBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Nothing left in it for anyone. */
    public static final BooleanProperty USED = BooleanProperty.create("used");

    private final VoxelShape shape;
    private final boolean visible;

    /** @param inset how far the sides stand in from the block's edge, in pixels */
    public LootBlock(Properties properties, int inset, int height) {
        this(properties, inset, height, true);
    }

    /** @param visible false for a place that only takes clicks, with a picture of the goods floating in it */
    public LootBlock(Properties properties, int inset, int height, boolean visible) {
        super(properties);
        this.visible = visible;
        this.shape = box(inset, 0, inset, 16 - inset, height, 16 - inset);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(USED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, USED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return visible ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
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
