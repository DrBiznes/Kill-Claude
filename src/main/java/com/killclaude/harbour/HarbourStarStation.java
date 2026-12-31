package com.killclaude.harbour;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.world.hub.OddPlaces;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A small and a great Harbour Star to press and change, and the way to the ones in the hub's port. */
@PlaygroundStation
public final class HarbourStarStation extends BasicStation {
    private static final int WIDTH = 11, DEPTH = 9;

    public HarbourStarStation() {
        super("harbour_star", "HARBOUR STAR", District.HUB, 32, Blocks.ORANGE_WOOL);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("call", "Call them", "flare and ring", player -> {
                    stand(player);
                    HarbourStar.call(player.serverLevel(), small());
                }),
                StationButton.action("crooked", "Crooked", "as before the win", player -> {
                    ServerLevel level = player.serverLevel();
                    for (BlockPos at : new BlockPos[] {small(), great()}) {
                        BlockState state = level.getBlockState(at);
                        if (state.is(HarbourStar.BLOCK.get())) level.setBlock(at, state.cycle(HarbourStar.CROOKED), Block.UPDATE_ALL);
                    }
                }),
                StationButton.action("stand", "Take me to them", "on this board", HarbourStarStation::stand),
                StationButton.action("port", "The port", "the hub after the win", player -> OddPlaces.visit(player, "star", true)),
                StationButton.action("port_before", "The port, before", "the hub before the win", player -> OddPlaces.visit(player, "star", false)));
    }

    private static Plot plot() {
        return PlaygroundBuilder.layout().boards().stream().filter(b -> b.station() instanceof HarbourStarStation).findFirst().orElseThrow().plot();
    }

    private static BlockPos small() {
        return plot().at(3, 0, 4);
    }

    private static BlockPos great() {
        return plot().at(7, 0, 6);
    }

    private static void stand(ServerPlayer player) {
        plot().put(player, 3.5, 0, 1.5, 0);
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, 6, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        for (int x = 0; x < WIDTH; x++) for (int z = 0; z < DEPTH; z++) level.setBlock(plot.at(x, -1, z), Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        HarbourStar.build(plot.at(3, 0, 4), false, false, (at, state) -> level.setBlock(at, state, Block.UPDATE_ALL));
        HarbourStar.build(plot.at(7, 0, 6), true, false, (at, state) -> level.setBlock(at, state, Block.UPDATE_ALL));
    }
}
