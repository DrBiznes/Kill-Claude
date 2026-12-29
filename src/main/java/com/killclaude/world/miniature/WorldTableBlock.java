package com.killclaude.world.miniature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A worktable two blocks wide, in the middle of the block it stands on. What is on it is drawn on each player's own screen: a world
 * for whoever has it, and clutter for everybody else. It can't be pointed at: there is nothing to do with it.
 */
public final class WorldTableBlock extends BaseEntityBlock {
    private static final MapCodec<WorldTableBlock> CODEC = simpleCodec(WorldTableBlock::new);

    /** Index in {@link MiniWorld#ALL}. */
    public static final IntegerProperty WORLD = IntegerProperty.create("world", 0, 15);
    /** A place no world has yet: a bench for everybody. */
    public static final int NO_WORLD = 15;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** The table's top, in pixels, and the solid part over it: the models are 24 wide and up to 24 high, mostly air at the top. */
    static final int TOP = 12;
    private static final VoxelShape BENCH = Block.box(-8, 0, -8, 24, TOP, 24), SOLID = Shapes.or(BENCH, Block.box(-4, TOP, -4, 20, TOP + 16, 20));

    WorldTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WORLD, 0).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WORLD, FACING);
    }

    @Override
    protected MapCodec<WorldTableBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Table(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int world = state.getValue(WORLD);
        boolean there = context instanceof EntityCollisionContext who && who.getEntity() instanceof Player player ? MiniWorld.stands(world, WorldTables.of(player)) : world == 0;
        return there ? SOLID : BENCH;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }

    /** Only there to be drawn. */
    public static final class Table extends BlockEntity {
        public Table(BlockPos pos, BlockState state) {
            super(WorldTables.ENTITY.get(), pos, state);
        }
    }
}
