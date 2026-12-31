package com.killclaude.rooms.text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.locale.Language;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What one floating text says: a few lines the game explains something with, or a request to Claude and his answer. */
public final class FloatingTextEntity extends BlockEntity {
    private String key = "";
    private int count;
    private String[] keybinds = {};
    private boolean chat, forged;

    public FloatingTextEntity(BlockPos pos, BlockState state) {
        super(TextModule.ENTITY.get(), pos, state);
    }

    /** The data a level authors for a text. @param lines how many, from {@code key.1} on, or 0 for one key with its line breaks in it */
    public static CompoundTag text(String key, int lines, String... keybinds) {
        CompoundTag tag = new CompoundTag();
        tag.putString("key", key);
        tag.putInt("lines", lines);
        if (keybinds.length > 0) {
            ListTag names = new ListTag();
            for (String keybind : keybinds) names.add(StringTag.valueOf(keybind));
            tag.put("keybinds", names);
        }
        return tag;
    }

    /** The data for a chat: {@code key.ask} and {@code key.reply}. @param forged Claude never wrote the answer */
    public static CompoundTag chat(String key, boolean forged) {
        CompoundTag tag = text(key, 0);
        tag.putBoolean("chat", true);
        tag.putBoolean("forged", forged);
        return tag;
    }

    /** Every key that text made with this data needs. */
    public static List<String> keys(CompoundTag tag) {
        String key = tag.getString("key");
        if (tag.getBoolean("chat")) return List.of(key + ".ask", key + ".reply");
        int count = tag.getInt("lines");
        return count == 0 ? List.of(key) : IntStream.rangeClosed(1, count).mapToObj(i -> key + "." + i).toList();
    }

    public List<Component> lines() {
        List<Component> lines = new ArrayList<>();
        if (count == 0) for (String line : Language.getInstance().getOrDefault(key).split("\n")) lines.add(Component.literal(line));
        for (int i = 1; i <= count; i++) lines.add(Component.translatable(key + "." + i, Arrays.stream(keybinds).map(Component::keybind).toArray()));
        return lines;
    }

    public boolean chat() {
        return chat;
    }

    public boolean forged() {
        return forged;
    }

    public Component ask() {
        return Component.translatable(key + ".ask");
    }

    public Component reply() {
        return Component.translatable(key + ".reply");
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        key = tag.getString("key");
        count = tag.getInt("lines");
        keybinds = tag.getList("keybinds", Tag.TAG_STRING).stream().map(Tag::getAsString).toArray(String[]::new);
        chat = tag.getBoolean("chat");
        forged = tag.getBoolean("forged");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.merge(chat ? chat(key, forged) : text(key, count, keybinds));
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
