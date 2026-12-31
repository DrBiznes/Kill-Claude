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
 * A launcher (docs/SUBAGENTS.md §4): an iron block is shoved off a deck onto the raised half of a seesaw, and the rocket on the
 * other end flies. How far from the hinge the block comes down is how far the rocket goes; the white ring is the flourish.
 *
 * <p>Marks: the hinge, the block's place, the rocket's place, the target, the block that puts it all back.
 */
final class RocketQuest implements Quest {
    private static final String PLANK = "rocket_plank", WEIGHT = "rocket_weight", ROCKET = "rocket_rocket";
    /** Blocks of flight from the hinge: so much, and so much more for each block the iron lies from it. */
    private static final double SHORTEST = 4, PER_BLOCK = 5;
    /** The arm that lands on the white ring, how far off that still counts, and the least that launches at all. */
    private static final double BEST = 2, NEAR_ENOUGH = 0.3, LEAST = 0.6;
    private static final int FLIGHT = 32, HIGH = 7;
    /** Somebody this near and its loose things are there; further than the second they are put away. */
    private static final double THERE = 48, GONE = 60;

    @Override
    public SubagentKind kind() {
        return SubagentKind.ROCKET;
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
        return Set.of(Blocks.OCHRE_FROGLIGHT);
    }

    @Override
    public QuestRun start(QuestContext context) {
        return new Played(context);
    }

    private static final class Played implements QuestRun {
        private final QuestContext context;
        private final LiveSite live;
        private final BlockPos hinge, weight, rocket, reset;
        /** Ticks each loose thing has been where it is of no use. */
        private int weightLost, rocketLost;
        private boolean out, over;
        private int flown = -1;
        private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;
        private boolean onTarget;
        private @Nullable ServerPlayer shover;

        Played(QuestContext context) {
            this.context = context;
            this.live = context.live();
            List<BlockPos> marks = context.spot().marks();
            hinge = marks.get(0);
            weight = marks.get(1);
            rocket = marks.get(2);
            reset = marks.get(4);
        }

        @Override
        public void put() {
            live.onClick(reset, player -> {
                if (over || flown >= 0) return;
                live.sound(reset, SoundEvents.NOTE_BLOCK_CHIME.value(), 1, 0.7f);
                putAway();
                live.resetBodies(PLANK);
            });
        }

        @Override
        public void tick(List<ServerPlayer> here) {
            if (over) return;
            if (flown >= 0) {
                fly(here);
                return;
            }
            Vec3 middle = Vec3.atCenterOf(live.site.world(hinge));
            double near = here.stream().mapToDouble(player -> player.position().distanceTo(middle)).min().orElse(Double.MAX_VALUE);
            if (near > GONE) {
                putAway();
                return;
            }
            if (near > THERE && !out || live.bodyId(PLANK) == null || !live.level.isPositionEntityTicking(live.site.world(weight))) return;
            Vec3 iron = where(WEIGHT);
            if (iron == null) {
                out |= live.putBody(WEIGHT, live.site.world(weight), Blocks.IRON_BLOCK.defaultBlockState(), 2.5);
                weightLost = 0;
            }
            Vec3 payload = where(ROCKET);
            if (payload == null) {
                out |= live.putBody(ROCKET, live.site.world(rocket), Blocks.RED_GLAZED_TERRACOTTA.defaultBlockState(), 0.6);
                rocketLost = 0;
            }
            if (iron == null || payload == null) return;
            // Heights count from the sand the whole thing stands on, a block under the hinge.
            double ground = hinge.getY() - 1;
            Vec3 local = local(iron);
            double arm = hinge.getX() + 0.5 - local.x;
            boolean offDeck = local.y < weight.getY() + 0.2, up = local.y > ground + 0.9, overPlank = Math.abs(local.z - hinge.getZ() - 0.5) < 0.8;
            if (offDeck && up && overPlank && arm >= LEAST && arm <= 4) {
                launch(here, payload, arm);
                return;
            }
            // Down in the sand, or gone off somewhere: it comes back.
            weightLost = !up || local.distanceTo(Vec3.atCenterOf(weight)) > 14 ? weightLost + 1 : 0;
            if (weightLost > 60) live.dropBody(WEIGHT);
            Vec3 seat = local(payload);
            rocketLost = seat.y < ground - 1 || seat.distanceTo(Vec3.atCenterOf(rocket)) > 4 ? rocketLost + 1 : 0;
            if (rocketLost > 40) live.dropBody(ROCKET);
        }

        private void launch(List<ServerPlayer> here, Vec3 payload, double arm) {
            onTarget = Math.abs(arm - BEST) <= NEAR_ENOUGH;
            from = payload;
            to = live.site.world(new Vec3(hinge.getX() + 0.5 + SHORTEST + PER_BLOCK * arm, hinge.getY() - 0.5, hinge.getZ() + 0.5));
            shover = here.stream().min(Comparator.comparingDouble(player -> player.position().distanceTo(from))).orElse(null);
            flown = 0;
            UUID id = live.bodyId(ROCKET);
            if (id != null) SableBridge.harmless(id, true);
            live.sound(rocket, SoundEvents.FIREWORK_ROCKET_LAUNCH, 3, 0.8f);
        }

        /** Along an arc of our own, so that it comes down where the arm said, whatever the plank did to it. */
        private void fly(List<ServerPlayer> here) {
            UUID id = live.bodyId(ROCKET);
            Vec3 at = where(ROCKET);
            if (flown < FLIGHT && id != null && at != null) {
                double t = ++flown / (double) FLIGHT;
                Vec3 next = from.lerp(to, t).add(0, HIGH * 4 * t * (1 - t), 0);
                SableBridge.steer(live.level, id, next.subtract(at).scale(20), 1, true, 0.3);
                live.level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 4, 0.15, 0.15, 0.15, 0.02);
                live.level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 2, 0.1, 0.1, 0.1, 0.01);
                return;
            }
            if (flown == FLIGHT) {
                flown++;
                live.level.sendParticles(ParticleTypes.FIREWORK, to.x, to.y + 0.5, to.z, onTarget ? 60 : 15, 0.3, 0.3, 0.3, 0.15);
                live.level.playSound(null, to.x, to.y, to.z, onTarget ? SoundEvents.FIREWORK_ROCKET_TWINKLE : SoundEvents.FIREWORK_ROCKET_BLAST, net.minecraft.sounds.SoundSource.BLOCKS, 3, 1);
            }
            ServerPlayer who = shover != null && here.contains(shover) ? shover : here.isEmpty() ? null : here.getFirst();
            if (who == null) return;
            over = true;
            context.done(who, onTarget);
        }

        private @Nullable Vec3 where(String body) {
            UUID id = live.bodyId(body);
            return id == null ? null : SableBridge.position(live.level, id);
        }

        private Vec3 local(Vec3 world) {
            return world.subtract(Vec3.atLowerCornerOf(live.site.origin));
        }

        private void putAway() {
            if (!out) return;
            out = false;
            live.dropBody(WEIGHT);
            live.dropBody(ROCKET);
        }

        @Override
        public void close() {
            over = true;
            live.onClick(reset, null);
            // Not at once: whoever watched it land wants to see it lie there.
            live.after(100, this::putAway);
        }
    }
}
