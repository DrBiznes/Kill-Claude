package com.killclaude.physics.torpedo;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.toys.Toys;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Two torpedo tubes that fire at each other's platforms, with crates behind each landing for the torpedo to go through. */
@PlaygroundStation
public final class TorpedoPlot extends BasicStation {
    private static final int WIDTH = 34, HEIGHT = 44, DEPTH = 118;
    public static final String OWNER = PlaygroundBuilder.OWNER + "/torpedo";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Bodies are there only while someone is this near, and go before their chunks can unload with them. */
    private static final double WAKE = 80, SLEEP = 110;
    /** The far platform's height. */
    private static final int HIGH = 12;

    private static int readyFor;
    private static @Nullable Tubes running;

    public TorpedoPlot() {
        super("torpedo", "TORPEDO TUBES", District.PLOTS, 11, Blocks.WAXED_COPPER_BLOCK);
    }

    /** There and back, in the world. */
    public static List<Tube> tubes(Plot plot) {
        return List.of(Tube.of("there", plot.at(8, -1, 7), Vec3.atBottomCenterOf(plot.at(8, HIGH, 90)), 12),
                Tube.of("back", plot.at(25, HIGH - 1, 110), Vec3.atBottomCenterOf(plot.at(25, 0, 24)), 10));
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("there", "Climb in", "walk forward", p -> behind(p, 0)),
                StationButton.action("back", "The way back", "walk forward", p -> behind(p, 1)),
                StationButton.action("reset", "Reset", "crates back", p -> reset(p.serverLevel())));
    }

    private void behind(ServerPlayer player, int which) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        player.stopRiding();
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        Tube tube = tubes(plot).get(which);
        Vec3 at = tube.behind().subtract(Vec3.atLowerCornerOf(plot.origin()));
        plot.put(player, at.x, at.y + 0.1, at.z, tube.yaw());
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        fill(level, plot, 1, -1, 1, WIDTH - 2, -1, 40, Blocks.SMOOTH_STONE.defaultBlockState());
        fill(level, plot, 1, HIGH - 1, 80, WIDTH - 2, HIGH - 1, DEPTH - 2, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        for (int x : new int[] {2, WIDTH - 3}) for (int z : new int[] {81, 98, DEPTH - 3}) fill(level, plot, x, 0, z, x, HIGH - 2, z, Blocks.DARK_OAK_LOG.defaultBlockState());
        for (Tube tube : tubes(plot)) {
            tube.build((pos, state) -> level.setBlock(pos, state, FLAGS));
            tube.mark((pos, state) -> level.setBlock(pos, state, FLAGS));
        }
    }

    private static void fill(ServerLevel level, Plot plot, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(plot.at(x0, y0, z0), plot.at(x1, y1, z1))) level.setBlock(pos, state, FLAGS);
    }

    private void reset(ServerLevel level) {
        PhysicsRegistry.remove(level, OWNER);
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        running = new Tubes(tubes(plot), OWNER, torpedo -> {});
        // A wall of crates where each torpedo goes on without you.
        for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) {
            Toys.crate(level, plot.at(8 + x, HIGH + y, 101), OWNER);
            Toys.crate(level, plot.at(25 + x, y, 13), OWNER);
        }
        readyFor = 0;
    }

    /** As with the toys: not saved with the world, built when someone comes and gone when they leave. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        Vec3 middle = Vec3.atCenterOf(plot.at(WIDTH / 2, 0, DEPTH / 2));
        double near = level.players().stream().mapToDouble(p -> p.position().distanceTo(middle)).min().orElse(1e9);
        for (String name : List.of(Toys.name(OWNER), "kc_torpedo_" + OWNER)) SableBridge.removeStrays(level, name, Set.copyOf(PhysicsRegistry.bodies(level, OWNER)));
        if (near > SLEEP) {
            PhysicsRegistry.remove(level, OWNER);
            running = null;
            readyFor = 0;
        } else if (near < WAKE && running == null && ++readyFor >= 3) {
            reset(level);
        }
    }

    /** Called each tick. */
    static void tick(ServerLevel level) {
        if (running != null && level.dimension() == com.killclaude.KcIds.PLAYGROUND) running.tick(level, level.players());
    }

    static void clear() {
        running = null;
        readyFor = 0;
    }
}
