package com.killclaude.sound.client;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

/**
 * Finds the water around the listener by looking at the blocks, a little each tick. So no level has to say where its waterfalls are,
 * and it stays right when water rises, freezes or is poured during a run.
 */
final class Waters {
    /** Sections in each direction. */
    private static final int REACH = 2, SIDE = 2 * REACH + 1;
    /** Sections looked at in a tick: with water in them, and at all. Everything is new again after about two seconds. */
    private static final int WET = 3, ANY = 10;
    /** Water that is wider than this both ways is a lake. */
    private static final int NARROW = 5;
    /** So much of one kind makes a sound. */
    private static final int LEAST = 4;
    /** Closer together than this, two spots are one. */
    private static final double APART = 12;

    enum Kind { FALL, STREAM, SHORE }

    /** @param size blocks of it, all of what counts as this one together */
    record Spot(Vec3 at, int size, double far) {}

    private record Found(List<BlockPos> falls, List<BlockPos> streams, List<BlockPos> shores) {
        static final Found NOTHING = new Found(List.of(), List.of(), List.of());

        List<BlockPos> of(Kind kind) {
            return switch (kind) {
                case FALL -> falls;
                case STREAM -> streams;
                case SHORE -> shores;
            };
        }
    }

    private final Long2ObjectMap<Found> sections = new Long2ObjectOpenHashMap<>();
    private int next;

    void clear() {
        sections.clear();
        next = 0;
    }

    void look(ClientLevel level, Vec3 ear) {
        SectionPos middle = SectionPos.of(BlockPos.containing(ear));
        int wet = 0;
        for (int i = 0; i < ANY && wet < WET; i++) {
            next = (next + 1) % (SIDE * SIDE * SIDE);
            SectionPos at = middle.offset(next % SIDE - REACH, next / SIDE % SIDE - REACH, next / (SIDE * SIDE) - REACH);
            Found found = scan(level, at);
            if (found == Found.NOTHING) sections.remove(at.asLong());
            else {
                sections.put(at.asLong(), found);
                wet++;
            }
        }
        sections.long2ObjectEntrySet().removeIf(e -> {
            SectionPos at = SectionPos.of(e.getLongKey());
            return Math.abs(at.x() - middle.x()) > REACH || Math.abs(at.y() - middle.y()) > REACH || Math.abs(at.z() - middle.z()) > REACH;
        });
    }

    private static Found scan(ClientLevel level, SectionPos at) {
        if (level.isOutsideBuildHeight(at.minBlockY())) return Found.NOTHING;
        var chunk = level.getChunk(at.x(), at.z(), ChunkStatus.FULL, false);
        if (chunk == null) return Found.NOTHING;
        LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(at.y()));
        if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(Blocks.WATER))) return Found.NOTHING;
        List<BlockPos> falls = new ArrayList<>(), streams = new ArrayList<>(), shores = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 4096; i++) {
            BlockState state = section.getBlockState(i & 15, i >> 8, i >> 4 & 15);
            if (!state.is(Blocks.WATER)) continue;
            p.set(at.minBlockX() + (i & 15), at.minBlockY() + (i >> 8), at.minBlockZ() + (i >> 4 & 15));
            int flow = state.getValue(LiquidBlock.LEVEL);
            if (flow >= 8) {
                falls.add(p.immutable());
                continue;
            }
            // Every second block is enough, and only where the water can be heard: under the open air.
            if ((p.getX() + p.getZ() & 1) != 0 || !level.getBlockState(p.above()).isAir()) continue;
            int x = run(level, p, 1, 0), z = run(level, p, 0, 1);
            boolean narrow = Math.min(x, z) <= NARROW;
            // Longer than it is wide, or it runs: a trough or a well makes no sound.
            if (flow > 0 || narrow && Math.max(x, z) > NARROW) streams.add(p.immutable());
            else if (!narrow) shores.add(p.immutable());
        }
        return falls.isEmpty() && streams.isEmpty() && shores.isEmpty() ? Found.NOTHING : new Found(falls, streams, shores);
    }

    /** How far the water goes along this line, as far as it matters. */
    private static int run(ClientLevel level, BlockPos from, int dx, int dz) {
        int out = 1;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int way = -1; way <= 1; way += 2) {
            for (int i = 1; i <= NARROW; i++) {
                if (!level.getBlockState(p.setWithOffset(from, dx * i * way, 0, dz * i * way)).is(Blocks.WATER)) break;
                out++;
            }
        }
        return out;
    }

    /** The nearest of a kind, at most so many, each where it is closest to the ear. */
    List<Spot> near(Kind kind, Vec3 ear, double reach, int most) {
        List<Spot> all = new ArrayList<>();
        for (Found found : sections.values()) {
            List<BlockPos> spots = found.of(kind);
            if (spots.isEmpty()) continue;
            BlockPos best = null;
            double closest = Double.MAX_VALUE;
            for (BlockPos p : spots) {
                double d = p.distToCenterSqr(ear);
                if (d < closest) {
                    closest = d;
                    best = p;
                }
            }
            if (closest <= reach * reach) all.add(new Spot(Vec3.atCenterOf(best), spots.size(), Math.sqrt(closest)));
        }
        all.sort(Comparator.comparingDouble(Spot::far));
        List<Spot> out = new ArrayList<>();
        for (Spot spot : all) {
            int same = -1;
            for (int i = 0; i < out.size() && same < 0; i++) if (out.get(i).at().distanceTo(spot.at()) < APART) same = i;
            if (same >= 0) out.set(same, new Spot(out.get(same).at(), out.get(same).size() + spot.size(), out.get(same).far()));
            else if (out.size() < most) out.add(spot);
        }
        out.removeIf(spot -> spot.size() < LEAST);
        return out;
    }
}
