package com.killclaude.rooms.sand;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Sand in quarter blocks. Whoever is caught inside when it rises is lifted onto it. Both sides do that for themselves, each for what it
 * moves, so a ride upwards is as smooth as walking. It doesn't fall, and light passes it: thousands change in a second.
 */
public final class SinkSandBlock extends Block {
    /** Quarters of a block. */
    public static final IntegerProperty PARTS = IntegerProperty.create("parts", 1, 4);
    /** Darker sand, for a mark that stays on top at any height. */
    public static final BooleanProperty MARK = BooleanProperty.create("mark");
    private static final VoxelShape[] SHAPES = {Shapes.empty(), Block.box(0, 0, 0, 16, 4, 16), Block.box(0, 0, 0, 16, 8, 16), Block.box(0, 0, 0, 16, 12, 16), Shapes.block()};
    /** How deep somebody can be buried and still come out on top. */
    private static final int DEEP = 12;

    public SinkSandBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PARTS, 4).setValue(MARK, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PARTS, MARK);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(PARTS)];
    }

    /**
     * A player's own game says where they are, and is a moment behind the server's sand. So the server has no sand right round a player's
     * feet, or it would take each step into a column it has already raised for a step into a wall, and pull them back.
     */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext who && who.getEntity() instanceof ServerPlayer player && player.getBoundingBox().inflate(1, 1.3, 1).setMaxY(player.getY() + 1.3).intersects(new AABB(pos))) {
            return Shapes.empty();
        }
        return SHAPES[state.getValue(PARTS)];
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return SHAPES[state.getValue(PARTS)];
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(PARTS)];
    }

    // The same for every height, or each change would work out the light again.

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return 0;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return state.getValue(PARTS) == 1;
    }

    /** However deep the sand has run out by now, it is soft. */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {}

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        boolean mine = entity instanceof Player player ? player.isLocalPlayer() : !level.isClientSide && (entity instanceof LivingEntity || entity instanceof ItemEntity);
        if (mine && !entity.noPhysics && !entity.isPassenger()) raise(level, pos, entity);
    }

    /** Puts something that is in the sand at this block on top of it. */
    public static void raise(Level level, BlockPos pos, Entity entity) {
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int i = 0; i < DEEP && level.getBlockState(at.above()).getBlock() instanceof SinkSandBlock; i++) at.move(0, 1, 0);
        double top = at.getY() + level.getBlockState(at).getValue(PARTS) / 4.0, up = top - entity.getY();
        if (up < 1e-4 || up > DEEP) return;
        if (!level.noBlockCollision(entity, entity.getBoundingBox().move(0, up, 0).deflate(1e-3))) {
            // Something is overhead: out to the side it came from.
            Vec3 out = entity.position().subtract(Vec3.atBottomCenterOf(pos)).multiply(1, 0, 1);
            if (out.lengthSqr() > 1e-4) entity.setPos(entity.position().add(out.normalize().scale(0.12)));
            return;
        }
        entity.setPos(entity.getX(), top, entity.getZ());
        Vec3 way = entity.getDeltaMovement();
        if (way.y < 0) entity.setDeltaMovement(way.x, 0, way.z);
        entity.setOnGround(true);
        entity.resetFallDistance();
    }
}
