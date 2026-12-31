package com.killclaude.subagent.quest;

import com.killclaude.rooms.level.Site;
import com.killclaude.subagent.SubagentKind;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Its flower bed is dry (docs/SUBAGENTS.md §4). Three sluices down the garden steps: the water gets as far as they are open from the
 * top, and with all three it reaches the bed. A sluice can be shut again, so the flourish (all three within 45 s) can be tried again.
 */
final class SproutQuest implements Quest {
    private static final int SLUICES = 3, FLOURISH = 45 * 20;

    @Override
    public SubagentKind kind() {
        return SubagentKind.SPROUT;
    }

    @Override
    public String world() {
        return "terraces";
    }

    @Override
    public boolean ready() {
        return true;
    }

    @Override
    public Set<Block> clicks() {
        return Set.of(Blocks.LEVER, Blocks.SPRUCE_FENCE_GATE);
    }

    @Override
    public QuestRun start(QuestContext context) {
        return new Played(context);
    }

    private static final class Played implements QuestRun {
        private final QuestContext context;
        /** As the level lists them: three levers, three gates, both ends of each trough, two corners of the bed. */
        private final List<BlockPos> marks;
        private final boolean[] open = new boolean[SLUICES], wet = new boolean[SLUICES];
        private final long[] openedAt = new long[SLUICES];
        private boolean done;

        Played(QuestContext context) {
            this.context = context;
            Site.Quest spot = context.spot();
            marks = spot.marks();
        }

        @Override
        public void put() {
            for (int i = 0; i < SLUICES; i++) {
                int number = i;
                context.live().onClick(marks.get(i), player -> turn(player, number));
                context.live().onClick(marks.get(SLUICES + i), player -> turn(player, number));
            }
        }

        @Override
        public void asked(ServerPlayer player) {
            int count = 0;
            for (boolean one : open) if (one) count++;
            player.displayClientMessage(Component.translatable("killclaude.quest.sprout.sluices", count), true);
        }

        private void turn(ServerPlayer player, int number) {
            if (done) return;
            open[number] = !open[number];
            openedAt[number] = context.live().level.getGameTime();
            BlockPos lever = marks.get(number), gate = marks.get(SLUICES + number);
            state(lever, LeverBlock.POWERED, open[number]);
            state(gate, FenceGateBlock.OPEN, open[number]);
            context.live().sound(gate, open[number] ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE, 1, 0.9f);
            flow();
            if (open[number] && !wet[number]) player.displayClientMessage(Component.translatable("killclaude.quest.sprout.above"), true);
            for (boolean one : wet) if (!one) return;
            done = true;
            bloom();
            long first = Long.MAX_VALUE, last = 0;
            for (long at : openedAt) {
                first = Math.min(first, at);
                last = Math.max(last, at);
            }
            context.done(player, last - first <= FLOURISH);
        }

        private <T extends Comparable<T>> void state(BlockPos at, net.minecraft.world.level.block.state.properties.Property<T> property, T value) {
            BlockState now = context.live().level.getBlockState(context.live().site.world(at));
            if (now.hasProperty(property)) context.live().set(at, now.setValue(property, value));
        }

        /** Each trough holds water while every sluice above it is open. */
        private void flow() {
            boolean reaches = true;
            for (int i = 0; i < SLUICES; i++) {
                reaches &= open[i];
                if (reaches == wet[i]) continue;
                wet[i] = reaches;
                BlockPos from = marks.get(2 * SLUICES + 2 * i), to = marks.get(2 * SLUICES + 2 * i + 1);
                for (BlockPos cell : BlockPos.betweenClosed(from, to)) {
                    context.live().set(cell.immutable(), (reaches ? Blocks.WATER : Blocks.AIR).defaultBlockState());
                    if (!reaches) continue;
                    Vec3 at = context.live().site.world(Vec3.atBottomCenterOf(cell));
                    context.live().level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 1, at.z, 12, 0.3, 0.1, 0.3, 0);
                }
                if (reaches) context.live().sound(from, SoundEvents.BUCKET_EMPTY, 1, 1);
            }
        }

        private void bloom() {
            BlockPos from = marks.get(4 * SLUICES), to = marks.get(4 * SLUICES + 1);
            for (BlockPos cell : BlockPos.betweenClosed(from, to)) {
                BlockPos at = cell.immutable();
                context.live().set(at.below(), Blocks.MOSS_BLOCK.defaultBlockState());
                context.live().set(at, ((at.getX() + at.getZ()) % 2 == 0 ? Blocks.PINK_TULIP : Blocks.PINK_PETALS).defaultBlockState());
                Vec3 over = context.live().site.world(Vec3.atBottomCenterOf(at));
                context.live().level.sendParticles(ParticleTypes.HAPPY_VILLAGER, over.x, over.y + 0.5, over.z, 4, 0.3, 0.3, 0.3, 0);
            }
            context.live().sound(from, SoundEvents.BONE_MEAL_USE, 1.5f, 1);
        }

        @Override
        public void close() {
            for (int i = 0; i < 2 * SLUICES; i++) context.live().onClick(marks.get(i), null);
        }
    }
}
