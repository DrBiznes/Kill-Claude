package com.killclaude.rooms.content.parked.ending.arm;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The arm by itself: it comes down where you stand, and then you can run up it. */
@PlaygroundStation
public final class ArmPlot extends BasicStation {
    private static final int WIDTH = 41, HEIGHT = 30, DEPTH = 46;
    /** Under the shoulder, in the plot's own coordinates. */
    public static final Vec3 SHOULDER = new Vec3(20.5, 0, 36.5);

    public ArmPlot() {
        super("arm", "THE BIG ARM", District.ENDING, 31, Blocks.WHITE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("start", "Start it", "run up it", this::start),
                StationButton.action("stop", "Take it away", "", player -> clear(player.serverLevel())));
    }

    private void start(ServerPlayer player) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        clear(player.serverLevel());
        plot.put(player, WIDTH / 2.0, 0, 14.5, 0);
        ArmEntity.spawn(player.serverLevel(), Vec3.atLowerCornerOf(plot.origin()).add(SHOULDER), 180, 38, 100).alone();
    }

    private void clear(ServerLevel level) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot != null) level.getEntitiesOfClass(ArmEntity.class, AABB.of(plot.box()).inflate(4)).forEach(ArmEntity::discard);
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                level.setBlock(plot.at(x, -1, z), ((x / 4 + z / 4) % 2 == 0 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE).defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
