package com.killclaude.world.hub.bench;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The workbench by itself, until the workshop has a house to put it in. */
@PlaygroundStation
public final class BenchStation extends BasicStation {
    private static final int WIDTH = 15, DEPTH = 9, Z = 6;

    public BenchStation() {
        super("bench", "WORKBENCH", District.PLOTS, 23, Blocks.SPRUCE_PLANKS);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(StationButton.action("stand", "Turn the dials", "real options", BenchStation::stand));
    }

    private static void stand(ServerPlayer player) {
        PlaygroundBuilder.layout().boards().stream().filter(b -> b.station() instanceof BenchStation).findFirst()
                .ifPresent(b -> b.plot().put(player, WIDTH / 2.0, 0, Z - 3, 0));
    }

    /** The bench's left end. You look away from the board, so your left is where x is larger. */
    public static BlockPos left(Plot plot) {
        return plot.at((WIDTH + Bench.LENGTH) / 2 - 1, 0, Z);
    }

    @Override
    public int version() {
        return 2;
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, 7, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        for (int x = 1; x < WIDTH - 1; x++) {
            for (int z = 2; z < DEPTH - 1; z++) level.setBlock(plot.at(x, -1, z), Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            boolean post = x == 1 || x == WIDTH - 2 || x == WIDTH / 2;
            for (int y = 0; y < 4; y++) level.setBlock(plot.at(x, y, Z + 1), (post ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.WHITE_TERRACOTTA).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        Bench.build(left(plot), Direction.NORTH, (at, state) -> level.setBlock(at, state, Block.UPDATE_ALL));
    }
}
