package com.killclaude.rooms.content.branches.sonar;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Sonar's fifth room (docs/layers/cache/README.md §7d): two floors of tiles with glass between them. The left one is a picture, and a ring
 * shows the way on it. The right one is the way, over water, and it is the picture's mirror image. A tile that isn't on it is gone
 * the moment somebody stands on it. The gold on the outer side of both shows which way round they are. Server thread only.
 */
public final class SonarCopy {
    static final int FROM = 165, COLUMNS = 4, ROWS = 5;
    /** For each row from the door on, which tiles hold. The first is the outermost. */
    private static final String[] WAY = {".#..", ".###", "...#", ".###", ".#.."};
    private static final int BACK = 60;
    private static final Block TILE = Blocks.POLISHED_BLACKSTONE;
    static final BlockPos BELL = new BlockPos(-5, 2, 163);

    private final LiveSite live;
    private final boolean[][] gone = new boolean[ROWS][COLUMNS];

    private SonarCopy(LiveSite live) {
        this.live = live;
    }

    static boolean holds(int row, int column) {
        return WAY[row].charAt(column) == '#';
    }

    static void build(Site site, Sculpt s, SonarWave wave) {
        int to = FROM + ROWS * 2 - 1;
        s.box(-10, 0, FROM, -1, 0, to, Blocks.DEEPSLATE_TILES);
        Sonar.pit(s, 2, FROM, 10, to);
        // It is shut off all round, or the picture would be a way too.
        s.box(-1, 1, FROM, 1, 9, to + 1, BuildingBlocks.SEA_GLASS.get());
        s.box(-1, 0, FROM, 1, 0, to + 1, BuildingBlocks.PANEL_BRASS.get());
        s.box(-10, 1, to + 1, 1, 9, to + 1, BuildingBlocks.SEA_GLASS.get());
        for (int x : new int[] {-10, 10}) s.box(x, 0, FROM, x, 0, FROM + 1, Blocks.GOLD_BLOCK);
        s.box(10, -6, FROM + 2, 10, 0, to, BuildingBlocks.HULL_PLATE.get());
        s.box(10, 1, FROM, 10, 9, to, BuildingBlocks.HULL_PLATE.get());
        Sonar.ladder(s, 9, FROM);
        Sonar.edge(s, 2, 9, FROM - 1);
        Sonar.edge(s, 2, 9, to + 1);
        wave.bell(s, "copy", BELL.getX(), 1, BELL.getZ(), 1.0f, false);
        for (int row = 0; row < ROWS; row++) for (int column = 0; column < COLUMNS; column++) {
            BlockPos picture = tile(row, column, true), real = tile(row, column, false);
            for (BlockPos p : cells(picture)) s.set(p.getX(), 0, p.getZ(), TILE);
            for (BlockPos p : cells(real)) s.set(p.getX(), 0, p.getZ(), TILE);
            if (holds(row, column)) wave.ear(picture, live -> of(live).show(picture));
        }
        site.onSetup.add(live -> {
            SonarCopy copy = new SonarCopy(live);
            live.memory().put("sonar_copy", copy);
            copy.tick();
        });
    }

    static SonarCopy of(LiveSite live) {
        return (SonarCopy) live.memory().get("sonar_copy");
    }

    /** Its corner nearest to 0, 0. Both halves count from the outside, and that makes them mirror images. */
    private static BlockPos tile(int row, int column, boolean picture) {
        return new BlockPos(picture ? -9 + 2 * column : 8 - 2 * column, 0, FROM + 2 * row);
    }

    private static List<BlockPos> cells(BlockPos corner) {
        return List.of(corner, corner.east(), corner.south(), corner.east().south());
    }

    private void show(BlockPos picture) {
        for (BlockPos p : cells(picture)) live.set(p, Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
        live.after(SonarWave.LIT, () -> {
            for (BlockPos p : cells(picture)) live.set(p, TILE.defaultBlockState());
        });
    }

    private void tick() {
        live.after(1, this::tick);
        for (ServerPlayer player : live.playersHere()) {
            if (player.isSpectator()) continue;
            for (int row = 0; row < ROWS; row++) for (int column = 0; column < COLUMNS; column++) {
                if (holds(row, column) || gone[row][column]) continue;
                BlockPos at = tile(row, column, false);
                AABB on = live.site.world(new AABB(at.getX(), 0.9, at.getZ(), at.getX() + 2, 1.2, at.getZ() + 2));
                if (on.intersects(player.getBoundingBox()) && on.contains(player.getX(), on.minY + 0.1, player.getZ())) drop(row, column);
            }
        }
    }

    private void drop(int row, int column) {
        gone[row][column] = true;
        BlockPos at = tile(row, column, false);
        for (BlockPos p : cells(at)) live.set(p, Blocks.AIR.defaultBlockState());
        live.sound(at, SoundEvents.DEEPSLATE_BREAK, 1.4f, 0.7f);
        live.after(BACK, () -> {
            gone[row][column] = false;
            for (BlockPos p : cells(at)) live.set(p, TILE.defaultBlockState());
        });
    }

    // ---- For the robot -----------------------------------------------------------------------------------

    /** Every tile that holds, or one that doesn't. */
    public static Vec3 middle(int row, int column) {
        BlockPos at = tile(row, column, false);
        return new Vec3(at.getX() + 1, 1, at.getZ() + 1);
    }

    /** The way from the door to the far side, tile by tile. */
    public static List<Vec3> walk() {
        List<Vec3> out = new ArrayList<>();
        for (int[] t : new int[][] {{0, 1}, {1, 1}, {1, 2}, {1, 3}, {2, 3}, {3, 3}, {3, 2}, {3, 1}, {4, 1}}) out.add(middle(t[0], t[1]));
        return out;
    }
}
