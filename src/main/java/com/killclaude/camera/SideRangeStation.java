package com.killclaude.camera;

import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.Station;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.TargetRange;
import com.killclaude.rooms.block.RoomBlocks;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A place to try the view from the side (docs/CAMERA.md §3b): a white wall, a strip three deep in front of it, and targets on both
 * sides of you at three heights (the highest hang in the air) and one overhead. A lever and a button in the wall to click, two anchors
 * for the Hookshot. Walk off either end of the strip, or towards the camera, and you have your own view again. Also the example of a
 * place that turns the view on.
 */
@PlaygroundStation
public final class SideRangeStation implements Station {
    /** Local: the strip is x 1 to 27 and z 18 to 20, and the wall stands behind it. You come in from z 0. */
    private static final int WIDE = 29, HIGH = 13, WALL_Z = 21, STRIP_Z = 18;
    private static final double MIDDLE_X = 14.5, MIDDLE_Z = 19.5;
    /** Where targets stand: x, and how high their feet are. */
    private static final double[][] TARGETS = {{8.5, 0}, {6.5, 4}, {2.5, 8}, {20.5, 0}, {22.5, 4}, {26.5, 8}, {14.5, 9}};
    private static final String MARK = "kc_side_range";

    /** Who was told of the place, so that they are told once when they have left. */
    private static final Set<UUID> TOLD = new HashSet<>();

    @Override
    public String id() {
        return "side_range";
    }

    @Override
    public String title() {
        return "SIDE VIEW";
    }

    @Override
    public District district() {
        return District.PLOTS;
    }

    @Override
    public int order() {
        return 12;
    }

    @Override
    public Block colour() {
        return Blocks.PURPLE_CONCRETE;
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("go", "Onto the strip", "the mouse is a pointer", this::go),
                StationButton.action("targets", "Targets again", "seven, both sides", player -> targets(player.serverLevel())),
                StationButton.action("out", "Step out", "your own view again", player -> {
                    Plot plot = PlaygroundBuilder.plot(this);
                    if (plot != null) plot.put(player, MIDDLE_X, 0, 4, 0);
                }));
    }

    private void go(ServerPlayer player) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        targets(player.serverLevel());
        plot.put(player, MIDDLE_X, 0, MIDDLE_Z, -90);
    }

    /** The seven targets, whole again. */
    public void targets(ServerLevel level) {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return;
        for (Entity old : List.copyOf(level.getEntities((Entity) null, new AABB(plot.box().minX(), plot.box().minY() - 2, plot.box().minZ(), plot.box().maxX() + 1, plot.box().maxY() + 4, plot.box().maxZ() + 1),
                entity -> entity.getTags().contains(MARK)))) old.discard();
        Vec3 o = Vec3.atLowerCornerOf(plot.origin());
        for (double[] at : TARGETS) {
            Entity target = TargetRange.put(level, o.add(at[0], at[1], MIDDLE_Z), 180);
            if (target != null) target.addTag(MARK);
        }
    }

    /** Where the targets are, for the robot. */
    public List<Vec3> spots() {
        Plot plot = PlaygroundBuilder.plot(this);
        if (plot == null) return List.of();
        Vec3 o = Vec3.atLowerCornerOf(plot.origin());
        return java.util.Arrays.stream(TARGETS).map(at -> o.add(at[0], at[1], MIDDLE_Z)).toList();
    }

    /** The lever in the wall, for the robot. */
    public BlockPos lever() {
        Plot plot = PlaygroundBuilder.plot(this);
        return plot == null ? BlockPos.ZERO : plot.at(11, 1, WALL_Z - 1);
    }

    /** The anchor on the picture's right, for the robot. */
    public BlockPos anchor() {
        Plot plot = PlaygroundBuilder.plot(this);
        return plot == null ? BlockPos.ZERO : plot.at(9, 10, WALL_Z - 1);
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDE, HIGH + 1, WALL_Z + 2);
    }

    @Override
    public int version() {
        return 2;
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState(), line = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), floor = Blocks.GRAY_CONCRETE.defaultBlockState(),
                ledge = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        // The wall, ruled every four blocks so that heights can be read.
        for (int x = 0; x < WIDE; x++) for (int y = 0; y < HIGH; y++) set(level, plot.at(x, y, WALL_Z), x % 4 == 2 || y % 4 == 3 ? line : white);
        for (int x = 0; x < WIDE; x++) for (int z = STRIP_Z; z < WALL_Z; z++) set(level, plot.at(x, -1, z), floor);
        // Something to stand on under the targets that are up, and to jump about on.
        for (int z = STRIP_Z; z < WALL_Z; z++) {
            for (int x = 4; x <= 6; x++) set(level, plot.at(x, 3, z), ledge);
            for (int x = 22; x <= 24; x++) set(level, plot.at(x, 3, z), ledge);
        }
        // A lever and a button in the wall, each with a lamp over it that says it was clicked.
        set(level, plot.at(11, 2, WALL_Z), Blocks.REDSTONE_LAMP.defaultBlockState());
        set(level, plot.at(11, 1, WALL_Z - 1), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, Direction.NORTH));
        set(level, plot.at(17, 2, WALL_Z), Blocks.REDSTONE_LAMP.defaultBlockState());
        set(level, plot.at(17, 1, WALL_Z - 1), Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, Direction.NORTH));
        // Anchors for the Hookshot, up on the wall at both sides.
        set(level, plot.at(9, 10, WALL_Z - 1), RoomBlocks.GRAPPLE_ANCHOR.get().defaultBlockState());
        set(level, plot.at(19, 10, WALL_Z - 1), RoomBlocks.GRAPPLE_ANCHOR.get().defaultBlockState());
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
    }

    /** This is all a place does to be seen from the side: say where it is, to whoever is near. A level does it with {@code site.sides}. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        Vec3 o = Vec3.atLowerCornerOf(plot.origin());
        AABB strip = new AABB(o.x + 1, o.y - 1, o.z + STRIP_Z, o.x + WIDE - 1, o.y + HIGH, o.z + WALL_Z), near = strip.inflate(24);
        SideZone zone = SideZone.stage(strip, o.y, Direction.SOUTH, 15, 70, 0.2);
        for (ServerPlayer player : level.players()) {
            if (near.contains(player.position())) {
                TOLD.add(player.getUUID());
                Films.sideViews(player, List.of(zone));
            } else if (TOLD.remove(player.getUUID())) Films.sideViews(player, List.of());
        }
    }
}
