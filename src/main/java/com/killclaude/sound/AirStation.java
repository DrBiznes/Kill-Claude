package com.killclaude.sound;

import com.killclaude.net.KcNetwork;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.sound.MusicPayload.Focus;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/** How the places sound by themselves (docs/SOUND.md §4a): each world's air on a button, a waterfall and a stream to walk up to, and how all of it steps back. */
@PlaygroundStation
public final class AirStation extends BasicStation {
    private static final int WIDTH = 13, DEPTH = 12, HIGH = 6;

    public AirStation() {
        super("air", "WATER AND AIR", District.PLOTS, 64, Blocks.LIGHT_BLUE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        for (Air air : Air.values()) out.add(StationButton.action("air_" + air.id(), air.label, "listen", player -> KcNetwork.sendToPlayer(player, new AirPayload(air.name()))));
        out.add(StationButton.action("off", "No air", "only water", player -> KcNetwork.sendToPlayer(player, new AirPayload(""))));
        out.add(StationButton.action("open", "Exploring", "all of it", player -> Conductor.Demo.focus(Focus.OPEN)));
        out.add(StationButton.action("inside", "In a branch", "half", player -> Conductor.Demo.focus(Focus.INSIDE)));
        out.add(StationButton.action("fight", "In a fight", "nearly none", player -> Conductor.Demo.focus(Focus.FIGHT)));
        return out;
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HIGH + 1, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = DEPTH - 2; z < DEPTH; z++) for (int y = 0; y < HIGH; y++) set(level, plot, x, y, z, (x + y * 2 + z) % 5 == 0 ? Blocks.ANDESITE : Blocks.STONE);
            // The stream comes out of the pool and runs along the front.
            for (int z = 3; z < DEPTH - 2; z++) {
                boolean stream = z < 5 && x > 0 && x < WIDTH - 1, pool = z > 5 && x > 2 && x < WIDTH - 3, between = z == 5 && x == WIDTH / 2;
                if (!stream && !pool && !between) continue;
                set(level, plot, x, -2, z, Blocks.STONE);
                set(level, plot, x, -1, z, Blocks.WATER);
            }
        }
        BlockState falling = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8);
        for (int x = WIDTH / 2 - 1; x <= WIDTH / 2 + 1; x++) {
            for (int y = 0; y < HIGH - 1; y++) level.setBlock(plot.at(x, y, DEPTH - 3), falling, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            set(level, plot, x, HIGH - 1, DEPTH - 2, Blocks.WATER);
        }
    }

    private static void set(ServerLevel level, Plot plot, int x, int y, int z, Block block) {
        level.setBlock(plot.at(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** At the water, for the robot. */
    public static void toWater(ServerPlayer player) {
        Plot plot = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station() instanceof AirStation).findFirst().orElseThrow().plot();
        plot.put(player, WIDTH / 2.0, 0, 1.5, 0);
    }
}
