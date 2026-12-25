package com.killclaude.rooms.bake;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The in-memory block grid a room is baked on (ROOM_KIT §1). Sparse and unbounded: coordinates are
 * room-local and may be negative. A cell that was never set is "untouched" and is left out of the
 * structure, so stamping does not change the world there.
 */
public final class Canvas {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final Long2ObjectOpenHashMap<BlockState> blocks = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<CompoundTag> blockEntities = new Long2ObjectOpenHashMap<>();
    private int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
    private int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

    public void set(int x, int y, int z, BlockState state) {
        long key = BlockPos.asLong(x, y, z);
        blocks.put(key, state);
        blockEntities.remove(key);
        if (x < minX) minX = x;
        if (y < minY) minY = y;
        if (z < minZ) minZ = z;
        if (x > maxX) maxX = x;
        if (y > maxY) maxY = y;
        if (z > maxZ) maxZ = z;
    }

    public void air(int x, int y, int z) {
        set(x, y, z, AIR);
    }

    /** Block-entity data for a block already set here (a sign's text). */
    public void blockEntity(int x, int y, int z, CompoundTag tag) {
        blockEntities.put(BlockPos.asLong(x, y, z), tag);
    }

    /** @return null if the cell was never set */
    public @Nullable BlockState get(int x, int y, int z) {
        return blocks.get(BlockPos.asLong(x, y, z));
    }

    public @Nullable CompoundTag blockEntity(int x, int y, int z) {
        return blockEntities.get(BlockPos.asLong(x, y, z));
    }

    /** Untouched or air. */
    public boolean isAir(int x, int y, int z) {
        BlockState state = get(x, y, z);
        return state == null || state.isAir();
    }

    /** Nothing to bump into: untouched, air, or a block with no collision (an invisible light, a carpet-less plant). */
    public boolean isOpen(int x, int y, int z) {
        BlockState state = get(x, y, z);
        return state == null || state.isAir()
                || state.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    public boolean isEmpty() {
        return blocks.isEmpty();
    }

    public int size() {
        return blocks.size();
    }

    public int minX() { return minX; }
    public int minY() { return minY; }
    public int minZ() { return minZ; }
    public int maxX() { return maxX; }
    public int maxY() { return maxY; }
    public int maxZ() { return maxZ; }
    public int sizeX() { return maxX - minX + 1; }
    public int sizeY() { return maxY - minY + 1; }
    public int sizeZ() { return maxZ - minZ + 1; }
}
