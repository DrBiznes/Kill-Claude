package com.killclaude.sound;

import com.killclaude.KcIds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * One of Minecraft's own songs. Its name, its composer's and how loud it is are kept beside it: {@code lang/en_us/music.json} and
 * {@code sounds.json} (docs/SOUND.md §3a).
 *
 * @param seconds how long the file is
 * @param colour  of the record's middle
 * @param orElse  the song that plays in its place for whoever doesn't have its file, or empty for a song everybody has
 */
public record Track(String id, String composer, int seconds, int colour, String orElse) {
    public Track(String id, String composer, int seconds, int colour) {
        this(id, composer, seconds, colour, "");
    }

    /** Whether it is from a Minecraft newer than ours, so that only somebody with a pack that brings its file has it (docs/SOUND.md §3d). */
    public boolean extra() {
        return !orElse.isEmpty();
    }

    /** Its name in our sounds.json. */
    public ResourceLocation sound() {
        return KcIds.id("music." + id);
    }

    public Component title() {
        return Component.translatable("killclaude.music." + id);
    }

    public Component by() {
        return Component.translatable("killclaude.music.by." + composer);
    }
}
