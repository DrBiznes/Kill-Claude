package com.killclaude.rooms.sculpt;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The block grid a level is sculpted on: 16-cubed sections, made when first written. Coordinates are
 * the level's own. A cell that was never set reads as null and counts as air.
 */
public final class Volume {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final Long2ObjectOpenHashMap<BlockState[]> sections = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<CompoundTag> blockEntities = new Long2ObjectOpenHashMap<>();
    // Shapes write in runs, so the last section is nearly always the next one too.
    private long lastKey = Long.MIN_VALUE;
    private BlockState @Nullable [] last;
    /** What {@link #bounds} last worked out, until there is a new section. A run asks for it every tick. */
    private volatile int @Nullable [] bounds;

    private BlockState @Nullable [] section(int x, int y, int z, boolean make) {
        long key = SectionPos.asLong(x >> 4, y >> 4, z >> 4);
        if (key == lastKey && last != null) return last;
        BlockState[] found = sections.get(key);
        if (found == null && make) {
            sections.put(key, found = new BlockState[4096]);
            bounds = null;
        }
        if (found != null) {
            lastKey = key;
            last = found;
        }
        return found;
    }

    private static int index(int x, int y, int z) {
        return (y & 15) << 8 | (z & 15) << 4 | (x & 15);
    }

    public void set(int x, int y, int z, @Nullable BlockState state) {
        BlockState[] section = section(x, y, z, state != null);
        if (section == null) return;
        section[index(x, y, z)] = state;
        if (!blockEntities.isEmpty()) blockEntities.remove(BlockPos.asLong(x, y, z));
    }

    public @Nullable BlockState get(int x, int y, int z) {
        BlockState[] section = section(x, y, z, false);
        return section == null ? null : section[index(x, y, z)];
    }

    /** Never null: an unset cell is air. */
    public BlockState at(int x, int y, int z) {
        BlockState state = get(x, y, z);
        return state == null ? AIR : state;
    }

    public boolean isAir(int x, int y, int z) {
        BlockState state = get(x, y, z);
        return state == null || state.isAir();
    }

    /** Nothing to bump into. */
    public boolean isOpen(int x, int y, int z) {
        BlockState state = get(x, y, z);
        return state == null || state.isAir() || state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    public boolean isFull(int x, int y, int z) {
        BlockState state = get(x, y, z);
        return state != null && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    /** Data for a block already set here (a sign's text). */
    public void blockEntity(int x, int y, int z, CompoundTag tag) {
        blockEntities.put(BlockPos.asLong(x, y, z), tag);
    }

    public Long2ObjectOpenHashMap<CompoundTag> blockEntities() {
        return blockEntities;
    }

    /** Every written section, as (section position packed, 4096 states in y-z-x order; null is air). */
    public void forEachSection(BiConsumer<Long, BlockState[]> out) {
        sections.long2ObjectEntrySet().forEach(e -> out.accept(e.getLongKey(), e.getValue()));
    }

    public BlockState @Nullable [] sectionAt(int sx, int sy, int sz) {
        return sections.get(SectionPos.asLong(sx, sy, sz));
    }

    public int sectionCount() {
        return sections.size();
    }

    /** Block bounds of what was written, rounded out to whole sections: x0, y0, z0, x1, y1, z1 inclusive. */
    public int[] bounds() {
        int[] known = bounds;
        if (known != null) return known.clone();
        int[] b = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (long key : sections.keySet()) {
            int x = SectionPos.x(key) << 4, y = SectionPos.y(key) << 4, z = SectionPos.z(key) << 4;
            b[0] = Math.min(b[0], x);
            b[1] = Math.min(b[1], y);
            b[2] = Math.min(b[2], z);
            b[3] = Math.max(b[3], x + 15);
            b[4] = Math.max(b[4], y + 15);
            b[5] = Math.max(b[5], z + 15);
        }
        bounds = b.clone();
        return b;
    }

    /** Changes when any block changes: decides whether a stamped level is out of date. */
    public long contentHash() {
        long total = 0;
        for (var entry : sections.long2ObjectEntrySet()) {
            long h = entry.getLongKey() * 0x9E3779B97F4A7C15L;
            for (BlockState state : entry.getValue()) h = (h ^ (state == null || state.isAir() ? 0 : state.toString().hashCode())) * 0x100000001B3L;
            total += h ^ (h >>> 29);
        }
        for (var entry : blockEntities.long2ObjectEntrySet()) total += (entry.getLongKey() ^ entry.getValue().toString().hashCode()) * 0xC2B2AE3D27D4EB4FL;
        return total;
    }
}
