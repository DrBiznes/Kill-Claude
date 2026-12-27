package com.killclaude.run.save;

import com.killclaude.combat.Move;
import com.killclaude.items.RunItems;
import com.killclaude.items.tool.Tool;
import com.killclaude.run.RunPack;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/** A {@link RunPack} in a file, and whether its owner was a ghost. */
public record PackTag(RunPack pack, boolean ghost) {
    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.put("Inventory", pack.inventory().copy());
        tag.putInt("Selected", pack.selected());
        tag.putInt("Tokens", pack.items().tokens());
        tag.putInt("Hearts", pack.items().containers());
        tag.put("Tools", names(pack.items().tools()));
        if (!pack.oldMoves().isEmpty()) tag.put("Moves", names(pack.oldMoves()));
        tag.putFloat("Health", pack.health());
        tag.putBoolean("Ghost", ghost);
        return tag;
    }

    public static PackTag fromTag(CompoundTag tag) {
        RunItems.Kept items = new RunItems.Kept(tag.getInt("Tokens"), tag.getInt("Hearts"), read(Tool.class, tag.getList("Tools", Tag.TAG_STRING)));
        return new PackTag(new RunPack(tag.getList("Inventory", Tag.TAG_COMPOUND).copy(), tag.getInt("Selected"), items,
                read(Move.class, tag.getList("Moves", Tag.TAG_STRING)), tag.getFloat("Health")), tag.getBoolean("Ghost"));
    }

    /** By name, because a number means something else once the list changes. */
    private static ListTag names(Set<? extends Enum<?>> values) {
        ListTag out = new ListTag();
        values.stream().map(v -> v.name().toLowerCase(Locale.ROOT)).sorted().forEach(name -> out.add(StringTag.valueOf(name)));
        return out;
    }

    /** One that is no longer in the game is left out. */
    private static <E extends Enum<E>> Set<E> read(Class<E> type, ListTag names) {
        Set<E> out = EnumSet.noneOf(type);
        for (E value : type.getEnumConstants()) if (names.contains(StringTag.valueOf(value.name().toLowerCase(Locale.ROOT)))) out.add(value);
        return out;
    }
}
