package com.killclaude.rooms.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A block that is there to be clicked: the wool on its stand, the monument's empty sockets, the trade-in machine. Either mouse button
 * works, unless it says otherwise, and whatever is in the hand stays out of it, which vanilla clicks can't promise: in adventure mode a left
 * click on a block never reaches the server, and a weapon swallows both. {@code client/ClickClient} sends the click.
 */
public class ClickBlock extends HalfTransparentBlock {
    private final boolean visible;
    private final MapCodec<ClickBlock> codec;

    public ClickBlock(Properties properties, boolean visible) {
        super(properties);
        this.visible = visible;
        this.codec = simpleCodec(p -> new ClickBlock(p, visible));
    }

    /** Whether the attack button works too. */
    public boolean takesHits() {
        return true;
    }

    /** On the server, wherever it stands. @return false to leave the click to the run's level */
    public boolean click(ServerPlayer player, BlockPos pos) {
        return false;
    }

    @Override
    protected MapCodec<ClickBlock> codec() {
        return codec;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return visible ? RenderShape.MODEL : RenderShape.INVISIBLE;
    }
}
