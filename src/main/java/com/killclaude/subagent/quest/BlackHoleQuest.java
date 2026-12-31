package com.killclaude.subagent.quest;

import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.subagent.SubagentKind;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Everything in one place (docs/SUBAGENTS.md §4): six marbles are pushed into its pit, which takes each one as it drops in. The
 * flourish is that none was ever put back and none left the floor of the hollow.
 *
 * <p>Marks: the pit, six places for the marbles, the block that puts them back.
 */
final class BlackHoleQuest implements Quest {
    private static final int MARBLES = 6;
    private static final Block[] GLASS = {Blocks.RED_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS,
            Blocks.LIME_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS};
    /** How far from the pit's middle still counts as the pit, as the floor, and as worth leaving out there. */
    private static final double PIT = 3, FLOOR = 10.5, LOST = 16;
    private static final double THERE = 48, GONE = 60;

    @Override
    public SubagentKind kind() {
        return SubagentKind.BLACK_HOLE;
    }

    @Override
    public String world() {
        return "sandbox";
    }

    @Override
    public boolean ready() {
        return true;
    }

    @Override
    public Set<Block> clicks() {
        return Set.of(Blocks.PEARLESCENT_FROGLIGHT);
    }

    @Override
    public QuestRun start(QuestContext context) {
        return new Played(context);
    }

    private static final class Played implements QuestRun {
        private final QuestContext context;
        private final LiveSite live;
        private final List<BlockPos> marks;
        private final BlockPos pit, reset;
        private final boolean[] eaten = new boolean[MARBLES], out = new boolean[MARBLES], moved = new boolean[MARBLES];
        private boolean clean = true, over;
        private int ticks;

        Played(QuestContext context) {
            this.context = context;
            this.live = context.live();
            this.marks = context.spot().marks();
            pit = marks.getFirst();
            reset = marks.get(MARBLES + 1);
        }

        @Override
        public void put() {
            live.onClick(reset, player -> {
                if (over) return;
                live.sound(reset, SoundEvents.NOTE_BLOCK_CHIME.value(), 1, 0.7f);
                putAway();
            });
        }

        @Override
        public void tick(List<ServerPlayer> here) {
            if (over) return;
            ticks++;
            Vec3 middle = Vec3.atBottomCenterOf(live.site.world(pit));
            double near = here.stream().mapToDouble(player -> player.position().distanceTo(middle)).min().orElse(Double.MAX_VALUE);
            if (near > GONE) {
                putAway();
                return;
            }
            boolean any = false;
            for (boolean one : out) any |= one;
            if (near > THERE && !any || !live.level.isPositionEntityTicking(live.site.world(pit))) return;
            int count = 0;
            for (int i = 0; i < MARBLES; i++) {
                if (eaten[i]) {
                    count++;
                    continue;
                }
                BlockPos home = marks.get(i + 1);
                UUID id = live.bodyId(name(i));
                Vec3 at = id == null ? null : SableBridge.position(live.level, id);
                if (at == null) {
                    out[i] = live.putBody(name(i), live.site.world(home), GLASS[i].defaultBlockState(), 1);
                    continue;
                }
                Vec3 local = at.subtract(Vec3.atLowerCornerOf(live.site.origin));
                double far = Math.hypot(local.x - pit.getX() - 0.5, local.z - pit.getZ() - 0.5);
                moved[i] = local.distanceTo(Vec3.atCenterOf(home)) > 0.6;
                // The floor of the hollow is one over the pit's.
                if (far > FLOOR || local.y > pit.getY() + 4.5) clean = false;
                if (far < PIT && local.y < pit.getY() + 0.9) {
                    count++;
                    eat(i, at);
                } else if (far > LOST || local.y < pit.getY() - 3) {
                    clean = false;
                    live.dropBody(name(i));
                }
            }
            if (ticks % 4 == 0) live.level.sendParticles(ParticleTypes.PORTAL, middle.x, middle.y + 1.2, middle.z, 3 + count * 2, 0.6, 0.3, 0.6, 0.4);
            if (count < MARBLES) return;
            ServerPlayer who = here.stream().min(Comparator.comparingDouble(player -> player.position().distanceTo(middle))).orElse(null);
            if (who == null) return;
            over = true;
            context.done(who, clean);
        }

        private void eat(int i, Vec3 at) {
            eaten[i] = true;
            out[i] = false;
            live.dropBody(name(i));
            int count = 0;
            for (boolean one : eaten) if (one) count++;
            live.level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 40, 0.2, 0.2, 0.2, 0.3);
            live.sound(pit, SoundEvents.NOTE_BLOCK_BELL.value(), 1.5f, 0.6f + count * 0.15f);
        }

        private static String name(int i) {
            return "black_hole_" + i;
        }

        /** Every marble that is out goes back to its place. One that somebody had moved counts as put back. */
        private void putAway() {
            for (int i = 0; i < MARBLES; i++) {
                if (!out[i]) continue;
                if (moved[i]) clean = false;
                out[i] = moved[i] = false;
                live.dropBody(name(i));
            }
        }

        @Override
        public void close() {
            over = true;
            live.onClick(reset, null);
            putAway();
        }
    }
}
