package com.killclaude.physics.sled;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The sled on a run of its own, on trestles: a tow, a long bend, two turns back on itself, two jumps and three gates. No board any more: the loose sled has it now, and the tests still use this run. */
public final class SledPlot extends BasicStation {
    private static final int WIDTH = 106, HEIGHT = 46, DEPTH = 122;
    public static final String OWNER = PlaygroundBuilder.OWNER + "/sled";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final double RADIUS = 15;
    private static final double WAKE = 100, SLEEP = 130;
    /** Straight pieces and bends from the bottom station on, going south: {length} or {degrees to the left}. */
    private static final double[][] WAY = {{66}, {90}, {60}, {90}, {33}, {180}, {12}, {-180}, {54}, {180}, {9}};
    private static final Course COURSE = new Course(3, 30, 66 + 15 * Math.PI / 2 + 8, 6, 89,
            new double[][] {{0, 1}, {0.03, 1}, {0.24, 0.68}, {0.3, 0.68}, {0.46, 0.42}, {0.56, 0.38}, {0.65, 0.22}, {0.71, 0.22}, {0.92, 0}, {1, 0}},
            new double[][] {{184, 2.8, 7}, {320, 2.8, 7}});

    private static int readyFor;

    public SledPlot() {
        super("sled", "SLED RUN", District.PLOTS, 9, Blocks.BLUE_ICE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("ride", "Get on", "ring its bell", this::aboard),
                StationButton.action("top", "The top", "ring for it", this::top),
                StationButton.action("reset", "Reset", "sled goes home", p -> reset(p.serverLevel())));
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    /** The way, in the world. */
    public static Rut rut(Plot plot) {
        List<Vec3> flat = new ArrayList<>();
        double x = 0, z = 0, yaw = 0;
        flat.add(Vec3.ZERO);
        for (int i = 0; i < WAY.length; i++) {
            boolean bend = i % 2 == 1;
            double length = bend ? Math.toRadians(Math.abs(WAY[i][0])) * RADIUS : WAY[i][0];
            int steps = (int) Math.ceil(length * 2);
            for (int k = 0; k < steps; k++) {
                double turn = bend ? Math.toRadians(WAY[i][0]) / steps : 0;
                yaw += turn / 2;
                x += Math.sin(yaw) * length / steps;
                z += Math.cos(yaw) * length / steps;
                yaw += turn / 2;
                flat.add(new Vec3(x, 0, z));
            }
        }
        // What is left between the last point and the first is spread over the way.
        Vec3 off = flat.removeLast(), start = Vec3.atBottomCenterOf(plot.at(9, 0, 34));
        List<Vec3> closed = new ArrayList<>();
        for (int i = 0; i < flat.size(); i++) closed.add(flat.get(i).subtract(off.scale((double) i / flat.size())).add(start));
        return new Course(start.y + COURSE.low(), start.y + COURSE.high(), COURSE.top(), COURSE.upFrom(), COURSE.upTo(), COURSE.falls(), COURSE.drops()).rut(closed);
    }

    /** On the outside of three bends, so that leaning into the pull rings them: both of the first two turns, and the last. */
    public static List<Trough.Gate> gates(Rut rut) {
        List<Trough.Gate> out = new ArrayList<>();
        double from = rut.landing(Sledding.TOP);
        for (double s = from; s < rut.length(); s += 0.5) {
            // Two thirds round a half turn.
            double turned = Math.abs(turned(rut, s));
            if (turned < Math.toRadians(100) || !out.isEmpty() && s - out.getLast().at() < 40) continue;
            out.add(new Trough.Gate(s, rut.bend(s) < 0));
        }
        return out;
    }

    /** How far it has turned over the last 30 blocks. */
    private static double turned(Rut rut, double s) {
        double sum = 0;
        for (double back = 0; back < 30; back += 0.5) sum += rut.bend(s - back) * 0.5;
        return sum;
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        Rut rut = rut(plot);
        Trough.build(rut, gates(rut), 2, (pos, state) -> {
            if (plot.box().isInside(pos)) level.setBlock(pos, state, FLAGS);
        });
        for (double s = 0; s < rut.length(); s += 9) trestle(level, plot, rut, s);
        for (int landing = Sledding.BOTTOM; landing <= Sledding.TOP; landing++) station(level, plot, rut, landing);
    }

    private static void trestle(ServerLevel level, Plot plot, Rut rut, double s) {
        Vec3 at = rut.at(s), right = rut.right(s);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 foot = at.add(right.scale(side * 3.2));
            for (int y = plot.origin().getY(); y < at.y - 2; y++) {
                BlockPos pos = BlockPos.containing(foot.x, y, foot.z);
                if (level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), FLAGS);
            }
        }
    }

    /** Planks level with the sled on its right, stairs down from them, and the bell. The wall is open there. */
    private static void station(ServerLevel level, Plot plot, Rut rut, int landing) {
        double s = rut.landing(landing);
        Vec3 at = rut.at(s), right = rut.right(s), ahead = new Vec3(right.z, 0, -right.x);
        Set<Long> passes = rut.floor(Trough.HALF_LONG, 2.2, 0, 0).keySet();
        BlockState wood = Blocks.SPRUCE_PLANKS.defaultBlockState();
        int top = Mth.floor(at.y + 0.01);
        for (double u = -3; u <= 3; u += 0.5) for (double w = 2; w <= 8; w += 0.5) {
            Vec3 p = at.add(ahead.scale(u)).add(right.scale(w));
            BlockPos pos = BlockPos.containing(p.x, top - 1, p.z);
            if (!plot.box().isInside(pos) || passes.contains(Rut.column(pos.getX(), pos.getZ()))) continue;
            level.setBlock(pos, wood, FLAGS);
            for (int y = 1; y <= 4; y++) level.setBlock(pos.above(y), Blocks.AIR.defaultBlockState(), FLAGS);
        }
        level.setBlock(bell(rut, landing), Blocks.BELL.defaultBlockState(), FLAGS);
    }

    public static BlockPos bell(Rut rut, int landing) {
        double s = rut.landing(landing);
        Vec3 right = rut.right(s), ahead = new Vec3(right.z, 0, -right.x);
        return BlockPos.containing(rut.at(s).add(ahead.scale(2.6)).add(right.scale(5.6)).add(0, 0.1, 0));
    }

    // ---- The sled

    private void aboard(ServerPlayer player) {
        reset(player.serverLevel());
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        put(player, plot, 0, 0);
    }

    private void top(ServerPlayer player) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot != null) put(player, plot, Sledding.TOP, 4.5);
    }

    private static void put(ServerPlayer player, Plot plot, int landing, double right) {
        Rut rut = rut(plot);
        double s = rut.landing(landing);
        Vec3 at = rut.at(s).add(rut.right(s).scale(right)).subtract(Vec3.atLowerCornerOf(plot.origin()));
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        plot.put(player, at.x, at.y + 0.1, at.z, (float) Math.toDegrees(-rut.yaw(s)));
    }

    /** The one on this plot, or null while nobody is near. */
    public static Sled sled(ServerLevel level) {
        List<UUID> here = PhysicsRegistry.bodies(level, OWNER);
        return here.isEmpty() ? null : Sled.of(here.get(0));
    }

    private void reset(ServerLevel level) {
        PhysicsRegistry.remove(level, OWNER);
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        Rut rut = rut(plot);
        Sled made = Sled.launch(level, rut, gates(rut), OWNER);
        for (int i = Sledding.BOTTOM; made != null && i <= Sledding.TOP; i++) made.station(bell(rut, i), i);
        readyFor = 0;
    }

    /** As with the toys: not saved with the world, built when someone comes and gone when they leave. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        Vec3 middle = Vec3.atCenterOf(plot.at(WIDTH / 2, 0, DEPTH / 2));
        double near = level.players().stream().mapToDouble(p -> p.position().distanceTo(middle)).min().orElse(1e9);
        List<UUID> here = PhysicsRegistry.bodies(level, OWNER);
        SableBridge.removeStrays(level, Sled.name(OWNER), Set.copyOf(here));
        if (near > SLEEP) {
            PhysicsRegistry.remove(level, OWNER);
            readyFor = 0;
        } else if (near < WAKE && here.isEmpty() && ++readyFor >= 3) {
            reset(level);
        }
    }
}
