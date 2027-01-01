package com.killclaude.subagent.quest;

import com.killclaude.rooms.level.Site;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentModule;
import com.killclaude.subagent.SubagentSkin;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The first quest of all (docs/SUBAGENTS.md §4): the Fork split into four and three of it ran off to hide under the cherry trees.
 * Each one somebody walks up to hops back. Nothing is clicked and nothing can go wrong.
 */
final class ForkQuest implements Quest {
    static final int FLOURISH = 45 * 20;
    /** This near and it is found. */
    private static final double FOUND = 2.2;
    private static final double THERE = 64;
    /** How often one that hides gives itself away. */
    private static final int CALLS = 60;

    @Override
    public SubagentKind kind() {
        return SubagentKind.FORK;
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
    public QuestRun start(QuestContext context) {
        return new Played(context);
    }

    private static final class Played implements QuestRun {
        private static final DustParticleOptions LIME = new DustParticleOptions(new Vector3f(0.55f, 0.95f, 0.25f), 1.1f);

        private final QuestContext context;
        /** Where each of the three hides, in the level's own coordinates. */
        private final List<BlockPos> hides;
        private final @Nullable SubagentEntity[] little = new SubagentEntity[3];
        private final boolean[] found = new boolean[3];
        private int count, ticks;
        private long first;
        private boolean closed;

        Played(QuestContext context) {
            this.context = context;
            Site.Quest spot = context.spot();
            hides = spot.marks();
        }

        @Override
        public void put() {}

        @Override
        public void tick(List<ServerPlayer> here) {
            if (closed) return;
            ticks++;
            for (int i = 0; i < hides.size(); i++) {
                Vec3 at = found[i] ? beside(i) : at(hides.get(i));
                boolean near = here.stream().anyMatch(player -> player.position().distanceTo(at) < THERE);
                if (little[i] != null && little[i].isRemoved()) little[i] = null;
                if (little[i] == null && near) little[i] = arrive(at);
                if (found[i]) continue;
                for (ServerPlayer player : here) {
                    Vec3 off = player.position().subtract(at);
                    if (off.horizontalDistance() < FOUND && Math.abs(off.y) < 2) {
                        find(i, player);
                        break;
                    }
                }
                if (closed) return;
                // It can't keep still: a squeak and a puff of lime over where it is.
                if (!found[i] && near && (ticks + i * CALLS / 3) % CALLS == 0) {
                    context.live().level.sendParticles(LIME, at.x, at.y + 1.6, at.z, 10, 0.2, 0.4, 0.2, 0);
                    context.live().sound(hides.get(i), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 1.2f, 1.8f);
                }
            }
        }

        @Override
        public void asked(ServerPlayer player) {
            tell(player);
        }

        private void tell(ServerPlayer player) {
            player.displayClientMessage(Component.translatable("killclaude.quest.fork.found", count), true);
        }

        private void find(int i, ServerPlayer player) {
            found[i] = true;
            if (count++ == 0) first = context.live().level.getGameTime();
            Vec3 was = at(hides.get(i));
            context.live().level.sendParticles(ParticleTypes.POOF, was.x, was.y + 0.3, was.z, 8, 0.2, 0.2, 0.2, 0.02);
            context.live().sound(hides.get(i), SoundEvents.NOTE_BLOCK_CHIME.value(), 1, 0.8f + count * 0.3f);
            if (little[i] != null) {
                Vec3 to = beside(i);
                little[i].setPos(to);
                context.live().level.sendParticles(LIME, to.x, to.y + 0.4, to.z, 10, 0.2, 0.2, 0.2, 0);
            }
            tell(player);
            if (count == hides.size()) context.done(player, context.live().level.getGameTime() - first <= FLOURISH);
        }

        /** Where a found one waits: in a row before the big one. */
        private Vec3 beside(int i) {
            return at(context.spot().home()).add((i - 1) * 0.8, 0, 1.1);
        }

        private Vec3 at(BlockPos local) {
            return context.live().site.world(Vec3.atBottomCenterOf(local));
        }

        private SubagentEntity arrive(Vec3 at) {
            SubagentEntity one = new SubagentEntity(SubagentModule.SUBAGENT.get(), context.live().level);
            one.look(SubagentKind.FORK, SubagentSkin.CLAY);
            one.getAttribute(Attributes.SCALE).setBaseValue(0.6);
            one.setNoAi(true);
            one.addTag(Site.RUN_TAG);
            one.moveTo(at.x, at.y, at.z, 0, 0);
            context.live().level.addFreshEntity(one);
            return one;
        }

        @Override
        public void close() {
            closed = true;
            for (int i = 0; i < little.length; i++) {
                if (little[i] == null) continue;
                context.live().level.sendParticles(ParticleTypes.POOF, little[i].getX(), little[i].getY() + 0.3, little[i].getZ(), 6, 0.2, 0.2, 0.2, 0.02);
                little[i].discard();
                little[i] = null;
            }
        }
    }
}
