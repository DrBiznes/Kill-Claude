package com.killclaude.rooms.style.monument;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.style.Monument.Plan.r;

import com.killclaude.rooms.content.fine_print.PaperBlocks;
import com.killclaude.rooms.style.Monument;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Fine Print's: the castle's three banner poles, cut from card and stood up in the court like the castle behind them,
 * one sheet deep. Their banners are
 * printed paper with no colour on it. A wool at the foot of a pole paints its banner, and the second one gilds
 * the tops.
 */
public final class BannerPoles implements Monument.Design {
    /** Where a pole's socket is, and the row of its crossbar. */
    private static final int[][] POLES = {{-7, 7}, {-1, 8}, {5, 7}};

    @Override
    public String id() {
        return "banner_poles";
    }

    @Override
    public void build(Monument.Plan p) {
        BlockState pale = PaperBlocks.CARD_PALE.get().defaultBlockState();
        // A pale line round it in the floor, as round the court, with the hours as dots of ink.
        for (int dx = -9; dx < 9; dx++) for (int dz = -9; dz < 9; dz++) if (r(dx, dz) > 8 && r(dx, dz) <= 9) p.set(dx, -1, dz, pale);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI / 2 + (i + 0.5) / 12 * Math.PI * 2;
            p.mark((int) Math.floor(Math.cos(a) * 8.5), -1, (int) Math.floor(Math.sin(a) * 8.5), PaperBlocks.CARD_BLACK.get().defaultBlockState());
        }
        for (int[] pole : POLES) {
            int x = pole[0], bar = pole[1];
            for (int dx = 0; dx <= 1; dx++) {
                for (int h = 0; h < bar; h++) p.set(x + dx, h, 0, PaperBlocks.cane(Direction.Axis.Y));
                p.wake(x + dx, bar + 1, 0, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), Blocks.GOLD_BLOCK.defaultBlockState());
                // The tab it is glued down by, as on every sheet that stands in this book.
                p.set(x + dx, 0, -1, slab(PaperBlocks.CARD_SLAB.get(), false));
                // And a block of card before it, so the wool is at a hand's height.
                for (int dz = 1; dz <= 2; dz++) p.set(x + dx, 0, dz, pale);
            }
            // The crossbar sticks out past the cloth on both sides.
            for (int dx = -2; dx <= 3; dx++) p.set(x + dx, bar, 0, PaperBlocks.cane(Direction.Axis.X));
            int socket = p.socket(x, 1, 1);
            // Three rows and a swallowtail, in printed paper that nobody has to read.
            for (int dx = -1; dx <= 2; dx++) for (int row = 1; row <= 4; row++) {
                if (row == 4 && dx >= 0 && dx <= 1) continue;
                p.bed(socket, x + dx, bar - row, 0, PaperBlocks.PRINT.get().defaultBlockState(), "concrete");
            }
        }
    }
}
