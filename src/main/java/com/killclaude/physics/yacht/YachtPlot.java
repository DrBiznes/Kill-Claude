package com.killclaude.physics.yacht;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

/** The sand yacht on a loop through dunes: three landings, six crests, and three crates to pull out of the sand. */
@PlaygroundStation
public final class YachtPlot extends BasicStation {
    private static final int WIDTH = 94, HEIGHT = 20, DEPTH = 74;
    public static final String OWNER = PlaygroundBuilder.OWNER + "/yacht";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final double[] LANDINGS = {0, 0.35, 0.69};
    /** Height of the deck at a landing, half the height of a crest over it, and about how long a wave is. */
    private static final double LOW = 3, CREST = 1.5, WAVE = 25;
    /** Level ground on either side of a landing. */
    private static final double LEVEL = 9;
    private static final double WAKE = 80, SLEEP = 110;

    private static int readyFor;

    public YachtPlot() {
        super("yacht", "SAND YACHT", District.PLOTS, 11, Blocks.YELLOW_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("ride", "Get on", "click the winch", this::aboard),
                StationButton.action("second", "Landing 2", "ring for it", p -> landing(p, 1)),
                StationButton.action("reset", "Reset", "yacht goes home", p -> reset(p.serverLevel())));
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    /** The loop, in the world. */
    public static Rut rut(Plot plot) {
        int count = 800;
        List<Vec3> flat = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double turn = Math.PI * 2 * i / count, wide = 1 + 0.035 * Math.cos(3 * turn);
            // Starts at the west end, going south.
            flat.add(new Vec3(-36 * wide * Math.cos(turn), 0, 26 * wide * Math.sin(turn)));
        }
        double[] along = new double[count + 1];
        for (int i = 0; i < count; i++) along[i + 1] = along[i] + flat.get(i).distanceTo(flat.get((i + 1) % count));
        double all = along[count];
        Vec3 start = Vec3.atBottomCenterOf(plot.at(9, 0, DEPTH / 2)), shift = start.subtract(flat.get(0));
        List<Vec3> line = new ArrayList<>();
        for (int i = 0; i < count; i++) line.add(flat.get(i).add(shift).add(0, height(along[i], all), 0));
        return new Rut(line, LANDINGS);
    }

    private static double height(double s, double all) {
        for (int i = 0; i < LANDINGS.length; i++) {
            double from = LANDINGS[i] * all + LEVEL, to = (i + 1 < LANDINGS.length ? LANDINGS[i + 1] : 1) * all - LEVEL;
            if (s <= from || s >= to) continue;
            long waves = Math.max(1, Math.round((to - from) / WAVE));
            return LOW + CREST * (1 - Math.cos(Math.PI * 2 * waves * (s - from) / (to - from)));
        }
        return LOW;
    }

    @Override
    public int version() {
        return 3;
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        Rut rut = rut(plot);
        Map<Long, Double> floor = rut.floor();
        dunes(level, plot, floor);
        for (int i = 0; i < LANDINGS.length; i++) dock(level, plot, rut, floor.keySet(), i);
        for (Buried what : buried(rut)) what.ground(rut, (pos, state) -> level.setBlock(pos, state, FLAGS));
    }

    /** One in the dip between each two crests, on the inside. Each takes more sail than the one before. */
    public static List<Buried> buried(Rut rut) {
        List<Buried> out = new ArrayList<>();
        for (int i = 0; i < LANDINGS.length; i++) {
            double to = i + 1 < LANDINGS.length ? LANDINGS[i + 1] : 1;
            out.add(new Buried("crate_" + (i + 1), (LANDINGS[i] + to) / 2 * rut.length(), false, i + 1));
        }
        return out;
    }

    /** Sand up to the rut, a bank along both sides that can be walked up, and down to the grass from there. */
    private static void dunes(ServerLevel level, Plot plot, Map<Long, Double> floor) {
        Map<Long, double[]> sand = new HashMap<>();
        ArrayDeque<long[]> open = new ArrayDeque<>();
        floor.forEach((column, y) -> {
            sand.put(column, new double[] {y - plot.origin().getY(), 0});
            open.add(new long[] {column >> 32, (int) (long) column});
        });
        while (!open.isEmpty()) {
            long[] at = open.poll();
            double[] here = sand.get(Rut.column((int) at[0], (int) at[1]));
            for (int[] way : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = (int) at[0] + way[0], z = (int) at[1] + way[1];
                if (!plot.box().isInside(x, plot.origin().getY(), z) || sand.containsKey(Rut.column(x, z))) continue;
                sand.put(Rut.column(x, z), new double[] {here[0], here[1] + 1});
                open.add(new long[] {x, z});
            }
        }
        sand.forEach((column, dune) -> {
            int x = (int) (column >> 32), z = (int) (long) column;
            int edge = Math.min(Math.min(x - plot.origin().getX(), plot.origin().getX() + WIDTH - 1 - x), Math.min(z - plot.origin().getZ(), plot.origin().getZ() + DEPTH - 1 - z));
            double bank = dune[1] == 0 ? 0 : Math.min(dune[1] * 0.5, 2) - Math.max(0, dune[1] - 6) * 0.4 + 0.5 * Mth.sin(x * 0.31f) * Mth.cos(z * 0.27f);
            double top = dune[1] == 0 ? dune[0] : Math.min(Math.max(0, dune[0] + bank), 0.5 + edge * 0.5);
            int full = Mth.floor(top);
            for (int y = 0; y < full; y++) level.setBlock(new BlockPos(x, plot.origin().getY() + y, z), y < full - 1 ? Blocks.SANDSTONE.defaultBlockState() : Blocks.SAND.defaultBlockState(), FLAGS);
            level.setBlock(new BlockPos(x, plot.origin().getY() - 1, z), Blocks.SAND.defaultBlockState(), FLAGS);
            if (top - full >= 0.5) level.setBlock(new BlockPos(x, plot.origin().getY() + full, z), Blocks.SANDSTONE_SLAB.defaultBlockState(), FLAGS);
        });
    }

    /** A jetty on the outside of the bend, level with the deck, with the bell. It stops where the yacht passes. */
    private static void dock(ServerLevel level, Plot plot, Rut rut, Set<Long> passes, int which) {
        double s = rut.landing(which);
        Vec3 at = rut.at(s), right = rut.right(s), ahead = new Vec3(right.z, 0, -right.x);
        BlockState wood = Blocks.SPRUCE_PLANKS.defaultBlockState();
        int top = Mth.floor(at.y + 0.01);
        for (double u = -3; u <= 3; u += 0.5) {
            for (double w = 3; w <= 6.4; w += 0.5) {
                Vec3 p = at.add(ahead.scale(u)).add(right.scale(w));
                if (passes.contains(Rut.column(Mth.floor(p.x), Mth.floor(p.z)))) continue;
                for (int y = plot.origin().getY(); y < top; y++) level.setBlock(BlockPos.containing(p.x, y, p.z), wood, FLAGS);
                for (int y = top; y < top + 4; y++) level.setBlock(BlockPos.containing(p.x, y, p.z), Blocks.AIR.defaultBlockState(), FLAGS);
            }
        }
        level.setBlock(bell(rut, which), Blocks.BELL.defaultBlockState(), FLAGS);
    }

    public static BlockPos bell(Rut rut, int which) {
        double s = rut.landing(which);
        Vec3 at = rut.at(s), right = rut.right(s), ahead = new Vec3(right.z, 0, -right.x);
        return BlockPos.containing(at.add(ahead.scale(2.6)).add(right.scale(5.6)).add(0, 0.1, 0));
    }

    // ---- The yacht

    private void aboard(ServerPlayer player) {
        reset(player.serverLevel());
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        plot.put(player, 10.5, LOW + 0.1, DEPTH / 2 + 0.5, 180);
        // Whoever was sailing a moment ago would otherwise fly on at that speed.
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
    }

    private void landing(ServerPlayer player, int which) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        Rut rut = rut(plot);
        double s = rut.landing(which);
        Vec3 at = rut.at(s).add(rut.right(s).scale(5)).subtract(Vec3.atLowerCornerOf(plot.origin()));
        plot.put(player, at.x, at.y + 0.1, at.z, (float) Math.toDegrees(-rut.yaw(s)));
    }

    /** The one on this plot, or null while nobody is near. */
    public static Yacht yacht(ServerLevel level) {
        List<UUID> here = PhysicsRegistry.bodies(level, OWNER);
        return here.isEmpty() ? null : Yacht.of(here.get(0));
    }

    private void reset(ServerLevel level) {
        PhysicsRegistry.remove(level, OWNER);
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        Rut rut = rut(plot);
        Yacht made = Yacht.launch(level, rut, OWNER);
        for (int i = 0; made != null && i < LANDINGS.length; i++) made.bell(bell(rut, i), i);
        List<Buried> what = buried(rut);
        for (Buried crate : what) {
            crate.flag(rut, (pos, state) -> level.setBlock(pos, state, FLAGS), true);
            crate.crate(rut, (pos, state) -> level.setBlock(pos, state, FLAGS));
        }
        if (made != null) made.buried(what, new Yacht.Digs() {
            @Override
            public void hooked(Buried crate) {
                crate.flag(rut, (pos, state) -> level.setBlock(pos, state, FLAGS), false);
            }

            @Override
            public void home(Buried crate, Vec3 at) {
                // Out here there is nothing to win: only what it looks like.
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, at.x, at.y + 1, at.z, 30, 1, 1, 1, 0);
            }
        });
        readyFor = 0;
    }

    /** As with the toys: not saved with the world, built when someone comes and gone when they leave. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        Vec3 middle = Vec3.atCenterOf(plot.at(WIDTH / 2, 0, DEPTH / 2));
        double near = level.players().stream().mapToDouble(p -> p.position().distanceTo(middle)).min().orElse(1e9);
        List<UUID> here = PhysicsRegistry.bodies(level, OWNER);
        SableBridge.removeStrays(level, Yacht.name(OWNER), Set.copyOf(here));
        if (near > SLEEP) {
            PhysicsRegistry.remove(level, OWNER);
            readyFor = 0;
        } else if (near < WAKE && here.isEmpty() && ++readyFor >= 3) {
            reset(level);
        }
    }
}
