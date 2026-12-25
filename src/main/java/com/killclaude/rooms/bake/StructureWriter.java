package com.killclaude.rooms.bake;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.state.BlockState;

/** Writes a {@link Canvas} as a vanilla structure template ({@code .nbt}), the format the game stamps. */
public final class StructureWriter {
    private StructureWriter() {}

    /** Gzipped structure NBT. The structure's origin is the canvas' minimum corner. Same canvas, same bytes. */
    public static byte[] write(Canvas canvas) throws IOException {
        Map<BlockState, Integer> ids = new LinkedHashMap<>();
        ListTag palette = new ListTag();
        ListTag blocks = new ListTag();
        for (int y = canvas.minY(); y <= canvas.maxY(); y++) {
            for (int z = canvas.minZ(); z <= canvas.maxZ(); z++) {
                for (int x = canvas.minX(); x <= canvas.maxX(); x++) {
                    BlockState state = canvas.get(x, y, z);
                    if (state == null) continue;
                    Integer id = ids.get(state);
                    if (id == null) {
                        id = ids.size();
                        ids.put(state, id);
                        palette.add(NbtUtils.writeBlockState(state));
                    }
                    CompoundTag block = new CompoundTag();
                    block.put("pos", ints(x - canvas.minX(), y - canvas.minY(), z - canvas.minZ()));
                    block.putInt("state", id);
                    CompoundTag blockEntity = canvas.blockEntity(x, y, z);
                    if (blockEntity != null) block.put("nbt", blockEntity.copy());
                    blocks.add(block);
                }
            }
        }
        CompoundTag root = new CompoundTag();
        root.put("size", ints(canvas.sizeX(), canvas.sizeY(), canvas.sizeZ()));
        root.put("palette", palette);
        root.put("blocks", blocks);
        root.put("entities", new ListTag());
        NbtUtils.addCurrentDataVersion(root);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        NbtIo.writeCompressed(root, out);
        return out.toByteArray();
    }

    private static ListTag ints(int a, int b, int c) {
        ListTag list = new ListTag();
        list.add(IntTag.valueOf(a));
        list.add(IntTag.valueOf(b));
        list.add(IntTag.valueOf(c));
        return list;
    }
}
