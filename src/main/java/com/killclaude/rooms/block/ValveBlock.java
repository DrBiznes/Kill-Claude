package com.killclaude.rooms.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A big hand wheel on a pipe that shows whether it can be turned (art/blocks/valve.py). The level decides what a click does. The wheel
 * is wider than the block and stands out in front of it, so it wants a free block to every side.
 */
public final class ValveBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {
    /** Can be turned, has been turned, or is held by roots. */
    public enum Look implements StringRepresentable {
        READY, RESTING, ROOTED;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);
    private static final MapCodec<ValveBlock> CODEC = simpleCodec(ValveBlock::new);
    private static final VoxelShape SOLID = Block.box(0, 0, 0, 16, 16, 16);
    private static final VoxelShape OUTLINE = Block.box(0, 0, 0, 16, 32, 16);

    public ValveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LOOK, Look.RESTING).setValue(BlockStateProperties.WATERLOGGED, false));
    }

    @Override
    protected MapCodec<ValveBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LOOK, BlockStateProperties.WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    /**
     * The valve somebody looks at. Minecraft only looks inside a block's own cell, and most of the wheel is outside of it.
     *
     * @param to where the crosshair's way ends: at the first block in it, or as far as the arm reaches
     */
    public static @Nullable BlockPos aimedAt(BlockGetter level, Vec3 eye, Vec3 to) {
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(eye).offset(-6, -6, -6), BlockPos.containing(eye).offset(6, 6, 6))) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof ValveBlock)) continue;
            // Wheel, pipe, gauge, and the foot it stands on.
            Vec3 middle = Vec3.atBottomCenterOf(pos);
            boolean along = state.getValue(FACING).getAxis() == Direction.Axis.X;
            AABB all = new AABB(middle.x - (along ? 0.9 : 0.85), middle.y - 1, middle.z - (along ? 0.85 : 0.9), middle.x + (along ? 0.9 : 0.85), middle.y + 2, middle.z + (along ? 0.85 : 0.9));
            if (all.contains(eye) || all.clip(eye, to).isPresent()) return pos.immutable();
        }
        return null;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SOLID;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
}
