package com.killclaude.physics.rope;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Where a rope that is built into a level hangs. Its ends are kept from its own corner, so it goes where the level goes. */
public final class RopeBlockEntity extends BlockEntity {
    private CompoundTag data = new CompoundTag();
    /** Client only: how it moves. */
    private @Nullable RopeSway sway;

    public RopeBlockEntity(BlockPos pos, BlockState state) {
        super(RopeModule.BLOCK_ENTITY.get(), pos, state);
    }

    /** What a level authors for a rope held by the block at {@code cell}, all in the same coordinates. */
    public static CompoundTag data(BlockPos cell, Vec3 a, Vec3 b, double sag, RopeLook look) {
        CompoundTag tag = new CompoundTag();
        Vec3 corner = Vec3.atLowerCornerOf(cell);
        write(tag, "a", a.subtract(corner));
        write(tag, "b", b.subtract(corner));
        tag.putDouble("sag", sag);
        tag.putInt("look", look.ordinal());
        return tag;
    }

    static void write(CompoundTag tag, String key, Vec3 at) {
        tag.putDouble(key + "x", at.x);
        tag.putDouble(key + "y", at.y);
        tag.putDouble(key + "z", at.z);
    }

    static Vec3 read(CompoundTag tag, String key) {
        return new Vec3(tag.getDouble(key + "x"), tag.getDouble(key + "y"), tag.getDouble(key + "z"));
    }

    /** Both ends of a rope a level holds, in the level's own blocks: {@code cell} is its block and {@code data} what {@link #data} made. */
    public static Vec3[] ends(BlockPos cell, CompoundTag data) {
        Vec3 corner = Vec3.atLowerCornerOf(cell);
        return new Vec3[] {read(data, "a").add(corner), read(data, "b").add(corner)};
    }

    /** Null until its data has come. */
    public @Nullable RopeSway sway() {
        if (sway == null && data.contains("sag")) {
            Vec3 corner = Vec3.atLowerCornerOf(getBlockPos());
            Vec3 a = read(data, "a").add(corner), b = read(data, "b").add(corner);
            sway = new RopeSway(RopeLook.byId(data.getInt("look")), a, b, data.getDouble("sag"));
        }
        return sway;
    }

    void clientTick() {
        RopeSway rope = sway();
        if (rope != null && level != null) rope.tick(level);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        CompoundTag was = data;
        data = new CompoundTag();
        for (String key : new String[] {"ax", "ay", "az", "bx", "by", "bz", "sag", "look"}) if (tag.contains(key)) data.put(key, tag.get(key).copy());
        if (!data.equals(was)) sway = null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.merge(data);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
