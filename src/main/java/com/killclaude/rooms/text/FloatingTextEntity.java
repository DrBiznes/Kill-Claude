package com.killclaude.rooms.text;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What one floating text says: {@code count} translated lines, from {@code key.1} on. */
public final class FloatingTextEntity extends BlockEntity {
    private String key = "";
    private int count;
    private boolean paper;

    public FloatingTextEntity(BlockPos pos, BlockState state) {
        super(TextModule.ENTITY.get(), pos, state);
    }

    /** The data a level authors for it. @param paper somebody wrote it; otherwise the game says it */
    public static CompoundTag data(String key, int lines, boolean paper) {
        CompoundTag tag = new CompoundTag();
        tag.putString("key", key);
        tag.putInt("lines", lines);
        tag.putBoolean("paper", paper);
        return tag;
    }

    public List<Component> lines() {
        List<Component> lines = new ArrayList<>();
        for (int i = 1; i <= count; i++) lines.add(Component.translatable(key + "." + i));
        return lines;
    }

    public boolean paper() {
        return paper;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        key = tag.getString("key");
        count = tag.getInt("lines");
        paper = tag.getBoolean("paper");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.merge(data(key, count, paper));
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
