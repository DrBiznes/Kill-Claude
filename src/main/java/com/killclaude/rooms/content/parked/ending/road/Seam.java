package com.killclaude.rooms.content.parked.ending.road;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Prop;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Volume;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A place that was built twice, once by Claude and once by Grok, and the line between the two versions (docs/FINALE.md §1a).
 * Both are drawn with the ordinary tools. When the line moves, only the slice it passes is written.
 */
final class Seam {
    /** One cell that differs between the two. */
    private record Cell(BlockPos pos, BlockState claude, BlockState grok) {}

    /**
     * Where it is and what is on both sides.
     *
     * @param axis      it moves along x or z
     * @param claudeLow Claude's side is the one with the smaller coordinates
     * @param box       of the whole room, blocks inclusive
     * @param start     where it stands in the authored level: cells below this are on the low side
     */
    static final class Plan {
        final Direction.Axis axis;
        final boolean claudeLow;
        final int x0, y0, z0, x1, y1, z1, start;
        private final List<List<Cell>> slices = new ArrayList<>();
        private final LongOpenHashSet differs = new LongOpenHashSet();

        Plan(Site site, Direction.Axis axis, boolean claudeLow, int[] box, int start, Consumer<Sculpt> claude, Consumer<Sculpt> grok) {
            this.axis = axis;
            this.claudeLow = claudeLow;
            this.x0 = box[0];
            this.y0 = box[1];
            this.z0 = box[2];
            this.x1 = box[3];
            this.y1 = box[4];
            this.z1 = box[5];
            this.start = start;
            Volume a = draw(site, claude), b = draw(site, grok);
            for (int at = low(); at <= high(); at++) {
                List<Cell> slice = new ArrayList<>();
                for (BlockPos p : axis == Direction.Axis.X ? BlockPos.betweenClosed(at, y0, z0, at, y1, z1) : BlockPos.betweenClosed(x0, y0, at, x1, y1, at)) {
                    BlockState one = a.at(p.getX(), p.getY(), p.getZ()), two = b.at(p.getX(), p.getY(), p.getZ());
                    if (one.isAir() && two.isAir()) continue;
                    // What is drawn here replaces nothing that both versions share.
                    if (!site.volume.isAir(p.getX(), p.getY(), p.getZ())) throw new IllegalStateException("A seam's room overlaps what stands at " + p.toShortString());
                    BlockState now = claudeAt(at, start) ? one : two;
                    if (!now.isAir()) site.volume.set(p.getX(), p.getY(), p.getZ(), now);
                    if (one == two) continue;
                    slice.add(new Cell(p.immutable(), one, two));
                    differs.add(p.asLong());
                }
                slices.add(slice);
            }
        }

        private Volume draw(Site site, Consumer<Sculpt> version) {
            Sculpt s = new Sculpt(new Volume(), site.sculpt.seed);
            version.accept(s);
            s.connect();
            int[] b = s.v.bounds();
            for (BlockPos p : BlockPos.betweenClosed(b[0], b[1], b[2], b[3], b[4], b[5])) {
                if (!s.v.isAir(p.getX(), p.getY(), p.getZ()) && !inside(p)) throw new IllegalStateException("Drawn outside the seam's room: " + p.toShortString());
            }
            return s.v;
        }

        int low() {
            return axis == Direction.Axis.X ? x0 : z0;
        }

        int high() {
            return axis == Direction.Axis.X ? x1 : z1;
        }

        boolean inside(BlockPos p) {
            return p.getX() >= x0 && p.getX() <= x1 && p.getY() >= y0 && p.getY() <= y1 && p.getZ() >= z0 && p.getZ() <= z1;
        }

        boolean claudeAt(int cell, int seam) {
            return cell < seam == claudeLow;
        }

        int most() {
            return slices.stream().mapToInt(List::size).max().orElse(0);
        }
    }

    /** How long it shows where it goes before it moves. */
    static final int NOTICE = 20;

    final Plan plan;
    private final LiveSite live;
    /** Cells below {@link #at} are on the low side; {@link #exact} is what players see, a fraction of a block on. */
    private int at;
    private double exact;
    private double goal;
    private int leaves;
    private @Nullable Prop sheet;

    Seam(LiveSite live, Plan plan) {
        this.live = live;
        this.plan = plan;
        this.at = plan.start;
        this.exact = this.goal = plan.start;
    }

    double exact() {
        return exact;
    }

    /** It has got to where it was sent. */
    boolean rests() {
        return exact == goal;
    }

    double goal() {
        return goal;
    }

    /** Whether this point, in the level's coordinates, is on Claude's side now. */
    boolean claude(Vec3 point) {
        // What sticks out of the room at its ends belongs to its last cell.
        return plan.claudeAt(Mth.clamp(Mth.floor(plan.axis == Direction.Axis.X ? point.x : point.z), plan.low(), plan.high()), at);
    }

    /** Whether this block is one that the seam can take away or put there. */
    boolean changes(BlockPos local) {
        return plan.differs.contains(local.asLong());
    }

    /** Sends it somewhere. It leaves after {@link #NOTICE} ticks. */
    void send(double to) {
        double next = Mth.clamp(to, plan.low(), plan.high() + 1);
        if (next == goal) return;
        goal = next;
        leaves = NOTICE;
        chime(0.7f);
    }

    /** @param speed blocks a tick */
    void tick(double speed) {
        if (sheet == null || sheet.gone()) show();
        if (leaves > 0) {
            leaves--;
            line(goal);
            if (leaves == 0 && !rests()) chime(1.2f);
        } else if (!rests()) {
            exact = goal > exact ? Math.min(goal, exact + speed) : Math.max(goal, exact - speed);
            int next = goal > exact ? Mth.floor(exact) : Mth.ceil(exact);
            while (at != next) step(next > at ? 1 : -1);
        }
        pose(1);
        line(exact);
    }

    void end() {
        if (sheet != null) sheet.discard();
        sheet = null;
    }

    private void step(int by) {
        int cell = by > 0 ? at : at - 1;
        at += by;
        if (cell < plan.low() || cell > plan.high()) return;
        boolean claude = plan.claudeAt(cell, at);
        for (Cell c : plan.slices.get(cell - plan.low())) live.set(c.pos(), claude ? c.claude() : c.grok());
        lift(cell);
    }

    /** Nobody is ever left inside a block: they come out on top of it. */
    private void lift(int cell) {
        AABB slice = plan.axis == Direction.Axis.X ? Site.box(cell, plan.y0, plan.z0, cell, plan.y1, plan.z1) : Site.box(plan.x0, plan.y0, cell, plan.x1, plan.y1, cell);
        for (LivingEntity one : live.level.getEntitiesOfClass(LivingEntity.class, live.site.world(slice), e -> !e.isSpectator())) {
            if (live.level.noBlockCollision(one, one.getBoundingBox().deflate(0.05))) continue;
            for (double up = 1; up <= plan.y1 - plan.y0 + 2; up++) {
                double y = Math.floor(one.getY()) + up;
                if (!live.level.noBlockCollision(one, one.getBoundingBox().move(0, y - one.getY(), 0))) continue;
                place(one, y);
                break;
            }
        }
    }

    private static void place(Entity one, double y) {
        if (one instanceof ServerPlayer player) player.teleportTo(player.getX(), y, player.getZ());
        else one.setPos(one.getX(), y, one.getZ());
        one.resetFallDistance();
    }

    // ---- To look at -----------------------------------------------------------------------------

    private void show() {
        sheet = Prop.block(live, "kc_seam", Blocks.WHITE_STAINED_GLASS.defaultBlockState(), home(), size());
    }

    private Vec3 home() {
        return new Vec3((plan.x0 + plan.x1 + 1) / 2.0, plan.y0 + 6, (plan.z0 + plan.z1 + 1) / 2.0);
    }

    private Vector3f size() {
        float thick = leaves > 0 ? 0.12f + 0.2f * (leaves % 6) / 6f : 0.12f, high = plan.y1 - plan.y0 + 1;
        return plan.axis == Direction.Axis.X ? new Vector3f(thick, high, plan.z1 - plan.z0 + 1) : new Vector3f(plan.x1 - plan.x0 + 1, high, thick);
    }

    private void pose(int ticks) {
        if (sheet == null) return;
        double half = size().x / 2;
        Vec3 corner = plan.axis == Direction.Axis.X ? new Vec3(exact - half, plan.y0, plan.z0) : new Vec3(plan.x0, plan.y0, exact - size().z / 2);
        sheet.pose(corner, new Quaternionf(), size(), ticks + 1);
    }

    /** Sparks along the floor, where it is or where it will be. */
    private void line(double where) {
        var random = live.level.random;
        for (int i = 0; i < 5; i++) {
            Vec3 spot = plan.axis == Direction.Axis.X ? new Vec3(where, LongWay.HIGH + 1.1, plan.z0 + random.nextDouble() * (plan.z1 - plan.z0 + 1))
                    : new Vec3(plan.x0 + random.nextDouble() * (plan.x1 - plan.x0 + 1), LongWay.HIGH + 1.1, where);
            Vec3 w = live.site.world(spot);
            live.level.sendParticles(ParticleTypes.END_ROD, w.x, w.y, w.z, 1, 0, 0.3, 0, 0.01);
        }
    }

    private void chime(float pitch) {
        live.sound(BlockPos.containing(plan.axis == Direction.Axis.X ? home().with(Direction.Axis.X, exact) : home().with(Direction.Axis.Z, exact)),
                net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 3f, pitch);
    }
}
