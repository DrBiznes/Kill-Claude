package com.killclaude.rooms.shrine;

import com.killclaude.rooms.block.LootBlock;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The combat and the mountain shrine. What using one does is in {@link com.killclaude.rooms.level.SiteLoot}. */
public final class RunShrineBlock extends LootBlock implements ShrineBlock {
    private final ShrineKind kind;
    private final Map<Direction, VoxelShape> shapes;

    public RunShrineBlock(Properties properties, ShrineKind kind) {
        super(properties, 0, 16);
        this.kind = kind;
        this.shapes = ShrineBlock.shapes(kind);
    }

    @Override
    public ShrineKind shrine() {
        return kind;
    }

    @Override
    public boolean on(BlockState state) {
        return state.getValue(USED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShrineBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }
}
