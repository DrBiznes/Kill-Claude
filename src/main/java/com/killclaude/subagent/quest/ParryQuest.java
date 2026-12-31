package com.killclaude.subagent.quest;

import com.killclaude.rooms.content.fine_print.InkBlotEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.subagent.SubagentKind;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * docs/SUBAGENTS.md §4: a paper catapult flings ink at whoever stands on the mat. Hit five blots back in a row; five without one
 * miss at all is the flourish. Marks: the catapult's muzzle, the middle of the mat.
 */
final class ParryQuest implements Quest {
    static final int NEEDED = 5;
    /** The catapult creaks this long before a blot leaves it, and rests this long after one is gone. */
    static final int WARNS = 16, RESTS = 14;
    /** Blocks a tick: 7 a second, in the range of an enemy's shot. */
    private static final double SPEED = 0.35;
    /** How near the mat somebody has to be, how far past it a blot flies, and how near a body counts as hit by it. */
    private static final double ON_MAT = 2.8, PAST = 2.5, BODY = 0.55;

    @Override
    public SubagentKind kind() {
        return SubagentKind.PARRY;
    }

    @Override
    public String world() {
        return "fine_print";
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
        private final QuestContext context;
        private Vec3 muzzle, mat;
        private @Nullable InkBlotEntity blot;
        /** Where the blot in the air started and is going, and how far along it is, 0 to 1. */
        private Vec3 from, to;
        private double along;
        private boolean back, missed, closed;
        /** Ticks until the next blot leaves; below {@link #WARNS} it creaks. */
        private int wait = WARNS + RESTS;
        private int streak;
        private @Nullable ServerPlayer lastStruck;

        Played(QuestContext context) {
            this.context = context;
        }

        @Override
        public void put() {
            LiveSite live = context.live();
            muzzle = live.site.world(Vec3.atCenterOf(context.spot().marks().get(0)));
            mat = live.site.world(Vec3.atBottomCenterOf(context.spot().marks().get(1)));
        }

        @Override
        public void tick(List<ServerPlayer> here) {
            if (closed) return;
            if (blot != null && blot.isRemoved()) blot = null;
            ServerPlayer at = here.stream().filter(this::onMat).findFirst().orElse(null);
            if (blot != null) {
                fly(here);
                return;
            }
            // Nobody on the mat: it waits, and the row starts again. That is no miss.
            if (at == null) {
                wait = WARNS + RESTS;
                streak = 0;
                return;
            }
            wait--;
            if (wait == WARNS) sound(muzzle, SoundEvents.WOODEN_TRAPDOOR_OPEN, 1.2f, 0.6f);
            if (wait < WARNS && wait % 3 == 0) context.live().level.sendParticles(ParticleTypes.SQUID_INK, muzzle.x, muzzle.y, muzzle.z, 3, 0.2, 0.2, 0.2, 0.01);
            if (wait <= 0) fling(at);
        }

        private boolean onMat(ServerPlayer player) {
            return Math.hypot(player.getX() - mat.x, player.getZ() - mat.z) <= ON_MAT && Math.abs(player.getY() - mat.y) <= 3;
        }

        /** At where they stand now: whoever steps aside lets it fly past, and that is a miss. */
        private void fling(ServerPlayer at) {
            Vec3 chest = at.position().add(0, 1.1, 0);
            from = muzzle;
            to = chest.add(chest.subtract(muzzle).multiply(1, 0, 1).normalize().scale(PAST));
            along = 0;
            back = false;
            blot = InkBlotEntity.fling(context.live().level, from);
            sound(muzzle, SoundEvents.SNOWBALL_THROW, 1.4f, 0.7f);
        }

        private void fly(List<ServerPlayer> here) {
            if (!back && blot.struck() != null) {
                lastStruck = blot.struck();
                struck(here);
                if (blot == null) return;
            }
            double length = from.distanceTo(to);
            along += (back ? SPEED * 2.5 : SPEED) / Math.max(1, length);
            Vec3 now = from.lerp(to, Math.min(1, along)).add(0, Math.sin(Math.PI * Math.min(1, along)) * (back ? 1.5 : 0.7), 0);
            blot.moveMiddle(now);
            context.live().level.sendParticles(ParticleTypes.SQUID_INK, now.x, now.y, now.z, 1, 0.05, 0.05, 0.05, 0);
            if (!back && here.stream().anyMatch(player -> player.getBoundingBox().inflate(BODY).contains(now))) {
                miss(here, now);
            } else if (along >= 1) {
                if (back) gone(now);
                else miss(here, now);
            }
        }

        private void struck(List<ServerPlayer> here) {
            streak++;
            sound(blot.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2f, 0.8f + streak * 0.15f);
            here.forEach(player -> player.displayClientMessage(Component.translatable("killclaude.quest.parry.streak", streak, NEEDED), true));
            if (streak >= NEEDED) {
                gone(blot.position());
                context.done(lastStruck, !missed);
                return;
            }
            // Back where it came from.
            back = true;
            from = blot.getBoundingBox().getCenter();
            to = muzzle;
            along = 0;
        }

        private void miss(List<ServerPlayer> here, Vec3 at) {
            missed = true;
            if (streak > 0) here.forEach(player -> player.displayClientMessage(Component.translatable("killclaude.quest.parry.miss"), true));
            streak = 0;
            gone(at);
        }

        private void gone(Vec3 at) {
            context.live().level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y, at.z, 14, 0.2, 0.2, 0.2, 0.05);
            sound(at, SoundEvents.SLIME_SQUISH, 1f, 0.8f);
            blot.discard();
            blot = null;
            wait = WARNS + RESTS;
        }

        private void sound(Vec3 at, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
            context.live().level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
        }

        @Override
        public void close() {
            closed = true;
            if (blot != null) blot.discard();
            blot = null;
        }
    }
}
