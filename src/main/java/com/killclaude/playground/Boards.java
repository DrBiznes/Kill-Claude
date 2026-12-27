package com.killclaude.playground;

import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Builds the boards {@link BoardLayout} placed. Every button works a real command block, one block behind the wall it is
 * on, so that a board can be read and changed in game. Not right behind the button: a button strongly powers the block it
 * is on, and with command blocks two apart nothing else is next to that.
 */
final class Boards {
    private Boards() {}

    private static final BlockState FRAME = Blocks.GRAY_CONCRETE.defaultBlockState();

    static void build(ServerLevel level, Board board) {
        BlockState colour = board.station().colour().defaultBlockState();
        Direction back = board.facing().getOpposite();
        for (int i = 0; i < board.width(); i++) {
            for (int y = board.first().getY(); y <= board.top(); y++) {
                boolean edge = i == 0 || i == board.width() - 1 || y == board.top();
                BlockPos wall = board.first().relative(board.along(), i).atY(y);
                set(level, wall, edge ? colour : FRAME);
                for (int d = 1; d < BoardLayout.THICK; d++) set(level, wall.relative(back, d), colour);
            }
        }
        for (PlacedButton placed : board.buttons()) {
            set(level, placed.commandBlock(), Blocks.COMMAND_BLOCK.defaultBlockState());
            if (level.getBlockEntity(placed.commandBlock()) instanceof CommandBlockEntity commandBlock) {
                commandBlock.getCommandBlock().setCommand(placed.command());
                commandBlock.setChanged();
            }
            set(level, placed.buttonPos(), Blocks.POLISHED_BLACKSTONE_BUTTON.defaultBlockState()
                    .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL).setValue(BlockStateProperties.HORIZONTAL_FACING, board.facing()));
            set(level, placed.signPos(), Blocks.DARK_OAK_WALL_SIGN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, board.facing()));
            write(level, placed);
        }
        Vec3 middle = Vec3.atCenterOf(board.first()).add(Vec3.atLowerCornerOf(board.along().getNormal()).scale((board.width() - 1) / 2.0));
        // As wide as the board at most: a letter is about 0.15 blocks at scale 1.
        double scale = Math.min(3, board.width() / (0.17 * Math.max(1, board.station().title().length())));
        Vec3 at = new Vec3(middle.x, board.top() + 1.2, middle.z);
        PlaygroundEntities.text(level, at, board.facing(), board.station().title(), scale);
        PlaygroundEntities.text(level, at.add(Vec3.atLowerCornerOf(back.getNormal()).scale(0.02)), back, board.station().title(), scale);
    }

    /** Writes a sign, or writes it again if it shows a state that changed. */
    static void write(ServerLevel level, PlacedButton placed) {
        if (!(level.getBlockEntity(placed.signPos()) instanceof SignBlockEntity sign)) return;
        List<String> label = wrap(placed.button().label());
        String sub = placed.button().subNow();
        Component[] lines = {Component.empty(), Component.empty(), Component.empty(), Component.empty()};
        // One line of label and one of sub sit in the middle of the sign.
        int at = label.size() + (sub.isEmpty() ? 0 : 1) <= 2 ? 1 : 0;
        for (String line : label) if (at < 4) lines[at++] = Component.literal(line);
        if (!sub.isEmpty() && at < 4) {
            int colour = placed.button().state() != null ? 0xFFD75E : 0xA8B4C0;
            lines[at] = Component.literal(sub).withStyle(s -> s.withColor(colour));
        }
        // Glowing white on dark oak, so that it reads from across the plaza.
        sign.setText(new SignText(lines, lines, DyeColor.WHITE, true), true);
        // Waxed: right-clicking a label must not open the sign editor.
        sign.setWaxed(true);
        sign.setChanged();
        level.sendBlockUpdated(placed.signPos(), sign.getBlockState(), sign.getBlockState(), 2);
    }

    /** Splits a label at its spaces. */
    static List<String> wrap(String label) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : label.split(" ")) {
            if (!line.isEmpty() && line.length() + 1 + word.length() > StationButton.LINE) {
                out.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        out.add(line.toString());
        return out;
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Yards.FLAGS);
    }
}
