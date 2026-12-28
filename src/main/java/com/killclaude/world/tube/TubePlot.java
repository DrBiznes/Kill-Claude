package com.killclaude.world.tube;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Volume;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A short run of mail tubes in the playground: three stops, so that one of them can be ridden past or got out at. */
@PlaygroundStation
public final class TubePlot extends BasicStation {
    private static final int WIDTH = 40, HEIGHT = 32, DEPTH = 62, HILL = 8;
    /** In the plot's own coordinates: feet are at 0. */
    public static final TubeNet LOCAL = new TubeNet("playground", List.of(
            new TubeNet.Stop("start", new Vec3(6.5, 0, 7.5), 11, Direction.NORTH, true),
            new TubeNet.Stop("middle", new Vec3(32.5, 0, 28.5), 12, Direction.WEST, true),
            new TubeNet.Stop("hill", new Vec3(8.5, HILL, 52.5), HILL + 11, Direction.NORTH, true)),
            List.of(new TubeNet.Line(0, 1, List.of(new Vec3(22.5, 17, 7.5), new Vec3(34, 13, 14))),
                    new TubeNet.Line(1, 2, List.of(new Vec3(32.5, 16, 46), new Vec3(22, 24, 55)))), List.of(), 2, false);

    private static @Nullable TubeNet net;

    public TubePlot() {
        super("tubes", "MAIL TUBES", District.PLOTS, 21, Blocks.COPPER_BLOCK);
    }

    /** In world coordinates. Where the plot lies never changes while the game runs. */
    static @Nullable TubeNet net() {
        if (net == null) {
            Plot plot = PlaygroundBuilder.plot(new TubePlot());
            if (plot != null) net = LOCAL.moved(Vec3.atLowerCornerOf(plot.origin()));
        }
        return net;
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("ride", "Ride to the end", "past one stop", player -> ride(player, 0, 2)),
                StationButton.action("back", "Ride back", "from the hill", player -> ride(player, 2, 0)),
                StationButton.action("station", "Do it yourself", "click, step in", player -> stand(player, 0)),
                StationButton.action("mailman", "Call the mailman", "by tube", this::call));
    }

    private void stand(ServerPlayer player, int stop) {
        TubeNet net = net();
        if (net == null) return;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        Vec3 at = net.stops().get(stop).out();
        PlaygroundBuilder.put(player, at, net.stops().get(stop).faces().getOpposite().toYRot());
    }

    /** You at one end of the line, and he comes out at the same station. */
    private void call(ServerPlayer player) {
        int to = Mailman.stop(player.serverLevel()) == 0 ? 1 : 0;
        stand(player, to);
        Mailman.sendTo(player.serverLevel(), to);
    }

    private void ride(ServerPlayer player, int from, int to) {
        stand(player, from);
        if (net() != null) Tubes.send(player, net(), from, to);
    }

    @Override
    public int version() {
        return 2;
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        Volume volume = new Volume();
        Sculpt s = new Sculpt(volume, 1);
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) {
            int top = hill(x, z);
            for (int y = -1; y <= top; y++) s.set(x, y, z, y == top ? Blocks.GRASS_BLOCK : Blocks.DIRT);
        }
        for (int i = 0; i < LOCAL.stops().size(); i++) TubeStation.build(s, LOCAL, i);
        TubeStation.posts(s, LOCAL, TubePlot::hill, (x, z) -> true);
        s.connect();
        volume.forEachSection((key, states) -> {
            for (int i = 0; i < states.length; i++) {
                BlockState state = states[i];
                BlockPos at = new BlockPos((SectionPos.x(key) << 4) + (i & 15), (SectionPos.y(key) << 4) + (i >> 8), (SectionPos.z(key) << 4) + (i >> 4 & 15));
                if (state != null && at.getY() >= -1) level.setBlock(plot.origin().offset(at), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
        volume.blockEntities().long2ObjectEntrySet().forEach(entry -> {
            BlockEntity entity = level.getBlockEntity(plot.origin().offset(BlockPos.of(entry.getLongKey())));
            if (entity == null) return;
            entity.loadWithComponents(entry.getValue(), level.registryAccess());
            entity.setChanged();
        });
    }

    /** The highest block of the ground: a round hill with a flat top, steps of one up its side. */
    private static int hill(int x, int z) {
        double d = Math.hypot(x - 8, z - 52);
        return -1 + Math.max(0, Math.min(HILL, (int) Math.ceil(HILL - (d - 5))));
    }
}
