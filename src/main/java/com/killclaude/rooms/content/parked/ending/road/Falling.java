package com.killclaude.rooms.content.parked.ending.road;

import com.killclaude.rooms.sculpt.Volume;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The road of the second stretch, row by row from south to north, so that it can fall away behind the players.
 *
 * @param rows  the blocks of each z
 * @param spots where to stand on each z, roughly in the middle of the road: feet height
 */
record Falling(TreeMap<Integer, List<BlockPos>> rows, TreeMap<Integer, BlockPos> spots) {
    /** Everything in {@code road} falls, a row at a time. */
    static Falling of(Volume road) {
        TreeMap<Integer, List<BlockPos>> rows = new TreeMap<>();
        road.forEachSection((key, states) -> {
            BlockPos corner = net.minecraft.core.SectionPos.of(key).origin();
            for (int i = 0; i < 4096; i++) {
                BlockState state = states[i];
                if (state == null || state.isAir()) continue;
                BlockPos p = corner.offset(i & 15, i >> 8, i >> 4 & 15);
                rows.computeIfAbsent(p.getZ(), z -> new ArrayList<>()).add(p);
            }
        });
        // From the top down, so that what stands on something goes before it.
        rows.values().forEach(row -> row.sort((a, b) -> Integer.compare(b.getY(), a.getY())));
        TreeMap<Integer, BlockPos> spots = new TreeMap<>();
        rows.keySet().forEach(z -> {
            BlockPos best = null;
            for (BlockPos p : rows.get(z)) {
                if (Math.abs(p.getX()) > 4 || !firm(road, p)) continue;
                // The road itself and not something that stands on it: the lowest there is.
                if (best == null || p.getY() + 1 < best.getY() || p.getY() + 1 == best.getY() && Math.abs(p.getX()) < Math.abs(best.getX())) best = p.above();
            }
            if (best != null) spots.put(z, best);
        });
        return new Falling(rows, spots);
    }

    private static boolean firm(Volume road, BlockPos p) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            boolean any = false;
            for (int y = -1; y <= 1; y++) any |= road.isFull(p.getX() + x, p.getY() + y, p.getZ() + z);
            if (!any) return false;
        }
        return road.isFull(p.getX(), p.getY(), p.getZ()) && road.isAir(p.getX(), p.getY() + 1, p.getZ()) && road.isAir(p.getX(), p.getY() + 2, p.getZ()) && road.isAir(p.getX(), p.getY() + 3, p.getZ());
    }

    /** The nearest spot at or north of {@code z}. */
    BlockPos spot(int z) {
        var there = spots.floorEntry(z);
        return there != null ? there.getValue() : spots.firstEntry().getValue();
    }
}
