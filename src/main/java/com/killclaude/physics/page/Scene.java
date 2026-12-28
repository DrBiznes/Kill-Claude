package com.killclaude.physics.page;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What stands up out of one side of a page, row by row, and folds away before the page turns.
 *
 * <p>A place in it is {@code (out, up, along)}: blocks from the hinge, blocks over the paper, blocks along the hinge. On the back
 * of the leaf the blocks hang upside down while it is closed, so use only ones that look the same both ways.
 */
public final class Scene {
    private record Piece(BlockPos at, BlockState state) {}

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final List<Piece> pieces = new ArrayList<>();
    private final Set<BlockPos> stands = new HashSet<>(), gone = new HashSet<>();
    private int rows, top;

    public Scene add(int out, int up, int along, BlockState state) {
        pieces.removeIf(p -> p.at.equals(new BlockPos(out, up, along)));
        pieces.add(new Piece(new BlockPos(out, up, along), state));
        top = Math.max(top, up + 1);
        return this;
    }

    public Scene box(int out, int up, int along, int wide, int high, int deep, BlockState state) {
        for (BlockPos at : BlockPos.betweenClosed(out, up, along, out + wide - 1, up + high - 1, along + deep - 1)) add(at.getX(), at.getY(), at.getZ(), state);
        return this;
    }

    /** Takes one piece out, as soon as this side is up. */
    public void take(BlockPos at) {
        if (pieces.removeIf(p -> p.at.equals(at)) && stands.contains(at)) gone.add(at);
    }

    /** Lets one more row stand up, and puts back what somebody was in the way of. Returns true if anything moved. */
    boolean rise(ServerLevel level, Function<BlockPos, BlockPos> where, Predicate<BlockPos> free) {
        rows = Math.min(rows + 1, top);
        boolean moved = !gone.isEmpty();
        for (BlockPos at : gone) if (stands.remove(at)) level.setBlock(where.apply(at), Blocks.AIR.defaultBlockState(), FLAGS);
        gone.clear();
        for (Piece piece : pieces) {
            if (piece.at.getY() >= rows || stands.contains(piece.at)) continue;
            // Nothing hangs in the air over a place that is still taken.
            boolean held = piece.at.getY() == 0 || stands.contains(piece.at.below()) || pieces.stream().noneMatch(p -> p.at.equals(piece.at.below()));
            BlockPos pos = where.apply(piece.at);
            if (!held || !free.test(pos)) continue;
            level.setBlock(pos, piece.state, FLAGS);
            stands.add(piece.at);
            moved = true;
        }
        return moved;
    }

    /** Folds the highest row that stands. Returns true if anything moved. */
    boolean fold(ServerLevel level, Function<BlockPos, BlockPos> where) {
        rows = 0;
        int row = stands.stream().mapToInt(BlockPos::getY).max().orElse(-1);
        if (row < 0) return false;
        for (BlockPos at : List.copyOf(stands)) {
            if (at.getY() != row) continue;
            level.setBlock(where.apply(at), Blocks.AIR.defaultBlockState(), FLAGS);
            stands.remove(at);
        }
        return true;
    }

    void foldAll(ServerLevel level, Function<BlockPos, BlockPos> where) {
        while (fold(level, where)) { }
    }

    boolean up() {
        return stands.size() == pieces.size();
    }
}
