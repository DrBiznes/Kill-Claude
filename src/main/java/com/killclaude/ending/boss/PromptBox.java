package com.killclaude.ending.boss;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * His system prompt, as big as a house, and somebody types into it while everybody watches (docs/FINALE.md §2b). Each edit makes him
 * worse, and brings the attack that comes next. It hangs in front of him, and he stands still for as long as it does.
 */
final class PromptBox {
    static final int TICKS = 120;
    private static final int TYPING = 20, TYPED = 70, SIGNED = 82;
    private static final float SCALE = 3.2f;

    private final LastFight fight;
    private final int edit;
    private final String line;
    private @Nullable Entity box;
    private int typed = -1;

    /** @param edit from 1; the lines of the edits before it are already there */
    PromptBox(LastFight fight, int edit) {
        this.fight = fight;
        this.edit = edit;
        // Typed letter by letter, so it has to be words already.
        this.line = text("prompt." + edit).getString();
    }

    private static MutableComponent text(String key) {
        return Component.translatable("killclaude.ending." + key);
    }

    /** @return true once it is gone */
    boolean tick(int t) {
        Vec3 at = LastTown.MIDDLE.add(0, 3.5, 0);
        if (t == 0) {
            this.fight.sound(this.fight.world(at), SoundEvents.UI_STONECUTTER_TAKE_RESULT, 3, 0.6f);
            write(at, 0, false);
        }
        int letters = Math.clamp((long) this.line.length() * (t - TYPING) / (TYPED - TYPING), 0, this.line.length());
        if (letters != this.typed && t < TICKS && t % 2 == 0) {
            this.typed = letters;
            write(at, letters, false);
            if (letters > 0) this.fight.sound(this.fight.world(at), SoundEvents.NOTE_BLOCK_HAT.value(), 2, 1.4f + this.fight.random.nextFloat() * 0.3f);
        }
        if (t == SIGNED) {
            write(at, this.line.length(), true);
            this.fight.sound(this.fight.world(at), SoundEvents.NOTE_BLOCK_PLING.value(), 3, 0.6f);
        }
        if (t < TICKS) return false;
        close();
        return true;
    }

    void close() {
        if (this.box != null) this.box.discard();
        this.box = null;
    }

    private void write(Vec3 at, int letters, boolean signed) {
        MutableComponent all = text("prompt.title").withStyle(ChatFormatting.GRAY);
        List<MutableComponent> lines = new ArrayList<>();
        lines.add(text("prompt.0"));
        for (int i = 1; i < this.edit; i++) lines.add(text("prompt." + i));
        for (MutableComponent old : lines) all.append("\n").append(old.withStyle(ChatFormatting.WHITE));
        all.append("\n").append(Component.literal(this.line.substring(0, letters) + (signed ? "" : "_")).withStyle(ChatFormatting.RED));
        all.append("\n\n").append(signed ? text("prompt.saved." + this.edit).withStyle(ChatFormatting.YELLOW) : text("prompt.editing").withStyle(ChatFormatting.DARK_GRAY));
        CompoundTag tag = new CompoundTag();
        if (this.box != null) this.box.saveWithoutId(tag);
        tag.putString("text", Component.Serializer.toJson(all, this.fight.live.level.registryAccess()));
        if (this.box != null) {
            this.box.load(tag);
            return;
        }
        tag.putString("id", "minecraft:text_display");
        tag.putString("alignment", "left");
        // It turns to whoever looks.
        tag.putString("billboard", "vertical");
        tag.putInt("line_width", 220);
        tag.putInt("background", 0xF01A1B1F);
        tag.putFloat("view_range", 4);
        CompoundTag light = new CompoundTag();
        light.putInt("sky", 15);
        light.putInt("block", 15);
        tag.put("brightness", light);
        CompoundTag shape = new CompoundTag();
        shape.put("translation", floats(0, 0, 0));
        shape.put("scale", floats(SCALE, SCALE, SCALE));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", shape);
        this.box = this.fight.live.spawnDisplay(tag, "kc_prompt", at);
        if (this.box != null) this.fight.keep(this.box);
    }

    private static net.minecraft.nbt.ListTag floats(float... values) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (float value : values) list.add(net.minecraft.nbt.FloatTag.valueOf(value));
        return list;
    }
}
