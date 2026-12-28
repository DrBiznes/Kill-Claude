package com.killclaude.physics.slide;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.slide.Chute.Kind;
import com.killclaude.physics.slide.Chute.Point;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The loose sled on a run of its own, in the air: a drop, two jumps, a stretch without edges, speed strips and snowballs to run over. */
@PlaygroundStation
public final class SlidePlot extends BasicStation {
    private static final int WIDTH = 106, HEIGHT = 62, DEPTH = 122;
    public static final String OWNER = PlaygroundBuilder.OWNER + "/slide";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final double WAKE = 100, SLEEP = 130;

    /** From the plot's corner. */
    public static final Chute CHUTE = new Chute(List.of(
            new Point(12, 52, 4, 6), new Point(12, 52, 16, 6), new Point(12, 46, 30, 5.5), new Point(12, 41, 42, 5.5, Kind.BOOST), new Point(12, 39.5, 52, 5.5), new Point(12, 40.6, 61, 5.5, Kind.GAP),
            new Point(12, 36, 73, 6.5), new Point(15, 28.5, 91, 6.5), new Point(28, 25.5, 105, 6.5), new Point(45, 24, 103, 6), new Point(55, 22.4, 89, 5.5), new Point(55, 20.8, 74, 5, Kind.OPEN),
            new Point(59, 19.2, 58, 4.5, Kind.OPEN), new Point(51, 17.8, 42, 4.5, Kind.OPEN), new Point(53, 16.6, 26, 5, Kind.OPEN), new Point(62, 15.8, 12, 6), new Point(78, 15.2, 8, 6), new Point(91, 14.6, 18, 6),
            new Point(94, 13.4, 34, 5.5, Kind.BOOST), new Point(94, 12.6, 46, 5.5), new Point(94, 13.9, 55, 5.5, Kind.GAP), new Point(94, 9.5, 68, 6.5), new Point(92, 4.4, 90, 6.5), new Point(77, 3.4, 106, 6.5),
            new Point(58, 3, 110, 6), new Point(40, 2.6, 110, 6), new Point(20, 2.5, 110, 6)));
    /** Along, to the right, up. */
    private static final List<Vec3> SNOWBALLS = snowballs();

    private static int readyFor;

    public SlidePlot() {
        super("sled", "SLED RUN", District.PLOTS, 9, Blocks.BLUE_ICE);
    }

    private static List<Vec3> snowballs() {
        List<Vec3> out = new ArrayList<>();
        double from = CHUTE.nearest(new Vec3(45, 24, 103), -1);
        for (int row = 0; row < 3; row++) for (int i = 0; i <= row; i++) out.add(new Vec3(from + row * 2, (i - row / 2.0) * 1.6, 0));
        double man = CHUTE.nearest(new Vec3(78, 15.2, 8), -1);
        for (int up = 0; up < 2; up++) out.add(new Vec3(man, 1.5, up));
        return out;
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("ride", "Get on", "A and D steer, space hops", this::aboard),
                StationButton.action("end", "The end", "watch them come in", this::end),
                StationButton.action("reset", "Reset", "sleds go to the top", p -> reset(p.serverLevel())));
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    public static Chute chute(Plot plot) {
        return CHUTE.moved(Vec3.atLowerCornerOf(plot.origin()));
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        chute(plot).build(1, 7, (pos, state) -> {
            if (plot.box().isInside(pos)) level.setBlock(pos, state, FLAGS);
        });
    }

    private void aboard(ServerPlayer player) {
        reset(player.serverLevel());
        Plot plot = PlaygroundBuilder.plot(this);
        SledRun run = SledRun.of(player.serverLevel(), OWNER);
        if (plot == null || run == null) return;
        put(player, plot, chute(plot).at(4.6).add(chute(plot).right(4.6).scale(-1.9)).add(0, 1.7, 0));
    }

    private void end(ServerPlayer player) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot != null) put(player, plot, chute(plot).at(CHUTE.length() - 4).add(0, 0.2, 0));
    }

    private static void put(ServerPlayer player, Plot plot, Vec3 world) {
        player.stopRiding();
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        Vec3 at = world.subtract(Vec3.atLowerCornerOf(plot.origin()));
        plot.put(player, at.x, at.y, at.z, 0);
    }

    private void reset(ServerLevel level) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        SledRun.open(level, chute(plot), 4, OWNER, SNOWBALLS).onFinish((crew, ticks) -> crew.forEach(p -> p.displayClientMessage(Component.literal(String.format(java.util.Locale.ROOT, "%.1f s", ticks / 20.0)), true)));
        readyFor = 0;
    }

    /** As with the toys: not saved with the world, built when someone comes and gone when they leave. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        Vec3 middle = Vec3.atCenterOf(plot.at(WIDTH / 2, 0, DEPTH / 2));
        double near = level.players().stream().mapToDouble(p -> p.position().distanceTo(middle)).min().orElse(1e9);
        List<UUID> here = PhysicsRegistry.bodies(level, OWNER);
        SableBridge.removeStrays(level, FreeSled.name(OWNER), Set.copyOf(here));
        if (near > SLEEP) {
            SledRun.close(level, OWNER);
            readyFor = 0;
        } else if (near < WAKE && here.isEmpty() && ++readyFor >= 3) {
            reset(level);
        }
    }
}
