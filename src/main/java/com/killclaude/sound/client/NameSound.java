package com.killclaude.sound.client;

import com.killclaude.KcIds;
import com.killclaude.sound.KcSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

/** A boss's name comes down at the end of its film: a heavy blow, and struck metal that rings on under it (docs/SOUND.md §4). */
public final class NameSound {
    private NameSound() {}

    public static void play() {
        hit(KcSounds.BOSS_NAME.getId());
        hit(KcIds.id("boss.name.ring"));
    }

    /** The same from wherever the camera stands. */
    private static void hit(ResourceLocation sound) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound, SoundSource.HOSTILE, 1, 1, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }
}
