package com.killclaude.combat.loot;

import com.killclaude.rooms.block.ClickBlock;
import com.killclaude.rooms.shrine.ShrineBlock;
import com.killclaude.rooms.shrine.ShrineBlockEntity;
import com.killclaude.rooms.shrine.ShrineKind;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** One of the two machines beside the weapon shrine's box, the hammer or the reels: use it with a weapon in hand. Only the use button counts, so a swing in a fight beside it costs nothing. */
public final class ShrinePlate extends ClickBlock implements ShrineBlock {
    /** Blocks from the middle of the box to the middle of a machine. */
    public static final int ASIDE = 2;
    private static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    /** Whether this one brings a weapon up to date, or else gambles it. */
    public final boolean update;
    private final Map<Direction, VoxelShape> shapes;

    ShrinePlate(Properties properties, boolean update) {
        super(properties, true);
        this.update = update;
        shapes = ShrineBlock.shapes(shrine());
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public ShrineKind shrine() {
        return update ? ShrineKind.HAMMER : ShrineKind.REELS;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public boolean takesHits() {
        return false;
    }

    @Override
    public boolean click(ServerPlayer player, BlockPos pos) {
        BlockPos box = box(player.level(), pos);
        if (box == null) return true;
        if (update) WeaponShrine.update(player, box);
        else WeaponShrine.gamble(player, box);
        return true;
    }

    /** The box this machine belongs to. */
    public static @Nullable BlockPos box(BlockGetter level, BlockPos plate) {
        return BlockPos.findClosestMatch(plate, ASIDE, 1, at -> level.getBlockState(at).getBlock() instanceof WeaponShrine.BoxBlock).orElse(null);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Card(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state.getValue(FACING));
    }

    /** The client also draws a card over it. */
    public static final class Card extends ShrineBlockEntity {
        Card(BlockPos pos, BlockState state) {
            super(WeaponLootModule.PLATE_CARD.get(), pos, state);
        }
    }
}
