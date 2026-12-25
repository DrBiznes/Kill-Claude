package com.killclaude.rooms.bake;

import com.killclaude.rooms.bake.BakeReport.Level;
import com.killclaude.rooms.shell.Shape;
import com.killclaude.rooms.shell.ShellResult;
import com.killclaude.rooms.shell.Zone;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The re-skin check (ROOM_KIT §5, §9b): every skin of a room collides the same wherever a player
 * can get to. Decided 2026-11-30: that is everything reachable, not only the play volume, so wall
 * recesses, pilaster steps and alcoves count.
 *
 * <p>"Reachable" is taken generously, so no tool or trick can find a place the check skipped: the
 * open space connected to the play volume through anything that is not a full cube. For every
 * block of that space, and every block touching it, the collision shape and the block's friction,
 * speed and jump factors must match the first skin's. What sits behind a full-cube pane (a window
 * diorama, a light box) is out of reach and free.
 */
public final class Reskin {
    private Reskin() {}

    private static final int[][] STEPS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    /** One baked skin of the room. */
    public record Skin(String layer, Canvas canvas, ShellResult shell, BakeReport report) {}

    /** Adds a {@code re-skin} line to every skin's report. */
    public static void check(List<Skin> skins) {
        if (skins.size() < 2) {
            for (Skin skin : skins) skin.report.add(Level.INFO, "re-skin", "not checked: only one skin was baked");
            return;
        }
        Skin base = skins.get(0);
        LongOpenHashSet baseReach = reachable(base);
        String firstProblem = null;
        for (Skin other : skins.subList(1, skins.size())) {
            LongOpenHashSet cells = new LongOpenHashSet(baseReach);
            cells.addAll(reachable(other));
            String problem = compare(base, other, cells);
            if (problem == null) {
                other.report.add(Level.PASS, "re-skin", "collides like [" + base.layer + "] in all " + cells.size() + " reachable blocks");
            } else {
                other.report.add(Level.FAIL, "re-skin", problem);
                if (firstProblem == null) firstProblem = problem;
            }
        }
        if (firstProblem == null) {
            base.report.add(Level.PASS, "re-skin", "the reference skin: " + (skins.size() - 1) + " other skin(s) collide like it in " + baseReach.size() + " reachable blocks");
        } else {
            base.report.add(Level.FAIL, "re-skin", firstProblem);
        }
    }

    private static VoxelShape shape(BlockState state) {
        return state == null ? Shapes.empty() : state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    /** Something a player can be inside of or squeeze past: anything but a full cube. Untouched cells are outside the room. */
    private static boolean passable(BlockState state) {
        return state != null && Shapes.joinIsNotEmpty(Shapes.block(), shape(state), BooleanOp.NOT_SAME);
    }

    /** The open space connected to the play volume, flooded through every block that is not a full cube. */
    private static LongOpenHashSet reachable(Skin skin) {
        Canvas c = skin.canvas;
        LongOpenHashSet seen = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        for (Long2ObjectMap.Entry<Zone> entry : skin.shell.cells.long2ObjectEntrySet()) {
            int x = Shape.keyX(entry.getLongKey()), z = Shape.keyZ(entry.getLongKey());
            Zone zone = entry.getValue();
            for (int y = zone.lo(); y < zone.ceiling(); y++) {
                long key = BlockPos.asLong(x, y, z);
                if (passable(c.get(x, y, z)) && seen.add(key)) queue.enqueue(key);
            }
        }
        while (!queue.isEmpty()) {
            long key = queue.dequeueLong();
            int x = BlockPos.getX(key), y = BlockPos.getY(key), z = BlockPos.getZ(key);
            for (int[] step : STEPS) {
                int nx = x + step[0], ny = y + step[1], nz = z + step[2];
                long next = BlockPos.asLong(nx, ny, nz);
                if (seen.contains(next) || !passable(c.get(nx, ny, nz))) continue;
                seen.add(next);
                queue.enqueue(next);
            }
        }
        return seen;
    }

    /** @return null if the two skins match on every cell and every cell touching one, else the report line */
    private static String compare(Skin a, Skin b, LongOpenHashSet cells) {
        LongOpenHashSet checked = new LongOpenHashSet();
        long first = 0;
        boolean found = false;
        int differing = 0;
        for (long key : cells) {
            int x = BlockPos.getX(key), y = BlockPos.getY(key), z = BlockPos.getZ(key);
            for (int i = -1; i < STEPS.length; i++) {
                int nx = x + (i < 0 ? 0 : STEPS[i][0]), ny = y + (i < 0 ? 0 : STEPS[i][1]), nz = z + (i < 0 ? 0 : STEPS[i][2]);
                long at = BlockPos.asLong(nx, ny, nz);
                if (!checked.add(at) || same(a.canvas.get(nx, ny, nz), b.canvas.get(nx, ny, nz))) continue;
                differing++;
                // Report the lowest one, then by z and x: stable from bake to bake and easy to find on the plan.
                if (!found || order(nx, ny, nz, first) < 0) first = at;
                found = true;
            }
        }
        if (!found) return null;
        int x = BlockPos.getX(first), y = BlockPos.getY(first), z = BlockPos.getZ(first);
        BlockState inA = a.canvas.get(x, y, z), inB = b.canvas.get(x, y, z);
        return differing + " reachable block(s) collide differently in [" + a.layer + "] and [" + b.layer + "]. First at " + x + "," + y + "," + z
                + ": " + describe(inA) + " in [" + a.layer + "], " + describe(inB) + " in [" + b.layer + "]"
                + (inA != null && inB != null && !Shapes.joinIsNotEmpty(shape(inA), shape(inB), BooleanOp.NOT_SAME) ? " (same shape, different friction or speed)" : "");
    }

    private static int order(int x, int y, int z, long other) {
        int c = Integer.compare(y, BlockPos.getY(other));
        if (c == 0) c = Integer.compare(z, BlockPos.getZ(other));
        if (c == 0) c = Integer.compare(x, BlockPos.getX(other));
        return c;
    }

    private static boolean same(BlockState a, BlockState b) {
        if (a == b) return true;
        VoxelShape shapeA = shape(a), shapeB = shape(b);
        if (Shapes.joinIsNotEmpty(shapeA, shapeB, BooleanOp.NOT_SAME)) return false;
        if (shapeA.isEmpty()) return true;
        BlockState stateA = a == null ? Blocks.AIR.defaultBlockState() : a, stateB = b == null ? Blocks.AIR.defaultBlockState() : b;
        return stateA.getBlock().getFriction() == stateB.getBlock().getFriction()
                && stateA.getBlock().getSpeedFactor() == stateB.getBlock().getSpeedFactor()
                && stateA.getBlock().getJumpFactor() == stateB.getBlock().getJumpFactor();
    }

    private static String describe(BlockState state) {
        if (state == null) return "nothing";
        if (state.isAir()) return "air";
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        VoxelShape shape = shape(state);
        if (shape.isEmpty()) return id + " (no collision)";
        if (!Shapes.joinIsNotEmpty(Shapes.block(), shape, BooleanOp.NOT_SAME)) return id + " (full cube)";
        return id + " (" + shape.bounds().getXsize() + " x " + shape.bounds().getYsize() + " x " + shape.bounds().getZsize() + ")";
    }
}
