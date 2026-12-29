package com.killclaude.ending.drive;

import com.killclaude.enemy.KcEnemy;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.KcIds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A street with four walls across it and somebody behind each, to drive a Guardian through. */
@PlaygroundStation
public final class DrivePlot extends BasicStation {
    private static final int WIDTH = 19, HEIGHT = 14, DEPTH = 62;
    /** Where the walls stand, and what they are made of. */
    public static final int[] WALLS = {14, 24, 34, 46};
    private static final Block[] MADE_OF = {Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.BLACK_CONCRETE, Blocks.GRAY_CONCRETE};
    private static final int WALL_HIGH = 7;

    public DrivePlot() {
        super("drive", "BE A GUARDIAN", District.ENDING, 30, Blocks.RED_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("king", "The Castle King", "sneak: get out", player -> drive(player, Machine.CASTLE_KING)),
                StationButton.action("tutorial", "The Tutorial", "sneak: get out", player -> drive(player, Machine.TUTORIAL)),
                StationButton.action("thermostat", "The Thermostat", "sneak: get out", player -> drive(player, Machine.THERMOSTAT)),
                StationButton.action("collector", "The Collector", "sneak: get out", player -> drive(player, Machine.COLLECTOR)),
                StationButton.action("express", "The Express", "sneak: get out", player -> drive(player, Machine.EXPRESS)),
                StationButton.action("draft", "The Rough Draft", "sneak: get out", player -> drive(player, Machine.ROUGH_DRAFT)),
                StationButton.action("again", "Build the", "walls again", player -> {
                    Plot plot = PlaygroundBuilder.plot(this);
                    if (plot != null) fill(player.serverLevel(), plot);
                }));
    }

    private void drive(ServerPlayer player, Machine machine) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        fill(player.serverLevel(), plot);
        player.stopRiding();
        plot.put(player, WIDTH / 2.0, 0, 4.5, 0);
        GuardianRideEntity.mount(player, machine, Vec3.atLowerCornerOf(plot.origin()).add(WIDTH / 2.0, 0, 4.5), 0, true);
    }

    /** The walls, and fresh enemies behind them. */
    private static void fill(ServerLevel level, Plot plot) {
        for (int i = 0; i < WALLS.length; i++) {
            for (int x = 1; x < WIDTH - 1; x++) {
                for (int y = 0; y < WALL_HIGH; y++) {
                    for (int z = 0; z < 2; z++) level.setBlock(plot.at(x, y, WALLS[i] + z), MADE_OF[i].defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
        for (Entity old : level.getEntities((Entity) null, AABB.of(plot.box()), e -> e instanceof KcEnemy)) old.discard();
        for (int wall : WALLS) {
            for (int x = 5; x <= 13; x += 4) {
                Entity token = BuiltInRegistries.ENTITY_TYPE.get(KcIds.TOKEN).create(level);
                if (token == null) continue;
                BlockPos at = plot.at(x, 0, wall + 6);
                token.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
                level.addFreshEntity(token);
            }
        }
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                boolean side = x == 0 || x == WIDTH - 1;
                level.setBlock(plot.at(x, -1, z), (side ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE).defaultBlockState(), Block.UPDATE_CLIENTS);
                // Real stone at the sides: it stays, whatever the machine does.
                if (side && z > 8) for (int y = 0; y < 3; y++) level.setBlock(plot.at(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        // A step of two and a step of one, to walk up without a hop.
        for (int x = 1; x < WIDTH - 1; x++) {
            for (int z = 55; z < 62; z++) {
                for (int y = 0; y < (z < 58 ? 1 : 3); y++) level.setBlock(plot.at(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        fill(level, plot);
    }
}
