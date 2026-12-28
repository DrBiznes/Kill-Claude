package com.killclaude.physics.page;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.page.Puzzle.Spot;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The puzzle rooms of The Page Turner, one at a time in the same four walls. */
@PlaygroundStation
public final class PageRoomPlot extends BasicStation {
    public static final String OWNER = PlaygroundBuilder.OWNER + "/page_rooms";
    private static final int WIDTH = 46, HEIGHT = 30, DEPTH = 22, NORTH = 5;
    private static final double WAKE = 60, SLEEP = 90;

    private static int now, readyFor;

    public PageRoomPlot() {
        super("page_rooms", "PAGE ROOMS", District.PLOTS, 8, Blocks.GOLD_BLOCK);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        for (int i = 0; i < Puzzle.ALL.size(); i++) {
            int which = i;
            out.add(StationButton.action("room" + (i + 1), Puzzle.ALL.get(i).name(), "puzzle " + (i + 1), p -> enter(p, which)));
        }
        out.add(StationButton.action("hint", "Next step", "if you are stuck", this::hint));
        out.add(StationButton.action("again", "Start over", "or the blue block", p -> enter(p, now)));
        return out;
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    public static BlockPos corner(Plot plot) {
        return plot.at(WIDTH / 2, 1, NORTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        PageRoom.shell(level, corner(plot));
    }

    public static @Nullable PageRoom room() {
        Plot plot = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station() instanceof PageRoomPlot).findFirst().orElseThrow().plot();
        return plot == null ? null : PageRoom.at(corner(plot));
    }

    private void load(ServerLevel level, int which) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        now = which;
        readyFor = 0;
        PageRoom old = room();
        if (old != null) old.remove(OWNER);
        PhysicsRegistry.remove(level, OWNER);
        BlockPos corner = corner(plot);
        // What stood on the pages when the world was left.
        for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-PageRoom.WALL, 0, 0), corner.offset(PageRoom.WALL - 1, 12, PageRoom.LENGTH - 1))) {
            if (!level.getBlockState(pos).is(PageBlocks.EDGE)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        PageRoom.lay(level, OWNER, corner, Puzzle.ALL.get(which), () -> {
            load(level, now);
            for (ServerPlayer player : level.players()) if (inside(corner, player)) place(player);
        });
    }

    private static boolean inside(BlockPos corner, ServerPlayer player) {
        return Math.abs(player.getX() - corner.getX()) < PageRoom.WALL + 5 && player.getZ() > corner.getZ() - 1 && player.getZ() < corner.getZ() + PageRoom.LENGTH + 1;
    }

    private void enter(ServerPlayer player, int which) {
        Playground.fight(player);
        load(player.serverLevel(), which);
        place(player);
        player.sendSystemMessage(Component.literal("Get a parcel onto the gold, and the golden door opens. Click a parcel to shove it, click anything red to turn the page."));
    }

    private static void place(ServerPlayer player) {
        PageRoom room = room();
        if (room != null) PlaygroundBuilder.put(player, room.feet(new Spot(Puzzle.FRONT, Puzzle.SIZE, 1)).add(0, 0.1, 0), 75);
    }

    private void hint(ServerPlayer player) {
        PageRoom room = room();
        if (room == null) enter(player, now);
        else room.hint(player);
    }

    /** As with the toys: not saved with the world, built when someone comes and gone when they leave. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        Vec3 middle = corner(plot).getCenter();
        double near = level.players().stream().mapToDouble(p -> p.position().distanceTo(middle)).min().orElse(1e9);
        SableBridge.removeStrays(level, Page.name(OWNER), Set.copyOf(PhysicsRegistry.bodies(level, OWNER)));
        PageRoom room = room();
        if (near > SLEEP) {
            if (room != null) room.remove(OWNER);
            readyFor = 0;
        } else if (near < WAKE && room == null && ++readyFor >= 3) {
            load(level, now);
        }
    }
}
