package com.killclaude.subagent.quest;

import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * docs/SUBAGENTS.md §4: piles of logs held by wedges, to be rolled into its cart, the shortest first. Three loads of three, four
 * and five piles. A wrong wedge and the load is stacked anew.
 *
 * <p>Marks: the west block of each of the five wedges. A wedge is two wide, its pile is one north of it and the cart's bed
 * {@link #CART} south.
 */
public final class SawbladeQuest implements Quest {
    /** The lanes each load uses, as numbers of the marks. */
    private static final int[][] LOADS = {{1, 2, 3}, {0, 1, 2, 3}, {0, 1, 2, 3, 4}};
    public static final int LANES = 5, HIGHEST = 5, CART = 3;
    private static final int STEP = 3, PAUSE = 30;

    public static final BlockState WEDGE = Blocks.BAMBOO_MOSAIC_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
    public static final BlockState LOG = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);

    @Override
    public SubagentKind kind() {
        return SubagentKind.SAWBLADE;
    }

    @Override
    public String world() {
        return "frontier";
    }

    @Override
    public boolean ready() {
        return true;
    }

    @Override
    public Set<Block> clicks() {
        return Set.of(WEDGE.getBlock());
    }

    @Override
    public QuestRun start(QuestContext context) {
        return new Pile(context);
    }

    /** The piles of one load, by lane, as high as they are; nought for a lane it does not use. Each height once. */
    public static int[] heights(long seed, int load) {
        List<Integer> high = new ArrayList<>();
        for (int i = 1; i <= LOADS[load].length; i++) high.add(i);
        Collections.shuffle(high, new Random(seed ^ 0x5A0L + 31 * load));
        int[] out = new int[LANES];
        for (int i = 0; i < LOADS[load].length; i++) out[LOADS[load][i]] = high.get(i);
        return out;
    }

    private static final class Pile implements QuestRun {
        private final QuestContext context;
        private int load;
        /** What still stands behind a wedge, by lane. */
        private int[] standing = new int[LANES];
        private boolean busy, over, flourish = true;

        Pile(QuestContext context) {
            this.context = context;
        }

        @Override
        public void put() {
            for (int lane = 0; lane < LANES; lane++) {
                int number = lane;
                BlockPos wedge = context.spot().marks().get(lane);
                for (BlockPos at : new BlockPos[] {wedge, wedge.east()}) context.live().onClick(at, player -> knock(player, number));
            }
            stack();
        }

        private void cell(int lane, int dz, int up, BlockState state) {
            BlockPos at = context.spot().marks().get(lane).offset(0, up, dz);
            for (BlockPos one : new BlockPos[] {at, at.east()}) {
                // Nobody is shut into a log that rolls by.
                AABB box = new AABB(context.live().site.world(one));
                if (!state.isAir() && context.live().playersHere().stream().anyMatch(player -> !player.isSpectator() && player.getBoundingBox().intersects(box))) continue;
                context.live().set(one, state);
            }
        }

        private void column(int lane, int dz, int high, BlockState state) {
            for (int up = 0; up < high; up++) cell(lane, dz, up, state);
        }

        private void stack() {
            standing = heights(context.run().seed(), load);
            BlockState air = Blocks.AIR.defaultBlockState();
            for (int lane = 0; lane < LANES; lane++) {
                for (int dz = -1; dz <= CART; dz++) column(lane, dz, HIGHEST, air);
                if (standing[lane] == 0) continue;
                column(lane, -1, standing[lane], LOG);
                cell(lane, 0, 0, WEDGE);
            }
            context.live().sound(context.spot().marks().get(2), SoundEvents.WOOD_PLACE, 1.5f, 0.8f);
        }

        private void knock(ServerPlayer player, int lane) {
            if (over || busy || player.isSpectator() || standing[lane] == 0) return;
            int high = standing[lane];
            boolean right = Arrays.stream(standing).filter(one -> one > 0).min().orElse(0) == high;
            standing[lane] = 0;
            busy = true;
            cell(lane, 0, 0, Blocks.AIR.defaultBlockState());
            context.live().sound(context.spot().marks().get(lane), SoundEvents.WOOD_BREAK, 1.2f, 0.7f);
            for (int dz = 0; dz <= CART; dz++) {
                int to = dz;
                context.live().after(STEP * (dz + 1), () -> {
                    if (over) return;
                    column(lane, to - 1, high, Blocks.AIR.defaultBlockState());
                    column(lane, to, high, LOG);
                    context.live().sound(context.spot().marks().get(lane).south(to), SoundEvents.WOOD_STEP, 1.5f, 0.6f);
                });
            }
            context.live().after(STEP * (CART + 2), () -> landed(player, right));
        }

        private void landed(ServerPlayer player, boolean right) {
            if (over) return;
            if (!right) {
                flourish = false;
                context.say(Component.translatable("killclaude.quest.sawblade.wrong"));
                context.live().sound(context.spot().marks().get(2), SoundEvents.ANVIL_LAND, 0.6f, 0.6f);
                context.live().after(PAUSE, () -> {
                    if (over) return;
                    stack();
                    busy = false;
                });
                return;
            }
            if (Arrays.stream(standing).anyMatch(one -> one > 0)) {
                busy = false;
                return;
            }
            if (load == LOADS.length - 1) {
                over = true;
                context.done(player, flourish);
                return;
            }
            load++;
            context.say(Component.translatable("killclaude.quest.sawblade.load", LOADS.length - load));
            context.live().after(PAUSE, () -> {
                if (over) return;
                stack();
                busy = false;
            });
        }

        @Override
        public void close() {
            over = true;
        }
    }
}
