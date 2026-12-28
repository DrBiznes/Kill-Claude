package com.killclaude.combat.loot;

import com.killclaude.rooms.block.ClickBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** One of the two plates beside the weapon shrine's box: use it with a weapon in hand. Only the use button counts, so a swing in a fight beside it costs nothing. */
public final class ShrinePlate extends ClickBlock implements EntityBlock {
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 13, 15);

    /** Whether this one brings a weapon up to date, or else gambles it. */
    public final boolean update;

    ShrinePlate(Properties properties, boolean update) {
        super(properties, true);
        this.update = update;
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

    /** The box this plate belongs to: right beside it, on its plinth or on the ground. */
    public static @Nullable BlockPos box(BlockGetter level, BlockPos plate) {
        for (BlockPos at : BlockPos.betweenClosed(plate.offset(-1, -1, -1), plate.offset(1, 1, 1))) {
            if (level.getBlockState(at).getBlock() instanceof WeaponShrine.BoxBlock) return at.immutable();
        }
        return null;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Card(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Holds nothing: it is there so that the client draws a card over the plate. */
    public static final class Card extends BlockEntity {
        Card(BlockPos pos, BlockState state) {
            super(WeaponLootModule.PLATE_CARD.get(), pos, state);
        }
    }
}
