package com.killclaude.rooms.bake;

import com.killclaude.rooms.shell.Shape;
import com.killclaude.rooms.shell.ShellResult;
import com.killclaude.rooms.shell.Zone;
import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block light on the canvas, spread the way the game does it: one less per block, stopped by
 * opaque blocks. Used for the light check and for the fill pass (ROOM_KIT §3b rule 9).
 *
 * <p>Why a fill pass is needed at all: a ceiling panel seven blocks up gives light 6 at the floor,
 * however many there are. The kit's fixtures are what a player sees; invisible light blocks hung
 * below them are what actually lights the floor. They have no collision and no map colour.
 */
public final class Lighting {
    private static final int[][] STEPS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private final Canvas c;
    private final int sx, sy, sz;
    private final byte[] light;
    private final boolean[] opaque;
    private final IntArrayFIFOQueue queue = new IntArrayFIFOQueue();

    public Lighting(Canvas canvas) {
        this.c = canvas;
        sx = c.sizeX();
        sy = c.sizeY();
        sz = c.sizeZ();
        light = new byte[sx * sy * sz];
        opaque = new boolean[light.length];
        for (int x = 0; x < sx; x++) {
            for (int y = 0; y < sy; y++) {
                for (int z = 0; z < sz; z++) {
                    BlockState state = c.get(x + c.minX(), y + c.minY(), z + c.minZ());
                    if (state == null) continue;
                    int index = (x * sy + y) * sz + z;
                    opaque[index] = state.canOcclude();
                    int emission = state.getLightEmission();
                    if (emission > 0) {
                        light[index] = (byte) emission;
                        queue.enqueue(index);
                    }
                }
            }
        }
        spread();
    }

    private int index(int x, int y, int z) {
        return ((x - c.minX()) * sy + (y - c.minY())) * sz + (z - c.minZ());
    }

    private void spread() {
        while (!queue.isEmpty()) {
            int index = queue.dequeueInt();
            int level = light[index];
            if (level <= 1) continue;
            int z = index % sz, y = (index / sz) % sy, x = index / (sz * sy);
            for (int[] step : STEPS) {
                int nx = x + step[0], ny = y + step[1], nz = z + step[2];
                if (nx < 0 || ny < 0 || nz < 0 || nx >= sx || ny >= sy || nz >= sz) continue;
                int next = (nx * sy + ny) * sz + nz;
                if (opaque[next] || light[next] >= level - 1) continue;
                light[next] = (byte) (level - 1);
                queue.enqueue(next);
            }
        }
    }

    public int at(int x, int y, int z) {
        return light[index(x, y, z)];
    }

    /** Where players stand: every floor-level air block of a zone that has a floor. */
    public static List<int[]> standing(Canvas c, ShellResult r) {
        List<int[]> out = new ArrayList<>();
        for (Long2ObjectMap.Entry<Zone> entry : r.cells.long2ObjectEntrySet()) {
            Zone zone = entry.getValue();
            if (zone.isPit()) continue;
            int x = Shape.keyX(entry.getLongKey()), z = Shape.keyZ(entry.getLongKey());
            if (c.isAir(x, zone.floor(), z)) out.add(new int[] {x, zone.floor(), z});
        }
        out.sort(Comparator.<int[]>comparingInt(p -> p[0]).thenComparingInt(p -> p[2]));
        return out;
    }

    /**
     * Hangs invisible light blocks over every standing block that is darker than {@code target},
     * darkest areas first, until none is left.
     *
     * @return how many were added
     */
    public int fill(ShellResult r, int target) {
        BlockState lamp = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);
        int added = 0;
        for (int[] spot : standing(c, r)) {
            if (at(spot[0], spot[1], spot[2]) >= target) continue;
            // Head height or just above, so the light falls evenly and nothing is placed in the walking space's floor row.
            for (int up = 3; up >= 1; up--) {
                if (c.get(spot[0], spot[1] + up, spot[2]) == null || !c.isAir(spot[0], spot[1] + up, spot[2])) continue;
                c.set(spot[0], spot[1] + up, spot[2], lamp);
                int index = index(spot[0], spot[1] + up, spot[2]);
                light[index] = 15;
                queue.enqueue(index);
                spread();
                added++;
                break;
            }
        }
        return added;
    }
}
