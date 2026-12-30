package com.killclaude.rooms.building;

import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.building.BuildingBlocks.Trim;
import com.killclaude.rooms.building.PuzzleTile.Mark;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Volume;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** All our building blocks in the playground: a wall in the materials of each world, and behind them what moves. */
@PlaygroundStation
public final class BlocksPlot extends BasicStation {
    private static final int BAY = 17, WALL_Z = 20, STEP = BAY + 2, SANDBOX_X = STEP, COLD_X = 2 * STEP, CACHE_X = 3 * STEP;
    private static final String OWNER = PlaygroundBuilder.OWNER + "/building_blocks";
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public BlocksPlot() {
        super("building_blocks", "BLOCKS", District.PLOTS, 30, Blocks.YELLOW_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("terraces", "The Terraces", "its colours", player -> stand(player, BAY / 2.0, 7)),
                StationButton.action("sandbox", "The Sandbox", "its colours", player -> stand(player, SANDBOX_X + BAY / 2.0, 7)),
                StationButton.action("cold", "Cold Storage", "its colours", player -> stand(player, COLD_X + BAY / 2.0, 7)),
                StationButton.action("cache", "Iron and brass", "the deep's colours", player -> stand(player, CACHE_X + BAY / 2.0, 7)),
                StationButton.action("moving", "What moves", "black + yellow", player -> stand(player, 18, WALL_Z + 3)),
                StationButton.action("puzzle", "Puzzle tiles", "off, on, done", this::nextMark));
    }

    private void stand(ServerPlayer player, double x, double z) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot != null) plot.put(player, x, 0, z, 0);
    }

    /** Every tile shows the next of its three states. */
    private void nextMark(ServerPlayer player) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        for (int x0 : new int[] {0, SANDBOX_X, COLD_X, CACHE_X}) {
            for (BlockPos pos : BlockPos.betweenClosed(plot.at(x0 + 6, 1, WALL_Z), plot.at(x0 + 8, 3, WALL_Z))) {
                BlockState state = player.serverLevel().getBlockState(pos);
                if (state.hasProperty(PuzzleTile.MARK)) player.serverLevel().setBlock(pos, state.cycle(PuzzleTile.MARK), Block.UPDATE_CLIENTS);
            }
        }
        stand(player, 7.5, 13);
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(CACHE_X + BAY, 12, 36);
    }

    @Override
    public int version() {
        return 3;
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        Volume volume = new Volume();
        Sculpt s = new Sculpt(volume, 1);
        bay(s, 0, BuildingBlocks.TERRACES, BuildingBlocks.PANEL_LIGHT.get(), Blocks.WHITE_TERRACOTTA, Blocks.BIRCH_PLANKS, Blocks.CALCITE,
                Blocks.CALCITE, Blocks.SMOOTH_SANDSTONE, Blocks.BIRCH_PLANKS, Blocks.TERRACOTTA, Blocks.MOSS_BLOCK, Blocks.STRIPPED_BIRCH_LOG, Blocks.BRICKS, Blocks.STRIPPED_SPRUCE_WOOD);
        bay(s, SANDBOX_X, BuildingBlocks.SANDBOX, BuildingBlocks.PANEL_SAND.get(), Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.CUT_SANDSTONE,
                Blocks.SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.ACACIA_PLANKS, Blocks.TERRACOTTA, Blocks.RED_SANDSTONE, Blocks.STRIPPED_ACACIA_LOG, Blocks.ORANGE_TERRACOTTA, Blocks.SAND);
        bay(s, COLD_X, BuildingBlocks.COLD_STORAGE, BuildingBlocks.PANEL_SLATE.get(), BuildingBlocks.CLAPBOARD_WHITE.get(), Blocks.SPRUCE_PLANKS, Blocks.STONE_BRICKS,
                BuildingBlocks.CLAPBOARD_WHITE.get(), BuildingBlocks.CLAPBOARD_RED.get(), BuildingBlocks.CLAPBOARD_OCHRE.get(), BuildingBlocks.CLAPBOARD_SLATE.get(), BuildingBlocks.CLAPBOARD_GRAY.get(), Blocks.BRICKS, BuildingBlocks.SHINGLES.block().get(), BuildingBlocks.SHINGLES_SNOWY.block().get());
        // A bit of roof, bare on one side.
        for (int i = 0; i < 4; i++) for (int x = 0; x < 10; x++) {
            var roof = x < 5 ? BuildingBlocks.SHINGLES : BuildingBlocks.SHINGLES_SNOWY;
            s.set(COLD_X + 4 + x, 7 + i, WALL_Z + i, Sculpt.stairs(roof.stairs().get(), Direction.SOUTH, false));
        }
        bay(s, CACHE_X, BuildingBlocks.CACHE, BuildingBlocks.SEA_GLASS.get(), BuildingBlocks.HULL_PLATE.get(), Blocks.DARK_OAK_PLANKS, Blocks.WAXED_CUT_COPPER,
                BuildingBlocks.PANEL_BRASS.get(), BuildingBlocks.PANEL_VERDIGRIS.get(), Blocks.DARK_PRISMARINE, Blocks.PRISMARINE, Blocks.DARK_OAK_LOG, Blocks.TUFF, Blocks.SAND, Blocks.GOLD_BLOCK);
        s.connect();
        volume.forEachSection((key, states) -> {
            BlockPos corner = plot.origin().offset(SectionPos.of(key).origin());
            for (int i = 0; i < states.length; i++) if (states[i] != null) level.setBlock(corner.offset(i & 15, i >> 8, i >> 4 & 15), states[i], FLAGS);
        });
    }

    /** One world: a wall with a panel, puzzle tiles and a door, and in front of it a platform and a path. */
    private static void bay(Sculpt s, int x0, Trim trim, Block panel, Block wall, Block floor, Block platform, Block... beside) {
        s.box(x0, -1, 8, x0 + BAY - 1, -1, WALL_Z, floor);
        s.box(x0, 0, WALL_Z, x0 + BAY - 1, 6, WALL_Z, wall);
        // What the world is built from, along the top.
        for (int i = 0; i < BAY; i++) s.set(x0 + i, 6, WALL_Z, beside[Math.min(i / 2, beside.length - 1)]);

        s.box(x0 + 1, 1, WALL_Z, x0 + 4, 3, WALL_Z, panel);
        Edges.outline(s, BuildingBlocks.LIGHT_STRIP.get(), Direction.SOUTH, x0 + 1, 1, WALL_Z - 1, x0 + 4, 3, WALL_Z - 1, (x, y, z) -> true);
        s.box(x0 + 1, 5, WALL_Z, x0 + 4, 5, WALL_Z, BuildingBlocks.INSET_LIGHT.get());

        s.box(x0 + 5, 0, WALL_Z, x0 + 9, 4, WALL_Z, BuildingBlocks.PANEL_DARK.get());
        for (int i = 0; i < 9; i++) s.set(x0 + 8 - i % 3, 3 - i / 3, WALL_Z, BuildingBlocks.PUZZLE_TILE.get().showing(Mark.values()[i % 3]));

        s.clear(x0 + 12, 0, WALL_Z, x0 + 14, 3, WALL_Z);
        Edges.doorFrame(s, trim, x0 + 14, 0, WALL_Z, Direction.NORTH, 3, 4);

        // A pillar with a foot and a top.
        s.box(x0 + 10, 1, WALL_Z - 1, x0 + 10, 5, WALL_Z - 1, wall);
        for (int y : new int[] {0, 6}) s.set(x0 + 10, y, WALL_Z - 1, trim.along(Direction.Axis.X));

        // Round, so that every kind of corner is in it.
        Edges.Area round = (x, y, z) -> Math.hypot(x - x0 - 4, z - 13) < 3.6;
        for (int x = x0; x <= x0 + 8; x++) for (int z = 9; z <= 17; z++) if (round.has(x, 0, z)) s.set(x, 0, z, platform);
        Edges.outline(s, BuildingBlocks.EDGE_STRIP_LIGHT.get(), Direction.DOWN, x0, 1, 9, x0 + 8, 1, 17, round);
        // A path with a bend, up to the door.
        Edges.outline(s, BuildingBlocks.EDGE_STRIP_DARK.get(), Direction.DOWN, x0 + 9, 0, 8, x0 + 14, 0, WALL_Z - 1, (x, y, z) -> x >= x0 + 12 || z <= 10);
        // A border of trim let into the floor.
        for (int x = x0; x < x0 + BAY; x++) s.set(x, -1, 7, x == x0 || x == x0 + BAY - 1 ? trim.corner().get().defaultBlockState() : trim.along(Direction.Axis.X));
    }

    /** A lift and a sliding wall. They aren't saved, and a rebuild takes them away. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        if (PhysicsRegistry.count(level, OWNER) > 0) return;
        Sculpt s = new Sculpt(new Volume(), 1);
        s.box(6, 0, 27, 10, 0, 31, BuildingBlocks.PANEL_DARK.get());
        Edges.border(s, BuildingBlocks.HAZARD_STRIP.get(), 6, 1, 27, 10, 31);
        s.box(22, 0, 30, 26, 3, 30, BuildingBlocks.HAZARD_STRIPE.get());
        s.box(23, 1, 30, 25, 2, 30, BuildingBlocks.PANEL_LIGHT.get());
        s.connect();
        body(level, plot, s, new BlockPos(6, 0, 27), new BlockPos(10, 1, 31), new Vec3(0, 4, 0));
        body(level, plot, s, new BlockPos(22, 0, 30), new BlockPos(26, 3, 30), new Vec3(5, 0, 0));
    }

    private static void body(ServerLevel level, Plot plot, Sculpt s, BlockPos from, BlockPos to, Vec3 way) {
        BlockPos at = plot.origin().offset(from), end = plot.origin().offset(to);
        for (BlockPos p : BlockPos.betweenClosed(from, to)) level.setBlock(plot.origin().offset(p), s.v.at(p.getX(), p.getY(), p.getZ()), FLAGS);
        UUID body = SableBridge.assemble(level, at, end, at, "kc_building_blocks");
        if (body == null) return;
        SableBridge.setMass(level, body, 100);
        KinematicMover.start(level, body, KinematicMover.shuttle(new Vec3(0, 0.02, 0), way.add(0, 0.02, 0), 2, 2));
        if (way.y > 0) com.killclaude.physics.PlatformGuard.watch(level, body, at, end, 0.02, way.y + 0.02);
        PhysicsRegistry.track(level, OWNER, body);
    }
}
