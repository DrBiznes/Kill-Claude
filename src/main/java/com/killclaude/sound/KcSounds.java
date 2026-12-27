package com.killclaude.sound;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sounds with a name of our own (docs/SOUND.md §4). What each one is made of stands in {@code sounds.json}, so it can be changed without
 * touching code, together with its subtitle {@code killclaude.subtitle.<name>}, whose text is in {@code lang/en_us/music.json}.
 */
public final class KcSounds {
    private KcSounds() {}

    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, KillClaude.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> JUKEBOX_CHANGE = sound("jukebox.change"), JUKEBOX_STOP = sound("jukebox.stop");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(KcIds.id(name)));
    }

    static void init(IEventBus modBus) {
        SOUNDS.register(modBus);
    }

    public static List<String> names() {
        return SOUNDS.getEntries().stream().map(sound -> sound.getId().getPath()).toList();
    }
}
